# Package `de.swfdtf.audio` — AGENT_CONTEXT

## Zweck des Pakets
LWJGL-3-/OpenAL-Audio-, DSP-, Lip-Sync- und Accessibility-TTS-Subsystem von KAGAYAKI (Meilenstein M5):
- **Ogg-/WAV-Dekodierung & Synthese (`AudioDecoder`)**: Reine `STBVorbis`- und RIFF-WAVE-Dekodierung (8/16-Bit PCM, 32-Bit IEEE-Float), 16-Bit-WAV-Encoder sowie prozedurale Synthesizer für Sinustöne, Akkorde und Charakter-Voice-Bleeps.
- **Digitale Signalverarbeitung (`AudioDsp`)**: Zustandsbehaftete Second-Order-IIR-Biquad-Filter (`LOWPASS`, `HIGHPASS`, `BANDPASS` in Direct Form II Transposed), RMS-Pegelmessung, Hann-gefensterte logarithmische Radix-2-DFT-Spektrumbänder (Music-Room-Visualizer) und Goertzel-Einzelfrequenzanalyse.
- **Kanal-Mixer & OpenAL-Backend (`AudioChannel`, `AudioEngine`)**: 4 Standardkanäle (`music`, `sound`, `voice`, `ambient`) plus dynamische benutzerdefinierte Kanäle mit Fade-In/Fade-Out, Dual-Slot-Crossfade, FIFO-Playlists (`queue`), Biquad-Filterung, `PreferencesState`-Lautstärkesynchronisation, `LocalizationManager`-`tl/<lang>/`-Pfadauflösung, `ScriptRuntime.AudioBridge`-Implementierung, deterministischem Headless-Virtual-Mixer-Fallback sowie M4-Snapshot/Restore-Unterstützung (`ChannelSnapshot`).
- **Lip-Sync & Self-Voicing (`LipSyncAnalyzer`, `TextToSpeechService`)**: Hüllkurven-Glättung (Attack/Release) vom Voice-RMS zu `MouthShape` (`CLOSED`, `HALF_OPEN`, `OPEN`) sowie nicht-blockierender Virtual-Thread-TTS-Dienst (`V`-Taste / `selfVoicing`) mit `TextTagParser`-Markup-Bereinigung und OS-Sprachausgabe (`say`, `spd-say`/`espeak`, PowerShell `SpeechSynthesizer`).

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.core` (`EngineLogger` in `AudioEngine`, `TextToSpeechService`)
- `de.swfdtf.graphics` (`TextTagParser` in `TextToSpeechService`)
- `de.swfdtf.parser` (`ScriptRuntime` in `AudioEngine` für `ScriptRuntime.AudioBridge`; `VJavaAudioAst` in `AudioBusMatrix.fromDeclarations`)
- `de.swfdtf.state` (`LocalizationManager`, `PreferencesState` in `AudioEngine`)
- Externe Bibliotheken: `org.joml.*` (`Vector3f`, `Intersectionf` in `AudioOcclusionPipeline`), `org.lwjgl.openal.*` (`AL`, `AL10`, `AL11`, `ALC`, `ALC10`, `ALCCapabilities`), `org.lwjgl.stb.STBVorbis`, `org.lwjgl.system.*` (`MemoryStack`, `MemoryUtil`, `LibCStdlib`); JDK `com.sun.management.ThreadMXBean` (Allokationsmessung in `AudioRenderThread`). Concentus (`io.github.jaredmdobson.concentus`, Opus-Decoder in `OpusVoicePacketDecoder`, #2047); jHDF (`io.jhdf`, HDF5-Leser in `Hdf5SofaReader`, #2050; zieht slf4j-api, commons-lang3, compress-lzf, lz4-java mit).

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `AudioDsp` | `final class` | DSP-Werkzeugklasse für RMS-Amplituden, logarithmische DFT-Spektrumbänder und Goertzel-Frequenzanalyse. |
| `AudioDsp.FilterType` | `enum` | Unterstützte Biquad-Filtertopologien (`LOWPASS`, `HIGHPASS`, `BANDPASS`). |
| `AudioDsp.BiquadFilter` | `final class` | Zustandsbehafteter IIR-Biquad-Filter zweiter Ordnung (Direct Form II Transposed, `processSample`, `processBuffer`, `reset`, `copy`). |
| `AudioDecoder` | `final class` | Dekodiert `.ogg` (`STBVorbis`) und `.wav` (`8/16-bit PCM`, `32-bit float`), kodiert 16-Bit-WAVs und synthetisiert Töne, Akkorde und Voice-Bleeps. |
| `AudioDecoder.DecodedAudio` | `record` | Unveränderlicher dekodierter Audiopuffer mit normalisierten Float-Samples (`[-1, 1]`), 16-Bit-PCM-Samples, Kanalzahl, Abtastrate und Dauer. |
| `AudioChannel` | `final class` | Benannter logischer Mixer-Kanal mit Fade-In/Fade-Out, Dual-Slot-Crossfading, Queue, optionalem `BiquadFilter`, RMS-/Spektrum-Analyse, OpenAL-Source-Verwaltung und Rollback-Snapshots. |
| `AudioChannel.ChannelSnapshot` | `record` | Unveränderlicher Wiedergabe-Schnappschuss (`assetPath`, `loop`, `targetVolume`, `playing`, `playbackSeconds`) eines Kanals für Rollback und Save/Load. |
| `AudioEngine` | `final class` | Zentraler OpenAL-Audio-Manager (`implements AutoCloseable, ScriptRuntime.AudioBridge`) für die Standardkanäle (`music`, `sound`, `voice`, `ambient`), 3D-Listener-Ausrichtung (`setListenerTransform`/`computeSpatialPan`), Headless-Virtual-Mixer-Fallback, `tl/<lang>/`-Auflösung, Voice-Bleeps und Snapshot/Restore. |
| `LipSyncAnalyzer` | `final class` | Attack/Release-Hüllkurven-Analysator, der Echtzeit-Voice-RMS-Amplituden in geglättete Mundöffnung (`[0, 1]`) und `MouthShape` überführt. |
| `LipSyncAnalyzer.MouthShape` | `enum` | Diskrete Mundanimationszustände (`CLOSED`, `HALF_OPEN`, `OPEN`). |
| `TextToSpeechService` | `final class` | Nicht-blockierender Self-Voicing-TTS-Dienst (`implements AutoCloseable`) auf einem Virtual-Thread-Worker mit `TextTagParser`-Bereinigung und OS-Sprachausgabe. |
| `AudioDuckingController` | `final class` | Attack-/Release-Hüllkurve zur sanften Musik-/Ambient-Absenkung während aktiver Sprachausgabe (`applyToGain`). |
| `AmbientCrossfadeMixer` | `final class` | Mehrspur-Ambient-Soundscape-Mixer mit benannten Ebenen, Presets und sanfter Überblendung (`getActiveWeights`). |
| `ClosedCaptionQueue` | `final class` | Barrierefreie Untertitel-/Closed-Caption-Warteschlange (`DIALOGUE`, `SFX`, `MUSIC`) mit Ablauf-Timer und Kategorie-Filter. |
| `AudioCueRegistry` | `final class` | Logische `AudioCue`-Registry mit Kanal-Filterung, `Optional`-Lookup und Gson-JSON-Serialisierung. |
| `VoicePlaybackBookmark` | `final class` | Begrenzter Verlauf zuletzt abgespielter Voice-Clips (`VoiceClipRecord`) mit Lookup nach `lineId` und Sprecher sowie aktivem Playback-Offset-Tracking. |
| `OggVorbisStream` | `final class` | Chunk-basierter Streaming-Decoder für Ogg Vorbis (`STBVorbis`) mit konstant kleinem Puffer, Seeking und Rolling-RMS-/Spektrumanalyse. |
| `AudioRuntimeServices` | `final class` | Wave-P2-6-Laufzeitdienste: `OpenAlErrorTranslator`, `SourcePoolManager`, `LocalizedVoiceResolver`, `SpatialVoicePanner`, `AdaptiveStemMixer`, `BeatSyncClock`, `AmbientRandomScheduler`, `HeartbeatPulseController`, `ReverbZoneController`, `MultiTrackVoiceManager`, `SfxCooldownGuard`, `BleepSynthesisCache`, `SubtitleAndLyricExporter`, `HeadlessAudioController`. |
| `ForcedAlignment` | `final class` | `#2689`: Wort-Zeitstempel aus `TextGrid`/JSON (MFA, WhisperX) neben der Aufnahme; der ADV-Typewriter folgt ihnen. |
| `DspNode` | `interface` | P0-Welle 11 (`#2022`): allokationsfreier DSP-Knoten (`process(input, output, frames)`, `setParameter`, `getParameter`). |
| `DspNodes` | `final class` | Standardknoten `SineOscillator`, `Gain` (auch Summierer), `Lowpass` (RBJ-Biquad, Cutoff zur Laufzeit), `SoftClip`; Parameter-IDs `PARAM_GAIN`, `PARAM_FREQUENCY`. |
| `AudioGraphCompiler` | `final class` | Baut DSP-Graphen (`addNode`, `connect`, `setOutput`) und kompiliert per Kahn-Topologiesortierung (Zyklenerkennung) in einen `CompiledAudioGraph`. |
| `CompiledAudioGraph` | `final class` | Allokationsfreier `float[][]`-Ausführungsplan (`renderBlock`, `applyParameter`, `executionOrder`). |
| `SpscParameterRing` | `final class` | Lock-freier SPSC-Ringpuffer (primitive Arrays, `AtomicLong`-Indizes mit Release/Acquire) für Parameter-Updates Steuer-Thread → Render-Thread (`offer`, `drainTo`). |
| `AudioOutputSink` | `interface` | SPI des Ausgabegeräts für den Render-Thread (`write(block, frames)`, allokationsfrei). |
| `VirtualAudioSink` | `final class` | Headless Referenz-Senke mit Blockzähler, RMS, Peak, NaN-Erkennung. |
| `AudioRenderThread` | `final class` | Dedizierter `MAX_PRIORITY`-Render-Thread (Vorlaufblöcke, Echtzeit- oder Freewheel-Modus, Underrun-Zählung gegen Geräte-Deadlines, thread-lokale Allokationsmessung); `RenderStats`. |
| `LagrangeResampler` | `final class` | Kubische 4-Punkt-Lagrange-Interpolation (`sample`, `resampleBlock`) für Sub-Sample-Resampling (`#2023`). |
| `StemPlaybackSource` | `interface` | SPI einer Stem-Quelle (`playbackPositionSamples` à la `AL_SAMPLE_OFFSET_LATENCY_SOFT`, `setRateCorrection`, `nativeSampleRate`). |
| `SimulatedStemSource` | `final class` | Headless Referenz-Stem mit Takt-Skew (ppm), 32.32-Festkomma-Positionsmeldung, Messjitter und Lagrange-Rendering. |
| `StemClock` | `final class` | Master-Sample-Uhr mit PI-PLL-Driftkorrektur je Stem (Micro-Adjustments ≤ 1000 ppm), `fixed32ToSamples`, Phasenfehler-Statistik (`#2023`). |
| `AudioBusMatrix` | `final class` | Hierarchische Mix-Busse unter `master` mit Gain (dB) und TPT-SVF-Tiefpass, `Snapshot`/`BusSettings`, `applySnapshot`/`blendSnapshots` mit sample-genauer Interpolation (dB linear, Cutoff logarithmisch), `process`, optionaler Master-`TruePeakLimiter`, `fromDeclarations` aus der vJava-Audio-DSL (`#2024`). |
| `AcousticMaterial` | `record` | Oktavband-Transmissionskurven (125 Hz–8 kHz) mit Massengesetz-Dickenskalierung; Presets `STONE_WALL`, `WOOD_DOOR`, `CONCRETE`, `GLASS`, `DRYWALL` (`#2026`). |
| `AudioOcclusionPipeline` | `final class` | Stochastisches Multi-Ray-Casting (Fresnel-Zonen-Scheibe je Band) gegen JOML-AABBs (`Intersectionf.intersectRayAab`) und Dreiecks-Meshes; `OcclusionResult` mit Banddämpfung, `attenuationDbAt`, `gainAt1kHz` (`#2026`). |
| `TruePeakDetector` | `final class` | BS.1770-4-True-Peak mit 4x-Polyphasen-Oversampling (97-Tap-Blackman-Sinc, 12 Samples Laufzeit), `measureDbtp` (`#2027`). |
| `TruePeakLimiter` | `final class` | Lookahead-True-Peak-Limiter (gleitendes Minimum + Boxmittel, exponentielles Release, Standard −1 dBTP), `processPlanar`/`processMono`, `latencyFrames` (`#2027`). |
| `LoudnessMeter` | `final class` | ITU-R-BS.1770-4-Meter: K-Weighting-Biquad-Kaskade, Momentary 400 ms, Short-Term 3 s, gegatete integrierte Lautheit, Kanalgewichte, True-Peak (`#2027`). |
| `TempoMap` | `final class` | P1-Welle 17 (`#2029`): Tempo-Map mit linearen Tempo-Kurven (Accelerando/Ritardando) und Taktart-Wechseln (`TimeSignature`, `GridEvent`); geschlossene Zeit-Beat-Abbildung, `barFrame`/`beatFrame`, `barEvents`/`beatEvents` (Builder). |
| `MusicTransitionScheduler` | `final class` | `#2028`: Quantisierung von Segmentwechseln auf `NEXT_BEAT`/`NEXT_BAR`/`NEXT_MARKER`/`IMMEDIATE_CROSSFADE` mit Entry-Cue (Auftakt) und Exit-Fenstern; `MusicSegment`, `ScheduledTransition`, sample-genauer `switchFrame`. |
| `StingerTailMixer` | `final class` | `#2030`: Layer-Mixer für Stinger-Overlay und Phrase-Tail-Overlap (`applyTransition`, `endWithTail`, `render`), Gleichleistungs-Crossfade für `IMMEDIATE_CROSSFADE`. |
| `AudioRoomGraph` | `final class` | `#2031`: Räume (`AudioRoom`), Portale (`AudioPortal`, auf/zu) und Dijkstra-Schallpfad (`findPath` → `PropagationPath` mit virtueller Quellposition). |
| `AcousticMaterialRegistry` | `final class` | `#2032`: Oktavband-Absorptions-/Streuprofile (`SurfaceProfile`: Beton, Holz, Glas, Stoff, Wasser, Teppich, Marmor), Kollider-Zuordnung, Sabine-`rt60PerBand`. |
| `AudioListenerCameraSync` | `final class` | `#2033`: überträgt `Quaternionf`-Kameraorientierung als `AL_ORIENTATION` (gimbal-lock-frei) und blendet den Distanz-Attenuation-Anker Kamera ↔ Spielfigur (Boom-Mic). |
| `DistanceAttenuationCurve` | `final class` | P1-Welle 18 (`#2034`): Distanz-Dämpfungs-LUT (1024 Stützstellen) aus monotonem kubischem Spline (`ofSpline`) oder kubischer Bezier-Kurve (`ofBezier`); `gainAt(distance)` allokationsfrei |
| `AirAbsorptionFilter` | `final class` | `#2034`: ISO-9613-1-Luftabsorption (`absorptionDbPerMeter`) als distanzabhängiger Tiefpass (`setDistance`/`jumpToDistance`, `process`) |
| `VolumetricAudioEmitter` | `final class` | `#2035`: Linien-/Box-/Polygonquelle (`line`, `box`, `polygon`); `closestPoint`, `project(listener, forward, up)` → `Projection(point, distance, pan, spread)` mit stetigem, weichgezeichnetem Panning |
| `StateVariableFilter` | `final class` | `#2036`: TPT-SVF als `DspNode` (`Mode` LP/HP/BP/Notch/Bell/Shelf, `Slope` 12/24/48 dB/Okt, geglätteter Cutoff/Gain, Params `PARAM_FREQUENCY`/`PARAM_Q`/`PARAM_GAIN_DB`) |
| `MultibandLinkwitzRileyDynamics` | `final class` | `#2037`: 4-Band-LR4-Crossover mit Allpass-Kompensation und Kompressor/Expander/Gate je Band (`BandSettings`, `setBand`, `process`, `bandGainDb`) |
| `SidechainRoutingMatrix` | `final class` | `#2038`: Routen `Route` (Quellbus-RMS-/Peak-Detektor → Kompressor- oder dynamische-EQ-Gain-Reduction im Zielbus); `process(Map<String,float[]>, frames)` als Vorstufe zu `AudioBusMatrix` |
| `PartitionedConvolver` | `final class` | `#2039`: gleichförmig partitionierte Overlap-Save-FFT-Faltung (Latenz = Blockgröße, konstanter Aufwand je Block) |
| `ConvolutionReverb` | `final class` | `#2039`: Faltungshall aus Mono-/Stereo-/True-Stereo-(4 Kanäle LL,LR,RL,RR)-WAV-IR (`fromWav`, `fromDecoded`, `processStereo`) |
| `EfxSlotRouter` | `final class` | `#2040`: bis zu 4 parallele EFX-Slots je Quelle, Gleichleistungs-Sendepegel `sqrt(w)·Pegel` mit stabiler Slot-Zuordnung (`registerZone`, `route(weights, SendSink)`, `doorBlend`); treiberunabhängig über `SendSink` |
| `SmfParser` | `final class` | `#2041`: Standard-MIDI-File Typ 0/1 (`parse(byte[])` → `SmfData`/`MidiEvent`/`Kind`): Running Status, Tempo, Pitch-Bend, CC, RPN-Verdichtung, Loop-Marker (`loopStart`/`loopEnd`, CC 111) |
| `SmfSequencer` | `final class` | `#2041`: lock-freie Event-Timeline (Struct-of-Arrays, exakte ganzzahlige Tick→Frame-Umrechnung), `render(blockFrames, EventSink)` sample-genau mit Loop, `seek`, `setPlaying` |
| `PolyBlepSynth` | `final class` | `#2042`: polyphoner Subtraktiv-Synth (Saw/Pulse/Triangle/Noise, 4-Punkt-PolyBLEP + 2x Oversampling, Dual-TPT-SVF, 3 DADSR, Voice-Stealing); `Patch`, `Dadsr`, `noteOn`/`noteOff`/`render` |
| `Viseme` | `enum` | `#2043`: Preston-Blair-Mundformen (`AI`, `E`, `O`, `U`, `FV`, `L`, `MBP`, `WQ`, `ETC`, `REST`) |
| `LpcFormantAnalyzer` | `final class` | `#2043`: LPC (12. Ordnung, Levinson, Durand-Kerner-Wurzeln) → `Formants` (F1–F3, Kandidatenpole, f0, RMS, ZCR, Tiefband-Anteil) |
| `FormantVisemeClassifier` | `final class` | `#2043`: `classify(Formants)` / `classifySegment(...)` → `Viseme` (Stille, Frikative, MBP, L/WQ, Vokalzuordnung über Prototypkosten mit f0-gebundener Vokaltrakt-Skalierung) |
| `Phoneme` | `enum` | `#2044`: deutsches Phoneminventar mit akustischen Prototypparametern (Formanten, Rauschgrenze, Pegel, Mindestdauer) |
| `GermanG2p` | `final class` | `#2044`: regelbasierte deutsche G2P (`convert(text)` → `Word`) und Silbentrennung (`syllableStarts`) |
| `ForcedAligner` | `final class` | `#2044`: Viterbi-Forced-Alignment Text↔Audio über Mel-Band-Prototypen (`align` → `Alignment` mit `WordSpan`/`SyllableSpan`/`PhonemeSpan`) |
| `VisemeCoarticulator` | `final class` | `#2045`: Koartikulations-Glättung (Kanäle `jaw`/`lipRound`/`lipClosure`/`lipTeeth`, 2-stufig, asymmetrische Trägheit, 50-ms-Plosiv-Antizipation); `bake(keys, rate, duration)` → `Pose` |
| `VoicePacketDecoder` | `interface` | `#2047`: SPI eines Paket-Decoders (`decode`, `decodeFec` aus dem Folgepaket, `conceal` = PLC); Opus-Implementierung: `OpusVoicePacketDecoder`|
| `OpusVoicePacketDecoder` | `final class` | `#2047`: echter Opus-Bitstrom-Decoder (Concentus 1.0.2, mono; 8/12/16/24/48 kHz, Paketdauer 2,5–60 ms) hinter `VoicePacketDecoder`: `decode`, `decodeFec` (In-Band-FEC/LBRR des Folgepakets), `conceal` (Opus-PLC); defekte Pakete werden wie Verlust behandelt |
| `PitchLossConcealer` | `final class` | `#2047`: Pitch-PLC (Autokorrelation + Sub-Sample-Feinsuche, Haltezeit 20 ms, Ausblendung 80 ms, 5-ms-Überblendung beim Wiedereinstieg) |
| `VoiceJitterBuffer` | `final class` | `#2047`: 64-Platz-Umsortierung (16-Bit-Sequenz), Abspielzeiger `pull` mit FEC-Rückgewinnung/PLC, Resync nach `maxConcealRun`, Statistiken |
| `CaptureResampler` | `final class` | `#2048`: Streaming-Windowed-Sinc-Resampler beliebiger Raten (Anti-Aliasing bei Abwärtswandlung) |
| `NlmsEchoCanceller` | `final class` | `#2048`: NLMS-Echounterdrückung (`process`, `erleDb`, einfrierbare Adaption; keine Doppelsprech-Erkennung) |
| `CapturePipeline` | `final class` | `#2048`: Mikrofon → 48 kHz → NLMS gegen Spielaudio-Referenz (`feedReference`, `process`) |
| `CaptureSource` / `OpenAlCaptureSource` | `interface` / `final class` | `#2048`: Aufnahme-SPI und `ALC_EXT_CAPTURE`-Implementierung (nicht hardware-getestet) |
| `SofaHrirProfile` | `final class` | `#2050`: SOFA-`SimpleFreeFieldHRIR` (NetCDF Classic CDF-1/2 und NetCDF-4/HDF5 über jHDF; `load(Path)` öffnet HDF5 direkt, `parse(byte[])` über eine Zwischendatei) mit baryzentrischer Azimut-/Elevations-Interpolation und LF-Laufzeitausrichtung; `hrir`, `itdSeconds` |
| `NetcdfClassicReader` | `final class` (package-private) | `#2050`: minimaler NetCDF-Classic-Leser (Dimensionen, Attribute, nicht-Record-Variablen) |
| `SofaSource` | `interface` (package-private) | `#2050`: gemeinsame Lesesicht (`globalString`, `shape`, `variableAttribute`, `readDoubles`) auf SOFA-Container; Implementierungen `NetcdfClassicReader`, `Hdf5SofaReader` |
| `Hdf5SofaReader` | `final class` (package-private) | `#2050`: HDF5-/NetCDF-4-Leser (jHDF 0.16.0): Variablen als Wurzel-Datensätze, Attribute an Wurzel bzw. Datensatz, numerische Typen werden zu `double[]` |
| `BinauralRenderer` | `final class` | `#2050`: HRIR-Faltung bewegter Mono-Quellen mit Block-Überblendung; `sphericalFromListenerSpace` |
| `BeatGridImporter` | `final class` | `#2051`: Beat-Grid/Cues aus MIDI (Tempo/Taktart/Marker), WAV (`cue `/`labl`/`ltxt`) und Reaper-RPP; `BeatGrid` (`toJson`, `withCues`, `toMusicSegment`), `Beat`, `TempoPoint`, `SignaturePoint`, `Marker`, `Region` |
| `TapeDelay` | `final class` | `#2062`: tempo-synchrones Stereo-Ping-Pong-Delay mit Abgriffen (`processStereo`) |
| `ModulationEffect` | `final class` | `#2063`: Chorus, Flanger, 6-Stufen-Phaser als `DspNode` |
| `AudioReactiveEnvelope` | `final class` | `#2189`: Bass, Pegel und Beat-Hüllkurve für `u_audio_*` |
| `AdaptiveVoicePlayout` | `final class` | `#2134`: Jitter-Polster folgt dem Netz, Perioden dehnen/stauchen |
| `SynthPatchSysEx` | `final class` | `#2179`: PolyBLEP-Patches als SysEx und `.syx`-Bank |
| `PitchShifter` | `final class` | `#2064`: längenerhaltender WSOLA-Tonhöhenschieber, ±12 Halbtöne |
| `CabinetSimulator` | `final class` | `#2166`: Boxen-Faltung mit Sättigung |
| `WhisperProximity` | `final class` | `#2173`: Flüstern dicht am Kopf |
| `StemPracticePlayer` | `final class` | `#2176`: Stems stumm, A/B-Schleife (nicht an adaptive Musik angeschlossen) |
| `CaptionTranslator` | `final class` | `#2180`: asynchroner Übersetzungs-Hook |
| `LipSyncLanguagePack` | `enum` | `#2183`: Silben/Moren je Sprache (nicht ans Alignment angeschlossen) |
| `StepManiaChart` | `final class` | `#2184`: `.sm`-Zeiten |
| `ThereminSynth` | `final class` | `#2192`: stufenloser Synth |
| `SoundscapeCycle` | `final class` | `#2193`: Tierstimmen nach Zeit |
| `FoleyRustle` | `final class` | `#2200`: Kleidungsgeräusch |
| `AudioBenchmark` | `final class` | `#2201`: CLI-Benchmark mit JSON |
| `TapeDeck` | `final class` | `#2164`: Wow, Hiss, Kassetten-Stopp |
| `VinylNoise` | `final class` | `#2165`: Knistern, Rumpeln, Nadel |
| `MorseEncoder` | `final class` | `#2167`: Morse-Ton und Blink-Zeiten |
| `ScalaTuning` | `final class` | `#2170`: `.scl`/`.kbm`-Stimmung |
| `CrowdMurmur` | `final class` | `#2172`: Stimmengemurmel |
| `TurntableScrubber` | `final class` | `#2181`: Scratchen mit Hermite-Interpolation |
| `CensorBuffer` | `final class` | `#2182`: Zensur-Piep mit 200 ms Vorlauf |
| `ChordProgressionGenerator` | `final class` | `#2186`: Akkordfolgen |
| `RadioTuner` | `final class` | `#2187`: Sendersuchen |
| `PlosiveGuard` | `final class` | `#2195`: Pop-Schutz |
| `FdnReverb` | `final class` | `#2196`: einfrierbarer FDN-Hall |
| `SplinePathEmitter` | `final class` | `#2198`: Quelle auf Bahn mit Doppler |
| `HoaDecoder` | `final class` | `#2112`: Ambisonics 3. Ordnung auf 32 virtuelle Lautsprecher |
| `SpectralFreeze` | `final class` | `#2115`: Phase-Vocoder-Freeze |
| `ResonatorBank` | `final class` | `#2115`: 32 Resonator-Kämme |
| `BrirSynthesizer` | `final class` | `#2121`: Stereo-Raumantwort aus Quader und HRTF |
| `StemBouncer` | `final class` | `#2122`: Stems offline, Float-WAV |
| `LookaheadDucker` | `final class` | `#2140`: Ducking mit 40 ms Vorausschau |
| `CutsceneAudioTimeline` | `final class` | `#2147`: Audio-Zustand je Zeitpunkt (nicht an die Engine angeschlossen) |
| `PeakingEq` | `final class` | `#2131`: parametrischer Glockenfilter |
| `EdgeDiffraction` | `final class` | `#2120`: Kantenbeugung nach Maekawa (nicht UTD), Winkel in den Schatten |
| `SurroundPanner` | `final class` | `#2126`: VBAP auf 7.1.4 |
| `ExpressionCoupler` | `final class` | `#2128`: Augenbrauen-Impulse aus Energie und F0 |
| `VoiceChangerPreset` | `enum` | `#2135`: Funk, Helm, Dämon, Holo |
| `WeatherAmbienceMixer` | `final class` | `#2137`: Regen/Wind-Pegel mit Dach |
| `StereoPhaseGuard` | `final class` | `#2142`: 3-Band-Verbreiterung mit Korrelationsschutz |
| `VoiceLayerSelector` | `final class` | `#2143`: Nah/Mittel/Ruf nach Abstand |
| `WindSynth` | `final class` | `#2144`: Windrauschen nach Tempo |
| `BeatSnap` | `final class` | `#2159`: SFX aufs Raster im 80-ms-Fenster |
| `VoiceChatMixer` | `final class` | `#2160`: Lautstärke/Bus je Spieler, 0 % dekodiert nicht |
| `Waveshaper` | `final class` | `#2065`: `tanh`/Triode/Wavefolder mit 2x/4x-FIR-Oversampling |
| `Bitcrusher` | `final class` | `#2066`: Bit- und Raten-Reduktion, deterministisches TPDF-Dithering |
| `Lfo` / `EnvelopeFollower` / `ModulationLink` | `final class` | `#2067`: Steuersignale und Kopplung an Parameter beliebiger Knoten |
| `StereoWidthProcessor` | `final class` | `#2068`: Mid/Side mit Bass-Mono unter 120 Hz |
| `TransientShaper` | `final class` | `#2069`: Attack/Sustain getrennt anheben oder dämpfen |
| `LoopSynthesizer` | `final class` | `#2097`: nahtlose Schleife aus Aufnahmen ohne Loop-Marker |
| `SubBassRouter` | `final class` | `#2098`: LR8-Weiche, 5.1-LFE oder Bass-Mono |
| `BusCompressor` | `final class` | `#2100`: Kompressor mit Auto-Makeup und `TruePeakLimiter` |
| `DcBlocker` | `final class` | `#2103`: 20-Hz-Hochpass als `DspNode` |
| `AmbisonicDecoder` | `final class` | `#2052`: B-Format erster Ordnung mit Kopfdrehung auf Stereo |
| `NearFieldCompensator` | `final class` | `#2053`: Nahfeld-Pegeldifferenz und Bass-Shelf |
| `DopplerProcessor` | `final class` | `#2054`: Tonhöhenfaktor mit Glättung und Mach-Grenze |
| `PortalFilter` | `final class` | `#2055`: stufenlose Türöffnung als `DspNode` |
| `EarlyReflections` | `final class` | `#2056`: Spiegelquellen 1./2. Ordnung als Delay-Abgriffe |
| `SplitscreenAudioRouter` | `final class` | `#2058`: 2–4 Hörer, gemeinsam oder getrennt |
| `MediumAcoustics` | `final class` | `#2059`: Wasser-, Nebel-, Vakuum-Profile |
| `StemEnergyMapper` | `final class` | `#2060`: Spline-Kurven je Stem |
| `VirtualVoiceSystem` / `OpenAlVoiceBackend` | `final class` | `#2096`: logische Stimmen auf 64 Quellen |
| `ImpactSoundMapper` | `final class` | `#2099`: Aufprallvarianten aus dem Stoßimpuls |
| `VoicePriorityDucker` | `final class` | `#2102`: Ducking nach Rollenpriorität |
| `CueContainer` | `final class` | `#2104`: Shuffle, Gewichtung, Sequenz, Schalter |
| `FmSynth` | `final class` | `#2070`: 4-Operator-FM-Synthesizer |
| `ZeroLatencyConvolver` | `final class` | Faltungshall ohne Latenz mit wachsenden FFT-Blöcken (`#2113`). |
| `TrueStereoConvolver` | `final class` | Vierfach-Faltung LL/LR/RL/RR (`#2156`). |
| `GrainCloud` | `final class` | Granularsynthese mit Einfrieren (`#2114`). |
| `KarplusStrong` | `final class` | Physikalisches Modell für Klingen, Saiten, Holz (`#2116`). |
| `PitchDetector` | `final class` | YIN-Grundtonschätzung (`#2150`). |
| `SpectralRegression` | `final class` | Bandweiser Vergleich gerenderter Audiostände (`#2123`). |
| `SwingQuantizer` | `final class` | Swing und Humanisierung (`#2124`). |
| `SoundDelayLine` | `final class` | Schalllaufzeit mit 343 m/s (`#2125`). |
| `VirtualBass` | `final class` | 2. und 3. Harmonische für Tiefton (`#2136`). |
| `Crossfeed` | `final class` | Kopfhörer-Übersprechen (`#2152`). |
| `PlaybackProfile` | `enum` | Profile Kopfhörer, TV, Handheld (`#2127`). |
| `DeEsser` | `final class` | Senkt Zischlaute (`#2139`). |
| `BreathGate` | `final class` | Senkt Atemgeräusche mit 5 ms Vorschau (`#2157`). |
| `AudioFingerprint` | `final class` | Findet doppelte Audiodateien (`#2145`). |
| `SnapshotFade` | `final class` | dB-Überblendung zwischen `audio_snapshot`-Pegeln, von `AudioEngine.applySnapshot` genutzt (`#2105`). |
| `SfzInstrument` | `final class` | `#2072`: SFZ-Parser mit Round-Robin |
| `MouthSpriteSequencer` | `final class` | `#2078`: Visem zu Mund-Sprite mit Mindesthaltezeit |
| `VoiceActivityDetector` | `final class` | `#2085`: Spracherkennung mit Nachlauf und Komfortrauschen |
| `TimeStretcher` | `final class` | `#2101`: WSOLA-Zeitdehnung |
| `AcousticProbeGrid` | `final class` | `#2057`: adaptives Octree vorberechneter Raumakustik |
| `ChiptuneSynth` | `final class` | `#2074`: NES-/GameBoy-Kanäle nach Registern |
| `MidiOrchestrator` | `final class` | `#2076`: Instrumentwechsel zum Takt |
| `VisemeRigAdapter` | `final class` | `#2077`: Visem-Gewichte zu Live2D-/Morph-Parametern |
| `SpectralDenoiser` | `final class` | `#2084`: Wiener-Filter gegen stationäres Rauschen |
| `ProximityVoiceRouter` | `final class` | `#2086`: Nähe oder Funk mit Squelch |
| `SoundBank` | `final class` | `#2087`: `.vsbank` gemappt, LRU, Vorladen |
| `LoudnessNormalizer` | `final class` | `#2089`: Ziel-LUFS und ReplayGain |
| `BeatPhaseClock` | `final class` | `#2106`: Takt abzüglich Ausgabelatenz |
| `TempoWarp` | `final class` | `#2061`: Tempo ±15 % bei gleicher Tonhöhe |
| `FormantShifter` | `final class` | `#2110`: Formanten verschieben, Grundton bleibt |
| `AudioHandoff` | `final class` | Kanalzustand inklusive Wiedergabeposition für `core.SessionHandoff` (`#5603`). |

