# `de.swfdtf.audio`: AcousticMaterial bis DspNodes.Gain

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `AcousticMaterial`

```text
final record AcousticMaterial
```

Frequenzabhängige Material-Transmissionskurve für die Audio-Okklusion (`#2026`). Die Schalldämmmaße (Transmission Loss, dB) gelten für die Referenzdicke und die Oktavbänder `BAND_CENTERS_HZ`. Andere Dicken werden über das Massengesetz (`+20·log10(d/d_ref)`) skaliert. Die Presets sind typische Laborwerte (Größenordnung nach gängigen Bauakustik-Tabellen).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Materialname |
| `transmissionLossDb` | `double[]` | Dämmmaß pro Oktavband bei Referenzdicke (7 Werte) |
| `referenceThicknessM` | `double` | Referenzdicke in Metern |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BAND_CENTERS_HZ` | `double[]` | – | Oktavband-Mittenfrequenzen in Hz (Kopie). |
| `STONE_WALL` | `AcousticMaterial` | – | 30-cm-Natursteinwand. |
| `WOOD_DOOR` | `AcousticMaterial` | – | Dünne Holztür (4 cm). |
| `CONCRETE` | `AcousticMaterial` | – | 20-cm-Betonwand. |
| `GLASS` | `AcousticMaterial` | – | 6-mm-Glasscheibe (mit Koinzidenzeinbruch bei 4 kHz). |
| `DRYWALL` | `AcousticMaterial` | – | 12,5-mm-Gipskartonplatte. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AcousticMaterial(String name, double[] transmissionLossDb, double referenceThicknessM)` | Validiert und kopiert die Kurve. | `name`<br>`transmissionLossDb`<br>`referenceThicknessM` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double[] transmissionLossDb()` | Liefert eine Kopie der Dämmkurve. | – | Dämmmaße pro Band | – |
| `static int bandCount()` | Anzahl der Oktavbänder. | – | Bandzahl | – |
| `static double bandCenterHz(int band)` | Mittenfrequenz eines Bandes. | `band`: Bandindex | Frequenz in Hz | – |
| `double transmissionLossDb(int band, double thicknessM)` | Dämmmaß eines Bandes bei gegebener Dicke (Massengesetz-Skalierung, nie negativ). | `band`: Bandindex<br>`thicknessM`: durchstrahlte Dicke in Metern | Dämmmaß in dB | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `double referenceThicknessM()` | – | – | – | – |

## `AcousticMaterialRegistry`

```text
final class AcousticMaterialRegistry
```

Akustisches Material-Registry für Absorption, Reflexion und Streuung (`#2032`). Materialprofile (`SurfaceProfile`) tragen Absorptions- und Streugrade je Oktavband (125 Hz–8 kHz, `AcousticMaterial#BAND_CENTERS_HZ`); der Reflexionsgrad ist `1 - alpha`. Szenen-Kollider werden per ID einem Profil zugeordnet. Aus Raumvolumen und Flächen berechnet `rt60PerBand` die Nachhallzeit nach Sabine (`RT60 = 0,161 · V / A`, `A = Σ S_i · alpha_i`); die Berechnung ist rein deterministisch. Die Preset-Werte sind typische Richtwerte gängiger Bauakustik-Tabellen (Größenordnung, keine Messwerte). Von `AcousticMaterial` (Transmissionsdämmung für Okklusion) ist diese Registry unabhängig.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SABINE_CONSTANT` | `double` | `0.161` | Sabine-Konstante in s/m. |
| `CONCRETE` | `AcousticMaterialRegistry.SurfaceProfile` | – | Sichtbeton. |
| `WOOD` | `AcousticMaterialRegistry.SurfaceProfile` | – | Holzvertäfelung/Parkett. |
| `GLASS` | `AcousticMaterialRegistry.SurfaceProfile` | – | Fensterglas. |
| `FABRIC` | `AcousticMaterialRegistry.SurfaceProfile` | – | Schwerer Vorhangstoff. |
| `WATER` | `AcousticMaterialRegistry.SurfaceProfile` | – | Wasseroberfläche. |
| `CARPET` | `AcousticMaterialRegistry.SurfaceProfile` | – | Teppichboden (schwer, auf Beton). |
| `MARBLE` | `AcousticMaterialRegistry.SurfaceProfile` | – | Polierter Marmor. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AcousticMaterialRegistry()` | Erzeugt eine Registry, die mit den eingebauten Presets vorbelegt ist. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerProfile(AcousticMaterialRegistry.SurfaceProfile profile)` | Registriert oder ersetzt ein Profil. | `profile`: Profil | – | – |
| `Optional<AcousticMaterialRegistry.SurfaceProfile> profile(String name)` | Sucht ein Profil nach Namen. | `name`: Profilname | Profil, falls registriert | – |
| `void assign(String colliderId, String profileName)` | Ordnet einem Szenen-Kollider ein Profil zu (ersetzt eine frühere Zuordnung). | `colliderId`: Kollider-ID<br>`profileName`: Profilname | – | `IllegalArgumentException`: wenn das Profil unbekannt ist |
| `Optional<AcousticMaterialRegistry.SurfaceProfile> profileOf(String colliderId)` | Zugeordnetes Profil eines Kolliders. | `colliderId`: Kollider-ID | Profil, falls zugeordnet | – |
| `static double sabineRt60(double volumeM3, double absorptionAreaM2)` | Sabine-Nachhallzeit für ein Absorptionsvermögen. | `volumeM3`: Raumvolumen in Kubikmetern (`> 0`)<br>`absorptionAreaM2`: äquivalente Absorptionsfläche in Quadratmetern (`> 0`) | RT60 in Sekunden | – |
| `double[] rt60PerBand(double volumeM3, List<AcousticMaterialRegistry.SurfacePatch> patches)` | RT60 je Oktavband nach Sabine aus den zugeordneten Materialien der Flächen. | `volumeM3`: Raumvolumen in Kubikmetern<br>`patches`: Flächen mit Kollider-ID | RT60 in Sekunden je Band (125 Hz–8 kHz) | `IllegalStateException`: wenn ein Kollider kein Material hat |
| `double rt60Mid(double volumeM3, List<AcousticMaterialRegistry.SurfacePatch> patches)` | Mittlere Nachhallzeit aus den Bändern 500 Hz und 1 kHz (übliche T\_mid-Kenngröße). | `volumeM3`: Raumvolumen in Kubikmetern<br>`patches`: Flächen mit Kollider-ID | RT60 in Sekunden | – |

## `AcousticMaterialRegistry.SurfacePatch`

```text
static final record AcousticMaterialRegistry.SurfacePatch
```

Fläche eines Kolliders für die Nachhallberechnung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `colliderId` | `String` | Kollider-ID |
| `areaM2` | `double` | Fläche in Quadratmetern |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SurfacePatch(String colliderId, double areaM2)` | – | `colliderId`<br>`areaM2` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String colliderId()` | – | – | – | – |
| `double areaM2()` | – | – | – | – |

## `AcousticMaterialRegistry.SurfaceProfile`

```text
static final record AcousticMaterialRegistry.SurfaceProfile
```

