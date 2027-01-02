# `de.swfdtf.audio`: RadioTuner bis ZeroLatencyConvolver

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `RadioTuner`

```text
final class RadioTuner
```

Analoges Sendersuchen (`#2187`): zwischen Sendern Rauschen, knapp daneben ein Überlagerungspfeifen, auf dem Sender klar.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RadioTuner(float sampleRate)` | Erzeugt den Empfänger. | `sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double reception(double tunedMhz, double stationMhz)` | Empfangsstärke eines Senders. | `tunedMhz`: eingestellt<br>`stationMhz`: Sender | `0..1` | – |
| `void render(double tunedMhz, double[] stationMhz, float[][] programmes, float[] out, int frames)` | Mischt Sender, Rauschen und Pfeifen. | `tunedMhz`: eingestellt<br>`stationMhz`: Frequenzen der Sender<br>`programmes`: Programm je Sender<br>`out`: Ausgang<br>`frames`: Anzahl Frames | – | – |

## `ResonatorBank`

```text
final class ResonatorBank implements DspNode
```

32 abstimmbare Resonator-Kämme (`#2115`); Eingang und Ausgang dürfen derselbe Puffer sein. Parameter `{@value #FEEDBACK}`: Rückkopplung `0..0.99`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FEEDBACK` | `int` | `0` | Parameter: Rückkopplung. |
| `BANDS` | `int` | `32` | Zahl der Bänder. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ResonatorBank(float sampleRate)` | Erzeugt die Bank, gestimmt auf Halbtöne ab 110 Hz. | `sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void tune(int band, float hz)` | Stimmt ein Band. | `band`: `0..31`<br>`hz`: Grundfrequenz | – | – |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `ScalaTuning`

```text
final class ScalaTuning
```

Mikrotonale Stimmung aus Scala-Dateien (`#2170`): `.scl` liefert die Stufen, eine optionale `.kbm` die Referenztaste und -frequenz (lineare Belegung). Synthesizer fragen `frequency(int)`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ScalaTuning parse(String scl)` | Liest eine `.scl`-Datei. | `scl`: Inhalt | Stimmung mit A4 = 440 Hz auf Taste 69 | `IllegalArgumentException`: bei fehlerhaftem Inhalt |
| `ScalaTuning keyboardMapping(String kbm)` | Übernimmt Referenztaste und -frequenz einer `.kbm`-Datei. | `kbm`: Inhalt | `this` | – |
| `double frequency(int note)` | Frequenz einer MIDI-Taste. | `note`: Taste | Hz | – |

## `SfzInstrument`

```text
final class SfzInstrument
```