## Öffentliche API-Signaturen

### `AudioDsp`
```java
public final class AudioDsp {
    public static final float DEFAULT_SAMPLE_RATE = 44100.0f;

    public enum FilterType { LOWPASS, HIGHPASS, BANDPASS }

    public static final class BiquadFilter {
        public static BiquadFilter createLowpass(float sampleRate, float cutoffHz, float q)
        public static BiquadFilter createHighpass(float sampleRate, float cutoffHz, float q)
        public static BiquadFilter createBandpass(float sampleRate, float cutoffHz, float q)
        public float processSample(float sample)
        public void processBuffer(float[] samples)
        public void processBuffer(float[] samples, int offset, int length)
        public void reset()
        public BiquadFilter copy()
        public FilterType getType()
        public float getSampleRate()
        public float getCutoffHz()
        public float getQ()
    }

    public static float computeRms(float[] samples, int offset, int length)
    public static float computeRms(float[] samples)
    public static float[] computeSpectrumBands(float[] samples, int offset, int length, int bandCount)
    public static float[] computeSpectrumBands(float[] samples, int offset, int length, int bandCount, float sampleRate)
    public static float computeGoertzelMagnitude(float[] samples, int offset, int length, float targetFreqHz, float sampleRate)
}
```

### `AudioDecoder`
```java
public final class AudioDecoder {
    public record DecodedAudio(
            float[] monoOrInterleavedFloat,
            short[] pcm16,
            int channels,
            int sampleRate,
            double durationSeconds
    ) {
        public int frameCount()
        public float[] toMonoFloat()
    }

    public static DecodedAudio decode(Path file) throws IOException
    public static DecodedAudio decodeOgg(byte[] oggBytes) throws IOException
    public static DecodedAudio decodeWav(byte[] wavBytes) throws IOException
    public static byte[] encodeWav(short[] pcm16, int channels, int sampleRate)
    public static DecodedAudio synthesizeTone(double freqHz, double durationSeconds, int sampleRate, float amplitude)
    public static DecodedAudio synthesizeChord(double[] freqsHz, double durationSeconds, int sampleRate, float amplitude)
    public static DecodedAudio synthesizeVoiceBleep(double baseFreqHz, double durationSeconds, int sampleRate)
    public static short[] floatToPcm16(float[] floats)
    public static float[] pcm16ToFloat(short[] pcm16)
}
```

