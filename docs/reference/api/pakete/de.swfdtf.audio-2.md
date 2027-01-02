# `de.swfdtf.audio`: BusCompressor bis ProximityVoiceRouter

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `BusCompressor`

```text
final class BusCompressor
```

Bus-Kompressor mit automatischem Aufholpegel und Lookahead-Limiter (`#2100`). Der Aufholpegel folgt dem gemessenen Verhältnis der mittleren Leistung vor und nach der Kompression, der `TruePeakLimiter` verhindert Übersteuern. DC wird vorab entfernt. Verzögert um `latencyFrames()` Frames.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BusCompressor(int sampleRate, int channels, double thresholdDb, double ratio)` | Erzeugt den Kompressor. | `sampleRate`: Abtastrate in Hz<br>`channels`: Anzahl verkoppelter Kanäle<br>`thresholdDb`: Schwelle in dBFS<br>`ratio`: Verhältnis (mindestens 1) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[][] data, int frames)` | Verarbeitet planare Kanaldaten an Ort und Stelle. | `data`: Kanal, dann Sample<br>`frames`: Anzahl Frames | – | – |
| `double gainReductionDb()` | Aktuelle Pegelabsenkung. | – | Gain-Reduktion in dB (positiv) | – |
| `int latencyFrames()` | Verzögerung durch den Limiter. | – | Frames | – |

## `CabinetSimulator`

```text
final class CabinetSimulator
```

Gitarrenbox (`#2166`): Sättigung und Faltung mit einer kurzen, minimalphasigen Impulsantwort; drei Boxen sind eingebaut, eigene lassen sich laden. Beim Umschalten wird über 20 ms überblendet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CabinetSimulator(float sampleRate)` | Erzeugt die Kette mit der Combo. | `sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void select(CabinetSimulator.Cabinet cabinet)` | Wählt eine eingebaute Box. | `cabinet`: Box | – | – |
| `void load(float[] ir)` | Lädt eine eigene Impulsantwort (etwa eine andere Mikrofonposition); höchstens 512 Werte. | `ir`: Impulsantwort | – | – |
| `void setDrive(float value)` | Übersteuerung. | `value`: `1` fast sauber, größer verzerrter | – | – |
| `void process(float[] samples, int frames)` | Verarbeitet einen Block an Ort und Stelle. | `samples`: Signal<br>`frames`: Anzahl Frames | – | – |

## `CabinetSimulator.Cabinet`

```text
static final enum CabinetSimulator.Cabinet
```

Eingebaute Boxen mit unterschiedlicher Mittenresonanz.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `COMBO` | Kleine Combo, Resonanz bei 1,8 kHz. |
| `STACK` | 4x12-Stack, Resonanz bei 700 Hz. |
| `RADIO` | Kofferradio, Resonanz bei 3 kHz. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CabinetSimulator.Cabinet[] values()` | – | – | – | – |
| `static CabinetSimulator.Cabinet valueOf(String name)` | – | `name` | – | – |

## `CaptionTranslator`

```text
final class CaptionTranslator
```

Asynchrone Übersetzung eingehender Untertitel (`#2180`). Der Aufrufer kehrt sofort zurück; Ergebnisse laufen über den gewählten Executor, bei Fehlern bleibt der Originaltext.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CaptionTranslator(CaptionTranslator.Provider provider, Executor executor)` | Erzeugt den Hook. | `provider`: Dienst<br>`executor`: Hintergrund-Ausführung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CompletableFuture<Void> submit(String text, String language, Consumer<String> sink)` | Übersetzt einen Untertitel. | `text`: Original<br>`language`: Zielsprache<br>`sink`: erhält Übersetzung oder Original, auf dem Executor | erledigt, wenn `sink` gelaufen ist | – |

## `CaptionTranslator.Provider`

```text
static interface CaptionTranslator.Provider
```

Plugin-Schnittstelle eines Übersetzungsdienstes.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String translate(String text, String language)` | Übersetzt blockierend; wird nie auf dem Render-Thread aufgerufen. | `text`: Original<br>`language`: Zielsprache, z. B. `de` | Übersetzung | – |

## `CapturePipeline`

```text
final class CapturePipeline
```

Mikrofon-Aufnahmepipeline (`#2048`): Resampling der Geräterate auf 48 kHz und anschließende Echounterdrückung mit `NlmsEchoCanceller` gegen das Spielaudio-Referenzsignal. Die Wiedergabeseite liefert ihr (mono gemischtes, 48-kHz-)Ausgabesignal über `feedReference(float[], int)`; die Pipeline verbraucht je Mikrofon-Sample (nach dem Resampling) ein Referenzsample. Fehlt Referenz, wird Stille angenommen und `referenceUnderruns()` erhöht. Konstante Geräte-Latenz muss kleiner als die Filterlänge sein. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `OUTPUT_RATE` | `int` | `48000` | Interne Verarbeitungsrate in Hz. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CapturePipeline(int deviceRate, int filterTaps, double mu)` | Erzeugt die Pipeline. | `deviceRate`: Aufnahmerate des Mikrofons in Hz<br>`filterTaps`: NLMS-Filterlänge in 48-kHz-Samples<br>`mu`: NLMS-Schrittweite | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void feedReference(float[] samples, int n)` | Legt Referenzsamples (Spielaudio bei 48 kHz, mono) ab. | `samples`: Samples<br>`n`: Anzahl | – | – |
| `int process(float[] mic, int n, float[] out48k)` | Verarbeitet einen Mikrofonblock. | `mic`: Mikrofonsamples bei der Geräterate<br>`n`: Anzahl<br>`out48k`: Ausgabe bei 48 kHz, Kapazität mindestens `maxOutput(n)` des Resamplers | Zahl geschriebener Samples | – |
| `CaptureResampler resampler()` | Der Resampler (für Kapazitätsberechnung der Ausgabe). | – | Resampler | – |
| `NlmsEchoCanceller canceller()` | Der Echo-Canceller. | – | Canceller | – |
| `long referenceUnderruns()` | Zahl der Samples, für die keine Referenz vorlag. | – | Anzahl | – |

## `CaptureResampler`

```text
final class CaptureResampler
```

Streaming-Resampler (Blackman-Harris-gefenstertes Sinc, 16 Nulldurchgänge je Seite) für die Mikrofonaufnahme (`#2048`). Wandelt beliebige Geräteraten verlustarm auf die Pipeline-Rate; bei Abwärtswandlung wird die Grenzfrequenz auf die neue Nyquist-Frequenz abgesenkt (Anti-Aliasing). Die Interpolation ist nicht kausal verschoben: Ausgangssample `m` liegt exakt bei der Eingangszeit `m * in / out`; es entsteht nur ein Vorlauf von `lookaheadInputSamples()` Eingangssamples. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CaptureResampler(int inRate, int outRate)` | Erzeugt einen Resampler. | `inRate`: Eingangsrate in Hz<br>`outRate`: Ausgangsrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int lookaheadInputSamples()` | Vorlauf (Lookahead), bevor ein Ausgangssample berechnet werden kann. | – | Vorlauf in Eingangssamples | – |
| `int maxOutput(int inLen)` | Obergrenze der Ausgabelänge für einen Eingangsblock. | `inLen`: Eingangssamples | maximale Zahl Ausgangssamples | – |
| `int process(float[] in, int inLen, float[] out)` | Verarbeitet einen Block. | `in`: Eingang (mono, normiert)<br>`inLen`: Zahl der Eingangssamples<br>`out`: Ausgabe, Kapazität mindestens `maxOutput(int)` | Zahl geschriebener Ausgangssamples | – |

## `CaptureSource`

```text
interface CaptureSource extends AutoCloseable
```

SPI einer Mikrofon-Aufnahmequelle (`#2048`); Referenzimplementierung ist `OpenAlCaptureSource`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int sampleRate()` | Aufnahmerate des Geräts. | – | Rate in Hz | – |
| `void start()` | Startet die Aufnahme. | – | – | – |
| `int read(float[] dst)` | Liest verfügbare Samples (nicht blockierend). | `dst`: Ziel (mono, normiert auf \[-1, 1\]) | Zahl gelesener Samples (0 = nichts verfügbar) | – |
| `void close()` | Beendet die Aufnahme und gibt das Gerät frei. | – | – | – |

## `CensorBuffer`

```text
final class CensorBuffer
```

Streamer-Zensur (`#2182`): verzögert die Stimme um 200 ms; bis dahin markierte Abschnitte werden durch einen gedämpften 1-kHz-Ton ersetzt. Positionen zählen in Frames des Eingangs.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CensorBuffer(int sampleRate)` | Erzeugt den Puffer. | `sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int latencyFrames()` | Verzögerung. | – | Frames | – |
| `void censor(long from, long to)` | Markiert einen Abschnitt des Eingangs; er darf höchstens 200 ms zurückliegen, sonst ist der Anfang schon hörbar gewesen. | `from`: erster Frame<br>`to`: Frame nach dem letzten | – | – |
| `void process(float[] voice, int frames)` | Verzögert und zensiert einen Block an Ort und Stelle. | `voice`: Stimme<br>`frames`: Anzahl Frames | – | – |

## `ChiptuneSynth`

```text
final class ChiptuneSynth
```

Klangerzeuger nach den Registern des NES (2A03) und des GameBoy (DMG), ohne Bandbegrenzung wie die Hardware (`#2074`). Ausgabewerte sind die 4-Bit-Stufen 0–15.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NES_CLOCK` | `double` | `1789773.0` | Taktfrequenz des 2A03 (NTSC). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int[] dutySequence(int duty)` | Schrittfolge eines Puls-Kanals. | `duty`: 0 = 12,5 %, 1 = 25 %, 2 = 50 %, 3 = 25 % invertiert | acht Werte 0 oder 1 | – |
| `static double pulseHz(int period)` | Frequenz eines NES-Puls-Kanals. | `period`: 11-Bit-Timerwert | Hz | – |
| `static int sweep(int period, int shift, boolean negate, boolean onesComplement)` | Ein Schritt der Hardware-Sweep-Einheit. | `period`: aktueller Timerwert<br>`shift`: Schiebewert 0–7<br>`negate`: abwärts zählen (Tonhöhe steigt)<br>`onesComplement`: Puls-Kanal 1 zieht einen mehr ab | neuer Timerwert oder -1, wenn der Kanal verstummt | – |
| `static void pulse(float[] out, float sampleRate, double hz, int duty, int volume)` | Rendert einen Puls-Kanal. | `out`: Ziel<br>`sampleRate`: Abtastrate in Hz<br>`hz`: Frequenz<br>`duty`: Tastverhältnis wie bei `dutySequence(int)`<br>`volume`: Lautstärke 0–15 | – | – |
| `static void triangle(float[] out, float sampleRate, double hz)` | Rendert den 32-stufigen NES-Dreieck-Kanal. | `out`: Ziel<br>`sampleRate`: Abtastrate in Hz<br>`hz`: Frequenz | – | – |
| `static void wave(float[] out, float sampleRate, double hz, int[] waveRam, int volumeShift)` | Rendert den Wave-RAM-Kanal des GameBoy. | `out`: Ziel<br>`sampleRate`: Abtastrate in Hz<br>`hz`: Frequenz<br>`waveRam`: 32 Werte 0–15<br>`volumeShift`: 0 = voll, 1 = halb, 2 = Viertel | – | – |
| `static int[] noiseBits(int length, boolean sevenBit)` | Bitfolge des GameBoy-Rauschkanals. | `length`: Anzahl Schritte<br>`sevenBit`: kurzes, metallisches Register | Ausgabebit je Schritt (0 oder 1) | – |

## `ChordProgressionGenerator`

```text
final class ChordProgressionGenerator
```

Akkordfolgen aus einer Skala (`#2186`): Markov-Schritte zwischen den Stufen, Spannung schaltet dominantische Stufen frei. Stimmführung mit kleinsten Sprüngen, ohne parallele Quinten; der verminderte Akkord kommt nur bei hoher Spannung vor.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<int[]> generate(int root, int[] scale, double tension, int length, long seed)` | Erzeugt eine Folge dreistimmiger Akkorde. | `root`: MIDI-Taste des Grundtons<br>`scale`: sieben Halbtonschritte ab Grundton, z. B. `{0,2,4,5,7,9,11}`<br>`tension`: `0..1`<br>`length`: Zahl der Akkorde<br>`seed`: Startwert | je Akkord drei Tasten, aufsteigend | – |
| `static boolean hasParallelFifths(int[] from, int[] to)` | Prüft, ob zwei Stimmen eine reine Quinte in derselben Richtung mitnehmen. | `from`: voriger Akkord<br>`to`: neuer Akkord | `true` bei Quintparallele | – |

## `ClosedCaptionQueue`

```text
final class ClosedCaptionQueue
```

Bounded accessibility closed-caption and subtitle queue tracking active dialogue, SFX, and music captions with automatic time-based expiration.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MAX_VISIBLE_ENTRIES` | `int` | `4` | Default maximum number of concurrently visible caption entries. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClosedCaptionQueue()` | Creates a `ClosedCaptionQueue` with `DEFAULT_MAX_VISIBLE_ENTRIES`. | – | – |
| `ClosedCaptionQueue(int maxVisibleEntries)` | Creates a `ClosedCaptionQueue` with a custom maximum visible entry limit. | `maxVisibleEntries`: maximum number of visible captions retained at once (`> 0`) | `IllegalArgumentException`: if `maxVisibleEntries <= 0` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ClosedCaptionQueue.CaptionEntry push(ClosedCaptionQueue.CaptionCategory category, String source, String text, double durationSeconds)` | Appends a new caption entry to the queue, evicting the oldest entry if the queue has reached `getMaxVisibleEntries()`. | `category`: caption category (must not be `null`)<br>`source`: source or speaker label (must not be `null`)<br>`text`: caption text (must not be `null` or blank)<br>`durationSeconds`: display duration in seconds (`> 0`) | the newly created `CaptionEntry` | `IllegalArgumentException`: if `text` is blank or `durationSeconds <= 0` |
| `ClosedCaptionQueue.CaptionEntry push(ClosedCaptionQueue.CaptionCategory category, String source, String text, double durationSeconds, ClosedCaptionQueue.Priority priority)` | Appends a caption with an explicit `Priority`, ordering higher-priority alerts at the front so ambient cues never displace critical warnings (`#0467`). | `category`: caption category (must not be `null`)<br>`source`: source or speaker label (must not be `null`)<br>`text`: caption text (must not be `null` or blank)<br>`durationSeconds`: display duration in seconds (`> 0`)<br>`priority`: caption priority tier | newly created `CaptionEntry` | – |
| `void update(double deltaSeconds)` | Decrements remaining durations on all active captions by `deltaSeconds` and removes any captions whose remaining time has expired (`<= 0`). | `deltaSeconds`: elapsed time step in seconds (`>= 0`) | – | `IllegalArgumentException`: if `deltaSeconds` is non-finite or negative |
| `List<ClosedCaptionQueue.CaptionEntry> getVisibleCaptions()` | Returns an unmodifiable snapshot list of currently visible captions in FIFO order. | – | unmodifiable list of active `CaptionEntry` items | – |
| `List<ClosedCaptionQueue.CaptionEntry> filterByCategory(ClosedCaptionQueue.CaptionCategory category)` | Returns an unmodifiable list of currently visible captions matching `category`. | `category`: caption category filter (must not be `null`) | unmodifiable list of matching `CaptionEntry` items | – |
| `void clear()` | Removes all captions from the queue. | – | – | – |
| `int getMaxVisibleEntries()` | Returns the configured maximum number of concurrently visible captions. | – | maximum visible caption count (`> 0`) | – |
| `void setMaxVisibleEntries(int maxVisibleEntries)` | Updates the maximum number of concurrently visible captions, evicting oldest entries immediately if necessary. | `maxVisibleEntries`: new maximum visible caption count (`> 0`) | – | `IllegalArgumentException`: if `maxVisibleEntries <= 0` |

## `ClosedCaptionQueue.CaptionCategory`

```text
static final enum ClosedCaptionQueue.CaptionCategory
```

Accessibility caption category distinguishing spoken dialogue, sound effects, and music cues.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DIALOGUE` | Spoken dialogue line. |
| `SFX` | Sound effect cue. |
| `MUSIC` | Music cue. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ClosedCaptionQueue.CaptionCategory[] values()` | – | – | – | – |
| `static ClosedCaptionQueue.CaptionCategory valueOf(String name)` | – | `name` | – | – |

## `ClosedCaptionQueue.CaptionEntry`

```text
static final record ClosedCaptionQueue.CaptionEntry
```