Akustisches Oberflächenprofil.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Profilname |
| `absorption` | `double[]` | Absorptionsgrad je Oktavband (7 Werte in `[0, 1]`) |
| `scattering` | `double[]` | Streugrad je Oktavband (7 Werte in `[0, 1]`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SurfaceProfile(String name, double[] absorption, double[] scattering)` | Validiert und kopiert die Kurven. | `name`<br>`absorption`<br>`scattering` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double[] absorption()` | Kopie der Absorptionskurve. | – | Absorptionsgrade | – |
| `double[] scattering()` | Kopie der Streukurve. | – | Streugrade | – |
| `double reflection(int band)` | Energetischer Reflexionsgrad eines Bandes (`1 - alpha`). | `band`: Bandindex | Reflexionsgrad | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |

## `AirAbsorptionFilter`

```text
final class AirAbsorptionFilter
```

Distanzabhängige Luftabsorption (`#2034`) nach ISO 9613-1: berechnet den Absorptionskoeffizienten in dB/m aus Frequenz, Temperatur, relativer Luftfeuchte und Druck und setzt ihn als Tiefpass um, dessen Cutoff dort liegt, wo die Gesamtdämpfung über die Distanz 3 dB beträgt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AirAbsorptionFilter(float sampleRate, double temperatureC, double humidityPercent)` | Erzeugt den Filter für Standarddruck. | `sampleRate`: Abtastrate in Hz<br>`temperatureC`: Lufttemperatur in °C<br>`humidityPercent`: relative Luftfeuchte in % (0–100) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double absorptionDbPerMeter(double frequencyHz, double temperatureC, double humidityPercent, double pressureKpa)` | Absorptionskoeffizient reiner Töne nach ISO 9613-1. | `frequencyHz`: Frequenz in Hz<br>`temperatureC`: Temperatur in °C<br>`humidityPercent`: relative Luftfeuchte in %<br>`pressureKpa`: Luftdruck in kPa | Absorption in dB pro Meter | – |
| `double cutoffForDistance(double distanceM)` | Berechnet den 3-dB-Cutoff für eine Distanz. | `distanceM`: Distanz in m | Cutoff in Hz (höchstens 0,45·fs) | – |
| `void setDistance(double distanceM)` | Setzt die Quelldistanz; der Cutoff gleitet geglättet auf den neuen Wert. | `distanceM`: Distanz in m | – | – |
| `void jumpToDistance(double distanceM)` | Setzt die Quelldistanz ohne Glättung. | `distanceM`: Distanz in m | – | – |
| `void process(float[] input, float[] output, int frames)` | Filtert einen Block (Ein- und Ausgabe dürfen identisch sein). | `input`: Eingang<br>`output`: Ausgang<br>`frames`: Anzahl Frames | – | – |

## `AmbientCrossfadeMixer`

```text
final class AmbientCrossfadeMixer
```

Manages named ambient audio layers and smoothly crossfades their normalized mix weights toward target weights or scene presets over a configurable fade duration.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_FADE_DURATION_SECONDS` | `double` | `1.0` | Default crossfade duration in seconds. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AmbientCrossfadeMixer()` | Creates an `AmbientCrossfadeMixer` with `DEFAULT_FADE_DURATION_SECONDS`. | – | – |
| `AmbientCrossfadeMixer(double fadeDurationSeconds)` | Creates an `AmbientCrossfadeMixer` with a custom fade duration. | `fadeDurationSeconds`: crossfade duration in seconds (`>= 0`) | `IllegalArgumentException`: if `fadeDurationSeconds` is non-finite or negative |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addOrSetTarget(String layerId, float targetWeight)` | Adds a new ambient layer (starting at weight `0.0f`) or updates an existing layer's target weight, initiating a smooth transition over `getFadeDurationSeconds()`. | `layerId`: non-blank layer identifier (must not be `null`)<br>`targetWeight`: target mix weight in `[0, 1]` | – | `IllegalArgumentException`: if `layerId` is blank or `targetWeight` is out of `[0, 1]` |
| `void removeLayer(String layerId)` | Immediately removes an ambient layer from this mixer if present. | `layerId`: non-blank layer identifier (must not be `null`) | – | `IllegalArgumentException`: if `layerId` is blank |
| `void applyPreset(Map<String, Float> layerWeights)` | Crossfades all active ambient layers to match `layerWeights`. Layers present in `layerWeights` fade toward their specified weights, while existing layers omitted from the preset fade down to `0.0f` and are pruned once silent. | `layerWeights`: map of layer identifier to target weight in `[0, 1]` (must not be `null`) | – | `IllegalArgumentException`: if any key is blank or any weight is null, non-finite, or outside `[0, 1]` |
| `void update(double deltaSeconds)` | Advances all active layer crossfades by `deltaSeconds`. | `deltaSeconds`: elapsed frame time in seconds (`>= 0`) | – | `IllegalArgumentException`: if `deltaSeconds` is non-finite or negative |
| `Map<String, Float> getActiveWeights()` | Returns an unmodifiable snapshot map of all managed layers and their current mix weights. | – | unmodifiable map of layer identifier to current weight in `[0, 1]` | – |
| `Optional<Float> getWeight(String layerId)` | Returns the current mix weight for `layerId`, if managed by this mixer. | `layerId`: non-blank layer identifier (must not be `null`) | `Optional` containing the current weight, or `Optional#empty()` if absent | `IllegalArgumentException`: if `layerId` is blank |
| `void clear()` | Removes all layers immediately. | – | – | – |
| `double getFadeDurationSeconds()` | Returns the configured fade duration in seconds for newly triggered transitions. | – | fade duration in seconds | – |
| `void setFadeDurationSeconds(double fadeDurationSeconds)` | Updates the fade duration in seconds applied to subsequent transitions. | `fadeDurationSeconds`: fade duration in seconds (`>= 0`) | – | `IllegalArgumentException`: if `fadeDurationSeconds` is non-finite or negative |

## `AudioBusMatrix`

```text
final class AudioBusMatrix
```

Hierarchische Audio-Bus-Matrix mit gewichteten Mix-Snapshots und sample-genauen, zeitgesteuerten Parameter-Interpolationen (`#2024`). Busse bilden einen Baum unter `MASTER` (z. B. `master -> music/sfx/voice/ambience`, beliebig tief). Jeder Bus besitzt Gain (dB) und einen Tiefpass-Cutoff (Hz, TPT-State-Variable-Filter, modulationsstabil). Snapshots (`audio_snapshot`) setzen Zielwerte; Überblendungen interpolieren Gain linear in dB und Cutoff logarithmisch pro Sample, sodass der Zielwert exakt nach der konfigurierten `fade`-Dauer erreicht wird – ohne Sprünge (klickfrei).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MASTER` | `String` | `"master"` | Name des Wurzelbusses. |
| `OPEN_CUTOFF_HZ` | `double` | `20000.0` | Standard-Cutoff (praktisch offen) in Hz. |
| `MIN_GAIN_DB` | `double` | `-96.0` | Untergrenze für Gain in dB (wird als Stille behandelt). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioBusMatrix(float sampleRate)` | Erzeugt eine Matrix mit dem Wurzelbus `MASTER`. | `sampleRate`: Abtastrate in Hz | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AudioBusMatrix fromDeclarations(float sampleRate, List<VJavaAudioAst.DspBusDecl> decls)` | Baut eine Matrix aus `dsp_bus`-Deklarationen der vJava-DSL (`#2025`); unterstützt die Eigenschaften `gain <dB>` und `cutoff <Hz>`. Busse ohne `-> parent` hängen unter `MASTER`; die Deklarationsreihenfolge ist beliebig. | `sampleRate`: Abtastrate in Hz<br>`decls`: Bus-Deklarationen | aufgebaute Matrix | `IllegalArgumentException`: bei unbekannten Eltern oder Zyklen |
| `void addBus(String name, String parent)` | Fügt einen Bus unter einem bestehenden Elternbus hinzu. | `name`: Busname<br>`parent`: Name des Elternbusses | – | – |
| `void setBusSettings(String bus, AudioBusMatrix.BusSettings settings)` | Setzt die Parameter eines Busses sofort (bricht keine laufende Überblendung anderer Busse ab). | `bus`: Busname<br>`settings`: neue Werte | – | – |
| `void registerSnapshot(AudioBusMatrix.Snapshot snapshot)` | Registriert einen Snapshot. | `snapshot`: Snapshot | – | – |
| `void applySnapshot(String name, double fadeSeconds)` | Blendet auf einen registrierten Snapshot über. | `name`: Snapshot-Name<br>`fadeSeconds`: Überblendzeit in Sekunden (`0` = sofort) | – | – |
| `void blendSnapshots(Map<String, Double> weights, double fadeSeconds)` | Blendet auf eine gewichtete Mischung mehrerer Snapshots über (Gain gewichtet in dB, Cutoff gewichtet logarithmisch; Gewichte werden normiert). | `weights`: Snapshot-Name → Gewicht (&ge; 0)<br>`fadeSeconds`: Überblendzeit in Sekunden | – | – |
| `void advance(int frames)` | Rückt die Parameter-Interpolation um `frames` Frames vor (ohne Audio). | `frames`: Anzahl Frames | – | – |
| `void process(Map<String, float[]> busInputs, float[] masterOut, int frames)` | Mischt einen Block: Eingangssignale pro Bus durchlaufen Filter und Gain ihres Busses und aller Vorfahren bis `MASTER`; Parameter werden pro Sample interpoliert. | `busInputs`: Busname → Mono-Eingangspuffer (fehlende Busse = Stille)<br>`masterOut`: Ausgabe des Master-Busses<br>`frames`: Anzahl Frames | – | – |
| `void setMasterLimiter(TruePeakLimiter limiter)` | Setzt einen True-Peak-Limiter auf dem Master-Bus (`#2027`); `null` entfernt ihn. | `limiter`: Mono-Limiter oder `null` | – | – |
| `double currentGainDb(String bus)` | Aktueller Gain eines Busses in dB. | `bus`: Busname | Gain in dB | – |
| `double currentCutoffHz(String bus)` | Aktueller Cutoff eines Busses in Hz. | `bus`: Busname | Cutoff in Hz | – |
| `double effectiveGainLinear(String bus)` | Effektive lineare Verstärkung eines Busses inklusive aller Vorfahren. | `bus`: Busname | Produkt der linearen Gains bis `MASTER` | – |
| `boolean isFading()` | Ob gerade eine Überblendung läuft. | – | `true` während einer Überblendung | – |
| `String parentOf(String bus)` | Name des Elternbusses. | `bus`: Busname | Elternname oder `null` für `MASTER` | – |
| `List<String> busNames()` | Alle Busnamen in Einfügereihenfolge (Eltern vor Kindern). | – | unveränderliche Namensliste | – |

## `AudioBusMatrix.BusSettings`

```text
static final record AudioBusMatrix.BusSettings
```

Parameter eines Busses.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `gainDb` | `double` | Verstärkung in dB |
| `cutoffHz` | `double` | Tiefpass-Grenzfrequenz in Hz |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BusSettings(double gainDb, double cutoffHz)` | Validiert die Werte. | `gainDb`<br>`cutoffHz` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double gainDb()` | – | – | – | – |
| `double cutoffHz()` | – | – | – | – |

## `AudioBusMatrix.Snapshot`

```text
static final record AudioBusMatrix.Snapshot
```

Benannter Mix-Snapshot.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Snapshot-Name |
| `settings` | `Map<String, AudioBusMatrix.BusSettings>` | Zielwerte pro Bus (nicht genannte Busse bleiben unverändert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snapshot(String name, Map<String, AudioBusMatrix.BusSettings> settings)` | Kopiert die Einstellungen defensiv. | `name`<br>`settings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `Map<String, AudioBusMatrix.BusSettings> settings()` | – | – | – | – |

## `AudioChannel`

```text
final class AudioChannel
```

Named logical audio mixer channel (such as `music`, `sound`, `voice`, or `ambient`) supporting fade-in, fade-out, dual-slot crossfading, queued playlists, optional `AudioDsp.BiquadFilter` DSP filtering, real-time RMS and spectrum extraction, deterministic rollback snapshots, and optional LWJGL OpenAL source management. When OpenAL is disabled or unavailable (headless environments), all OpenAL operations become safe no-ops while playback time, fade envelopes, RMS, and spectrum metrics continue updating deterministically on `update(double)`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioChannel(String name)` | Creates a channel in headless virtual-mixer mode (`openAlEnabled = false`). | `name`: logical channel name (must not be `null` or blank) | – |
| `AudioChannel(String name, boolean openAlEnabled)` | Creates a channel with explicit OpenAL activation flag. | `name`: logical channel name (must not be `null` or blank)<br>`openAlEnabled`: `true` to allocate and drive OpenAL sources/buffers when an AL context is current | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void play(String assetPath, AudioDecoder.DecodedAudio audio, boolean loop, double fadeInSeconds, float targetVolume)` | Starts playing an audio clip on this channel, optionally crossfading from an active track when `fadeInSeconds > 0`. | `assetPath`: logical asset identifier or path (nullable)<br>`audio`: decoded audio payload (nullable for metadata-only headless fallback)<br>`loop`: whether playback loops continuously<br>`fadeInSeconds`: fade-in / crossfade duration in seconds (`<= 0` for immediate)<br>`targetVolume`: per-clip target volume in `[0, 1]` | – | – |
| `void play(String assetPath, AudioDecoder.DecodedAudio audio, boolean loop, double fadeInSeconds, float targetVolume, double loopStartSeconds)` | Starts playing an audio clip with an explicit `loopStartSeconds` loop restart point. | `assetPath`: logical asset identifier or path (nullable)<br>`audio`: decoded audio payload (nullable for metadata-only headless fallback)<br>`loop`: whether playback loops continuously<br>`fadeInSeconds`: fade-in / crossfade duration in seconds (`<= 0` for immediate)<br>`targetVolume`: per-clip target volume in `[0, 1]`<br>`loopStartSeconds`: loop restart offset in seconds (`>= 0`) | – | – |
| `void playStream(String assetPath, OggVorbisStream stream, boolean loop, double fadeInSeconds, float targetVolume, double loopStartSeconds)` | Starts playing a chunk-streamed `OggVorbisStream` without materializing full PCM in heap. | `assetPath`: logical asset identifier or path (nullable)<br>`stream`: open `OggVorbisStream` (ownership transferred to this channel)<br>`loop`: whether playback loops continuously<br>`fadeInSeconds`: fade-in / crossfade duration in seconds (`<= 0` for immediate)<br>`targetVolume`: per-clip target volume in `[0, 1]`<br>`loopStartSeconds`: loop restart offset in seconds (`>= 0`) | – | – |
| `void playAtOffset(String assetPath, AudioDecoder.DecodedAudio audio, boolean loop, float targetVolume, double startSeconds)` | Starts playing an audio clip immediately resumed at `startSeconds`. | `assetPath`: logical asset identifier or path<br>`audio`: decoded audio payload (nullable)<br>`loop`: whether playback loops continuously<br>`targetVolume`: target volume in `[0, 1]`<br>`startSeconds`: resume cursor offset in seconds (`>= 0`) | – | – |
| `void queue(List<String> paths)` | Appends asset paths to this channel's playback queue. | `paths`: ordered list of asset paths to enqueue (must not be `null`) | – | – |
| `Optional<String> pollNextQueued()` | Polls and removes the next queued asset path, if any. | – | next queued asset path, or `Optional#empty()` if queue is empty | – |
| `void clearQueue()` | Clears all pending queued asset paths without stopping the currently playing track. | – | – | – |
| `List<String> getQueuedPaths()` | Returns an immutable snapshot of the currently queued asset paths. | – | list of queued paths in FIFO order | – |
| `void stop(double fadeOutSeconds)` | Stops playback on this channel immediately or after a linear fade-out, and clears any queued follow-up paths. | `fadeOutSeconds`: fade-out duration in seconds (`<= 0` stops immediately) | – | – |
| `void update(double dt)` | Advances fade envelopes, crossfades, and playback cursors by `dt` seconds. | `dt`: elapsed time step in seconds (`>= 0`) | – | – |
| `void setFilter(AudioDsp.BiquadFilter filter)` | Attaches or clears an optional `AudioDsp.BiquadFilter` on this channel. Passing `null` disables filtering and restores dry playback/analysis. | `filter`: DSP filter to apply, or `null` to disable | – | – |
| `AudioDsp.BiquadFilter getFilter()` | Returns the currently active DSP filter, or `null` if unfiltered. | – | active filter or `null` | – |
| `double getPlaybackSeconds()` | Returns the primary playback cursor position in seconds. | – | playback time in seconds (`>= 0`) | – |
| `float getCurrentRms()` | Computes the real-time effective RMS amplitude around the active playback cursor, scaled by current fade and volume gains. | – | current RMS amplitude in `[0, 1]` | – |
| `float[] getCurrentSpectrumBands(int bands)` | Computes real-time logarithmic frequency band amplitudes around the active playback cursor for Music Room spectrum visualization. | `bands`: number of frequency bands (`> 0`) | array of `bands` normalized amplitudes in `[0, 1]` | – |
| `AudioChannel.ChannelSnapshot captureSnapshot()` | Captures an immutable snapshot of this channel's playback state for rollback or save files. | – | captured `ChannelSnapshot` | – |
| `void restoreSnapshot(AudioChannel.ChannelSnapshot snapshot)` | Restores channel playback state from a previously captured `ChannelSnapshot`, reusing any matching decoded audio already cached on this channel. | `snapshot`: snapshot to restore (must not be `null`) | – | – |
| `void restoreSnapshot(AudioChannel.ChannelSnapshot snapshot, AudioDecoder.DecodedAudio audio)` | Restores channel playback state from a `ChannelSnapshot` with an explicitly supplied `AudioDecoder.DecodedAudio` buffer. | `snapshot`: snapshot to restore (must not be `null`)<br>`audio`: decoded audio buffer for `snapshot.assetPath()` (nullable) | – | – |
| `String getName()` | Returns the normalized lowercase channel name. | – | normalized lowercase channel name | – |
| `boolean isPlaying()` | Returns whether the primary slot is currently playing. | – | `true` if the primary slot is currently playing (including fade-out) | – |
| `boolean isLooping()` | Returns whether the primary slot is configured to loop. | – | `true` if the primary slot is configured to loop | – |
| `boolean isCrossfading()` | Returns whether a crossfade is active. | – | `true` if a crossfade between an outgoing and primary track is active | – |
| `boolean isFadingOut()` | Returns whether the primary track is fading out to stop. | – | `true` if the primary track is currently fading out to stop | – |
| `String getAssetPath()` | Returns the active or last-played asset path. | – | active or last-played asset path, or `null` | – |
| `float getTargetVolume()` | Returns the active track's target volume. | – | active track's target volume in `[0, 1]` | – |
| `float getFadeGain()` | Returns the primary track's current fade envelope gain. | – | primary track's current fade envelope gain in `[0, 1]` | – |
| `float getOutgoingFadeGain()` | Returns the outgoing crossfade track's fade envelope gain. | – | outgoing crossfade track's fade envelope gain in `[0, 1]`, or `0` if none | – |
| `float getChannelMixGain()` | Returns the external channel mix gain. | – | external channel mix gain (master \* preference channel volume) in `[0, 1]` | – |
| `void setChannelMixGain(float channelMixGain)` | Updates the channel-wide mix gain (typically `masterVolume * channelVolume` from preferences) and refreshes OpenAL source gains immediately. | `channelMixGain`: gain multiplier clamped to `[0, 1]` | – | – |
| `void setDuckGain(float duckGain)` | Updates the dynamic voice-ducking gain multiplier clamped to `[0, 1]`. | `duckGain`: ducking gain multiplier in `[0, 1]` | – | – |
| `float getDuckGain()` | Returns the current dynamic voice-ducking gain multiplier in `[0, 1]`. | – | current ducking gain multiplier | – |
| `void setEqualPowerCrossfade(boolean equalPowerCrossfade)` | Enables or disables equal-power sine/cosine crossfading on this channel. | `equalPowerCrossfade`: `true` for equal-power crossfade curves | – | – |
| `boolean isEqualPowerCrossfade()` | Returns whether equal-power crossfading is enabled on this channel. | – | `true` if equal-power crossfading is active | – |
| `float getCurrentEffectiveVolume()` | Returns the current effective linear gain of the primary track (`fadeGain * targetVolume * channelMixGain`), or `0` if stopped. | – | effective volume in `[0, 1]` | – |
| `boolean isOpenAlEnabled()` | Returns whether OpenAL source management is enabled for this channel. | – | `true` if OpenAL source management is enabled for this channel | – |
| `void setOpenAlEnabled(boolean openAlEnabled)` | Enables or disables OpenAL source management on this channel. | `openAlEnabled`: whether OpenAL sources should be created during playback | – | – |
| `void playPanned(String assetPath, AudioDecoder.DecodedAudio audio, float targetVolume, float pan, float pitch)` | Spielt einen kurzen Mono-Klang mit Stereo-Position und Tonhöhe ab (`#1938`). | `assetPath`: Schlüssel des Klangs<br>`audio`: dekodierte Mono-Daten (nur Mono wird gepannt)<br>`targetVolume`: Lautstärke in `[0, 1]`<br>`pan`: Panning in `[-1, 1]`<br>`pitch`: Tonhöhenfaktor (`> 0`) | – | – |
| `float getLastPan()` | Liefert das Panning des zuletzt mit `playPanned` gestarteten Klangs. | – | Panning in `[-1, 1]` | – |
| `float getLastPitch()` | Liefert die Tonhöhe des zuletzt mit `playPanned` gestarteten Klangs. | – | Tonhöhenfaktor | – |
| `void dispose()` | Stops playback, clears queued items and cached audio, and deletes any native OpenAL resources. | – | – | – |

## `AudioChannel.ChannelSnapshot`

```text
static final record AudioChannel.ChannelSnapshot
```

Immutable rollback and save/load snapshot of a channel's playback state.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `assetPath` | `String` | active or last-played asset path (nullable) |
| `loop` | `boolean` | whether the active track loops |
| `targetVolume` | `float` | requested track volume in `[0, 1]` |
| `playing` | `boolean` | whether playback is actively running (not stopped or fading out to stop) |
| `playbackSeconds` | `double` | current playback cursor position in seconds |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChannelSnapshot(String assetPath, boolean loop, float targetVolume, boolean playing, double playbackSeconds)` | Normalizes non-finite volume and negative playback cursor values. | `assetPath`<br>`loop`<br>`targetVolume`<br>`playing`<br>`playbackSeconds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String assetPath()` | – | – | – | – |
| `boolean loop()` | – | – | – | – |
| `float targetVolume()` | – | – | – | – |
| `boolean playing()` | – | – | – | – |
| `double playbackSeconds()` | – | – | – | – |

## `AudioCueRegistry`

```text
final class AudioCueRegistry
```

Thread-safe registry of logical `AudioCue` definitions supporting lookup, channel filtering, immutable snapshots, and Gson JSON serialization/deserialization.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioCueRegistry()` | Creates an empty `AudioCueRegistry`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(AudioCueRegistry.AudioCue cue)` | Registers or replaces an `AudioCue` under its `AudioCue#id()`. | `cue`: cue definition to register (must not be `null`) | – | – |
| `boolean unregister(String id)` | Unregisters the cue identified by `id`, if present. | `id`: cue identifier (must not be `null` or blank) | `true` if a cue was removed, `false` if no cue matched `id` | `IllegalArgumentException`: if `id` is blank |
| `Optional<AudioCueRegistry.AudioCue> findCue(String id)` | Looks up a registered cue by `id`. | `id`: cue identifier (must not be `null` or blank) | `Optional` containing the cue if found, or `Optional#empty()` | `IllegalArgumentException`: if `id` is blank |
| `List<AudioCueRegistry.AudioCue> listByChannel(String channel)` | Lists all registered cues targeting `channel` (case-insensitive) in registration order. | `channel`: target channel name (must not be `null` or blank) | unmodifiable list of matching `AudioCue` entries | `IllegalArgumentException`: if `channel` is blank |
| `Map<String, AudioCueRegistry.AudioCue> snapshot()` | Returns an unmodifiable snapshot map of all registered cues keyed by cue ID. | – | unmodifiable map of cue ID to `AudioCue` | – |
| `String toJson()` | Serializes all registered cues to formatted JSON using Gson. | – | JSON representation of this registry | – |
| `void loadJson(String json)` | Replaces the contents of this registry by parsing cues from a JSON string produced by `toJson()`. Validation is atomic: if parsing or cue validation fails, existing registered cues remain unchanged. | `json`: JSON payload string (must not be `null` or blank) | – | `IllegalArgumentException`: if `json` is blank, malformed, or contains invalid cues |
| `void clear()` | Removes all registered cues from this registry. | – | – | – |

## `AudioCueRegistry.AudioCue`

```text
static final record AudioCueRegistry.AudioCue
```

Immutable metadata definition for a named audio cue.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | unique cue identifier (non-blank) |
| `assetPath` | `String` | logical or relative audio asset path (non-blank) |
| `channel` | `String` | target mixer channel name (non-blank) |
| `defaultVolume` | `float` | default playback volume in `[0, 1]` |
| `loop` | `boolean` | whether playback loops continuously |
| `pitchJitter` | `float` | maximum random pitch deviation factor (`>= 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioCue(String id, String assetPath, String channel, float defaultVolume, boolean loop, float pitchJitter)` | Validates and normalizes cue fields. | `id`<br>`assetPath`<br>`channel`<br>`defaultVolume`<br>`loop`<br>`pitchJitter` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String assetPath()` | – | – | – | – |
| `String channel()` | – | – | – | – |
| `float defaultVolume()` | – | – | – | – |
| `boolean loop()` | – | – | – | – |
| `float pitchJitter()` | – | – | – | – |

## `AudioDecoder`

```text
final class AudioDecoder
```

Pure LWJGL / Java audio decoder, WAV encoder, and procedural synthesizer for KAGAYAKI. Decodes `.ogg` (Ogg Vorbis) via `STBVorbis` and `.wav` (RIFF PCM / IEEE float) streams into normalized float and signed 16-bit PCM buffers, encodes clean RIFF WAVE files, and synthesizes enveloped sine tones, chords, and character voice bleeps.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AudioDecoder.DecodedAudio decode(Path file)` | Reads and decodes an audio file (`.ogg` or `.wav`), auto-detecting format via header magic bytes and falling back to file extension. | `file`: path to audio file (must not be `null`) | decoded audio buffer | `IOException`: if the file cannot be read, is corrupt, or has an unsupported format |
| `static AudioDecoder.DecodedAudio decodeOgg(byte[] oggBytes)` | Decodes in-memory Ogg Vorbis bytes using LWJGL's `STBVorbis#stb_vorbis_decode_memory`. | `oggBytes`: raw Ogg Vorbis byte array (must not be `null`) | decoded audio buffer | `IOException`: if the Ogg Vorbis stream is empty or invalid |
| `static AudioDecoder.DecodedAudio decodeWav(byte[] wavBytes)` | Decodes an in-memory RIFF WAVE (`.wav`) byte array supporting 16-bit PCM (as well as 8-bit PCM and 32-bit IEEE float PCM) with arbitrary RIFF subchunk ordering. | `wavBytes`: raw RIFF WAVE byte array (must not be `null`) | decoded audio buffer | `IOException`: if the RIFF/WAVE header or chunks are invalid or unsupported |
| `static byte[] encodeWav(short[] pcm16, int channels, int sampleRate)` | Encodes 16-bit PCM samples into a standard 44-byte-header RIFF WAVE byte array. | `pcm16`: interleaved signed 16-bit PCM sample array (must not be `null`)<br>`channels`: channel count (`>= 1`)<br>`sampleRate`: sample rate in Hz (`> 0`) | complete RIFF WAVE file bytes | – |
| `static AudioDecoder.DecodedAudio synthesizeTone(double freqHz, double durationSeconds, int sampleRate, float amplitude)` | Synthesizes a clean enveloped mono sine tone. | `freqHz`: tone frequency in Hz (`> 0`)<br>`durationSeconds`: duration in seconds (`>= 0`)<br>`sampleRate`: sample rate in Hz (`> 0`)<br>`amplitude`: peak linear amplitude clamped to `[0, 1]` | synthesized mono `DecodedAudio` | – |
| `static AudioDecoder.DecodedAudio synthesizeChord(double[] freqsHz, double durationSeconds, int sampleRate, float amplitude)` | Synthesizes a clean enveloped mono chord summing one or more sine frequencies without clipping. | `freqsHz`: array of frequencies in Hz (must be non-empty, each `> 0`)<br>`durationSeconds`: duration in seconds (`>= 0`)<br>`sampleRate`: sample rate in Hz (`> 0`)<br>`amplitude`: peak linear amplitude clamped to `[0, 1]` | synthesized mono `DecodedAudio` | – |
| `static AudioDecoder.DecodedAudio synthesizeVoiceBleep(double baseFreqHz, double durationSeconds, int sampleRate)` | Synthesizes a short, click-free character voice bleep suitable for typewriter dialogue feedback. | `baseFreqHz`: fundamental frequency in Hz (`> 0`)<br>`durationSeconds`: bleep duration in seconds (`>= 0`)<br>`sampleRate`: sample rate in Hz (`> 0`) | synthesized mono `DecodedAudio` | – |
| `static short[] floatToPcm16(float[] floats)` | Converts normalized float samples in `[-1, 1]` to signed 16-bit PCM. | `floats`: normalized float samples (must not be `null`) | signed 16-bit PCM array | – |
| `static float[] pcm16ToFloat(short[] pcm16)` | Converts signed 16-bit PCM samples to normalized float samples in `[-1, 1]`. | `pcm16`: signed 16-bit PCM samples (must not be `null`) | normalized float sample array | – |
| `static float[] downmixToMono(float[] interleaved, int channels)` | Downmixes interleaved multi-channel samples into mono by averaging per frame (`#0449`). | `interleaved`: interleaved float samples<br>`channels`: channel count (`>= 1`) | mono float sample array | – |
| `static double probeDuration(Path file)` | Reads only container headers to inspect WAV/OGG playback duration without full PCM decoding (`#0492`). | `file`: path to `.wav` or `.ogg` file | estimated/exact duration in seconds | `IOException`: if file is missing, empty, or unreadable |
| `static double probeDurationBytes(byte[] data, String hint)` | Inspects WAV or OGG headers in memory to compute playback duration without full sample decode (`#0492`). | `data`: encoded audio bytes<br>`hint`: diagnostic label/path for error reporting | duration in seconds | `IOException`: if header is empty or invalid |
| `static Optional<AudioDecoder.LoopRegion> probeWavLoopRegion(byte[] wavBytes)` | Probes an embedded RIFF WAV `smpl` chunk for loop start/end frames (`#0501`). | `wavBytes`: raw RIFF WAVE bytes | first loop region if present, otherwise `Optional#empty()` | – |
| `static AudioDecoder.DecodedAudio synthesizeAdsr(AudioDecoder.Waveform waveform, double freqHz, double durationS, int sampleRate, double attackS, double decayS, float sustain, double releaseS, float amplitude)` | Synthesizes a procedural waveform with full ADSR envelope without `javax.sound` (`#0446`). | `waveform`: waveform shape<br>`freqHz`: base frequency in Hz<br>`durationS`: total duration in seconds<br>`sampleRate`: sample rate in Hz<br>`attackS`: attack time in seconds<br>`decayS`: decay time in seconds<br>`sustain`: sustain level in `[0, 1]`<br>`releaseS`: release time in seconds<br>`amplitude`: peak output amplitude in `[0, 1]` | synthesized mono `DecodedAudio` | – |
| `static AudioDecoder.DecodedAudio resampleTo48kHzIfAbove(AudioDecoder.DecodedAudio source)` | Downsamples audio streams with sample rates above `48,000 Hz` down to `48,000 Hz` using linear interpolation while preserving playback duration (`#0494`). | `source`: decoded source buffer | original buffer if `sampleRate <= 48000`, otherwise resampled `48000 Hz` buffer | – |
| `static AudioDecoder.SpeechBounds detectActiveSpeechBounds(AudioDecoder.DecodedAudio audio, float thresholdDbfs)` | Detects non-silent speech start/end timestamps using a decibel RMS threshold (`#0440`, `#0496`). | `audio`: decoded audio buffer<br>`thresholdDbfs`: silence threshold in dBFS (e.g., `-40.0f`) | measured `SpeechBounds` | – |
| `static float[] applyNoPopFadeIn(float[] samples, int sampleRate, int channels, double fadeSeconds)` | Applies a smooth micro fade-in ramp (default `0.15 s` / 150 ms) at the start of an interleaved float buffer to eliminate audible DC clicks or pops upon menu launch (`#1008`). | `samples`: interleaved PCM float samples (mutated in place)<br>`sampleRate`: sample rate in Hz (`> 0`)<br>`channels`: channel count (`>= 1`)<br>`fadeSeconds`: ramp duration in seconds (`<= 0` is a no-op) | mutated `samples` array | – |

## `AudioDecoder.DecodedAudio`

```text
static final record AudioDecoder.DecodedAudio
```

Immutable decoded audio buffer containing both normalized floating-point samples in `[-1, 1]` and signed 16-bit PCM samples ready for OpenAL upload.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `monoOrInterleavedFloat` | `float[]` | normalized sample data in `[-1, 1]` (interleaved by channel) |
| `pcm16` | `short[]` | signed 16-bit PCM sample data (interleaved by channel) |
| `channels` | `int` | channel count (`>= 1`) |
| `sampleRate` | `int` | sample rate in Hz (`> 0`) |
| `durationSeconds` | `double` | playback duration in seconds (`>= 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DecodedAudio(float[] monoOrInterleavedFloat, short[] pcm16, int channels, int sampleRate, double durationSeconds)` | Validates buffer lengths and audio stream parameters. | `monoOrInterleavedFloat`<br>`pcm16`<br>`channels`<br>`sampleRate`<br>`durationSeconds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int frameCount()` | Returns the number of audio frames (`pcm16.length / channels`). | – | frame count | – |
| `float[] toMonoFloat()` | Returns a mono float array by averaging channels per frame when `channels > 1`, or a copy of `monoOrInterleavedFloat()` when already mono. | – | mono float sample array of length `frameCount()` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] monoOrInterleavedFloat()` | – | – | – | – |
| `short[] pcm16()` | – | – | – | – |
| `int channels()` | – | – | – | – |
| `int sampleRate()` | – | – | – | – |
| `double durationSeconds()` | – | – | – | – |

## `AudioDecoder.LoopRegion`

```text
static final record AudioDecoder.LoopRegion
```

Embedded WAV `smpl` chunk loop region frame range (`#0501`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startFrame` | `int` | inclusive loop start frame index |
| `endFrame` | `int` | inclusive loop end frame index |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LoopRegion(int startFrame, int endFrame)` | – | `startFrame`<br>`endFrame` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int startFrame()` | – | – | – | – |
| `int endFrame()` | – | – | – | – |

## `AudioDecoder.SpeechBounds`

```text
static final record AudioDecoder.SpeechBounds
```

Measured active speech bounds inside a voice recording (`#0440`, `#0496`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startSeconds` | `double` | first audible timestamp in seconds |
| `endSeconds` | `double` | last audible timestamp in seconds |
| `activeDurationSeconds` | `double` | active speaking window duration |
| `totalDurationSeconds` | `double` | total buffer duration |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpeechBounds(double startSeconds, double endSeconds, double activeDurationSeconds, double totalDurationSeconds)` | – | `startSeconds`<br>`endSeconds`<br>`activeDurationSeconds`<br>`totalDurationSeconds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double startSeconds()` | – | – | – | – |
| `double endSeconds()` | – | – | – | – |
| `double activeDurationSeconds()` | – | – | – | – |
| `double totalDurationSeconds()` | – | – | – | – |

## `AudioDecoder.Waveform`

```text
static final enum AudioDecoder.Waveform
```

Procedural synthesizer waveforms supporting click-free Java synthesis (`#0446`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SINE` | Pure sine wave. |
| `TRIANGLE` | Symmetric triangle wave. |
| `FILTERED_NOISE` | One-pole lowpass filtered deterministic pseudo-noise. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AudioDecoder.Waveform[] values()` | – | – | – | – |
| `static AudioDecoder.Waveform valueOf(String name)` | – | `name` | – | – |

## `AudioDsp`

```text
final class AudioDsp
```

Digital Signal Processing (DSP) utilities for KAGAYAKI's audio engine. Provides second-order IIR biquad filters (`BiquadFilter`) for lowpass, highpass, and bandpass shaping, RMS amplitude calculation for real-time lip-sync analysis, and Hann-windowed logarithmic DFT spectrum band extraction for the Music Room visualizer.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_SAMPLE_RATE` | `float` | `44100.0` | Default sample rate assumed by `computeSpectrumBands(float[], int, int, int)`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float computeRms(float[] samples, int offset, int length)` | Computes the Root Mean Square (RMS) amplitude of the specified sample slice. | `samples`: audio sample buffer (must not be `null`)<br>`offset`: start index (`>= 0`)<br>`length`: sample count (`>= 0`) | RMS magnitude in `[0, +inf)`, or `0.0f` if `length == 0` | – |
| `static float computeRms(float[] samples)` | Computes the Root Mean Square (RMS) amplitude over an entire sample array. | `samples`: audio sample buffer (must not be `null`) | RMS magnitude | – |
| `static float[] computeSpectrumBands(float[] samples, int offset, int length, int bandCount)` | Computes normalized logarithmic frequency band magnitudes in `[0, 1]` using a Hann window and radix-2 DFT spectrum at `DEFAULT_SAMPLE_RATE` (44,100 Hz). | `samples`: mono audio sample buffer (must not be `null`)<br>`offset`: start index (`>= 0`)<br>`length`: number of samples to analyze (`>= 0`)<br>`bandCount`: number of logarithmic frequency bands (`> 0`) | array of length `bandCount` with normalized amplitudes in `[0, 1]` | – |
| `static float[] computeSpectrumBands(float[] samples, int offset, int length, int bandCount, float sampleRate)` | Computes normalized logarithmic frequency band magnitudes in `[0, 1]` using a Hann window and radix-2 DFT spectrum for an arbitrary sample rate. | `samples`: mono audio sample buffer (must not be `null`)<br>`offset`: start index (`>= 0`)<br>`length`: number of samples to analyze (`>= 0`)<br>`bandCount`: number of logarithmic frequency bands (`> 0`)<br>`sampleRate`: audio sample rate in Hz (`> 0`) | array of length `bandCount` with normalized amplitudes in `[0, 1]` | – |
| `static float computeGoertzelMagnitude(float[] samples, int offset, int length, float targetFreqHz, float sampleRate)` | Computes the single-frequency Hann-windowed Goertzel normalized amplitude in `[0, 1]` for `targetFreqHz`. | `samples`: mono audio sample buffer (must not be `null`)<br>`offset`: start index (`>= 0`)<br>`length`: sample count (`>= 0`)<br>`targetFreqHz`: target frequency in Hz (`> 0`)<br>`sampleRate`: sample rate in Hz (`> 0`) | normalized amplitude in `[0, 1]` | – |
| `static void fftInPlace(double[] real, double[] imag)` | Iterative Radix-2-FFT an Ort und Stelle (`#1537`). | `real`: Realteile (Länge Zweierpotenz), wird überschrieben<br>`imag`: Imaginärteile gleicher Länge, wird überschrieben | – | – |
| `static void applySoftLimiter(float[] samples)` | Applies a smooth `tanh`-based soft limiter clamping output peaks strictly within `[-1.0, +1.0]` to prevent clipping distortion across stacked sounds (`#0445`). | `samples`: mutable sample buffer modified in place | – | – |
| `static void applyEqPreset(float[] samples, float sampleRate, AudioDsp.EqPreset preset)` | Applies a scene equalizer preset in place using stateful IIR biquad filters (`#0468`). | `samples`: mutable mono float sample buffer<br>`sampleRate`: sample rate in Hz<br>`preset`: equalizer preset | – | – |
| `static AudioDsp.BiquadFilter createRadioTelephoneFilter(float sampleRate)` | Creates a band-limiting telephone/radio filter tuned for `300-3400 Hz` vocal character (`#0493`). | `sampleRate`: stream sample rate in Hz | configured bandpass `BiquadFilter` | – |
| `static void applyRadioTelephoneEffect(float[] samples, float sampleRate)` | Applies the radio/telephone `300-3400 Hz` bandpass effect in place (`#0493`). | `samples`: mutable float sample buffer<br>`sampleRate`: sample rate in Hz | – | – |
| `static void applyMicroFadeOut(float[] samples, int sampleRate, int fadeMs)` | Applies a micro fade-out over the trailing `fadeMs` milliseconds (minimum 15 ms if long enough) to avoid audible DC-step clicks on sudden stop (`#0500`). | `samples`: mutable float sample buffer<br>`sampleRate`: sample rate in Hz<br>`fadeMs`: fade duration in milliseconds (e.g. `15`) | – | – |
| `static double measureIntegratedLufs(AudioDecoder.DecodedAudio audio)` | Estimates integrated LUFS loudness of an audio buffer relative to full scale (`#0473`). | `audio`: decoded audio buffer | loudness in LUFS (typically negative, or `-70.0` for silence) | – |
| `static AudioDecoder.DecodedAudio normalizeToTargetLufs(AudioDecoder.DecodedAudio source, double targetLufs)` | Normalizes `source` to `targetLufs` (e.g., `-16.0 LUFS`) using two-pass RMS measurement plus peak soft limiting (`#0473`). | `source`: source decoded audio<br>`targetLufs`: desired integrated loudness in LUFS (e.g. `-16.0`) | normalized `AudioDecoder.DecodedAudio` | – |

## `AudioDsp.BiquadFilter`

```text
static final class AudioDsp.BiquadFilter
```

Stateful second-order IIR biquad filter implemented in Direct Form II Transposed with double-precision internal arithmetic and state registers for numerical stability.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AudioDsp.BiquadFilter createLowpass(float sampleRate, float cutoffHz, float q)` | Creates a second-order lowpass biquad filter. | `sampleRate`: sample rate in Hz (`> 0`)<br>`cutoffHz`: cutoff frequency in Hz (`> 0`)<br>`q`: resonance quality factor (`> 0`, `~0.7071f` for Butterworth) | configured lowpass `BiquadFilter` | – |
| `static AudioDsp.BiquadFilter createHighpass(float sampleRate, float cutoffHz, float q)` | Creates a second-order highpass biquad filter. | `sampleRate`: sample rate in Hz (`> 0`)<br>`cutoffHz`: cutoff frequency in Hz (`> 0`)<br>`q`: resonance quality factor (`> 0`, `~0.7071f` for Butterworth) | configured highpass `BiquadFilter` | – |
| `static AudioDsp.BiquadFilter createBandpass(float sampleRate, float cutoffHz, float q)` | Creates a second-order constant-0 dB-peak bandpass biquad filter. | `sampleRate`: sample rate in Hz (`> 0`)<br>`cutoffHz`: center frequency in Hz (`> 0`)<br>`q`: quality factor (`> 0`) | configured bandpass `BiquadFilter` | – |
| `float processSample(float sample)` | Processes a single PCM sample through the filter and advances internal delay state. | `sample`: input sample | filtered sample | – |
| `void processBuffer(float[] samples)` | Filters all samples in `samples` in place. | `samples`: sample array modified in place (must not be `null`) | – | – |
| `void processBuffer(float[] samples, int offset, int length)` | Filters a contiguous slice of `samples` in place. | `samples`: sample array modified in place (must not be `null`)<br>`offset`: starting index (`>= 0`)<br>`length`: number of samples to process (`>= 0`) | – | – |
| `void reset()` | Clears the internal filter delay registers so subsequent audio begins cleanly from silence. | – | – | – |
| `AudioDsp.BiquadFilter copy()` | Returns an independent copy of this filter with identical coefficients and zeroed delay state. | – | fresh `BiquadFilter` copy | – |
| `AudioDsp.FilterType getType()` | Returns the filter type. | – | filter type (`FilterType#LOWPASS`, `FilterType#HIGHPASS`, or `FilterType#BANDPASS`) | – |
| `float getSampleRate()` | Returns the configured sample rate. | – | configured sample rate in Hz | – |
| `float getCutoffHz()` | Returns the configured cutoff or center frequency. | – | configured cutoff/center frequency in Hz | – |
| `float getQ()` | Returns the configured quality factor. | – | configured quality factor `Q` | – |

## `AudioDsp.EqPreset`

```text
static final enum AudioDsp.EqPreset
```

Configurable equalizer presets for listening comfort and vocal intelligibility (`#0468`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLAT` | Unmodified neutral pass-through. |
| `NIGHT_MODE` | Night listening curve attenuating sub-bass rumble and gently lifting 1-4 kHz presence. |
| `VOICE_CLARITY` | Crisp speech presence emphasizing 1-4 kHz voice band. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AudioDsp.EqPreset[] values()` | – | – | – | – |
| `static AudioDsp.EqPreset valueOf(String name)` | – | `name` | – | – |

## `AudioDsp.FilterType`

```text
static final enum AudioDsp.FilterType
```

Filter topology supported by `BiquadFilter`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOWPASS` | Attenuates frequencies above the cutoff frequency. |
| `HIGHPASS` | Attenuates frequencies below the cutoff frequency. |
| `BANDPASS` | Passes frequencies within a band around the center frequency. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AudioDsp.FilterType[] values()` | – | – | – | – |
| `static AudioDsp.FilterType valueOf(String name)` | – | `name` | – | – |

## `AudioDuckingController`

```text
final class AudioDuckingController
```

Smoothly attenuates background music and ambient gain while character voice playback is active. Uses configurable attack and release durations to transition linearly between unity gain (`1.0f`) and `getDuckedGain()` without abrupt volume jumps or clicks.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_DUCKED_GAIN` | `float` | `0.35` | Default multiplier applied to ducked channels while voice is active. |
| `DEFAULT_ATTACK_SECONDS` | `double` | `0.12` | Default attack duration in seconds for attenuating down to `DEFAULT_DUCKED_GAIN`. |
| `DEFAULT_RELEASE_SECONDS` | `double` | `0.45` | Default release duration in seconds for recovering back to `1.0f`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioDuckingController()` | Creates an `AudioDuckingController` with default ducked gain and attack/release timings. | – | – |
| `AudioDuckingController(float duckedGain, double attackSeconds, double releaseSeconds)` | Creates an `AudioDuckingController` with custom ducked gain and transition durations. | `duckedGain`: target gain multiplier in `[0, 1]` while voice is active<br>`attackSeconds`: duration in seconds to transition from `1.0f` down to `duckedGain` (`>= 0`)<br>`releaseSeconds`: duration in seconds to transition from `duckedGain` up to `1.0f` (`>= 0`) | `IllegalArgumentException`: if any parameter is non-finite or out of valid range |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setVoiceActive(boolean active)` | Sets whether voice playback is currently active. | `active`: `true` to duck toward `getDuckedGain()`, `false` to release toward `1.0f` | – | – |
| `boolean isVoiceActive()` | Returns whether voice playback is currently marked active. | – | `true` if voice is active | – |
| `void update(double deltaSeconds)` | Advances the ducking envelope by `deltaSeconds`. | `deltaSeconds`: elapsed frame time in seconds (`>= 0`) | – | `IllegalArgumentException`: if `deltaSeconds` is non-finite or negative |
| `float getDuckMultiplier()` | Returns the current smoothed ducking multiplier in `[duckedGain, 1.0f]`. | – | current ducking gain multiplier | – |
| `float applyToGain(float baseGain)` | Applies the current ducking multiplier to `baseGain`. | `baseGain`: non-negative finite channel or track gain | attenuated gain `baseGain * getDuckMultiplier()` | `IllegalArgumentException`: if `baseGain` is non-finite or negative |
| `float getDuckedGain()` | Returns the configured target gain multiplier while voice is active. | – | ducked gain in `[0, 1]` | – |
| `double getAttackSeconds()` | Returns the configured attack transition duration in seconds. | – | attack duration in seconds | – |
| `double getReleaseSeconds()` | Returns the configured release transition duration in seconds. | – | release duration in seconds | – |

## `AudioEngine`

```text
final class AudioEngine implements AutoCloseable, ScriptRuntime.AudioBridge
```

Central LWJGL 3 OpenAL audio engine and virtual mixer for KAGAYAKI. Manages the four standard VN audio channels (`music`, `sound`, `voice`, `ambient`), gracefully degrades to deterministic headless virtual-mixer mode when running headless or without an available audio device, resolves localized `tl/<lang>/` audio assets, synchronizes mixer volumes with `PreferencesState`, implements `ScriptRuntime.AudioBridge`, synthesizes character voice bleeps, exposes real-time spectrum/RMS telemetry, and supports full channel snapshot/restore for M4 rollback.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CHANNEL_MUSIC` | `String` | `"music"` | Standard background music channel name. |
| `CHANNEL_SOUND` | `String` | `"sound"` | Standard sound-effects channel name. |
| `CHANNEL_VOICE` | `String` | `"voice"` | Standard character voice channel name. |
| `CHANNEL_AMBIENT` | `String` | `"ambient"` | Standard ambient/environment audio channel name. |
| `DEFAULT_VOICE_BLEEP_DURATION` | `double` | `0.055` | Default voice bleep duration in seconds. |
| `DEFAULT_SYNTH_SAMPLE_RATE` | `int` | `44100` | Default synthesis sample rate in Hz. |
| `CHANNEL_UI` | `String` | `"ui"` | Name des Kanals für Oberflächenklänge. |
| `BUS_MASTER` | `String` | `"master"` | Name des Gesamt-Busses für Stumm und Solo. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioEngine()` | Creates an `AudioEngine` with default preferences, no project root, and hardware OpenAL enabled. | – | – |
| `AudioEngine(Path projectRoot, boolean headless)` | Creates an `AudioEngine` rooted at `projectRoot` with explicit headless mode. | `projectRoot`: project directory for resolving relative audio paths (nullable)<br>`headless`: `true` to force virtual-mixer mode without touching native OpenAL devices | – |
| `AudioEngine(Path projectRoot, PreferencesState preferencesState, LocalizationManager localizationManager, EngineLogger logger, boolean headless)` | Creates a fully wired `AudioEngine`. | `projectRoot`: project root directory (nullable)<br>`preferencesState`: user audio preferences (defaults to fresh `PreferencesState` if `null`)<br>`localizationManager`: optional localization manager for `tl/<lang>/` audio overrides (nullable)<br>`logger`: engine logger (must not be `null`)<br>`headless`: `true` to skip native OpenAL initialization and run purely in virtual-mixer mode | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void init()` | Initializes LWJGL 3 OpenAL (`ALC10` / `AL10`) unless `headless == true` or no audio output device is available, in which case the engine falls back cleanly to virtual-mixer mode (`isOpenAlActive()``== false`). | – | – | – |
| `AudioChannel getChannel(String name)` | Returns the `AudioChannel` for `name` (case-insensitive), creating a new custom channel if `name` is not one of the four pre-registered standard channels. | `name`: channel name (must not be `null` or blank) | matching `AudioChannel` | – |
| `Map<String, AudioChannel> getChannels()` | Returns an unmodifiable snapshot map of all registered channels keyed by lowercase name. | – | map of channel name to `AudioChannel` | – |
| `Path resolveAudioPath(String assetPath)` | Resolves an audio asset path against `getProjectRoot()` and optional `LocalizationManager` (`tl/<lang>/...` fallback). | `assetPath`: relative or absolute audio asset path | resolved regular file `Path`, or `null` if not found on disk | – |
| `void registerInMemoryAudio(String assetPath, AudioDecoder.DecodedAudio audio)` | Registers a decoded audio buffer in memory under `assetPath` so it can be played via `play` or `ScriptRuntime.AudioBridge` without reading from disk. | `assetPath`: logical asset path key (must not be `null` or blank)<br>`audio`: decoded audio buffer (must not be `null`) | – | – |
| `void syncVolumesFromPreferences()` | Synchronizes all channel mix gains with the active `PreferencesState` (`masterVolume * channelVolume`). | – | – | – |
| `ScriptRuntime.AudioBridge createScriptAudioBridge()` | Returns a `ScriptRuntime.AudioBridge` backed by this `AudioEngine`. | – | `ScriptRuntime.AudioBridge` instance | – |
| `void play(String ch, String path, boolean loop, double fadeIn, double vol)` | Plays an audio asset on the specified channel, clearing any previously queued tracks on that channel. | `ch`: channel name (`music`, `sound`, `voice`, `ambient`, etc.)<br>`path`: asset path<br>`loop`: whether playback loops continuously<br>`fadeIn`: fade-in / crossfade duration in seconds<br>`vol`: target track volume in `[0, 1]` | – | – |
| `void play(String ch, String path, boolean loop, double fadeIn, double vol, double loopStartSeconds)` | – | `ch`<br>`path`<br>`loop`<br>`fadeIn`<br>`vol`<br>`loopStartSeconds` | – | – |
| `void queue(String ch, List<String> paths)` | Appends one or more audio asset paths to the specified channel's playback queue. | `ch`: channel name<br>`paths`: ordered asset paths to queue | – | – |
| `void stop(String ch, double fadeOut)` | Stops playback on `ch` (or all channels if `"all"`) with optional fade-out. | `ch`: channel name (or `"all"`)<br>`fadeOut`: fade-out duration in seconds (`<= 0` stops immediately) | – | – |
| `void voice(String path)` | Plays a character voice line on the `voice` channel. | `path`: voice audio asset path | – | – |
| `String getActiveVoiceAssetPath()` | – | – | – | – |
| `double getActiveVoicePlaybackSeconds()` | – | – | – | – |
| `void resumeVoiceAt(String assetPath, double offsetSeconds)` | – | `assetPath`<br>`offsetSeconds` | – | – |
| `Object captureAudioSnapshot()` | – | – | – | – |
| `void restoreAudioSnapshot(Object snapshot)` | – | `snapshot` | – | – |
| `void playVoiceBleep(double freqHz)` | Synthesizes and plays a short character voice bleep on the `voice` channel. | `freqHz`: fundamental bleep frequency in Hz (`> 0`) | – | – |
| `void playVoiceBleep(double freqHz, double durationSeconds)` | Synthesizes and plays a character voice bleep with custom duration on the `voice` channel. | `freqHz`: fundamental bleep frequency in Hz (`> 0`)<br>`durationSeconds`: bleep duration in seconds (`> 0`) | – | – |
| `void playUiCue(String cue, float volume, float pan, float pitch, float duckGain, double duckSeconds)` | Spielt einen UI-Klang auf dem Kanal `ui` (`#1938`, `#1946`). `cue` ist `tone:<Hz>` (synthetisierter Tick), eine Cue-ID der `AudioCueRegistry` oder ein Asset-Pfad. Bei `duckGain < 1` werden Musik und Ambiente für `duckSeconds` abgesenkt. | `cue`: Klangschlüssel<br>`volume`: Lautstärke in `[0, 1]`<br>`pan`: Panning in `[-1, 1]`<br>`pitch`: Tonhöhenfaktor<br>`duckGain`: Absenkfaktor in `[0, 1]`, `1` ohne Ducking<br>`duckSeconds`: Dauer der Absenkung in Sekunden | – | – |
| `float[] getMusicSpectrumBands(int bandCount)` | Extracts real-time logarithmic frequency spectrum bands in `[0, 1]` from the `music` channel for Music Room visualization. | `bandCount`: number of frequency bands (`> 0`) | normalized spectrum array of length `bandCount` | – |
| `float getActiveVoiceRms()` | Returns the real-time RMS amplitude of the `voice` channel for lip-sync animation. | – | voice RMS amplitude in `[0, 1]` | – |
| `Map<String, AudioChannel.ChannelSnapshot> snapshotAllChannels()` | Captures deterministic playback snapshots for every managed channel (used for M4 rollback and saves). | – | immutable map of channel name to `AudioChannel.ChannelSnapshot` | – |
| `void restoreAllChannels(Map<String, AudioChannel.ChannelSnapshot> snapshots)` | Restores all channel playback states from a previously captured snapshot map. Channels missing from `snapshots` are stopped immediately. | `snapshots`: map of channel name to `AudioChannel.ChannelSnapshot` (must not be `null`) | – | – |
| `void update(double dt)` | Advances all audio channels by `dt` seconds, syncs preference volume changes, and starts queued tracks whenever an idle channel has pending entries. | `dt`: elapsed time step in seconds (`>= 0`) | – | – |
| `AudioDuckingController getDuckingController()` | Returns the `AudioDuckingController` managing automatic voice ducking on music and ambient. | – | `AudioDuckingController` instance | – |
| `AmbientCrossfadeMixer getAmbientCrossfadeMixer()` | Returns the `AmbientCrossfadeMixer` attached to this `AudioEngine`. | – | `AmbientCrossfadeMixer` instance | – |
| `AudioCueRegistry getCueRegistry()` | Returns the attached `AudioCueRegistry` used to resolve cue IDs on `play`. | – | active `AudioCueRegistry` | – |
| `void setCueRegistry(AudioCueRegistry cueRegistry)` | Sets the active `AudioCueRegistry` (defaults to a fresh registry if `null`). | `cueRegistry`: cue registry instance (nullable) | – | – |
| `ClosedCaptionQueue getClosedCaptionQueue()` | Returns the live `ClosedCaptionQueue` updated on audio and voice events. | – | active `ClosedCaptionQueue` | – |
| `void setClosedCaptionQueue(ClosedCaptionQueue closedCaptionQueue)` | Sets the active `ClosedCaptionQueue` (defaults to a fresh queue if `null`). | `closedCaptionQueue`: closed-caption queue instance (nullable) | – | – |
| `VoicePlaybackBookmark getVoiceBookmark()` | Returns the `VoicePlaybackBookmark` history and active playback offset tracker. | – | active `VoicePlaybackBookmark` | – |
| `void setVoiceBookmark(VoicePlaybackBookmark voiceBookmark)` | Sets the active `VoicePlaybackBookmark` (defaults to a fresh instance if `null`). | `voiceBookmark`: voice bookmark tracker (nullable) | – | – |
| `boolean isOpenAlActive()` | Returns whether native OpenAL output is active. | – | `true` if native OpenAL output was successfully initialized and is active | – |
| `boolean isInitialized()` | Returns whether this engine has been initialized. | – | `true` if `init()` has been called | – |
| `boolean isDisposed()` | Returns whether this engine has been disposed. | – | `true` if `dispose()` has been called | – |
| `boolean isHeadless()` | Returns whether headless mode is configured. | – | `true` if configured to run headless without hardware OpenAL | – |
| `Path getProjectRoot()` | Returns the configured project root directory. | – | configured project root directory, or `null` | – |
| `void setProjectRoot(Path projectRoot)` | Updates the project root used to resolve relative audio asset paths and clears the file decode cache. | `projectRoot`: project root directory (nullable) | – | – |
| `void setDecodedCacheBudgetBytes(long bytes)` | Begrenzt den Vorpuffer dekodierter Audiodaten (`#5581`); ältester Eintrag wird zuerst verworfen. | `bytes`: Budget in Bytes, mindestens `1` | – | – |
| `long getDecodedCacheBytes()` | Liefert die Größe der zwischengespeicherten dekodierten Audiodaten. | – | Bytes im Cache | – |
| `PreferencesState getPreferencesState()` | Returns the attached `PreferencesState`. | – | attached `PreferencesState` | – |
| `void setPreferencesState(PreferencesState preferencesState)` | Attaches a `PreferencesState` and synchronizes channel volumes immediately. | `preferencesState`: preferences instance (defaults to fresh instance if `null`) | – | – |
| `LocalizationManager getLocalizationManager()` | Returns the attached `LocalizationManager`. | – | attached `LocalizationManager`, or `null` | – |
| `void setLocalizationManager(LocalizationManager localizationManager)` | Attaches an optional `LocalizationManager` for `tl/<lang>/` localized audio lookup. | `localizationManager`: localization manager (nullable) | – | – |
| `EngineLogger getLogger()` | Returns the structured logger used by this audio engine. | – | structured logger used by this audio engine | – |
| `void dispose()` | Stops all channels, clears caches, and cleanly releases any native OpenAL context and device. | – | – | – |
| `void close()` | Disposes all audio resources; alias for `dispose()`. | – | – | – |
| `void setBusMuted(String bus, boolean muted)` | Schaltet einen Bus stumm (`#1988`), ohne die gespeicherten Pegel zu ändern. | `bus`: Kanalname oder `{@value #BUS_MASTER}`<br>`muted`: stumm | – | – |
| `boolean isBusMuted(String bus)` | Ob ein Bus stummgeschaltet ist. | `bus`: Kanalname oder `{@value #BUS_MASTER}` | Stummschaltung | – |
| `void setSoloBus(String bus)` | Lässt nur einen Bus hörbar (`#1988`); `null` beendet das Solo. | `bus`: Kanalname, `{@value #BUS_MASTER}` oder `null` | – | – |
| `String getSoloBus()` | Bus im Solo. | – | Name oder `null` | – |
| `void setResourceProvider(ResourceProvider resourceProvider)` | Attaches an optional `ResourceProvider` fallback for loading audio streams/effects directly from packed `.vpak` archives when loose files are absent on disk. | `resourceProvider`: resource provider instance (may be `null`) | – | – |
| `void setListenerTransform(float posX, float posY, float posZ, float fwdX, float fwdY, float fwdZ, float upX, float upY, float upZ)` | Synchronizes the 3D OpenAL audio listener pose (world position plus forward and up vectors) with an active 3D camera (`#0283`). | `posX`: listener X position<br>`posY`: listener Y position<br>`posZ`: listener Z position<br>`fwdX`: camera forward X component<br>`fwdY`: camera forward Y component<br>`fwdZ`: camera forward Z component<br>`upX`: camera up X component<br>`upY`: camera up Y component<br>`upZ`: camera up Z component | – | – |
| `float[] getListenerPosition()` | Returns a copy of the active 3D listener world position `[x, y, z]`. | – | listener position copy | – |
| `float[] getListenerForward()` | Returns a copy of the active normalized 3D listener forward vector `[x, y, z]`. | – | listener forward vector copy | – |
| `float[] getListenerUp()` | Returns a copy of the active normalized 3D listener up vector `[x, y, z]`. | – | listener up vector copy | – |
| `float computeSpatialPan(float sourceX, float sourceY, float sourceZ)` | Computes stereo pan in `[-1.0f (left), +1.0f (right)]` for a 3D sound source relative to the current listener position and orientation (`#0283`). | `sourceX`: sound source world X<br>`sourceY`: sound source world Y<br>`sourceZ`: sound source world Z | stereo pan factor clamped to `[-1.0f, 1.0f]` | – |

## `AudioGraphCompiler`

```text
final class AudioGraphCompiler
```

Baut einen modularen DSP-Graphen auf und kompiliert ihn per Kahn-Topologiesortierung in einen allokationsfreien `float[][]`-Ausführungsplan (`CompiledAudioGraph`, `#2022`). Der Compiler selbst darf allokieren (er läuft auf dem Steuer-Thread); nur der erzeugte Plan ist für den Render-Thread bestimmt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioGraphCompiler()` | Erzeugt einen leeren Graphen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int addNode(String name, DspNode node)` | Fügt einen Knoten hinzu. | `name`: eindeutiger Anzeigename<br>`node`: DSP-Knoten | Knotenindex | – |
| `void connect(int from, int to)` | Verbindet den Ausgang von `from` mit dem (summierenden) Eingang von `to`. | `from`: Quellknoten<br>`to`: Zielknoten | – | – |
| `void setOutput(int node)` | Legt den Knoten fest, dessen Ausgabe der Render-Block liefert. | `node`: Ausgabeknoten | – | – |
| `int nodeCount()` | Anzahl bisher registrierter Knoten. | – | Knotenzahl | – |
| `CompiledAudioGraph compile(int blockFrames)` | Kompiliert den Graphen per Kahn-Algorithmus (stabil nach Knotenindex). | `blockFrames`: Blockgröße in Frames | ausführbarer, allokationsfreier Plan | `IllegalStateException`: bei Zyklen oder fehlendem Ausgabeknoten |

## `AudioHandoff`

```text
final class AudioHandoff
```

Wiedergabezustand aller Audiokanäle inklusive Position für die Geräteübergabe (`#5603`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] capture(AudioEngine engine)` | Serialisiert alle Kanäle. | `engine`: Quell-Engine | Bytes | `IOException`: bei Schreibfehlern |
| `static void apply(AudioEngine engine, byte[] state)` | Stellt die Kanäle in der Ziel-Engine wieder her. | `engine`: Ziel-Engine<br>`state`: Ergebnis von `capture(AudioEngine)` | – | `IOException`: bei beschädigten Daten |

## `AudioListenerCameraSync`

```text
final class AudioListenerCameraSync
```

Synchronisiert den Audio-Listener mit der 3D-Kamera und blendet optional einen Boom-Mic-Anker (`#2033`). Die Orientierung wird direkt aus dem Kamera-`Quaternionf` abgeleitet (Forward = `q · (0,0,-1)`, Up = `q · (0,1,0)`) und als `AL_ORIENTATION`-Paar an `AudioEngine#setListenerTransform` übergeben. Da keine Euler-Winkel verwendet werden, kann kein Gimbal-Lock entstehen. Die Hörerposition (Pan-Bezug) ist die Kameraposition; der Distanz-Attenuation-Anker (`attenuationAnchor()`) wird per `blend` linear zwischen Kamera (`0`) und Spielfigur (`1`) gemischt ("Boom-Mic").

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioListenerCameraSync(AudioEngine engine)` | Erzeugt die Synchronisation. | `engine`: Audio-Engine, deren Listener gesteuert wird | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(Vector3fc cameraPosition, Quaternionfc cameraRotation)` | Überträgt die Kamera ohne Boom-Mic (Attenuation-Anker = Kameraposition). | `cameraPosition`: Kameraposition<br>`cameraRotation`: Kamera-Orientierung | – | – |
| `void update(Vector3fc cameraPosition, Quaternionfc cameraRotation, Vector3fc characterPosition, float blend)` | Überträgt die Kamera und blendet den Attenuation-Anker. | `cameraPosition`: Kameraposition (Pan-Bezug)<br>`cameraRotation`: Kamera-Orientierung (wird normalisiert)<br>`characterPosition`: Position der Spielfigur<br>`blend`: Mischung des Attenuation-Ankers, `0` = Kamera, `1` = Spielfigur | – | – |
| `Vector3f forward()` | Zuletzt übertragene Blickrichtung (Einheitsvektor). | – | Forward-Vektor (Kopie) | – |
| `Vector3f up()` | Zuletzt übertragene Oben-Richtung (Einheitsvektor). | – | Up-Vektor (Kopie) | – |
| `Vector3f attenuationAnchor()` | Aktueller Distanz-Attenuation-Anker. | – | Ankerposition (Kopie) | – |
| `double attenuationDistance(Vector3fc sourcePosition)` | Abstand einer Quelle zum Attenuation-Anker. | `sourcePosition`: Quellposition | Abstand in Metern | – |
| `double attenuationGain(Vector3fc sourcePosition, double referenceDist, double rolloff)` | Inverse-Distance-Gain (geklammert) einer Quelle, gemessen am Attenuation-Anker. | `sourcePosition`: Quellposition<br>`referenceDist`: Referenzabstand (`> 0`)<br>`rolloff`: Rolloff-Faktor | linearer Gain in `(0, 1]` | – |

## `AudioOcclusionPipeline`

```text
final class AudioOcclusionPipeline
```

Geometrie-basierte Audio-Okklusions- und Transmissions-Pipeline (`#2026`). Pro Oktavband werden stochastisch (deterministischer Seed) Strahlen vom Hörer zu Punkten auf einer Scheibe um die Quelle geschossen, deren Radius der ersten Fresnel-Zone entspricht (`r = ½·√(λ·d)`). Tiefe Frequenzen erhalten damit breitere Strahlenbündel und „beugen“ um Kanten herum, hohe Frequenzen bleiben auf den Direktpfad beschränkt. Jeder Strahl wird gegen JOML-AABBs (Durchstrahlungsdicke aus Ein-/Austrittsparameter) und Dreiecks-Meshes (Panel-Dicke pro Treffer) geschnitten; die Transmissionsenergie `τ = 10^(-ΣTL/10)` wird über alle Strahlen gemittelt. Ergebnis ist die Dämpfung pro Band `-10·log10(mean τ)`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SPEED_OF_SOUND` | `double` | `343.0` | Schallgeschwindigkeit in m/s. |
| `MAX_ATTENUATION_DB` | `double` | `120.0` | Maximal gemeldete Dämpfung in dB. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioOcclusionPipeline(int raysPerBand, long seed)` | Erzeugt eine Pipeline. | `raysPerBand`: Strahlen pro Oktavband (inklusive Direktstrahl, &ge; 1)<br>`seed`: Seed der stochastischen Abtastung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addBox(Vector3fc min, Vector3fc max, AcousticMaterial material)` | Fügt einen achsenparallelen, quaderförmigen Okkluder (JOML-AABB über Min-/Max-Ecke) hinzu; die Dicke entspricht der durchstrahlten Strecke. | `min`: minimale Ecke<br>`max`: maximale Ecke<br>`material`: Material | – | – |
| `void addMesh(float[] vertices, int[] indices, AcousticMaterial material, double thicknessM)` | Fügt ein Dreiecks-Mesh als dünnes Panel hinzu (jeder Dreieckstreffer zählt mit `thicknessM`). | `vertices`: Vertex-Koordinaten `x, y, z, …`<br>`indices`: Dreiecksindizes (Vielfaches von 3)<br>`material`: Material<br>`thicknessM`: Panel-Dicke in Metern | – | – |
| `AudioOcclusionPipeline.OcclusionResult evaluate(Vector3fc listener, Vector3fc source)` | Berechnet die Okklusion zwischen Hörer und Quelle. | `listener`: Hörerposition<br>`source`: Quellposition | Banddämpfungen | – |

## `AudioOcclusionPipeline.OcclusionResult`

```text
static final record AudioOcclusionPipeline.OcclusionResult
```

Ergebnis einer Okklusionsabfrage.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `attenuationDb` | `double[]` | Dämpfung pro Oktavband in dB (`AcousticMaterial#BAND_CENTERS_HZ`) |
| `directOccluded` | `boolean` | ob der direkte Strahl blockiert ist |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OcclusionResult(double[] attenuationDb, boolean directOccluded)` | Kopiert das Array defensiv. | `attenuationDb`<br>`directOccluded` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double[] attenuationDb()` | Liefert eine Kopie der Banddämpfungen. | – | Dämpfung pro Band in dB | – |
| `double attenuationDbAt(double hz)` | Dämpfung bei einer Frequenz (logarithmisch zwischen Bändern interpoliert). | `hz`: Frequenz in Hz | Dämpfung in dB | – |
| `double gainAt1kHz()` | Lineare Breitband-Verstärkung bei 1 kHz (für einfache Gain-Okklusion). | – | linearer Faktor | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean directOccluded()` | – | – | – | – |

## `AudioOutputSink`

```text
interface AudioOutputSink
```

SPI für das Audio-Ausgabegerät des `AudioRenderThread` (`#2022`). Ein OpenAL-/Gerätebackend implementiert diese Schnittstelle (z. B. über gestreamte Puffer-Queues); `VirtualAudioSink` ist die headless Referenz-Implementierung. `write(float[], int)` wird auf dem Render-Thread aufgerufen und darf nicht allokieren.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void write(float[] block, int frames)` | Übergibt einen fertig gerenderten Mono-Block. | `block`: Blockdaten (nach der Rückkehr wiederverwendet)<br>`frames`: Anzahl gültiger Frames | – | – |

## `AudioRenderThread`

```text
final class AudioRenderThread implements AutoCloseable
```

Dedizierter High-Priority-Audio-Render-Thread für einen `CompiledAudioGraph` (`#2022`). Pro Block werden zuerst alle Parameter-Updates aus dem `SpscParameterRing` übernommen, dann der Plan gerendert und an die `AudioOutputSink` übergeben. Nach `prefillBlocks` Vorlaufblöcken startet die (virtuelle) Gerätewiedergabe; Block `P + k` muss spätestens zum Zeitpunkt `t0 + (P + k) * Blockperiode` fertig sein, sonst zählt ein Buffer-Underrun. Im Modus `paced` wartet der Thread so, dass er genau `P` Blöcke vorausläuft (Echtzeit); im Freewheel-Modus rendert er so schnell wie möglich (Lasttest schneller als Echtzeit). Die GC-Allokationen der Render-Schleife werden thread-lokal über `com.sun.management.ThreadMXBean#getCurrentThreadAllocatedBytes()` gemessen (ab dem ersten Block nach dem Vorlauf).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioRenderThread(CompiledAudioGraph graph, SpscParameterRing ring, AudioOutputSink sink, int sampleRate, int prefillBlocks)` | Erzeugt einen Render-Thread (noch nicht gestartet). | `graph`: kompilierter Graph<br>`ring`: Parameter-Ring (Consumer-Seite)<br>`sink`: Ausgabegerät<br>`sampleRate`: Abtastrate in Hz<br>`prefillBlocks`: Anzahl Vorlaufblöcke vor Wiedergabestart (&ge; 1) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start(long blockLimit, boolean paced)` | Startet den Render-Thread. | `blockLimit`: Anzahl zu rendernder Blöcke nach dem Vorlauf (`<= 0`: bis `close()`)<br>`paced`: `true` für Echtzeit-Taktung, `false` für Freewheel | – | – |
| `AudioRenderThread.RenderStats awaitCompletion(long timeoutMillis)` | Wartet auf das Ende eines begrenzten Laufs. | `timeoutMillis`: maximale Wartezeit | Statistik des Laufs | `InterruptedException`: bei Unterbrechung<br>`IllegalStateException`: bei Timeout oder Fehler im Render-Thread |
| `boolean isRunning()` | Ob der Thread läuft. | – | `true`, solange gerendert wird | – |
| `long periodNanos()` | Blockperiode in Nanosekunden. | – | Periode | – |
| `void close()` | Stoppt den Thread und wartet kurz auf sein Ende. | – | – | – |

## `AudioRenderThread.RenderStats`

```text
static final record AudioRenderThread.RenderStats
```

Ergebnis eines Render-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `blocksRendered` | `long` | gerenderte Blöcke nach dem Vorlauf |
| `underruns` | `long` | Blöcke, die nach ihrer Geräte-Deadline fertig wurden |
| `allocatedBytes` | `long` | auf dem Render-Thread allokierte Bytes (ohne Vorlauf), `-1` wenn die JVM keine Messung unterstützt |
| `maxBlockNanos` | `long` | längste Renderzeit eines Blocks in Nanosekunden |
| `parameterUpdates` | `long` | angewendete Parameter-Updates |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenderStats(long blocksRendered, long underruns, long allocatedBytes, long maxBlockNanos, long parameterUpdates)` | – | `blocksRendered`<br>`underruns`<br>`allocatedBytes`<br>`maxBlockNanos`<br>`parameterUpdates` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long blocksRendered()` | – | – | – | – |
| `long underruns()` | – | – | – | – |
| `long allocatedBytes()` | – | – | – | – |
| `long maxBlockNanos()` | – | – | – | – |
| `long parameterUpdates()` | – | – | – | – |

## `AudioRoomGraph`

```text
final class AudioRoomGraph
```

Portal-basierter Raum- und Schallausbreitungs-Graph (`#2031`). Räume (`AudioRoom`) sind achsenparallele Volumes, Portale (`AudioPortal`, z. B. Türen) verbinden je zwei Räume. Zwischen Quelle, Hörer und den Portalen eines Raums bestehen geradlinige Kanten (Räume gelten als konvex); das Gewicht ist die euklidische Länge. `findPath` sucht per Dijkstra den kürzesten akustischen Ausbreitungspfad und liefert neben der Pfadlänge eine virtuelle Quellposition : Sie liegt in Richtung des letzten Portals vor dem Hörer, im Abstand der gesamten Pfadlänge. Wird diese Position an `AudioEngine.computeSpatialPan` bzw. 3D-Panning gegeben, wandert der Schall zur offenen Tür, statt durch massive Wände zu panen. Geschlossene Portale (`setPortalOpen`) sperren den Pfad.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioRoomGraph()` | Erzeugt einen leeren Graphen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addRoom(AudioRoomGraph.AudioRoom room)` | Registriert einen Raum. | `room`: Raum | – | – |
| `void addPortal(AudioRoomGraph.AudioPortal portal)` | Registriert ein Portal (zunächst offen). | `portal`: Portal | – | `IllegalArgumentException`: wenn ein verbundener Raum unbekannt ist |
| `void setPortalOpen(String portalId, boolean isOpen)` | Öffnet oder schließt ein Portal. | `portalId`: Portalname<br>`isOpen`: `true` = offen | – | – |
| `boolean isPortalOpen(String portalId)` | Zustand eines Portals. | `portalId`: Portalname | `true` wenn offen | – |
| `String roomAt(Vector3fc p)` | Findet den kleinsten Raum, der einen Punkt enthält. | `p`: Punkt | Raum-ID oder `null` | – |
| `AudioRoomGraph.PropagationPath findPath(Vector3fc source, Vector3fc listener)` | Sucht den kürzesten akustischen Ausbreitungspfad per Dijkstra. | `source`: Quellposition<br>`listener`: Hörerposition | Pfad; nicht erreichbar, wenn ein Punkt in keinem Raum liegt oder alle Verbindungen geschlossen sind | – |

## `AudioRoomGraph.AudioPortal`

```text
static final record AudioRoomGraph.AudioPortal
```

Portal (Tür, Durchgang) zwischen zwei Räumen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Portalname |
| `roomA` | `String` | erster Raum |
| `roomB` | `String` | zweiter Raum |
| `position` | `Vector3fc` | Mittelpunkt der Öffnung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioPortal(String id, String roomA, String roomB, Vector3fc position)` | Validiert und kopiert die Position. | `id`<br>`roomA`<br>`roomB`<br>`position` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String roomA()` | – | – | – | – |
| `String roomB()` | – | – | – | – |
| `Vector3fc position()` | – | – | – | – |

## `AudioRoomGraph.AudioRoom`

```text
static final record AudioRoomGraph.AudioRoom
```

Raum-Volume.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Raumname |
| `min` | `Vector3fc` | Minimalecke |
| `max` | `Vector3fc` | Maximalecke |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioRoom(String id, Vector3fc min, Vector3fc max)` | Validiert und kopiert die Ecken. | `id`<br>`min`<br>`max` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean contains(Vector3fc p)` | Prüft, ob ein Punkt im Raum liegt (Ränder inklusive). | `p`: Punkt | `true` wenn enthalten | – |
| `double volume()` | Volumen des Raums. | – | Kubikmeter | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `Vector3fc min()` | – | – | – | – |
| `Vector3fc max()` | – | – | – | – |

## `AudioRoomGraph.PropagationPath`

```text
static final record AudioRoomGraph.PropagationPath
```

Ergebnis einer Pfadsuche.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `reachable` | `boolean` | ob ein offener Pfad existiert |
| `length` | `double` | Pfadlänge in Metern (`Infinity` wenn nicht erreichbar) |
| `waypoints` | `List<Vector3fc>` | Quelle, durchlaufene Portale, Hörer (leer wenn nicht erreichbar) |
| `portalIds` | `List<String>` | durchlaufene Portale in Reihenfolge Quelle → Hörer |
| `virtualSourcePosition` | `Vector3fc` | Position, aus der der Hörer den Schall wahrzunehmen hat (bei nicht erreichbar: die echte Quellposition) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PropagationPath(boolean reachable, double length, List<Vector3fc> waypoints, List<String> portalIds, Vector3fc virtualSourcePosition)` | – | `reachable`<br>`length`<br>`waypoints`<br>`portalIds`<br>`virtualSourcePosition` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean reachable()` | – | – | – | – |
| `double length()` | – | – | – | – |
| `List<Vector3fc> waypoints()` | – | – | – | – |
| `List<String> portalIds()` | – | – | – | – |
| `Vector3fc virtualSourcePosition()` | – | – | – | – |

## `AudioRuntimeServices`

```text
final class AudioRuntimeServices
```

Runtime audio infrastructure services completing Wave P2-6 Chapter 6 goals (`#0433`–`#0510`): OpenAL error translation &amp; lifecycle auditing, priority-stealing source pool, localized voice fallback, 2D/3D spatial panning &amp; HRTF gating, adaptive stems, beat sync, sparse ambient scheduler, heartbeat pulse, reverb zones, multi-track overlapping dialogue, SFX cooldown guard, bleep cache, \`.vtt\`/\`.lrc\`/cue-sheet exporters, and a deterministic thread-safe headless audio controller.

## `AudioRuntimeServices.AdaptiveStemMixer`

```text
static final class AudioRuntimeServices.AdaptiveStemMixer
```

Multi-layer adaptive score stem blender keeping all tracks phase-synchronized within `< 1 ms` drift while fading stem weights dynamically (`#0451`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AdaptiveStemMixer()` | Creates a synchronous multi-layer stem mixer. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setStemTargetGain(String stemName, float targetGain)` | Sets target gain for a music stem (e.g., `"calm"`, `"tension"`). | `stemName`: stem identifier<br>`targetGain`: normalized gain in `[0, 1]` | – | – |
| `void update(double dt, float fadeSpeedPerSec)` | Advances all stems synchronously so inter-stem phase skew remains `0 ms`. | `dt`: delta seconds<br>`fadeSpeedPerSec`: linear blend speed per second | – | – |
| `float getStemGain(String stemName)` | Returns current smoothed gain of `stemName`. | `stemName`: stem identifier | current gain in `[0, 1]` | – |
| `double getSynchronizedPositionSeconds()` | Returns shared synchronized clock position for all active stems. | – | synchronized clock in seconds | – |

## `AudioRuntimeServices.AmbientRandomScheduler`

```text
static final class AudioRuntimeServices.AmbientRandomScheduler
```

Randomized sparse ambient cue scheduler enforcing configurable min/max cooldown windows (`#0475`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AmbientRandomScheduler(double minIntervalSec, double maxIntervalSec, long seed)` | Creates a deterministic or random ambient scheduler. | `minIntervalSec`: minimum silence interval between triggers in seconds<br>`maxIntervalSec`: maximum silence interval in seconds<br>`seed`: PRNG seed | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean update(double dt)` | Advances scheduler clock and returns `true` once when a sparse cue should trigger. | `dt`: delta seconds | `true` if triggered | – |
| `double getMinIntervalSec()` | Returns minimum enforced cooldown between triggers. | – | minimum interval in seconds | – |

## `AudioRuntimeServices.BeatSyncClock`

```text
static final class AudioRuntimeServices.BeatSyncClock
```

Exact BPM + offset beat clock emitting `on_beat` triggers with sub-millisecond drift accumulator precision (`#0463`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BeatSyncClock(double bpm, double offsetSeconds)` | Creates a beat clock. | `bpm`: beats per minute (`> 0`)<br>`offsetSeconds`: initial beat offset in seconds | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<Integer> advanceTo(double songPositionSeconds)` | Computes beat indices triggered by advancing music playback to `songPositionSeconds`. | `songPositionSeconds`: current music track position in seconds | list of 1-based beat numbers triggered since last update | – |
| `double expectedBeatTimestamp(int beatIndex)` | Returns theoretical beat timestamp for 1-based `beatIndex` to verify drift. | `beatIndex`: 1-based beat index | exact timestamp in seconds | – |

## `AudioRuntimeServices.BleepSynthesisCache`

```text
static final class AudioRuntimeServices.BleepSynthesisCache
```

In-memory synthesis cache for recurring character typewriter voice bleeps achieving `> 99%` cache hit rates across long scenes (`#0435`, `#0495`, `#0504`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BleepSynthesisCache()` | Creates an in-memory voice bleep synthesis cache. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AudioDecoder.DecodedAudio getOrSynthesize(double baseFreqHz, double durationS, int sampleRate)` | Returns cached bleep buffer for `baseFreqHz` (generating once on cache miss). | `baseFreqHz`: character bleep pitch in Hz<br>`durationS`: bleep duration in seconds<br>`sampleRate`: sample rate in Hz | synthesized or cached `AudioDecoder.DecodedAudio` | – |
| `double getHitRate()` | Returns cumulative cache hit ratio in `[0, 1]`. | – | hit ratio | – |

## `AudioRuntimeServices.HeadlessAudioController`

```text
static final class AudioRuntimeServices.HeadlessAudioController
```

Thread-safe headless audio runtime controller coordinating focus-loss muting, `Ctrl+M` global mute toggle, video cutscene music ducking, modal pause/resume sample position, `noduck`/TTS ducking, skip-mode voice cutoff, 250-ms slider test debounce, one-shot buffer eviction, rollback same-track protection, `{w_audio=t}` sync checks, single-fire `on_audio_end`, and `time_scale` pitch clamping (`#0441`–`#0508`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HeadlessAudioController()` | Creates a thread-safe headless audio controller. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(double dt, boolean muteOnFocusLoss)` | Updates simulated clock and window-focus fade gain (`0.3 s` restore, `#0441`). | `dt`: delta seconds<br>`muteOnFocusLoss`: preference toggle | – | – |
| `void setWindowFocused(boolean focused)` | Sets window focus state (`#0441`). | `focused`: `true` when window is focused | – | – |
| `float getEffectiveMasterGain()` | Returns effective master output gain factoring `Ctrl+M` mute and focus fade. | – | effective master gain `[0, 1]` | – |
| `boolean toggleCtrlMMute()` | Toggles global mute (`Ctrl+M`), restoring exact prior master volume on unmute (`#0498`). | – | new global mute state | – |
| `void setMasterVolume(float masterVolume)` | Configures active master volume before mute/focus adjustments. | `masterVolume`: volume in `[0, 1]` | – | – |
| `boolean playMusicWithRollbackGuard(String trackPath)` | Plays music safely, skipping restart on identical track during rollback (`#0508`). | `trackPath`: audio asset path | `true` if playback restarted, `false` if already playing identically | – |
| `void triggerVoice(String voicePath, boolean noDuck)` | Records a voice playback trigger, honoring `noduck` exception (`#0469`, `#0506`). | `voicePath`: audio asset path<br>`noDuck`: `true` to suppress background music ducking | – | – |
| `void onVoiceFinished(String voicePath)` | Frees finished one-shot voice buffer immediately upon completion (`#0465`). | `voicePath`: completed voice asset path | – | – |
| `int getActiveOneShotBufferCount()` | Returns count of active retained one-shot voice buffers (`#0465`). | – | active one-shot buffer count | – |
| `boolean isAudioCueTimestampReached(double playbackSec, double waitTargetS)` | Advances active voice playback clock and evaluates `{w_audio=targetSec}` wait gate (`#0497`). | `playbackSec`: active playback timestamp<br>`waitTargetS`: tag wait timestamp | `true` when reached | – |
| `boolean tryTriggerSliderTestTone(double nowSec)` | Fires slider preview chime with 250-ms debounce to prevent slider drag spam (`#0464`). | `nowSec`: current clock seconds | `true` if preview tone fired | – |
| `void setVideoCutsceneActive(boolean videoWithAudioPlaying)` | Pauses or resumes BGM cleanly while a video cutscene with native audio plays (`#0485`). | `videoWithAudioPlaying`: `true` during video cutscene | – | – |
| `boolean isPausedForVideoCutscene()` | Returns whether BGM is ducked/paused for video cutscene. | – | `true` if video audio owns output | – |
| `double setModalAudioPaused(boolean paused, double samplePosSec)` | Saves or restores exact playback sample timestamp when pausing/resuming modals (`#0471`). | `paused`: `true` when modal pauses audio<br>`samplePosSec`: sample position to save on pause | restored position on resume | – |
| `boolean isModalAudioPaused()` | Returns whether modal audio pause is active. | – | `true` if paused for modal | – |
| `float applyTimeScalePitch(double timeScale)` | Applies `time_scale` pitch modulation clamped strictly to OpenAL-safe `[0.5, 2.0]` (`#0460`). | `timeScale`: engine time scale multiplier | clamped OpenAL pitch multiplier | – |
| `void setAudioBufferFrames(int frames)` | Configures OpenAL streaming frame buffer size (`1024..4096`, `#0482`). | `frames`: frame size | – | – |
| `int getAudioBufferFrames()` | Returns configured buffer frame count. | – | frame count | – |
| `void onSkipStateChanged(boolean skipActive)` | Handles Skip-mode fast-forward by silencing active voice and bleeps (`#0480`). | `skipActive`: `true` when fast-forwarding | – | – |
| `static double pickRandomLoopPhase(double trackDurationSeconds, long seed)` | Computes a random phase offset in `[0, trackDuration)` for ambient loops (`#0488`). | `trackDurationSeconds`: ambient track duration<br>`seed`: deterministic seed | random offset in `[0, trackDuration)` | – |
| `List<AudioRuntimeServices.RecordedAudioEvent> getRecordedEvents()` | Returns thread-safe snapshot of recorded audio events (`#0455`). | – | immutable list of recorded events | – |
| `List<String> getAudioEndListenersFired()` | Returns list of fired `on_audio_end` channel notifications (`#0481`). | – | fired end-event labels | – |

## `AudioRuntimeServices.HeartbeatPulseController`

```text
static final class AudioRuntimeServices.HeartbeatPulseController
```

Maps normalized game stress/fear state `[0, 1]` to safe heartbeat BPM in `[60, 140]` (`#0489`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double computeBpm(double stressLevel)` | Computes clamped heartbeat BPM in `[60, 140]`. | `stressLevel`: normalized stress `[0, 1]` | safe BPM | – |

## `AudioRuntimeServices.LocalizedVoiceResolver`

```text
static final class AudioRuntimeServices.LocalizedVoiceResolver
```

Resolves localized dialogue voice paths under `assets/audio/voice/<lang>/...` with graceful fallback to the base language path when absent (`#0437`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String resolveVoicePath(Path projectRoot, String baseAsset, LocalizationManager localization)` | Resolves voice asset path against active language in `localization` if present on disk. | `projectRoot`: project root directory (nullable)<br>`baseAsset`: canonical voice asset path<br>`localization`: active localization manager (nullable) | localized path if present, otherwise `baseAsset` | – |

## `AudioRuntimeServices.LyricLine`

```text
static final record AudioRuntimeServices.LyricLine
```

Timed lyric line parsed from `.lrc` files (`#0509`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `timestampSeconds` | `double` | lyric display start timestamp in seconds |
| `text` | `String` | lyric line text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LyricLine(double timestampSeconds, String text)` | – | `timestampSeconds`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double timestampSeconds()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `AudioRuntimeServices.MultiTrackVoiceManager`

```text
static final class AudioRuntimeServices.MultiTrackVoiceManager
```

Manages multiple concurrent dialogue voice slots with independent pan and lip-sync (`#0476`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MultiTrackVoiceManager()` | Creates a multi-track dialogue voice manager. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AudioRuntimeServices.VoiceSlot startVoice(String speakerId, String assetPath, float speakerStageX, float logicalWidth)` | Starts or replaces a concurrent voice slot for `speakerId`. | `speakerId`: speaker identifier<br>`assetPath`: voice audio asset path<br>`speakerStageX`: speaker X coordinate on stage<br>`logicalWidth`: logical stage width | created `VoiceSlot` | – |
| `Map<String, AudioRuntimeServices.VoiceSlot> getActiveSlots()` | Returns active voice slots keyed by speaker ID. | – | immutable map of active slots | – |
| `void stopVoice(String speakerId)` | Stops and removes a speaker's concurrent voice slot. | `speakerId`: speaker identifier | – | – |

## `AudioRuntimeServices.MusicTrackMetadata`

```text
static final record AudioRuntimeServices.MusicTrackMetadata
```

Metadata descriptor for music room tracks (`#0461`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `title` | `String` | display track title |
| `composer` | `String` | composer or artist credit |
| `license` | `String` | SPDX/license note |
| `bpm` | `int` | tempo in beats per minute |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MusicTrackMetadata(String title, String composer, String license, int bpm)` | – | `title`<br>`composer`<br>`license`<br>`bpm` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String title()` | – | – | – | – |
| `String composer()` | – | – | – | – |
| `String license()` | – | – | – | – |
| `int bpm()` | – | – | – | – |

## `AudioRuntimeServices.OpenAlErrorTranslator`

```text
static final class AudioRuntimeServices.OpenAlErrorTranslator
```

Translates OpenAL error codes into diagnostic messages, validates macOS-safe teardown order, and audits native buffer allocation balance (`#0479`, `#0491`, `#0510`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OpenAlErrorTranslator()` | Creates a new OpenAL error and buffer-balance auditor. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String formatError(int alErrorCode, String apiCall)` | Translates a numeric OpenAL error code into human-readable diagnostics. | `alErrorCode`: OpenAL error constant (e.g., `0xA001..0xA005`)<br>`apiCall`: calling OpenAL function name | formatted diagnostic text | – |
| `static boolean isSafeTeardownSequence(List<AudioRuntimeServices.TeardownStep> sequence)` | Validates strict macOS-safe teardown ordering (`SOURCES -> BUFFERS -> CONTEXT -> DEVICE`). | `sequence`: observed shutdown stages | `true` when teardown sequence matches canonical safe order | – |
| `void recordGenBuffer()` | Records buffer generation (`alGenBuffers`). | – | – | – |
| `void recordDeleteBuffer()` | Records buffer deletion (`alDeleteBuffers`). | – | – | – |
| `int getBufferBalance()` | Returns current net OpenAL buffer balance (`0` indicates zero native buffer leaks). | – | net unfreed buffer count | – |

## `AudioRuntimeServices.PooledSource`

```text
static final record AudioRuntimeServices.PooledSource
```

Active pooled hardware voice allocation descriptor.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sourceId` | `int` | hardware/logical source ID |
| `channel` | `String` | target mixer channel |
| `priority` | `AudioRuntimeServices.SourcePriority` | eviction priority tier |
| `sequence` | `long` | monotonic allocation sequence |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PooledSource(int sourceId, String channel, AudioRuntimeServices.SourcePriority priority, long sequence)` | – | `sourceId`<br>`channel`<br>`priority`<br>`sequence` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int sourceId()` | – | – | – | – |
| `String channel()` | – | – | – | – |
| `AudioRuntimeServices.SourcePriority priority()` | – | – | – | – |
| `long sequence()` | – | – | – | – |

## `AudioRuntimeServices.RecordedAudioEvent`

```text
static final record AudioRuntimeServices.RecordedAudioEvent
```

Recorded audio trigger event for deterministic headless CI tests (`#0455`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `timestampSec` | `double` | clock timestamp in seconds |
| `action` | `String` | audio command type |
| `channel` | `String` | mixer channel name |
| `assetPath` | `String` | triggered asset path |
| `ducked` | `boolean` | whether background music ducking was active |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RecordedAudioEvent(double timestampSec, String action, String channel, String assetPath, boolean ducked)` | – | `timestampSec`<br>`action`<br>`channel`<br>`assetPath`<br>`ducked` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double timestampSec()` | – | – | – | – |
| `String action()` | – | – | – | – |
| `String channel()` | – | – | – | – |
| `String assetPath()` | – | – | – | – |
| `boolean ducked()` | – | – | – | – |

## `AudioRuntimeServices.ReverbPreset`

```text
static final enum AudioRuntimeServices.ReverbPreset
```

Acoustic reverb preset supporting OpenAL EFX or smooth no-op fallback (`#0433`, `#0457`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Dry no-reverb acoustics. |
| `CAVE` | Damp deep cavern tail. |
| `UNDERWATER` | Submersed muffled underwater acoustics. |
| `FLASHBACK` | Dreamy long flashback wash. |
| `CATHEDRAL` | Large stone cathedral hall reverb. |
| `FOREST` | Subtle outdoor woodland reflections. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AudioRuntimeServices.ReverbPreset[] values()` | – | – | – | – |
| `static AudioRuntimeServices.ReverbPreset valueOf(String name)` | – | `name` | – | – |

## `AudioRuntimeServices.ReverbZoneController`

```text
static final class AudioRuntimeServices.ReverbZoneController
```

Manages scene/zone EFX reverb blending with hardware extension gating (`#0433`, `#0457`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReverbZoneController(boolean efxSupported)` | Creates a reverb zone controller. | `efxSupported`: whether OpenAL `ALC_EXT_EFX` is available | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void enterZone(AudioRuntimeServices.ReverbPreset preset, float wetMix)` | Enters or leaves an acoustic reverb zone. | `preset`: scene acoustic preset<br>`wetMix`: target wet mix `[0, 1]` | – | – |
| `void update(double dt)` | Smoothly blends current reverb wet mix toward zone target. | `dt`: delta seconds | – | – |
| `AudioRuntimeServices.ReverbPreset getActivePreset()` | Returns active acoustic preset. | – | active `ReverbPreset` | – |
| `float getWetMix()` | Returns effective smoothed wet reverb mix (`0` when EFX unsupported). | – | wet mix in `[0, 1]` | – |

## `AudioRuntimeServices.SfxCooldownGuard`

```text
static final class AudioRuntimeServices.SfxCooldownGuard
```

Comb-filtering guard suppressing duplicate identical SFX triggers inside a `30 ms` window (`#0486`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `COOLDOWN_SECONDS` | `double` | `0.03` | Default duplicate SFX suppression window in milliseconds. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SfxCooldownGuard()` | Creates a 30-ms duplicate SFX cooldown guard. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean tryAcquirePlay(String sfxPath, double nowSeconds)` | Checks whether `sfxPath` may play at `nowSeconds` and records timestamp when allowed. | `sfxPath`: sound asset path<br>`nowSeconds`: current engine clock seconds | `true` if allowed, `false` if suppressed within cooldown window | – |

## `AudioRuntimeServices.SourcePoolManager`

```text
static final class AudioRuntimeServices.SourcePoolManager
```

Bounded OpenAL source pool with priority-based voice stealing (`#0438`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SourcePoolManager(int maxSources)` | Creates a source pool bounded to `maxSources`. | `maxSources`: hardware voice pool capacity (e.g., `32` or `64`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AudioRuntimeServices.PooledSource acquire(String channel, AudioRuntimeServices.SourcePriority priority)` | Allocates a hardware source, stealing the oldest lowest-priority source when full. | `channel`: logical channel name<br>`priority`: allocation priority | allocated `PooledSource`, or `null` if all active sources outrank it | – |
| `List<AudioRuntimeServices.PooledSource> getActiveSources()` | Returns immutable list of active pooled sources. | – | active source allocations | – |

## `AudioRuntimeServices.SourcePriority`

```text
static final enum AudioRuntimeServices.SourcePriority
```

Source pooling priority tier preventing transient SFX bursts from cutting BGM or voice (`#0438`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SFX` | Low-priority sound effect eligible for eviction. |
| `AMBIENT` | Background ambience channel. |
| `BGM` | Primary background music stream (protected). |
| `VOICE` | Spoken dialogue voice track (highest protection). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AudioRuntimeServices.SourcePriority[] values()` | – | – | – | – |
| `static AudioRuntimeServices.SourcePriority valueOf(String name)` | – | `name` | – | – |
| `int getRank()` | Returns priority rank. | – | numeric priority rank | – |

## `AudioRuntimeServices.SpatialVoicePanner`

```text
static final class AudioRuntimeServices.SpatialVoicePanner
```

Computes stereo 2D panning from stage speaker position and gates binaural HRTF activation behind explicit driver extension availability (`#0434`, `#0478`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpatialVoicePanner()` | Creates a spatial voice panner with HRTF disabled by default. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float computeStagePan(float speakerStageX, float logicalWidth)` | Maps logical sprite X coordinate `[0..logicalWidth]` into clamped stereo pan `[-0.35, +0.35]` around screen center. | `speakerStageX`: sprite X center in logical pixels<br>`logicalWidth`: stage logical width | stereo pan in `[-0.35, +0.35]` | – |
| `void configureHrtf(boolean requested, boolean extensionAvailable)` | Updates requested HRTF toggle and hardware `ALC_SOFT_HRTF` capability flag. | `requested`: user/scene HRTF toggle<br>`extensionAvailable`: whether driver supports `ALC_SOFT_HRTF` | – | – |
| `boolean isHrtfActive()` | Returns whether HRTF spatialization is actually active (requires both request and hardware support). | – | `true` when safely active | – |

## `AudioRuntimeServices.SubtitleAndLyricExporter`

```text
static final class AudioRuntimeServices.SubtitleAndLyricExporter
```

Exporters and parsers for WebVTT/SRT subtitles, `.lrc` ending lyrics, voice actor cue sheets, and missing-voice coverage audits (`#0466`, `#0483`, `#0484`, `#0509`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String exportWebVtt(List<AudioRuntimeServices.TimedSubtitle> cues)` | Formats a standards-compliant WebVTT (`.vtt`) subtitle document (`#0466`). | `cues`: ordered timed subtitle cues | WebVTT text content | – |
| `static String exportSrt(List<AudioRuntimeServices.TimedSubtitle> cues)` | Formats a SubRip (`.srt`) subtitle document (`#0466`). | `cues`: ordered timed subtitle cues | SRT text content | – |
| `static List<AudioRuntimeServices.LyricLine> parseLrc(String lrcContent)` | Parses an `.lrc` lyric file and resolves active line by playback timestamp (`#0509`). | `lrcContent`: raw `.lrc` text | sorted list of `LyricLine` entries | – |
| `static String findActiveLyric(List<AudioRuntimeServices.LyricLine> lines, double playbackSeconds)` | Finds the lyric text active at `playbackSeconds`. | `lines`: parsed `LyricLine` list<br>`playbackSeconds`: active track timestamp in seconds | active lyric text or empty string | – |
| `static String exportVoiceCueSheetMarkdown(List<AudioRuntimeServices.VoiceCueEntry> entries)` | Exports a Markdown voice-actor cue sheet matching expected `assets/audio/voice/` paths (`#0483`). | `entries`: voice cue entries | Markdown cue sheet table | – |
| `static double computeVoiceCoveragePercent(Path projectRoot, List<AudioRuntimeServices.VoiceCueEntry> entries)` | Computes percentage `[0..100]` of voice cues whose WAV/OGG files already exist on disk (`#0484`). | `projectRoot`: project directory<br>`entries`: voice cue list | voice recording coverage percent | – |

## `AudioRuntimeServices.TeardownStep`

```text
static final enum AudioRuntimeServices.TeardownStep
```

OpenAL context/source/buffer shutdown stage order (`#0491`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SOURCES` | Stop and delete active OpenAL sources first. |
| `BUFFERS` | Delete OpenAL buffers once detached from sources. |
| `CONTEXT` | Clear current context and destroy ALC context. |
| `DEVICE` | Close physical ALC device last. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AudioRuntimeServices.TeardownStep[] values()` | – | – | – | – |
| `static AudioRuntimeServices.TeardownStep valueOf(String name)` | – | `name` | – | – |

## `AudioRuntimeServices.TimedSubtitle`

```text
static final record AudioRuntimeServices.TimedSubtitle
```

Timed dialogue subtitle segment for `.vtt`/`.srt` export (`#0466`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startSeconds` | `double` | subtitle start timestamp in seconds |
| `endSeconds` | `double` | subtitle end timestamp in seconds |
| `speaker` | `String` | optional speaker name |
| `text` | `String` | clean subtitle dialogue text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TimedSubtitle(double startSeconds, double endSeconds, String speaker, String text)` | – | `startSeconds`<br>`endSeconds`<br>`speaker`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double startSeconds()` | – | – | – | – |
| `double endSeconds()` | – | – | – | – |
| `String speaker()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `AudioRuntimeServices.VoiceCueEntry`

```text
static final record AudioRuntimeServices.VoiceCueEntry
```

Voice-actor script cue entry for CSV/Markdown sheets (`#0483`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `speaker` | `String` | speaking character name |
| `lineId` | `String` | unique dialogue line identifier |
| `text` | `String` | spoken dialogue text |
| `expectedAssetPath` | `String` | expected relative audio path |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VoiceCueEntry(String speaker, String lineId, String text, String expectedAssetPath)` | – | `speaker`<br>`lineId`<br>`text`<br>`expectedAssetPath` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String speaker()` | – | – | – | – |
| `String lineId()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `String expectedAssetPath()` | – | – | – | – |

## `AudioRuntimeServices.VoiceSlot`

```text
static final record AudioRuntimeServices.VoiceSlot
```

Active multi-track dialogue slot supporting simultaneous overlapping character voices (`#0476`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `speakerId` | `String` | speaker identifier |
| `assetPath` | `String` | audio path |
| `stereoPan` | `float` | stereo pan in `[-1, 1]` |
| `analyzer` | `LipSyncAnalyzer` | per-speaker lip-sync envelope analyzer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VoiceSlot(String speakerId, String assetPath, float stereoPan, LipSyncAnalyzer analyzer)` | – | `speakerId`<br>`assetPath`<br>`stereoPan`<br>`analyzer` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String speakerId()` | – | – | – | – |
| `String assetPath()` | – | – | – | – |
| `float stereoPan()` | – | – | – | – |
| `LipSyncAnalyzer analyzer()` | – | – | – | – |

## `BeatGridImporter`

```text
final class BeatGridImporter
```

Beat-Grid- und Cue-Marker-Importer aus Produktionsdateien (`#2051`): Standard-MIDI-Dateien (Tempo-Meta `0x51`, Taktart-Meta `0x58`, Marker/Cue-Text `0x06`/`0x07`), WAV-`cue`-Chunks mit `LIST/adtl` (`labl`, `ltxt`-Regionen) und Reaper-Projekte (`.RPP`: `TEMPO`, `TEMPOENVEX`-Punkte, `MARKER`-Zeilen inklusive Regionen). Das Ergebnis `BeatGrid` lässt sich als JSON serialisieren (`BeatGrid#toJson()`) und in eine `MusicTransitionScheduler.MusicSegment` überführen (`BeatGrid#toMusicSegment(String)`). Bei MIDI wird Tick→Frame mit exakter Ganzzahl-Rationalrechnung (Rundung halb nach oben) bestimmt, WAV-Cues liefern die Frames unverändert aus `dwSampleOffset`; beides ist daher sample-genau. Ein Schlag entspricht dem Nenner der Taktart (`4/denominator` Viertel); Tempi sind Viertelnoten pro Minute. Reaper-Tempohüllkurven mit linearen Rampen werden als Stufen behandelt (Hinweis in `BeatGrid#warnings()`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BeatGridImporter.BeatGrid fromMidi(byte[] smf, int sampleRate)` | Importiert Tempo, Taktart und Marker aus einer Standard-MIDI-Datei (Typ 0/1, PPQ-Division). | `smf`: Dateiinhalt<br>`sampleRate`: Abtastrate, auf die das Raster berechnet wird | Raster mit Beats, Tempo-/Taktartwechseln und Markern | `IOException`: bei ungültigen oder nicht unterstützten Dateien |
| `static BeatGridImporter.BeatGrid fromWav(byte[] wav)` | Importiert `cue`-Punkte, `labl`-Namen und `ltxt`-Regionen aus einer WAV-Datei. | `wav`: Dateiinhalt (RIFF/WAVE) | Raster ohne Beats, mit Markern und Regionen in Frames (`dwSampleOffset`) | `IOException`: bei ungültiger Datei |
| `static BeatGridImporter.BeatGrid fromReaper(String rpp, int sampleRate, double lengthSeconds)` | Importiert Tempo, Taktart, Marker und Regionen aus einem Reaper-Projekt (`.RPP`). | `rpp`: Projekttext<br>`sampleRate`: Abtastrate des Rasters<br>`lengthSeconds`: Länge, bis zu der Schläge erzeugt werden | Raster | `IOException`: bei ungültigem Projekt |

## `BeatGridImporter.Beat`

```text
static final record BeatGridImporter.Beat
```

Ein Schlag des Rasters.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `index` | `long` | globaler Schlagindex (0-basiert) |
| `bar` | `long` | Taktindex (0-basiert) |
| `beatInBar` | `int` | Schlag im Takt (0-basiert) |
| `frame` | `long` | Sample-Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Beat(long index, long bar, int beatInBar, long frame)` | – | `index`<br>`bar`<br>`beatInBar`<br>`frame` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long index()` | – | – | – | – |
| `long bar()` | – | – | – | – |
| `int beatInBar()` | – | – | – | – |
| `long frame()` | – | – | – | – |

## `BeatGridImporter.BeatGrid`

```text
static final record BeatGridImporter.BeatGrid
```

Importiertes Raster samt Cues.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sampleRate` | `int` | Abtastrate in Hz |
| `tempos` | `List<BeatGridImporter.TempoPoint>` | Tempowechsel |
| `signatures` | `List<BeatGridImporter.SignaturePoint>` | Taktartwechsel |
| `beats` | `List<BeatGridImporter.Beat>` | Schläge |
| `markers` | `List<BeatGridImporter.Marker>` | benannte Marker |
| `regions` | `List<BeatGridImporter.Region>` | benannte Regionen |
| `warnings` | `List<String>` | Hinweise zu Näherungen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BeatGrid(int sampleRate, List<BeatGridImporter.TempoPoint> tempos, List<BeatGridImporter.SignaturePoint> signatures, List<BeatGridImporter.Beat> beats, List<BeatGridImporter.Marker> markers, List<BeatGridImporter.Region> regions, List<String> warnings)` | Kopiert die Listen. | `sampleRate`<br>`tempos`<br>`signatures`<br>`beats`<br>`markers`<br>`regions`<br>`warnings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toJson()` | Serialisiert das Raster als JSON. | – | JSON-Text | – |
| `BeatGridImporter.BeatGrid withCues(BeatGridImporter.BeatGrid cues)` | Übernimmt Marker und Regionen einer anderen Quelle (z. B. WAV-Cues) in dieses Raster. | `cues`: Raster mit Markern/Regionen | Raster mit zusammengeführten Cues | `IllegalArgumentException`: bei abweichender Abtastrate |
| `MusicTransitionScheduler.MusicSegment toMusicSegment(String id)` | Überführt das Raster in `MusicSegment`-Metadaten: Takt- und Tempo-Segmente als `TempoMap`, Marker als `markerFrames`, Regionen als Ausstiegsfenster. Tempowechsel mitten im Takt lassen sich in der taktweisen `TempoMap` nicht abbilden; sie gelten ab dem nächsten Takt (Warnung). | `id`: Segmentname | Segment mit Raster-Ursprung bei Frame 0 | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int sampleRate()` | – | – | – | – |
| `List<BeatGridImporter.TempoPoint> tempos()` | – | – | – | – |
| `List<BeatGridImporter.SignaturePoint> signatures()` | – | – | – | – |
| `List<BeatGridImporter.Beat> beats()` | – | – | – | – |
| `List<BeatGridImporter.Marker> markers()` | – | – | – | – |
| `List<BeatGridImporter.Region> regions()` | – | – | – | – |
| `List<String> warnings()` | – | – | – | – |

## `BeatGridImporter.Marker`

```text
static final record BeatGridImporter.Marker
```

Benannter Marker (Cue).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `frame` | `long` | Sample-Position |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Marker(String name, long frame)` | – | `name`<br>`frame` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `long frame()` | – | – | – | – |

## `BeatGridImporter.Region`

```text
static final record BeatGridImporter.Region
```

Benannte Region.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `startFrame` | `long` | erster Frame |
| `endFrame` | `long` | letzter Frame (exklusiv) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Region(String name, long startFrame, long endFrame)` | – | `name`<br>`startFrame`<br>`endFrame` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `long startFrame()` | – | – | – | – |
| `long endFrame()` | – | – | – | – |

## `BeatGridImporter.SignaturePoint`

```text
static final record BeatGridImporter.SignaturePoint
```

Taktart ab einer Position.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `frame` | `long` | Sample-Position |
| `numerator` | `int` | Zähler |
| `denominator` | `int` | Nenner |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SignaturePoint(long frame, int numerator, int denominator)` | – | `frame`<br>`numerator`<br>`denominator` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long frame()` | – | – | – | – |
| `int numerator()` | – | – | – | – |
| `int denominator()` | – | – | – | – |

## `BeatGridImporter.TempoPoint`

```text
static final record BeatGridImporter.TempoPoint
```

Tempo ab einer Position.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `frame` | `long` | Sample-Position |
| `bpm` | `double` | Viertelnoten pro Minute |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TempoPoint(long frame, double bpm)` | – | `frame`<br>`bpm` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long frame()` | – | – | – | – |
| `double bpm()` | – | – | – | – |

## `BinauralRenderer`

```text
final class BinauralRenderer
```

Binaurales Rendering einer bewegten Mono-Quelle durch Faltung mit interpolierten HRIRs (`#2050`). Je Block wird die Richtung per `SofaHrirProfile#hrir(double, double)` aufgelöst; ändert sie sich, wird linear zwischen der Faltung mit der alten und der neuen Impulsantwort über den Block übergeblendet (kein Knacksen bei kreisenden Quellen). Der Faltungszustand reicht über Blockgrenzen. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BinauralRenderer(SofaHrirProfile profile)` | Erzeugt einen Renderer. | `profile`: HRTF-Profil | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] sphericalFromListenerSpace(double x, double y, double z)` | Wandelt einen Vektor im Hörerraum (x rechts, y oben, −z vorn; OpenAL-Konvention) in SOFA-Winkel. | `x`: rechts<br>`y`: oben<br>`z`: hinten (−z ist vorn) | `{Azimut, Elevation}` in Grad (Azimut in \[0, 360)) | – |
| `void render(float[] mono, int n, double azDeg, double elDeg, float[] left, float[] right)` | Rendert einen Block. | `mono`: Mono-Eingang<br>`n`: Zahl der Samples<br>`azDeg`: Azimut der Quelle in Grad<br>`elDeg`: Elevation der Quelle in Grad<br>`left`: Ausgabe links (mindestens `n`)<br>`right`: Ausgabe rechts (mindestens `n`) | – | – |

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

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void renderBlock(float[] destination)` | Rendert einen Block in topologischer Reihenfolge. | `destination`: Zielpuffer mit mindestens `blockFrames()` Elementen | – | – |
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