### `AudioChannel`
```java
public final class AudioChannel {
    public record ChannelSnapshot(
            String assetPath,
            boolean loop,
            float targetVolume,
            boolean playing,
            double playbackSeconds
    ) {}

    public AudioChannel(String name)
    public AudioChannel(String name, boolean openAlEnabled)

    public synchronized void play(String assetPath, AudioDecoder.DecodedAudio audio, boolean loop, double fadeInSeconds, float targetVolume)
    public synchronized void queue(List<String> paths)
    public synchronized Optional<String> pollNextQueued()
    public synchronized void clearQueue()
    public synchronized List<String> getQueuedPaths()
    public synchronized void stop(double fadeOutSeconds)
    public synchronized void update(double dt)

    public synchronized void setFilter(AudioDsp.BiquadFilter filter)
    public synchronized AudioDsp.BiquadFilter getFilter()
    public synchronized double getPlaybackSeconds()
    public synchronized float getCurrentRms()
    public synchronized float[] getCurrentSpectrumBands(int bands)

    public synchronized ChannelSnapshot captureSnapshot()
    public synchronized void restoreSnapshot(ChannelSnapshot snapshot)
    public synchronized void restoreSnapshot(ChannelSnapshot snapshot, AudioDecoder.DecodedAudio audio)

    public String getName()
    public synchronized boolean isPlaying()
    public synchronized boolean isLooping()
    public synchronized boolean isCrossfading()
    public synchronized boolean isFadingOut()
    public synchronized String getAssetPath()
    public synchronized float getTargetVolume()
    public synchronized float getFadeGain()
    public synchronized float getOutgoingFadeGain()
    public synchronized float getChannelMixGain()
    public synchronized void setChannelMixGain(float channelMixGain)
    public synchronized float getCurrentEffectiveVolume()
    public boolean isOpenAlEnabled()
    public synchronized void setOpenAlEnabled(boolean openAlEnabled)
    public synchronized void dispose()
}
```

