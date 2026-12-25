# `de.swfdtf.audio`: DspNodes.Lowpass bis VolumetricAudioEmitter.Projection

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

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