SFZ-Instrument mit `<global>`, `<group>`, `<region>`, Tasten- und Anschlagsbereichen und Round-Robin (`#2072`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SfzInstrument parse(String text)` | Liest eine SFZ-Beschreibung. | `text`: Inhalt der Datei | Instrument | `IllegalArgumentException`: bei Regionen ohne Sample oder ungültigen Zahlen |
| `List<SfzInstrument.Region> regions()` | Alle Bereiche in Dateireihenfolge. | – | unveränderliche Liste | – |
| `List<SfzInstrument.Region> noteOn(int note, int velocity)` | Wählt die Bereiche eines Anschlags und schaltet die Round-Robin-Folge der Taste weiter. | `note`: MIDI-Note<br>`velocity`: Anschlag 1–127 | zu spielende Bereiche | – |

## `SfzInstrument.Region`

```text
static final record SfzInstrument.Region
```

Ein Bereich.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sample` | `String` | Pfad der Sample-Datei |
| `loKey` | `int` | unterste Note |
| `hiKey` | `int` | oberste Note |
| `keyCenter` | `int` | Note, in der das Sample aufgenommen ist |
| `loVel` | `int` | kleinster Anschlag (1–127) |
| `hiVel` | `int` | größter Anschlag |
| `seqLength` | `int` | Länge der Round-Robin-Folge |
| `seqPosition` | `int` | Platz in der Folge ab 1 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Region(String sample, int loKey, int hiKey, int keyCenter, int loVel, int hiVel, int seqLength, int seqPosition)` | – | `sample`<br>`loKey`<br>`hiKey`<br>`keyCenter`<br>`loVel`<br>`hiVel`<br>`seqLength`<br>`seqPosition` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double pitchRatio(int note)` | Wiedergabegeschwindigkeit für eine Note. | `note`: MIDI-Note | Faktor | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String sample()` | – | – | – | – |
| `int loKey()` | – | – | – | – |
| `int hiKey()` | – | – | – | – |
| `int keyCenter()` | – | – | – | – |
| `int loVel()` | – | – | – | – |
| `int hiVel()` | – | – | – | – |
| `int seqLength()` | – | – | – | – |
| `int seqPosition()` | – | – | – | – |

## `SidechainRoutingMatrix`

```text
final class SidechainRoutingMatrix
```

Dynamische Sidechain-Routing-Matrix zwischen Bussen (`#2038`). Jede Route koppelt einen RMS- oder Peak-Detektor auf einem Quellbus mit einer Gain-Reduction im Zielbus: entweder als Breitband-Kompressor oder als dynamisches EQ-Band (nur der Frequenzbereich `eqLowHz … eqHighHz` wird abgesenkt). Ratio, Attack und Release gelten für die Gain-Reduction in dB. Die Matrix wirkt als Vorstufe auf die Bus-Eingangspuffer vor `AudioBusMatrix#process`; Routen werden in Einfügereihenfolge abgearbeitet und lesen ihre Quelle im aktuellen Zustand der Puffer.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SidechainRoutingMatrix(float sampleRate)` | Erzeugt eine leere Matrix. | `sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addRoute(SidechainRoutingMatrix.Route route)` | Fügt eine Route hinzu. | `route`: Route (Kennung muss neu sein) | – | – |
| `double gainReductionDb(String routeId)` | Liefert die zuletzt berechnete Gain-Reduction einer Route. | `routeId`: Kennung | Gain-Reduction in dB (`>= 0`) | – |
| `void process(Map<String, float[]> busBuffers, int frames)` | Wendet alle Routen auf einen Block an. Fehlende Quell- oder Zielbusse werden übersprungen (Stille). | `busBuffers`: Busname → Mono-Puffer; Zielpuffer werden in place verändert<br>`frames`: Anzahl Frames | – | – |

## `SidechainRoutingMatrix.Detector`

```text
static final enum SidechainRoutingMatrix.Detector
```

Pegeldetektor der Quelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RMS` | Gleitender Effektivwert (10 ms). |
| `PEAK` | Spitzenwert mit 20 ms Abklingen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SidechainRoutingMatrix.Detector[] values()` | – | – | – | – |
| `static SidechainRoutingMatrix.Detector valueOf(String name)` | – | `name` | – | – |

## `SidechainRoutingMatrix.Route`

```text
static final record SidechainRoutingMatrix.Route
```

Eine Sidechain-Route.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Kennung |
| `sourceBus` | `String` | Bus, dessen Pegel erfasst wird |
| `targetBus` | `String` | Bus, der abgesenkt wird |
| `detector` | `SidechainRoutingMatrix.Detector` | Detektor |
| `thresholdDb` | `double` | Schwelle in dBFS |
| `ratio` | `double` | Ratio (`>= 1`) |
| `attackMs` | `double` | Attack der Gain-Reduction in ms (`> 0`) |
| `releaseMs` | `double` | Release der Gain-Reduction in ms (`> 0`) |
| `eqLowHz` | `double` | untere Bandgrenze in Hz oder `0` für Breitband |
| `eqHighHz` | `double` | obere Bandgrenze in Hz oder `0` für Breitband |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Route(String id, String sourceBus, String targetBus, SidechainRoutingMatrix.Detector detector, double thresholdDb, double ratio, double attackMs, double releaseMs, double eqLowHz, double eqHighHz)` | Prüft die Parameter. | `id`<br>`sourceBus`<br>`targetBus`<br>`detector`<br>`thresholdDb`<br>`ratio`<br>`attackMs`<br>`releaseMs`<br>`eqLowHz`<br>`eqHighHz` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SidechainRoutingMatrix.Route compressor(String id, String sourceBus, String targetBus, SidechainRoutingMatrix.Detector detector, double thresholdDb, double ratio, double attackMs, double releaseMs)` | Breitband-Kompressor-Route. | `id`: Kennung<br>`sourceBus`: Quellbus<br>`targetBus`: Zielbus<br>`detector`: Detektor<br>`thresholdDb`: Schwelle in dBFS<br>`ratio`: Ratio<br>`attackMs`: Attack in ms<br>`releaseMs`: Release in ms | Route | – |
| `static SidechainRoutingMatrix.Route dynamicEq(String id, String sourceBus, String targetBus, SidechainRoutingMatrix.Detector detector, double thresholdDb, double ratio, double attackMs, double releaseMs, double lowHz, double highHz)` | Dynamische-EQ-Route für ein Frequenzband. | `id`: Kennung<br>`sourceBus`: Quellbus<br>`targetBus`: Zielbus<br>`detector`: Detektor<br>`thresholdDb`: Schwelle in dBFS<br>`ratio`: Ratio<br>`attackMs`: Attack in ms<br>`releaseMs`: Release in ms<br>`lowHz`: untere Bandgrenze in Hz<br>`highHz`: obere Bandgrenze in Hz | Route | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String sourceBus()` | – | – | – | – |
| `String targetBus()` | – | – | – | – |
| `SidechainRoutingMatrix.Detector detector()` | – | – | – | – |
| `double thresholdDb()` | – | – | – | – |
| `double ratio()` | – | – | – | – |
| `double attackMs()` | – | – | – | – |
| `double releaseMs()` | – | – | – | – |
| `double eqLowHz()` | – | – | – | – |
| `double eqHighHz()` | – | – | – | – |

## `SimulatedStemSource`

```text
final class SimulatedStemSource implements StemPlaybackSource
```

Headless Referenz-`StemPlaybackSource`: simuliert eine Stem-Quelle mit eigener, leicht abweichender Taktquelle (Skew in ppm), 32.32-Festkomma-Positionsmeldung wie `AL_SAMPLE_OFFSET_LATENCY_SOFT` und optionalem Messjitter (`#2023`). Mit hinterlegten Samples rendert `render(float[], int)` per `LagrangeResampler` an der korrigierten Position; `advance(int)` bewegt nur die Position (Langzeit-Simulation).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedStemSource(float[] samples, int nativeRate, int masterRate, double skewPpm, double jitterSamples, long seed)` | Erzeugt eine simulierte Quelle. | `samples`: Mono-Samples (darf `null` sein, wenn nur simuliert wird)<br>`nativeRate`: native Abtastrate des Stems<br>`masterRate`: Abtastrate der Master-Uhr<br>`skewPpm`: Taktabweichung der Quelle in ppm<br>`jitterSamples`: maximaler Messjitter der Positionsmeldung in Samples<br>`seed`: Seed für deterministischen Jitter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double step()` | Schrittweite in nativen Samples pro Master-Frame inklusive Skew und Korrektur. | – | Schrittweite | – |
| `void advance(int masterFrames)` | Bewegt die Wiedergabeposition um `masterFrames` Master-Frames weiter. | `masterFrames`: Anzahl Master-Frames | – | – |
| `void render(float[] out, int frames)` | Rendert `frames` Master-Frames per Lagrange-Resampling und bewegt die Position weiter. | `out`: Ausgabepuffer<br>`frames`: Anzahl Frames | – | – |
| `double truePosition()` | Exakte (ungemessene) interne Position in nativen Samples. | – | wahre Position | – |
| `double playbackPositionSamples()` | – | – | – | – |
| `void setRateCorrection(double newRatio)` | – | `newRatio` | – | – |
| `double rateCorrection()` | Aktuell gesetzter Korrekturfaktor. | – | Ratenfaktor | – |
| `int nativeSampleRate()` | – | – | – | – |

## `SmfParser`

```text
final class SmfParser
```

Standard-MIDI-File-Parser für Typ 0 und Typ 1 (`#2041`). Dekodiert `MThd`/`MTrk`-Chunks inklusive Running Status, variabler Längen, Tempo-Meta-Events, Pitch-Bend, Control-Change-Automationen, RPN (CC 101/100 mit Data Entry CC 6/38 werden zu einem synthetischen `Kind#RPN`-Event verdichtet) und Loop-Regionen (Marker-Texte `loopStart`/`loopEnd` sowie CC 111 als Loop-Beginn). Alle Spuren werden in eine nach Tick sortierte Ereignisliste zusammengeführt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SmfParser.SmfData parse(byte[] bytes)` | Parst eine SMF-Datei. | `bytes`: Dateiinhalt | dekodierte Daten | `IOException`: bei ungültigem oder nicht unterstütztem (Typ 2) Format |

## `SmfParser.Kind`

```text
static final enum SmfParser.Kind
```

Ereignisart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NOTE_ON` | Note an (`d1 = Note`, `d2 = Velocity`). |
| `NOTE_OFF` | Note aus (`d1 = Note`, `d2 = Velocity`). |
| `CONTROL_CHANGE` | Control Change (`d1 = Controller`, `d2 = Wert`). |
| `PROGRAM_CHANGE` | Programmwechsel (`d1 = Programm`). |
| `PITCH_BEND` | Pitch Bend (`d1 = 14-Bit-Wert 0..16383`). |
| `RPN` | Registered Parameter (`d1 = Parameternummer 14 Bit`, `d2 = Wert 14 Bit`). |
| `TEMPO` | Tempo-Meta (`d1 = Mikrosekunden je Viertelnote`). |
| `LOOP_START` | Loop-Beginn. |
| `LOOP_END` | Loop-Ende. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SmfParser.Kind[] values()` | – | – | – | – |
| `static SmfParser.Kind valueOf(String name)` | – | `name` | – | – |

## `SmfParser.MidiEvent`

```text
static final record SmfParser.MidiEvent
```

Ein dekodiertes Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tick` | `long` | absoluter Tick |
| `kind` | `SmfParser.Kind` | Ereignisart |
| `channel` | `int` | MIDI-Kanal `0..15` (bei Meta-Events 0) |
| `d1` | `int` | erster Datenwert |
| `d2` | `int` | zweiter Datenwert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MidiEvent(long tick, SmfParser.Kind kind, int channel, int d1, int d2)` | – | `tick`<br>`kind`<br>`channel`<br>`d1`<br>`d2` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long tick()` | – | – | – | – |
| `SmfParser.Kind kind()` | – | – | – | – |
| `int channel()` | – | – | – | – |
| `int d1()` | – | – | – | – |
| `int d2()` | – | – | – | – |

## `SmfParser.SmfData`

```text
static final record SmfParser.SmfData
```

Dekodierte Datei.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `format` | `int` | SMF-Format (0 oder 1) |
| `trackCount` | `int` | Zahl der Spuren |
| `ticksPerQuarter` | `int` | Ticks je Viertelnote (`> 0`) oder `0` bei SMPTE-Division |
| `ticksPerSecond` | `int` | Ticks je Sekunde bei SMPTE-Division, sonst `0` |
| `events` | `List<SmfParser.MidiEvent>` | nach Tick sortierte Ereignisse aller Spuren |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SmfData(int format, int trackCount, int ticksPerQuarter, int ticksPerSecond, List<SmfParser.MidiEvent> events)` | – | `format`<br>`trackCount`<br>`ticksPerQuarter`<br>`ticksPerSecond`<br>`events` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int format()` | – | – | – | – |
| `int trackCount()` | – | – | – | – |
| `int ticksPerQuarter()` | – | – | – | – |
| `int ticksPerSecond()` | – | – | – | – |
| `List<SmfParser.MidiEvent> events()` | – | – | – | – |

## `SmfSequencer`

```text
final class SmfSequencer
```

Sample-genauer SMF-Event-Sequencer auf lock-freier Event-Timeline (`#2041`). Beim Aufbau werden alle Tick-Zeitstempel einmalig über die Tempo-Map in absolute Sample-Frames umgerechnet. Die Umrechnung ist exakt ganzzahlig : Je Tempo-Segment wird der Zähler `Σ ticks · tempo · sampleRate` über dem festen Nenner `ticksPerQuarter · 10^6` akkumuliert und erst am Ende einmal gerundet. Dadurch gibt es keinen kumulierenden Gleitkommafehler, und die Position bleibt über beliebig viele Takte an die Audio-Sample-Uhr gekoppelt: der Sequencer zählt ausschließlich die gerenderten Frames. Die Timeline besteht aus unveränderlichen Struct-of-Arrays und wird nach dem Bau nie mehr verändert. Der Render-Thread ruft `render` allokationsfrei auf; der Steuer-Thread setzt `seek`/`setPlaying` über `AtomicLong`/`volatile`, ohne Sperren.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SmfSequencer(SmfParser.SmfData smf, int sampleRate)` | Baut die Timeline. | `smf`: dekodierte Datei<br>`sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int eventCount()` | Anzahl der Ereignisse der Timeline. | – | Ereigniszahl | – |
| `long totalFrames()` | Frame des letzten Ereignisses. | – | Gesamtlänge in Frames | – |
| `long frameOf(int index)` | Frame des `i`-ten Ereignisses. | `index`: Ereignisindex | Frame | – |
| `long positionFrames()` | Aktuelle Wiedergabeposition (gerenderte Frames innerhalb der Timeline). | – | Position in Frames | – |
| `long loopCount()` | Wie oft die Loop-Region bisher durchlaufen wurde. | – | Loop-Durchläufe | – |
| `void setPlaying(boolean value)` | Setzt Wiedergabe/Pause (thread-sicher). | `value`: `true` zum Abspielen | – | – |
| `void seek(long frame)` | Fordert einen Sprung an, der beim nächsten `render` wirksam wird (thread-sicher). | `frame`: Zielposition in Frames | – | – |
| `void render(int blockFrames, SmfSequencer.EventSink sink)` | Rendert einen Block und liefert alle fälligen Ereignisse sample-genau; behandelt Loop-Sprünge innerhalb des Blocks. Pausiert der Sequencer, wird die Position nicht verändert. | `blockFrames`: Blocklänge in Frames<br>`sink`: Ereignisempfänger | – | – |

## `SmfSequencer.EventSink`

```text
static interface SmfSequencer.EventSink
```

Empfänger der Sequencer-Ereignisse (muss allokationsfrei arbeiten).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onEvent(SmfParser.Kind kind, int channel, int d1, int d2, int frameOffset)` | Wird je fälligem Ereignis aufgerufen. | `kind`: Ereignisart<br>`channel`: MIDI-Kanal<br>`d1`: erster Datenwert<br>`d2`: zweiter Datenwert<br>`frameOffset`: Frame-Offset innerhalb des gerade gerenderten Blocks | – | – |

## `SofaHrirProfile`

```text
final class SofaHrirProfile
```

Binaurales HRTF-Profil aus einer SOFA-Datei (`#2050`), Konvention `SimpleFreeFieldHRIR`. Gelesen werden der NetCDF-Classic-Container (CDF-1/CDF-2, siehe `NetcdfClassicReader`) und – wie die gängigen Veröffentlichungen (MIT KEMAR, SADIE II) – NetCDF-4/HDF5-Container über jHDF (`Hdf5SofaReader`). Gelesen werden `SourcePosition` (sphärisch in Grad oder kartesisch in Metern), `Data.IR` `[M, 2, N]`, `Data.SamplingRate` und optional `Data.Delay`. Interpolation: Je Ohr wird die Laufzeit als tieffrequente Gruppenlaufzeit (200 bis 1600 Hz) bestimmt. Aus den acht nächstgelegenen Messpunkten wird das kleinste umschließende sphärische Dreieck gewählt (baryzentrische Gewichte; Rückfall: inverser quadratischer Abstand über vier Punkte). Die Impulsantworten werden gewichtet gemittelt, nachdem jede per gefenstertem Sinc auf die gemeinsame, gewichtete Laufzeit verschoben wurde. So bleibt die interaurale Laufzeitdifferenz (ITD) beim Überblenden erhalten und Kammfilter an den Pinna-Kerben werden vermieden. Azimut folgt SOFA (0° vorn, gegen den Uhrzeigersinn, 90° links), Elevation positiv nach oben.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SofaHrirProfile load(Path file)` | Lädt eine SOFA-Datei (NetCDF Classic oder NetCDF-4/HDF5). | `file`: Pfad | Profil | `IOException`: bei Lese-, Format- oder Konventionsfehlern |
| `static SofaHrirProfile parse(byte[] bytes)` | Parst eine SOFA-Datei (NetCDF Classic oder NetCDF-4/HDF5). | `bytes`: Dateiinhalt | Profil | `IOException`: bei Format- oder Konventionsfehlern |
| `int sampleRate()` | Abtastrate der Impulsantworten. | – | Rate in Hz | – |
| `int length()` | Länge einer Impulsantwort. | – | Samples | – |
| `int measurementCount()` | Anzahl der Messpunkte. | – | Anzahl | – |
| `double azimuthDegrees(int index)` | Azimut eines Messpunkts. | `index`: Index | Grad in \[0, 360) | – |
| `double elevationDegrees(int index)` | Elevation eines Messpunkts. | `index`: Index | Grad | – |
| `float[][] hrir(double azimuthDeg, double elevationDeg)` | Interpolierte Impulsantworten für eine Richtung. | `azimuthDeg`: Azimut in Grad (0 vorn, 90 links)<br>`elevationDeg`: Elevation in Grad (positiv oben) | `[2][length]` (links, rechts); an Messpunkten exakt die gespeicherten Daten | – |
| `double itdSeconds(double azimuthDeg, double elevationDeg)` | Interaurale Laufzeitdifferenz einer Richtung (`Laufzeit rechts − Laufzeit links`); positiv, wenn die Quelle links liegt. | `azimuthDeg`: Azimut in Grad<br>`elevationDeg`: Elevation in Grad | ITD in Sekunden | – |

## `SoundBank`

```text
final class SoundBank
```

Gebündelte Klangdateien mit Index im Kopf (`.vsbank`), speichergemappt gelesen und mit begrenztem LRU-Speicher dekodiert (`#2087`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void write(Path target, Map<String, byte[]> assets)` | Schreibt eine Bank. | `target`: Datei<br>`assets`: Name je WAV- oder OGG-Inhalt | – | `IOException`: bei Schreibfehlern |
| `static SoundBank open(Path file, long budgetBytes)` | Öffnet eine Bank. | `file`: Datei<br>`budgetBytes`: Obergrenze für dekodierte Samples im Speicher | Bank | `IOException`: bei Lesefehlern oder falschem Format |
| `AudioDecoder.DecodedAudio get(String name)` | Liefert einen dekodierten Klang. | `name`: Name in der Bank | Klang | `IOException`: bei unbekanntem Namen oder defekten Daten |
| `void prefetch(String scene, Map<String, List<String>> successors, Map<String, ? extends Collection<String>> sounds)` | Lädt vorausschauend die Klänge aller Szenen, die von der aktuellen aus direkt erreichbar sind, solange sie ins Budget passen. | `scene`: aktuelle Szene<br>`successors`: Folgeszenen je Szene<br>`sounds`: Klänge je Szene | – | `IOException`: bei unbekannten Namen |
| `long cachedBytes()` | Belegter Speicher für dekodierte Samples. | – | Bytes | – |

## `SoundDelayLine`

```text
final class SoundDelayLine implements DspNode
```

Laufzeit des Schalls über die Entfernung (`#2125`). Parameter `{@value #DISTANCE}`: Meter; Änderungen gleiten, wodurch sich beim Nähern die Tonhöhe wie beim Doppler-Effekt verschiebt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DISTANCE` | `int` | `0` | Parameter: Entfernung in Metern. |
| `SPEED_OF_SOUND` | `double` | `343.0` | Schallgeschwindigkeit in m/s. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SoundDelayLine(float sampleRate, float maxMeters)` | Erzeugt die Leitung. | `sampleRate`: Abtastrate in Hz<br>`maxMeters`: größte Entfernung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `SoundscapeCycle`

```text
final class SoundscapeCycle
```

Tierstimmen nach Tageszeit und Jahreszeit (`#2193`), weich ineinander geblendet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float gain(SoundscapeCycle.Layer layer, double hour, SoundscapeCycle.Season season)` | Pegel einer Schicht. | `layer`: Schicht<br>`hour`: Spielzeit in Stunden, beliebig groß<br>`season`: Jahreszeit | `0..1` | – |

## `SoundscapeCycle.Layer`

```text
static final enum SoundscapeCycle.Layer
```

Schichten mit Mittelpunkt und halber Breite in Stunden.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SONGBIRDS` | Singvögel am Morgen. |
| `CICADAS` | Zikaden am Nachmittag. |
| `CRICKETS` | Grillen am Abend. |
| `OWLS` | Eulen in der Nacht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SoundscapeCycle.Layer[] values()` | – | – | – | – |
| `static SoundscapeCycle.Layer valueOf(String name)` | – | `name` | – | – |

## `SoundscapeCycle.Season`

```text
static final enum SoundscapeCycle.Season
```

Jahreszeit.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SPRING` | Frühling. |
| `SUMMER` | Sommer. |
| `AUTUMN` | Herbst. |
| `WINTER` | Winter: keine Insekten, weniger Vögel. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SoundscapeCycle.Season[] values()` | – | – | – | – |
| `static SoundscapeCycle.Season valueOf(String name)` | – | `name` | – | – |

## `SpectralDenoiser`

```text
final class SpectralDenoiser
```

Wiener-Filter im Kurzzeitspektrum gegen stationäres Rauschen (`#2084`). Das Rauschprofil wird aus einem Abschnitt ohne Sprache gelernt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpectralDenoiser()` | Erzeugt den Filter ohne Rauschprofil (lässt alles durch). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void learnNoise(float[] noiseOnly)` | Lernt das Rauschprofil. | `noiseOnly`: mindestens 512 Samples ohne Nutzsignal | – | – |
| `float[] process(float[] in)` | Entrauscht ein Signal. | `in`: Monosignal | gefiltertes Signal gleicher Länge | – |

## `SpectralFreeze`

```text
final class SpectralFreeze
```

Phase-Vocoder-Freeze (`#2115`): hält die Magnituden eines Ausschnitts und führt die Phasen mit den gemessenen Frequenzen der Spitzen weiter. Die Nachbarn einer Spitze bleiben zu ihr phasenstarr, damit nichts verschmiert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] freeze(float[] input, int at, int length)` | Friert den Klang an einer Stelle ein. | `input`: Mono-Signal<br>`at`: Frame, an dem eingefroren wird (`>= SIZE + HOP`)<br>`length`: Länge des gehaltenen Klangs | gehaltener Klang | – |

## `SpectralRegression`

```text
final class SpectralRegression
```

Vergleicht zwei gerenderte Signale je Frequenzband (`#2123`): Log-Energie pro Zeitfenster, gemittelte Abweichung je Band. Geänderte Pegel und fehlende Hallfahnen fallen so auf.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TOLERANCE_DB` | `double` | `0.4` | Erlaubte mittlere Abweichung je Band in dB. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> compare(float[] reference, float[] candidate, int sampleRate)` | Vergleicht Referenz und Kandidat. | `reference`: Referenz<br>`candidate`: neuer Stand<br>`sampleRate`: Abtastrate in Hz | eine Zeile je abweichendem Band, leer wenn gleich | – |

## `SplinePathEmitter`

```text
final class SplinePathEmitter
```

Schallquelle auf einer Catmull-Rom-Bahn (`#2198`) mit Geschwindigkeit, Panorama und Doppler für einen ruhenden Hörer, der nach `-z` blickt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplinePathEmitter(List<Vector3f> points, float duration)` | Erzeugt die Bahn. | `points`: mindestens zwei Stützpunkte<br>`duration`: Flugzeit in Sekunden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SplinePathEmitter.State at(double seconds, Vector3fc listener)` | Berechnet den Zustand. | `seconds`: Zeit seit Start<br>`listener`: Hörerposition | Zustand | – |

## `SplinePathEmitter.State`

```text
static final record SplinePathEmitter.State
```

Zustand zu einem Zeitpunkt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vector3f` | Ort |
| `velocity` | `Vector3f` | Geschwindigkeit in m/s |
| `pan` | `float` | `-1` links bis `1` rechts |
| `doppler` | `float` | Frequenzfaktor |
| `gain` | `float` | Abstandsdämpfung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `State(Vector3f position, Vector3f velocity, float pan, float doppler, float gain)` | – | `position`<br>`velocity`<br>`pan`<br>`doppler`<br>`gain` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vector3f position()` | – | – | – | – |
| `Vector3f velocity()` | – | – | – | – |
| `float pan()` | – | – | – | – |
| `float doppler()` | – | – | – | – |
| `float gain()` | – | – | – | – |