### `AudioEngine`
```java
public final class AudioEngine implements AutoCloseable, ScriptRuntime.AudioBridge {
    public static final String CHANNEL_MUSIC = "music";
    public static final String CHANNEL_SOUND = "sound";
    public static final String CHANNEL_VOICE = "voice";
    public static final String CHANNEL_AMBIENT = "ambient";
    public static final double DEFAULT_VOICE_BLEEP_DURATION = 0.055;
    public static final int DEFAULT_SYNTH_SAMPLE_RATE = 44100;

    public AudioEngine()
    public AudioEngine(Path projectRoot, boolean headless)
    public AudioEngine(Path projectRoot, PreferencesState preferencesState, LocalizationManager localizationManager, EngineLogger logger, boolean headless)

    public synchronized void init()
    public synchronized AudioChannel getChannel(String name)
    public synchronized Map<String, AudioChannel> getChannels()
    public synchronized Path resolveAudioPath(String assetPath)
    public synchronized void registerInMemoryAudio(String assetPath, AudioDecoder.DecodedAudio audio)
    public synchronized void syncVolumesFromPreferences()
    public synchronized void setLoudnessTargetLufs(double lufs)
    public synchronized void setBusMuted(String bus, boolean muted) / public synchronized boolean isBusMuted(String bus)
    public synchronized void setSoloBus(String bus) / public synchronized String getSoloBus()
    public ScriptRuntime.AudioBridge createScriptAudioBridge()

    @Override public synchronized void play(String ch, String path, boolean loop, double fadeIn, double vol)
    @Override public synchronized void queue(String ch, List<String> paths)
    @Override public synchronized void stop(String ch, double fadeOut)
    @Override public synchronized void voice(String path)

    public synchronized void playVoiceBleep(double freqHz)
    public synchronized void playVoiceBleep(double freqHz, double durationSeconds)
    public synchronized float[] getMusicSpectrumBands(int bandCount)
    public synchronized float getActiveVoiceRms()
    public synchronized Map<String, AudioChannel.ChannelSnapshot> snapshotAllChannels()
    public synchronized void restoreAllChannels(Map<String, AudioChannel.ChannelSnapshot> snapshots)
    public synchronized void update(double dt)

    public synchronized boolean isOpenAlActive()
    public synchronized boolean isInitialized()
    public synchronized boolean isDisposed()
    public boolean isHeadless()
    public synchronized Path getProjectRoot() / public synchronized void setProjectRoot(Path projectRoot)
    public synchronized PreferencesState getPreferencesState() / public synchronized void setPreferencesState(PreferencesState preferencesState)
    public synchronized LocalizationManager getLocalizationManager() / public synchronized void setLocalizationManager(LocalizationManager localizationManager)
    public EngineLogger getLogger()
    public synchronized void dispose()
    @Override public void close()
}
```