Immutable closed-caption entry currently active in the display queue.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | unique generated caption identifier (non-blank) |
| `category` | `ClosedCaptionQueue.CaptionCategory` | caption category (non-null) |
| `source` | `String` | speaker or sound source label (non-null) |
| `text` | `String` | displayed caption text (non-blank) |
| `remainingSeconds` | `double` | remaining display duration in seconds (`>= 0`) |
| `totalDurationSeconds` | `double` | original total display duration in seconds (`> 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CaptionEntry(String id, ClosedCaptionQueue.CaptionCategory category, String source, String text, double remainingSeconds, double totalDurationSeconds)` | Validates caption entry invariants. | `id`<br>`category`<br>`source`<br>`text`<br>`remainingSeconds`<br>`totalDurationSeconds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `ClosedCaptionQueue.CaptionCategory category()` | – | – | – | – |
| `String source()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `double remainingSeconds()` | – | – | – | – |
| `double totalDurationSeconds()` | – | – | – | – |

## `ClosedCaptionQueue.Priority`

```text
static final enum ClosedCaptionQueue.Priority
```

Accessibility caption priority tier preventing ambient descriptions from hiding story alerts (`#0467`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AMBIENT` | Subtle background ambience cue. |
| `STORY` | Standard story dialogue or SFX caption. |
| `CRITICAL` | High-priority warning or critical alert kept at front of queue. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ClosedCaptionQueue.Priority[] values()` | – | – | – | – |
| `static ClosedCaptionQueue.Priority valueOf(String name)` | – | `name` | – | – |
| `int getWeight()` | Returns numeric sorting weight. | – | priority weight | – |

## `CompiledAudioGraph`

```text
final class CompiledAudioGraph
```

Allokationsfreier Ausführungsplan eines DSP-Graphen (`#2022`). Alle Puffer (`float[knoten][blockFrames]`) werden beim Kompilieren angelegt; `renderBlock(float[])` und `applyParameter(int, int, float)` allokieren nicht.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SAFETY_CEILING` | `float` | `1.9952623` | Ab diesem Betrag (+6 dBFS) wird hart abgeschnitten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void renderBlock(float[] destination)` | Rendert einen Block in topologischer Reihenfolge. | `destination`: Zielpuffer mit mindestens `blockFrames()` Elementen | – | – |
| `void setLogger(EngineLogger target)` | Setzt das Ziel der Warnungen. | `target`: Logger | – | – |
| `void applyParameter(int node, int paramId, float value)` | Setzt einen Knotenparameter (vom Render-Thread aus dem SPSC-Ring aufgerufen). | `node`: Knotenindex<br>`paramId`: Parameter-ID<br>`value`: neuer Wert | – | – |
| `DspNode node(int index)` | Liefert den DSP-Knoten mit dem gegebenen Index. | `index`: Knotenindex | Knoten | – |
| `List<String> executionOrder()` | Ausführungsreihenfolge als Knotennamen (Topologiesortierung). | – | unveränderliche Namensliste | – |
| `int nodeCount()` | Anzahl der Knoten im Plan. | – | Knotenzahl | – |
| `int blockFrames()` | Blockgröße in Frames. | – | Frames pro Block | – |

## `ConvolutionReverb`

```text
final class ConvolutionReverb
```

Faltungshall auf Basis von `PartitionedConvolver` (`#2039`). Lädt Impulsantworten aus WAV-Daten: 1 Kanal = Mono-IR (auf beide Ausgänge), 2 Kanäle = getrennte Faltung je Seite, 4 Kanäle = True-Stereo in der Reihenfolge `LL, LR, RL, RR` (Eingang → Ausgang). Die IR-Abtastrate muss der Engine-Abtastrate entsprechen. Die Ausgabe ist um `latencyFrames()` verzögert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ConvolutionReverb fromDecoded(AudioDecoder.DecodedAudio ir, int sampleRate, int blockSize)` | Erzeugt den Hall aus einer dekodierten Impulsantwort. | `ir`: Impulsantwort (1, 2 oder 4 Kanäle)<br>`sampleRate`: Engine-Abtastrate in Hz<br>`blockSize`: Partitionsgröße in Frames (Zweierpotenz) | Hall | `IllegalArgumentException`: bei abweichender Abtastrate oder Kanalzahl |
| `static ConvolutionReverb fromWav(byte[] wavBytes, int sampleRate, int blockSize)` | Erzeugt den Hall aus WAV-Bytes. | `wavBytes`: RIFF-WAVE-Datei<br>`sampleRate`: Engine-Abtastrate in Hz<br>`blockSize`: Partitionsgröße in Frames | Hall | `IOException`: bei ungültigen WAV-Daten |
| `void setWet(float wet)` | Setzt den Nass-Anteil. | `wet`: linearer Faktor des gefalteten Signals | – | – |
| `int latencyFrames()` | Liefert die Latenz. | – | Latenz in Frames | – |
| `void processStereo(float[] inL, float[] inR, float[] outL, float[] outR, int frames)` | Faltet einen Stereoblock (Ein- und Ausgangspuffer müssen verschieden sein). | `inL`: Eingang links<br>`inR`: Eingang rechts<br>`outL`: Ausgang links<br>`outR`: Ausgang rechts<br>`frames`: Anzahl Frames (höchstens die Größe der Arbeitspuffer, mind. 4096) | – | – |

## `Crossfeed`

```text
final class Crossfeed
```

Übersprechen für hart gepannte Aufnahmen auf Kopfhörern (`#2152`): jedes Ohr hört den anderen Kanal 300 µs später, tiefpassgefiltert und 8 dB leiser.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Crossfeed(float sampleRate)` | Erzeugt den Prozessor. | `sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[] left, float[] right, int frames)` | Verarbeitet einen Stereo-Block an Ort und Stelle. | `left`: linker Kanal<br>`right`: rechter Kanal<br>`frames`: Anzahl Frames | – | – |

## `CrowdMurmur`

```text
final class CrowdMurmur
```

Gemurmel aus zufälligen Silben-Körnern (`#2172`): formantartig gefiltert, gestimmt und im Panorama verteilt. Die Dichte steuert Stimmenzahl und Breite und wird geglättet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CrowdMurmur(float sampleRate, long seed)` | Erzeugt den Synthesizer. | `sampleRate`: Abtastrate in Hz<br>`seed`: Startwert | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setDensity(float value)` | Setzt die Menge (`crowd_density`). | `value`: `0..1` | – | – |
| `int activeVoices()` | Klingende Körner. | – | Anzahl | – |
| `void render(float[] left, float[] right, int frames)` | Rendert einen Block, überschreibt die Puffer. | `left`: linker Ausgang<br>`right`: rechter Ausgang<br>`frames`: Anzahl Frames | – | – |

## `CueContainer`

```text
final class CueContainer
```

Wählt je Abruf eine Variante eines Klangs (`#2104`): gemischt ohne Wiederholung, gewichtet, reihum oder nach einer Spielvariablen, mit zufälliger Tonhöhe und Lautstärke.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CueContainer(CueContainer.Mode mode, List<CueContainer.Variant> variants, long seed)` | Erzeugt den Container. | `mode`: Verfahren<br>`variants`: mindestens eine Variante<br>`seed`: Startwert | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setRanges(float lowPitch, float highPitch, float lowGain, float highGain)` | Setzt die Streuung von Tonhöhe und Lautstärke. | `lowPitch`: kleinste Geschwindigkeit<br>`highPitch`: größte Geschwindigkeit<br>`lowGain`: kleinste Lautstärke<br>`highGain`: größte Lautstärke | – | – |
| `void setSwitchVariable(String name)` | Setzt die Variable für `Mode#SWITCH_BY_VARIABLE`. | `name`: Name | – | – |
| `CueContainer.Pick next(Map<String, String> variables)` | Wählt die nächste Variante. | `variables`: Spielvariablen | Auswahl; bei unbekanntem Schalterwert die erste Variante | – |

## `CueContainer.Mode`

```text
static final enum CueContainer.Mode
```

Auswahlverfahren.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SHUFFLE_NO_REPEAT` | Jede Variante einmal, bevor sich eine wiederholt. |
| `WEIGHTED_RANDOM` | Zufall nach Gewichten. |
| `STEP_SEQUENCE` | Der Reihe nach. |
| `SWITCH_BY_VARIABLE` | Die Variante, deren Schlüssel dem Wert der Variablen entspricht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CueContainer.Mode[] values()` | – | – | – | – |
| `static CueContainer.Mode valueOf(String name)` | – | `name` | – | – |

## `CueContainer.Pick`

```text
static final record CueContainer.Pick
```

Ergebnis eines Abrufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `asset` | `String` | Klangdatei |
| `pitch` | `float` | Wiedergabegeschwindigkeit |
| `gain` | `float` | Lautstärke |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pick(String asset, float pitch, float gain)` | – | `asset`<br>`pitch`<br>`gain` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String asset()` | – | – | – | – |
| `float pitch()` | – | – | – | – |
| `float gain()` | – | – | – | – |

## `CueContainer.Variant`

```text
static final record CueContainer.Variant
```

Eine Variante.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `asset` | `String` | Klangdatei |
| `weight` | `double` | Gewicht für `Mode#WEIGHTED_RANDOM` |
| `key` | `String` | Wert für `Mode#SWITCH_BY_VARIABLE`, sonst `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Variant(String asset, double weight, String key)` | – | `asset`<br>`weight`<br>`key` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String asset()` | – | – | – | – |
| `double weight()` | – | – | – | – |
| `String key()` | – | – | – | – |

## `CutsceneAudioTimeline`

```text
final class CutsceneAudioTimeline
```

Deterministischer Audio-Zustand einer Zwischensequenz (`#2147`): der Zustand zu einem Zeitpunkt hängt nur von den Ereignissen ab, nicht vom Weg dorthin, daher lässt sich vor- und zurückspulen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CutsceneAudioTimeline()` | Erzeugt eine leere Zeitleiste ohne Hall (`"none"`). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void add(CutsceneAudioTimeline.Clip clip)` | Fügt einen Klang hinzu. | `clip`: Klang | – | – |
| `void add(CutsceneAudioTimeline.ReverbChange change)` | Fügt einen Hallwechsel hinzu. | `change`: Wechsel | – | – |
| `CutsceneAudioTimeline.State stateAt(double time)` | Zustand beim Springen an eine Stelle. | `time`: Sekunden | Zustand | – |

## `CutsceneAudioTimeline.Clip`

```text
static final record CutsceneAudioTimeline.Clip
```

Ein Klang auf der Zeitleiste.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Name |
| `start` | `double` | Beginn in Sekunden |
| `duration` | `double` | Länge in Sekunden |
| `gain` | `float` | Zielpegel |
| `fadeIn` | `double` | Einblenden in Sekunden |
| `fadeOut` | `double` | Ausblenden in Sekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Clip(String id, double start, double duration, float gain, double fadeIn, double fadeOut)` | – | `id`<br>`start`<br>`duration`<br>`gain`<br>`fadeIn`<br>`fadeOut` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `double start()` | – | – | – | – |
| `double duration()` | – | – | – | – |
| `float gain()` | – | – | – | – |
| `double fadeIn()` | – | – | – | – |
| `double fadeOut()` | – | – | – | – |

## `CutsceneAudioTimeline.ReverbChange`

```text
static final record CutsceneAudioTimeline.ReverbChange
```

Wechsel des Halls.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `time` | `double` | Zeitpunkt |
| `preset` | `String` | Name |
| `fade` | `double` | Überblendzeit |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReverbChange(double time, String preset, double fade)` | – | `time`<br>`preset`<br>`fade` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double time()` | – | – | – | – |
| `String preset()` | – | – | – | – |
| `double fade()` | – | – | – | – |

## `CutsceneAudioTimeline.State`

```text
static final record CutsceneAudioTimeline.State
```

Zustand zu einem Zeitpunkt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `voices` | `List<CutsceneAudioTimeline.Voice>` | hörbare Klänge |
| `reverbFrom` | `String` | voriges Hall-Preset |
| `reverbTo` | `String` | aktuelles Preset |
| `reverbProgress` | `float` | Stand der Überblendung `0..1` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `State(List<CutsceneAudioTimeline.Voice> voices, String reverbFrom, String reverbTo, float reverbProgress)` | – | `voices`<br>`reverbFrom`<br>`reverbTo`<br>`reverbProgress` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<CutsceneAudioTimeline.Voice> voices()` | – | – | – | – |
| `String reverbFrom()` | – | – | – | – |
| `String reverbTo()` | – | – | – | – |
| `float reverbProgress()` | – | – | – | – |

## `CutsceneAudioTimeline.Voice`

```text
static final record CutsceneAudioTimeline.Voice
```

Ein hörbarer Klang.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Name |
| `offset` | `double` | Position im Klang in Sekunden |
| `gain` | `float` | Pegel mit Hüllkurve |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Voice(String id, double offset, float gain)` | – | `id`<br>`offset`<br>`gain` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `double offset()` | – | – | – | – |
| `float gain()` | – | – | – | – |

## `DcBlocker`

```text
final class DcBlocker implements DspNode
```

Entfernt Gleichanteil und Rumpeln unter 20 Hz (Butterworth-Hochpass zweiter Ordnung, `#2103`); gehört vor Dynamik- und Hallstufen. Allokationsfrei.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CUTOFF_HZ` | `float` | `20.0` | Grenzfrequenz in Hz. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DcBlocker(float sampleRate)` | Erzeugt den Filter. | `sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void reset()` | Setzt den Filterzustand zurück. | – | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `DeEsser`

```text
final class DeEsser implements DspNode
```

De-Esser (`#2139`): trennt bei 4 kHz in zwei Bänder und senkt Zischlaute im oberen um rund 6 dB ab, solange sie das Signal beherrschen. Vokale bleiben unverändert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeEsser(float sampleRate)` | Erzeugt den Knoten. | `sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `DistanceAttenuationCurve`

```text
final class DistanceAttenuationCurve
```

Konfigurierbare Distanz-Dämpfungskurve als vorberechnete Lookup-Tabelle (`#2034`). Ersetzt die starren OpenAL-Distanzmodelle durch eine monotone kubische Spline- oder kubische Bezier-Kurve (Distanz in m → lineare Verstärkung). Die Abfrage `gainAt(double)` ist allokationsfrei.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LUT_SIZE` | `int` | `1024` | Anzahl Stützstellen der Lookup-Tabelle. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DistanceAttenuationCurve ofSpline(double[] distances, double[] gains)` | Baut die Kurve aus Stützpunkten mit monotoner kubischer Hermite-Interpolation (Fritsch-Carlson, kein Überschwingen). | `distances`: streng aufsteigende Distanzen in m, erste = 0<br>`gains`: lineare Verstärkung je Distanz (`>= 0`) | Kurve | `IllegalArgumentException`: bei ungültigen Stützpunkten |
| `static DistanceAttenuationCurve ofBezier(double[] x, double[] y)` | Baut die Kurve aus einer kubischen Bezier-Kurve; die x-Koordinaten (Distanzen) der Kontrollpunkte müssen nicht-fallend sein, `p0` liegt bei Distanz 0. | `x`: Distanzen der vier Kontrollpunkte in m (`x[0] == 0`)<br>`y`: lineare Verstärkungen der vier Kontrollpunkte | Kurve | `IllegalArgumentException`: bei ungültigen Kontrollpunkten |
| `float gainAt(double distance)` | Liefert die lineare Verstärkung bei einer Distanz (linear zwischen Tabellenwerten; jenseits der letzten Stützstelle konstant). | `distance`: Distanz in m | lineare Verstärkung `>= 0` | – |
| `double maxDistance()` | Liefert die größte Stützdistanz. | – | Distanz in m | – |
| `float[] table()` | Liefert eine Kopie der Lookup-Tabelle. | – | `LUT_SIZE` Verstärkungswerte | – |

## `DopplerProcessor`

```text
final class DopplerProcessor
```

Doppler-Tonhöhenfaktor aus den Bewegungen von Quelle und Hörer (`#2054`). Geschwindigkeiten werden tiefpassgeglättet und unter Schallgeschwindigkeit begrenzt; unmögliche Sprünge (Teleport, Spawn) zählen nicht als Bewegung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SPEED_OF_SOUND` | `double` | `343.0` | Schallgeschwindigkeit in Luft in m/s. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DopplerProcessor()` | Erzeugt eine neue Instanz. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float update(Vector3fc source, Vector3fc listener, double dt)` | Übernimmt neue Positionen. | `source`: Quellposition in m<br>`listener`: Hörerposition in m<br>`dt`: vergangene Zeit in s | Wiedergabegeschwindigkeit (1 = unverändert) | – |
| `void reset()` | Vergisst den Bewegungszustand (z. B. bei Szenenwechsel). | – | – | – |

## `DspNode`

```text
interface DspNode
```

Modularer DSP-Knoten eines `AudioGraphCompiler`-Graphen (`#2022`). Implementierungen müssen `process(float[], float[], int)` und `setParameter(int, float)` allokationsfrei halten, da beide auf dem High-Priority-Render-Thread (`AudioRenderThread`) laufen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[] input, float[] output, int frames)` | Verarbeitet einen Block: `input` enthält die Summe aller Vorgänger-Ausgaben (bei Quellknoten nur Nullen), `output` wird vollständig überschrieben. | `input`: summierter Eingangspuffer (nur lesen)<br>`output`: Ausgangspuffer des Knotens<br>`frames`: Anzahl gültiger Frames im Block | – | – |
| `void setParameter(int paramId, float value)` | Setzt einen knotenspezifischen Parameter (z. B. Gain, Frequenz, Cutoff). | `paramId`: knotenspezifische Parameter-ID<br>`value`: neuer Wert | – | – |
| `float getParameter(int paramId)` | Liefert den aktuellen Wert eines Parameters (für Tests und Inspektoren). | `paramId`: knotenspezifische Parameter-ID | aktueller Wert oder `NaN`, wenn der Parameter unbekannt ist | – |

## `DspNodes`

```text
final class DspNodes
```

Allokationsfreie Standard-`DspNode`-Implementierungen für den Audio-Graphen (`#2022`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PARAM_GAIN` | `int` | `0` | Parameter-ID für lineare Verstärkung (`Gain`, `SoftClip`). |
| `PARAM_FREQUENCY` | `int` | `1` | Parameter-ID für Frequenz in Hz (`SineOscillator`) bzw. Cutoff (`Lowpass`). |

## `DspNodes.Gain`

```text
static final class DspNodes.Gain implements DspNode
```

Lineare Verstärkung bzw. Summierknoten (mehrere Eingänge werden vom Graphen summiert).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Gain(float gain)` | Erzeugt einen Gain-Knoten. | `gain`: lineare Startverstärkung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `DspNodes.Lowpass`

```text
static final class DspNodes.Lowpass implements DspNode
```

Biquad-Tiefpass (RBJ-Kochbuch, Direct Form II Transposed) mit zur Laufzeit änderbarem Cutoff; Koeffizienten werden auf dem Render-Thread allokationsfrei neu berechnet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Lowpass(float sampleRate, float cutoffHz, float q)` | Erzeugt einen Tiefpass. | `sampleRate`: Abtastrate in Hz<br>`cutoffHz`: Grenzfrequenz in Hz<br>`q`: Güte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `DspNodes.SineOscillator`

```text
static final class DspNodes.SineOscillator implements DspNode
```

Sinus-Oszillator mit Phasenakkumulator (Quellknoten, ignoriert den Eingang).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SineOscillator(float sampleRate, float frequencyHz, float amplitude)` | Erzeugt einen Oszillator. | `sampleRate`: Abtastrate in Hz<br>`frequencyHz`: Startfrequenz in Hz<br>`amplitude`: lineare Amplitude | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `DspNodes.SoftClip`

```text
static final class DspNodes.SoftClip implements DspNode
```

Weicher `tanh`-Sättiger mit Eingangsverstärkung (Master-Schutz).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SoftClip(float drive)` | Erzeugt einen Soft-Clipper. | `drive`: lineare Eingangsverstärkung vor der Sättigung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `EarlyReflections`

```text
final class EarlyReflections
```

Erstreflexionen 1. und 2. Ordnung eines quaderförmigen Raums nach der Spiegelquellen-Methode (`#2056`). Die Abgriffe liegen vor dem diffusen Nachhall; Verzögerungen zählen ab dem Direktschall.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<EarlyReflections.Tap> compute(Vector3fc room, Vector3fc source, Vector3fc listener, double reflection)` | Berechnet die Abgriffe. Der Raum reicht vom Ursprung bis `room`; der Hörer blickt in Richtung -z. | `room`: Kantenlängen in m<br>`source`: Quelle im Raum<br>`listener`: Hörer im Raum<br>`reflection`: Reflexionsfaktor der Wände (0–1) | Abgriffe, nach Verzögerung sortiert | – |
| `static void render(List<EarlyReflections.Tap> taps, float[] mono, float sampleRate, float[] left, float[] right)` | Addiert die Reflexionen eines Monosignals auf einen Stereoausgang. | `taps`: Abgriffe<br>`mono`: Eingang<br>`sampleRate`: Abtastrate in Hz<br>`left`: linker Ausgang, mindestens so lang wie der Eingang<br>`right`: rechter Ausgang | – | – |

## `EarlyReflections.Tap`

```text
static final record EarlyReflections.Tap
```

Ein Abgriff.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `delaySeconds` | `double` | Verzögerung gegenüber dem Direktschall |
| `gain` | `float` | Pegel relativ zum Direktschall |
| `pan` | `float` | Richtung von -1 (links) bis 1 (rechts) |
| `order` | `int` | Zahl der Wandberührungen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Tap(double delaySeconds, float gain, float pan, int order)` | – | `delaySeconds`<br>`gain`<br>`pan`<br>`order` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double delaySeconds()` | – | – | – | – |
| `float gain()` | – | – | – | – |
| `float pan()` | – | – | – | – |
| `int order()` | – | – | – | – |

## `EdgeDiffraction`

```text
final class EdgeDiffraction implements DspNode
```

Beugung um eine Kante (`#2120`) nach der Schneidenformel von Maekawa (nicht UTD): je tiefer die Quelle im Schallschatten liegt und je höher die Frequenz, desto stärker die Dämpfung. Parameter `{@value #SHADOW}`: Winkel in den Schatten hinein in Grad (`0` = freie Sicht). Drei Bänder mit Trennung bei 500 Hz und 4 kHz.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SHADOW` | `int` | `0` | Parameter: Beugungswinkel in Grad. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EdgeDiffraction(float sampleRate)` | Erzeugt den Knoten. | `sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double gain(double shadowDegrees, double hz)` | Pegel einer Frequenz im Schatten einer Kante. | `shadowDegrees`: Beugungswinkel<br>`hz`: Frequenz | linearer Faktor, 1 bei freier Sicht | – |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `EfxSlotRouter`

```text
final class EfxSlotRouter
```

Multi-Slot-EFX-Auxiliary-Send-Router (`#2040`). Verteilt die Hall-Zonen, in denen sich eine 3D-Quelle gerade befindet, auf bis zu `{@value #MAX_SLOTS}` parallele `AL_EFFECTSLOT`-Instanzen (Auxiliary Sends). Die Zonengewichte werden auf Summe 1 normiert und als Gleichleistungs-Sendepegel `sqrt(w)` multipliziert mit dem Zonen-Hallpegel angelegt. Dadurch bleibt die summierte Hallleistung beim Überblenden zweier Zonen (z. B. beim Durchschreiten einer Tür) konstant, ohne dass ein Pegeleinbruch (lineare Blende) oder -buckel (Addition korrelierter Pegel) entsteht. Jede Zone behält, solange sie aktiv ist, ihren Slot, damit der Treiber keine Effektparameter umschalten muss. Sind mehr als `{@value #MAX_SLOTS}` Zonen aktiv, bleiben nur die `{@value #MAX_SLOTS}` stärksten erhalten (Renormierung). Die Klasse ist treiberunabhängig: Sendepegel werden über `SendSink` ausgegeben; ein OpenAL-Backend übersetzt sie in `alSource3i(AL_AUXILIARY_SEND_FILTER)` bzw. `AL_EFFECTSLOT_GAIN`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_SLOTS` | `int` | `4` | Maximale Zahl paralleler Effekt-Slots je Quelle. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EfxSlotRouter()` | Erzeugt einen Router ohne registrierte Zonen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `EfxSlotRouter registerZone(String zoneId, float reverbLevel)` | Registriert eine Hall-Zone. | `zoneId`: Zonenname<br>`reverbLevel`: Hallpegel der Zone (linear, `>= 0`) | dieser Router | – |
| `List<EfxSlotRouter.SlotSend> route(Map<String, Float> weights, EfxSlotRouter.SendSink sink)` | Berechnet die Slot-Pegel für die aktuellen Zonengewichte und gibt sie an die Senke aus. | `weights`: Gewichte je Zone (beliebige Skala, werden normiert); unbekannte Zonen sind ein Fehler<br>`sink`: Senke, die für alle `{@value #MAX_SLOTS}` Slots aufgerufen wird (freie Slots mit Pegel 0) | die belegten Slots | – |
| `static Map<String, Float> doorBlend(String zoneA, String zoneB, double pos, double start, double end)` | Gewichte für das Durchschreiten einer Tür zwischen zwei Zonen (glatte Hermite-Blende). | `zoneA`: Zone vor der Tür<br>`zoneB`: Zone hinter der Tür<br>`pos`: aktuelle Position entlang der Gehachse<br>`start`: Beginn der Blendstrecke (Position, ab der `zoneB` hörbar wird)<br>`end`: Ende der Blendstrecke (ab hier nur noch `zoneB`) | Gewichte `zoneA -> 1 - s`, `zoneB -> s` | – |

## `EfxSlotRouter.SendSink`

```text
static interface EfxSlotRouter.SendSink
```

Ausgabe-SPI für berechnete Sendepegel.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setSend(int slot, String zoneId, float gain)` | Setzt den Sendepegel eines Slots. | `slot`: Slot-Index `0 .. MAX_SLOTS - 1`<br>`zoneId`: Zone, deren Hall der Slot trägt, oder `null` bei freiem Slot<br>`gain`: linearer Sendepegel `>= 0` | – | – |

## `EfxSlotRouter.SlotSend`

```text
static final record EfxSlotRouter.SlotSend
```

Berechneter Sendepegel eines Slots.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `slot` | `int` | Slot-Index |
| `zoneId` | `String` | Zone des Slots |
| `gain` | `float` | linearer Sendepegel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SlotSend(int slot, String zoneId, float gain)` | – | `slot`<br>`zoneId`<br>`gain` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int slot()` | – | – | – | – |
| `String zoneId()` | – | – | – | – |
| `float gain()` | – | – | – | – |

## `EnvelopeFollower`

```text
final class EnvelopeFollower implements DspNode
```

Hüllkurvenfolger mit getrenntem Attack und Release (`#2067`); Ausgabe ist der geglättete Betrag des Eingangs. Allokationsfrei.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EnvelopeFollower(float sampleRate, double attackSeconds, double releaseSeconds)` | Erzeugt den Folger. | `sampleRate`: Abtastrate in Hz<br>`attackSeconds`: Zeitkonstante beim Anstieg<br>`releaseSeconds`: Zeitkonstante beim Abfall | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float next(float x)` | Verarbeitet ein Sample. | `x`: Eingang | aktuelle Hüllkurve | – |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `ExpressionCoupler`

```text
final class ExpressionCoupler
```

Leitet aus Stimm-Energie und Tonhöhe Augenbrauen-Impulse für betonte Silben ab (`#2128`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, Float> live2d(List<ExpressionCoupler.Impulse> impulses, double seconds)` | Rig-Parameter der Augenbrauen zu einem Zeitpunkt: jeder Impuls hebt sie und klingt in 0,3 s ab. | `impulses`: Impulse aus `impulses(float[], int)`<br>`seconds`: Wiedergabezeit | `ParamBrowLY` und `ParamBrowRY`, je `0..1` | – |
| `static List<ExpressionCoupler.Impulse> impulses(float[] voice, int sampleRate)` | Sucht Betonungen: lokale Energiespitzen, die deutlich über dem Mittel der stimmhaften Abschnitte liegen. | `voice`: Mono-Aufnahme<br>`sampleRate`: Abtastrate in Hz | Impulse in Zeitfolge | – |

## `ExpressionCoupler.Impulse`

```text
static final record ExpressionCoupler.Impulse
```

Impuls für das Rig.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `seconds` | `double` | Zeitpunkt in der Aufnahme |
| `strength` | `float` | `0..1` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Impulse(double seconds, float strength)` | – | `seconds`<br>`strength` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double seconds()` | – | – | – | – |
| `float strength()` | – | – | – | – |

## `FdnReverb`

```text
final class FdnReverb implements DspNode
```

Algorithmischer Hall aus acht rückgekoppelten Verzögerungen mit orthogonaler Matrix, der sich einfrieren lässt (`#2196`). Eingefroren ist die Rückkopplung genau `1`: der Hallteppich bleibt pegelstabil.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FdnReverb(float sampleRate)` | Erzeugt den Hall. | `sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setFrozen(boolean value)` | Friert den Hall ein oder taut ihn auf. | `value`: `true` hält den Teppich, neuer Eingang wird ignoriert | – | – |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | Parameter 0: Rückkopplung `0..0.98`. | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `FmSynth`

```text
final class FmSynth
```

Polyphoner FM-Synthesizer (Phasenmodulation) mit vier Operatoren, acht Verschaltungen, Verstimmung, Tastatur-Skalierung und Rückkopplung auf Operator 1 (`#2070`). Sinus aus einer Tabelle, Hüllkurven in Steuerblöcken, nach der Konstruktion allokationsfrei.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FmSynth(float sampleRate, FmSynth.Patch patch, int polyphony)` | Erzeugt den Synthesizer. | `sampleRate`: Abtastrate in Hz<br>`patch`: Klang<br>`polyphony`: Zahl der Stimmen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void noteOn(int note, float velocity)` | Schlägt eine Note an; bei voller Polyphonie ersetzt sie die älteste. | `note`: MIDI-Note<br>`velocity`: Anschlag 0–1 | – | – |
| `void noteOff(int note)` | Lässt eine Note los. | `note`: MIDI-Note | – | – |
| `int activeVoices()` | Zahl klingender Stimmen. | – | Anzahl | – |
| `void render(float[] out, int frames)` | Rendert alle Stimmen. | `out`: Ausgang, wird überschrieben<br>`frames`: Anzahl Frames | – | – |

## `FmSynth.Operator`

```text
static final record FmSynth.Operator
```

Ein Operator.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ratio` | `float` | Frequenzverhältnis zur Note |
| `detuneCents` | `float` | Verstimmung in Cent |
| `level` | `float` | Ausgangspegel bzw. Modulationsindex in Perioden |
| `attack` | `float` | Anstiegszeit in s |
| `decay` | `float` | Abfallzeit in s |
| `sustain` | `float` | Haltepegel (0–1) |
| `release` | `float` | Ausklingzeit in s |
| `keyScale` | `float` | Pegeländerung je Oktave über C4 (negativ = hohe Noten leiser) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Operator(float ratio, float detuneCents, float level, float attack, float decay, float sustain, float release, float keyScale)` | – | `ratio`<br>`detuneCents`<br>`level`<br>`attack`<br>`decay`<br>`sustain`<br>`release`<br>`keyScale` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float ratio()` | – | – | – | – |
| `float detuneCents()` | – | – | – | – |
| `float level()` | – | – | – | – |
| `float attack()` | – | – | – | – |
| `float decay()` | – | – | – | – |
| `float sustain()` | – | – | – | – |
| `float release()` | – | – | – | – |
| `float keyScale()` | – | – | – | – |

## `FmSynth.Patch`

```text
static final record FmSynth.Patch
```

Klang.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `algorithm` | `int` | Verschaltung 0–7 |
| `feedback` | `float` | Rückkopplung von Operator 1 in Perioden |
| `operators` | `FmSynth.Operator[]` | genau vier Operatoren |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Patch(int algorithm, float feedback, FmSynth.Operator[] operators)` | – | `algorithm`<br>`feedback`<br>`operators` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FmSynth.Patch electricPiano()` | Elektrisches Klavier. | – | Preset | – |
| `static FmSynth.Patch bass()` | Bass. | – | Preset | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int algorithm()` | – | – | – | – |
| `float feedback()` | – | – | – | – |
| `FmSynth.Operator[] operators()` | – | – | – | – |

## `FoleyRustle`

```text
final class FoleyRustle implements DspNode
```

Kleidungs- und Rüstungsgeräusch aus der Bewegungsgeschwindigkeit (`#2200`). Parameter `{@value #SPEED}`: m/s des Knochens. Bei Stillstand ist nach höchstens 120 ms völlige Ruhe. Quelle ohne Eingang.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SPEED` | `int` | `0` | Parameter: Geschwindigkeit. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FoleyRustle(float sampleRate, boolean armor)` | Erzeugt das Geräusch. | `sampleRate`: Abtastrate in Hz<br>`armor`: `true` für metallisch hell, sonst Stoff | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `ForcedAligner`

```text
final class ForcedAligner
```

Forced-Alignment von Dialogtext gegen Sprach-Audio (`#2044`). Der Text wird per `GermanG2p` in Phoneme zerlegt. Aus dem Audio werden 10-ms-Frames mit mittlerer spektraler Leistungsdichte in `{@value #BANDS}` Mel-Bändern (dB, relativ zum 95-%-Perzentil der Bandmaxima) extrahiert. Jedes Phonem besitzt einen analytischen Spektralprototyp (Formantresonanzen, Rauschgrenzen, Pegel aus `Phoneme`); Verschlusslaute bestehen aus Verschluss- und Burst-Zustand, zwischen Wörtern liegt eine optionale Pause. Ein Viterbi-Durchlauf über die links-nach-rechts-Zustandskette (Mindestdauern als Knotenketten, quadratische dB-Distanz als Emissionskosten) liefert die Zeitgrenzen. Aus den Phonemspans werden Wort- und Silbenspans abgeleitet (Silbenkerne nach `GermanG2p#syllableStarts`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BANDS` | `int` | `20` | Zahl der Mel-Bänder. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ForcedAligner()` | Erzeugt einen Aligner (zustandslos, wiederverwendbar). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ForcedAligner.Alignment align(String text, float[] audio, int sampleRate)` | Richtet Text und Audio aus. | `text`: Dialogtext<br>`audio`: Mono-Audio<br>`sampleRate`: Abtastrate in Hz | Alignment | – |

## `ForcedAligner.Alignment`

```text
static final record ForcedAligner.Alignment
```

Ergebnis des Alignments.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `words` | `List<ForcedAligner.WordSpan>` | Wortspans |
| `syllables` | `List<ForcedAligner.SyllableSpan>` | Silbenspans |
| `phonemes` | `List<ForcedAligner.PhonemeSpan>` | Phonemspans |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Alignment(List<ForcedAligner.WordSpan> words, List<ForcedAligner.SyllableSpan> syllables, List<ForcedAligner.PhonemeSpan> phonemes)` | – | `words`<br>`syllables`<br>`phonemes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<ForcedAligner.WordSpan> words()` | – | – | – | – |
| `List<ForcedAligner.SyllableSpan> syllables()` | – | – | – | – |
| `List<ForcedAligner.PhonemeSpan> phonemes()` | – | – | – | – |

## `ForcedAligner.PhonemeSpan`

```text
static final record ForcedAligner.PhonemeSpan
```

Zeitspan eines Phonems.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `phoneme` | `Phoneme` | Phonem |
| `wordIndex` | `int` | Index des Wortes im Text |
| `startSec` | `double` | Beginn in Sekunden |
| `endSec` | `double` | Ende in Sekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhonemeSpan(Phoneme phoneme, int wordIndex, double startSec, double endSec)` | – | `phoneme`<br>`wordIndex`<br>`startSec`<br>`endSec` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Phoneme phoneme()` | – | – | – | – |
| `int wordIndex()` | – | – | – | – |
| `double startSec()` | – | – | – | – |
| `double endSec()` | – | – | – | – |

## `ForcedAligner.SyllableSpan`

```text
static final record ForcedAligner.SyllableSpan
```

Zeitspan einer Silbe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `wordIndex` | `int` | Index des Wortes |
| `startSec` | `double` | Beginn in Sekunden |
| `endSec` | `double` | Ende in Sekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SyllableSpan(int wordIndex, double startSec, double endSec)` | – | `wordIndex`<br>`startSec`<br>`endSec` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int wordIndex()` | – | – | – | – |
| `double startSec()` | – | – | – | – |
| `double endSec()` | – | – | – | – |

## `ForcedAligner.WordSpan`

```text
static final record ForcedAligner.WordSpan
```

Zeitspan eines Wortes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Wort |
| `startSec` | `double` | Beginn in Sekunden |
| `endSec` | `double` | Ende in Sekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WordSpan(String text, double startSec, double endSec)` | – | `text`<br>`startSec`<br>`endSec` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `double startSec()` | – | – | – | – |
| `double endSec()` | – | – | – | – |

## `ForcedAlignment`

```text
final class ForcedAlignment
```

`#2689`: Wort-Zeitstempel aus Montreal Forced Aligner (`TextGrid` oder JSON) und WhisperX (JSON), damit der Typewriter der Sprachausgabe folgt. Die Datei liegt neben der Aufnahme als `name.TextGrid` oder `name.words.json`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ForcedAlignment.Word> parseTextGrid(String content)` | Liest die Wortspur eines `TextGrid` im langen Format. | `content`: Dateiinhalt | Wörter ohne Pausen | – |
| `static List<ForcedAlignment.Word> parseJson(String json)` | Liest WhisperX (`word_segments` oder `segments[].words`) und MFA (`tiers.words.entries`). | `json`: Dateiinhalt | Wörter mit Zeitstempel | `RuntimeException`: bei ungültigem JSON |
| `static List<ForcedAlignment.Word> forVoice(Path voice)` | Lädt die Zeitstempel neben einer Aufnahme. | `voice`: Pfad der Audiodatei | Wörter, leer ohne lesbare Datei | – |
| `static double[] charTimes(String plain, List<ForcedAlignment.Word> words)` | Verteilt die Wortzeiten auf die Zeichen des angezeigten Textes. Ein Wort erscheint bei seinem Beginn Zeichen für Zeichen bis zum nächsten Wort, höchstens 30 ms je Zeichen. | `plain`: Text ohne Auszeichnungen<br>`words`: Zeitstempel in Sprechreihenfolge | Zeit je Zeichen in Sekunden, `null`, wenn die Wörter nicht zum Text passen | – |

## `ForcedAlignment.Word`

```text
static final record ForcedAlignment.Word
```

Ein gesprochenes Wort.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Wort |
| `start` | `double` | Beginn in Sekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Word(String text, double start)` | – | `text`<br>`start` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `double start()` | – | – | – | – |

## `FormantShifter`

```text
final class FormantShifter
```

Verschiebt die Klangfarbe einer Stimme bei gleicher Grundfrequenz (`#2110`): Die spektrale Einhüllende wird über das Cepstrum abgetrennt und gestreckt oder gestaucht, die Obertöne bleiben an ihrem Platz.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] shift(float[] in, int sampleRate, double factor)` | Verschiebt die Formanten. | `in`: Monosignal<br>`sampleRate`: Abtastrate in Hz<br>`factor`: Faktor der Formantfrequenzen, etwa 0,85 für -15 % | Signal gleicher Länge | – |

## `FormantVisemeClassifier`

```text
final class FormantVisemeClassifier
```

Klassifiziert LPC-Formanten in Preston-Blair-Mundformen (`#2043`). Entscheidungsfolge je Frame: (1) Stille unter `SILENCE_RMS` ergibt `Viseme#REST`; (2) stimmlose Frames (hohe Nulldurchgangsrate) ergeben `Viseme#FV` (weiches Rauschen) bzw. `Viseme#ETC` (scharfes Zischen); (3) leise stimmhafte Frames mit fast ausschließlich tiefer Energie ergeben `Viseme#MBP` (Verschlussmurmeln), leise Frames mit F1 &lt; 420 Hz und F2 zwischen 1000 und 1700 Hz `Viseme#L`, mit tiefem F2 `Viseme#WQ`; (4) laute stimmhafte Frames werden dem Vokal-Prototyp mit den geringsten Zuordnungskosten (log-Frequenzabstand zu den LPC-Polen bei gleichzeitig geschätzter Vokaltrakt-Skalierung) einer der Mundformen `AI`, `E`, `O`, `U` zugeordnet. Die Pegelschwellen setzen eine auf voiced RMS ≈ 0,1 normierte Eingabe voraus.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SILENCE_RMS` | `double` | `0.003` | RMS unter dieser Schwelle gilt als Ruhe. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FormantVisemeClassifier()` | Erzeugt einen Klassifikator (zustandslos). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Viseme classifySegment(float[] samples, int offset, int length, int sampleRate)` | Klassifiziert ein Segment (z. B. einen isolierten Vokal) per Mehrheitsentscheid über überlappende 32-ms-Frames (Hop 8 ms); das macht die Entscheidung robust gegen einzelne fehlgeschätzte LPC-Pole. | `samples`: Signal<br>`offset`: Startindex<br>`length`: Länge in Samples<br>`sampleRate`: Abtastrate in Hz | häufigste Mundform der Frames | – |
| `Viseme classify(LpcFormantAnalyzer.Formants f)` | Klassifiziert einen Frame. | `f`: Analyseergebnis von `LpcFormantAnalyzer#analyze` | Mundform | – |

## `GermanG2p`

```text
final class GermanG2p
```

Regelbasierte deutsche Grapheme-zu-Phonem-Umsetzung und Silbentrennung (`#2044`). Der Regelsatz deckt Digraphen/Trigraphen (sch, ch, ck, ng, nk, ph, qu, tz, tsch, ie, ei, eu/äu, au), Umlaute, Dehnungs-h, s-Stimmhaftigkeit, Auslautverhärtung, Schwa-Endungen (-e, -en, -er) und die Kurz-/Langvokal-Regel (Vokal vor mehreren Konsonanten ist kurz) ab. Ausnahmewörter (Fremdwörter, Eigennamen) werden nicht erkannt. Diphthonge werden in zwei Phoneme zerlegt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<GermanG2p.Word> convert(String text)` | Wandelt einen Text in Wörter mit Phonemfolgen. Satzzeichen trennen Wörter. | `text`: Dialogtext | Wörter in Textreihenfolge | – |
| `static List<Integer> syllableStarts(List<Phoneme> phonemes)` | Teilt die Phonemfolge eines Wortes in Silben (Onset-Maximierung mit einfacher Onset-Liste). | `phonemes`: Phonemfolge eines Wortes | Silbengrenzen als Startindizes der Silben (erste ist 0), leer bei Wort ohne Vokal | – |

## `GermanG2p.Word`

```text
static final record GermanG2p.Word
```

Ein Wort mit Phonemen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Schreibweise (kleingeschrieben) |
| `phonemes` | `List<Phoneme>` | Phonemfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Word(String text, List<Phoneme> phonemes)` | – | `text`<br>`phonemes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `List<Phoneme> phonemes()` | – | – | – | – |

## `GrainCloud`

```text
final class GrainCloud implements DspNode
```

Granularsynthese mit Einfrieren (`#2114`): spielt überlappende Hann-Körner aus den letzten Sekunden des Eingangs; eingefroren entsteht eine stehende Fläche. Parameter: `{@value #FREEZE}` (0/1), `{@value #GRAIN_MS}` (5–200 ms), `{@value #SCATTER}` (0–1), `{@value #PITCH_JITTER}` (Halbtöne).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FREEZE` | `int` | `0` | Parameter: Aufnahme anhalten. |
| `GRAIN_MS` | `int` | `1` | Parameter: Kornlänge in Millisekunden. |
| `SCATTER` | `int` | `2` | Parameter: Streuung der Startposition. |
| `PITCH_JITTER` | `int` | `3` | Parameter: zufällige Verstimmung in Halbtönen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GrainCloud(float sampleRate)` | Erzeugt den Knoten mit einer Sekunde Vorrat. | `sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `HoaDecoder`

```text
final class HoaDecoder
```

Ambisonics dritter Ordnung (`#2112`): 16 Kanäle in ACN-Reihenfolge mit SN3D-Normierung, dekodiert auf 32 virtuelle Lautsprecher (vier Gauß-Legendre-Ringe zu je acht) mit max-rE-Gewichtung. X zeigt nach vorn, Y nach links, Z nach oben; Azimut positiv nach links.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CHANNELS` | `int` | `16` | Kanäle dritter Ordnung. |
| `SPEAKERS` | `int` | `32` | Virtuelle Lautsprecher. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HoaDecoder(int order)` | Erzeugt einen Decoder. | `order`: genutzte Ordnung `1..3` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double azimuth(int speaker)` | Richtung eines Lautsprechers. | `speaker`: `0..31` | Azimut in Grad | – |
| `static double elevation(int speaker)` | Höhe eines Lautsprechers. | `speaker`: `0..31` | Elevation in Grad | – |
| `static double[] harmonics(double azimuthDeg, double elevationDeg)` | Kugelfunktionen einer Richtung; zugleich die Kodier-Faktoren einer Punktquelle. | `azimuthDeg`: Grad<br>`elevationDeg`: Grad | 16 Werte | – |
| `void decode(float[][] bformat, float[][] speakers, int frames)` | Dekodiert einen Block auf die Lautsprecher. | `bformat`: mindestens `(order+1)²` Kanäle<br>`speakers`: 32 Ausgänge, werden überschrieben<br>`frames`: Anzahl Frames | – | – |
| `static void binaural(float[][] speakers, BinauralRenderer[] renderers, float[] left, float[] right, int frames)` | Binaurale Wiedergabe über die virtuellen Lautsprecher. | `speakers`: Ergebnis von `decode`<br>`renderers`: je Lautsprecher ein eigener Renderer<br>`left`: linker Ausgang, wird überschrieben<br>`right`: rechter Ausgang, wird überschrieben<br>`frames`: Anzahl Frames | – | – |

## `ImpactSoundMapper`

```text
final class ImpactSoundMapper
```

Formt aus einem einzigen Aufprallklang je nach Stoßimpuls leichte und schwere Varianten (`#2099`): Ein schwerer Stoß ist lauter, tiefer, basslastiger und heller.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ImpactSoundMapper.Impact map(double impulseNs)` | Bildet den Impuls logarithmisch auf die Wiedergabewerte ab. | `impulseNs`: Stoßimpuls in Ns | Werte | – |
| `static float[] render(float[] cue, float sampleRate, double impulseNs)` | Rendert eine Variante. | `cue`: Mono-Klang<br>`sampleRate`: Abtastrate in Hz<br>`impulseNs`: Stoßimpuls in Ns | neues Signal | – |

## `ImpactSoundMapper.Impact`

```text
static final record ImpactSoundMapper.Impact
```

Wiedergabewerte.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `gain` | `float` | lineare Lautstärke |
| `pitch` | `float` | Wiedergabegeschwindigkeit |
| `cutoffHz` | `float` | Helligkeit (Tiefpass) |
| `bassDb` | `float` | Anhebung unter 200 Hz |
| `attackDb` | `float` | Anhebung der Attacke |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Impact(float gain, float pitch, float cutoffHz, float bassDb, float attackDb)` | – | `gain`<br>`pitch`<br>`cutoffHz`<br>`bassDb`<br>`attackDb` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float gain()` | – | – | – | – |
| `float pitch()` | – | – | – | – |
| `float cutoffHz()` | – | – | – | – |
| `float bassDb()` | – | – | – | – |
| `float attackDb()` | – | – | – | – |

## `KarplusStrong`

```text
final class KarplusStrong
```

Physikalisches Modell für Klingen, Saiten und Holz nach Karplus-Strong (`#2116`): ein Rauschimpuls kreist in einer gedämpften Verzögerungsleitung. Die Grundfrequenz folgt der Länge des schwingenden Körpers.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double frequencyFor(double lengthMeters)` | Grundfrequenz eines Körpers. | `lengthMeters`: Länge | Hz, umgekehrt proportional zur Länge | – |
| `static float[] strike(double lengthMeters, double decaySeconds, double brightness, int sampleRate, long seed)` | Erzeugt einen Anschlag. | `lengthMeters`: Länge des Körpers, z. B. der Klinge<br>`decaySeconds`: Zeit bis -60 dB<br>`brightness`: `0` dumpf (Holz) bis `1` hell (Metall)<br>`sampleRate`: Abtastrate in Hz<br>`seed`: Variiert den Anschlag reproduzierbar | Mono-Signal in `[-1, 1]` | – |

## `LagrangeResampler`

```text
final class LagrangeResampler
```

Kubische 4-Punkt-Lagrange-Interpolation für Sub-Sample-genaues Resampling (`#2023`). Wird von der `StemClock`-Driftkorrektur genutzt, um Stems mit minimal veränderter Rate (Micro-Adjustments im ppm-Bereich) ohne hörbare Artefakte abzuspielen. Alle Methoden sind allokationsfrei.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float sample(float[] source, double position, boolean loop)` | Interpoliert `source` an einer fraktionalen Position. | `source`: Mono-Samples<br>`position`: Position in Samples (darf fraktional sein)<br>`loop`: `true`: zyklische Indizierung, sonst Nullen außerhalb des Puffers | interpolierter Wert | – |
| `static double resampleBlock(float[] source, double startPosition, double step, float[] out, int frames, boolean loop)` | Resampelt einen Block mit konstanter Schrittweite. | `source`: Mono-Quellsamples<br>`startPosition`: Startposition in Quellsamples<br>`step`: Quellsamples pro Ausgabesample (1.0 = unverändert)<br>`out`: Ausgabepuffer<br>`frames`: Anzahl zu erzeugender Frames<br>`loop`: zyklische Indizierung | Position nach dem letzten erzeugten Frame | – |

## `Lfo`

```text
final class Lfo implements DspNode
```

Niederfrequenz-Oszillator als Steuersignal-Quelle (`#2067`), Ausgabe in `[-1, 1]`. Ignoriert den Eingang, allokationsfrei.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PARAM_RATE` | `int` | `0` | Parameter-ID für die Frequenz in Hz. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Lfo(float sampleRate, Lfo.Shape shape, float rateHz, long seed)` | Erzeugt den Oszillator. | `sampleRate`: Abtastrate in Hz<br>`shape`: Wellenform<br>`rateHz`: Frequenz in Hz<br>`seed`: Startwert für Sample &amp; Hold | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `Lfo.Shape`

```text
static final enum Lfo.Shape
```

Wellenform.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SINE` | Sinus. |
| `SAMPLE_AND_HOLD` | Zufallswert je Periode (Sample &amp; Hold). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Lfo.Shape[] values()` | – | – | – | – |
| `static Lfo.Shape valueOf(String name)` | – | `name` | – | – |

## `LipSyncAnalyzer`

```text
final class LipSyncAnalyzer
```

Envelope-following lip-sync analyzer converting real-time voice RMS amplitude into smoothed mouth openness in `[0, 1]` and discrete `MouthShape` states for character sprite animation.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_ATTACK_SECONDS` | `double` | `0.025` | Default attack smoothing time constant in seconds (fast mouth opening). |
| `DEFAULT_RELEASE_SECONDS` | `double` | `0.12` | Default release smoothing time constant in seconds (smooth mouth closing). |
| `DEFAULT_NOISE_FLOOR_RMS` | `float` | `0.01` | Default RMS noise gate below which target openness is `0`. |
| `DEFAULT_MAX_RMS` | `float` | `0.5` | Default RMS saturation level mapped to full `1.0f` target openness. |
| `DEFAULT_HALF_OPEN_THRESHOLD` | `float` | `0.08` | Default openness threshold separating `MouthShape#CLOSED` and `MouthShape#HALF_OPEN`. |
| `DEFAULT_OPEN_THRESHOLD` | `float` | `0.45` | Default openness threshold separating `MouthShape#HALF_OPEN` and `MouthShape#OPEN`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LipSyncAnalyzer()` | Creates a `LipSyncAnalyzer` with blueprint-tuned attack/release smoothing and thresholds. | – | – |
| `LipSyncAnalyzer(double attackSeconds, double releaseSeconds, float halfOpenThreshold, float openThreshold)` | Creates a `LipSyncAnalyzer` with custom attack/release time constants and shape thresholds. | `attackSeconds`: attack time constant in seconds (`>= 0`)<br>`releaseSeconds`: release time constant in seconds (`>= 0`)<br>`halfOpenThreshold`: openness threshold in `[0, 1]` for `MouthShape#HALF_OPEN`<br>`openThreshold`: openness threshold in `[halfOpenThreshold, 1]` for `MouthShape#OPEN` | – |
| `LipSyncAnalyzer(double attackSeconds, double releaseSeconds, float noiseFloorRms, float maxRms, float halfOpenThreshold, float openThreshold)` | Creates a fully customized `LipSyncAnalyzer`. | `attackSeconds`: attack time constant in seconds (`>= 0`)<br>`releaseSeconds`: release time constant in seconds (`>= 0`)<br>`noiseFloorRms`: RMS noise floor (`>= 0`)<br>`maxRms`: RMS value mapped to full `1.0f` openness (`> noiseFloorRms`)<br>`halfOpenThreshold`: openness threshold in `[0, 1]` for `MouthShape#HALF_OPEN`<br>`openThreshold`: openness threshold in `[halfOpenThreshold, 1]` for `MouthShape#OPEN` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `LipSyncAnalyzer.MouthShape update(AudioEngine audioEngine, double dt)` | Samples the active voice RMS from `audioEngine` (or `0` if `null`) and advances lip-sync smoothing by `dt` seconds. | `audioEngine`: audio engine providing `AudioEngine#getActiveVoiceRms()` (nullable)<br>`dt`: delta time in seconds (`>= 0`) | updated `MouthShape` | – |
| `void setAvOffsetSeconds(double seconds)` | Shifts `update` against the voice audio by the calibrated offset (`#2109`). | `seconds`: positive delays the mouth, negative lets it lead | – | – |
| `LipSyncAnalyzer.MouthShape updateFromRms(float rms, double dt)` | Updates smoothed mouth openness and `MouthShape` directly from an RMS amplitude value. | `rms`: instantaneous voice RMS amplitude<br>`dt`: delta time in seconds (`>= 0`) | updated `MouthShape` | – |
| `void reset()` | Resets smoothed openness to `0.0f` and mouth shape to `MouthShape#CLOSED`. | – | – | – |
| `LipSyncAnalyzer.MouthShape getMouthShape()` | Returns the current discrete mouth shape. | – | current discrete `MouthShape` | – |
| `float getOpenness()` | Returns the smoothed mouth openness. | – | smoothed mouth openness in `[0, 1]` | – |
| `double getAttackSeconds()` | Returns the attack smoothing time constant. | – | attack smoothing time constant in seconds | – |
| `void setAttackSeconds(double attackSeconds)` | Sets the attack smoothing time constant. | `attackSeconds`: attack smoothing time constant in seconds (`>= 0`) | – | – |
| `double getReleaseSeconds()` | Returns the release smoothing time constant. | – | release smoothing time constant in seconds | – |
| `void setReleaseSeconds(double releaseSeconds)` | Sets the release smoothing time constant. | `releaseSeconds`: release smoothing time constant in seconds (`>= 0`) | – | – |
| `float getNoiseFloorRms()` | Returns the noise floor RMS gate. | – | noise floor RMS gate | – |
| `void setNoiseFloorRms(float noiseFloorRms)` | Sets the noise floor RMS gate. | `noiseFloorRms`: noise floor RMS gate (`>= 0` and `< maxRms`) | – | – |
| `float getMaxRms()` | Returns the saturation RMS value. | – | saturation RMS value mapped to `1.0f` openness | – |
| `void setMaxRms(float maxRms)` | Sets the saturation RMS value. | `maxRms`: saturation RMS value (`> noiseFloorRms`) | – | – |
| `float getHalfOpenThreshold()` | Returns the openness threshold for `MouthShape#HALF_OPEN`. | – | openness threshold for `MouthShape#HALF_OPEN` | – |
| `void setHalfOpenThreshold(float halfOpenThreshold)` | Sets the openness threshold for `MouthShape#HALF_OPEN`. | `halfOpenThreshold`: threshold in `[0, openThreshold]` | – | – |
| `float getOpenThreshold()` | Returns the openness threshold for `MouthShape#OPEN`. | – | openness threshold for `MouthShape#OPEN` | – |
| `void setOpenThreshold(float openThreshold)` | Sets the openness threshold for `MouthShape#OPEN`. | `openThreshold`: threshold in `[halfOpenThreshold, 1]` | – | – |
| `static float computeZeroCrossingRate(float[] samples)` | Computes normalized Zero-Crossing Rate in `[0, 1]` to help distinguish consonants from vowels alongside RMS envelope smoothing (`#0439`). | `samples`: mono float sample window | zero-crossing rate in `[0, 1]` | – |
| `static LipSyncAnalyzer.BakedLipSync bakeLipSync(AudioDecoder.DecodedAudio audio, int fps)` | Pre-bakes discrete `MouthShape` frames for an entire decoded voice track (`#0474`). | `audio`: decoded voice audio<br>`fps`: target envelope frame rate (e.g., `30`) | baked lip-sync timeline | – |
| `static String toJson(LipSyncAnalyzer.BakedLipSync baked)` | Serializes a `BakedLipSync` timeline to JSON (`#0474`). | `baked`: baked lip-sync sequence | formatted JSON string | – |
| `static LipSyncAnalyzer.BakedLipSync fromJson(String json)` | Parses a serialized `BakedLipSync` JSON string (`#0474`). | `json`: JSON string | parsed `BakedLipSync` | – |
| `static LipSyncAnalyzer.BakedLipSync loadOrFallback(Path jsonPath, AudioDecoder.DecodedAudio fallbackAudio)` | Loads a pre-baked `*.lipsync.json` file if present, falling back cleanly when absent (`#0474`). | `jsonPath`: optional baked file path<br>`fallbackAudio`: decoded audio used for real-time baking fallback if file missing | loaded or freshly computed `BakedLipSync` | `IOException`: if file exists but is unreadable |

## `LipSyncAnalyzer.BakedLipSync`

```text
static final record LipSyncAnalyzer.BakedLipSync
```

Offline pre-baked `*.lipsync.json` envelope sequence (`#0474`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `fps` | `int` | sample rate of mouth frames per second |
| `frames` | `List<LipSyncAnalyzer.MouthShape>` | ordered mouth shape sequence |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BakedLipSync(int fps, List<LipSyncAnalyzer.MouthShape> frames)` | Validates positive frame rate and immutable frame list. | `fps`<br>`frames` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `LipSyncAnalyzer.MouthShape sampleAt(double seconds)` | Resolves mouth shape at playback timestamp `seconds`. | `seconds`: voice playback position in seconds | baked `MouthShape` or `MouthShape#CLOSED` when out of range | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int fps()` | – | – | – | – |
| `List<LipSyncAnalyzer.MouthShape> frames()` | – | – | – | – |

## `LipSyncAnalyzer.MouthShape`

```text
static final enum LipSyncAnalyzer.MouthShape
```

Discrete mouth animation state driven by smoothed voice openness.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CLOSED` | Mouth closed (below half-open threshold). |
| `HALF_OPEN` | Mouth partially open. |
| `OPEN` | Mouth fully open. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LipSyncAnalyzer.MouthShape[] values()` | – | – | – | – |
| `static LipSyncAnalyzer.MouthShape valueOf(String name)` | – | `name` | – | – |

## `LipSyncLanguagePack`

```text
final enum LipSyncLanguagePack
```

Sprachprofil fürs Lip-Sync (`#2183`): Silbentrennung und Visem-Gewichte je Sprache. Japanisch trennt Moren aus Kana oder Romaji; `FV` kommt dort nicht vor.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GERMAN` | Deutsch. |
| `ENGLISH` | Englisch. |
| `JAPANESE` | Japanisch. |
| `SPANISH` | Spanisch. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LipSyncLanguagePack[] values()` | – | – | – | – |
| `static LipSyncLanguagePack valueOf(String name)` | – | `name` | – | – |
| `static LipSyncLanguagePack forLocale(Locale locale)` | Profil einer Locale. | `locale`: Sprache | Profil, Englisch als Ausweich | – |
| `List<String> units(String text)` | Zerlegt einen Text in Sprecheinheiten (Silben, im Japanischen Moren). | `text`: Dialogtext | Einheiten in Reihenfolge | – |
| `float weight(Viseme viseme)` | Gewicht eines Visems in dieser Sprache. | `viseme`: Visem | `0..1`; nicht vorkommende Formen haben `0` | – |

## `LookaheadDucker`

```text
final class LookaheadDucker
```

Ducking mit Vorausschau (`#2140`): Stimme und Musik werden um 40 ms verzögert, die Absenkung beginnt beim Eintreffen der Stimme und ist fertig, wenn ihr erstes Sample hörbar wird.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LookaheadDucker(int sampleRate, float duckedGain)` | Erzeugt den Ducker. | `sampleRate`: Abtastrate in Hz<br>`duckedGain`: Musikpegel unter Sprache | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int latencyFrames()` | Verzögerung beider Ausgänge. | – | Frames | – |
| `void process(float[] voice, float[] music, int frames)` | Verarbeitet einen Block an Ort und Stelle. | `voice`: Stimme<br>`music`: Musik<br>`frames`: Anzahl Frames | – | – |

## `LoopSynthesizer`

```text
final class LoopSynthesizer
```

Macht aus einer Aufnahme ohne Loop-Marker eine nahtlose Schleife (`#2097`): Das Ende wird über den Anfang geblendet. Die Überblendung sucht zuerst die phasenrichtigste Stelle und hält die Leistung konstant, auch wenn beide Teile ähnlich sind.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] makeSeamless(float[] mono, int overlap, int search)` | Erzeugt die Schleife. | `mono`: Quellsignal (ein Kanal)<br>`overlap`: Überblendlänge in Frames<br>`search`: zusätzliche Frames, die für die Phasensuche am Ende wegfallen dürfen | Schleife, um höchstens `overlap + search` Frames kürzer als die Quelle | – |

## `LoudnessMeter`

```text
final class LoudnessMeter
```

Echtzeit-Lautheitsmesser nach ITU-R BS.1770-4 / EBU R 128 (`#2027`). K-Weighting als zweistufige Biquad-Kaskade (High-Shelf + RLB-Hochpass, Koeffizienten aus den analogen Prototypen für beliebige Abtastraten – bei 48 kHz identisch mit den Tabellenwerten der Empfehlung), kanalgewichtete Energiesumme (`G = 1.0` für L/R/C, `1.41` für Surround, `0` für LFE), 100-ms-Teilblöcke, Momentary-Lautheit (400 ms), Short-Term-Lautheit (3 s) und gegatete integrierte Lautheit (400-ms-Blöcke mit 75 % Überlappung, absolutes Gate −70 LUFS, relatives Gate −10 LU). Zusätzlich misst ein `TruePeakDetector` den True-Peak in dBTP.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LoudnessMeter(int sampleRate, int channels)` | Erzeugt einen Messer mit Standard-Kanalgewichten (1–3 Kanäle: 1.0; 5 Kanäle L/R/C/Ls/Rs; 6 Kanäle L/R/C/LFE/Ls/Rs). | `sampleRate`: Abtastrate in Hz<br>`channels`: Kanalzahl | – |
| `LoudnessMeter(int sampleRate, double[] channelWeights)` | Erzeugt einen Messer mit expliziten Kanalgewichten. | `sampleRate`: Abtastrate in Hz<br>`channelWeights`: Gewicht `G_i` pro Kanal | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[][] kWeightingCoefficients(int sampleRate)` | Berechnet die K-Weighting-Koeffizienten für eine Abtastrate. | `sampleRate`: Abtastrate in Hz | zwei Stufen je `{b0, b1, b2, a1, a2}` (Shelf, Hochpass) | – |
| `void processPlanar(float[][] data, int offset, int frames)` | Verarbeitet planare Kanaldaten. | `data`: Kanal → Samples<br>`offset`: Startindex<br>`frames`: Anzahl Frames | – | – |
| `void processInterleaved(float[] interleaved, int frames)` | Verarbeitet interleavte Kanaldaten. | `interleaved`: interleavte Samples<br>`frames`: Anzahl Frames | – | – |
| `double momentaryLufs()` | Momentary-Lautheit der letzten 400 ms. | – | LUFS (`-Infinity`, solange weniger als 400 ms gemessen wurden) | – |
| `double shortTermLufs()` | Short-Term-Lautheit der letzten 3 s. | – | LUFS (`-Infinity`, solange weniger als 3 s gemessen wurden) | – |
| `double maxMomentaryLufs()` | Maximale bisherige Momentary-Lautheit. | – | LUFS | – |
| `double maxShortTermLufs()` | Maximale bisherige Short-Term-Lautheit. | – | LUFS | – |
| `double integratedLufs()` | Gegatete integrierte Lautheit (BS.1770-4: absolutes Gate −70 LUFS, relatives Gate −10 LU). | – | LUFS (`-Infinity`, wenn kein Block das absolute Gate passiert) | – |
| `double truePeakDbtp()` | Maximaler True-Peak aller Kanäle in dBTP (die letzten `TruePeakDetector#DELAY_SAMPLES` Samples werden erst nach weiteren Eingaben berücksichtigt). | – | dBTP | – |
| `int channels()` | Kanalzahl. | – | Kanäle | – |

## `LoudnessNormalizer`

```text
final class LoudnessNormalizer
```

Gleicht dekodierte Titel auf eine Ziel-Lautheit an (`#2089`): aus der Messung nach ITU-R BS.1770 oder aus einem ReplayGain-Wert. Spitzen werden auf -1 dBFS begrenzt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `REPLAY_GAIN_REFERENCE_LUFS` | `double` | `-18.0` | ReplayGain 2.0 bezieht sich auf diese Lautheit. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double measure(AudioDecoder.DecodedAudio audio)` | Misst die integrierte Lautheit. | `audio`: Titel mit einem oder mehr Kanälen | LUFS, bei Stille oder sehr kurzen Klängen ein nicht endlicher Wert | – |
| `static float gainFromReplayGain(double replayGainDb, double targetLufs)` | Verstärkung aus einem ReplayGain-Metadatenwert. | `replayGainDb`: Wert des Tags `REPLAYGAIN_TRACK_GAIN`<br>`targetLufs`: Ziel | linearer Faktor | – |
| `static AudioDecoder.DecodedAudio apply(AudioDecoder.DecodedAudio audio, double targetLufs)` | Liefert den Titel auf der Ziel-Lautheit. | `audio`: Titel<br>`targetLufs`: Ziel | neuer Puffer, oder der alte, wenn sich die Lautheit nicht messen lässt | – |

## `LpcFormantAnalyzer`

```text
final class LpcFormantAnalyzer
```

Linear-Predictive-Coding-Formantschätzer (`#2043`). Pipeline: Pre-Emphase (0,97), Hamming-Fenster, Autokorrelation, Levinson-Durbin (Standardordnung `{@value #DEFAULT_ORDER}`), Nullstellen des Prädiktorpolynoms per Durand-Kerner-Verfahren und Umrechnung der Polpaare der oberen Halbebene in Frequenz und Bandbreite. Als Formanten gelten Pole mit Frequenz &gt; 90 Hz und Bandbreite &lt; 450 Hz; die tiefsten drei ergeben F1 bis F3. Ab 12 kHz Abtastrate wird vor der Analyse auf etwa 8 kHz dezimiert (12 Pole genügen dann für F1 bis F3 plus Spektralneigung).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_ORDER` | `int` | `12` | Standard-LPC-Ordnung. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LpcFormantAnalyzer()` | Erzeugt einen Analysator der Ordnung `{@value #DEFAULT_ORDER}`. | – | – |
| `LpcFormantAnalyzer(int order)` | Erzeugt einen Analysator. | `order`: LPC-Ordnung (&gt;= 4) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `LpcFormantAnalyzer.Formants analyze(float[] samples, int offset, int length, int sampleRate)` | Analysiert einen Frame. | `samples`: Signal<br>`offset`: Startindex<br>`length`: Framelänge (mindestens `8 * order * Dezimierungsfaktor`)<br>`sampleRate`: Abtastrate in Hz | Formanten und Zusatzmerkmale | – |

## `LpcFormantAnalyzer.Formants`

```text
static final record LpcFormantAnalyzer.Formants
```

Analyseergebnis eines Frames.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `f1` | `double` | erster Formant in Hz (0 wenn nicht gefunden) |
| `f2` | `double` | zweiter Formant in Hz (0 wenn nicht gefunden) |
| `f3` | `double` | dritter Formant in Hz (0 wenn nicht gefunden) |
| `rms` | `double` | Effektivwert des Frames |
| `zeroCrossingRate` | `double` | Nulldurchgangsrate (Anteil der Sample-Paare mit Vorzeichenwechsel) |
| `lowBandRatio` | `double` | Energieanteil unterhalb von 500 Hz (per Goertzel-Bänder geschätzt) |
| `f0` | `double` | geschätzte Grundfrequenz in Hz (0 bei fehlender Periodizität) |
| `candidates` | `double[]` | alle formantartigen Pole (aufsteigend, in Hz), auch über F3 hinaus |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Formants(double f1, double f2, double f3, double rms, double zeroCrossingRate, double lowBandRatio, double f0, double[] candidates)` | – | `f1`<br>`f2`<br>`f3`<br>`rms`<br>`zeroCrossingRate`<br>`lowBandRatio`<br>`f0`<br>`candidates` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean complete()` | Prüft, ob drei Formanten gefunden wurden. | – | `true` wenn F1, F2 und F3 vorhanden | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double f1()` | – | – | – | – |
| `double f2()` | – | – | – | – |
| `double f3()` | – | – | – | – |
| `double rms()` | – | – | – | – |
| `double zeroCrossingRate()` | – | – | – | – |
| `double lowBandRatio()` | – | – | – | – |
| `double f0()` | – | – | – | – |
| `double[] candidates()` | – | – | – | – |

## `MediumAcoustics`

```text
final class MediumAcoustics
```

Akustik des Mediums, in dem sich die Kamera befindet (`#2059`): Wasser, Nebel und Vakuum als Volumen oder Wasserlinie, mit 30 ms Überblendung zwischen den Profilen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MediumAcoustics(float sampleRate)` | Erzeugt die Akustik in Luft. | `sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setWaterLevel(float y)` | Setzt die Wasserlinie. | `y`: Höhe; darunter ist Wasser | – | – |
| `void addVolume(Vector3fc min, Vector3fc max, MediumAcoustics.Medium medium)` | Ergänzt ein quaderförmiges Volumen. | `min`: kleinste Ecke<br>`max`: größte Ecke<br>`medium`: Medium darin | – | – |
| `MediumAcoustics.Medium update(Vector3fc camera)` | Bestimmt das Medium an der Kameraposition und startet bei Wechsel die Überblendung. | `camera`: Kameraposition | aktives Medium | – |
| `void process(float[] data, int frames)` | Filtert einen Block. | `data`: Monosignal, wird an Ort und Stelle verändert<br>`frames`: Anzahl Frames | – | – |

## `MediumAcoustics.Medium`

```text
static final enum MediumAcoustics.Medium
```

Medium mit Grenzfrequenz, Resonanz, Schallgeschwindigkeit und Pegel.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AIR` | Luft, unverändert. |
| `WATER` | Unterwasser mit Resonanz. |
| `FOG` | Nebel dämpft Höhen leicht. |
| `VACUUM` | Vakuum trägt keinen Schall. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MediumAcoustics.Medium[] values()` | – | – | – | – |
| `static MediumAcoustics.Medium valueOf(String name)` | – | `name` | – | – |
| `float cutoffHz()` | Grenzfrequenz des Profils. | – | Hz | – |
| `double speedOfSound()` | Schallgeschwindigkeit. | – | m/s | – |

## `MidiOrchestrator`

```text
final class MidiOrchestrator implements SmfSequencer.EventSink
```

Ändert die Instrumentierung eines laufenden MIDI-Stücks nach Spielvariablen (`#2076`). Ein Wechsel wird erst zum nächsten Takt wirksam: stumme Kanäle, neue Programme und Transponierung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MidiOrchestrator(SmfSequencer.EventSink target, long barFrames)` | Erzeugt den Filter. | `target`: Empfänger, etwa ein Synthesizer<br>`barFrames`: Länge eines Takts in Frames | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void define(String value, MidiOrchestrator.Arrangement arrangement)` | Legt fest, welche Instrumentierung zu einem Variablenwert gehört. | `value`: Wert, etwa `mood=night`<br>`arrangement`: Instrumentierung | – | – |
| `void select(String value)` | Wählt die Instrumentierung zum nächsten Takt. | `value`: Wert; unbekannte Werte stellen die der Datei wieder her | – | – |
| `void render(SmfSequencer sequencer, int frames)` | Rendert einen Block des Sequencers durch den Filter. | `sequencer`: Quelle<br>`frames`: Blocklänge | – | – |
| `void onEvent(SmfParser.Kind kind, int channel, int d1, int d2, int frameOffset)` | – | `kind`<br>`channel`<br>`d1`<br>`d2`<br>`frameOffset` | – | – |

## `MidiOrchestrator.Arrangement`

```text
static final record MidiOrchestrator.Arrangement
```

Instrumentierung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `programs` | `Map<Integer, Integer>` | Programmnummer je Kanal, die die der Datei ersetzt |
| `muted` | `Set<Integer>` | stumme Kanäle |
| `transpose` | `Map<Integer, Integer>` | Halbtöne je Kanal |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Arrangement(Map<Integer, Integer> programs, Set<Integer> muted, Map<Integer, Integer> transpose)` | – | `programs`<br>`muted`<br>`transpose` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<Integer, Integer> programs()` | – | – | – | – |
| `Set<Integer> muted()` | – | – | – | – |
| `Map<Integer, Integer> transpose()` | – | – | – | – |

## `ModulationEffect`

```text
final class ModulationEffect implements DspNode
```

Chorus, Flanger und 6-stufiger Phaser (`#2063`). Parameter werden über wenige Millisekunden geglättet, die LFO-Phase läuft bei Ratenwechseln stetig weiter. Allokationsfrei.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PARAM_RATE` | `int` | `0` | Parameter-ID für die LFO-Rate in Hz. |
| `PARAM_DEPTH` | `int` | `1` | Parameter-ID für die Modulationstiefe (0–1). |
| `PARAM_FEEDBACK` | `int` | `2` | Parameter-ID für die Rückkopplung (-0,95 bis 0,95; nur Flanger und Phaser). |
| `PARAM_MIX` | `int` | `3` | Parameter-ID für den Effektanteil (0–1). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModulationEffect(float sampleRate, ModulationEffect.Mode mode)` | Erzeugt den Effekt. | `sampleRate`: Abtastrate in Hz<br>`mode`: Effektart | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setVoicePhaseOffset(double cycles)` | Setzt den LFO-Phasenversatz zwischen den Chorus-Stimmen. | `cycles`: Versatz als Anteil einer Periode | – | – |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `ModulationEffect.Mode`

```text
static final enum ModulationEffect.Mode
```

Effektart mit Grundverzögerung bzw. Grundfrequenz.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CHORUS` | Drei modulierte Verzögerungen um 15 ms. |
| `FLANGER` | Kurze modulierte Verzögerung um 1 ms mit Rückkopplung. |
| `PHASER` | Sechs Allpässe erster Ordnung um 1 kHz. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ModulationEffect.Mode[] values()` | – | – | – | – |
| `static ModulationEffect.Mode valueOf(String name)` | – | `name` | – | – |

## `ModulationLink`

```text
final class ModulationLink implements DspNode
```

Koppelt ein Steuersignal an einen Parameter eines Audio-Knotens (`#2067`): Alle `{@value #CONTROL_FRAMES}` Frames wird der Ausgang der Quelle von `[0, 1]` auf `[min, max]` abgebildet und am Ziel gesetzt. Die Quelle erhält dasselbe Eingangssignal (Hüllkurve) oder ignoriert es (`Lfo`). Allokationsfrei.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CONTROL_FRAMES` | `int` | `32` | Länge eines Steuerblocks in Frames. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModulationLink(DspNode source, DspNode target, int targetParam, float min, float max, float depth)` | Erzeugt die Kopplung. | `source`: Steuersignal-Quelle<br>`target`: Audio-Knoten<br>`targetParam`: Parameter-ID am Ziel<br>`min`: Wert bei Steuersignal 0<br>`max`: Wert bei Steuersignal 1<br>`depth`: Verstärkung des Steuersignals vor der Abbildung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `MorseEncoder`

```text
final class MorseEncoder
```

Morsezeichen als Ton und Blink-Ereignisse (`#2167`): Punkt 1, Strich 3, Pausen 1, 3 und 7 Einheiten; eine Einheit sind `1,2 / WPM` Sekunden.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<MorseEncoder.Blink> schedule(String text, double wpm)` | Zeitplan eines Textes; unbekannte Zeichen werden ausgelassen. | `text`: Text<br>`wpm`: Wörter je Minute | Ton-Abschnitte in Zeitfolge | – |
| `static float[] render(List<MorseEncoder.Blink> blinks, double hz, int sampleRate)` | Rendert den Mithörton mit 5 ms Rampen. | `blinks`: Zeitplan<br>`hz`: Tonhöhe<br>`sampleRate`: Abtastrate in Hz | Mono-Signal | – |

## `MorseEncoder.Blink`

```text
static final record MorseEncoder.Blink
```

Ein Leuchten oder Tönen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `double` | Beginn in Sekunden |
| `duration` | `double` | Dauer in Sekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Blink(double start, double duration)` | – | `start`<br>`duration` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double start()` | – | – | – | – |
| `double duration()` | – | – | – | – |

## `MouthSpriteSequencer`

```text
final class MouthSpriteSequencer
```

Ordnet Viseme nummerierten Mund-Sprites zu und hält jedes Bild eine Mindestzeit, damit schnelles Sprechen nicht flimmert (`#2078`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MouthSpriteSequencer(double minHoldMs)` | Erzeugt den Sequencer. Ohne eigene Zuordnung ist die Bildnummer die Stelle des Visems. | `minHoldMs`: Mindest-Haltedauer in ms | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void map(Viseme viseme, int sprite)` | Ändert die Zuordnung. | `viseme`: Visem<br>`sprite`: Bildnummer | – | – |
| `int update(Viseme viseme, double dtMs)` | Schreitet in der Zeit fort. | `viseme`: aktuell gehörtes Visem<br>`dtMs`: vergangene Zeit in ms | anzuzeigende Bildnummer | – |
| `List<Integer> sequence(List<Viseme> visemes, double stepMs)` | Erzeugt die Bildfolge einer vorab analysierten Zeile. | `visemes`: Visem je Analyseschritt<br>`stepMs`: Länge eines Schritts in ms | Bildnummer je Schritt | – |

## `MultibandLinkwitzRileyDynamics`

```text
final class MultibandLinkwitzRileyDynamics
```

Multiband-Dynamikprozessor mit 4-Band-Linkwitz-Riley-Crossover (24 dB/Oktave) (`#2037`). Das Signal wird über drei Trennfrequenzen phasenstarr in vier Bänder geteilt; jedes Band besitzt einen eigenen Kompressor, Downward-Expander und Noise-Gate. Die Bänder 0/1 laufen durch Allpass-Kompensation bei der oberen, die Bänder 2/3 bei der unteren Trennfrequenz, sodass die Summe ohne Bandeingriff den Betragsgang des Eingangs (Allpass) wiederherstellt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BANDS` | `int` | `4` | Anzahl Bänder. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MultibandLinkwitzRileyDynamics(float sampleRate, double lowMidHz, double midHz, double midHighHz)` | Erzeugt den Prozessor. | `sampleRate`: Abtastrate in Hz<br>`lowMidHz`: Trennfrequenz Band 0/1<br>`midHz`: Trennfrequenz Band 1/2 (Hauptteilung)<br>`midHighHz`: Trennfrequenz Band 2/3 | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setBand(int band, MultibandLinkwitzRileyDynamics.BandSettings settings)` | Setzt die Dynamik eines Bands. | `band`: Bandindex 0 (tief) bis 3 (hoch)<br>`settings`: Einstellungen | – | – |
| `double bandGainDb(int band)` | Liefert die aktuelle Gain-Änderung eines Bands. | `band`: Bandindex | Gain in dB (negativ = Reduktion) | – |
| `void process(float[] input, float[] output, int frames)` | Verarbeitet einen Block (Mono; Ein- und Ausgabe dürfen identisch sein). | `input`: Eingang<br>`output`: Ausgang<br>`frames`: Anzahl Frames | – | – |

## `MultibandLinkwitzRileyDynamics.BandSettings`

```text
static final record MultibandLinkwitzRileyDynamics.BandSettings
```

Dynamikparameter eines Bands.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `compressorThresholdDb` | `double` | Kompressor-Schwelle in dBFS |
| `compressorRatio` | `double` | Kompressor-Ratio (`>= 1`; 1 = aus) |
| `expanderThresholdDb` | `double` | Expander-Schwelle in dBFS |
| `expanderRatio` | `double` | Expander-Ratio (`>= 1`; 1 = aus) |
| `gateThresholdDb` | `double` | Gate-Schwelle in dBFS (`-Infinity` = aus) |
| `attackMs` | `double` | Attack der Gain-Änderung in ms (`> 0`) |
| `releaseMs` | `double` | Release der Gain-Änderung in ms (`> 0`) |
| `makeupDb` | `double` | Ausgleichsverstärkung in dB |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BYPASS` | `MultibandLinkwitzRileyDynamics.BandSettings` | – | Alle Dynamikpfade deaktiviert. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BandSettings(double compressorThresholdDb, double compressorRatio, double expanderThresholdDb, double expanderRatio, double gateThresholdDb, double attackMs, double releaseMs, double makeupDb)` | Prüft die Parameter. | `compressorThresholdDb`<br>`compressorRatio`<br>`expanderThresholdDb`<br>`expanderRatio`<br>`gateThresholdDb`<br>`attackMs`<br>`releaseMs`<br>`makeupDb` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MultibandLinkwitzRileyDynamics.BandSettings compressor(double thresholdDb, double ratio, double attackMs, double releaseMs)` | Reiner Kompressor. | `thresholdDb`: Schwelle in dBFS<br>`ratio`: Ratio<br>`attackMs`: Attack in ms<br>`releaseMs`: Release in ms | Einstellungen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double compressorThresholdDb()` | – | – | – | – |
| `double compressorRatio()` | – | – | – | – |
| `double expanderThresholdDb()` | – | – | – | – |
| `double expanderRatio()` | – | – | – | – |
| `double gateThresholdDb()` | – | – | – | – |
| `double attackMs()` | – | – | – | – |
| `double releaseMs()` | – | – | – | – |
| `double makeupDb()` | – | – | – | – |

## `MusicTransitionScheduler`

```text
final class MusicTransitionScheduler
```

Takt- und beat-quantisierter horizontaler Transition-Scheduler für Musiksegmente (`#2028`). Ein Wechselwunsch rastet auf das Raster des aktuell spielenden Segments (`TempoMap`) ein: `NEXT_BEAT`, `NEXT_BAR`, `NEXT_MARKER` oder `IMMEDIATE_CROSSFADE`. Der Umschaltpunkt (`switchFrame`) ist exakt die Sample-Position der Raster-Linie (Phase 0 des Rasters, Toleranz 0 Samples), nie ein interpolierter oder gepufferter Wert. Entry-/Exit-Cues: Das Ziel-Segment hat einen Auftakt (`entryCueFrames`, Vorlauf vor seinem ersten Taktschlag). Seine Audiodaten beginnen `entryCueFrames` vor dem Umschaltpunkt, sein erster Taktschlag liegt exakt auf dem Umschaltpunkt; deshalb wird nur eine Raster-Linie gewählt, deren Vorlauf nicht in der Vergangenheit liegt. Das aktuelle Segment kann `exitWindows` deklarieren (musikalisch erlaubte Ausstiegsbereiche); Raster-Linien außerhalb werden übersprungen. Marker und Fenster sind in Frames relativ zum Raster-Ursprung des jeweiligen Segments angegeben. "Next" meint die erste passende Linie bei oder nach dem Anforderungs-Frame. `IMMEDIATE_CROSSFADE` ignoriert Raster, Auftakt und Fenster.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MusicTransitionScheduler(int sampleRate)` | Erzeugt einen Scheduler. | `sampleRate`: Abtastrate in Hz (&gt; 0) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start(MusicTransitionScheduler.MusicSegment segment, long gridOriginFrame)` | Setzt das aktuell spielende Segment. | `segment`: Segment<br>`gridOriginFrame`: globaler Frame seines ersten Taktschlags (Raster-Ursprung) | – | – |
| `MusicTransitionScheduler.MusicSegment current()` | Aktuelles Segment. | – | Segment oder `null`, wenn noch keines gestartet wurde | – |
| `long gridOriginFrame()` | Globaler Frame des Raster-Ursprungs des aktuellen Segments. | – | Frame | – |
| `Optional<MusicTransitionScheduler.ScheduledTransition> pending()` | Wartender Wechsel. | – | geplanter Wechsel, falls vorhanden | – |
| `long resolveGridFrame(MusicTransitionScheduler.Quantize quantize, long requestFrame, long preRollFrames)` | Berechnet die Raster-Linie für einen Quantisierungsmodus, ohne einen Wechsel zu planen (z. B. für Stinger). | `quantize`: Modus<br>`requestFrame`: globaler Anforderungs-Frame<br>`preRollFrames`: Vorlauf, der nicht vor dem Anforderungs-Frame beginnen darf | globaler Frame der Raster-Linie | `IllegalStateException`: wenn kein Segment läuft oder keine erlaubte Linie existiert |
| `MusicTransitionScheduler.ScheduledTransition schedule(MusicTransitionScheduler.MusicSegment next, MusicTransitionScheduler.Quantize quantize, long requestFrame, long crossfadeFrames)` | Plant einen Segmentwechsel; ein bereits wartender Wechsel wird ersetzt. | `next`: Ziel-Segment<br>`quantize`: Modus<br>`requestFrame`: globaler Anforderungs-Frame<br>`crossfadeFrames`: Crossfade-Länge für `IMMEDIATE_CROSSFADE` (sonst ignoriert) | geplanter Wechsel | – |
| `Optional<MusicTransitionScheduler.ScheduledTransition> advance(long blockStart, long blockEnd)` | Schreitet über einen Audio-Block `[blockStart, blockEnd)` und führt einen fälligen Wechsel aus (ein bereits verstrichener Umschaltpunkt wird nachgeholt). | `blockStart`: erster Frame des Blocks<br>`blockEnd`: letzter Frame des Blocks (exklusive) | der ausgeführte Wechsel, falls sein Umschaltpunkt im Block liegt | – |

## `MusicTransitionScheduler.ExitWindow`

```text
static final record MusicTransitionScheduler.ExitWindow
```

Erlaubter Ausstiegsbereich eines Segments.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startFrame` | `long` | erster erlaubter Frame (relativ zum Raster-Ursprung) |
| `endFrame` | `long` | letzter erlaubter Frame (inklusive) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ExitWindow(long startFrame, long endFrame)` | Validiert das Fenster. | `startFrame`<br>`endFrame` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long startFrame()` | – | – | – | – |
| `long endFrame()` | – | – | – | – |

## `MusicTransitionScheduler.MusicSegment`

```text
static final record MusicTransitionScheduler.MusicSegment
```

Musiksegment mit Raster und Cues.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Segmentname |
| `tempoMap` | `TempoMap` | Tempo- und Taktart-Raster (Ursprung = erster Taktschlag) |
| `entryCueFrames` | `long` | Auftakt-Vorlauf in Frames vor dem Raster-Ursprung (&gt;= 0) |
| `markerFrames` | `List<Long>` | Marker in Frames relativ zum Raster-Ursprung |
| `exitWindows` | `List<MusicTransitionScheduler.ExitWindow>` | erlaubte Ausstiegsbereiche (leer = überall erlaubt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MusicSegment(String id, TempoMap tempoMap, long entryCueFrames, List<Long> markerFrames, List<MusicTransitionScheduler.ExitWindow> exitWindows)` | Validiert und kopiert die Listen. | `id`<br>`tempoMap`<br>`entryCueFrames`<br>`markerFrames`<br>`exitWindows` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MusicTransitionScheduler.MusicSegment simple(String id, TempoMap tempoMap)` | Segment ohne Auftakt, Marker und Ausstiegsfenster. | `id`: Segmentname<br>`tempoMap`: Raster | Segment | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `TempoMap tempoMap()` | – | – | – | – |
| `long entryCueFrames()` | – | – | – | – |
| `List<Long> markerFrames()` | – | – | – | – |
| `List<MusicTransitionScheduler.ExitWindow> exitWindows()` | – | – | – | – |

## `MusicTransitionScheduler.Quantize`

```text
static final enum MusicTransitionScheduler.Quantize
```

Quantisierungsmodus eines Wechsels.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NEXT_BEAT` | Nächster Schlag. |
| `NEXT_BAR` | Nächster Taktanfang. |
| `NEXT_MARKER` | Nächster deklarierter Marker. |
| `IMMEDIATE_CROSSFADE` | Sofortiger Crossfade ohne Raster. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MusicTransitionScheduler.Quantize[] values()` | – | – | – | – |
| `static MusicTransitionScheduler.Quantize valueOf(String name)` | – | `name` | – | – |

## `MusicTransitionScheduler.ScheduledTransition`

```text
static final record MusicTransitionScheduler.ScheduledTransition
```

Geplanter Segmentwechsel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `fromId` | `String` | Vorgänger-Segment |
| `toId` | `String` | Nachfolger-Segment |
| `quantize` | `MusicTransitionScheduler.Quantize` | gewählter Modus |
| `requestFrame` | `long` | Frame der Anforderung |
| `switchFrame` | `long` | Umschaltpunkt (Raster-Linie, an der der erste Taktschlag des Nachfolgers liegt) |
| `incomingStartFrame` | `long` | Frame, ab dem die Audiodaten des Nachfolgers beginnen (`switchFrame - Auftakt`) |
| `crossfadeFrames` | `long` | Crossfade-Länge (nur `IMMEDIATE_CROSSFADE`, sonst 0) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScheduledTransition(String fromId, String toId, MusicTransitionScheduler.Quantize quantize, long requestFrame, long switchFrame, long incomingStartFrame, long crossfadeFrames)` | – | `fromId`<br>`toId`<br>`quantize`<br>`requestFrame`<br>`switchFrame`<br>`incomingStartFrame`<br>`crossfadeFrames` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String fromId()` | – | – | – | – |
| `String toId()` | – | – | – | – |
| `MusicTransitionScheduler.Quantize quantize()` | – | – | – | – |
| `long requestFrame()` | – | – | – | – |
| `long switchFrame()` | – | – | – | – |
| `long incomingStartFrame()` | – | – | – | – |
| `long crossfadeFrames()` | – | – | – | – |

## `NearFieldCompensator`

```text
final class NearFieldCompensator
```

Nahfeld-Ausgleich für Quellen näher als 1 m (`#2053`): Pegeldifferenz aus den Abständen zu beiden Ohren, zusätzliche Kopfabschattung in der Nähe und Tiefenanhebung am nahen Ohr. Die Pegelwerte sind eine vereinfachte Näherung, keine gemessene HRTF.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NearFieldCompensator(float sampleRate)` | Erzeugt den Ausgleich. | `sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setSource(double right, double ahead)` | Setzt die Quellposition relativ zur Kopfmitte. | `right`: meter nach rechts<br>`ahead`: meter nach vorne | – | – |
| `void process(float[] mono, float[] left, float[] right, int frames)` | Verteilt ein Monosignal auf beide Ohren. | `mono`: Eingang<br>`left`: linker Ausgang<br>`right`: rechter Ausgang<br>`frames`: Anzahl Frames | – | – |

## `NlmsEchoCanceller`

```text
final class NlmsEchoCanceller
```

Akustische Echounterdrückung mit adaptivem NLMS-Filter (`#2048`). Der Filter schätzt den Pfad Lautsprecher → Mikrofon aus dem Spielaudio-Referenzsignal und subtrahiert das geschätzte Echo vom Mikrofonsignal. Aktualisierung: `w += mu * e * x / (eps + ||x||²)`. Es gibt keine Doppelsprech-Erkennung; bei gleichzeitigem Nahsprecher sollte `mu` klein gewählt oder extern eingefroren werden (`setAdaptationEnabled(boolean)`). Allokationsfrei nach der Konstruktion, nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NlmsEchoCanceller(int taps, double mu, double eps)` | Erzeugt den Filter. | `taps`: Filterlänge in Samples (deckt Latenz plus Raumimpulsantwort ab)<br>`mu`: Schrittweite in `(0, 2)`, typisch 0,3 bis 0,8<br>`eps`: Regularisierung (Energie-Untergrenze), typisch `1e-3` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setAdaptationEnabled(boolean enabled)` | Friert die Adaption ein bzw. gibt sie frei (z. B. bei Doppelsprechen). | `enabled`: `false` friert die Koeffizienten ein | – | – |
| `float process(float mic, float reference)` | Verarbeitet ein Sample. | `mic`: Mikrofonsample (Echo plus Nahsprecher)<br>`reference`: zeitgleiches Referenzsample (Lautsprecherausgabe) | echoreduziertes Sample (Fehlersignal) | – |
| `void process(float[] mic, float[] reference, float[] out, int n)` | Verarbeitet einen Block. | `mic`: Mikrofonsamples<br>`reference`: Referenzsamples<br>`out`: Ausgabe (darf `mic` sein)<br>`n`: Zahl der Samples | – | – |
| `static double erleDb(float[] mic, float[] out, int from, int to)` | Echo-Return-Loss-Enhancement über einen Abschnitt in dB. | `mic`: Mikrofonsignal vor der Unterdrückung<br>`out`: Signal nach der Unterdrückung<br>`from`: erstes Sample (inklusive)<br>`to`: letztes Sample (exklusive) | `10 * log10(E[mic²] / E[out²])` | – |

## `OggVorbisStream`

```text
final class OggVorbisStream implements AutoCloseable
```

Chunked streaming Ogg Vorbis decoder backed by `STBVorbis`, keeping heap allocation strictly bounded regardless of track duration (`< 64 KB` buffer even for long tracks).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_CHUNK_FRAMES` | `int` | `4096` | Fixed number of PCM frames per rolling chunk window. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isOggFile(Path file)` | Checks whether `file` looks like an Ogg Vorbis stream by reading the first 4 bytes (`OggS`) or checking a `.ogg`/`.oga` filename suffix. | `file`: path to check (nullable) | `true` if `file` appears to be Ogg Vorbis | – |
| `static OggVorbisStream open(Path file)` | Opens an Ogg Vorbis file for low-memory chunked streaming without decoding the whole track into Java heap. | `file`: path to an `.ogg`/`.oga` audio file (must not be `null`) | opened `OggVorbisStream` | `IOException`: if the file cannot be opened or contains an invalid/empty Vorbis stream |
| `int readInterleavedPcm16(short[] dst, int maxFrames)` | Decodes up to `maxFrames` interleaved signed 16-bit PCM frames into `dst`. | `dst`: destination array of length at least `maxFrames * getChannels()`<br>`maxFrames`: maximum frames to read (`>= 0`) | number of frames decoded (`0` at end of stream or when closed) | – |
| `float[] readMonoAnalysisWindow(int windowFrames)` | Decodes a small bounded chunk and returns the latest mono float analysis window (`<= DEFAULT_CHUNK_FRAMES` samples) for RMS and spectrum extraction. | `windowFrames`: requested window length in frames (`> 0`) | mono float samples in `[-1, 1]` | – |
| `void seekSeconds(double seconds)` | Seeks the Ogg Vorbis decode cursor directly to `seconds` within stream duration. | `seconds`: target playback position in seconds | – | – |
| `Path getSourcePath()` | Returns the backing source file path. | – | normalized source file path | – |
| `int getChannels()` | Returns audio channel count (`>= 1`). | – | channel count | – |
| `int getSampleRate()` | Returns sample rate in Hz. | – | sample rate in Hz | – |
| `int getTotalFrames()` | Returns total decoded stream frame length. | – | total frame count | – |
| `double getDurationSeconds()` | Returns total track duration in seconds. | – | track duration in seconds | – |
| `boolean isClosed()` | Returns whether this stream has been closed. | – | `true` if closed | – |
| `void close()` | – | – | – | – |

## `OpenAlCaptureSource`

```text
final class OpenAlCaptureSource implements CaptureSource
```

Mono-16-Bit-Aufnahme über `ALC_EXT_CAPTURE` (`#2048`). Setzt initialisiertes OpenAL (`ALC.create()`) voraus; bei fehlender Erweiterung oder fehlendem Gerät liefert `open(int, int)` `null`. Die Klasse ist nicht hardware-getestet (kein Mikrofonzugriff in Tests).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OpenAlCaptureSource open(int sampleRate, int bufferSamples)` | Öffnet das Standard-Aufnahmegerät. | `sampleRate`: gewünschte Rate in Hz<br>`bufferSamples`: interne Puffergröße in Samples | Quelle oder `null`, wenn `ALC_EXT_CAPTURE` oder ein Gerät fehlt | – |
| `int sampleRate()` | – | – | – | – |
| `void start()` | – | – | – | – |
| `int read(float[] dst)` | – | `dst` | – | – |
| `void close()` | – | – | – | – |

## `OpenAlVoiceBackend`

```text
final class OpenAlVoiceBackend implements VirtualVoiceSystem.Backend, AutoCloseable
```

OpenAL-Ausgabe für `VirtualVoiceSystem` (`#2096`). Braucht einen aktiven AL-Kontext im aufrufenden Thread; die Klang-Kennung ist der AL-Buffer.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OpenAlVoiceBackend()` | Erzeugt eine neue Instanz. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start(int voice, int sound, long offsetFrames, float gain)` | – | `voice`<br>`sound`<br>`offsetFrames`<br>`gain` | – | – |
| `void gain(int voice, float gain)` | – | `voice`<br>`gain` | – | – |
| `void stop(int voice)` | – | `voice` | – | – |
| `void close()` | – | – | – | – |

## `OpusVoicePacketDecoder`

```text
final class OpusVoicePacketDecoder implements VoicePacketDecoder
```

Opus-Bitstrom-Decoder hinter dem `VoicePacketDecoder`-SPI (`#2047`), auf Basis von Concentus (reine Java-Portierung von libopus 1.1, BSD-3-artige Lizenz). Ein Aufruf entspricht `opus_decode`: `decode(byte[], int, float[])` dekodiert ein Paket, `decodeFec(byte[], int, float[])` rekonstruiert den vorherigen , verlorenen Rahmen aus den In-Band-FEC-Daten (LBRR) des Folgepakets und `conceal(float[])` erzeugt per Opus-PLC einen Ersatzrahmen ohne Paket. Die Rahmengröße muss der Paketdauer entsprechen (2,5 / 5 / 10 / 20 / 40 / 60 ms); der Decoder ist mono. Nicht thread-sicher; der Zustand folgt dem Strom, daher pro Sender eine Instanz.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OpusVoicePacketDecoder(int sampleRate, int frameSamples)` | Erzeugt einen Mono-Decoder. | `sampleRate`: Ausgaberate: 8000, 12000, 16000, 24000 oder 48000 Hz<br>`frameSamples`: Samples je Paket (Paketdauer × Rate, z. B. 320 bei 20 ms und 16 kHz) | `IllegalArgumentException`: bei nicht unterstützter Rate oder Rahmengröße |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int sampleRate()` | – | – | – | – |
| `int frameSamples()` | – | – | – | – |
| `boolean supportsFec()` | – | – | – | – |
| `void decode(byte[] packet, int length, float[] out)` | – | `packet`<br>`length`<br>`out` | – | – |
| `void decodeFec(byte[] nextPacket, int length, float[] out)` | – | `nextPacket`<br>`length`<br>`out` | – | – |
| `void conceal(float[] out)` | – | `out` | – | – |

## `PartitionedConvolver`

```text
final class PartitionedConvolver
```

Gleichförmig partitionierte FFT-Faltung mit Overlap-Save (`#2039`). Die Impulsantwort wird in Partitionen der Blockgröße `B` zerlegt und einmalig in den Frequenzbereich transformiert; je Block werden ein Vorwärts- und ein Rückwärts-FFT (Größe `2B`) sowie eine Frequenzbereichs-Delay-Line aus den letzten Eingangsspektren ausgewertet. Der Aufwand pro Block ist konstant (keine Lastspitzen); die Ausgabe ist um genau `latencyFrames()` = `B` Frames verzögert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PartitionedConvolver(float[] impulseResponse, int blockSize)` | Erzeugt einen Faltungsprozessor. | `impulseResponse`: Impulsantwort (mindestens 1 Sample)<br>`blockSize`: Blockgröße/Partitionsgröße in Frames (Zweierpotenz, mindestens 16) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int latencyFrames()` | Liefert die Latenz. | – | Verzögerung der Ausgabe in Frames (= Blockgröße) | – |
| `int partitionCount()` | Liefert die Anzahl der IR-Partitionen. | – | Partitionen | – |
| `long blocksProcessed()` | Liefert die Zahl der bisher berechneten Blöcke. | – | Blockzähler | – |
| `void process(float[] input, float[] output, int frames)` | Faltet beliebig lange Blöcke; die Ausgabe ist um `latencyFrames()` Frames verzögert. Eingang und Ausgang dürfen identisch sein. | `input`: Eingang<br>`output`: Ausgang<br>`frames`: Anzahl Frames | – | – |

## `PeakingEq`

```text
final class PeakingEq implements DspNode
```

Parametrischer Glockenfilter (RBJ-Cookbook) mit live änderbarer Frequenz, Verstärkung und Güte; Grundlage der Knoten im Bode-Plot (`#2131`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FREQUENCY` | `int` | `0` | Parameter: Mittenfrequenz in Hz. |
| `GAIN_DB` | `int` | `1` | Parameter: Verstärkung in dB. |
| `Q` | `int` | `2` | Parameter: Güte. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PeakingEq(float sampleRate, float frequency, float gainDb, float q)` | Erzeugt den Filter. | `sampleRate`: Abtastrate in Hz<br>`frequency`: Mittenfrequenz<br>`gainDb`: Anhebung oder Absenkung<br>`q`: Güte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double[] coefficients()` | Aktuelle Koeffizienten. | – | `b0, b1, b2, a1, a2` | – |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `Phoneme`

```text
final enum Phoneme
```

Phoneminventar der deutschen Grapheme-zu-Phonem-Regeln samt akustischer Artikulationsparameter (`#2044`). Die Parameter (Formanten, Rauschgrenze, relativer Pegel zum lautesten Vokal, Mindestdauer) bilden die akustischen Prototypen des `ForcedAligner`. Diphthonge werden von `GermanG2p` in zwei Phoneme zerlegt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `A` | a. |
| `E` | e (lang). |
| `EPS` | ɛ. |
| `I` | i (lang). |
| `IKURZ` | ɪ. |
| `O` | o (lang). |
| `OKURZ` | ɔ. |
| `U` | u (lang). |
| `UKURZ` | ʊ. |
| `OE` | ø. |
| `OEKURZ` | œ. |
| `Y` | y. |
| `YKURZ` | ʏ. |
| `SCHWA` | Schwa. |
| `VOCALIC_R` | ɐ. |
| `M` | m. |
| `N` | n. |
| `NG` | ŋ. |
| `L` | l. |
| `R` | r. |
| `J` | j. |
| `F` | f. |
| `V` | v. |
| `S` | s. |
| `Z` | z. |
| `SH` | ʃ. |
| `CH_FRONT` | ç. |
| `CH_BACK` | x. |
| `H` | h. |
| `P` | p. |
| `B` | b. |
| `T` | t. |
| `D` | d. |
| `K` | k. |
| `G` | g. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Phoneme[] values()` | – | – | – | – |
| `static Phoneme valueOf(String name)` | – | `name` | – | – |
| `String symbol()` | SAMPA-artiges Symbol. | – | Symbol | – |
| `Phoneme.Kind kind()` | Lautklasse. | – | Klasse | – |
| `double f1()` | Erster Formant des Prototyps. | – | Hz | – |
| `double f2()` | Zweiter Formant des Prototyps. | – | Hz | – |
| `double f3()` | Dritter Formant des Prototyps. | – | Hz | – |
| `double noiseHz()` | Untere Rauschgrenze (Frikative, Verschluss-Burst). | – | Hz | – |
| `double levelDb()` | Pegel relativ zum lautesten Vokal. | – | dB | – |
| `int minFrames()` | Mindestdauer in 10-ms-Frames. | – | Frames | – |
| `boolean isVowel()` | Prüft, ob der Laut ein Vokal ist (Silbenkern). | – | `true` bei Vokal | – |
| `boolean isStop()` | Prüft, ob der Laut ein Verschlusslaut ist. | – | `true` bei Stop | – |

## `Phoneme.Kind`

```text
static final enum Phoneme.Kind
```

Lautklasse.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VOWEL` | Vokal. |
| `NASAL` | Nasal. |
| `LIQUID` | Liquid (l, r). |
| `GLIDE` | Gleitlaut. |
| `FRICATIVE` | Stimmloser Reibelaut. |
| `VOICED_FRICATIVE` | Stimmhafter Reibelaut. |
| `STOP` | Stimmloser Verschlusslaut. |
| `VOICED_STOP` | Stimmhafter Verschlusslaut. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Phoneme.Kind[] values()` | – | – | – | – |
| `static Phoneme.Kind valueOf(String name)` | – | `name` | – | – |

## `PitchDetector`

```text
final class PitchDetector
```

Grundfrequenz-Schätzung nach dem YIN-Verfahren (`#2150`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double detect(float[] frame, int sampleRate, double minHz, double maxHz)` | Schätzt den Grundton eines Fensters. | `frame`: Mono-Fenster, mindestens zwei Perioden von `minHz`<br>`sampleRate`: Abtastrate in Hz<br>`minHz`: tiefste gesuchte Frequenz<br>`maxHz`: höchste gesuchte Frequenz | Hz oder `0`, wenn das Fenster nicht periodisch ist | – |

## `PitchLossConcealer`

```text
final class PitchLossConcealer
```

Pitch-basierte Paketverlust-Verschleierung (PLC) für Sprache (`#2047`). Bei einem Verlust wird die Grundperiode (normierte Autokorrelation, 60–400 Hz) des zuletzt gehörten Signals zyklisch wiederholt und nach einer Haltezeit linear ausgeblendet. Der erste gute Rahmen nach dem Verlust wird über wenige Millisekunden mit der Fortsetzung der Verschleierung überblendet, sodass an keiner Naht ein Sprung entsteht. Decoder ohne eigene PLC (oder Tests) können die Klasse direkt verwenden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PitchLossConcealer(int sampleRate)` | Erzeugt einen Verschleierer. | `sampleRate`: Abtastrate in Hz (`>= 8000`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int consecutiveLosses()` | Anzahl aufeinanderfolgend verschleierter Rahmen. | – | Länge der aktuellen Verlustserie | – |
| `void observe(float[] frame)` | Meldet einen korrekt dekodierten Rahmen; nach einem Verlust wird er an der Naht überblendet (in place). | `frame`: dekodierter Rahmen (wird nach Verlusten im vorderen Bereich verändert) | – | – |
| `void conceal(float[] out)` | Erzeugt einen Ersatzrahmen. | `out`: Ausgabe | – | – |

## `PitchShifter`

```text
final class PitchShifter implements DspNode
```

Längenerhaltender Echtzeit-Tonhöhenverschieber um ±12 Halbtöne (`#2064`) nach dem WSOLA-Prinzip: Ein Lesezeiger läuft mit dem Tonhöhenverhältnis durch einen Ringpuffer und springt, sobald er seinen Arbeitsbereich verlässt, an die ähnlichste Stelle (Kreuzkorrelation mit Sub-Sample-Verfeinerung), mit kurzer Überblendung. Allokationsfrei.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PARAM_SEMITONES` | `int` | `0` | Parameter-ID für die Verschiebung in Halbtönen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PitchShifter(float semitones)` | Erzeugt den Verschieber. | `semitones`: Verschiebung in Halbtönen (-12 bis 12) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `PlaybackProfile`

```text
final enum PlaybackProfile
```

Ausgabeprofile für typische Wiedergabegeräte (`#2127`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HEADPHONES` | Kopfhörer: Übersprechen zwischen den Ohren. |
| `TV` | Fernseher: Hochpass bei 60 Hz und sanfte Verdichtung lauter Spitzen. |
| `HANDHELD_SPEAKER` | Handheld-Lautsprecher: virtueller Bass und Hochpass bei 110 Hz. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlaybackProfile[] values()` | – | – | – | – |
| `static PlaybackProfile valueOf(String name)` | – | `name` | – | – |
| `PlaybackProfile.Stereo create(float sampleRate)` | Erzeugt die Verarbeitung des Profils. | `sampleRate`: Abtastrate in Hz | Stereo-Prozessor mit eigenem Zustand | – |

## `PlaybackProfile.Stereo`

```text
static interface PlaybackProfile.Stereo
```

Stereo-Verarbeitung eines Profils.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[] left, float[] right, int frames)` | Verarbeitet einen Block an Ort und Stelle. | `left`: linker Kanal<br>`right`: rechter Kanal<br>`frames`: Anzahl Frames | – | – |

## `PlosiveGuard`

```text
final class PlosiveGuard implements DspNode
```

Pop-Schutz (`#2195`): teilt bei 90 Hz (Linkwitz-Riley 4. Ordnung) und regelt das Tiefband nur ab, solange unter 70 Hz ein Stoß liegt. Tiefe Grundstimmen darüber bleiben unberührt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlosiveGuard(float sampleRate)` | Erzeugt den Filter. | `sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | Parameter 0: Schwelle des Stoßes (linear). | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `PolyBlepSynth`

```text
final class PolyBlepSynth
```

Polyphoner PolyBLEP-Subtraktiv-Synthesizer (`#2042`). Je Stimme: ein aliasing-reduzierter Oszillator (Sägezahn, Puls, Dreieck oder Rauschen), zwei in Reihe geschaltete Topology-Preserving-Transform-State-Variable-Filter (Dual-SVF) und drei DADSR-Hüllkurven (Delay, Attack, Decay, Sustain, Release): Hüllkurve 1 steuert die Lautstärke, Hüllkurve 2 die Filter-Eckfrequenz (in Oktaven) und Hüllkurve 3 die Tonhöhe (in Halbtönen). Die Sprungstellen der Oszillatoren werden mit einem vierpunktigen PolyBLEP-Residuum (Sprungantwort des kubischen B-Spline-Kerns, Stützweite 4 Samples) geglättet; das drückt Aliasing weit stärker als das übliche zweipunktige Residuum. Sind alle Stimmen belegt, wird per Voice-Stealing die am weitesten ausgeklungene Release-Stimme (sonst die älteste) übernommen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PolyBlepSynth(int sampleRate, int maxVoices)` | Erzeugt den Synthesizer. | `sampleRate`: Abtastrate in Hz<br>`maxVoices`: maximale Stimmenzahl | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setPatch(PolyBlepSynth.Patch newPatch)` | Setzt den Klang für alle Stimmen. | `newPatch`: Klangparameter | – | – |
| `int activeVoices()` | Zahl der aktuell klingenden Stimmen. | – | aktive Stimmen | – |
| `void noteOn(int note, int velocity)` | Startet eine Note; stiehlt bei Vollbelegung eine Stimme. | `note`: MIDI-Notennummer<br>`velocity`: Anschlagstärke `0..127` | – | – |
| `boolean isNoteHeld(int note)` | Prüft, ob eine Note gerade gehalten (Taste gedrückt, Stimme aktiv) wird. | `note`: MIDI-Notennummer | `true` wenn eine aktive, nicht freigegebene Stimme diese Note spielt | – |
| `void noteOff(int note)` | Beendet eine Note (Release-Phase). | `note`: MIDI-Notennummer | – | – |
| `void render(float[] out, int offset, int frames)` | Rendert und addiert alle Stimmen in einen Mono-Puffer (der Puffer wird zuerst gelöscht). | `out`: Zielpuffer<br>`offset`: Startindex<br>`frames`: Anzahl Frames | – | – |

## `PolyBlepSynth.Dadsr`

```text
static final record PolyBlepSynth.Dadsr
```

DADSR-Hüllkurvenparameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `delay` | `double` | Verzögerung in Sekunden |
| `attack` | `double` | Anstiegszeit in Sekunden |
| `decay` | `double` | Abfallzeit in Sekunden |
| `sustain` | `double` | Haltepegel `0..1` |
| `release` | `double` | Ausklingzeit in Sekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Dadsr(double delay, double attack, double decay, double sustain, double release)` | – | `delay`<br>`attack`<br>`decay`<br>`sustain`<br>`release` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double delay()` | – | – | – | – |
| `double attack()` | – | – | – | – |
| `double decay()` | – | – | – | – |
| `double sustain()` | – | – | – | – |
| `double release()` | – | – | – | – |

## `PolyBlepSynth.FilterMode`

```text
static final enum PolyBlepSynth.FilterMode
```

Filtermodus eines SVF.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOWPASS` | Tiefpass. |
| `HIGHPASS` | Hochpass. |
| `BANDPASS` | Bandpass. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PolyBlepSynth.FilterMode[] values()` | – | – | – | – |
| `static PolyBlepSynth.FilterMode valueOf(String name)` | – | `name` | – | – |

## `PolyBlepSynth.Patch`

```text
static final record PolyBlepSynth.Patch
```

Klangparameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `waveform` | `PolyBlepSynth.Waveform` | Oszillator-Wellenform |
| `pulseWidth` | `double` | Pulsbreite `0.05..0.95` |
| `filter1` | `PolyBlepSynth.FilterMode` | Modus des ersten SVF |
| `cutoff1Hz` | `double` | Eckfrequenz des ersten SVF |
| `filter2` | `PolyBlepSynth.FilterMode` | Modus des zweiten SVF |
| `cutoff2Hz` | `double` | Eckfrequenz des zweiten SVF |
| `resonance` | `double` | Resonanz beider Filter `0..1` |
| `ampEnv` | `PolyBlepSynth.Dadsr` | Lautstärke-Hüllkurve |
| `filterEnv` | `PolyBlepSynth.Dadsr` | Filter-Hüllkurve |
| `filterEnvOctaves` | `double` | Hub der Filter-Hüllkurve in Oktaven |
| `pitchEnv` | `PolyBlepSynth.Dadsr` | Tonhöhen-Hüllkurve |
| `pitchEnvSemitones` | `double` | Hub der Tonhöhen-Hüllkurve in Halbtönen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Patch(PolyBlepSynth.Waveform waveform, double pulseWidth, PolyBlepSynth.FilterMode filter1, double cutoff1Hz, PolyBlepSynth.FilterMode filter2, double cutoff2Hz, double resonance, PolyBlepSynth.Dadsr ampEnv, PolyBlepSynth.Dadsr filterEnv, double filterEnvOctaves, PolyBlepSynth.Dadsr pitchEnv, double pitchEnvSemitones)` | – | `waveform`<br>`pulseWidth`<br>`filter1`<br>`cutoff1Hz`<br>`filter2`<br>`cutoff2Hz`<br>`resonance`<br>`ampEnv`<br>`filterEnv`<br>`filterEnvOctaves`<br>`pitchEnv`<br>`pitchEnvSemitones` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PolyBlepSynth.Patch open(PolyBlepSynth.Waveform waveform)` | Neutraler Standardklang: offener Sägezahn mit kurzer Hüllkurve. | `waveform`: Wellenform | Patch ohne wirksame Filterung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PolyBlepSynth.Waveform waveform()` | – | – | – | – |
| `double pulseWidth()` | – | – | – | – |
| `PolyBlepSynth.FilterMode filter1()` | – | – | – | – |
| `double cutoff1Hz()` | – | – | – | – |
| `PolyBlepSynth.FilterMode filter2()` | – | – | – | – |
| `double cutoff2Hz()` | – | – | – | – |
| `double resonance()` | – | – | – | – |
| `PolyBlepSynth.Dadsr ampEnv()` | – | – | – | – |
| `PolyBlepSynth.Dadsr filterEnv()` | – | – | – | – |
| `double filterEnvOctaves()` | – | – | – | – |
| `PolyBlepSynth.Dadsr pitchEnv()` | – | – | – | – |
| `double pitchEnvSemitones()` | – | – | – | – |

## `PolyBlepSynth.Waveform`

```text
static final enum PolyBlepSynth.Waveform
```

Oszillator-Wellenformen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SAW` | Sägezahn. |
| `PULSE` | Puls mit einstellbarer Breite. |
| `TRIANGLE` | Dreieck (integrierter bandbegrenzter Rechteck). |
| `NOISE` | Weißes Rauschen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PolyBlepSynth.Waveform[] values()` | – | – | – | – |
| `static PolyBlepSynth.Waveform valueOf(String name)` | – | `name` | – | – |

## `PortalFilter`

```text
final class PortalFilter implements DspNode
```

Stufenlose Tür- bzw. Fensteröffnung (`#2055`): Der Öffnungsfaktor blendet den Tiefpass logarithmisch von `{@value #CLOSED_HZ}` auf `{@value #OPEN_HZ}` Hz und den Pegel von der Wandtransmission auf 1.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PARAM_OPEN` | `int` | `0` | Parameter-ID für das Öffnungsziel (0–1). |
| `CLOSED_HZ` | `float` | `450.0` | Grenzfrequenz bei geschlossener Tür in Hz. |
| `OPEN_HZ` | `float` | `20000.0` | Grenzfrequenz bei offener Tür in Hz. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortalFilter(float sampleRate, float closedGain)` | Erzeugt den Filter mit geschlossenem Portal. | `sampleRate`: Abtastrate in Hz<br>`closedGain`: lineare Transmission der geschlossenen Tür | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void moveTo(double openFactor, double seconds)` | Fährt den Öffnungsfaktor gleichmäßig auf ein Ziel. | `openFactor`: 0 (zu) bis 1 (offen)<br>`seconds`: Dauer | – | – |
| `double cutoffHz()` | Aktuelle Grenzfrequenz. | – | Hz | – |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `ProximityVoiceRouter`

```text
final class ProximityVoiceRouter
```

Ein entfernter Sprecher (`#2086`): in Hörweite räumlich mit Abstandspegel, darüber hinaus auf einem Funk-Bus mit Bandpass und Squelch-Klick. Der Wechsel wird 20 ms überblendet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProximityVoiceRouter(float sampleRate, float range)` | Erzeugt den Router. | `sampleRate`: Abtastrate in Hz<br>`range`: Hörweite in m | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setDistance(float distance)` | Übernimmt den Abstand; 5 % Hysterese verhindern Flattern an der Grenze. | `distance`: Abstand in m | – | – |
| `boolean isRadio()` | Ist der Funk aktiv? | – | `true` außerhalb der Hörweite | – |
| `void process(float[] voice, float[] proximity, float[] radioBus, int frames)` | Verteilt die Stimme auf beide Busse. | `voice`: Eingang<br>`proximity`: Ausgang für die 3D-Raumakustik<br>`radioBus`: Ausgang für den Funk-Bus<br>`frames`: Anzahl Frames | – | – |