## `SplitscreenAudioRouter`

```text
final class SplitscreenAudioRouter
```

Pegel und Panorama für 2–4 lokale Hörer (`#2058`): entweder ein gemeinsamer Lautsprechermix (jeder Hörer gewichtet nach seiner Hörbarkeit) oder ein eigener Submix je Kopfhörer.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplitscreenAudioRouter(List<SplitscreenAudioRouter.Listener> listeners)` | Erzeugt den Router. | `listeners`: 2 bis 4 Hörer | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<SplitscreenAudioRouter.Mix> split(Vector3fc source)` | Getrennte Submixe. | `source`: Ereignisposition | Pegel je Hörer in Listenreihenfolge | – |
| `SplitscreenAudioRouter.Mix shared(Vector3fc source)` | Gemeinsamer Mix: Pegel des nächsten Hörers, Richtung nach Energie gewichtet. | `source`: Ereignisposition | Pegel für die gemeinsamen Lautsprecher | – |

## `SplitscreenAudioRouter.Listener`

```text
static final record SplitscreenAudioRouter.Listener
```

Ein Spieler.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `position` | `Vector3fc` | Ohrposition |
| `forward` | `Vector3fc` | Blickrichtung |
| `up` | `Vector3fc` | Oben-Richtung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Listener(Vector3fc position, Vector3fc forward, Vector3fc up)` | – | `position`<br>`forward`<br>`up` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vector3fc position()` | – | – | – | – |
| `Vector3fc forward()` | – | – | – | – |
| `Vector3fc up()` | – | – | – | – |

## `SplitscreenAudioRouter.Mix`

```text
static final record SplitscreenAudioRouter.Mix
```

Stereopegel eines Ereignisses.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `left` | `float` | linker Pegel |
| `right` | `float` | rechter Pegel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mix(float left, float right)` | – | `left`<br>`right` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float left()` | – | – | – | – |
| `float right()` | – | – | – | – |

## `SpscParameterRing`

```text
final class SpscParameterRing
```

Lock-freier Single-Producer-/Single-Consumer-Ringpuffer für Parameter-Updates vom Steuer-Thread zum Audio-Render-Thread (`#2022`). Einträge liegen in parallelen primitiven Arrays; weder `offer(int, int, float)` noch `drainTo(CompiledAudioGraph)` allokieren. Sichtbarkeit wird über Release-/Acquire-Semantik der beiden Indizes (`AtomicLong#lazySet(long)` / `AtomicLong#get()`) hergestellt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpscParameterRing(int capacity)` | Erzeugt einen Ring. | `capacity`: Kapazität (wird auf die nächste Zweierpotenz aufgerundet) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean offer(int node, int paramId, float value)` | Legt ein Update ab (nur vom Producer-Thread aufrufen). | `node`: Knotenindex<br>`paramId`: Parameter-ID<br>`value`: Wert | `false`, wenn der Ring voll ist | – |
| `int drainTo(CompiledAudioGraph graph)` | Wendet alle anstehenden Updates auf den Plan an (nur vom Consumer-/Render-Thread aufrufen). | `graph`: Zielplan | Anzahl angewendeter Updates | – |
| `int size()` | Anzahl derzeit anstehender Einträge. | – | Füllstand | – |
| `int capacity()` | Kapazität des Rings. | – | Kapazität (Zweierpotenz) | – |

## `StateVariableFilter`

```text
final class StateVariableFilter implements DspNode
```