### `OggVorbisStream` & Wave-2b-Erweiterungen
```java
public final class OggVorbisStream implements AutoCloseable {
    public static final int DEFAULT_CHUNK_FRAMES = 4096;
    public static boolean isOggFile(Path file)
    public static OggVorbisStream open(Path file) throws IOException
    public synchronized int readInterleavedPcm16(short[] dst, int maxFrames)
    public synchronized float[] readMonoAnalysisWindow(int windowFrames)
    public synchronized void seekSeconds(double seconds)
    public Path getSourcePath() / public int getChannels() / public int getSampleRate()
    public int getTotalFrames() / public double getDurationSeconds()
    public synchronized boolean isClosed()
    @Override public synchronized void close()
}
```
- `AudioChannel`: ergänzt `play(..., loopStartSeconds)`, `playStream(...)`, `playAtOffset(...)`, `setDuckGain(float)`/`getDuckGain()`, `setEqualPowerCrossfade(boolean)`/`isEqualPowerCrossfade()`.
- `AudioEngine`: integriert `OggVorbisStream`, `AudioDuckingController`, `AmbientCrossfadeMixer`, `AudioCueRegistry`, `ClosedCaptionQueue` und `VoicePlaybackBookmark` inklusive `AudioBridge`-Hooks (`play(..., loopStartSeconds)`, `getActiveVoiceAssetPath`, `getActiveVoicePlaybackSeconds`, `resumeVoiceAt`).
- `VoicePlaybackBookmark`: ergänzt `updateActivePlayback`, `clearActivePlayback`, `getActiveAssetPath`, `getActiveOffsetSeconds`.
```

### `LipSyncAnalyzer`
```java
public final class LipSyncAnalyzer {
    public static final double DEFAULT_ATTACK_SECONDS = 0.025;
    public static final double DEFAULT_RELEASE_SECONDS = 0.12;
    public static final float DEFAULT_NOISE_FLOOR_RMS = 0.01f;
    public static final float DEFAULT_MAX_RMS = 0.50f;
    public static final float DEFAULT_HALF_OPEN_THRESHOLD = 0.08f;
    public static final float DEFAULT_OPEN_THRESHOLD = 0.45f;

    public enum MouthShape { CLOSED, HALF_OPEN, OPEN }

    public LipSyncAnalyzer()
    public LipSyncAnalyzer(double attackSeconds, double releaseSeconds, float halfOpenThreshold, float openThreshold)
    public LipSyncAnalyzer(double attackSeconds, double releaseSeconds, float noiseFloorRms, float maxRms, float halfOpenThreshold, float openThreshold)

    public MouthShape update(AudioEngine audioEngine, double dt)
    public MouthShape updateFromRms(float rms, double dt)
    public void reset()
    public MouthShape getMouthShape()
    public float getOpenness()
    public double getAttackSeconds() / public void setAttackSeconds(double attackSeconds)
    public double getReleaseSeconds() / public void setReleaseSeconds(double releaseSeconds)
    public float getNoiseFloorRms() / public void setNoiseFloorRms(float noiseFloorRms)
    public float getMaxRms() / public void setMaxRms(float maxRms)
    public float getHalfOpenThreshold() / public void setHalfOpenThreshold(float halfOpenThreshold)
    public float getOpenThreshold() / public void setOpenThreshold(float openThreshold)
}
```

### `TextToSpeechService`
```java
public final class TextToSpeechService implements AutoCloseable {
    public static final int DEFAULT_MAX_HISTORY = 500;