Topology-Preserving-Transform-State-Variable-Filter (Zavalishin/Simper) als kaskadierbarer `DspNode` (`#2036`). Unterstützt Lowpass, Highpass, Bandpass, Notch, Bell und Low-/High-Shelf mit 12, 24 oder 48 dB/Oktave. Cutoff und Gain werden pro Sample (Cutoff logarithmisch) geglättet, damit Modulation keine Zipper-Geräusche erzeugt; die TPT-Struktur bleibt auch bei sprunghaften Cutoff-Änderungen stabil. Nicht thread-sicher; Parameteränderungen gehören in den Audio-Thread (oder über einen `SpscParameterRing`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PARAM_FREQUENCY` | `int` | `1` | Parameter-ID für die Cutoff-/Mittenfrequenz in Hz (identisch zu `DspNodes#PARAM_FREQUENCY`). |
| `PARAM_Q` | `int` | `2` | Parameter-ID für die Güte Q (Bandpass, Notch, Bell, Shelf; bei Lowpass/Highpass ab 12 dB ohne Wirkung). |
| `PARAM_GAIN_DB` | `int` | `3` | Parameter-ID für den Gewinn in dB (Bell, Shelf). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StateVariableFilter(float sampleRate, StateVariableFilter.Mode mode, StateVariableFilter.Slope slope, float frequencyHz, float q, float gainDb)` | Erzeugt einen Filter. | `sampleRate`: Abtastrate in Hz (`> 0`)<br>`mode`: Charakteristik<br>`slope`: Flankensteilheit<br>`frequencyHz`: Start-Cutoff bzw. Mittenfrequenz in Hz<br>`q`: Güte (`> 0`); bei Lowpass/Highpass wird Butterworth verwendet<br>`gainDb`: Gewinn in dB (nur Bell und Shelf) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setFrequency(float frequencyHz)` | Setzt das Ziel der Frequenz; der Filter gleitet innerhalb weniger Millisekunden dorthin. | `frequencyHz`: Ziel-Cutoff in Hz (wird auf 5 Hz … 0,49·fs begrenzt) | – | – |
| `void jumpToFrequency(float frequencyHz)` | Setzt die Frequenz ohne Glättung (z. B. beim Initialisieren). | `frequencyHz`: Cutoff in Hz | – | – |
| `void setGainDb(float gainDb)` | Setzt das Ziel des Gewinns (Bell/Shelf). | `gainDb`: Gewinn in dB | – | – |
| `double currentFrequencyHz()` | Liefert die aktuell (geglättet) wirksame Frequenz. | – | Frequenz in Hz | – |
| `void reset()` | Setzt die Filterzustände zurück. | – | – | – |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `StateVariableFilter.Mode`

```text
static final enum StateVariableFilter.Mode
```

Filtercharakteristik.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOWPASS` | Tiefpass. |
| `HIGHPASS` | Hochpass. |
| `BANDPASS` | Bandpass mit Spitzenverstärkung 1. |
| `NOTCH` | Bandsperre. |
| `BELL` | Glockenfilter mit Gain in dB. |
| `LOW_SHELF` | Tiefen-Shelf mit Gain in dB. |
| `HIGH_SHELF` | Höhen-Shelf mit Gain in dB. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StateVariableFilter.Mode[] values()` | – | – | – | – |
| `static StateVariableFilter.Mode valueOf(String name)` | – | `name` | – | – |

## `StateVariableFilter.Slope`

```text
static final enum StateVariableFilter.Slope
```

Flankensteilheit; entspricht der Anzahl kaskadierter Zweipol-Stufen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DB_12` | 12 dB/Oktave (eine Stufe). |
| `DB_24` | 24 dB/Oktave (zwei Stufen). |
| `DB_48` | 48 dB/Oktave (vier Stufen). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StateVariableFilter.Slope[] values()` | – | – | – | – |
| `static StateVariableFilter.Slope valueOf(String name)` | – | `name` | – | – |
| `int stages()` | Liefert die Anzahl kaskadierter Stufen. | – | Stufenzahl (1, 2 oder 4) | – |

## `StemBouncer`

```text
final class StemBouncer
```

Offline-Mixdown in Stems (`#2122`): jeder Bus läuft allein durch eine frische `AudioBusMatrix`. Ohne Master-Limiter ist der Weg linear, die Summe der Stems entspricht dem gemeinsamen Mix.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, float[]> bounce(Supplier<AudioBusMatrix> matrix, Map<String, float[]> sources, int frames)` | Rendert die Stems. | `matrix`: liefert je Aufruf eine gleich eingestellte Matrix ohne Zustand<br>`sources`: Eingangssignal je Bus<br>`frames`: Länge | Stem je Bus mit Quelle | – |
| `static List<Path> write(Path directory, Map<String, float[]> stems, int sampleRate)` | Schreibt die Stems als 32-Bit-Float-WAV, je Bus eine Datei `<Bus>.wav`. | `directory`: Zielordner<br>`stems`: Ergebnis von `bounce`<br>`sampleRate`: Abtastrate in Hz | geschriebene Dateien | `IOException`: bei Schreibfehlern |

## `StemClock`

```text
final class StemClock
```

Sample-akkurate Master-Uhr für mehrspurige Musik-Stems mit Sub-Sample-PLL-Driftkorrektur (`#2023`). Die Master-Uhr zählt gerenderte Master-Frames. Nach jedem Block misst `update()` die Position jeder `StemPlaybackSource` (Sub-Sample-genau, z. B. `AL_SAMPLE_OFFSET_LATENCY_SOFT`), berechnet den Phasenfehler gegenüber der Soll-Position `start + master * nativeRate / masterRate` und regelt per PI-Regler (Phase-Locked-Loop) die Wiedergaberate um Micro-Adjustments von höchstens `maxCorrectionPpm()` nach. Die Ratenänderung wird von der Quelle per `LagrangeResampler` umgesetzt (bei ±1000 ppm entspricht das ≤ 1,7 Cent und ist damit unhörbar). `update()` allokiert nicht.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_KP` | `double` | `0.5` | Standard-Proportionalanteil des PI-Reglers (pro Block). |
| `DEFAULT_KI` | `double` | `0.05` | Standard-Integralanteil des PI-Reglers (pro Block). |
| `DEFAULT_MAX_CORRECTION_PPM` | `double` | `1000.0` | Standard-Obergrenze der Ratenkorrektur in ppm. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StemClock(int masterRate, int blockFrames)` | Erzeugt eine Uhr mit Standard-Reglerparametern. | `masterRate`: Master-Abtastrate in Hz<br>`blockFrames`: Frames pro Render-Block | – |
| `StemClock(int masterRate, int blockFrames, double kp, double ki, double maxCorrectionPpm)` | Erzeugt eine Uhr mit eigenen Reglerparametern. | `masterRate`: Master-Abtastrate in Hz<br>`blockFrames`: Frames pro Render-Block<br>`kp`: Proportionalanteil (pro Block)<br>`ki`: Integralanteil (pro Block)<br>`maxCorrectionPpm`: maximale Ratenkorrektur in ppm | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double fixed32ToSamples(long fixed32)` | Wandelt eine 32.32-Festkomma-Position (OpenAL `AL_SAMPLE_OFFSET_LATENCY_SOFT`) in Samples. | `fixed32`: Festkommawert (obere 32 Bit ganzzahlig, untere 32 Bit Bruchteil) | Position in Samples | – |
| `int addStem(String name, StemPlaybackSource source)` | Registriert einen Stem; seine aktuelle Position gilt als Phasenreferenz zum aktuellen Master-Stand. | `name`: Stem-Name<br>`source`: Wiedergabequelle | Stem-Index | – |
| `void update()` | Rückt die Master-Uhr um einen Block vor und regelt alle Stems nach. | – | – | – |
| `double phaseErrorSamples(int stem)` | Zuletzt gemessener Phasenfehler eines Stems in Master-Samples. | `stem`: Stem-Index | Phasenfehler (positiv = Stem läuft vor) | – |
| `double maxAbsPhaseError()` | Größter bisher gemessener Phasenfehlerbetrag aller Stems in Master-Samples. | – | maximaler Fehlerbetrag | – |
| `long masterFrames()` | Aktueller Master-Stand in Frames. | – | Master-Frames | – |
| `int masterRate()` | Master-Abtastrate. | – | Abtastrate in Hz | – |
| `double maxCorrectionPpm()` | Konfigurierte Korrekturobergrenze. | – | Obergrenze in ppm | – |
| `List<String> stemNames()` | Registrierte Stem-Namen. | – | unveränderliche Namensliste | – |

## `StemEnergyMapper`

```text
final class StemEnergyMapper
```

Bildet einen Spielwert zwischen 0 und 1 über monotone kubische Kurven auf Lautstärke und Filter-Grenzfrequenz jedes Stems ab (`#2060`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StemEnergyMapper()` | Erzeugt eine neue Instanz. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void define(String name, double[] intensity, double[] gains, double[] cutoffs)` | Definiert die Kurven eines Stems. | `name`: Stem<br>`intensity`: streng aufsteigende Stützstellen, die erste ist 0<br>`gains`: Lautstärke je Stützstelle<br>`cutoffs`: Grenzfrequenz je Stützstelle | – | – |
| `Map<String, StemEnergyMapper.StemSetting> evaluate(double intensity)` | Wertet alle Kurven aus. | `intensity`: Spielwert, wird auf 0–1 begrenzt | Einstellung je Stem in Definitionsreihenfolge | – |

## `StemEnergyMapper.StemSetting`

```text
static final record StemEnergyMapper.StemSetting
```

Einstellung eines Stems.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `gain` | `float` | lineare Lautstärke |
| `cutoffHz` | `float` | Tiefpass-Grenzfrequenz |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StemSetting(float gain, float cutoffHz)` | – | `gain`<br>`cutoffHz` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float gain()` | – | – | – | – |
| `float cutoffHz()` | – | – | – | – |

## `StemPlaybackSource`

```text
interface StemPlaybackSource
```

SPI einer abspielenden Musik-Stem-Quelle für die `StemClock` (`#2023`). Ein OpenAL-Backend liest die Position über `AL_SAMPLE_OFFSET_LATENCY_SOFT` (32.32-Festkomma, siehe `StemClock#fixed32ToSamples(long)`) bzw. `AL_SAMPLE_OFFSET` und setzt die Ratenkorrektur über `AL_PITCH` oder den eigenen `LagrangeResampler`. `SimulatedStemSource` ist die headless Referenz.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double playbackPositionSamples()` | Aktuelle Wiedergabeposition in nativen Stem-Samples (mit Sub-Sample-Anteil). | – | Position in Samples | – |
| `void setRateCorrection(double ratio)` | Setzt das Ratenverhältnis für die Micro-Adjustments (1.0 = nominal). | `ratio`: Wiedergaberaten-Faktor | – | – |
| `int nativeSampleRate()` | Native Abtastrate des Stems. | – | Abtastrate in Hz | – |

## `StemPracticePlayer`

```text
final class StemPracticePlayer
```

Musikraum (`#2176`): Stems einzeln stumm schalten und einen Abschnitt A/B wiederholen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StemPracticePlayer(Map<String, float[]> stems, int sampleRate)` | Erzeugt den Spieler. | `stems`: Spuren gleicher Länge je Name<br>`sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void playOnly(Set<String> audible)` | Nur diese Spuren spielen. | `audible`: Namen; leer spielt nichts | – | – |
| `void playAll()` | Alle Spuren wieder an. | – | – | – |
| `void loop(int a, int b)` | Setzt die Schleife. | `a`: erster Frame<br>`b`: Frame nach dem letzten | – | – |
| `int position()` | Abspielposition. | – | Frame | – |
| `void render(float[] out, int frames)` | Mischt den nächsten Block; Schalter werden in 10 ms überblendet. | `out`: Ausgang, wird überschrieben<br>`frames`: Anzahl Frames | – | – |

## `StepManiaChart`

```text
final class StepManiaChart
```

Liest StepMania-Charts (`.sm`, `#2184`) mit BPM-Wechseln und Stops in Zeitpunkte relativ zum Musikbeginn.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StepManiaChart parse(String text)` | Parst den ersten Chart der Datei. | `text`: Dateiinhalt | Chart | `IllegalArgumentException`: ohne `#BPMS` |
| `double secondsAt(double beat)` | Zeit eines Schlags. | `beat`: Schlag | Sekunden in der Musik | – |
| `List<StepManiaChart.Step> steps()` | Alle Zeilen mit Pfeilen. | – | in Zeitfolge | – |

## `StepManiaChart.Step`

```text
static final record StepManiaChart.Step
```

Eine Zeile mit Pfeilen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `beat` | `double` | Schlag |
| `seconds` | `double` | Zeit in der Musik |
| `arrows` | `String` | Zeichen je Spalte, z. B. `1000` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Step(double beat, double seconds, String arrows)` | – | `beat`<br>`seconds`<br>`arrows` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double beat()` | – | – | – | – |
| `double seconds()` | – | – | – | – |
| `String arrows()` | – | – | – | – |

## `StereoPhaseGuard`

```text
final class StereoPhaseGuard
```

Stereo-Verbreiterung mit Phasenschutz (`#2142`): drei Bänder (bis 200 Hz, bis 4 kHz, darüber) werden getrennt verbreitert; fällt die Korrelation eines Bands unter -0,2, wird sein Seitensignal zurückgeregelt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StereoPhaseGuard(float sampleRate)` | Erzeugt den Prozessor. | `sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setWidth(float value)` | Setzt die Breite. | `value`: `0` mono, `1` unverändert, größer breiter (höchstens 3) | – | – |
| `void process(float[] left, float[] right, int frames)` | Verarbeitet einen Block an Ort und Stelle. | `left`: linker Kanal<br>`right`: rechter Kanal<br>`frames`: Anzahl Frames | – | – |
| `double correlation(int band)` | Korrelation eines Bands. | `band`: `0..2` | `-1..1` | – |

## `StereoWidthProcessor`

```text
final class StereoWidthProcessor
```

Mid/Side-Verarbeitung (`#2068`): Der Seitenanteil wird unter 120 Hz entfernt (Bass mono) und darüber skaliert. Die Monosumme `L+R` bleibt dabei unverändert. Allokationsfrei.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BASS_MONO_HZ` | `float` | `120.0` | Grenzfrequenz, unter der das Signal mono ist. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StereoWidthProcessor(float sampleRate, float width)` | Erzeugt den Prozessor. | `sampleRate`: Abtastrate in Hz<br>`width`: Basisbreite (0 = mono, 1 = unverändert) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setWidth(float width)` | Setzt die Basisbreite. | `width`: Faktor für den Seitenanteil (0 bis 3) | – | – |
| `void processStereo(float[] left, float[] right, int frames)` | Verarbeitet einen Stereoblock an Ort und Stelle. | `left`: linker Kanal<br>`right`: rechter Kanal<br>`frames`: Anzahl Frames | – | – |

## `StingerTailMixer`

```text
final class StingerTailMixer
```

Stinger-Overlay- und Phrase-Tail-Overlap-Mixer (`#2030`). Der Mixer summiert Ebenen (Layer) sample-genau auf einer globalen Frame-Achse. Bei einem Takt-gebundenen Übergang (`MusicTransitionScheduler.ScheduledTransition`) wird die Vorgänger-Ebene nicht am Umschaltpunkt abgeschnitten: sie spielt unverändert (ohne Fade, ohne Gain-Änderung) weiter bis `switchFrame + tailFrames`, sodass ihr Hall-/Ausklang-Tail über den Attack des Nachfolgers und den Stinger hinweg klingt. Der Nachfolger beginnt bei `incomingStartFrame` (Auftakt), der Stinger exakt auf dem Umschaltpunkt. Nur `IMMEDIATE_CROSSFADE`-Übergänge blenden den Vorgänger gleichleistungs-basiert aus.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StingerTailMixer(int sampleRate)` | Erzeugt einen Mixer. | `sampleRate`: Abtastrate in Hz (&gt; 0) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int sampleRate()` | Abtastrate des Mixers. | – | Hz | – |
| `int addLayer(String name, float[] samples, long startFrame, float gain)` | Fügt eine Ebene hinzu, die ab `startFrame` bis zum Ende ihrer Samples spielt. | `name`: Ebenenname<br>`samples`: Mono-Samples<br>`startFrame`: globaler Start-Frame<br>`gain`: linearer Gain | Ebenen-Handle | – |
| `int addStinger(String name, float[] samples, long frame, float gain)` | Fügt einen Stinger hinzu, dessen erster Sample auf `frame` liegt (z. B. eine Raster-Linie). | `name`: Stinger-Name<br>`samples`: Mono-Samples<br>`frame`: globaler Start-Frame<br>`gain`: linearer Gain | Ebenen-Handle | – |
| `void endWithTail(int layer, long switchFrame, long tailFrames)` | Begrenzt eine Ebene auf `switchFrame + tailFrames`. Innerhalb dieses Bereichs wird nichts verändert, der Tail klingt also vollständig aus. | `layer`: Ebenen-Handle<br>`switchFrame`: Umschaltpunkt<br>`tailFrames`: Tail-Länge in Frames | – | – |
| `long layerEndFrame(int layer)` | Letzter (exklusiver) Frame einer Ebene. | `layer`: Ebenen-Handle | Ende-Frame | – |
| `int applyTransition(int outgoing, long tailFrames, MusicTransitionScheduler.ScheduledTransition t, float[] incoming, float[] stinger)` | Wendet einen geplanten Übergang an: Vorgänger läuft mit Tail weiter (oder blendet bei `IMMEDIATE_CROSSFADE` aus), Nachfolger und optionaler Stinger werden eingefügt. | `outgoing`: Handle der Vorgänger-Ebene<br>`tailFrames`: Tail-Länge des Vorgängers in Frames (ignoriert bei `IMMEDIATE_CROSSFADE`)<br>`t`: geplanter Übergang<br>`incoming`: Samples des Nachfolgers (ab `incomingStartFrame`)<br>`stinger`: optionale Stinger-Samples (Start auf dem Umschaltpunkt), `null` für keinen | Handle der Nachfolger-Ebene | – |
| `void render(long fromFrame, float[] out, int frames)` | Rendert `frames` Frames ab `fromFrame` und addiert sie in `out`. | `fromFrame`: globaler Frame von `out[0]`<br>`out`: Zielpuffer (Summation, vom Aufrufer vorab genullt)<br>`frames`: Anzahl Frames (&lt;= `out.length`) | – | – |
| `String layerName(int layer)` | Name einer Ebene. | `layer`: Ebenen-Handle | Name | – |

## `SubBassRouter`

```text
final class SubBassRouter
```

Bass-Management (`#2098`): Linkwitz-Riley-Weiche achter Ordnung, deren Tiefenanteil entweder in den LFE-Kanal eines 5.1-Signals geleitet oder bei Stereo phasengleich mono summiert wird.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LFE` | `int` | `3` | Index des LFE-Kanals in der 5.1-Reihenfolge L, R, C, LFE, Ls, Rs. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SubBassRouter(float sampleRate, float crossoverHz)` | Erzeugt die Weiche. | `sampleRate`: Abtastrate in Hz<br>`crossoverHz`: Trennfrequenz, typisch 80 Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void routeToLfe(float[][] channels, int frames)` | Leitet die Tiefen aller Hauptkanäle in den LFE-Kanal (an Ort und Stelle). | `channels`: sechs Kanäle in der Reihenfolge L, R, C, LFE, Ls, Rs<br>`frames`: Anzahl Frames | – | – |
| `void sumBassMono(float[] left, float[] right, int frames)` | Summiert die Tiefen eines Stereosignals mono (an Ort und Stelle). | `left`: linker Kanal<br>`right`: rechter Kanal<br>`frames`: Anzahl Frames | – | – |

## `SurroundPanner`

```text
final class SurroundPanner
```

Amplitudenpanning auf 7.1.4 (`#2126`): paarweises VBAP auf dem Ohr- und dem Deckenring, dazwischen nach Höhe überblendet. Kanalreihenfolge: L, R, C, LFE, Lss, Rss, Lrs, Rrs, Ltf, Rtf, Ltr, Rtr.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CHANNELS` | `int` | `12` | Zahl der Ausgangskanäle. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] gains(double azimuth, double elevation)` | Pegel je Kanal für eine Richtung; die Leistung bleibt konstant. | `azimuth`: Grad, `0` vorn, positiv rechts<br>`elevation`: Grad, `0` Ohrhöhe, `90` über dem Kopf | `{@value #CHANNELS}` lineare Faktoren | – |

## `SwingQuantizer`

```text
final class SwingQuantizer
```

MPC-Swing und Humanisierung für Sechzehntel-Muster (`#2124`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double beatOf(int sixteenth, double percent)` | Zeitpunkt einer Sechzehntel mit Swing. | `sixteenth`: Index der Sechzehntel ab 0<br>`percent`: Anteil der ersten Note am Sechzehntelpaar, 50 (gerade) bis 75; 66 meint das Triolenraster | Position in Vierteln | – |
| `static void humanize(double[] beats, int[] velocities, double timingBeats, int velocitySpread, long seed)` | Variiert Anschlagstärken und Zeitpunkte reproduzierbar. | `beats`: Positionen in Vierteln, wird verändert<br>`velocities`: Anschlagstärken 1–127, wird verändert<br>`timingBeats`: größte Zeitabweichung in Vierteln<br>`velocitySpread`: größte Stärkenabweichung<br>`seed`: Startwert | – | – |

## `SynthPatchSysEx`

```text
final class SynthPatchSysEx
```

Archives `PolyBlepSynth.Patch` parameters as MIDI system-exclusive messages and `.syx` banks (`#2179`). Layout: `F0 7D 'K' 'G' version`, the 7-bit packed parameters, a checksum, `F7`. The manufacturer id `7D` is the one reserved for non-commercial use.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encode(String name, PolyBlepSynth.Patch patch)` | Encodes one patch. | `name`: patch name<br>`patch`: parameters | complete message including `F0` and `F7` | – |
| `static SynthPatchSysEx.Named decode(byte[] message)` | Decodes one message. | `message`: complete message | name and parameters | `IllegalArgumentException`: if it is foreign or damaged |
| `static SysexMessage toMidi(byte[] message)` | Wraps a message for sending to a MIDI device. | `message`: complete message | `javax.sound.midi` message | – |
| `static void writeBank(Path file, List<SynthPatchSysEx.Named> bank)` | Writes several patches into one `.syx` file. | `file`: target<br>`bank`: patches in order | – | `IOException`: on write errors |
| `static List<SynthPatchSysEx.Named> readBank(Path file)` | Reads a `.syx` bank. | `file`: source | patches in file order | `IOException`: on read errors |

## `SynthPatchSysEx.Named`

```text
static final record SynthPatchSysEx.Named
```

A decoded patch.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | patch name |
| `patch` | `PolyBlepSynth.Patch` | parameters |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Named(String name, PolyBlepSynth.Patch patch)` | – | `name`<br>`patch` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `PolyBlepSynth.Patch patch()` | – | – | – | – |

## `TapeDeck`

```text
final class TapeDeck implements DspNode
```

Kassettenband (`#2164`): Gleichlaufschwankungen, Bandsättigung, Rauschen und das Auslaufen des Motors. Parameter `{@value #WOW}`: Schwankung `0..1`, `{@value #HISS}`: Rauschpegel linear.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WOW` | `int` | `0` | Parameter: Gleichlaufschwankung. |
| `HISS` | `int` | `1` | Parameter: Rauschpegel. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TapeDeck(float sampleRate)` | Erzeugt das Band. | `sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void tapeStop(double seconds)` | Lässt den Motor auslaufen: Tempo und Höhen sinken in der Zeit auf null. | `seconds`: Auslaufzeit, höchstens 8 | – | – |
| `void play()` | Startet den Motor wieder. | – | – | – |
| `double speed()` | Aktuelles Tempo. | – | `1` normal, `0` Stillstand | – |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `TapeDelay`

```text
final class TapeDelay
```

Tempo-synchrones Stereo-Ping-Pong-Delay mit zusätzlichen Abgriffen (`#2062`). In der Rückkopplung liegen DC-Sperre, optionaler Tiefpass und Sättigung; die Verzögerungszeit lässt sich leicht modulieren, um metallische Resonanzen zu brechen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TapeDelay(float sampleRate, double bpm, TapeDelay.Division division, float feedback)` | Erzeugt das Delay. | `sampleRate`: Abtastrate in Hz<br>`bpm`: Tempo (mindestens 30)<br>`division`: Notenwert<br>`feedback`: Rückkopplung (0 bis 0,95) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addTap(TapeDelay.Division division, float gain, float pan)` | Ergänzt einen zusätzlichen Abgriff der linken Verzögerungsleitung (Eingang samt Rückkopplung). | `division`: Notenwert<br>`gain`: Pegel<br>`pan`: Position von -1 (links) bis 1 (rechts) | – | – |
| `void setMix(float mix)` | Setzt den Effektanteil. | `mix`: 0 (trocken) bis 1 (nur Echos) | – | – |
| `void setTone(float lowpassHz, float drive)` | Setzt Klangfärbung der Rückkopplung. | `lowpassHz`: Grenzfrequenz, 0 schaltet den Tiefpass ab<br>`drive`: Sättigung, 0 schaltet sie ab | – | – |
| `void setModulation(double depthSeconds, double rateHz)` | Moduliert die Verzögerungszeit. | `depthSeconds`: maximale Abweichung<br>`rateHz`: Frequenz | – | – |
| `void processStereo(float[] left, float[] right, int frames)` | Verarbeitet einen Stereoblock an Ort und Stelle. | `left`: linker Kanal<br>`right`: rechter Kanal<br>`frames`: Anzahl Frames | – | – |

## `TapeDelay.Division`

```text
static final enum TapeDelay.Division
```

Notenwert der Verzögerung in Viertelschlägen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `QUARTER` | Viertel. |
| `DOTTED_EIGHTH` | Punktierte Achtel. |
| `SIXTEENTH_TRIPLET` | Sechzehntel-Triole. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TapeDelay.Division[] values()` | – | – | – | – |
| `static TapeDelay.Division valueOf(String name)` | – | `name` | – | – |
| `int frames(float sampleRate, double bpm)` | Länge in Frames. | `sampleRate`: Abtastrate in Hz<br>`bpm`: Tempo in Vierteln je Minute | gerundete Frame-Anzahl | – |

## `TempoMap`

```text
final class TempoMap
```

Variable Tempo-Map mit Taktart-Wechseln pro Musiksegment (`#2029`). Die Map besteht aus aufeinanderfolgenden Segmenten mit fester Taktart und einer linearen Tempo-Kurve (BPM-Anfang → BPM-Ende über die Segmentlänge; gleiche Werte ergeben ein konstantes Tempo, ungleiche ein Accelerando bzw. Ritardando). Tempo-Angaben sind Viertelnoten pro Minute (MIDI-Konvention). Ein Schlag (`beat`) ist die Notenwert-Einheit des Nenners der Taktart, ein 7/8-Takt hat also sieben Achtelschläge. Nach dem letzten Segment läuft die Map mit dessen End-Tempo und -Taktart unbegrenzt weiter. Die Zeit-Beat-Abbildung ist geschlossen analytisch (Integral von `60 / bpm(q)`), es gibt keine aufsummierten Rundungsfehler. Sample-Positionen werden auf das nächste ganze Sample gerundet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TempoMap.Builder builder()` | Startet einen Builder. | – | neuer Builder | – |
| `static TempoMap constant(TempoMap.TimeSignature signature, double bpm)` | Konstantes Tempo in einer Taktart, unbegrenzt fortlaufend. | `signature`: Taktart<br>`bpm`: Tempo in Viertelnoten pro Minute | Tempo-Map | – |
| `double secondsAtQuarter(double quarter)` | Zeit in Sekunden an einer Viertelnoten-Position. | `quarter`: Position in Viertelnoten (&gt;= 0) | Sekunden seit Raster-Ursprung | – |
| `double quarterAtSeconds(double seconds)` | Viertelnoten-Position zu einer Zeit. | `seconds`: Sekunden seit Raster-Ursprung (&gt;= 0) | Position in Viertelnoten | – |
| `double bpmAtSeconds(double seconds)` | Momentanes Tempo. | `seconds`: Sekunden seit Raster-Ursprung | Tempo in Viertelnoten pro Minute | – |
| `TempoMap.TimeSignature signatureAtBar(long bar)` | Taktart eines Takts. | `bar`: Taktindex (0-basiert) | Taktart | – |
| `double barSeconds(long bar)` | Zeit eines Taktanfangs. | `bar`: Taktindex (0-basiert) | Sekunden seit Raster-Ursprung | – |
| `double beatSeconds(long beat)` | Zeit eines Schlags. | `beat`: globaler Schlagindex (0-basiert) | Sekunden seit Raster-Ursprung | – |
| `long barFrame(long bar, int sampleRate)` | Sample-Position eines Taktanfangs. | `bar`: Taktindex (0-basiert)<br>`sampleRate`: Abtastrate in Hz | auf ganze Samples gerundete Position | – |
| `long beatFrame(long beat, int sampleRate)` | Sample-Position eines Schlags. | `beat`: globaler Schlagindex (0-basiert)<br>`sampleRate`: Abtastrate in Hz | auf ganze Samples gerundete Position | – |
| `long firstBarAtOrAfter(long frame, int sampleRate)` | Erster Takt, dessen Anfang bei oder nach `frame` liegt. | `frame`: Sample-Position relativ zum Raster-Ursprung<br>`sampleRate`: Abtastrate in Hz | Taktindex | – |
| `long firstBeatAtOrAfter(long frame, int sampleRate)` | Erster Schlag, dessen Position bei oder nach `frame` liegt. | `frame`: Sample-Position relativ zum Raster-Ursprung<br>`sampleRate`: Abtastrate in Hz | globaler Schlagindex | – |
| `List<TempoMap.GridEvent> barEvents(long fromFrame, long toFrame, int sampleRate)` | Alle `on_bar`-Ereignisse im Bereich `[fromFrame, toFrame)`. | `fromFrame`: erster Frame (inklusive)<br>`toFrame`: letzter Frame (exklusive)<br>`sampleRate`: Abtastrate in Hz | Takt-Ereignisse in aufsteigender Reihenfolge | – |
| `List<TempoMap.GridEvent> beatEvents(long fromFrame, long toFrame, int sampleRate)` | Alle `on_beat`-Ereignisse im Bereich `[fromFrame, toFrame)`. | `fromFrame`: erster Frame (inklusive)<br>`toFrame`: letzter Frame (exklusive)<br>`sampleRate`: Abtastrate in Hz | Schlag-Ereignisse in aufsteigender Reihenfolge | – |
| `double definedDurationSeconds()` | Gesamtdauer der definierten Segmente (ohne unbegrenzten Auslauf). | – | Sekunden | – |
| `long definedBars()` | Anzahl der definierten Takte (ohne unbegrenzten Auslauf). | – | Taktanzahl | – |

## `TempoMap.Builder`

```text
static final class TempoMap.Builder
```

Baut eine `TempoMap`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TempoMap.Builder segment(int bars, TempoMap.TimeSignature signature, double bpm)` | Hängt ein Segment mit konstantem Tempo an. | `bars`: Anzahl Takte (&gt;= 1)<br>`signature`: Taktart<br>`bpm`: Tempo in Viertelnoten pro Minute | dieser Builder | – |
| `TempoMap.Builder segment(int bars, TempoMap.TimeSignature signature, double bpmStart, double bpmEnd)` | Hängt ein Segment mit linearer Tempo-Kurve (Accelerando/Ritardando) an. | `bars`: Anzahl Takte (&gt;= 1)<br>`signature`: Taktart<br>`bpmStart`: Tempo am Segmentanfang in Viertelnoten pro Minute<br>`bpmEnd`: Tempo am Segmentende in Viertelnoten pro Minute | dieser Builder | – |
| `TempoMap build()` | Baut die Map. | – | unveränderliche Tempo-Map | `IllegalStateException`: wenn kein Segment vorhanden ist |

## `TempoMap.GridEvent`

```text
static final record TempoMap.GridEvent
```

Raster-Ereignis (Takt oder Schlag) an einer exakten Sample-Position.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `TempoMap.GridKind` | Takt oder Schlag |
| `index` | `long` | Takt- bzw. Schlagindex (0-basiert, global) |
| `frame` | `long` | Sample-Position relativ zum Raster-Ursprung |
| `signature` | `TempoMap.TimeSignature` | Taktart an dieser Stelle |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GridEvent(TempoMap.GridKind kind, long index, long frame, TempoMap.TimeSignature signature)` | – | `kind`<br>`index`<br>`frame`<br>`signature` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TempoMap.GridKind kind()` | – | – | – | – |
| `long index()` | – | – | – | – |
| `long frame()` | – | – | – | – |
| `TempoMap.TimeSignature signature()` | – | – | – | – |

## `TempoMap.GridKind`

```text
static final enum TempoMap.GridKind
```

Art eines Raster-Ereignisses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BAR` | Taktanfang (`on_bar`). |
| `BEAT` | Schlag (`on_beat`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TempoMap.GridKind[] values()` | – | – | – | – |
| `static TempoMap.GridKind valueOf(String name)` | – | `name` | – | – |

## `TempoMap.TimeSignature`

```text
static final record TempoMap.TimeSignature
```

Taktart.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `numerator` | `int` | Anzahl der Schläge pro Takt (Zähler) |
| `denominator` | `int` | Notenwert eines Schlags (Nenner, Zweierpotenz) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimeSignature(int numerator, int denominator)` | Validiert die Taktart. | `numerator`<br>`denominator` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double beatQuarters()` | Länge eines Schlags in Viertelnoten. | – | Viertelnoten pro Schlag | – |
| `double barQuarters()` | Länge eines Takts in Viertelnoten. | – | Viertelnoten pro Takt | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int numerator()` | – | – | – | – |
| `int denominator()` | – | – | – | – |

## `TempoWarp`

```text
final class TempoWarp
```

Passt das Tempo eines laufenden Stücks an Spielereignisse an, ohne die Tonhöhe zu ändern (`#2061`): WSOLA in Echtzeit, das neue Tempo wird über eine halbe Sekunde angefahren und auf ±15 % begrenzt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TempoWarp(float[] source, int sampleRate, double baseBpm)` | Erzeugt die Anpassung; das Stück läuft als Schleife. | `source`: Monosignal<br>`sampleRate`: Abtastrate in Hz<br>`baseBpm`: Tempo der Aufnahme | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setTempo(double bpm)` | Setzt das Zieltempo. | `bpm`: Schläge je Minute | – | – |
| `double tempo()` | Aktuelles Tempo. | – | Schläge je Minute | – |
| `void render(float[] out, int frames)` | Rendert die nächsten Frames. | `out`: Ziel<br>`frames`: Anzahl | – | – |

## `TextToSpeechService`

```text
final class TextToSpeechService implements AutoCloseable
```

Non-blocking Self-Voicing accessibility service (toggled via `V` key / preferences) backed by a single virtual-thread speech queue. Strips KAGAYAKI rich-text markup and flow cues via `TextTagParser#parse(String)` before dispatching utterances to listeners and optional OS native speech synthesis (`say` on macOS, `spd-say`/`espeak` on Linux, PowerShell `SpeechSynthesizer` on Windows).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MAX_HISTORY` | `int` | `500` | Maximum number of spoken utterances retained in `getSpokenHistory()`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TextToSpeechService()` | Creates a `TextToSpeechService` with OS speech command execution enabled (though initially disabled until `setEnabled(boolean)` is called). | – | – |
| `TextToSpeechService(EngineLogger logger, boolean osCommandExecutionEnabled)` | Creates a `TextToSpeechService` with explicit logger and OS command execution setting. | `logger`: structured logger (must not be `null`)<br>`osCommandExecutionEnabled`: `false` for headless tests or dry-run inspection | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String stripRichTextTags(String rawText)` | Strips KAGAYAKI rich-text formatting tags, cues, inline image placeholders, and excess whitespace from `rawText` for clean speech synthesis. | `rawText`: raw VN dialogue string (nullable) | clean plain text suitable for TTS | – |
| `static List<String> buildSpeechCommand(String osName, String utterance)` | Builds the OS-native command line for speaking `utterance` on `osName`. | `osName`: operating system name (e.g., `System.getProperty("os.name")`)<br>`utterance`: plain utterance string (must not be `null`) | immutable argument list ready for `ProcessBuilder` | – |
| `void setEnabled(boolean enabled)` | Enables or disables self-voicing speech output. Disabling immediately stops active/queued speech. | `enabled`: `true` to enable speech output | – | – |
| `boolean isEnabled()` | Returns whether self-voicing speech output is enabled. | – | `true` if self-voicing speech output is enabled | – |
| `void setOsCommandExecutionEnabled(boolean osCommandExecutionEnabled)` | Controls whether external OS TTS processes are launched when utterances are processed. | `osCommandExecutionEnabled`: `false` in headless tests to skip spawning OS processes | – | – |
| `boolean isOsCommandExecutionEnabled()` | Returns whether OS speech commands are executed. | – | `true` if OS speech commands are executed for spoken utterances | – |
| `void setAccessibilitySink(TextToSpeechService.AccessibilitySink sink)` | Registriert den Empfänger; er bekommt Zeilen auch bei abgeschalteter Sprachausgabe. | `sink`: Empfänger oder `null` | – | – |
| `void publish(String text)` | Gibt eine Zeile nur an den `AccessibilitySink` weiter, ohne sie zu sprechen. | `text`: Rohtext, darf `null` sein | – | – |
| `void speak(String text)` | Enqueues a VN dialogue line for non-blocking speech after stripping inline tags such as `{b}`, `{w=0.4}`, `{color=...}`, and `{image=...}`. Does nothing when disabled, disposed, or when the stripped text is blank. | `text`: raw or plain dialogue text (nullable) | – | – |
| `void stop()` | Clears all pending utterances and terminates any currently running OS speech process. | – | – | – |
| `List<String> getSpokenHistory()` | Returns an immutable snapshot of spoken utterances processed by this service in order. | – | list of stripped spoken utterances | – |
| `void clearSpokenHistory()` | Clears the recorded spoken utterance history. | – | – | – |
| `void setOnSpeakListener(Consumer<String> listener)` | Registers a listener notified whenever an utterance begins speaking (after tag stripping). | `listener`: callback receiving the cleaned spoken text (nullable to unregister) | – | – |
| `int getPendingCount()` | Returns the number of utterances currently waiting in the speech queue. | – | queued utterance count | – |
| `boolean awaitIdle(long timeoutMillis)` | Blocks until the speech queue is empty and no utterance is actively being processed, or until `timeoutMillis` expires. | `timeoutMillis`: maximum wait time in milliseconds (`>= 0`) | `true` if idle was reached before timeout, `false` otherwise | – |
| `boolean isDisposed()` | Returns whether this service has been disposed. | – | `true` if `dispose()` has been called | – |
| `void dispose()` | Stops any active/queued speech and shuts down the background TTS worker thread cleanly. | – | – | – |
| `void close()` | Disposes the TTS service; alias for `dispose()`. | – | – | – |

## `TextToSpeechService.AccessibilitySink`

```text
static interface TextToSpeechService.AccessibilitySink
```

Empfänger des Klartextstroms für Screenreader oder eine eigene Sprachbrücke (`#2703`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void accept(String utterance)` | Nimmt eine Zeile ohne Steuer-Tags entgegen. | `utterance`: Klartext | – | – |

## `ThereminSynth`

```text
final class ThereminSynth implements DspNode
```

Theremin (`#2192`): Tonhöhe und Vibrato folgen Maus, Finger oder Stick stufenlos. Parameter `{@value #PITCH}`: `0..1` über zwei Oktaven ab 220 Hz, `{@value #VIBRATO}`: Tiefe `0..1`. Quelle ohne Eingang.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PITCH` | `int` | `0` | Parameter: Tonhöhe. |
| `VIBRATO` | `int` | `1` | Parameter: Vibrato-Tiefe. |
| `VOLUME` | `int` | `2` | Parameter: Lautstärke. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ThereminSynth(float sampleRate)` | Erzeugt den Synthesizer. | `sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double frequency()` | Aktuelle Frequenz ohne Vibrato. | – | Hz | – |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `TimeStretcher`

```text
final class TimeStretcher
```

Ändert die Abspielgeschwindigkeit ohne die Tonhöhe (WSOLA, `#2101`), für schnelleren oder langsameren Dialog.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] stretch(float[] in, int sampleRate, double speed)` | Dehnt oder staucht ein Monosignal. | `in`: Eingang<br>`sampleRate`: Abtastrate in Hz<br>`speed`: Geschwindigkeit von 0,5 bis 2 | Signal mit etwa `in.length / speed` Frames | – |

## `TransientShaper`

```text
final class TransientShaper implements DspNode
```

Hebt oder dämpft Attacken und Ausklang getrennt (`#2069`): Ein schneller und ein träger Hüllkurvenfolger werden verglichen; liegt der schnelle deutlich darüber, gilt das Sample als Attacke, deutlich darunter als Ausklang. Dazwischen bleibt das Signal unverändert. Allokationsfrei.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PARAM_ATTACK_DB` | `int` | `0` | Parameter-ID für die Attack-Anhebung in dB. |
| `PARAM_SUSTAIN_DB` | `int` | `1` | Parameter-ID für die Sustain-Anhebung in dB. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransientShaper(float sampleRate, float attackDb, float sustainDb)` | Erzeugt den Knoten. | `sampleRate`: Abtastrate in Hz<br>`attackDb`: Anhebung der Attacken in dB<br>`sustainDb`: Anhebung des Ausklangs in dB | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `TruePeakDetector`

```text
final class TruePeakDetector
```

Streaming-True-Peak-Detektor nach ITU-R BS.1770-4 Annex 2 mit 4-fach-Oversampling über ein polyphases 97-Tap-Interpolationsfilter (Blackman-gefenstertes Sinc) (`#2027`). `process(int, float)` liefert den Betragsmaximalwert der vier interpolierten Werte im Intervall `[m, m + 1)` für das um `DELAY_SAMPLES` Samples verzögerte Eingangssample `m`. Die Phase 0 reproduziert das Originalsample exakt. Allokationsfrei nach der Konstruktion.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `OVERSAMPLING` | `int` | `4` | Oversampling-Faktor. |
| `DELAY_SAMPLES` | `int` | `12` | Gruppenlaufzeit in Eingangssamples. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TruePeakDetector(int channels)` | Erzeugt einen Detektor. | `channels`: Kanalzahl | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float process(int channel, float sample)` | Schiebt ein Sample eines Kanals in den Detektor. | `channel`: Kanalindex<br>`sample`: Eingangssample | True-Peak-Betrag im Intervall des um `DELAY_SAMPLES` verzögerten Samples | – |
| `void flush()` | Schiebt `DELAY_SAMPLES` Nullen in alle Kanäle, um das Signalende vollständig zu erfassen. | – | – | – |
| `double maxTruePeak()` | Bisheriger maximaler True-Peak (linear). | – | linearer Spitzenwert | – |
| `double maxTruePeakDbtp()` | Bisheriger maximaler True-Peak in dBTP. | – | dBTP (`-Infinity` bei Stille) | – |
| `void reset()` | Setzt Historie und Maximum zurück. | – | – | – |
| `int channels()` | Kanalzahl. | – | Kanäle | – |
| `static double measureDbtp(float[][] channelData)` | Misst den True-Peak planarer Kanaldaten in dBTP. | `channelData`: Kanal → Samples (gleiche Länge) | maximaler True-Peak in dBTP | – |

## `TruePeakLimiter`

```text
final class TruePeakLimiter
```

Lookahead-True-Peak-Limiter für den Master-Bus mit 4-fach-Oversampling-Detektion (`#2027`). Ablauf pro Frame: `TruePeakDetector` (kanalgekoppelt) liefert den interpolierten Spitzenwert je Sampleintervall; daraus folgt die benötigte Verstärkung `req = min(1, ceiling / peak)`, die über beide angrenzenden Intervalle minimiert wird. Ein vorausschauendes Minimum über `L` Samples gefolgt von einem gleitenden Mittel über `L` Samples ergibt eine glatte Gain-Kurve, die an jeder Spitze garantiert `<= req` ist (kein Überschwingen, keine Sprünge). Die Freigabe erfolgt exponentiell. Das Audiosignal wird um `latencyFrames()` verzögert. Nach der Konstruktion allokationsfrei.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_CEILING_DBTP` | `double` | `-1.0` | Standard-Ceiling in dBTP. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TruePeakLimiter(int sampleRate, int channels, double ceilingDbtp, double lookaheadMs, double releaseMs)` | Erzeugt einen Limiter. | `sampleRate`: Abtastrate in Hz<br>`channels`: Kanalzahl (gekoppelt geregelt)<br>`ceilingDbtp`: Ziel-Obergrenze in dBTP (z. B. `-1.0`)<br>`lookaheadMs`: Lookahead in Millisekunden<br>`releaseMs`: Freigabezeit in Millisekunden | – |
| `TruePeakLimiter(int sampleRate, int channels)` | Erzeugt einen Limiter mit `{@value #DEFAULT_CEILING_DBTP}` dBTP, 2 ms Lookahead und 80 ms Release. | `sampleRate`: Abtastrate in Hz<br>`channels`: Kanalzahl | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void processPlanar(float[][] data, int offset, int frames)` | Verarbeitet planare Kanaldaten in place (Ausgabe um `latencyFrames()` verzögert). | `data`: Kanal → Samples<br>`offset`: Startindex<br>`frames`: Anzahl Frames | – | – |
| `void processMono(float[] data, int offset, int frames)` | Verarbeitet einen Mono-Puffer in place (nur für `channels == 1`). | `data`: Samples<br>`offset`: Startindex<br>`frames`: Anzahl Frames | – | – |
| `int latencyFrames()` | Gesamtlatenz des Limiters in Frames. | – | Latenz | – |
| `int channels()` | Kanalzahl. | – | Kanäle | – |
| `double minimumGain()` | Kleinste bisher angewendete Verstärkung (lineare Gain-Reduktion). | – | minimale Verstärkung in `(0, 1]` | – |

## `TrueStereoConvolver`

```text
final class TrueStereoConvolver
```

True-Stereo-Faltung mit vier Impulsantworten (`#2156`): links→links, links→rechts, rechts→links und rechts→rechts, damit eine links stehende Quelle den Raum anders anregt als eine rechte.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TrueStereoConvolver(float[] ll, float[] lr, float[] rl, float[] rr)` | Erzeugt den Prozessor. | `ll`: Antwort links nach links<br>`lr`: Antwort links nach rechts<br>`rl`: Antwort rechts nach links<br>`rr`: Antwort rechts nach rechts | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[] left, float[] right, int frames)` | Faltet einen Stereo-Block an Ort und Stelle. | `left`: linker Kanal<br>`right`: rechter Kanal<br>`frames`: Anzahl Frames | – | – |

## `TurntableScrubber`

```text
final class TurntableScrubber
```

Spielt einen Puffer mit beliebigem Tempo vor und zurück, kubisch (Hermite) interpoliert (`#2181`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TurntableScrubber(float[] audio)` | Erzeugt den Plattenspieler. | `audio`: Mono-Aufnahme | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void seek(double frame)` | Setzt die Nadel. | `frame`: Position, wird auf die Aufnahme begrenzt | – | – |
| `double position()` | Position der Nadel. | – | Frame | – |
| `void render(float[] out, int frames, double fromSpeed, double toSpeed)` | Rendert mit gleitendem Tempo; an den Enden bleibt die Platte stehen und ist still. | `out`: Ausgang<br>`frames`: Anzahl<br>`fromSpeed`: Tempo am Blockanfang, negativ rückwärts<br>`toSpeed`: Tempo am Blockende | – | – |

## `VinylNoise`

```text
final class VinylNoise implements DspNode
```

Schallplatte (`#2165`): Knistern, Rumpeln und Nadel-Aufsetzen werden auf das Signal addiert. Parameter `{@value #DUST}`: Staubkörner je Sekunde.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DUST` | `int` | `0` | Parameter: Knisterdichte je Sekunde. |
| `RUMBLE` | `int` | `1` | Parameter: Rumpelpegel. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VinylNoise(float sampleRate)` | Erzeugt den Knoten. | `sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void needleDrop()` | Setzt die Nadel auf: ein kurzer dumpfer Schlag. | – | – | – |
| `long clickCount()` | Bisher erzeugte Knackser. | – | Anzahl | – |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `VirtualAudioSink`

```text
final class VirtualAudioSink implements AudioOutputSink
```

Headless Referenz-`AudioOutputSink`: konsumiert Blöcke ohne Audiogerät und führt allokationsfrei Statistik (Blockzahl, Spitzenwert, Energie, letzter Block) (`#2022`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VirtualAudioSink(int maxBlockFrames)` | Erzeugt eine virtuelle Senke. | `maxBlockFrames`: maximale Blockgröße | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void write(float[] block, int frameCount)` | – | `block`<br>`frameCount` | – | – |
| `long blocks()` | Anzahl empfangener Blöcke. | – | Blockzahl | – |
| `long frames()` | Anzahl empfangener Frames. | – | Framezahl | – |
| `double rms()` | RMS über alle empfangenen Frames. | – | RMS-Pegel | – |
| `float peak()` | Betragsmaximum aller empfangenen Samples. | – | Spitzenwert | – |
| `boolean sawNonFinite()` | Ob jemals `NaN`/`Infinity` empfangen wurde. | – | `true` bei nicht-endlichen Samples | – |
| `float[] lastBlockCopy()` | Kopie des zuletzt empfangenen Blocks. | – | Blockkopie | – |

## `VirtualBass`

```text
final class VirtualBass implements DspNode
```

Psychoakustischer Bass (`#2136`): erzeugt zu Grundtönen unter 90 Hz die 2. und 3. Harmonische bei -18 dB, damit kleine Lautsprecher den Tiefton hörbar machen. Das Original bleibt erhalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VirtualBass(float sampleRate)` | Erzeugt den Knoten. | `sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `VirtualVoiceSystem`

```text
final class VirtualVoiceSystem
```

Beliebig viele logische Schleifen auf begrenzt vielen Hardware-Quellen (`#2096`). Unhörbare Stimmen sind nur eine Startzeit; wird eine wieder hörbar, beginnt sie an der Phase, die sie inzwischen erreicht hätte.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VirtualVoiceSystem(VirtualVoiceSystem.Backend backend, int maxReal)` | Erzeugt das System. | `backend`: Ausgabe<br>`maxReal`: Zahl der Hardware-Quellen, typisch 64 | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int play(int sound, long length, long nowFrame, float volume, Vector3fc position)` | Registriert eine Schleife. | `sound`: Kennung des Klangs<br>`length`: Schleifenlänge in Frames (größer 0)<br>`nowFrame`: aktuelle Zeit in Frames<br>`volume`: Lautstärke<br>`position`: Position | Nummer der Stimme | – |
| `void defineGroup(String name, int maxVoices, VirtualVoiceSystem.Stealing stealing)` | Legt eine Polyphonie-Gruppe an (`#2155`). | `name`: Gruppenname<br>`maxVoices`: höchstens gleichzeitige Stimmen<br>`stealing`: Verdrängungsregel | – | – |
| `int play(String group, int sound, long length, long nowFrame, float volume, Vector3fc position)` | Wie `play(int, long, long, float, Vector3fc)`, begrenzt durch eine Gruppe. | `group`: Gruppenname<br>`sound`: Kennung des Klangs<br>`length`: Schleifenlänge in Frames<br>`nowFrame`: aktuelle Zeit<br>`volume`: Lautstärke<br>`position`: Position | Nummer der Stimme | `IllegalArgumentException`: bei unbekannter Gruppe |
| `void stop(int id)` | Beendet eine Stimme. | `id`: Nummer | – | – |
| `boolean isPlaying(int id)` | Ob eine Stimme noch läuft. | `id`: Nummer | `true`, solange sie geführt wird | – |
| `void update(Vector3fc listener, long nowFrame)` | Verteilt die Hardware-Quellen auf die hörbarsten Stimmen. | `listener`: Hörerposition<br>`nowFrame`: aktuelle Zeit in Frames | – | – |
| `int realVoices()` | Zahl der Stimmen auf echten Quellen. | – | Anzahl | – |
| `int totalVoices()` | Zahl aller laufenden Stimmen, auch der nur virtuell geführten. | – | Anzahl | – |

## `VirtualVoiceSystem.Backend`

```text
static interface VirtualVoiceSystem.Backend
```

Ausgabe auf echte Quellen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start(int voice, int sound, long offsetFrames, float gain)` | Startet eine Schleife. | `voice`: Nummer der logischen Stimme<br>`sound`: Kennung des Klangs (bei OpenAL der Buffer)<br>`offsetFrames`: Startposition in der Schleife<br>`gain`: Lautstärke | – | – |
| `void gain(int voice, float gain)` | Ändert die Lautstärke einer laufenden Stimme. | `voice`: Nummer<br>`gain`: Lautstärke | – | – |
| `void stop(int voice)` | Beendet eine Stimme und gibt ihre Quelle frei. | `voice`: Nummer | – | – |

## `VirtualVoiceSystem.Stealing`

```text
static final enum VirtualVoiceSystem.Stealing
```

Welche Stimme eine volle Gruppe verliert.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OLDEST` | Die am längsten läuft. |
| `QUIETEST` | Die am leisesten beim Hörer ankommt. |
| `FURTHEST` | Die am weitesten entfernt ist. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VirtualVoiceSystem.Stealing[] values()` | – | – | – | – |
| `static VirtualVoiceSystem.Stealing valueOf(String name)` | – | `name` | – | – |

## `Viseme`

```text
final enum Viseme
```

Mundformen nach Preston Blair (`#2043`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AI` | Weit offener Mund (a, ai). |
| `E` | Breiter, halb offener Mund (e, i). |
| `O` | Gerundeter offener Mund (o). |
| `U` | Kleine, gespitzte Lippen (u). |
| `FV` | Obere Zähne auf der Unterlippe (f, v). |
| `L` | Zungenspitze am Gaumen (l, th). |
| `MBP` | Geschlossene Lippen (m, b, p). |
| `WQ` | Gespitzte Lippen, enger Spalt (w, q). |
| `ETC` | Sonstige Konsonanten (s, t, d, k, g, n, r, sch). |
| `REST` | Ruhestellung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Viseme[] values()` | – | – | – | – |
| `static Viseme valueOf(String name)` | – | `name` | – | – |

## `VisemeCoarticulator`

```text
final class VisemeCoarticulator
```

Koartikulations-Glättung mit Antizipations-Lookahead (`#2045`). Eine Viseme-Zeitleiste (`Key`) wird in vier Muskelkanäle überführt: Kieferöffnung (`jaw`), Lippenrundung (`lipRound`), Lippenschluss (`lipClosure`) und Zahn-Lippen-Kontakt (`lipTeeth`). Jeder Kanal folgt seinem Zielwert über zwei hintereinandergeschaltete Ein-Pol-Stufen (kritisch gedämpftes System zweiter Ordnung ohne Überschwinger) mit eigener, asymmetrischer Trägheit: der Kiefer reagiert schnell, die Lippenrundung deutlich träger, und das Öffnen (Attack) ist rascher als das Zurückfallen (Release). Der Lippenschluss für Plosive (`Viseme#MBP`) wird `{@value #LOOKAHEAD_SEC}` s vor dem Einsatz des Lautes angesteuert (Antizipation), damit die Lippen beim Verschlusslaut tatsächlich geschlossen sind. Die zwei Stufen dämpfen Wechselfolgen mit 30 Hz (schnelle Konsonantenfolgen bei 60 fps) um mehr als 30 dB, ohne langsame Silbenbewegungen zu verwischen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LOOKAHEAD_SEC` | `double` | `0.05` | Vorlauf der Plosiv-Antizipation in Sekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VisemeCoarticulator()` | Erzeugt einen Glätter mit Standard-Zeitkonstanten (Kiefer 22/32 ms, Rundung 45/70 ms je Stufe). | – | – |
| `VisemeCoarticulator(double jawAttack, double jawRelease, double roundAttack, double roundRelease)` | Erzeugt einen Glätter mit eigenen Trägheiten. | `jawAttack`: Kiefer Öffnen (Sekunden je Stufe)<br>`jawRelease`: Kiefer Schließen<br>`roundAttack`: Lippenrundung Aufbau<br>`roundRelease`: Lippenrundung Abbau | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<VisemeCoarticulator.Pose> bake(List<VisemeCoarticulator.Key> keys, double rateHz, double durationSec)` | Erzeugt die geglättete Pose-Folge einer Zeitleiste (Zustand beginnt in Ruhe). | `keys`: nach Zeit sortierte Einträge<br>`rateHz`: Abtastrate der Ausgabe (z. B. 240 Hz)<br>`durationSec`: Länge der Ausgabe in Sekunden | Posen im Abstand `1 / rateHz` | – |
| `static List<VisemeCoarticulator.Pose> bakeRaw(List<VisemeCoarticulator.Key> keys, double rateHz, double durationSec)` | Ungeglättete Referenz (Zielwerte ohne Trägheit und ohne Antizipation) für Vergleiche. | `keys`: Zeitleiste<br>`rateHz`: Abtastrate<br>`durationSec`: Länge | Posen | – |

## `VisemeCoarticulator.Key`

```text
static final record VisemeCoarticulator.Key
```

Zeitleisten-Eintrag: ab `timeSec` gilt die Mundform.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `timeSec` | `double` | Beginn in Sekunden |
| `viseme` | `Viseme` | Mundform |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Key(double timeSec, Viseme viseme)` | – | `timeSec`<br>`viseme` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double timeSec()` | – | – | – | – |
| `Viseme viseme()` | – | – | – | – |

## `VisemeCoarticulator.Pose`

```text
static final record VisemeCoarticulator.Pose
```

Muskelkanäle eines Zeitpunkts, jeweils `0..1`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `jaw` | `double` | Kieferöffnung |
| `lipRound` | `double` | Lippenrundung |
| `lipClosure` | `double` | Lippenschluss |
| `lipTeeth` | `double` | Zahn-Lippen-Kontakt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pose(double jaw, double lipRound, double lipClosure, double lipTeeth)` | – | `jaw`<br>`lipRound`<br>`lipClosure`<br>`lipTeeth` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double jaw()` | – | – | – | – |
| `double lipRound()` | – | – | – | – |
| `double lipClosure()` | – | – | – | – |
| `double lipTeeth()` | – | – | – | – |

## `VisemeRigAdapter`

```text
final class VisemeRigAdapter
```

Übersetzt kontinuierliche Visem-Gewichte in Rig-Parameter (`#2077`): Mundöffnung und Mundform für Live2D bzw. Spine und Morph-Target-Gewichte für 3D.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `OPEN_Y` | `String` | `"ParamMouthOpenY"` | Live2D-Parameter für die Mundöffnung (0 bis 1). |
| `FORM` | `String` | `"ParamMouthForm"` | Live2D-Parameter für die Mundform (-1 rund bis 1 breit). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, Float> live2d(Map<Viseme, Float> weights)` | Öffnung und Form aus gemischten Visemen. | `weights`: Gewicht je Visem | die beiden Live2D-Parameter | – |
| `static Map<String, Float> blendShapes(VisemeCoarticulator.Pose pose)` | Morph-Target-Gewichte aus einer geglätteten Pose. | `pose`: Pose aus `VisemeCoarticulator` | Gewichte für `jawOpen`, `mouthPucker`, `mouthClose` und `mouthLipTeeth` | – |

## `VoiceActivityDetector`

```text
final class VoiceActivityDetector
```

Spracherkennung über die Energie im Sprachband und darunter bzw. darüber, mit nachgeführtem Grundrauschen, Nachlaufzeit und Komfortrauschen (`#2085`). Arbeitet in 5-ms-Rahmen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VoiceActivityDetector(float sampleRate, double hangoverMs, long seed)` | Erzeugt den Detektor. | `sampleRate`: Abtastrate in Hz<br>`hangoverMs`: Nachlauf nach dem letzten Sprachrahmen<br>`seed`: Startwert des Komfortrauschens | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean process(float x)` | Verarbeitet ein Sample. | `x`: Eingang | `true`, solange Sprache erkannt wird oder der Nachlauf läuft | – |
| `void gate(float[] data, int frames, float comfort)` | Schaltet ein Signal stumm, solange keine Sprache erkannt wird, und legt leises Rauschen darunter. | `data`: Monosignal, wird an Ort und Stelle verändert<br>`frames`: Anzahl Frames<br>`comfort`: Amplitude des Komfortrauschens | – | – |
| `boolean isOpen()` | Zustand nach dem letzten Sample. | – | `true`, wenn offen | – |

## `VoiceChangerPreset`

```text
final enum VoiceChangerPreset
```

Abrufbare Stimmverfremdungen (`#2135`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RADIO` | Funkgerät: auf 400 Hz bis 3 kHz begrenzt. |
| `HELMET` | Helm: kurzer Kammfilter. |
| `DEMON` | Dämon: 5 Halbtöne tiefere Zweitstimme und leises, rückwärts anschwellendes Echo 40 ms voraus. |
| `HOLO` | Holo: Ringmodulation mit 60 Hz. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VoiceChangerPreset[] values()` | – | – | – | – |
| `static VoiceChangerPreset valueOf(String name)` | – | `name` | – | – |
| `float[] apply(float[] voice, float sampleRate)` | Wendet die Verfremdung auf eine Aufnahme an. | `voice`: Mono-Aufnahme<br>`sampleRate`: Abtastrate in Hz | neue Aufnahme gleicher Länge | – |

## `VoiceChatMixer`

```text
final class VoiceChatMixer
```

Lautstärke und Bus je Mitspieler (`#2160`). Für stumme Spieler wird das Paket gar nicht erst dekodiert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VoiceChatMixer()` | Erzeugt einen Mischer, in dem alle Spieler voll in der Nähe zu hören sind. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void set(int player, float volume, VoiceChatMixer.Channel channel)` | Stellt einen Spieler ein. | `player`: Spielernummer<br>`volume`: `0..1`<br>`channel`: Ziel | – | – |
| `void mix(int[] players, IntFunction<float[]> decode, float[] proximity, float[] radio)` | Mischt die Stimmen eines Blocks. | `players`: sendende Spieler<br>`decode`: dekodiert den Block eines Spielers<br>`proximity`: Ausgang Nähe, wird überschrieben<br>`radio`: Ausgang Funk gleicher Länge, wird überschrieben | – | – |

## `VoiceChatMixer.Channel`

```text
static final enum VoiceChatMixer.Channel
```

Ziel eines Spielers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PROXIMITY` | Räumlich in der Nähe. |
| `TEAM_RADIO` | Team-Funk. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VoiceChatMixer.Channel[] values()` | – | – | – | – |
| `static VoiceChatMixer.Channel valueOf(String name)` | – | `name` | – | – |

## `VoiceJitterBuffer`

```text
final class VoiceJitterBuffer
```

Jitter-Buffer für Voice-Chat-Streams mit FEC-Rückgewinnung und PLC (`#2047`). Pakete tragen eine 16-Bit-Sequenznummer (mit Überlauf) und werden in einem Ring von 64 Plätzen umsortiert. Der Abspielzeiger `pull(float[])` liefert je Aufruf genau einen Rahmen: das reguläre Paket, bei Verlust den aus dem Folgepaket per In-Band-FEC rekonstruierten Rahmen, sonst verschleierten Ersatz (PLC). Erst wenn mehr als `maxConcealRun` Rahmen in Folge fehlen, wird neu synchronisiert (`resyncs()`); bis das Polster wieder gefüllt ist, wird Stille ausgegeben. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VoiceJitterBuffer(VoicePacketDecoder decoder, int targetDepth, int maxConcealRun)` | Erzeugt den Buffer. | `decoder`: Decoder (wird nur von `pull(float[])` aufgerufen)<br>`targetDepth`: Polster in Rahmen vor dem Start der Wiedergabe (`>= 1`)<br>`maxConcealRun`: maximale Zahl aufeinanderfolgender PLC-Rahmen vor einer Neu-Synchronisation | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void push(int sequence, byte[] packet, int length)` | Legt ein empfangenes Paket ab; zu späte und doppelte Pakete werden verworfen. | `sequence`: Sequenznummer (16 Bit, Überlauf erlaubt)<br>`packet`: Paketdaten (werden kopiert)<br>`length`: Länge in Bytes | – | – |
| `void pull(float[] out)` | Liefert den nächsten Wiedergaberahmen. | `out`: Ausgaberahmen der Länge `VoicePacketDecoder#frameSamples()` | – | – |
| `long decodedFrames()` | Regulär dekodierte Rahmen. | – | Anzahl | – |
| `long fecRecoveredFrames()` | Per FEC rückgewonnene Rahmen. | – | Anzahl | – |
| `long concealedFrames()` | Per PLC verschleierte Rahmen. | – | Anzahl | – |
| `long lateDroppedPackets()` | Zu spät eingetroffene (verworfene) Pakete. | – | Anzahl | – |
| `long duplicatePackets()` | Doppelt eingetroffene Pakete. | – | Anzahl | – |
| `long resyncs()` | Neu-Synchronisationen (Buffer-Abbrüche). | – | Anzahl | – |
| `long silentFrames()` | Stille-Rahmen während des Vorlaufs. | – | Anzahl | – |
| `void setTargetDepth(int depth)` | Changes the cushion aimed for. | `depth`: frames, clamped to `[1, 31]` | – | – |
| `int bufferedFrames()` | Packets waiting to be played. | – | count | – |

## `VoiceLayerSelector`

```text
final class VoiceLayerSelector
```

Überblendet Nah-, Mittel- und Rufaufnahme derselben Zeile nach Kameraabstand (`#2143`), leistungsgleich.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float[] gains(double metres)` | Pegel der drei Aufnahmen. | `metres`: Abstand | Nah, Mittel, Fern; bis 2 m nur nah, ab 10 m nur fern | – |

## `VoicePacketDecoder`

```text
interface VoicePacketDecoder
```

SPI eines paketweisen Sprach-Decoders für verlustbehaftete Voice-Chat-Streams (`#2047`). Die Semantik entspricht `opus_decode`: ein regulärer Aufruf dekodiert ein Paket, ein Aufruf ohne Paket (`conceal(float[])`) erzeugt Paketverlust-Verschleierung (PLC) und `decodeFec(byte[], int, float[])` rekonstruiert den vorherigen , verlorenen Rahmen aus den Redundanzdaten (In-Band-FEC) des Folgepakets. Der Opus-Bitstrom-Decoder `OpusVoicePacketDecoder` (Concentus) implementiert diese Schnittstelle; der `VoiceJitterBuffer` kennt nur dieses Interface.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int sampleRate()` | Abtastrate der Ausgabe. | – | Abtastrate in Hz | – |
| `int frameSamples()` | Rahmengröße (Samples je Paket, mono). | – | Samples je Rahmen | – |
| `boolean supportsFec()` | Gibt an, ob `decodeFec(byte[], int, float[])` unterstützt wird. | – | `true` bei vorhandener In-Band-FEC | – |
| `void decode(byte[] packet, int length, float[] out)` | Dekodiert ein reguläres Paket. | `packet`: Paketdaten<br>`length`: Länge in Bytes<br>`out`: Ausgaberahmen der Länge `frameSamples()` | – | – |
| `void decodeFec(byte[] nextPacket, int length, float[] out)` | Rekonstruiert den dem Paket vorausgehenden, verlorenen Rahmen aus dessen FEC-Daten. | `nextPacket`: das auf den verlorenen Rahmen folgende Paket<br>`length`: Länge in Bytes<br>`out`: Ausgaberahmen der Länge `frameSamples()` | – | – |
| `void conceal(float[] out)` | Erzeugt einen verschleierten Ersatzrahmen (PLC) ohne Paket. | `out`: Ausgaberahmen der Länge `frameSamples()` | – | – |

## `VoicePlaybackBookmark`

```text
final class VoicePlaybackBookmark
```

Bounded chronological history of recently played character voice lines for voice replay, dialogue backlog integration, and debugging.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MAX_HISTORY` | `int` | `50` | Default maximum number of voice clip records retained in history. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VoicePlaybackBookmark()` | Creates a `VoicePlaybackBookmark` with `DEFAULT_MAX_HISTORY`. | – | – |
| `VoicePlaybackBookmark(int maxHistory)` | Creates a `VoicePlaybackBookmark` with a custom maximum history capacity. | `maxHistory`: maximum number of retained voice records (`> 0`) | `IllegalArgumentException`: if `maxHistory <= 0` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VoicePlaybackBookmark.VoiceClipRecord record(String lineId, String speakerId, String assetPath)` | Records a played voice line, evicting the oldest record if the history has reached `getMaxHistory()`. | `lineId`: dialogue line identifier (must not be `null` or blank)<br>`speakerId`: speaker identifier (must not be `null` or blank)<br>`assetPath`: voice audio asset path (must not be `null` or blank) | the newly recorded `VoiceClipRecord` | `IllegalArgumentException`: if any string argument is blank |
| `Optional<VoicePlaybackBookmark.VoiceClipRecord> findLatest()` | Returns the most recently recorded voice clip, if any. | – | `Optional` containing the latest `VoiceClipRecord`, or `Optional#empty()` | – |
| `Optional<VoicePlaybackBookmark.VoiceClipRecord> findByLineId(String lineId)` | Finds the most recent voice clip record matching `lineId`. | `lineId`: dialogue line identifier (must not be `null` or blank) | `Optional` containing the matching `VoiceClipRecord`, or `Optional#empty()` | `IllegalArgumentException`: if `lineId` is blank |
| `List<VoicePlaybackBookmark.VoiceClipRecord> listBySpeaker(String speakerId)` | Returns all recorded voice clips spoken by `speakerId` in chronological order. | `speakerId`: speaker identifier (must not be `null` or blank) | unmodifiable list of matching `VoiceClipRecord` entries | `IllegalArgumentException`: if `speakerId` is blank |
| `List<VoicePlaybackBookmark.VoiceClipRecord> listAll()` | Returns an unmodifiable snapshot list of all recorded voice clips in chronological order. | – | unmodifiable list of `VoiceClipRecord` entries | – |
| `void clear()` | Clears all recorded voice clip history and resets active playback tracking. | – | – | – |
| `void updateActivePlayback(String assetPath, double offsetSeconds)` | Updates the currently playing voice asset path and position offset for save-slot bookmarking. | `assetPath`: voice audio asset path (nullable clears active tracking)<br>`offsetSeconds`: active playback cursor position in seconds (`>= 0`) | – | – |
| `void clearActivePlayback()` | Clears the active voice playback bookmark offset when voice playback finishes or stops. | – | – | – |
| `Optional<String> getActiveAssetPath()` | Returns the currently active voice asset path tracked for bookmarking, if any. | – | optional active voice asset path | – |
| `double getActiveOffsetSeconds()` | Returns the latest tracked active voice playback offset in seconds. | – | active voice playback offset in seconds (`>= 0`) | – |
| `int getMaxHistory()` | Returns the maximum number of records retained by this bookmark history. | – | maximum history capacity | – |

## `VoicePlaybackBookmark.VoiceClipRecord`

```text
static final record VoicePlaybackBookmark.VoiceClipRecord
```

Immutable record of a played voice clip.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `lineId` | `String` | dialogue line identifier (non-blank) |
| `speakerId` | `String` | speaker identifier (non-blank) |
| `assetPath` | `String` | audio asset path of the voice clip (non-blank) |
| `playedAt` | `Instant` | UTC timestamp when playback was recorded (defaults to `Instant#now()` if `null`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VoiceClipRecord(String lineId, String speakerId, String assetPath, Instant playedAt)` | Validates and normalizes voice clip record fields. | `lineId`<br>`speakerId`<br>`assetPath`<br>`playedAt` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String lineId()` | – | – | – | – |
| `String speakerId()` | – | – | – | – |
| `String assetPath()` | – | – | – | – |
| `Instant playedAt()` | – | – | – | – |

## `VoicePriorityDucker`

```text
final class VoicePriorityDucker
```

Prioritätenkette für gleichzeitige Stimmen (`#2102`): Solange eine höhere Rolle spricht, wird jede niedrigere um einen festen Betrag abgesenkt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VoicePriorityDucker(float sampleRate, double duckDb)` | Erzeugt die Kette. | `sampleRate`: Abtastrate in Hz<br>`duckDb`: Absenkung in dB (positiv), typisch 9 | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start(VoicePriorityDucker.Role role)` | Meldet den Beginn einer Stimme. | `role`: Rolle | – | – |
| `void stop(VoicePriorityDucker.Role role)` | Meldet das Ende einer Stimme. | `role`: Rolle | – | – |
| `double targetGain(VoicePriorityDucker.Role role)` | Zielpegel einer Rolle. | `role`: Rolle | 1 oder der abgesenkte Pegel | – |
| `void process(VoicePriorityDucker.Role role, float[] data, int frames)` | Wendet den geglätteten Pegel auf den Submix einer Rolle an. | `role`: Rolle<br>`data`: Samples, an Ort und Stelle<br>`frames`: Anzahl Frames | – | – |

## `VoicePriorityDucker.Role`

```text
static final enum VoicePriorityDucker.Role
```

Rollen, die wichtigste zuerst.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PROTAGONIST` | Hauptfigur. |
| `NARRATOR` | Erzählstimme. |
| `NPC` | Nebenfigur. |
| `RADIO` | Funk und Hintergrundgerede. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VoicePriorityDucker.Role[] values()` | – | – | – | – |
| `static VoicePriorityDucker.Role valueOf(String name)` | – | `name` | – | – |

## `VolumetricAudioEmitter`

```text
final class VolumetricAudioEmitter
```

Volumetrische Schallquelle (`#2035`) als Linie (Fluss, Straße), Box oder Polygon (Feuerfläche). Pro Aufruf wird der dem Hörer nächste Punkt der Quelle bestimmt und daraus Position, Distanz, Stereo-Panning und Breite abgeleitet. Das Panning wird durch eine Weichzeichnung `softness` (halbe Quellbreite in m) stetig: direkt auf der Quelle laufen Panning und Richtung kontinuierlich gegen die Mitte, statt zu springen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VolumetricAudioEmitter line(List<? extends Vector3fc> vertices, float softness)` | Linienquelle über einen Polygonzug (z. B. abgetasteter Fluss-Spline). | `vertices`: mindestens zwei Stützpunkte<br>`softness`: halbe Quellbreite in m (`> 0`) | Emitter | – |
| `static VolumetricAudioEmitter box(Vector3fc min, Vector3fc max, float softness)` | Quader (achsenparallel); liegt der Hörer darin, ist die Distanz 0. | `min`: Minimum-Ecke<br>`max`: Maximum-Ecke<br>`softness`: halbe Quellbreite in m (`> 0`) | Emitter | – |
| `static VolumetricAudioEmitter polygon(List<? extends Vector3fc> vertices, float softness)` | Gefülltes, horizontales Polygon (Grundriss in der XZ-Ebene auf der Höhe des ersten Punkts). | `vertices`: mindestens drei Eckpunkte (Y wird auf den ersten Punkt projiziert)<br>`softness`: halbe Quellbreite in m (`> 0`) | Emitter | – |
| `Vector3f closestPoint(Vector3fc listener)` | Bestimmt den nächsten Quellpunkt zum Hörer. | `listener`: Hörerposition | nächster Punkt | – |
| `VolumetricAudioEmitter.Projection project(Vector3fc listener, Vector3fc forward, Vector3fc up)` | Projiziert den Hörer auf die Quelle und berechnet Panning und Breite. | `listener`: Hörerposition<br>`forward`: Blickrichtung des Hörers<br>`up`: Aufwärtsvektor des Hörers | Projektion | – |

## `VolumetricAudioEmitter.Projection`

```text
static final record VolumetricAudioEmitter.Projection
```

Ergebnis einer Projektion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `point` | `Vector3fc` | nächster Quellpunkt |
| `distance` | `double` | Distanz Hörer → nächster Punkt in m |
| `pan` | `float` | Stereo-Panning in `[-1, 1]` (negativ = links) |
| `spread` | `float` | Breite in `[0, 1]` (0 = Punktquelle, gegen 1 = Hörer inmitten der Quelle) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Projection(Vector3fc point, double distance, float pan, float spread)` | – | `point`<br>`distance`<br>`pan`<br>`spread` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Vector3fc point()` | – | – | – | – |
| `double distance()` | – | – | – | – |
| `float pan()` | – | – | – | – |
| `float spread()` | – | – | – | – |

## `Waveshaper`

```text
final class Waveshaper implements DspNode
```

Sättigungs-Knoten mit 2- oder 4-fachem Oversampling (`#2065`): FIR-Interpolation, Kennlinie, FIR-Dezimation (Kaiser-Sinc, Grenzfrequenz bei der halben Ursprungsrate). Verzögert das Signal um `latencyFrames()` Frames. Allokationsfrei.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PARAM_DRIVE` | `int` | `0` | Parameter-ID für die lineare Eingangsverstärkung. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Waveshaper(Waveshaper.Curve curve, int factor, float drive)` | Erzeugt den Knoten. | `curve`: Kennlinie<br>`factor`: Oversampling-Faktor (2 oder 4)<br>`drive`: lineare Eingangsverstärkung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int latencyFrames()` | Durch die beiden FIR-Filter verursachte Verzögerung. | – | Verzögerung in Frames der Ursprungsrate | – |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `Waveshaper.Curve`

```text
static final enum Waveshaper.Curve
```

Kennlinie.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TANH` | Symmetrische `tanh`-Sättigung. |
| `TRIODE` | Asymmetrischer Trioden-Clip (negative Halbwelle begrenzt früher). |
| `WAVEFOLDER` | Sinus-Wavefolder. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Waveshaper.Curve[] values()` | – | – | – | – |
| `static Waveshaper.Curve valueOf(String name)` | – | `name` | – | – |

## `WeatherAmbienceMixer`

```text
final class WeatherAmbienceMixer
```

Pegel der Wetterschichten (`#2137`) aus Niederschlag, Wind und Überdachung, mit gleitenden Übergängen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WeatherAmbienceMixer()` | Erzeugt einen Mischer für trockenes, windstilles Wetter. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setWeather(double millimetresPerHour, double metresPerSecond, double cover)` | Setzt das Wetter. | `millimetresPerHour`: Niederschlag, ab 20 voll<br>`metresPerSecond`: Windgeschwindigkeit, ab 25 voll<br>`cover`: `0` im Freien bis `1` unter festem Dach | – | – |
| `WeatherAmbienceMixer.Levels update(double seconds)` | Rückt die Überblendung vor. | `seconds`: vergangene Zeit | aktuelle Pegel | – |

## `WeatherAmbienceMixer.Levels`

```text
static final record WeatherAmbienceMixer.Levels
```

Pegel der Schichten, je `0..1`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rainOutside` | `float` | Regen im Freien |
| `rainOnRoof` | `float` | gedämpftes Prasseln auf dem Dach |
| `wind` | `float` | Wind |
| `outsideCutoffHz` | `float` | Tiefpass für alles, was von draußen kommt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Levels(float rainOutside, float rainOnRoof, float wind, float outsideCutoffHz)` | – | `rainOutside`<br>`rainOnRoof`<br>`wind`<br>`outsideCutoffHz` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float rainOutside()` | – | – | – | – |
| `float rainOnRoof()` | – | – | – | – |
| `float wind()` | – | – | – | – |
| `float outsideCutoffHz()` | – | – | – | – |

## `WhisperProximity`

```text
final class WhisperProximity
```

Flüstern dicht am Kopf (`#2173`): Laufzeit- und Pegelunterschied gleiten stufenlos mit dem Azimut, auch hinter dem Kopf; Zischlaute werden angehoben. Azimut `90` rechts, `180` hinten, `270` links.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WhisperProximity(float sampleRate)` | Erzeugt das Preset. | `sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[] mono, float[] left, float[] right, int frames, double azimuthDeg)` | Rendert einen Block; der Azimut gleitet über den Block zum Ziel. | `mono`: Eingang<br>`left`: linkes Ohr<br>`right`: rechtes Ohr<br>`frames`: Anzahl Frames<br>`azimuthDeg`: Zielrichtung | – | – |

## `WindSynth`

```text
final class WindSynth implements DspNode
```

Windrauschen aus der Bewegungsgeschwindigkeit (`#2144`): Rauschen durch ein 2-Pol-Bandpassfilter, dessen Frequenz, Resonanz und Pegel mit dem Tempo steigen. Parameter `{@value #SPEED}`: m/s. Quelle ohne Eingang.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SPEED` | `int` | `0` | Parameter: Geschwindigkeit in m/s. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WindSynth(float sampleRate)` | Erzeugt den Synthesizer. | `sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[] input, float[] output, int frames)` | – | `input`<br>`output`<br>`frames` | – | – |
| `void setParameter(int paramId, float value)` | – | `paramId`<br>`value` | – | – |
| `float getParameter(int paramId)` | – | `paramId` | – | – |

## `ZeroLatencyConvolver`

```text
final class ZeroLatencyConvolver
```

Faltungshall ohne Eingangslatenz (`#2113`): die ersten `{@value #HEAD}` Samples der Impulsantwort werden direkt gefaltet, der Rest in FFT-Blöcken wachsender Größe, deren Latenz genau ihrem Versatz entspricht.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ZeroLatencyConvolver(float[] impulseResponse)` | Erzeugt den Prozessor. | `impulseResponse`: Impulsantwort mit mindestens einem Sample | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void process(float[] input, float[] output, int frames)` | Faltet einen Block; Ein- und Ausgang dürfen dasselbe Array sein. | `input`: Eingang<br>`output`: Ausgang<br>`frames`: Anzahl Frames | – | – |