    public TextToSpeechService()
    public TextToSpeechService(EngineLogger logger, boolean osCommandExecutionEnabled)

    public static String stripRichTextTags(String rawText)
    public static List<String> buildSpeechCommand(String osName, String utterance)

    public void setEnabled(boolean enabled) / public boolean isEnabled()
    public void setOsCommandExecutionEnabled(boolean osCommandExecutionEnabled) / public boolean isOsCommandExecutionEnabled()
    public void speak(String text)
    public void stop()
    public List<String> getSpokenHistory()
    public void clearSpokenHistory()
    public void setOnSpeakListener(Consumer<String> listener)
    public int getPendingCount()
    public boolean awaitIdle(long timeoutMillis)
    public boolean isDisposed()
    public void dispose()
    @Override public void close()
}
```

### Erweiterte Wave P2-6 Audio-APIs
- `AudioDecoder`: 24-Bit-PCM-WAV-Support, `downmixToMono`, `probeDuration`, `probeDurationBytes`, `probeWavLoopRegion` (`smpl`), `Waveform` + `synthesizeAdsr`, `resampleTo48kHzIfAbove`, `detectActiveSpeechBounds`, Schutz gegen 0-Byte-Dateien.
- `AudioDsp`: `applySoftLimiter`, `EqPreset` + `applyEqPreset`, `createRadioTelephoneFilter`, `applyRadioTelephoneEffect`, `applyMicroFadeOut`, `measureIntegratedLufs`, `normalizeToTargetLufs`.
- `LipSyncAnalyzer`: `computeZeroCrossingRate`, `BakedLipSync`, `bakeLipSync`, `toJson`/`fromJson`/`loadOrFallback`.
- `ClosedCaptionQueue`: `Priority { AMBIENT, STORY, CRITICAL }` mit prioritätsbewusster Verdrängung.

### P0-Welle 11: Audio-Graph, Stem-Clock, Bus-Matrix, Okklusion, LUFS (#2022–#2024, #2026, #2027)
```java
public interface DspNode { void process(float[] input, float[] output, int frames); void setParameter(int id, float v); float getParameter(int id); }
public final class AudioGraphCompiler {
    public int addNode(String name, DspNode node); public void connect(int from, int to); public void setOutput(int node);
    public int nodeCount(); public CompiledAudioGraph compile(int blockFrames)   // IllegalStateException bei Zyklus
}
public final class CompiledAudioGraph {
    public void renderBlock(float[] destination); public void applyParameter(int node, int paramId, float value);
    public DspNode node(int index); public List<String> executionOrder(); public int nodeCount(); public int blockFrames();
}
public final class SpscParameterRing { public SpscParameterRing(int capacity); boolean offer(int node, int paramId, float value);
    int drainTo(CompiledAudioGraph graph); int size(); int capacity(); }
public interface AudioOutputSink { void write(float[] block, int frames); }
public final class AudioRenderThread implements AutoCloseable {
    public record RenderStats(long blocksRendered, long underruns, long allocatedBytes, long maxBlockNanos, long parameterUpdates) {}
    public AudioRenderThread(CompiledAudioGraph graph, SpscParameterRing ring, AudioOutputSink sink, int sampleRate, int prefillBlocks)
    public void start(long blockLimit, boolean paced); public RenderStats awaitCompletion(long timeoutMillis); public void close()
}
public final class StemClock {
    public StemClock(int masterRate, int blockFrames) / (masterRate, blockFrames, kp, ki, maxCorrectionPpm)
    public static double fixed32ToSamples(long fixed32)
    public int addStem(String name, StemPlaybackSource source); public void update();
    public double phaseErrorSamples(int stem); public double maxAbsPhaseError(); public long masterFrames();
}
public final class AudioBusMatrix {
    public record BusSettings(double gainDb, double cutoffHz) {}
    public record Snapshot(String name, Map<String, BusSettings> settings) {}
    public AudioBusMatrix(float sampleRate); public static AudioBusMatrix fromDeclarations(float sampleRate, List<VJavaAudioAst.DspBusDecl> decls)
    public void addBus(String name, String parent); public void setBusSettings(String bus, BusSettings s);
    public void registerSnapshot(Snapshot s); public void applySnapshot(String name, double fadeSeconds);
    public void blendSnapshots(Map<String, Double> weights, double fadeSeconds); public void advance(int frames);
    public void process(Map<String, float[]> busInputs, float[] masterOut, int frames); public void setMasterLimiter(TruePeakLimiter l);
    public double currentGainDb(String bus); public double currentCutoffHz(String bus); public double effectiveGainLinear(String bus);
}
public final class AudioOcclusionPipeline {
    public record OcclusionResult(double[] attenuationDb, boolean directOccluded) { double attenuationDbAt(double hz); double gainAt1kHz(); }
    public AudioOcclusionPipeline(int raysPerBand, long seed)
    public void addBox(Vector3fc min, Vector3fc max, AcousticMaterial material)
    public void addMesh(float[] vertices, int[] indices, AcousticMaterial material, double thicknessM)
    public OcclusionResult evaluate(Vector3fc listener, Vector3fc source)
}
public final class LoudnessMeter {
    public LoudnessMeter(int sampleRate, int channels) / (int sampleRate, double[] channelWeights)
    public static double[][] kWeightingCoefficients(int sampleRate)
    public void processPlanar(float[][] data, int offset, int frames); public void processInterleaved(float[] data, int frames)
    public double momentaryLufs(); shortTermLufs(); integratedLufs(); maxMomentaryLufs(); maxShortTermLufs(); truePeakDbtp()
}
public final class TruePeakDetector { public float process(int channel, float sample); public void flush(); public static double measureDbtp(float[][] data); }
public final class TruePeakLimiter { public TruePeakLimiter(int sampleRate, int channels[, double ceilingDbtp, double lookaheadMs, double releaseMs]);
    public void processPlanar(float[][] data, int offset, int frames); public void processMono(float[] data, int offset, int frames); public int latencyFrames(); }
```
Hinweise: OpenAL-Anbindung erfolgt über die SPIs `AudioOutputSink` und `StemPlaybackSource`; headless sind `VirtualAudioSink` und `SimulatedStemSource` die Referenzen. `AudioRenderThread` misst Allokationen ab dem ersten Block nach dem Vorlauf.

### UI-Klänge (#1938, #1946)

```java
public synchronized void AudioChannel.playPanned(String key, AudioDecoder.DecodedAudio mono, float vol, float pan, float pitch)
public synchronized void AudioEngine.playUiCue(String cue, float vol, float pan, float pitch, float duckGain, double duckSeconds)
```
