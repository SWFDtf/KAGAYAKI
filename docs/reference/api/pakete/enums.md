# Alle Enums

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `AiCapability`

Paket `de.swfdtf.ai`. Fähigkeiten, die ein `AiProvider` anbieten kann (`#6022`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TEXT_GENERATION` | Text-/Sprachmodell (Dialogentwürfe, Übersetzungen …). |
| `IMAGE_GENERATION` | Bildmodell (Hintergründe, Sprite-Entwürfe …). |
| `SPEECH_SYNTHESIS` | Sprachsynthese (Text → Audio). |
| `SPEECH_RECOGNITION` | Spracherkennung (Audio → Text). |

## `AiEditKind`

Paket `de.swfdtf.ai`. Bearbeitungsart eines KI-Assets mit C2PA-Abbildung (`#6025`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GENERATED` | Vollständig von einem Modell erzeugt. |
| `MODIFIED` | Bestehendes Asset durch ein Modell verändert. |

## `AiLodTier`

Paket `de.swfdtf.ai`. Simulationsstufe eines Agenten (`#4450`) bei einer Bildrate von 60 Hz.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FULL` | 60 Hz: jedes Frame. |
| `REDUCED` | 15 Hz: jedes vierte Frame. |
| `SPARSE` | 2 Hz: jedes dreißigste Frame. |
| `FROZEN` | Eingefroren: kein Tick. |

## `Anchor`

Paket `de.swfdtf.ai`. Ortsanker eines NPC-Tagesplans (`#4441`). Die Weltpositionen legt der Aufrufer fest.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HOME` | Wohnort, Ruhephase und Zufluchtsort bei Alarm. |
| `WORK` | Arbeitsplatz. |
| `TAVERN` | Wirtshaus, Zufluchtsort bei Sturm. |

## `BlackboardScope`

Paket `de.swfdtf.ai`. Gültigkeitsbereiche der Blackboard-Hierarchie vom spezifischsten zum allgemeinsten (`#4423`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ENTITY` | Einzelner Agent. |
| `SQUAD` | Trupp. |
| `FACTION` | Fraktion. |
| `GLOBAL` | Ganze Welt. |

## `BtAbortPolicy`

Paket `de.swfdtf.ai`. Abbruch-Policy eines Bedingungs-Dekorators (`#4430`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Die Bedingung wird nur beim Eintritt geprüft. |
| `SELF` | Wird die Bedingung falsch, bricht der eigene laufende Teilbaum ab. |
| `LOWER_PRIORITY` | Wird die Bedingung wahr, bricht ein laufender niederpriorer Geschwisterzweig eines Selektors ab. |
| `BOTH` | `SELF` und `LOWER_PRIORITY`. |

## `BtParallelPolicy`

Paket `de.swfdtf.ai`. Abschlussregel eines Parallel-Knotens (`#4429`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `REQUIRE_ONE` | Erfolg, sobald ein Kind erfolgreich ist; Fehlschlag erst, wenn alle Kinder fehlgeschlagen sind. |
| `REQUIRE_ALL` | Erfolg, wenn alle Kinder erfolgreich sind; Fehlschlag beim ersten fehlgeschlagenen Kind. |

## `BtStatus`

Paket `de.swfdtf.ai`. Ergebnis einer Behavior-Tree-Auswertung (`#4422`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SUCCESS` | Knoten erfolgreich abgeschlossen. |
| `FAILURE` | Knoten fehlgeschlagen. |
| `RUNNING` | Knoten läuft im nächsten Tick weiter. |

## `ContextAssembler.Kind`

Paket `de.swfdtf.ai`. Art eines Kontextabschnitts. Die Reihenfolge der Konstanten ist die Ausgabereihenfolge im Ergebnis.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LORE` | Lore-Eintrag, niedrigste Priorität. |
| `CHARACTER_ARC` | Figurenbogen. |
| `PRECEDING_SCENE` | Vorangehende Szene, Reihenfolge der Eingabe bestimmt die Nähe (erste = nächste Szene). |
| `CURRENT_SCENE` | Aktuelle Szene, immer enthalten. |

## `DailyScheduler.Interrupt`

Paket `de.swfdtf.ai`. Interrupt mit fester Priorität; eine kleinere Ordinalzahl gewinnt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ALARM` | Alarm: alle Bewohner suchen Schutz im Wohnhaus. |
| `STORM` | Sturm: Schutz im Wirtshaus. |

## `DayPhase`

Paket `de.swfdtf.ai`. Tag- oder Nachtphase einer In-Game-Uhrzeit (`#4441`). Tag liegt im Intervall 06:00 bis unter 18:00.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DAY` | Tag: 06:00 bis unter 18:00. |
| `NIGHT` | Nacht: 18:00 bis unter 06:00. |

## `DialogDraftAssistant.Kind`

Paket `de.swfdtf.ai`. Art des Vorschlags.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ALTERNATIVE` | Ersetzt die markierte Zeile. |
| `CONTINUATION` | Fügt nach der markierten Zeile eine neue Zeile derselben Figur ein. |

## `Disposition`

Paket `de.swfdtf.ai`. Haltung einer Fraktion gegenüber einer anderen (`#4442`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HOSTILE` | Feindlich: Angriffe sind erlaubt. |
| `NEUTRAL` | Neutral: keine Angriffe, keine Hilfe. |
| `ALLY` | Verbündet: Hilfe und kein Angriff. |

## `EpisodicMemory.Mode`

Paket `de.swfdtf.ai`. Verfolgungsmodus eines Agenten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PURSUE` | Extrapolierte Position verfolgen. |
| `RETURN` | Zum Ausgangspunkt zurückkehren. |

## `GoapPlanner.Direction`

Paket `de.swfdtf.ai`. Suchrichtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FORWARD` | Vorwärtssuche vom Startzustand. |
| `BACKWARD` | Rückwärtssuche (Regression) vom Ziel. |

## `GoapReplanMonitor.Event`

Paket `de.swfdtf.ai`. Ergebnis eines Ticks.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KEPT` | Plan unverändert (ggf. um erledigte Aktionen gekürzt). |
| `PLANNED` | Erstmals geplant. |
| `INVALIDATED` | Neu geplant, weil der Plan ungültig wurde. |
| `CHEAPER` | Auf einen günstigeren Alternativpfad gewechselt. |
| `DONE` | Ziel erfüllt. |
| `NO_PLAN` | Kein Plan möglich. |

## `PerceptionSightSensor.Bone`

Paket `de.swfdtf.ai`. Knochenpunkte des Ziels in der Raycast-Reihenfolge.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HEAD` | Kopf, zuerst geprüft. |
| `PELVIS` | Becken. |
| `FEET` | Füße. |

## `PerceptionSightSensor.Zone`

Paket `de.swfdtf.ai`. Zone im Sichtkegel, in der das Ziel liegt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Außerhalb des Kegels: keine Stufe 2. |
| `FOVEAL` | Im fovealen Kegel. |
| `PERIPHERAL` | Im peripheren Kegel. |

## `PerceptionState`

Paket `de.swfdtf.ai`. Wahrnehmungszustand eines Agenten, aufsteigend nach Dringlichkeit (`#4439`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNAWARE` | Nichts Auffälliges wahrgenommen. |
| `SUSPICIOUS` | Verdacht durch leises Geräusch. |
| `ALERT` | Alarm, z. B. durch einen Schuss. |

## `PlaceholderAudit.Severity`

Paket `de.swfdtf.ai`. Schweregrad eines Fundes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ERROR` | Blockiert den Release-Build. |
| `WARNING` | Meldet den Fund, blockiert den Release-Build nicht. |

## `PlaceholderKind`

Paket `de.swfdtf.ai`. Art eines KI-erzeugten Platzhalters (`#6046`, `#6047`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VOICE` | Platzhalter-Sprachausgabe; verbleibt sie im Release-Build, ist das ein Fehler (`#6046`). |
| `STORYBOARD_IMAGE` | Storyboard-Platzhalterbild; verbleibt es im Release-Build, ist das eine Warnung (`#6047`). |

## `ProofreadFinding.Category`

Paket `de.swfdtf.ai`. Art eines Fundes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SPELLING` | Rechtschreibung. |
| `GRAMMAR` | Grammatik und Kommasetzung. |
| `TYPOGRAPHY` | Zeichensetzung, Leerzeichen, Großschreibung. |
| `REPETITION` | Wortwiederholung. |

## `SoundClass`

Paket `de.swfdtf.ai`. Klassifikation akustischer Ereignisse (`#4439`) mit Quellpegel bei 1 m und maximaler Hörreichweite.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FOOTSTEP` | Schrittgeräusch: leise, kurze Reichweite. |
| `GUNSHOT` | Schuss: laut, große Reichweite, löst Alarm aus. |
| `VOICE` | Stimme: mittlerer Pegel und Reichweite. |

## `SoundMaterial`

Paket `de.swfdtf.ai`. Material einer Wand mit Transmissionsverlust (`#4439`). Der Wert ist die Dämpfung in dB je Durchquerung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONCRETE` | Beton: dichte Wand, hohe Dämpfung. |
| `BRICK` | Ziegel. |
| `WOOD` | Holz: geringe Dämpfung. |
| `GLASS` | Glas: kaum Dämpfung. |

## `SquadAttackCoordinator.AttackKind`

Paket `de.swfdtf.ai`. Angriffsart, für die ein Token benötigt wird.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MELEE` | Nahkampf. |
| `RANGED` | Fernkampf. |

## `SquadAttackCoordinator.Role`

Paket `de.swfdtf.ai`. Rolle eines Gegners im aktuellen Moment.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ATTACK` | Hält ein Token und greift an. |
| `FLANK` | Weicht seitlich auf eine Flankenposition aus. |
| `WAIT` | Wartet auf einer äußeren Position. |

## `TransmissionLog.Outcome`

Paket `de.swfdtf.ai`. Ergebnis einer protokollierten Anfrage.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SENT` | Anfrage gesendet und beantwortet. |
| `FAILED` | Anfrage gesendet, Anbieter lieferte keine Antwort. |
| `BLOCKED_NOT_APPROVED` | Nicht gesendet: Anbieter nicht freigegeben oder Trainingsnutzung nicht deaktiviert. |
| `BLOCKED_BUDGET` | Nicht gesendet: Monatsbudget erschöpft. |

## `UtilityCurve.Type`

Paket `de.swfdtf.ai`. Kurvenform.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LINEAR` | Gerade. |
| `QUADRATIC` | Parabel. |
| `LOGISTIC` | S-Kurve. |
| `SINE` | Sinusbogen. |

## `AssetDependencyGraph.Kind`

Paket `de.swfdtf.assets`. Knotenart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SOURCE` | Quelldatei eines Assets. |
| `SETTINGS` | Importeinstellungen eines Assets. |
| `IMPORT` | Importschritt eines Assets. |
| `ARTIFACT` | Erzeugtes Artefakt eines Assets. |

## `AssetHandle.State`

Paket `de.swfdtf.assets`. Ladezustand aus Sicht eines Handles.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOADING` | Ladevorgang läuft. |
| `READY` | Asset ist geladen und nutzbar. |
| `FAILED` | Laden ist fehlgeschlagen (`error()`). |
| `RELEASED` | Dieser Handle wurde freigegeben. |

## `AssetIoScheduler.Priority`

Paket `de.swfdtf.assets`. Prioritätsklassen in absteigender Dringlichkeit.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IMMEDIATE` | Sofort benötigt (blockiert sonst den aktuellen Frame). |
| `SCENE` | Für die aktuelle bzw. gerade startende Szene erforderlich. |
| `PREFETCH` | Vorausladen für absehbar benötigte Inhalte. |
| `BACKGROUND` | Niedrigste Klasse (Caches aufwärmen, Thumbnails …). |

## `AssetMemoryBudget.Category`

Paket `de.swfdtf.assets`. Budgetkategorie.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TEXTURE` | Texturen. |
| `AUDIO` | Audiodaten. |
| `MESH` | Meshes. |

## `AssetReferenceRegistry.Strength`

Paket `de.swfdtf.assets`. Verbindlichkeit einer Asset-Referenz.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HARD` | Zwingend mitzuladende Abhängigkeit. |
| `SOFT` | Optionale, erst bei explizitem Bedarf zu ladende Referenz. |

## `AtomicArtifactWriter.Stage`

Paket `de.swfdtf.assets`. Schreibstufen, an denen eine `Probe` den Ablauf unterbrechen kann.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CHUNK_WRITTEN` | Nach jedem geschriebenen Block der temporären Datei. |
| `BEFORE_MOVE` | Temporäre Datei vollständig geschrieben und synchronisiert, Umbenennen steht bevor. |
| `AFTER_MOVE` | Zieldatei ist atomar ersetzt. |

## `AudioImporter.Category`

Paket `de.swfdtf.assets`. Audiokategorie mit Ziel-Lautheit.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BGM` | Hintergrundmusik, −16 LUFS. |
| `SE` | Soundeffekte, −20 LUFS. |
| `VOICE` | Sprachausgabe, −19 LUFS. |

## `CompositeCacheKey.Factor`

Paket `de.swfdtf.assets`. Einzelner Einflussfaktor eines zusammengesetzten Cache-Schlüssels.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SOURCE` | Hash der Quelldatei. |
| `SETTINGS` | Hash der Importeinstellungen. |
| `IMPORTER` | Importer-ID oder -Version. |
| `PLATFORM` | Zielplattform (z. B. `desktop-vulkan`, `web-wasm32`). |
| `DEPENDENCIES` | Hashes der direkten/transitiven Abhängigkeiten. |

## `ReferenceCheckedImporter.Kind`

Paket `de.swfdtf.assets`. Quellformat, dessen Referenzen geprüft werden.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GLTF` | glTF 2.0 / GLB. |
| `TILED` | Tiled TMX/TMJ. |
| `LIVE2D` | Live2D `model3.json`. |

## `SceneAssetManifest.Kind`

Paket `de.swfdtf.assets`. Art eines Assets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TEXTURE` | Bild/Textur. |
| `AUDIO` | Audiodatei. |

## `TiledMap.Shape`

Paket `de.swfdtf.assets`. Form eines Objekts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RECTANGLE` | Rechteck (oder Kachelobjekt, wenn `gid != 0`). |
| `ELLIPSE` | Ellipse. |
| `POINT` | Punkt. |
| `POLYGON` | Geschlossenes Polygon. |
| `POLYLINE` | Offener Linienzug. |

## `AudioDecoder.Waveform`

Paket `de.swfdtf.audio`. Procedural synthesizer waveforms supporting click-free Java synthesis (`#0446`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SINE` | Pure sine wave. |
| `TRIANGLE` | Symmetric triangle wave. |
| `FILTERED_NOISE` | One-pole lowpass filtered deterministic pseudo-noise. |

## `AudioDsp.EqPreset`

Paket `de.swfdtf.audio`. Configurable equalizer presets for listening comfort and vocal intelligibility (`#0468`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLAT` | Unmodified neutral pass-through. |
| `NIGHT_MODE` | Night listening curve attenuating sub-bass rumble and gently lifting 1-4 kHz presence. |
| `VOICE_CLARITY` | Crisp speech presence emphasizing 1-4 kHz voice band. |

## `AudioDsp.FilterType`

Paket `de.swfdtf.audio`. Filter topology supported by `BiquadFilter`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOWPASS` | Attenuates frequencies above the cutoff frequency. |
| `HIGHPASS` | Attenuates frequencies below the cutoff frequency. |
| `BANDPASS` | Passes frequencies within a band around the center frequency. |

## `AudioRuntimeServices.ReverbPreset`

Paket `de.swfdtf.audio`. Acoustic reverb preset supporting OpenAL EFX or smooth no-op fallback (`#0433`, `#0457`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Dry no-reverb acoustics. |
| `CAVE` | Damp deep cavern tail. |
| `UNDERWATER` | Submersed muffled underwater acoustics. |
| `FLASHBACK` | Dreamy long flashback wash. |
| `CATHEDRAL` | Large stone cathedral hall reverb. |
| `FOREST` | Subtle outdoor woodland reflections. |

## `AudioRuntimeServices.SourcePriority`

Paket `de.swfdtf.audio`. Source pooling priority tier preventing transient SFX bursts from cutting BGM or voice (`#0438`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SFX` | Low-priority sound effect eligible for eviction. |
| `AMBIENT` | Background ambience channel. |
| `BGM` | Primary background music stream (protected). |
| `VOICE` | Spoken dialogue voice track (highest protection). |

## `AudioRuntimeServices.TeardownStep`

Paket `de.swfdtf.audio`. OpenAL context/source/buffer shutdown stage order (`#0491`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SOURCES` | Stop and delete active OpenAL sources first. |
| `BUFFERS` | Delete OpenAL buffers once detached from sources. |
| `CONTEXT` | Clear current context and destroy ALC context. |
| `DEVICE` | Close physical ALC device last. |

## `CabinetSimulator.Cabinet`

Paket `de.swfdtf.audio`. Eingebaute Boxen mit unterschiedlicher Mittenresonanz.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `COMBO` | Kleine Combo, Resonanz bei 1,8 kHz. |
| `STACK` | 4x12-Stack, Resonanz bei 700 Hz. |
| `RADIO` | Kofferradio, Resonanz bei 3 kHz. |

## `ClosedCaptionQueue.CaptionCategory`

Paket `de.swfdtf.audio`. Accessibility caption category distinguishing spoken dialogue, sound effects, and music cues.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DIALOGUE` | Spoken dialogue line. |
| `SFX` | Sound effect cue. |
| `MUSIC` | Music cue. |

## `ClosedCaptionQueue.Priority`

Paket `de.swfdtf.audio`. Accessibility caption priority tier preventing ambient descriptions from hiding story alerts (`#0467`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AMBIENT` | Subtle background ambience cue. |
| `STORY` | Standard story dialogue or SFX caption. |
| `CRITICAL` | High-priority warning or critical alert kept at front of queue. |

## `CueContainer.Mode`

Paket `de.swfdtf.audio`. Auswahlverfahren.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SHUFFLE_NO_REPEAT` | Jede Variante einmal, bevor sich eine wiederholt. |
| `WEIGHTED_RANDOM` | Zufall nach Gewichten. |
| `STEP_SEQUENCE` | Der Reihe nach. |
| `SWITCH_BY_VARIABLE` | Die Variante, deren Schlüssel dem Wert der Variablen entspricht. |

## `Lfo.Shape`

Paket `de.swfdtf.audio`. Wellenform.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SINE` | Sinus. |
| `SAMPLE_AND_HOLD` | Zufallswert je Periode (Sample &amp; Hold). |

## `LipSyncAnalyzer.MouthShape`

Paket `de.swfdtf.audio`. Discrete mouth animation state driven by smoothed voice openness.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CLOSED` | Mouth closed (below half-open threshold). |
| `HALF_OPEN` | Mouth partially open. |
| `OPEN` | Mouth fully open. |

## `LipSyncLanguagePack`

Paket `de.swfdtf.audio`. Sprachprofil fürs Lip-Sync (`#2183`): Silbentrennung und Visem-Gewichte je Sprache. Japanisch trennt Moren aus Kana oder Romaji; `FV` kommt dort nicht vor.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GERMAN` | Deutsch. |
| `ENGLISH` | Englisch. |
| `JAPANESE` | Japanisch. |
| `SPANISH` | Spanisch. |

## `MediumAcoustics.Medium`

Paket `de.swfdtf.audio`. Medium mit Grenzfrequenz, Resonanz, Schallgeschwindigkeit und Pegel.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AIR` | Luft, unverändert. |
| `WATER` | Unterwasser mit Resonanz. |
| `FOG` | Nebel dämpft Höhen leicht. |
| `VACUUM` | Vakuum trägt keinen Schall. |

## `ModulationEffect.Mode`

Paket `de.swfdtf.audio`. Effektart mit Grundverzögerung bzw. Grundfrequenz.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CHORUS` | Drei modulierte Verzögerungen um 15 ms. |
| `FLANGER` | Kurze modulierte Verzögerung um 1 ms mit Rückkopplung. |
| `PHASER` | Sechs Allpässe erster Ordnung um 1 kHz. |

## `MusicTransitionScheduler.Quantize`

Paket `de.swfdtf.audio`. Quantisierungsmodus eines Wechsels.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NEXT_BEAT` | Nächster Schlag. |
| `NEXT_BAR` | Nächster Taktanfang. |
| `NEXT_MARKER` | Nächster deklarierter Marker. |
| `IMMEDIATE_CROSSFADE` | Sofortiger Crossfade ohne Raster. |

## `Phoneme`

Paket `de.swfdtf.audio`. Phoneminventar der deutschen Grapheme-zu-Phonem-Regeln samt akustischer Artikulationsparameter (`#2044`). Die Parameter (Formanten, Rauschgrenze, relativer Pegel zum lautesten Vokal, Mindestdauer) bilden die akustischen Prototypen des `ForcedAligner`. Diphthonge werden von `GermanG2p` in zwei Phoneme zerlegt.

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

## `Phoneme.Kind`

Paket `de.swfdtf.audio`. Lautklasse.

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

## `PlaybackProfile`

Paket `de.swfdtf.audio`. Ausgabeprofile für typische Wiedergabegeräte (`#2127`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HEADPHONES` | Kopfhörer: Übersprechen zwischen den Ohren. |
| `TV` | Fernseher: Hochpass bei 60 Hz und sanfte Verdichtung lauter Spitzen. |
| `HANDHELD_SPEAKER` | Handheld-Lautsprecher: virtueller Bass und Hochpass bei 110 Hz. |

## `PolyBlepSynth.FilterMode`

Paket `de.swfdtf.audio`. Filtermodus eines SVF.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOWPASS` | Tiefpass. |
| `HIGHPASS` | Hochpass. |
| `BANDPASS` | Bandpass. |

## `PolyBlepSynth.Waveform`

Paket `de.swfdtf.audio`. Oszillator-Wellenformen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SAW` | Sägezahn. |
| `PULSE` | Puls mit einstellbarer Breite. |
| `TRIANGLE` | Dreieck (integrierter bandbegrenzter Rechteck). |
| `NOISE` | Weißes Rauschen. |

## `SidechainRoutingMatrix.Detector`

Paket `de.swfdtf.audio`. Pegeldetektor der Quelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RMS` | Gleitender Effektivwert (10 ms). |
| `PEAK` | Spitzenwert mit 20 ms Abklingen. |

## `SmfParser.Kind`

Paket `de.swfdtf.audio`. Ereignisart.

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

## `SoundscapeCycle.Layer`

Paket `de.swfdtf.audio`. Schichten mit Mittelpunkt und halber Breite in Stunden.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SONGBIRDS` | Singvögel am Morgen. |
| `CICADAS` | Zikaden am Nachmittag. |
| `CRICKETS` | Grillen am Abend. |
| `OWLS` | Eulen in der Nacht. |

## `SoundscapeCycle.Season`

Paket `de.swfdtf.audio`. Jahreszeit.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SPRING` | Frühling. |
| `SUMMER` | Sommer. |
| `AUTUMN` | Herbst. |
| `WINTER` | Winter: keine Insekten, weniger Vögel. |

## `StateVariableFilter.Mode`

Paket `de.swfdtf.audio`. Filtercharakteristik.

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

## `StateVariableFilter.Slope`

Paket `de.swfdtf.audio`. Flankensteilheit; entspricht der Anzahl kaskadierter Zweipol-Stufen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DB_12` | 12 dB/Oktave (eine Stufe). |
| `DB_24` | 24 dB/Oktave (zwei Stufen). |
| `DB_48` | 48 dB/Oktave (vier Stufen). |

## `TapeDelay.Division`

Paket `de.swfdtf.audio`. Notenwert der Verzögerung in Viertelschlägen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `QUARTER` | Viertel. |
| `DOTTED_EIGHTH` | Punktierte Achtel. |
| `SIXTEENTH_TRIPLET` | Sechzehntel-Triole. |

## `TempoMap.GridKind`

Paket `de.swfdtf.audio`. Art eines Raster-Ereignisses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BAR` | Taktanfang (`on_bar`). |
| `BEAT` | Schlag (`on_beat`). |

## `VirtualVoiceSystem.Stealing`

Paket `de.swfdtf.audio`. Welche Stimme eine volle Gruppe verliert.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OLDEST` | Die am längsten läuft. |
| `QUIETEST` | Die am leisesten beim Hörer ankommt. |
| `FURTHEST` | Die am weitesten entfernt ist. |

## `Viseme`

Paket `de.swfdtf.audio`. Mundformen nach Preston Blair (`#2043`).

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

## `VoiceChangerPreset`

Paket `de.swfdtf.audio`. Abrufbare Stimmverfremdungen (`#2135`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RADIO` | Funkgerät: auf 400 Hz bis 3 kHz begrenzt. |
| `HELMET` | Helm: kurzer Kammfilter. |
| `DEMON` | Dämon: 5 Halbtöne tiefere Zweitstimme und leises, rückwärts anschwellendes Echo 40 ms voraus. |
| `HOLO` | Holo: Ringmodulation mit 60 Hz. |

## `VoiceChatMixer.Channel`

Paket `de.swfdtf.audio`. Ziel eines Spielers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PROXIMITY` | Räumlich in der Nähe. |
| `TEAM_RADIO` | Team-Funk. |

## `VoicePriorityDucker.Role`

Paket `de.swfdtf.audio`. Rollen, die wichtigste zuerst.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PROTAGONIST` | Hauptfigur. |
| `NARRATOR` | Erzählstimme. |
| `NPC` | Nebenfigur. |
| `RADIO` | Funk und Hintergrundgerede. |

## `Waveshaper.Curve`

Paket `de.swfdtf.audio`. Kennlinie.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TANH` | Symmetrische `tanh`-Sättigung. |
| `TRIODE` | Asymmetrischer Trioden-Clip (negative Halbwelle begrenzt früher). |
| `WAVEFOLDER` | Sinus-Wavefolder. |

## `AccessibilityInputBus.Phase`

Paket `de.swfdtf.core`. Phase einer virtuellen Aktion.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PRESS` | Drücken und halten. |
| `RELEASE` | Loslassen. |
| `TAP` | Drücken in diesem Frame, Loslassen beim nächsten `pump`. |

## `AccessibilityInputBus.VirtualAction`

Paket `de.swfdtf.core`. Abstrakte Aktionen, auf die sich alle Standard-Menüs und Arena-Szenen bedienen lassen.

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

## `AdaptiveBitrateController.Trend`

Paket `de.swfdtf.core`. Regelzustand nach einem Bericht.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INCREASE` | Bitrate wird erhöht. |
| `HOLD` | Bitrate bleibt. |
| `DECREASE` | Bitrate wurde gesenkt. |

## `AdaptiveTriggerProfile.Mode`

Paket `de.swfdtf.core`. Effektmodi.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OFF` | Kein Widerstand. |
| `FEEDBACK` | Konstanter Widerstand ab einer Startzone. |
| `WEAPON` | Abzugs-Widerstand zwischen Start- und Endzone, der danach „durchbricht“. |
| `VIBRATION` | Vibration ab einer Startzone. |
| `SLOPE_FEEDBACK` | Linear interpolierter Widerstand zwischen zwei Zonen. |
| `MULTI_POS_VIBRATION` | Vibration mit eigener Amplitude je Zone. |

## `AdaptiveTriggerProfile.Trigger`

Paket `de.swfdtf.core`. Die beiden adaptiven Trigger.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `L2` | Linker Trigger. |
| `R2` | Rechter Trigger. |

## `AspectRatioPolicy.Bars`

Paket `de.swfdtf.core`. Art der Balken um den Viewport.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Keine Balken: Viewport füllt das Fenster. |
| `LETTERBOX` | Balken oben und unten (Fenster ist höher als der Viewport). |
| `PILLARBOX` | Balken links und rechts (Fenster ist breiter als der Viewport). |

## `AssetJobScope.AssetKind`

Paket `de.swfdtf.core`. Art des zu ladenden Assets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TEXTURE` | Bild-/Texturdaten (z. B. PNG/DDS-Dekodierung). |
| `SHADER` | Shader-Quellen oder -Bytecode. |
| `VJAVA_SCRIPT` | `.vjava`-Skriptdatei oder -Modul. |
| `GENERIC` | Sonstige Asset-Daten. |

## `AssetJobScope.ShutdownPolicy`

Paket `de.swfdtf.core`. Fehlerbehandlungs-Strategie analog zu `StructuredTaskScope`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SHUTDOWN_ON_FAILURE` | Bricht bei erstem Fehler eines Subtasks automatisch alle Geschwister- und Child-Scopes ab. |
| `WAIT_ALL` | Wartet auf alle Subtasks und sammelt eventuelle Fehler. |

## `AssetJobScope.SubtaskState`

Paket `de.swfdtf.core`. Lebenszyklus-Zustand eines geforkten Ladejobs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNAVAILABLE` | Läuft noch oder wurde noch nicht abgeschlossen. |
| `SUCCESS` | Erfolgreich abgeschlossen. |
| `FAILED` | Mit Ausnahme fehlgeschlagen. |
| `CANCELLED` | Durch Scope-Abbruch oder Thread-Interrupt beendet. |

## `BindingConflictDialogModel.Choice`

Paket `de.swfdtf.core`. Auswahl im Dialog.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SWAP` | Tauschen: die andere Aktion bekommt die bisherige Belegung. |
| `DUPLICATE` | Doppelt belegen. |
| `CANCEL` | Abbrechen. |

## `BlenderViewportPreset.Action`

Paket `de.swfdtf.core`. Auslösbare Viewport-Aktion.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Keine. |
| `ORBIT` | Kamera umkreisen. |
| `PAN` | Ansicht verschieben. |

## `ChordResolver.Kind`

Paket `de.swfdtf.core`. Ereignisart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FIRE` | Aktion auslösen. |
| `CANCEL` | Spekulativ ausgelöste Aktion zurücknehmen. |

## `ChordResolver.Policy`

Paket `de.swfdtf.core`. Umgang mit Einzelaktionen einer Chord-Taste.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HOLD` | Einzelaktion bis zum Ablauf des Fensters unterdrücken. |
| `SPECULATIVE` | Einzelaktion sofort feuern und beim Chord zurücknehmen. |

## `CopilotInputCombiner.SourceKind`

Paket `de.swfdtf.core`. Art einer Eingabequelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GAMEPAD` | Physischer oder virtueller Gamepad-Slot im `InputManager`. |
| `KEYBOARD` | Tastaturprofil über `InputManager`-Tastenstatus. |

## `DancePadProfile.Panel`

Paket `de.swfdtf.core`. Trittfelder.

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

## `DeviceTierClassifier.Tier`

Paket `de.swfdtf.core`. Leistungsklassen eines Geräts, von schwach nach stark.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOW` | Schwaches Gerät: integrierte Grafik, wenig Speicher oder langsame CPU. |
| `MID` | Mittleres Gerät. |
| `HIGH` | Starkes Gerät: dedizierte oder moderne Unified-Memory-Grafik, viel Speicher, schnelle CPU. |

## `DualSenseTouchpadMapper.Swipe`

Paket `de.swfdtf.core`. Wischrichtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UP` | Nach oben. |
| `DOWN` | Nach unten. |
| `LEFT` | Nach links. |
| `RIGHT` | Nach rechts. |

## `DwellClickController.ClickKind`

Paket `de.swfdtf.core`. Konkrete Klickart eines ausgelösten `PointerClick`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT_CLICK` | Primärer Mausklick. |
| `RIGHT_CLICK` | Sekundärer Mausklick. |
| `DRAG_START` | Beginn eines Drag-Vorgangs (Maustaste gedrückt halten). |
| `DRAG_END` | Abschluss eines Drag-Vorgangs (Maustaste loslassen). |

## `DwellClickController.DwellMode`

Paket `de.swfdtf.core`. Aktionsmodus bei Ablauf der Verweildauer.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT_CLICK` | Normaler primärer Linksklick. |
| `RIGHT_CLICK` | Sekundärer Rechtsklick (Kontextmenü). |
| `DRAG` | Umschalten zwischen Drag-Start und Drag-Ende. |

## `EngineKernel.State`

Paket `de.swfdtf.core`. Lebenszyklus des Kerns.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONFIGURING` | Subsysteme werden registriert. |
| `RUNNING` | Alle Subsysteme laufen. |
| `STOPPED` | Gestoppt (endgültig). |

## `EngineLogger.Level`

Paket `de.swfdtf.core`. Severity levels supported by `EngineLogger`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DEBUG` | Diagnostic debug message. |
| `INFO` | Informational message. |
| `WARN` | Non-fatal warning message. |
| `ERROR` | Error message. |

## `EngineMode`

Paket `de.swfdtf.core`. Execution mode of the KAGAYAKI runtime.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STUDIO_DUAL_WINDOW` | Development and authoring mode presenting both the Studio tool window (Window A) and the live game execution window (Window B). |
| `STANDALONE_GAME` | Exported or standalone runtime mode presenting only the game window (Window B) without Studio authoring overhead. |

## `FovSensitivity.Mode`

Paket `de.swfdtf.core`. Kameramodus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HIP_FIRE` | Ohne Zoom. |
| `AIM_DOWN_SIGHTS` | Gezoomt zielen. |
| `FREE_CAMERA` | Freie Kamera. |

## `FrameLinearArena.Mode`

Paket `de.swfdtf.core`. Thread-Modell der Arena.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONFINED` | Nur der erzeugende Thread darf allozieren und zurücksetzen. |
| `SHARED` | Beliebige Threads dürfen allozieren (lock-freier CAS-Bump). |

## `FrameProfiler.ClockMode`

Paket `de.swfdtf.core`. Zeitquelle der Marker.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TICKER` | Ticker-Thread liefert Zeitstempel (≈ 30 ns Auflösung, ein spinnender Kern). |
| `PRECISE` | Direkter `System#nanoTime()`-Aufruf je Marker. |

## `GamepadNavigationRouter.NavigationDirection`

Paket `de.swfdtf.core`. Discrete UI navigation events emitted by `GamepadNavigationRouter`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UP` | Navigate upward. |
| `DOWN` | Navigate downward. |
| `LEFT` | Navigate left. |
| `RIGHT` | Navigate right. |
| `CONFIRM` | Confirm selection. |
| `CANCEL` | Cancel or go back. |

## `GazeScrollMenu.Mode`

Paket `de.swfdtf.core`. Wählbare Aktionen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT_CLICK` | Linksklick. |
| `RIGHT_CLICK` | Rechtsklick. |
| `DOUBLE_CLICK` | Doppelklick. |
| `SCROLL` | Blickgesteuertes Scrollen. |

## `GcPauseBudgetRunner.Collector`

Paket `de.swfdtf.core`. Erkannter oder angeforderter Garbage Collector.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ZGC` | ZGC (unter Java 21/22 mit `-XX:+ZGenerational`). |
| `G1` | Garbage-First (G1GC). |
| `SERIAL` | Serial GC. |
| `PARALLEL` | Parallel GC. |
| `OTHER` | Sonstiger Collector. |

## `GcProfileSelector.Collector`

Paket `de.swfdtf.core`. Garbage Collector.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GENERATIONAL_ZGC` | Generational ZGC. |
| `G1` | G1. |
| `SERIAL` | Serial. |

## `GcProfileSelector.Target`

Paket `de.swfdtf.core`. Zielplattform.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DESKTOP` | Desktop-Betriebssysteme. |
| `MOBILE` | Mobilgeräte. |
| `WEB` | Browser. |

## `GpuFormatNegotiator.Api`

Paket `de.swfdtf.core`. Grafik-API des Kontexts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OPENGL` | Desktop-OpenGL (Core/Compat). |
| `OPENGL_ES` | OpenGL ES / WebGL 2. |

## `GpuFormatNegotiator.TextureFormat`

Paket `de.swfdtf.core`. Texturformatfamilien in Präferenzreihenfolge.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BC7` | BC7 (BPTC). |
| `S3TC` | S3TC/BC3 (DXT5). |
| `ASTC` | ASTC LDR. |
| `ETC2` | ETC2/EAC. |
| `RGBA8` | Unkomprimiert. |

## `GpuLifecycleMachine.Action`

Paket `de.swfdtf.core`. GPU-Aktionen, die ein Übergang auslöst.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RESTORE` | Alte Handles verwerfen und alle Ressourcen neu erzeugen (braucht Kontext). |
| `DRAW` | Mit den Ressourcen zeichnen (braucht Kontext und gültige Ressourcen). |

## `GpuLifecycleMachine.Event`

Paket `de.swfdtf.core`. Plattform- und Frame-Ereignisse.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SUSPEND` | App geht in den Hintergrund. |
| `RESUME` | App kommt in den Vordergrund. |
| `CONTEXT_LOST` | Der GL-Kontext ist verloren. |
| `CONTEXT_RESTORED` | Ein neuer GL-Kontext ist aktuell. |
| `FRAME_BEGIN` | Ein Frame beginnt. |
| `DRAW` | Im Frame wird gezeichnet. |
| `FRAME_END` | Der Frame endet. |

## `GpuTimestampProfiler.Pass`

Paket `de.swfdtf.core`. Instrumentierte Render-Pässe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SHADOW` | Schatten-Pass. |
| `GEOMETRY` | Geometrie-Pass. |
| `POST_FX` | Post-Processing. |
| `TEXT` | Text-Rendering. |
| `STUDIO_UI` | Studio-UI. |

## `GyroClutchController.ActivationMode`

Paket `de.swfdtf.core`. Betriebsmodus der Clutch-Steuerung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CLUTCH_PAUSE` | Aktive Quelle pausiert Gyro-Aiming (klassisches Ratcheting-Aussetzen). |
| `HOLD_TO_ENABLE` | Gyro-Aiming ist nur aktiv, solange eine Quelle berührt/gehalten wird (z. B. Touchpad-On). |
| `TOGGLE` | Steigende Flanke der Quelle schaltet Gyro-Pause abwechselnd ein und aus. |

## `GyroClutchController.ClutchSource`

Paket `de.swfdtf.core`. Unterstützte physische Auslösequellen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DEDICATED_BUTTON` | Dedizierte Clutch-Taste auf Gamepad oder Tastatur. |
| `CAPACITIVE_TOUCHPAD` | Kapazitive Berührung auf dem DualSense-/Steam-Deck-Touchpad. |
| `TRIGGER_HALF_PULL` | Analoger Trigger-Halbzug ab Schwellwert mit Hysterese. |

## `HybridAimRouter.Tool`

Paket `de.swfdtf.core`. Art des Zeigers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TOUCH` | Finger. |
| `STYLUS` | Stift. |

## `InputDeviceAndAccessibilityServices.ControllerGlyphStyle`

Paket `de.swfdtf.core`. Controller family glyph sets auto-detected from USB VID/PID or device names (`#0672`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `XBOX` | Microsoft Xbox buttons (A/B/X/Y). |
| `PLAYSTATION` | Sony DualSense/DualShock PlayStation buttons (Cross/Circle/Square/Triangle). |
| `NINTENDO` | Nintendo Switch Pro buttons (B/A/Y/X). |
| `GENERIC_ABXY` | Generic ABXY fallback. |

## `InputDeviceAndAccessibilityServices.KeyboardLayoutScancodeMapper.Layout`

Paket `de.swfdtf.core`. Supported physical layout presets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `QWERTY` | Standard US QWERTY layout. |
| `QWERTZ` | German QWERTZ layout. |
| `AZERTY` | French AZERTY layout (ZQSD). |
| `DVORAK` | Dvorak layout (,AOE). |

## `InputDeviceAndAccessibilityServices.OneHandControlPreset`

Paket `de.swfdtf.core`. One-handed accessibility control profiles (`#0608`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STANDARD` | Standard two-handed keyboard + mouse layout. |
| `MOUSE_ONLY` | Mouse-only layout exposing full navigation via mouse buttons and QuickMenu. |
| `LEFT_HAND_KEYBOARD` | Left-hand-only layout mapping advance, confirm, skip, and WASD around left keyboard cluster. |

## `InputDeviceAndAccessibilityServices.TouchGesture`

Paket `de.swfdtf.core`. Recognized high-level touch gesture output (`#0606`, `#0671`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | No gesture completed. |
| `TAP_ADVANCE` | Primary single-finger tap / dialogue advance. |
| `TWO_FINGER_MENU` | Two-finger tap mapped cleanly to right-click / menu open. |
| `SWIPE_LEFT` | Horizontal swipe left (previous page). |
| `SWIPE_RIGHT` | Horizontal swipe right (next page). |

## `InputReplayStream.Kind`

Paket `de.swfdtf.core`. Art eines aufgezeichneten Ereignisses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INPUT` | Spieler-Input; Wert = `(action << 32) \| (value & 0xFFFFFFFF)`. |
| `CHOICE` | Gewählter Choice-Index. |
| `RANDOM` | Vom deterministischen PRNG gelieferter 64-Bit-Wert. |
| `RULESET` | Fingerabdruck des Turnier-Regelsatzes (`#2510`). |

## `InputWorkflowAndMacroServices.EscapeAction`

Paket `de.swfdtf.core`. Escape / right-click resolution action (`#0625`, `#0638`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RESTORE_HIDDEN_HUD` | Re-show hidden HUD before opening menu. |
| `CLOSE_MODAL` | Close topmost open modal/subscreen. |
| `TRIGGER_ROLLBACK` | Trigger dialogue rollback (when right-click behavior is ROLLBACK). |
| `OPEN_MENU` | Open game pause / main menu. |

## `InputWorkflowAndMacroServices.InputLayer`

Paket `de.swfdtf.core`. Layered input routing tiers ensuring modals block arena &amp; dialogue cleanly (`#0618`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SCREEN_MODAL` | Top modal overlay (Input dialog, Confirm modal, Settings overlay). |
| `DEBUG_OVERLAY` | Studio debug / flow-jump overlay. |
| `ARENA` | Interactive WASD / 3D arena gameplay. |
| `DIALOGUE` | Visual novel dialogue and choices. |

## `JavaBlockDryRunner.Outcome`

Paket `de.swfdtf.core`. Ausgang eines Dry-Runs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OK` | Der Block endete im Zeitlimit ohne Ausnahme. |
| `EXCEPTION` | Der Block warf eine Ausnahme; sie steht in `Result#error()`. |
| `TIMEOUT` | Der Block überschritt das Zeitlimit und wurde zum Abbruch aufgefordert. |

## `MultiTriggerInputNode.State`

Paket `de.swfdtf.core`. Zustand des deterministischen Zustandsautomaten pro Taste.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IDLE` | Ruhezustand, Taste unbetätigt. |
| `PRESSED_FIRST` | Erster Druck aktiv, Warten auf Hold-Schwelle oder Loslassen. |
| `HOLDING` | Hold wurde ausgelöst, Taste wird noch gehalten. |
| `AWAITING_SECOND_TAP` | Erster Tap wurde losgelassen; warte auf zweiten Druck bis Fensterende. |
| `PRESSED_SECOND` | Zweiter Druck aktiv nach bereits ausgelöstem Double-Tap. |

## `MultiTriggerInputNode.TriggerKind`

Paket `de.swfdtf.core`. Ausgelöster Aktionspfad.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SHORT_TAP` | Kurzes Tippen nach Ablauf/ohne Double-Tap-Fenster. |
| `HOLD` | Gehaltene Eingabe über die Hold-Schwelle hinaus. |
| `DOUBLE_TAP` | Zweiter Druck innerhalb des Double-Tap-Fensters. |

## `NativeResourceLeakDetector.ResourceKind`

Paket `de.swfdtf.core`. Kategorie einer überwachten nativen Ressource.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DIRECT_BYTE_BUFFER` | Nativer `ByteBuffer` oder über `MemoryUtil` allozierter Speicherblock. |
| `GL_TEXTURE` | OpenGL-2D-Textur-Handle (`glGenTextures`). |
| `GL_HANDLE` | Sonstiges OpenGL-Objekt-Handle (VBO, VAO, FBO, Shader, Query). |
| `AL_HANDLE` | OpenAL-Objekt-Handle (Buffer oder Source). |

## `NativeSlabAllocator.Mode`

Paket `de.swfdtf.core`. Thread-Sicherheitsmodell des Allocators.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONFINED` | Nur für den erzeugenden Thread (ohne Lock-Overhead). |
| `SHARED` | Thread-sicher über internen `ReentrantLock`. |

## `NetRole.Execution`

Paket `de.swfdtf.core`. Ausführungskontext eines Codeblocks.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EVERYWHERE` | Läuft überall. |
| `SERVER_ONLY` | Nur auf dem Server bzw. der Sitzungs-Autorität (genau einmal pro Sitzung). |
| `AUTHORITY` | Nur dort, wo die Autorität über das Objekt liegt. |
| `OWNER` | Nur beim Besitzer des Objekts (lokale Steuerung, Input). |
| `PRESENTATION` | Nur auf Peers mit Präsentation (Grafik, Audio, UI); nie auf einem Dedicated-Server. |

## `NetRole.Topology`

Paket `de.swfdtf.core`. Topologie einer Netzwerksitzung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STANDALONE` | Offline, ein Prozess. |
| `DEDICATED_SERVER` | Server ohne lokalen Spieler, Clients verbinden sich. |
| `LISTEN_SERVER` | Server mit lokalem Spieler (Host), weitere Clients verbinden sich. |
| `PEER_TO_PEER` | Gleichberechtigte Peers, Autorität je Besitz. |

## `NetScriptBindings.ValueType`

Paket `de.swfdtf.core`. Skript-Werttypen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INT` | Ganzzahl (`long`). |
| `BOOL` | Wahrheitswert. |
| `STRING` | Zeichenkette. |

## `PlayerSlotInputRouter.PlayerId`

Paket `de.swfdtf.core`. Spieler-Slot-Bezeichner (`P1..P4`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `P1` | Spieler 1 (`"Player1"`). |
| `P2` | Spieler 2 (`"Player2"`). |
| `P3` | Spieler 3 (`"Player3"`). |
| `P4` | Spieler 4 (`"Player4"`). |

## `PlayerSlotInputRouter.SlotEventKind`

Paket `de.swfdtf.core`. Art eines Slot-Lebenszyklusereignisses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JOINED` | Gerät ist einem freien Slot beigetreten. |
| `LEFT` | Slot wurde explizit freigegeben. |
| `DISCONNECTED` | Verbundenes Gerät wurde getrennt (Slot bleibt für Hot-Swap reserviert). |
| `RECONNECTED` | Getrenntes Gerät hat sich erneut verbunden. |
| `REASSIGNED` | Neues Gerät hat per Hot-Swap einen getrennten Slot übernommen. |
| `SWAPPED` | Zwei Spieler-Slots wurden getauscht. |

## `PluginAndRuntimeLifecycleServices.PluginPermission`

Paket `de.swfdtf.core`. Declared capability permissions checked against `plugin.json` before loading (`#0785`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UI` | Allows contributing custom UI buttons/screens. |
| `AUDIO` | Allows registering or modifying audio cues/filters. |
| `STATE` | Allows registering state serializers or store hooks. |
| `FILESYSTEM` | Allows sandboxed reads from mod/plugin bundle files. |

## `PluginQuotaWatchdog.Outcome`

Paket `de.swfdtf.core`. Ergebnis eines Ticks.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `COMPLETED` | Innerhalb aller Budgets beendet. |
| `CPU_BUDGET_EXCEEDED` | Zeitbudget überschritten; Worker unterbrochen, Plugin suspendiert. |
| `HEAP_BUDGET_EXCEEDED` | Allokationsbudget überschritten; Plugin suspendiert. |
| `FAILED` | Handler warf eine Ausnahme; Plugin suspendiert. |
| `SKIPPED_SUSPENDED` | Plugin ist suspendiert; Tick wurde nicht ausgeführt. |

## `PluginQuotaWatchdog.Status`

Paket `de.swfdtf.core`. Zustand eines überwachten Plugins.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ACTIVE` | Tickt normal. |
| `SUSPENDED` | Wegen Budgetverletzung oder Fehler angehalten. |

## `PluginTrustPolicy.TrustLevel`

Paket `de.swfdtf.core`. Vertrauensstufe eines Plugins (aufsteigend geordnet).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNSIGNED` | Keine oder keine gültige Signatur. |
| `COMMUNITY_SIGNED` | Von einem Community-Herausgeber signiert. |
| `OFFICIAL_SIGNED` | Von einem offiziellen Herausgeber signiert. |

## `PowerState.EffectQuality`

Paket `de.swfdtf.core`. Effektqualitätsstufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HIGH` | Volle Qualität. |
| `MEDIUM` | Reduzierte Partikel/Post-Effekte. |
| `LOW` | Minimal. |

## `PowerState.PowerSource`

Paket `de.swfdtf.core`. Energiequelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AC` | Netzteil. |
| `BATTERY` | Akku. |
| `UNKNOWN` | Unbekannt (wird wie Netzbetrieb behandelt). |

## `ProceduralHapticSynth.Texture`

Paket `de.swfdtf.core`. Fertige Texturen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RAIN` | Prasselnder Regen. |
| `HEARTBEAT` | Herzschlag mit Doppelpuls. |
| `ENGINE` | Motorendröhnen. |
| `GRAVEL` | Schritte auf Kies. |

## `QteAssist`

Paket `de.swfdtf.core`. Barrierefreiheits-Regler für Quick-Time-Events (`#2478`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NORMAL` | Normales Zeitlimit. |
| `HALF_SPEED` | Halbes Tempo. |
| `QUARTER_SPEED` | Viertel-Tempo. |
| `AUTO_PASS` | Kein Fehlschlag: bei Zeitablauf gilt das Ereignis als bestanden. |

## `RenderBlendMode`

Paket `de.swfdtf.core`. Mischmodus für Zeichenbefehle eines `RenderCommandBuffer` (`#5423`). Alle Farben gelten als vormultipliziert (Premultiplied Alpha), passend zu `RenderPipeline2D`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `REPLACE` | Quelle ersetzt das Ziel. |
| `PREMULTIPLIED_ALPHA` | `dst = src + dst · (1 − srcA)`. |
| `ADDITIVE` | `dst = src + dst`. |

## `RenderBudgetProfile`

Paket `de.swfdtf.core`. Gebündelte Render-Budgets für Zielgerätklassen (`#1791`): Cluster-Gitter, Volumetric-Samples, Shadow-Cascades, LOD-Bias und Auflösungsfaktor der Render-Pässe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HANDHELD` | Mobile bzw. Handheld-Geräte: kleinste Budgets, stärkerer LOD-Bias. |
| `LAPTOP` | Notebooks: mittlere Budgets. |
| `DESKTOP_ULTRA` | Leistungsstarke Desktop-Systeme: volle Budgets ohne LOD-Bias. |

## `RenderTargetFormat`

Paket `de.swfdtf.core`. Pixelformat eines `RenderTarget` (`#5423`, `#5425`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RGBA8` | 8 Bit je Kanal, normalisiert auf `[0, 1]`. |
| `RGBA16F` | 16-Bit-Gleitkomma je Kanal (HDR), nicht auf `[0, 1]` begrenzt. |

## `RetroAdapterPreset`

Paket `de.swfdtf.core`. Voreinstellungen für gängige USB-Retro-Adapter (`#2563`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GAMECUBE` | GameCube: analoge L/R mit End-Klick, achteckige Stick-Führung, C-Stick als rechter Stick. |
| `SNES` | SNES: nur digitale Tasten. |
| `N64` | N64: achteckige Stick-Führung, C-Tasten als rechter Stick. |
| `SATURN` | Sega Saturn mit sechs Fronttasten. |

## `RuntimeWatchdog.TriggerKind`

Paket `de.swfdtf.core`. Auslöser eines Diagnose-Dumps.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DEADLOCK` | Zyklischer Monitor- oder Ownable-Synchronizer-Deadlock. |
| `HANG` | Überwachter Thread meldet länger als die Schwelle keinen Heartbeat. |

## `SafeAreaProvider.Platform`

Paket `de.swfdtf.core`. Plattformfamilie eines Profils.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DESKTOP` | Desktop ohne Ausschnitte. |
| `IOS` | Apple iOS. |
| `ANDROID` | Google Android. |

## `ScreenOrientation`

Paket `de.swfdtf.core`. Ausrichtung des logischen Canvas (`#5592`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LANDSCAPE` | Querformat mit dem konfigurierten Canvas. |
| `PORTRAIT` | Hochformat: Breite und Höhe getauscht, Bühne oben, Textbox unten. |

## `ShaderDialect`

Paket `de.swfdtf.core`. Shader-Dialekt eines `RenderDevice`-Backends (`#5423`, `#5426`). Der Dialekt bestimmt die Präambel, die vor jeden backend-neutralen Shader-Rumpf gesetzt wird, sowie die Standard-Genauigkeit der Fragment-Stufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GLSL_330_CORE` | Desktop-OpenGL 3.3 Core (`#version 330 core`), volle Float-Genauigkeit. |
| `GLSL_300_ES` | OpenGL ES 3.0 (`#version 300 es`) mit `mediump`-Fragmentgenauigkeit. |
| `GLSL_300_ES_WEBGL2` | WebGL 2 (GLSL ES 3.00) mit `mediump`-Fragmentgenauigkeit. |
| `GLSL_450_VULKAN` | Vulkan-GLSL 4.50 (`#version 450`) für SPIR-V-Erzeugung, volle Float-Genauigkeit (`#4627`). |
| `WGSL` | WGSL für WebGPU (`#5514`); ohne Vorspann. |

## `ShaderPermutationCache.Feature`

Paket `de.swfdtf.core`. Schaltbare Shader-Merkmale (Bit = Ordinal).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SKINNING` | GPU-Skinning über Knochenmatrizen. |
| `INSTANCING` | Hardware-Instancing. |
| `TOON` | Toon-/Cel-Shading. |
| `FOG` | Distanznebel. |
| `ALPHA_TEST` | Alpha-Test mit `discard`. |

## `SimultaneousOppositeCardinalFilter.DeviceKind`

Paket `de.swfdtf.core`. Eingabegerätetyp zur Einordnung bzw. Simulation von Eingabequellen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KEYBOARD` | Tastatur-Eingabe (z. B. WASD oder Pfeiltasten). |
| `DPAD` | Gamepad-Steuerkreuz (D-Pad). |
| `HITBOX` | Leverless-/Hitbox-Controller. |

## `SimultaneousOppositeCardinalFilter.Mode`

Paket `de.swfdtf.core`. Bereinigungsmodus für entgegengesetzte Kardinalrichtungen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NEUTRAL` | `Left+Right → Neutral`, `Up+Down → Neutral`. |
| `LAST_INPUT_PRIORITY` | Zuletzt gedrückte Richtung gewinnt; exakt gleichzeitiger Druck ergibt Neutral. |
| `UP_PRIORITY` | Vertikal gewinnt `Up` immer über `Down`; horizontal neutral. |
| `FIRST_INPUT_PRIORITY` | Zuerst gedrückte Richtung bleibt aktiv; exakt gleichzeitiger Druck ergibt Neutral. |

## `StartupConfig.ReducedMotion`

Paket `de.swfdtf.core`. Auswahl für Bewegungsreduktion.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AUTO` | Systemeinstellung bzw. Property `kagayaki.reducedMotion` / Umgebungsvariable entscheidet. |
| `ON` | Immer nur Cross-Fade. |
| `OFF` | Immer volle Bewegung. |

## `StickCurveProfile.Type`

Paket `de.swfdtf.core`. Kurvenart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LINEAR` | `x`. |
| `QUADRATIC` | `x^2`. |
| `CUBIC` | `x^3`. |
| `S_CURVE` | Weiche S-Kurve `3x^2 - 2x^3`. |
| `EXPONENTIAL` | Exponentiell `(e^(3x) - 1) / (e^3 - 1)`. |
| `SPLINE` | Fünf Stützpunkte, dazwischen monoton kubisch. |

## `StickDeadzone.Shape`

Paket `de.swfdtf.core`. Form der Totzone.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RADIAL` | Kreisförmig: Betrag unter der Schwelle ergibt null, darüber bleibt der Wert erhalten. |
| `AXIAL` | Kreuzförmig: jede Achse wird für sich abgeschnitten. |
| `HYBRID` | Erst radial, dann je Achse. |

## `StreamControlBackchannel.EventKind`

Paket `de.swfdtf.core`. Art eines Bedienereignisses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `POINTER_DOWN` | Zeigertaste gedrückt. |
| `POINTER_UP` | Zeigertaste losgelassen. |
| `POINTER_MOVE` | Zeigerbewegung. |
| `KEY_DOWN` | Taste gedrückt. |
| `KEY_UP` | Taste losgelassen. |
| `COMMAND` | Textueller Steuerbefehl (z. B. `"pause"`). |

## `StreamingSectorManager.State`

Paket `de.swfdtf.core`. Lebenszyklus-Zustand eines Sektors.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNLOADED` | Nicht geladen. |
| `LOADING` | CPU-Daten werden asynchron geladen. |
| `PENDING_UPLOAD` | CPU-Daten liegen bereit, Upload wartet auf Budget. |
| `RESIDENT` | Im VRAM. |

## `StrumFretMapper.Strum`

Paket `de.swfdtf.core`. Anschlagrichtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Kein neuer Anschlag. |
| `UP` | Aufschlag. |
| `DOWN` | Abschlag. |

## `SwitchScanEngine.ScanMode`

Paket `de.swfdtf.core`. Bedienmodus der Switch-Steuerung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SINGLE_SWITCH_AUTO` | Ein binärer Taster: automatisches Weiterwandern per Timer, Taster löst Auswahl aus. |
| `TWO_SWITCH_STEP_SELECT` | Zwei binäre Taster: Step bewegt den Fokus weiter, Select löst Auswahl aus. |

## `SwitchScanEngine.ScanStrategy`

Paket `de.swfdtf.core`. Traversierungsstrategie über den fokussierbaren UI-Graphen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LINEAR` | Flaches, zeilenweises Durchlaufen aller aktivierten Ziele. |
| `ROW_COLUMN_MATRIX` | Hierarchisches Zeilen-Spalten-Matrix-Scanning. |

## `SwitchScanEngine.State`

Paket `de.swfdtf.core`. Aktueller Zustand der Scanning-Maschine.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IDLE` | Kein Graph gesetzt oder Loop-Limit auf oberster Ebene erreicht (Ruhezustand). |
| `SCANNING_ROWS` | Auto-/Step-Scan über Zeilen im Matrix-Modus. |
| `SCANNING_ITEMS` | Auto-/Step-Scan über Elemente einer ausgewählten Zeile (bzw. lineare Liste). |
| `PAUSED` | Durch den Pause-Slot pausiert; ein Tastendruck setzt den Scan fort. |

## `TaskScheduler.Mode`

Paket `de.swfdtf.core`. Ausführungsmodus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WORKER_THREADS` | Aufgaben laufen parallel auf Worker-Threads. |
| `SINGLE_THREAD_COOPERATIVE` | Aufgaben laufen kooperativ in Zeitscheiben auf dem Hauptthread. |

## `ThreadAffinity.OsFamily`

Paket `de.swfdtf.core`. Betriebssystemfamilie, für die ein Pfad gewählt wird.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MACOS` | macOS (Darwin). |
| `LINUX` | Linux (glibc). |
| `WINDOWS` | Windows. |
| `OTHER` | Jede andere Plattform – immer `Status#UNSUPPORTED_PLATFORM`. |

## `ThreadAffinity.Status`

Paket `de.swfdtf.core`. Ergebnisstatus eines Pinning-Versuchs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `APPLIED_AFFINITY` | Harte Affinitätsmaske gesetzt (Linux, Windows). |
| `APPLIED_QOS_HINT` | QoS-Hint gesetzt, der Scheduler bevorzugt Performance-Cores (macOS). |
| `NATIVE_UNAVAILABLE` | Fallback: Bibliothek oder Symbol auf dieser Plattform nicht ladbar; Thread bleibt unverändert. |
| `CALL_FAILED` | Fallback: nativer Aufruf lieferte einen Fehlercode (z. B. Container-Beschränkung); Thread unverändert. |
| `UNSUPPORTED_PLATFORM` | Fallback: Betriebssystem ohne Implementierung; Thread unverändert. |
| `DISABLED` | Fallback: per `{@value #DISABLE_PROPERTY}``=false` abgeschaltet; Thread unverändert. |

## `ThreadAffinity.WorkerRole`

Paket `de.swfdtf.core`. Rolle des Worker-Threads; Audio und Render werden auf Performance-Cores gelenkt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AUDIO` | Audio-Mixer-/Callback-Thread. |
| `RENDER` | Render-/Command-Submit-Thread. |

## `TouchGestureRecognizer.GesturePhase`

Paket `de.swfdtf.core`. Lebenszyklusphase einer erkannten Geste.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BEGIN` | Geste wurde erstmals ausgelöst. |
| `UPDATE` | Geste wird fortgeführt. |
| `END` | Geste wurde regulär beendet. |
| `CANCEL` | Geste wurde abgebrochen. |

## `TouchGestureRecognizer.PointerPhase`

Paket `de.swfdtf.core`. Phase eines eingehenden Touch-Kontakts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DOWN` | Kontakt beginnt. |
| `MOVE` | Kontakt bewegt sich. |
| `UP` | Kontakt endet regulär. |
| `CANCEL` | Kontakt wurde abgebrochen. |

## `TouchGestureRecognizer.SwipeDirection`

Paket `de.swfdtf.core`. Richtung eines Drei-Finger-Swipes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UP` | Nach oben. |
| `DOWN` | Nach unten. |
| `LEFT` | Nach links. |
| `RIGHT` | Nach rechts. |

## `TwoStageTrigger.Stage`

Paket `de.swfdtf.core`. Ergebnis eines Abtastwerts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IDLE` | Nichts. |
| `FOCUS` | Fokussieren. |
| `SNAP_FIRE` | Auslösen, nur im Moment der Überschreitung. |

## `VerticalSlashDetector.MotionGesture`

Paket `de.swfdtf.core`. Erkannte Geste.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VERTICAL_SLASH` | Schlag von oben nach unten. |

## `VirtualActionSource.Kind`

Paket `de.swfdtf.core`. Art der physischen Quelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SWITCH` | Ein- oder Zwei-Tasten-Switch (Scanning). |
| `EYE_GAZE` | Blicksteuerung mit Verweilzeit. |
| `COPILOT` | Copilot: zweite Person bzw. zweites Gerät steuert mit. |
| `VOICE` | Sprachbefehle. |
| `SCRIPTED` | Skript-/CI-Einspeisung. |

## `VramTracker.Kind`

Paket `de.swfdtf.core`. Art der GPU-Ressource.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TEXTURE` | Textur inklusive Framebuffer-Farbanhang. |
| `BUFFER` | Vertex-/Index-/sonstiger Puffer. |

## `WebAssemblyFeasibilityAnalyzer.PortabilityTier`

Paket `de.swfdtf.core`. Portability tier for a scanned source unit or package.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DIRECTLY_PORTABLE` | Pure computational Java compatible directly with TeaVM / WasmGC. |
| `SHIM_REQUIRED` | Requires browser/JS adapter shims (WebGL2, WebAudio, IndexedDB, JSON codec). |
| `NATIVE_BLOCKED` | Blocked by JVM runtime/OS APIs not available inside standard WebAssembly sandboxes. |

## `ZoneCallTree.SortKey`

Paket `de.swfdtf.core`. Sortierschlüssel für `snapshot(SortKey)`, absteigend.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INCLUSIVE` | Nach Inklusivzeit. |
| `SELF` | Nach Eigenzeit (ohne Kindzonen). |
| `COUNT` | Nach Aufrufanzahl. |
| `P99` | Nach p99-Dauer. |

## `PluginCapability`

Paket `de.swfdtf.core.api`. Manifest-Capability, die ein isoliertes Plugin anfordern muss, bevor es auf eine geschützte Ressource zugreifen darf (`#2823`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FS_READ` | Lesender Dateisystemzugriff. |
| `FS_WRITE` | Schreibender Dateisystemzugriff (Anlegen, Schreiben, Löschen, Verschieben). |
| `NET_HTTP` | Netzwerkzugriff (Sockets, HTTP, URL-Verbindungen). |
| `AUDIO_CAPTURE` | Audio-Aufnahme (Mikrofon). |
| `FFI_NATIVE` | Native Bibliotheken, Foreign-Function-API, `Unsafe` und Prozessstart. |
| `NET_RAW` | Rohe Netzwerk-Sockets ohne Protokollrahmen; nur für vertrauenswürdige Signer (`#2850`). |

## `SystemPhase`

Paket `de.swfdtf.ecs`. Feste Ausführungsstufen der deterministischen System-Pipeline (`#3437`) in Ausführungsreihenfolge. Zwischen zwei Stufen liegt jeweils eine Sync-Barriere: Alle Systeme der Stufe sind beendet und alle in der Stufe aufgezeichneten `CommandBuffer`-Kommandos wurden in die Welt geflusht, bevor die nächste Stufe beginnt (`PhasePipeline`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INPUT` | Eingaben einsammeln und in Komponenten/Ressourcen übertragen. |
| `FIXED_UPDATE` | Simulation mit festem Zeitschritt (Physik, Netcode). |
| `LOGIC` | Spiellogik. |
| `POST_LOGIC` | Nachgelagerte Logik (Transform-Propagation, Constraints). |
| `RENDER_EXTRACT` | Extraktion der Render-Daten (Snapshots für den Render-Thread). |
| `CLEANUP` | Aufräumen (Despawns, Event-Puffer leeren). |

## `SystemScheduler.ConflictKind`

Paket `de.swfdtf.ecs`. Art eines Komponenten-Zugriffskonflikts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WRITE_WRITE` | Beide Systeme schreiben dieselbe Komponente. |
| `READ_WRITE` | Ein System liest, das andere schreibt dieselbe Komponente. |

## `ValueStructLayout.Kind`

Paket `de.swfdtf.ecs`. Feldart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BOOLEAN` | `boolean` (1 Byte, 0/1). |
| `BYTE` | `byte`. |
| `CHAR` | `char`. |
| `SHORT` | `short`. |
| `INT` | `int`. |
| `FLOAT` | `float`. |
| `LONG` | `long`. |
| `DOUBLE` | `double`. |
| `STRUCT` | Verschachtelter Struct. |

## `AdaptiveCoopCamera.Mode`

Paket `de.swfdtf.gameplay`. Aktiver Darstellungsmodus der Koop-Kamera.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SHARED` | Beide Spieler teilen sich eine gemeinsame Kamera. |
| `SPLITSCREEN` | Beide Spieler erhalten eigene Splitscreen-Viewports. |

## `AtbTimeline.TimeModifier`

Paket `de.swfdtf.gameplay`. Zeitmodifikator eines Teilnehmers. Der Faktor multipliziert die Füllrate.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NORMAL` | Normale Geschwindigkeit. |
| `HASTE` | Beschleunigt (`Haste`): Faktor 1,5. |
| `SLOW` | Verlangsamt (`Slow`): Faktor 0,5. |

## `AttackFrameTimeline.Phase`

Paket `de.swfdtf.gameplay`. Phase eines Frames.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STARTUP` | Vorlauf: keine Treffer möglich. |
| `ACTIVE` | Aktive Phase: Treffer möglich. |
| `RECOVERY` | Nachlauf: keine Treffer möglich. |
| `FINISHED` | Nach dem Angriff. |

## `CardCombatEngine.Outcome`

Paket `de.swfdtf.gameplay`. Ausgang.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ONGOING` | Läuft. |
| `WON` | Gegner besiegt. |
| `LOST` | Spieler besiegt. |

## `CardCombatEngine.Pile`

Paket `de.swfdtf.gameplay`. Kartenzone.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DRAW` | Nachziehstapel. |
| `HAND` | Hand. |
| `DISCARD` | Ablage. |
| `EXHAUST` | Aus dem Spiel. |

## `CardCombatEngine.Side`

Paket `de.swfdtf.gameplay`. Kampfseite.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PLAYER` | Spieler. |
| `ENEMY` | Gegner. |

## `CardCombatEngine.Status`

Paket `de.swfdtf.gameplay`. Status-Effekte.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BLOCK` | Fängt Schaden ab, verfällt zum eigenen Zugbeginn. |
| `VULNERABLE` | Erlittener Schaden × 3/2. |
| `WEAK` | Ausgeteilter Schaden × 3/4. |
| `POISON` | Schaden zu Zugbeginn. |
| `STRENGTH` | Erhöht ausgeteilten Angriffsschaden additiv um die Stapelanzahl. |

## `CombatMode`

Paket `de.swfdtf.gameplay`. Ablaufmodus der `CombatEngine` (`#4025`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TURN_BASED` | Rundenbasiert: Initiative-Queue je Runde (Geschwindigkeit absteigend, ID aufsteigend). |
| `ATB` | Active-Time-Battle/Echtzeit: feste Ticks füllen Leisten um die Geschwindigkeit; voll = handlungsbereit. |

## `CombatPhase`

Paket `de.swfdtf.gameplay`. Phasen der `CombatEngine`-State-Machine (`#4025`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SETUP` | Initialisierung (Lebenspunkte, Initiative/ATB-Leisten). |
| `TURN_OR_TICK` | Nächsten Akteur bestimmen: Initiative-Queue (rundenbasiert) oder ATB-Ticks. |
| `ACTION_RESOLVE` | Aktion wählen und über den `ActionDispatcher` auflösen. |
| `CHECK_VICTORY` | Sieg/Niederlage prüfen. |
| `CLEANUP` | Aufräumen (Statuseffekte beenden, Ergebnis einfrieren). |
| `FINISHED` | Kampf beendet. |

## `CoopLobbyScreen.SlotPhase`

Paket `de.swfdtf.gameplay`. Zustand eines Spielerslots in der Lobby.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WAITING_FOR_JOIN` | Slot wartet auf Beitritt („Press Start“). |
| `SELECTING_CHARACTER` | Spieler ist beigetreten und wählt einen Charakter. |
| `READY` | Spieler hat die Charakterwahl bestätigt und ist bereit. |

## `CoopLobbySubsystem.State`

Paket `de.swfdtf.gameplay`. Lobby-Zustand.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OPEN` | Lobby offen. |
| `COUNTDOWN` | Countdown läuft. |
| `IN_GAME` | Partie läuft. |

## `CoopSplitScreenDirector.Action`

Paket `de.swfdtf.gameplay`. Logische Aktion.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Links. |
| `RIGHT` | Rechts. |
| `UP` | Hoch. |
| `DOWN` | Runter. |
| `PRIMARY` | Bestätigen/Aktion. |

## `CoopSplitScreenDirector.DeviceKind`

Paket `de.swfdtf.gameplay`. Geräteart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KEYBOARD` | Tastatur (Zonen dürfen sich dieselbe Tastatur teilen). |
| `GAMEPAD` | Gamepad. |

## `CoopSplitScreenDirector.Player`

Paket `de.swfdtf.gameplay`. Spieler.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ONE` | Spieler 1 (links bzw. oben). |
| `TWO` | Spieler 2 (rechts bzw. unten). |

## `CoopSplitScreenDirector.Split`

Paket `de.swfdtf.gameplay`. Teilungsrichtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VERTICAL` | Senkrechte Trennlinie: links/rechts. |
| `HORIZONTAL` | Waagerechte Trennlinie: oben/unten. |

## `DamagePipeline.Phase`

Paket `de.swfdtf.gameplay`. Phasen der Schadensformel in Auswertungsreihenfolge.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BASE_POWER` | Grundstärke. |
| `STAT_SCALING` | Skalierung mit dem Angriffswert. |
| `CRIT_CHECK` | Kritischer Treffer. |
| `ELEMENTAL_MULTIPLIER` | Elementar-Multiplikator aus der Matrix. |
| `ARMOR_MITIGATION` | Verteidigungs-Minderung. |
| `FINAL_CLAMP` | Rundung und Mindestschaden. |

## `DamageType`

Paket `de.swfdtf.gameplay`. Schadenstyp (`#4035`). `TRUE` umgeht die `DamageTypeMatrix` vollständig.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PHYSICAL` | Körperlicher Schaden. |
| `FIRE` | Feuerschaden. |
| `ICE` | Eisschaden. |
| `LIGHTNING` | Blitzschaden. |
| `TRUE` | Wahrer Schaden, unabhängig von Affinitäten. |

## `DamageTypeMatrix.Affinity`

Paket `de.swfdtf.gameplay`. Affinität eines Ziels gegenüber einem Schadenstyp mit Multiplikator.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NEUTRAL` | Normaler Schaden, Faktor 1,0. |
| `WEAKNESS` | Schwäche, Faktor 1,5. |
| `RESISTANCE` | Resistenz, Faktor 0,5. |
| `IMMUNITY` | Immunität, Faktor 0,0. |
| `ABSORPTION` | Absorption, Faktor -1,0: Schaden wird in Heilung umgewandelt. |

## `DeckMapGenerator.NodeType`

Paket `de.swfdtf.gameplay`. Knotenart auf der Deckbuilder-Pfadkarte.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `COMBAT` | Reguläre Gegnerbegegnung. |
| `ELITE` | Starke Elite-Begegnung. |
| `CAMPFIRE` | Lagerfeuer zum Heilen oder Karten-Upgrade. |
| `EVENT` | Zufalls- oder Story-Ereignis. |
| `TREASURE` | Schatztruhe (z. B. Relikt oder Gold). |
| `BOSS` | Bosskampf am Gipfel der Karte. |

## `DispelCategory`

Paket `de.swfdtf.gameplay`. Dispel-Kategorie eines temporären Effekts (`#4033`). Ein `BuffManager#dispel(DispelCategory)`-Aufruf entfernt ausschließlich Effekte, die diese Kategorie als Tag tragen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MAGIC` | Magische Effekte. |
| `POISON` | Giftige Effekte. |
| `CURSE` | Flüche. |

## `DurationUnit`

Paket `de.swfdtf.gameplay`. Zeiteinheit der Laufzeit eines temporären Effekts (`#4033`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SECONDS` | Laufzeit in Sekunden, reduziert durch `BuffManager#tick(double)`. |
| `ROUNDS` | Laufzeit in Runden, reduziert durch `BuffManager#endRound()`. |

## `EncumbranceSystem.Load`

Paket `de.swfdtf.gameplay`. Überladungsstufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NORMAL` | Unter dem Schwellenwert, ohne Debuffs. |
| `ENCUMBERED` | Über `encumberedAbove`. |
| `OVERBURDENED` | Strikt über `overburdenedAbove`. |

## `EnemyIntentPredictor.IntentType`

Paket `de.swfdtf.gameplay`. Kategorie der geplanten Gegneraktion.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ATTACK` | Reiner Angriff. |
| `BLOCK` | Reiner Verteidigungs-/Blockzug. |
| `DEBUFF` | Belegt den Spieler mit einem Debuff. |
| `ATTACK_AND_BLOCK` | Kombinierter Angriff und eigener Block. |
| `ATTACK_AND_DEBUFF` | Kombinierter Angriff und Debuff. |
| `BUFF` | Eigener Stärkungs-Buff (z. B. Strength). |

## `EquipmentLoadout.Slot`

Paket `de.swfdtf.gameplay`. Typisierter Ausrüstungs-Slot; ein Gegenstand muss den Tag `requiredTag()` tragen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MAIN_HAND` | Waffenhand. |
| `OFF_HAND` | Zweithand. |
| `ARMOR` | Rüstung. |
| `ACCESSORY` | Accessoire. |

## `EvidenceBoardGraph.Kind`

Paket `de.swfdtf.gameplay`. Knotenart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EVIDENCE` | Vorlegbares Beweisstück. |
| `STATEMENT` | Zeugenaussage. |

## `EvidenceBoardGraph.Relation`

Paket `de.swfdtf.gameplay`. Kantenart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SUPPORTS` | Quelle stützt Ziel. |
| `REFUTES` | Quelle widerlegt Ziel. |

## `EvidenceGraphSubsystem.Verdict`

Paket `de.swfdtf.gameplay`. Zustand der Ermittlung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INVESTIGATING` | Ermittlung läuft. |
| `SOLVED` | Richtiger Täter überführt. |
| `WRONG_ACCUSATION` | Falsche Anklage. |

## `FarmSimClock.DayPart`

Paket `de.swfdtf.gameplay`. Tageszeit-Segmente eines Spieltags in Reihenfolge.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MORNING` | Morgen (Tagesbeginn). |
| `DAY` | Tag. |
| `EVENING` | Abend. |
| `NIGHT` | Nacht (letztes Segment vor dem Schlafen). |

## `GenreLifecycle`

Paket `de.swfdtf.gameplay`. Lebenszyklus-Zustände eines `GenreSubsystem` (`#3024`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CREATED` | Instanziiert, aber noch nicht initialisiert. |
| `RUNNING` | Initialisiert und tick-/befehlsbereit. |
| `DISPOSED` | Freigegeben; keine weitere Nutzung erlaubt. |

## `GridTacticsSubsystem.Phase`

Paket `de.swfdtf.gameplay`. Zugphase.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PLAYER_TURN` | Spieler ist am Zug. |
| `ENEMY_TURN` | Gegner ist am Zug (wird in Ticks abgearbeitet). |
| `FINISHED` | Eine Seite ist besiegt. |

## `ItemCategory`

Paket `de.swfdtf.gameplay`. Grundtyp einer `ItemDefinition` (`#4023`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WEAPON` | Waffe. |
| `ARMOR` | Rüstung oder Kleidung. |
| `CONSUMABLE` | Verbrauchsgegenstand. |
| `MATERIAL` | Crafting-Material. |
| `QUEST` | Quest-Gegenstand. |
| `MISC` | Sonstiges. |

## `LedgerEntry.Kind`

Paket `de.swfdtf.gameplay`. Art eines Eintrags.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GRANT` | Gutschrift (z. B. Startkapital, Quest-Belohnung). |
| `PURCHASE` | Händlerkauf. |
| `LOOT` | Loot-Wurf. |
| `CRAFT` | Crafting-Versuch. |

## `LootRoller.Kind`

Paket `de.swfdtf.gameplay`. Art eines Eintrags.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ITEM` | Direkter Item-Drop. |
| `TABLE` | Verweis auf eine andere Tabelle. |

## `MerchantSession.Outcome`

Paket `de.swfdtf.gameplay`. Ergebnis einer Händler-Operation.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OK` | Erfolgreich ausgeführt. |
| `INVALID_INDEX` | Angebots- oder Pufferindex außerhalb des gültigen Bereichs. |
| `NOT_IN_INVENTORY` | Nicht im Inventar oder nicht als Ganzes entnehmbar. |
| `NOT_SELLABLE` | Item kann nicht verkauft werden (kein Verkaufspreis). |
| `NO_FUNDS` | Nicht genug Guthaben. |
| `INVENTORY_FULL` | Kein Platz im Inventar. |

## `ModifierLayer`

Paket `de.swfdtf.gameplay`. Modifier-Schichten der Stat-Pipeline (`#4022`) in fester Auswertungsreihenfolge. Endwert = `(basis + Σ FLAT) · (1 + Σ ADDITIVE_PERCENT) · Π (1 + MULTIPLICATIVE_PERCENT)`; ein `OVERRIDE`-Modifier ersetzt das Ergebnis vollständig (der zuletzt hinzugefügte gewinnt).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLAT` | Absoluter Zuschlag auf den Basiswert. |
| `ADDITIVE_PERCENT` | Additive Prozentwerte, untereinander summiert (`0.1` = +10 %). |
| `MULTIPLICATIVE_PERCENT` | Multiplikative Prozentwerte, untereinander multipliziert (`0.1` = ×1,1). |
| `OVERRIDE` | Ersetzt den berechneten Wert vollständig. |

## `RecipeRegistry.Outcome`

Paket `de.swfdtf.gameplay`. Ergebnis eines Crafting-Versuchs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNKNOWN_RECIPE` | Rezept unbekannt. |
| `LOCKED` | Freischaltbedingung nicht erfüllt. |
| `MISSING_INGREDIENTS` | Zutaten fehlen; Inventar unverändert. |
| `FAILED_ROLL` | Erfolgswürfel verfehlt; Zutaten verbraucht, kein Ergebnis. |
| `OUTPUT_BLOCKED` | Ergebnis passt nicht ins Inventar; Inventar unverändert. |
| `CRAFTED` | Erfolgreich hergestellt. |

## `RelicEventBus.Hook`

Paket `de.swfdtf.gameplay`. Lebenszyklus-Haken für passive Relikt-Effekte.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ON_COMBAT_START` | Zu Beginn eines Kampfes. |
| `ON_CARD_PLAY` | Beim Ausspielen einer Karte. |
| `ON_TURN_END` | Am Ende des Spielerzugs. |
| `ON_SHUFFLE` | Beim Neumischen des Ablagestapels in den Nachziehstapel. |

## `RpgQuestTracker.Status`

Paket `de.swfdtf.gameplay`. Status einer Quest.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INACTIVE` | Nicht angenommen. |
| `ACTIVE` | Angenommen und offen. |
| `COMPLETED` | Erfolgreich abgeschlossen. |
| `FAILED` | Gescheitert. |

## `RpgTurnBattleSystem.ActionKind`

Paket `de.swfdtf.gameplay`. Aktionsart einer Kampfrunde.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ATTACK` | Physischer oder waffenbasierter Angriff. |
| `MAGIC` | Elementarer Zauber gegen MP-Kosten. |
| `ITEM` | Einsatz eines Verbrauchsgegenstands. |
| `FLEE` | Fluchtversuch aus dem Kampf. |

## `RpgTurnBattleSystem.BattleOutcome`

Paket `de.swfdtf.gameplay`. Ausgangszustand des Kampfes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ONGOING` | Kampf läuft noch. |
| `VICTORY` | Alle Gegner wurden besiegt. |
| `DEFEAT` | Held wurde besiegt. |
| `FLED` | Held ist erfolgreich geflohen. |

## `StackPolicy`

Paket `de.swfdtf.gameplay`. Regel, wie sich eine erneute Anwendung desselben Buffs verhält (`#4033`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `REFRESH` | Die bestehende Instanz wird nicht vervielfacht, ihre Laufzeit wird neu gestartet. |
| `STACK_INTENSITY` | Die bestehende Instanz erhöht ihre Intensität: Wert × Stapelanzahl, Laufzeit wird neu gestartet. |
| `INDEPENDENT` | Jede Anwendung erzeugt eine eigene, unabhängig ablaufende Instanz. |

## `StatusKind`

Paket `de.swfdtf.gameplay`. Konkrete Kampfzustände (`#4037`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BURN` | Brennen: Schaden über Zeit (DoT). |
| `BLEED` | Bluten: Schaden über Zeit (DoT). |
| `STUN` | Betäubung: überspringt die nächste Aktion. |
| `SLEEP` | Schlaf: überspringt Aktionen, bricht bei Schaden sofort ab. |
| `SILENCE` | Schweigen: verhindert Skills, Grundangriffe bleiben erlaubt. |

## `TacticalLineOfSight.CoverType`

Paket `de.swfdtf.gameplay`. Deckungstyp einer Rasterkachel.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Keine Deckung, freie Sicht. |
| `HALF` | Halbe Deckung (niedriges Hindernis, blockiert keine Sichtlinie). |
| `FULL` | Volle Deckung (hohes Hindernis, blockiert Sichtlinien). |

## `TacticalLineOfSight.Facing`

Paket `de.swfdtf.gameplay`. Blickrichtung einer Einheit zur Flankenbestimmung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NORTH` | Blick nach Norden (abnehmendes y). |
| `EAST` | Blick nach Osten (zunehmendes x). |
| `SOUTH` | Blick nach Süden (zunehmendes y). |
| `WEST` | Blick nach Westen (abnehmendes x). |

## `TacticalUtilityAi.PlanAction`

Paket `de.swfdtf.gameplay`. Gewählte Folgeaktion am Zielort.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ATTACK` | Ziel angreifen. |
| `HEAL` | Sich selbst oder einen Verbündeten heilen. |
| `MOVE_ONLY` | Nur bewegen (z. B. Annäherung oder Deckung). |
| `WAIT` | Auf dem aktuellen Feld warten. |

## `TalentTree.Requirement`

Paket `de.swfdtf.gameplay`. Art der Abhängigkeitsprüfung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ANY` | `RequiresAny`: mindestens eine Vorgabe erfüllt. |
| `ALL` | `RequiresAll`: alle Vorgaben erfüllt. |

## `TargetSelector.Relation`

Paket `de.swfdtf.gameplay`. Freund-Feind-Filter relativ zum Team des Handelnden.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ENEMIES` | Nur Teams ungleich dem Handelnden. |
| `ALLIES` | Nur das Team des Handelnden. |
| `ANY` | Keine Einschränkung. |

## `TargetSelector.Shape`

Paket `de.swfdtf.gameplay`. Geometrische Form der Auswahl.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SINGLE_TARGET` | Genau ein benanntes Ziel. |
| `ALL_ENEMIES` | Alle Gegner ohne Geometrie. |
| `ROW` | Alle Einheiten mit gleicher Zeile (y-Koordinate). |
| `COLUMN` | Alle Einheiten mit gleicher Spalte (x-Koordinate). |
| `CIRCLE` | Alle Einheiten innerhalb des Radius um den Ursprung. |
| `CONE` | Alle Einheiten innerhalb von Radius und Öffnungswinkel. |
| `LINE_PIERCE` | Alle Einheiten entlang einer Linie der Länge `radius` und Breite `width`. |

## `WorldInteractableMap.InteractableKind`

Paket `de.swfdtf.gameplay`. Art eines interaktiven Welt-Objekts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CHEST` | Schatztruhe (einmalig öffnend, bleibt dauerhaft geleert). |
| `LEVER` | Hebel (schaltbar zwischen aktiv und inaktiv, Zustand bleibt erhalten). |
| `MINIBOSS` | Miniboss (einmalig besiegbar, erscheint nach Sieg nicht erneut). |
| `TILE_TRIGGER` | Kachel-Auslöser (einmalig oder wiederholbar). |

## `GitDiffViewer.ItemKind`

Paket `de.swfdtf.git`. Art eines Eintrags der sichtbaren Liste.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ROW` | Normale Diff-Zeile. |
| `COLLAPSED` | Eingeklappter Kontextblock. |

## `GitDiffViewer.RowKind`

Paket `de.swfdtf.git`. Zeilenstatus einer Side-by-Side-Zeile.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNCHANGED` | Links und rechts identisch. |
| `CHANGED` | Links und rechts unterschiedlich (Wort-Highlighting). |
| `REMOVED` | Nur links vorhanden. |
| `ADDED` | Nur rechts vorhanden. |

## `GitDiffViewer.SourceKind`

Paket `de.swfdtf.git`. Art einer vergleichbaren Quelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WORK_TREE` | Datei im Arbeitsbaum. |
| `INDEX` | Stufe-0-Fassung im Index. |
| `REVISION` | Datei in einem Commit. |

## `GitDiffViewer.UnifiedKind`

Paket `de.swfdtf.git`. Art einer Unified-Zeile.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONTEXT` | Unveränderte Kontextzeile. |
| `REMOVED` | Entfernte Zeile (`-`). |
| `ADDED` | Hinzugefügte Zeile (`+`). |
| `COLLAPSED` | Eingeklappter Kontextblock. |

## `GitHunkStager.Area`

Paket `de.swfdtf.git`. Bereich, in dem ein Hunk berechnet wurde.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNSTAGED` | Änderungen zwischen Index und Arbeitsbaum. |
| `STAGED` | Änderungen zwischen `HEAD` und Index. |

## `GitHunkStager.LineKind`

Paket `de.swfdtf.git`. Art einer Hunk-Zeile.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONTEXT` | Unveränderter Kontext. |
| `REMOVED` | Zeile der linken Seite, die entfällt. |
| `ADDED` | Zeile der rechten Seite, die hinzukommt. |

## `GitMergeConflictEditor.Resolution`

Paket `de.swfdtf.git`. Auflösungszustand eines Konfliktblocks.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNRESOLVED` | Noch nicht entschieden, das Resultat zeigt Konfliktmarker. |
| `OURS` | `Accept Left`: Ours übernommen. |
| `THEIRS` | `Accept Right`: Theirs übernommen. |
| `BOTH` | `Accept Both`: Ours gefolgt von Theirs. |

## `GitRepositoryService.ChangeType`

Paket `de.swfdtf.git`. Art einer Baum-Änderung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ADDED` | Pfad neu. |
| `DELETED` | Pfad entfernt. |
| `MODIFIED` | Inhalt oder Modus geändert. |

## `GitRepositoryService.HashAlgorithm`

Paket `de.swfdtf.git`. Hash-Algorithmus des Objektformats.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SHA1` | Klassisches SHA-1-Objektformat (20 Byte). |
| `SHA256` | SHA-256-Objektformat (32 Byte, `extensions.objectFormat = sha256`). |

## `GitRepositoryService.ObjectType`

Paket `de.swfdtf.git`. Git-Objekttyp mit Pack-Typcode.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `COMMIT` | Commit-Objekt. |
| `TREE` | Baum-Objekt. |
| `BLOB` | Blob-Objekt. |
| `TAG` | Annotiertes Tag. |

## `GitStagingGuard.Reason`

Paket `de.swfdtf.git`. Grund für eine Warnung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BUILD_OUTPUT` | Pfad liegt unter `build/`. |
| `TRASH_DIRECTORY` | Pfad liegt unter `.trash/`. |
| `LARGE_BINARY` | Ungetrackte Binärdatei über `LARGE_FILE_BYTES`. |

## `GitSyntaxHighlighter.Language`

Paket `de.swfdtf.git`. Unterstützte Sprachen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JAVA` | Java, vJava, GLSL und ähnliche C-artige Syntax. |
| `JSON` | JSON. |
| `PLAIN` | Kein Highlighting. |

## `GitSyntaxHighlighter.TokenType`

Paket `de.swfdtf.git`. Token-Klassen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KEYWORD` | Schlüsselwort. |
| `STRING` | Zeichenkette oder Zeichenliteral. |
| `COMMENT` | Kommentar. |
| `NUMBER` | Zahlenliteral. |

## `AdaptiveFallbackGraph.FailureKind`

Paket `de.swfdtf.graphics`. Ursache eines Frame-Fehlers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GPU_TIMEOUT` | GPU-Timeout. |
| `OUT_OF_MEMORY` | Speicher der GPU reicht nicht aus. |
| `MISSING_EXTENSION` | Benötigte Extension fehlt. |
| `SHADER_COMPILE_ERROR` | Shader konnte nicht kompiliert werden. |

## `AdaptiveFallbackGraph.Tier`

Paket `de.swfdtf.graphics`. Pass-Satz, geordnet von voller Qualität bis zum 2D-Basic-Pass.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FULL` | Voller Pass-Satz. |
| `REDUCED` | Reduzierter Pass-Satz ohne aufwendige Effekte. |
| `BASIC_2D` | Minimaler 2D-Basic-Pass. |

## `AdaptiveIntegrator.Method`

Paket `de.swfdtf.graphics`. Verfahren.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VERLET` | Velocity-Verlet: symplektisch, für ortsabhängige Kräfte bei groben Schritten. |
| `SEMI_IMPLICIT_EULER` | Semi-implizites Euler: billig und stabil, für gedämpfte oder stoßende Bewegung. |
| `RK4` | Klassisches Runge-Kutta 4. Ordnung: höchste Genauigkeit für glatte Feder- und Orbitalbahnen. |

## `Advanced3DRenderingServices.IblEnvironment3D.SkyboxPreset`

Paket `de.swfdtf.graphics`. Built-in atmospheric cubemap presets tailored to KAGAYAKI story themes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SNOW_VALLEY` | Crisp winter snow valley sky and snow-bounce ground. |
| `CASTLE_TWILIGHT` | Warm amber sunset castle courtyard horizon. |
| `STARRY_NIGHT` | Deep indigo starry night sky with faint moonlight rim. |

## `Advanced3DRenderingServices.SubsurfaceScatteringModel.Preset`

Paket `de.swfdtf.graphics`. Material subsurface transmission presets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WAX` | Warm translucent candle wax. |
| `FOLIAGE` | Warm sunlit green/gold translucent tree foliage. |
| `SKIN` | Subtle warm crimson-peach skin rim translucency. |

## `AnimatedSpriteNode.PlayMode`

Paket `de.swfdtf.graphics`. Playback progression mode across sprite-sheet grid frames.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOOP` | Loops continuously from the last frame back to frame 0. |
| `PING_PONG` | Reverses playback direction cleanly at the first and last frames. |
| `ONCE` | Plays once from frame 0 to the final frame and stops there. |

## `AnimGraph.NodeType`

Paket `de.swfdtf.graphics`. Knotenarten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CLIP` | Clip-Abtastung. |
| `BLEND` | Lineares Blending zweier Eingänge. |
| `TWO_BONE_IK` | Zwei-Gelenk-IK. |
| `STATE` | Zustandsknoten mit Crossfade. |

## `AnimLayerStack.Mode`

Paket `de.swfdtf.graphics`. Verknüpfung einer Ebene mit der darunterliegenden Pose.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OVERRIDE` | Ersetzt die Pose anteilig durch die Clip-Pose. |
| `ADDITIVE` | Addiert `Clip − Referenz` anteilig. |

## `AsyncComputeScheduler.QueueKind`

Paket `de.swfdtf.graphics`. Queue, auf der ein Pass läuft.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GRAPHICS` | Grafik-Queue. |
| `COMPUTE` | Asynchrone Compute-Queue. |

## `AudioOcclusionRaycaster.Material`

Paket `de.swfdtf.graphics`. Materialien mit ihrer Dämpfungskonstante in 1/m (Modellannahme).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WOOD` | Holz, mittlere Dämpfung. |
| `STONE` | Stein, starke Dämpfung. |
| `GLASS` | Glas, schwache Dämpfung. |

## `BarrierPlanner.Kind`

Paket `de.swfdtf.graphics`. Art eines Barrieren-Befehls.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PIPELINE_BARRIER` | `vkCmdPipelineBarrier2`. |
| `SET_EVENT` | `vkCmdSetEvent2` (Erzeuger-Hälfte einer Split-Barriere). |
| `WAIT_EVENTS` | `vkCmdWaitEvents2` (Verbraucher-Hälfte einer Split-Barriere). |

## `BarrierPlanner.Layout`

Paket `de.swfdtf.graphics`. Image-Layout (`VkImageLayout`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNDEFINED` | `VK_IMAGE_LAYOUT_UNDEFINED`. |
| `GENERAL` | `VK_IMAGE_LAYOUT_GENERAL`. |
| `COLOR_ATTACHMENT` | `VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL`. |
| `DEPTH_ATTACHMENT` | `VK_IMAGE_LAYOUT_DEPTH_ATTACHMENT_OPTIMAL`. |
| `DEPTH_READ_ONLY` | `VK_IMAGE_LAYOUT_DEPTH_READ_ONLY_OPTIMAL`. |
| `SHADER_READ_ONLY` | `VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL`. |
| `TRANSFER_SRC` | `VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL`. |
| `TRANSFER_DST` | `VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL`. |
| `PRESENT_SRC` | `VK_IMAGE_LAYOUT_PRESENT_SRC_KHR`. |

## `BarrierPlanner.Usage`

Paket `de.swfdtf.graphics`. Art, wie ein Pass ein Image benutzt: Stage, Zugriff und benötigtes Layout.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TRANSFER_WRITE` | Kopieren in das Image. |
| `TRANSFER_READ` | Kopieren aus dem Image. |
| `COLOR_WRITE` | Color-Attachment beschreiben (inklusive Blending). |
| `DEPTH_WRITE` | Depth-Attachment beschreiben. |
| `DEPTH_READ` | Depth-Attachment nur testen. |
| `FRAGMENT_SAMPLE` | Im Fragment-Shader samplen. |
| `COMPUTE_SAMPLE` | Im Compute-Shader samplen. |
| `FRAGMENT_STORAGE_READ` | Im Fragment-Shader als Storage lesen. |
| `COMPUTE_STORAGE_READ` | Im Compute-Shader als Storage lesen. |
| `COMPUTE_STORAGE_WRITE` | Im Compute-Shader als Storage lesen und schreiben. |
| `PRESENT` | Zur Präsentation übergeben (nur als Endzustand sinnvoll). |

## `BillboardOrientation.Mode`

Paket `de.swfdtf.graphics`. Art der Ausrichtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SPHERICAL` | Normale zeigt voll zur Kamera. |
| `CYLINDRICAL_Y` | Zylindrisch: Hochachse bleibt Welt-Y, die Normale bleibt horizontal. |

## `BindlessDescriptorHeap.DescriptorType`

Paket `de.swfdtf.graphics`. Descriptor-Typ eines Bindings.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SAMPLED_IMAGE` | `VK_DESCRIPTOR_TYPE_SAMPLED_IMAGE` (Binding 0). |
| `STORAGE_BUFFER` | `VK_DESCRIPTOR_TYPE_STORAGE_BUFFER` (Binding 1). |
| `SAMPLER` | `VK_DESCRIPTOR_TYPE_SAMPLER` (Binding 2). |

## `BindlessTexturePool.Path`

Paket `de.swfdtf.graphics`. Gewählter Pfad.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BINDLESS` | Bindless-Handles. |
| `TEXTURE_2D_ARRAY` | Texture-Arrays. |

## `BreadcrumbTrail.Backend`

Paket `de.swfdtf.graphics`. Quelle der Marker.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AMD_BUFFER_MARKER` | `VK_AMD_buffer_marker`. |
| `NV_CHECKPOINTS` | `VK_NV_device_diagnostic_checkpoints`. |
| `CPU_SUBMISSION` | Rückfall ohne GPU-Marker: nur CPU-seitige Einreichung. |

## `BurnEdgeDissolve.Zone`

Paket `de.swfdtf.graphics`. Bereich eines Pixels.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BURNED` | Verbrannt. |
| `EMBER` | Glutlinie. |
| `ASH` | Asche. |
| `INTACT` | Unberührt. |

## `Camera3D.ProjectionMode`

Paket `de.swfdtf.graphics`. Camera projection mode.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PERSPECTIVE` | Standard 3D perspective projection. |
| `ORTHOGRAPHIC` | Distortion-free orthographic/isometric projection preserving parallel edges. |

## `CameraBrain.BlendCurve`

Paket `de.swfdtf.graphics`. Ease-Kurve der Überblendung (Polynome, plattformunabhängig).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CUT` | Harter Schnitt. |
| `LINEAR` | Linear. |
| `EASE_IN_OUT` | Smoothstep `3t² − 2t³`. |
| `EASE_IN` | Quadratisch beschleunigend. |
| `EASE_OUT` | Quadratisch abbremsend. |

## `CameraDirectorPresets.CameraPreset`

Paket `de.swfdtf.graphics`. Predefined cinematic camera framing presets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ESTABLISHING` | Neutral full-frame establishing shot centered at `zoom = 1.0f`. |
| `CLOSE_UP` | Tighter close-up shot with subtle upward framing bias. |
| `DRAMATIC_TILT` | Dutch-angle dramatic tilt with moderate zoom-in. |
| `PAN_LEFT_TO_RIGHT` | Horizontal pan offset shot across the stage. |
| `ZOOM_PULSE` | Subtle rhythmic zoom-in pulse. |

## `CameraShakePresets.Preset`

Paket `de.swfdtf.graphics`. Erzählerische Erschütterungsprofile.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EARTHQUAKE` | Starkes, kurzes Beben mit hoher Frequenz. |
| `TRAIN_RUMBLE` | Dauerhaftes, tiefes Rumpeln mit moderater Frequenz. |
| `HEARTBEAT` | Pulsierendes Schlagen in regelmäßigem Takt. |

## `ColorBlindnessFilter.AccessibilityMode`

Paket `de.swfdtf.graphics`. Supported color-vision and visual accessibility filter modes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | No color transformation (identity matrix). |
| `PROTANOPIA` | Red-weak/red-blind simulation (protanopia). |
| `DEUTERANOPIA` | Green-weak/green-blind simulation (deuteranopia). |
| `TRITANOPIA` | Blue-yellow color blindness simulation (tritanopia). |
| `HIGH_CONTRAST` | High-contrast boost for improved figure-ground separation. |
| `GRAYSCALE` | Rec. 709 luminance grayscale transform. |

## `ColorGlyphDecoder.Kind`

Paket `de.swfdtf.graphics`. Art der Farbglyphen-Quelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `COLR_V0` | `COLR` Version 0. |
| `COLR_V1` | `COLR` Version 1. |
| `CBDT` | `CBDT`/`CBLC`-PNG. |
| `SBIX` | `sbix`-PNG. |

## `ComputeSkinningPass.Backend`

Paket `de.swfdtf.graphics`. Verwendeter GPU-Pfad.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `COMPUTE` | Compute-Shader (OpenGL 4.3). |
| `TRANSFORM_FEEDBACK` | Vertex-Shader mit Transform Feedback (OpenGL 3.3). |

## `CrtFilterPass.Mask`

Paket `de.swfdtf.graphics`. Phosphor-Maskentyp.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Keine Maske. |
| `APERTURE_GRILLE` | Aperture-Grille: senkrechte RGB-Streifen (Trinitron-artig). |
| `SHADOW_MASK` | Shadow-Mask: versetztes Punktgitter. |

## `DebugLineBuffer.BodyState`

Paket `de.swfdtf.graphics`. Sleep-/Aktivitätszustand eines Körpers für die Farbcodierung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ACTIVE` | Aktiv simuliert. |
| `SLEEPY` | Ruhetimer läuft, Körper steht kurz vor dem Schlafen. |
| `ASLEEP` | Schlafend. |
| `STATIC` | Statisch (unbewegliche Geometrie). |

## `DebugVisualizerPass.Mode`

Paket `de.swfdtf.graphics`. Overlay-Modus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OFF` | Nur das Szenenbild. |
| `CLUSTER_HEATMAP` | Lichtanzahl je Froxel als Heatmap. |
| `CASCADE_BANDS` | Cascade-Farbbänder. |
| `HIZ_MIP` | Hi-Z-Mip-Stufe. |

## `DeferredHybridPath.RenderPath`

Paket `de.swfdtf.graphics`. Auswahl des Beleuchtungspfads.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FORWARD_PLUS` | Clustered Forward+ für alles. |
| `DEFERRED_HYBRID` | G-Buffer + Deferred-Beleuchtung für Opakes, Forward für Transparenzen. |

## `DeviceLostHandler.Status`

Paket `de.swfdtf.graphics`. Ergebnisstatus eines Frames.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OK` | Frame lief fehlerfrei. |
| `RESTARTED` | Gerät verloren, Renderer wurde neu initialisiert. |
| `GL_FALLBACK` | Gerät verloren, Neuinitialisierung scheiterte, OpenGL-Rückfall aktiv. |
| `FAILED` | Gerät verloren und keine Wiederherstellung möglich. |

## `DichromacySimulation.Type`

Paket `de.swfdtf.graphics`. Simulationsmodus. `NONE` lässt Farben unverändert.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Keine Simulation. |
| `PROTANOPIA` | Rotblindheit (L-Zapfen fehlen). |
| `DEUTERANOPIA` | Grünblindheit (M-Zapfen fehlen). |
| `TRITANOPIA` | Blaublindheit (S-Zapfen fehlen). |

## `DynamicRenderingEncoder.ImageLayout`

Paket `de.swfdtf.graphics`. `VkImageLayout`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNDEFINED` | Undefiniert. |
| `COLOR_ATTACHMENT_OPTIMAL` | Color-Attachment. |
| `DEPTH_ATTACHMENT_OPTIMAL` | Depth-Attachment. |
| `SHADER_READ_ONLY_OPTIMAL` | Shader-Lesezugriff. |

## `DynamicRenderingEncoder.LoadOp`

Paket `de.swfdtf.graphics`. `VkAttachmentLoadOp`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOAD` | Vorhandenen Inhalt laden. |
| `CLEAR` | Mit Clear-Wert löschen. |
| `DONT_CARE` | Inhalt undefiniert. |

## `DynamicRenderingEncoder.StoreOp`

Paket `de.swfdtf.graphics`. `VkAttachmentStoreOp`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STORE` | Ergebnis speichern. |
| `DONT_CARE` | Ergebnis verwerfen. |

## `FacsFaceRig.ActionUnit`

Paket `de.swfdtf.graphics`. Ausgewählte standardisierte FACS-Action-Units.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AU1` | Inner Brow Raiser. |
| `AU2` | Outer Brow Raiser. |
| `AU4` | Brow Lowerer. |
| `AU5` | Upper Lid Raiser. |
| `AU6` | Cheek Raiser. |
| `AU9` | Nose Wrinkler. |
| `AU12` | Lip Corner Puller (Lächeln). |
| `AU15` | Lip Corner Depressor. |
| `AU20` | Lip Stretcher. |
| `AU25` | Lips Part. |
| `AU26` | Jaw Drop (Kieferöffnung). |

## `FontAtlas.GlyphFieldMode`

Paket `de.swfdtf.graphics`. Sampling representation stored in a `FontAtlas` texture.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BITMAP` | Standard single-channel antialiased coverage bitmap. |
| `SDF` | Single-channel signed distance field centered at `0.5`. |
| `MSDF` | Multi-channel signed distance field evaluated via median(R, G, B). |

## `FontCascadeResolver.Role`

Paket `de.swfdtf.graphics`. Rolle einer Schrift in der Kaskade.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PRIMARY` | Hauptschrift (Latein/Standard). |
| `CJK` | Han, Kana, Hangul und CJK-Satzzeichen. |
| `ARABIC` | Arabische Schrift. |
| `EMOJI` | Farb- oder Monochrom-Emoji. |
| `LAST_RESORT` | Letzte Instanz, liefert `.notdef` (Glyphe 0), wenn niemand das Zeichen kennt. |

## `FootstepEventDetector.Foot`

Paket `de.swfdtf.graphics`. Fuß, der das Ereignis erzeugt hat.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Linker Fuß. |
| `RIGHT` | Rechter Fuß. |

## `ForceField2D.Kind`

Paket `de.swfdtf.graphics`. Art eines Feldes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONVEYOR` | Trägt den Körper mit fester Geschwindigkeit mit. |
| `ACCELERATION` | Konstante Beschleunigung (Wind). |
| `DRAG` | Bremst proportional zur Geschwindigkeit. |
| `VORTEX` | Tangentiale Beschleunigung um die Feldmitte. |

## `FrameGraph2D.Access`

Paket `de.swfdtf.graphics`. Zugriffszustand einer Textur für die Barrierenplanung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNDEFINED` | Inhalt undefiniert (frisch allokiert oder durch Aliasing verworfen). |
| `RENDER_TARGET_WRITE` | Als Render-Target-/Color-Attachment beschrieben. |
| `SHADER_READ` | Als Textur im Shader gelesen. |

## `FrameGraph3D.PassKind`

Paket `de.swfdtf.graphics`. Kategorie eines 3D-Passes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DEPTH_PREPASS` | Tiefen-Vorpass (Early-Z, ggf. Bewegungsvektoren). |
| `SHADOW` | Shadow-Map-Pass (eine Kaskade bzw. ein Licht). |
| `LIGHT_CULLING` | Clustered-Light-Culling (Froxel-Zuweisung). |
| `FORWARD_PLUS` | Clustered-Forward+-Hauptpass. |
| `GBUFFER` | Deferred-G-Buffer-Pass. |
| `LIGHTING` | Beleuchtungs-/Auflösungs-Pass (z. B. Deferred-Lighting, Schattenmaske, SSAO). |
| `VOLUMETRIC` | Volumetrische Effekte (Nebel, Lichtschächte). |
| `POST_FX` | Nachbearbeitung (Bloom, Tonemapping, AA). |
| `PRESENT` | Ausgabe in den Backbuffer. |

## `FullBodyIkSolver.Effector`

Paket `de.swfdtf.graphics`. Effektoren des Solvers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT_HAND` | Linke Hand. |
| `RIGHT_HAND` | Rechte Hand. |
| `LEFT_FOOT` | Linker Fuß. |
| `RIGHT_FOOT` | Rechter Fuß. |
| `HEAD` | Kopf. |
| `PELVIS` | Becken. |

## `GetUpPoseMatcher.LyingOrientation`

Paket `de.swfdtf.graphics`. Erkannte Liegelage nach einem Sturz.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FACE_UP` | Vorderseite zeigt nach oben (Rückenlage). |
| `FACE_DOWN` | Vorderseite zeigt nach unten (Bauchlage). |

## `GlfwWindow.WindowMode`

Paket `de.swfdtf.graphics`. Display presentation mode for a native GLFW window.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WINDOWED` | Standard decorated resizable desktop window. |
| `BORDERLESS_FULLSCREEN` | Borderless full-screen window matching the monitor's video mode resolution for fast task switching. |
| `EXCLUSIVE_FULLSCREEN` | Exclusive full-screen mode bound to a specific GLFW monitor handle. |

## `GlResourceAuditor.ResourceKind`

Paket `de.swfdtf.graphics`. OpenGL resource categories tracked by `GlResourceAuditor`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VAO` | Vertex array object. |
| `VBO` | Vertex buffer object. |
| `FBO` | Offscreen framebuffer object. |
| `TEXTURE` | 2D texture handle. |
| `SHADER` | Linked shader program. |

## `GlyphAtlas.Format`

Paket `de.swfdtf.graphics`. Pixelformat einer Atlas-Seite.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `R8` | Ein Byte je Pixel (Coverage / SDF). |
| `RGBA8` | Vier Bytes je Pixel (MSDF, Farbglyphen). |

## `GpuTextureFormat`

Paket `de.swfdtf.graphics`. Texturformate für Render-Graph-Ressourcen und G-Buffer-Attachments (`#1422`, `#1423`) mit zugehörigem OpenGL-Internal-Format und Speicherbedarf pro Pixel. Seit `#1622` auch Tiefenformate für den 3D-Render-Graphen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RGBA8` | 8 Bit UNORM je Kanal, vier Kanäle (`GL_RGBA8`). |
| `RGBA16` | 16 Bit UNORM je Kanal, vier Kanäle (`GL_RGBA16`) — bandingfreie Normalen. |
| `RGB10_A2` | 10 Bit UNORM je Farbkanal, 2 Bit Alpha (`GL_RGB10_A2`) — Albedo im Deferred-G-Buffer. |
| `RGBA16F` | 16-Bit-Halbfloat je Kanal, vier Kanäle (`GL_RGBA16F`) — HDR-Farbe. |
| `RG16F` | 16-Bit-Halbfloat, zwei Kanäle (`GL_RG16F`). |
| `R16F` | 16-Bit-Halbfloat, ein Kanal (`GL_R16F`) — z. B. Distanzfelder. |
| `R32F` | 32-Bit-Float, ein Kanal (`GL_R32F`). |
| `DEPTH32F` | 32-Bit-Float-Tiefe (`GL_DEPTH_COMPONENT32F`) — Reversed-Z-Tiefenpuffer und Shadow-Maps. |
| `DEPTH24_STENCIL8` | 24-Bit-Tiefe mit 8-Bit-Stencil (`GL_DEPTH24_STENCIL8`). |

## `Hdr10OutputPass.Mode`

Paket `de.swfdtf.graphics`. Ausgabeart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SDR_SRGB8` | 8 Bit sRGB. |
| `HDR10_PQ` | 10 Bit Rec.2020 PQ. |

## `HeightToNormalPass.Kernel`

Paket `de.swfdtf.graphics`. Ableitungskern.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SOBEL` | 3×3-Sobel (1-2-1). |
| `SCHARR` | 3×3-Scharr (3-10-3), rotationsgenauer. |

## `HexagonBokehPass.Aperture`

Paket `de.swfdtf.graphics`. Blendenform.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HEXAGON` | Sechseck mit Ecken auf der Waagerechten. |
| `CIRCLE` | Kreisscheibe. |

## `HiZPyramid.Convention`

Paket `de.swfdtf.graphics`. Tiefenkonvention, die festlegt, welcher Wert „fern“ ist.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STANDARD` | Klassisch (`near = 0`, `far = 1`): fern = `max`. |
| `REVERSED_Z` | Reversed-Z (`near = 1`, `far = 0`): fern = `min`. |

## `InteriorMapping.Face`

Paket `de.swfdtf.graphics`. Fläche des Innenraums, auf die der Strahl zuerst trifft.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BACK_WALL` | Rückwand bei maximaler Tiefe. |
| `CEILING` | Decke bei `v = 1`. |
| `FLOOR` | Boden bei `v = 0`. |
| `LEFT_WALL` | Linke Seitenwand bei `u = 0`. |
| `RIGHT_WALL` | Rechte Seitenwand bei `u = 1`. |

## `LedgeMantleMachine2D.State`

Paket `de.swfdtf.graphics`. Zustände des Automaten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GROUNDED` | Auf dem Boden. |
| `FALLING` | In der Luft (Sprung oder Fall). |
| `LEDGE_HANG` | An einer Kante eingehängt und wartend. |
| `MANTLING` | Zieht sich auf die Kante hoch. |

## `Material3D.ShaderStyle`

Paket `de.swfdtf.graphics`. Rendering shading model for 3D materials.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PBR` | Cook-Torrance metallic-roughness PBR shader. |
| `TOON` | Quantized anime cel-shader paired with inverted-hull outline pass. |
| `WATER` | Fresnel-reflective animated translucent water surface. |
| `CUTOUT` | Alpha-tested foliage / lattice cutout material (`discard` when `a < alphaCutoff`). |
| `DECAL` | Projected surface decal (footprints, runes) with polygon offset. |

## `MaterialDomain`

Paket `de.swfdtf.graphics`. Material-Domänen, Blend-Modi, Master-Knoten-Definitionen und automatische Render-Queue-Zuordnung (`#4676`). Jede Domäne definiert die zulässigen Blend-Modi, ihren zugehörigen Master-Knoten (`MasterNodeSpec`) und wählt über `defaultQueue(BlendMode)` automatisch die passende `RenderQueue`: Post-Process-Materialien landen stets im `RenderQueue#POST_STACK`, Decal-Materialien im `RenderQueue#DECAL_PASS`, UI-Materialien im `RenderQueue#UI_OVERLAY` und Sprite-Materialien in der `RenderQueue#SPRITE_LAYER`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SURFACE` | Physikalisch beleuchtete 3D-Oberfläche (PBR-G-Buffer / Forward+). |
| `UNLIT` | Unbeleuchtete 3D-Oberfläche (Emission, Skybox, VFX-Meshes). |
| `DECAL` | Projiziertes Oberflächen-Decal auf bestehende G-Buffer-Geometrie. |
| `POST_PROCESS` | Vollbild-Nachbearbeitung im Post-Processing-Stack. |
| `UI` | Benutzeroberflächen-Material im Screen-/HUD-Overlay. |
| `SPRITE` | 2D-Sprite-Material für Bühnenfiguren, Kacheln und 2D-Effekte. |

## `MaterialDomain.BlendMode`

Paket `de.swfdtf.graphics`. Mischmodus eines Materials.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OPAQUE` | Vollständig deckend, Tiefenschreibzugriff aktiv. |
| `MASKED` | Alpha-Test / Cutout ohne Teiltransparenz. |
| `TRANSLUCENT` | Standard-Alpha-Blending (`srcAlpha, 1 - srcAlpha`). |
| `ADDITIVE` | Additives Licht-Blending (`srcAlpha, 1`). |
| `MODULATE` | Multiplikatives Abdunkeln (`dstColor, 0`). |
| `PREMULTIPLIED_ALPHA` | Vormultipliziertes Alpha (`1, 1 - srcAlpha`) für 2D/UI. |

## `MaterialDomain.RenderQueue`

Paket `de.swfdtf.graphics`. Ziel-Render-Queue in aufsteigender Ausführungsreihenfolge.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OPAQUE_GEOMETRY` | Deckende 3D-Geometrie. |
| `ALPHA_TEST` | Alpha-getestete 3D-Geometrie (Cutout). |
| `DECAL_PASS` | Deferred-/Forward-Decal-Pass auf bereits gezeichneter Geometrie. |
| `TRANSPARENT_GEOMETRY` | Sortierte transparente 3D-Geometrie. |
| `POST_STACK` | Post-Processing-Stack nach dem Szenen-Rendering. |
| `SPRITE_LAYER` | 2D-Sprite-Ebene. |
| `UI_OVERLAY` | UI- und HUD-Overlay als letzter Schritt. |

## `MaterialInstance.ParamKind`

Paket `de.swfdtf.graphics`. Art eines Parameters.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOAT` | Skalar. |
| `VEC2` | `vec2`. |
| `VEC3` | `vec3`. |
| `VEC4` | `vec4`. |
| `COLOR` | RGBA-Farbe (wie `vec4`). |
| `TEXTURE` | Bindless-Texturindex (`uint`). |

## `OffMeshLink2D.State`

Paket `de.swfdtf.graphics`. Bewegungs-States.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WALK` | Normales Gehen. |
| `JUMP` | Sprung. |
| `CLIMB` | Leiter. |
| `TELEPORT` | Teleport (ohne Laufweg). |

## `PaletteDitherPass.Threshold`

Paket `de.swfdtf.graphics`. Schwellenverfahren.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BAYER_8X8` | Bayer-Matrix 8×8 (regelmäßiges Kreuzschraffur-Muster). |
| `BLUE_NOISE` | Blue-Noise-Schwellenkarte 64×64 (Void-and-Cluster, ohne niederfrequente Muster). |

## `ParticleEmitterNode.EffectKind`

Paket `de.swfdtf.graphics`. Built-in atmospheric emitter effect presets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SNOW` | Drifting snow crystals. |
| `RAIN` | Slanted rain streaks. |
| `FIREFLIES` | Glowing ambient fireflies / motes. |
| `SAKURA` | Drifting cherry blossom petals. |
| `SPARKS` | Rising warm embers / sparks. |

## `ParticleSystem.EmitterKind`

Paket `de.swfdtf.graphics`. Built-in atmospheric and FX particle presets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SNOW_BLOSSOM` | Snow Blossom option. |
| `RAIN` | Rain option. |
| `CHERRY_BLOSSOM` | Cherry Blossom option. |
| `SPARKS` | Sparks option. |
| `DUST` | Dust option. |

## `PhysicalCameraExposure.CalibrationMode`

Paket `de.swfdtf.graphics`. Kalibrierungsmodus der Kamera-Belichtungsformel.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STANDARD_INCIDENT` | Einfallslicht-Kalibrierung nach ISO 2720 (`C = 100 * pi`, `L_max = 1.0 * 2^EV100`): 100 000 Lux Sonnenlicht auf 18-%-Graukarte bei EV 15 belichten auf ~18 % linear. |
| `SBS_FROSTBITE` | Saturation-Based-Speed-Kalibrierung (SBS / Frostbite, `q = 0.65`, `L_max = 1.2 * 2^EV100`). |

## `PipelineCacheStore.Status`

Paket `de.swfdtf.graphics`. Ergebnis eines Ladeversuchs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOADED` | Cache passt zu GPU und Treiber und wurde geladen. |
| `MISSING` | Es gibt noch keine Cache-Datei. |
| `DISCARDED_GPU_MISMATCH` | Datei gehört zu einer anderen GPU und wurde gelöscht. |
| `DISCARDED_DRIVER_MISMATCH` | Datei gehört zu einer anderen Treiberversion und wurde gelöscht. |
| `DISCARDED_CORRUPT` | Magic, Format-Version, Länge oder Prüfsumme stimmen nicht; Datei wurde gelöscht. |

## `PipelineLibraryBackend.Part`

Paket `de.swfdtf.graphics`. Getrennt kompilierbare Pipeline-Teile (`VkGraphicsPipelineLibraryFlagBitsEXT`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VERTEX_INPUT_INTERFACE` | Vertex-Input-Interface (Attribute, Topologie). |
| `PRE_RASTERIZATION_SHADERS` | Pre-Raster-Shader (Vertex-/Geometry-Shader, Viewport, Rasterisierung). |
| `FRAGMENT_SHADER` | Fragment-Shader (inkl. Depth/Stencil). |
| `FRAGMENT_OUTPUT_INTERFACE` | Fragment-Output-Interface (Attachment-Formate, Blend). |

## `PixelScalerPipeline.Pass`

Paket `de.swfdtf.graphics`. Umschaltbare Upscaling-Pässe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `XBRZ` | Kantengerichtet, `1` Ausgabepixel Kantenglättung, Toleranz `0,0144`. |
| `SCALEFX` | Kantengerichtet, harte Kanten ohne Mischfarben, strenge Toleranz `0,0036`. |
| `OMNISCALE` | Kantengerichtet, `2` Ausgabepixel weiche Kanten, großzügige Toleranz `0,04`. |
| `SHARP_BILINEAR` | Scharfe Bilinear-Skalierung ohne Kantenerkennung. |

## `PortalStencilPass.Phase`

Paket `de.swfdtf.graphics`. Schritte einer Rekursionsstufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MARK_PORTAL` | Portal-Quad zeichnen: Stencil `d → d + 1`, nur wo es nicht verdeckt ist. |
| `CLEAR_DEPTH` | Portal-Quad auf Fernebene zeichnen: Tiefe in der Maske zurücksetzen. |
| `DRAW_SECTOR` | Meshes des Sektors zeichnen, Test `stencil == d + 1`. |
| `RESTORE_DEPTH` | Portal-Quad mit echter Tiefe zeichnen: Tiefe sichern, Stencil `d + 1 → d`. |

## `ProceduralPatternFill.Pattern`

Paket `de.swfdtf.graphics`. Mustertyp; `ordinal()` ist der Wert von `uPattern`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CHECK` | Karo. |
| `GUILLOCHE` | Guilloche-Linien. |
| `MARBLE` | Marmor. |
| `PARCHMENT` | Pergament. |

## `PropertyCurveTrack.Interpolation`

Paket `de.swfdtf.graphics`. Interpolationsmodus zwischen benachbarten Keyframes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STEP` | Konstanter Wert des vorherigen Keyframes bis zum nächsten. |
| `LINEAR` | Lineare Interpolation. |
| `CUBIC_HERMITE` | Kubische Hermite-Interpolation mit Ein- und Ausgangstangenten. |

## `RenderMode`

Paket `de.swfdtf.graphics`. Identifies the active rendering backend mode for KAGAYAKI.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MODE_2D` | Production LWJGL 3 / OpenGL 3.3 Core 2D layered and sprite rendering pipeline. |
| `MODE_3D` | Architectural perspective-camera stub reserved for future 3D stage extensions. |

## `RenderPipeline3D.DebugViewMode`

Paket `de.swfdtf.graphics`. Authoring debug visualization mode for 3D scenes in Window B.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SHADED` | Standard lit PBR / Toon rendering. |
| `WIREFRAME` | Geometric wireframe mesh edges. |
| `NORMALS` | RGB surface normal diagnostic visualization. |
| `OVERDRAW` | Transparent/depth overdraw heatmap visualization. |

## `RenderPipeline3D.ShadowQuality`

Paket `de.swfdtf.graphics`. Shadow map resolution presets (`LOW=512`, `MEDIUM=1024`, `HIGH=2048`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOW` | 512x512 depth shadow map. |
| `MEDIUM` | 1024x1024 PCF soft shadow map. |
| `HIGH` | 2048x2048 crisp high-resolution PCF shadow map. |

## `ReversedZDepth.DepthMode`

Paket `de.swfdtf.graphics`. Speicherung und Vergleich des Tiefenpuffers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `REVERSED_FLOAT32` | Reversed-Z, `GL_ZERO_TO_ONE`, `DEPTH_COMPONENT32F`, `GL_GREATER`. |
| `CONVENTIONAL_FLOAT32` | Klassisch, `GL_NEGATIVE_ONE_TO_ONE`, `DEPTH_COMPONENT32F`, `GL_LESS`. |
| `CONVENTIONAL_UNORM24` | Klassisch, `GL_NEGATIVE_ONE_TO_ONE`, 24-Bit-Fixkomma, `GL_LESS`. |

## `Rt2dLightPipeline.LightPath`

Paket `de.swfdtf.graphics`. Gewählter Lichtpfad.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RAY_QUERY` | Hardware-Raytracing per `VK_KHR_ray_query`. |
| `RADIANCE_CASCADES` | Fallback auf den Radiance-Cascades-Pfad. |

## `SamplerCache.AddressMode`

Paket `de.swfdtf.graphics`. Adressmodus je Achse.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `REPEAT` | Wiederholen. |
| `MIRRORED_REPEAT` | Gespiegelt wiederholen. |
| `CLAMP_TO_EDGE` | Randpixel klemmen. |
| `CLAMP_TO_BORDER` | Randfarbe verwenden. |

## `SamplerCache.CompareOp`

Paket `de.swfdtf.graphics`. Vergleichsoperation für Shadow-Sampler.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Kein Vergleich (normaler Sampler). |
| `NEVER` | Nie. |
| `LESS` | Kleiner. |
| `EQUAL` | Gleich. |
| `LESS_OR_EQUAL` | Kleiner oder gleich. |
| `GREATER` | Größer. |
| `NOT_EQUAL` | Ungleich. |
| `GREATER_OR_EQUAL` | Größer oder gleich. |
| `ALWAYS` | Immer. |

## `SamplerCache.Filter`

Paket `de.swfdtf.graphics`. Filtermodus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NEAREST` | Nächster Nachbar. |
| `LINEAR` | Lineare Interpolation. |

## `SamplerCache.MipmapMode`

Paket `de.swfdtf.graphics`. Mipmap-Modus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NEAREST` | Nächste Mip-Stufe. |
| `LINEAR` | Trilineare Mischung. |

## `Scene3DAnimationAndPhysicsServices.ParticleSystem3D.Preset3D`

Paket `de.swfdtf.graphics`. Built-in 3D atmospheric particle presets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SNOWFLAKES` | Falling 3D winter snowflakes drifting in depth layers. |
| `FIREFLIES` | Warm glowing forest fireflies drifting slowly in 3D volume. |

## `SceneNode.BlendMode`

Paket `de.swfdtf.graphics`. Per-node OpenGL blend mode controlling how fragment colors combine with the destination framebuffer.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NORMAL` | Standard premultiplied alpha blending (`GL_ONE, GL_ONE_MINUS_SRC_ALPHA`). |
| `ADDITIVE` | Bright additive glow (`GL_ONE, GL_ONE`). |
| `MULTIPLY` | Darkening multiplicative shading (`GL_DST_COLOR, GL_ONE_MINUS_SRC_ALPHA`). |
| `SCREEN` | Soft photographic screen lightening (`GL_ONE, GL_ONE_MINUS_SRC_COLOR`). |

## `SelectiveFxMask.Effect`

Paket `de.swfdtf.graphics`. Verfügbare Effekte.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GLITCH` | Zeilenversatz mit Kanaltrennung. |
| `PIXELATE` | Grobe Pixelblöcke. |
| `INVERT` | Farbumkehr. |
| `GLOW` | Aufhellendes Leuchten. |

## `ShaderGraphCompiler.Type`

Paket `de.swfdtf.graphics`. Skalar- und Vektortypen des Graphen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOAT` | `float`. |
| `VEC2` | `vec2`. |
| `VEC3` | `vec3`. |
| `VEC4` | `vec4`. |

## `ShaderTranspiler.Stage`

Paket `de.swfdtf.graphics`. Shader-Stufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VERTEX` | Vertex-Shader. |
| `FRAGMENT` | Fragment-Shader. |
| `COMPUTE` | Compute-Shader. |

## `ShaderTranspiler.Target`

Paket `de.swfdtf.graphics`. Zielplattform.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OPENGL_CORE` | OpenGL Core Profile (330–460). |
| `VULKAN` | Vulkan-GLSL 450/460 als Eingabe für SPIR-V. |

## `ShaderUniformLayout.Scalar`

Paket `de.swfdtf.graphics`. Skalartyp.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOAT` | 32-Bit-Float. |
| `INT` | 32-Bit-Integer mit Vorzeichen. |
| `UINT` | 32-Bit-Integer ohne Vorzeichen. |
| `BOOL` | Boolean (4 Byte). |

## `ShaderUniformLayout.Std`

Paket `de.swfdtf.graphics`. Speicherlayout-Regelwerk eines Blocks.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STD140` | OpenGL-`std140`: Array- und Matrixspalten-Strides auf 16 Byte aufgerundet. |
| `STD430` | OpenGL-`std430`: kompaktere Strides (nur Basis-Alignment). |

## `SkinnedMesh2D.Mode`

Paket `de.swfdtf.graphics`. Skinning-Verfahren.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LINEAR_BLEND` | Linear-Blend-Skinning (gewichtete Matrixsumme, Candy-Wrapper-anfällig). |
| `DUAL_QUATERNION` | Dual-Quaternion-Blending (volumenerhaltend bei Verdrehung). |

## `SpaceTimePlanner.Move`

Paket `de.swfdtf.graphics`. Art eines Schritts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WAIT` | Stehen bleiben, eine Tick-Dauer. |
| `WALK` | Eine Zelle in Richtung, eine Tick-Dauer. |
| `SPRINT` | Zwei Zellen in Richtung, eine Tick-Dauer. |

## `SpecConstantVariantSet.Type`

Paket `de.swfdtf.graphics`. Typ einer Specialization-Konstante.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BOOL` | `bool` (als `VkBool32`). |
| `INT` | `int`. |

## `SpirvReflector.DescriptorType`

Paket `de.swfdtf.graphics`. Descriptor-Typ (`VkDescriptorType`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SAMPLER` | `VK_DESCRIPTOR_TYPE_SAMPLER`. |
| `COMBINED_IMAGE_SAMPLER` | `VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER`. |
| `SAMPLED_IMAGE` | `VK_DESCRIPTOR_TYPE_SAMPLED_IMAGE`. |
| `STORAGE_IMAGE` | `VK_DESCRIPTOR_TYPE_STORAGE_IMAGE`. |
| `UNIFORM_TEXEL_BUFFER` | `VK_DESCRIPTOR_TYPE_UNIFORM_TEXEL_BUFFER`. |
| `STORAGE_TEXEL_BUFFER` | `VK_DESCRIPTOR_TYPE_STORAGE_TEXEL_BUFFER`. |
| `UNIFORM_BUFFER` | `VK_DESCRIPTOR_TYPE_UNIFORM_BUFFER`. |
| `STORAGE_BUFFER` | `VK_DESCRIPTOR_TYPE_STORAGE_BUFFER`. |
| `INPUT_ATTACHMENT` | `VK_DESCRIPTOR_TYPE_INPUT_ATTACHMENT`. |
| `ACCELERATION_STRUCTURE` | `VK_DESCRIPTOR_TYPE_ACCELERATION_STRUCTURE_KHR`. |

## `SpirvReflector.SpecKind`

Paket `de.swfdtf.graphics`. Skalartyp einer Specialization-Constant.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BOOL` | `bool`. |
| `INT` | Vorzeichenbehaftete Ganzzahl. |
| `UINT` | Vorzeichenlose Ganzzahl. |
| `FLOAT` | Gleitkommazahl. |

## `SplinePathStitcher.Kind`

Paket `de.swfdtf.graphics`. Art eines Stetigkeitsbruchs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `G0_DISCONTINUITY` | Die Segmente berühren sich nicht. |
| `G1_DISCONTINUITY` | Die Tangentenrichtungen weichen um mehr als 0,5° ab. |
| `C2_DISCONTINUITY` | Die zweiten Ableitungen weichen ab. |

## `StyledTextLayout.DecorationKind`

Paket `de.swfdtf.graphics`. Decoration categories generated or applied by `StyledTextLayout`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNDERLINE` | Underline option. |
| `STRIKETHROUGH` | Strikethrough option. |
| `DROP_SHADOW` | Drop Shadow option. |
| `OUTLINE` | Outline option. |
| `WAVY_UNDERLINE` | Wellenförmige Unterstreichung (`#2722`). |

## `StyledTextLayout.RevealEffect`

Paket `de.swfdtf.graphics`. Wie neu erscheinende Zeichen einblenden (`#2781`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Sofort da. |
| `INK` | Tinte, die in die Form zieht. |
| `STAMP` | Anschlag einer Schreibmaschine. |
| `SPARKS` | Davonstiebende Funken. |

## `StyledTextLayout.TypewriterController.RevealUnit`

Paket `de.swfdtf.graphics`. Was der Schreibmaschinen-Effekt auf einmal zeigt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CHARACTER` | Zeichen für Zeichen. |
| `WORD` | Ganze Wörter; verbundene Schriften wie Arabisch brechen so nicht auf. |
| `LINE` | Ganze Zeilen bis zum Umbruch im Text. |

## `SwapchainDriver.ColorSpace`

Paket `de.swfdtf.graphics`. `VkColorSpaceKHR` (Auswahl).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SRGB_NONLINEAR` | sRGB, nichtlinear (SDR). |
| `HDR10_ST2084` | HDR10 (BT.2020, ST.2084/PQ). |
| `EXTENDED_SRGB_LINEAR` | Erweiterter linearer sRGB-Raum (scRGB, HDR). |

## `SwapchainDriver.PresentMode`

Paket `de.swfdtf.graphics`. `VkPresentModeKHR`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FIFO` | Vertikale Synchronisation, immer verfügbar. |
| `MAILBOX` | Dreifachpufferung ohne Tearing. |
| `IMMEDIATE` | Sofortige Ausgabe, Tearing möglich. |

## `SwapchainDriver.Result`

Paket `de.swfdtf.graphics`. `VkResult`-Teilmenge der Swapchain-Aufrufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SUCCESS` | `VK_SUCCESS`. |
| `SUBOPTIMAL` | `VK_SUBOPTIMAL_KHR`: nutzbar, aber nicht mehr optimal. |
| `OUT_OF_DATE` | `VK_ERROR_OUT_OF_DATE_KHR`: neu erzeugen. |
| `TIMEOUT` | `VK_TIMEOUT`: innerhalb der Frist wurde kein Image frei (z. B. minimiertes Fenster). |

## `SynchronizationValidator.HazardType`

Paket `de.swfdtf.graphics`. Art eines Hazards.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `READ_AFTER_WRITE` | Lesen vor Sichtbarkeit des Schreibens. |
| `WRITE_AFTER_READ` | Schreiben während eines laufenden Lesezugriffs. |

## `TargetGroupFraming.Mode`

Paket `de.swfdtf.graphics`. Art der Sichtbarkeitsregelung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DOLLY` | Abstand regeln (bei Bedarf zusätzlich FOV weiten). |
| `FOV` | FOV regeln, Abstand fest. |

## `TexelDensityChecker.Verdict`

Paket `de.swfdtf.graphics`. Einstufung einer Fläche.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OK` | Dichte im erlaubten Bereich. |
| `OVER_RESOLVED` | Dichte über `OVER_DENSITY`. |
| `UNDER_RESOLVED` | Dichte unter `UNDER_DENSITY`. |

## `TextShaper.Direction`

Paket `de.swfdtf.graphics`. Laufrichtung eines Shaping-Laufs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LTR` | Links nach rechts. |
| `RTL` | Rechts nach links. |

## `TextTagParser.CueKind`

Paket `de.swfdtf.graphics`. Flow-control cue categories parsed from inline text tags.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WAIT_CLICK` | `{w}` — wait indefinitely for player click/advance. |
| `WAIT_TIMED` | `{w=1.5}` — pause typing for a timed duration in seconds. |
| `PARAGRAPH` | `{p}` or `{p=0.5}` — paragraph newline and click/timed pause. |
| `NO_WAIT` | `{nw}` — advance dialogue automatically without waiting for player click. |
| `FAST` | `{fast}` — reveal all characters prior to this tag instantaneously. |

## `Texture.SamplingMode`

Paket `de.swfdtf.graphics`. Texture magnification/minification filtering mode.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LINEAR` | Smooth bilinear interpolation suitable for illustrated art and UI. |
| `NEAREST` | Crisp nearest-neighbor sampling suitable for pixel art. |

## `TextureCompressionPreset`

Paket `de.swfdtf.graphics`. Texturkompressions-Voreinstellungen je Asset-Klasse mit plattformbezogener Zielauswahl (`#5639`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UI` | UI: verlustfrei (RGBA8, nicht vormultipliziert, ohne Mipmaps) auf allen Plattformen. |
| `BACKGROUND` | Hintergründe: BC7 auf dem Desktop, ASTC 6×6 auf Mobilgeräten. |
| `SPRITE` | Sprites: BC7 auf dem Desktop, ASTC 4×4 auf Mobilgeräten. |

## `TextureCompressionPreset.Format`

Paket `de.swfdtf.graphics`. Zielformat eines Artefakts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RGBA8` | Unkomprimiertes RGBA8 (`VK_FORMAT_R8G8B8A8_UNORM`). |
| `BC7` | BC7 4×4. |
| `ASTC_4X4` | ASTC LDR 4×4. |
| `ASTC_6X6` | ASTC LDR 6×6. |

## `TextureCompressionPreset.TargetPlatform`

Paket `de.swfdtf.graphics`. Zielplattform des Imports.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DESKTOP` | Windows, Linux, macOS: BC7. |
| `MOBILE` | Android, iOS: ASTC. |

## `TimelineFrameScheduler.PipelineStage`

Paket `de.swfdtf.graphics`. Sync2-Pipeline-Stages (`VkPipelineStageFlagBits2`) als 64-Bit-Masken.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TOP_OF_PIPE` | `TOP_OF_PIPE`. |
| `DRAW_INDIRECT` | `DRAW_INDIRECT`. |
| `VERTEX_INPUT` | `VERTEX_INPUT`. |
| `VERTEX_SHADER` | `VERTEX_SHADER`. |
| `FRAGMENT_SHADER` | `FRAGMENT_SHADER`. |
| `COLOR_ATTACHMENT_OUTPUT` | `COLOR_ATTACHMENT_OUTPUT`. |
| `COMPUTE_SHADER` | `COMPUTE_SHADER`. |
| `ALL_COMMANDS` | `ALL_COMMANDS`. |
| `COPY` | `COPY` (Sync2-spezifisch). |

## `ToneMappingPass.Operator`

Paket `de.swfdtf.graphics`. Tone-Mapping-Operator.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AGX` | AgX. |
| `ACES2_APPROX` | Näherung an ACES 2.0 (siehe Klassenbeschreibung). |

## `TransferStagingRing.Phase`

Paket `de.swfdtf.graphics`. Seite eines Queue-Family-Ownership-Transfers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RELEASE` | Freigabe auf der abgebenden Queue-Family. |
| `ACQUIRE` | Übernahme auf der empfangenden Queue-Family. |

## `Transition.Kind`

Paket `de.swfdtf.graphics`. Supported transition effect categories.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | None option. |
| `DISSOLVE` | Dissolve option. |
| `FADE` | Fade option. |
| `PIXELLATE` | Pixellate option. |
| `MOVE` | Move option. |
| `EASE` | Ease option. |
| `WIPE_LEFT` | Wipe Left option. |
| `WIPE_RIGHT` | Wipe Right option. |
| `WIPE_UP` | Wipe Up option. |
| `WIPE_DOWN` | Wipe Down option. |
| `SLIDE_LEFT` | Slide Left option. |
| `SLIDE_RIGHT` | Slide Right option. |
| `PUSH_LEFT` | Push Left option. |
| `PUSH_RIGHT` | Push Right option. |
| `IRIS_IN` | Iris In option. |
| `IRIS_OUT` | Iris Out option. |
| `BLINDS` | Blinds option. |
| `SQUARES` | Squares option. |
| `IMAGE_DISSOLVE` | Image Dissolve option. |
| `MULTIPLE` | Multiple option. |
| `FLASH_WHITE` | Two-part dissolve with peak white flash at `t = 0.15`. |
| `PUSH_UP` | Vertical scene push upward. |
| `SHATTER` | Shattered mirror tile dissolve effect. |
| `DISSOLVE_CURVE` | Non-linear parametric dissolve curve without mid-fade darkening dip. |

## `TurnInPlaceController.TurnDirection`

Paket `de.swfdtf.graphics`. Richtung einer aktiven Standdrehung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Keine Drehung aktiv. |
| `LEFT` | Drehung nach links (positiver Winkel). |
| `RIGHT` | Drehung nach rechts (negativer Winkel). |

## `TypographyAndLayoutServices.RichTextTypographyHelpers.OutlineMode`

Paket `de.swfdtf.graphics`. Rendering outline technique options (`#0730`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EIGHT_TAP` | Classic 8-tap offset contour outline. |
| `SDF` | Crisp Signed-Distance-Field outline for small UI sizes. |

## `UiDrawListCompiler.Kind`

Paket `de.swfdtf.graphics`. Art eines UI-Elements.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `QUAD` | Gefülltes oder texturiertes Rechteck. |
| `GLYPH` | Textglyphe. |
| `VECTOR` | Vektor-Primitive (Linie, Polygon, Kreis …). |

## `UiLayerPass.Effect`

Paket `de.swfdtf.graphics`. Effekt beim Zurückmischen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CRT` | Lochmaske und Zeilen einer Röhre. |
| `HOLOGRAM` | Wandernde Scanlines mit Blaustich. |
| `CHROMATIC_ABERRATION` | Farbsäume durch waagrecht versetzte Kanäle. |
| `WATER` | Wellenförmige Verzerrung. |
| `MASK` | Alpha-Maske: der Rotkanal der Maskentextur, auf die Fläche gestreckt. |

## `UnicodeBidiAlgorithm.BidiClass`

Paket `de.swfdtf.graphics`. Bidi-Klassen (`Bidi_Class`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `L` | Left-to-Right. |
| `R` | Right-to-Left. |
| `AL` | Arabic Letter. |
| `EN` | European Number. |
| `ES` | European Separator. |
| `ET` | European Terminator. |
| `AN` | Arabic Number. |
| `CS` | Common Separator. |
| `NSM` | Nonspacing Mark. |
| `BN` | Boundary Neutral. |
| `B` | Paragraph Separator. |
| `S` | Segment Separator. |
| `WS` | Whitespace. |
| `ON` | Other Neutral. |
| `LRE` | Left-to-Right Embedding. |
| `LRO` | Left-to-Right Override. |
| `RLE` | Right-to-Left Embedding. |
| `RLO` | Right-to-Left Override. |
| `PDF` | Pop Directional Format. |
| `LRI` | Left-to-Right Isolate. |
| `RLI` | Right-to-Left Isolate. |
| `FSI` | First Strong Isolate. |
| `PDI` | Pop Directional Isolate. |

## `UnicodeLineBreaker.BreakKind`

Paket `de.swfdtf.graphics`. Entscheidung an einer Position zwischen zwei Code Points.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PROHIBITED` | Kein Umbruch erlaubt (`×`). |
| `ALLOWED` | Umbruch möglich (`÷`). |
| `MANDATORY` | Zwingender Umbruch (`!`). |

## `UnicodeLineBreaker.LineBreakClass`

Paket `de.swfdtf.graphics`. Line\_Break-Klassen (nach `LB1`; `AI`, `SG`, `XX`, `SA`, `CJ` entfallen).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BK` | Mandatory Break. |
| `CR` | Carriage Return. |
| `LF` | Line Feed. |
| `CM` | Combining Mark. |
| `NL` | Next Line. |
| `WJ` | Word Joiner. |
| `ZW` | Zero Width Space. |
| `GL` | Non-breaking (Glue). |
| `SP` | Space. |
| `ZWJ` | Zero Width Joiner. |
| `B2` | Break Opportunity Before and After. |
| `BA` | Break After. |
| `BB` | Break Before. |
| `HY` | Hyphen. |
| `CB` | Contingent Break. |
| `CL` | Close Punctuation. |
| `CP` | Close Parenthesis. |
| `EX` | Exclamation/Interrogation. |
| `IN` | Inseparable. |
| `NS` | Nonstarter. |
| `OP` | Open Punctuation. |
| `QU` | Quotation. |
| `IS` | Infix Numeric Separator. |
| `NU` | Numeric. |
| `PO` | Postfix Numeric. |
| `PR` | Prefix Numeric. |
| `SY` | Symbols Allowing Break After. |
| `AL` | Alphabetic. |
| `EB` | Emoji Base. |
| `EM` | Emoji Modifier. |
| `H2` | Hangul LV Syllable. |
| `H3` | Hangul LVT Syllable. |
| `HL` | Hebrew Letter. |
| `ID` | Ideographic. |
| `JL` | Hangul L Jamo. |
| `JV` | Hangul V Jamo. |
| `JT` | Hangul T Jamo. |
| `RI` | Regional Indicator. |
| `AK` | Aksara. |
| `AP` | Aksara Pre-Base. |
| `AS` | Aksara Start. |
| `VF` | Virama Final. |
| `VI` | Virama. |

## `VectorPathUiCanvas.FillRule`

Paket `de.swfdtf.graphics`. Füllregel.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EVEN_ODD` | Ungerade Windungszahl ist innen. |
| `NON_ZERO` | Windungszahl ungleich null ist innen. |

## `VerticalOrientation`

Paket `de.swfdtf.graphics`. Unicode-Eigenschaft `Vertical_Orientation` nach UAX #50 (`#2632`). Die Tabelle liegt als Ressource `unicode/VerticalOrientation.txt` vor und enthält nur Bereiche mit einem Wert ungleich `R`; alle übrigen Code Points sind laut UAX #50 `R`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `U` | Upright: aufrecht, so wie im Zeichensatz gezeichnet. |
| `R` | Rotated: um 90 Grad im Uhrzeigersinn gedreht. |
| `Tu` | Transformed Upright: vertikale Variante, ersatzweise aufrecht. |
| `Tr` | Transformed Rotated: vertikale Variante, ersatzweise gedreht. |

## `VerticalTextLayout.CellKind`

Paket `de.swfdtf.graphics`. Darstellungsart einer Zelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UPRIGHT` | Aufrecht. |
| `ROTATED` | Um 90 Grad im Uhrzeigersinn gedreht. |
| `VERTICAL_FORM` | Aufrecht mit der `vert`-Glyphe. |
| `TATECHUYOKO` | Tatechuyoko: mehrere Zeichen nebeneinander in einer Zelle. |

## `VerticalTextRenderer.Role`

Paket `de.swfdtf.graphics`. Rolle eines Zeichens.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BASE` | Grundtext. |
| `OVER` | Lesehilfe rechts. |
| `UNDER` | Lesehilfe links. |
| `ZHUYIN` | Zhuyin-Zeichen. |
| `TONE` | Zhuyin-Ton neben der Zhuyin-Spalte. |
| `KUNTEN` | Lesemarke. |

## `VideoPlayer.State`

Paket `de.swfdtf.graphics`. Playback lifecycle state of a `VideoPlayer`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STOPPED` | Stopped option. |
| `PLAYING` | Playing option. |
| `PAUSED` | Paused option. |
| `ENDED` | Ended option. |

## `VkDebugMessenger.MessageType`

Paket `de.swfdtf.graphics`. `VkDebugUtilsMessageTypeFlagBitsEXT`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GENERAL` | Allgemein. |
| `VALIDATION` | Validation. |
| `PERFORMANCE` | Performance. |

## `VkDebugMessenger.Severity`

Paket `de.swfdtf.graphics`. `VkDebugUtilsMessageSeverityFlagBitsEXT`, aufsteigend nach Schwere.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VERBOSE` | Ausführliche Diagnose. |
| `INFO` | Information. |
| `WARNING` | Warnung (möglicher Fehler, Performance). |
| `ERROR` | Fehler (Verstoß gegen die Spezifikation). |

## `VkSwapchainManager.Status`

Paket `de.swfdtf.graphics`. Zustand eines Frames.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RENDER` | Ein Image wurde geholt; es kann gerendert werden. |
| `SKIPPED` | Fenster minimiert, kein Image frei oder die Surface ändert sich noch: Frame überspringen, Events weiter pumpen, später erneut versuchen. |

## `VulkanFeature`

Paket `de.swfdtf.graphics`. Für KAGAYAKI relevante Vulkan-Gerätemerkmale samt Feature-Struktur bzw. Extension, über die sie aktiviert werden (`#4622`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DYNAMIC_RENDERING` | `dynamicRendering` (Vulkan 1.3) — Rendering ohne `VkRenderPass`/`VkFramebuffer`. |
| `SYNCHRONIZATION_2` | `synchronization2` (Vulkan 1.3) — `vkQueueSubmit2` und 64-Bit-Stage-Masks. |
| `TIMELINE_SEMAPHORE` | `timelineSemaphore` (Vulkan 1.2). |
| `DESCRIPTOR_INDEXING` | `descriptorIndexing` inkl. `UPDATE_AFTER_BIND` und `PARTIALLY_BOUND` (Vulkan 1.2). |
| `BUFFER_DEVICE_ADDRESS` | `bufferDeviceAddress` (Vulkan 1.2). |
| `MEMORY_BUDGET` | Speicherbudget-Abfrage über die Geräte-Extension `VK_EXT_memory_budget`. |

## `VulkanObjectType`

Paket `de.swfdtf.graphics`. Vulkan-Objekttypen, die ein `VulkanDriver` je Gerät buchführt (`#4622`, `#4627`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IMAGE` | `VkImage`. |
| `IMAGE_VIEW` | `VkImageView`. |
| `BUFFER` | `VkBuffer`. |
| `DEVICE_MEMORY` | `VkDeviceMemory`. |
| `SAMPLER` | `VkSampler`. |
| `PIPELINE` | `VkPipeline`. |
| `PIPELINE_LAYOUT` | `VkPipelineLayout`. |
| `DESCRIPTOR_SET_LAYOUT` | `VkDescriptorSetLayout`. |
| `DESCRIPTOR_POOL` | `VkDescriptorPool`. |
| `SEMAPHORE` | `VkSemaphore` (binär oder Timeline). |
| `COMMAND_POOL` | `VkCommandPool`. |
| `COMMAND_BUFFER` | `VkCommandBuffer`. |
| `QUEUE` | `VkQueue`. |
| `EVENT` | `VkEvent`. |
| `SHADER_MODULE` | `VkShaderModule`. |
| `DESCRIPTOR_SET` | `VkDescriptorSet`. |
| `RENDER_PASS` | `VkRenderPass` — wird von KAGAYAKI dank Dynamic Rendering nie erzeugt. |
| `FRAMEBUFFER` | `VkFramebuffer` — wird von KAGAYAKI dank Dynamic Rendering nie erzeugt. |

## `VulkanPhysicalDeviceInfo.DeviceType`

Paket `de.swfdtf.graphics`. Gerätetyp (`VkPhysicalDeviceType`); die Reihenfolge entspricht absteigender Präferenz.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DISCRETE_GPU` | Diskrete GPU. |
| `INTEGRATED_GPU` | Integrierte GPU. |
| `VIRTUAL_GPU` | Virtuelle GPU. |
| `CPU` | Software-Implementierung auf der CPU (z. B. Lavapipe). |
| `OTHER` | Sonstiges Gerät. |

## `VulkanShaderCompiler.Stage`

Paket `de.swfdtf.graphics`. Unterstützte Shader-Stufen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VERTEX` | Vertex-Shader. |
| `FRAGMENT` | Fragment-Shader. |
| `COMPUTE` | Compute-Shader. |

## `WboitPass.Precision`

Paket `de.swfdtf.graphics`. Genauigkeit der Akkumulationsziele.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOAT32` | `RGBA32F`/`R32F`: Reihenfolgeabweichung weit unter 1 LSB, auch bei tausenden Schichten. |
| `FLOAT16` | `RGBA16F`/`R16F`: halber Speicher; wegen der 11-Bit-Mantisse streut das Endbild bei umgekehrter Reihenfolge um bis zu 2 LSB (gemessen, Apple M3), Überlauf bei sehr vielen hellen Schichten. |

## `WeatherOverlayController.WeatherPreset`

Paket `de.swfdtf.graphics`. Built-in atmospheric weather presets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CLEAR` | Clear atmosphere with neutral tint and no active weather particles. |
| `RAIN` | Cool overcast rain streaks with desaturated slate tint. |
| `SNOW` | Gentle drifting snow with crisp cool-white tint. |
| `SAKURA` | Falling cherry blossoms with soft spring-pink ambient tint. |
| `FOG` | Dense hazy mist with lifted brightness, reduced contrast, and floating motes. |
| `EMBERS` | Warm glowing rising embers with amber-orange color grading. |

## `Gl3.TextureFormat`

Paket `de.swfdtf.graphics.stage3d`. Pixelformat eines Texturbildes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RGBA8` | 8 Bit je Kanal. |
| `RGBA16F` | Halbe Gleitkommazahl je Kanal, nur wenn `supportsFloatTargets()`. |
| `DEPTH24` | Tiefe mit 24 Bit, fuer Schattenkarten. |

## `Object3D.Shape`

Paket `de.swfdtf.graphics.stage3d`. Grundform einer Vorlage.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MESH` | glTF-Modell. |
| `BOX` | Quader. |
| `SPHERE` | Kugel. |
| `CYLINDER` | Zylinder. |
| `PLANE` | Waagerechte Flaeche. |
| `BILLBOARD` | Aufrechtes Bild, das sich um die Hochachse zur Kamera dreht. |

## `Stage3DInput.Phase`

Paket `de.swfdtf.graphics.stage3d`. Art eines Zeigerereignisses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DOWN` | Aufgesetzt. |
| `MOVE` | Bewegt oder gehalten. |
| `UP` | Abgehoben. |

## `AgeGateProfile.CommunityFeature`

Paket `de.swfdtf.liveops`. Community-Funktionen, die im Jugendschutzprofil gesperrt werden.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MODS` | Mod-Browser und Community-Mods. |
| `RATINGS` | Mod-Bewertungen und Kommentare. |
| `GALLERY` | Community-Screenshotgalerie. |
| `ANNOUNCEMENTS` | Neuigkeiten- und Community-Feeds. |

## `ConsentCategory`

Paket `de.swfdtf.liveops`. Getrennte Opt-in-Kategorien der Einwilligungsverwaltung nach DSGVO (`#5822`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TELEMETRY` | Anonyme Nutzungs-Telemetrie. |
| `CRASH_REPORTS` | Absturzberichte. |
| `ANNOUNCEMENTS` | Abruf von Ankündigungen/News (verrät die IP-Adresse an den Server). |

## `CrashDialogModel.Choice`

Paket `de.swfdtf.liveops`. Nutzerwahl im Absturzdialog.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SEND` | Bericht mit Kommentar senden. |
| `DISCARD` | Bericht verwerfen, nichts übertragen. |

## `CrashReport.Kind`

Paket `de.swfdtf.liveops`. Art des Absturzes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNCAUGHT_EXCEPTION` | Unbehandelte Java-Ausnahme, im Prozess gefangen. |
| `JVM_FATAL_ERROR` | Fataler JVM-Fehler (z. B. `CrashOnOutOfMemoryError`, interner Fehler), vom Wächter gesichert. |
| `NATIVE_SIGNAL` | Nativer Absturz durch Signal (z. B. `SIGSEGV`), vom Wächter gesichert. |
| `UNKNOWN_TERMINATION` | Prozessende ohne sauberes Herunterfahren und ohne hs\_err-Protokoll (z. B. `kill -9`). |

## `ModCapability`

Paket `de.swfdtf.liveops`. Fähigkeiten, die ein Mod im Manifest deklarieren muss (`#5843`). Ohne Deklaration ist alles gesperrt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NET` | Netzwerkzugriff. |
| `FS_READ` | Lesen im Mod-Datenverzeichnis. |
| `FS_WRITE` | Schreiben im Mod-Datenverzeichnis. |

## `ModConflicts.Kind`

Paket `de.swfdtf.liveops`. Art der Überschneidung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FILE` | Gleiche Datei. |
| `HOOK` | Gleicher Hook. |

## `RemoteConfig.Status`

Paket `de.swfdtf.liveops`. Ergebnis des letzten Ladeversuchs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DEFAULTS` | Noch nichts geladen: Standardwerte. |
| `APPLIED` | Dokument geprüft und übernommen. |
| `MALFORMED` | Dokument syntaktisch ungültig. |
| `UNKNOWN_KEY` | Schlüssel-ID nicht vertrauenswürdig. |
| `SIGNATURE_INVALID` | Signatur ungültig (manipuliertes Dokument). |
| `NOT_YET_VALID` | Gültigkeitszeitraum hat noch nicht begonnen. |
| `EXPIRED` | Gültigkeitszeitraum abgelaufen. |
| `ROLLBACK` | Version älter als die zuletzt akzeptierte. |
| `FETCH_FAILED` | Abruf fehlgeschlagen. |

## `TelemetryEvents.ChapterStep`

Paket `de.swfdtf.liveops`. Schritt eines Kapitels im Fortschritts-Funnel (`#5836`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `START` | Kapitel begonnen. |
| `COMPLETE` | Kapitel abgeschlossen. |
| `ENDING` | Kapitel endete in einem Ende. |

## `TelemetryEvents.Platform`

Paket `de.swfdtf.liveops`. Grobe Plattformklasse (keine Geräte-IDs).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WINDOWS` | Windows. |
| `MACOS` | macOS. |
| `LINUX` | Linux. |
| `OTHER` | Sonstige. |

## `AnalysisDatabase.EventKind`

Paket `de.swfdtf.lsp`. Ereignisart im Query-Trace.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CACHED` | Bereits in der aktuellen Revision verifiziert (Memo-Treffer). |
| `VALIDATED` | Abhängigkeiten geprüft und unverändert: wiederverwendet ohne Neuberechnung. |
| `BACKDATED` | Neu berechnet, Ergebnis gleich dem alten: Änderungsrevision bleibt erhalten. |
| `EXECUTED` | Neu berechnet mit neuem Ergebnis. |

## `AnalysisDatabase.QueryKind`

Paket `de.swfdtf.lsp`. Art einer Abfrage.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TEXT` | Eingabe: Dateitext. |
| `FILE_SET` | Eingabe: Dateimenge. |
| `PARSE` | CST und Kern-AST einer Datei. |
| `MODULE_INDEX` | Modulname → Datei über alle Dateien. |
| `MODULE_INTERFACE` | Schnittstelle (Signaturen) einer Datei. |
| `SYMBOLS` | Dokumentsymbole einer Datei. |
| `TYPES` | Typen und Typdiagnosen einer Datei. |
| `DIAGNOSTICS` | Alle Diagnosen einer Datei. |

## `AnalysisDatabase.Severity`

Paket `de.swfdtf.lsp`. Schweregrad einer Diagnose.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ERROR` | Fehler. |
| `WARNING` | Warnung. |
| `HINT` | Unaufdringlicher Hinweis (Stil, Stimme). |

## `RequestScheduler.Priority`

Paket `de.swfdtf.lsp`. Ausführungspriorität einer Anfrage.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INTERACTIVE` | Vom Benutzer ausgelöst (Vervollständigung, Hover, Diagnosen). |
| `BACKGROUND` | Hintergrundarbeit (Indexierung, Analyse). |

## `VJavaLanguageServer.State`

Paket `de.swfdtf.lsp`. Lebenszyklus-Zustand.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNINITIALIZED` | Vor `initialize`. |
| `RUNNING` | Nach `initialize`, Anfragen werden bearbeitet. |
| `SHUTDOWN` | Nach `shutdown`. |
| `EXITED` | Nach `exit`. |

## `ColorMatrix4f.TimeOfDayPreset`

Paket `de.swfdtf.math`. Time-of-day atmospheric color-grading presets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MORNING` | Crisp warm-golden sunrise tone. |
| `NOON` | Clear neutral daylight tone. |
| `EVENING` | Rich amber-peach sunset tone. |
| `NIGHT` | Cool moonlit indigo night tone. |

## `Easing.EaseType`

Paket `de.swfdtf.math`. Built-in easing curve presets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LINEAR` | Constant speed: `f(t) = t`. |
| `EASE` | Standard CSS ease curve: `cubic-bezier(0.25, 0.1, 0.25, 1.0)`. |
| `EASE_IN` | Slow start, accelerating end: `cubic-bezier(0.42, 0.0, 1.0, 1.0)`. |
| `EASE_OUT` | Fast start, decelerating end: `cubic-bezier(0.0, 0.0, 0.58, 1.0)`. |
| `EASE_IN_OUT` | Smooth acceleration and deceleration: `cubic-bezier(0.42, 0.0, 0.58, 1.0)`. |
| `SMOOTHSTEP` | Hermite smoothstep polynomial: `t^2 * (3 - 2t)`. |

## `NoisePipeline.Basis`

Paket `de.swfdtf.math`. Basis-Noise-Typ.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VALUE` | Interpoliertes Werte-Rauschen (Quintic-Fade). |
| `PERLIN` | Klassisches Perlin-Gradientenrauschen. |
| `OPEN_SIMPLEX2` | OpenSimplex2 (Fast, 2D). |
| `WORLEY` | Worley/Cellular (F1-Distanz, auf `[-1, 1]` abgebildet). |

## `QuasiRandom2D.Kind`

Paket `de.swfdtf.math`. Verfügbare Folgen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HALTON` | Halton-Folge zu den Basen 2 und 3. |
| `SOBOL` | Sobol-Folge mit den Dimensionen 1 und 2. |

## `SeedNode.Level`

Paket `de.swfdtf.math`. Ebenen der Kaskade.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WORLD` | Welt (Wurzel). |
| `REGION` | Region. |
| `CHUNK` | Chunk. |
| `ENTITY` | Entity. |

## `BlockingSolver.Facing`

Paket `de.swfdtf.narrative`. Blickrichtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Nach links. |
| `RIGHT` | Nach rechts. |

## `BlockingSolver.Slot`

Paket `de.swfdtf.narrative`. Benannter Bühnenplatz (Deklaration von links nach rechts).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT_FAR` | Ganz links. |
| `LEFT` | Links. |
| `LEFT_NEAR` | Links nahe der Mitte. |
| `CENTER` | Mitte. |
| `RIGHT_NEAR` | Rechts nahe der Mitte. |
| `RIGHT` | Rechts. |
| `RIGHT_FAR` | Ganz rechts. |

## `ChoiceEdge.Kind`

Paket `de.swfdtf.narrative`. Kantenart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JUMP` | `jump <label>`. |
| `CALL` | `call <label>` (Rückkehr an die Aufrufstelle). |
| `CHOICE` | Menüoption. |
| `BRANCH` | Zweig eines `if`/`elif`/`else` oder `match`. |
| `TIMEOUT` | Zeitüberschreitung eines Menüs (`timeout(ms)`). |
| `EVENT` | Ereignis-Auslöser (`after`, `on_interact`, `on_collide` …). |
| `MERGE` | Rückführung eines Zweigs in den `MergeJoinNode`. |
| `FALLTHROUGH` | Durchfallen ans Folgelabel derselben Datei. |

## `ClueType`

Paket `de.swfdtf.narrative`. Art eines Hinweises auf dem Ermittlungsbrett (`#4230`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EVIDENCE` | Sachbeweis. |
| `TESTIMONY` | Zeugenaussage. |
| `DEDUCTION` | Aus anderen Hinweisen geschlossene Erkenntnis. |

## `CodexUnlockStateMachine.Stage`

Paket `de.swfdtf.narrative`. Wissensstufe eines Eintrags in aufsteigender Reihenfolge.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOCKED` | Unbekannt. |
| `STUB` | Nur angerissen. |
| `FULL` | Vollständiger Artikel. |
| `TWIST_REVEALED` | Inklusive Wendung der Geschichte. |

## `CountdownState.UrgencyPhase`

Paket `de.swfdtf.narrative`. Dringlichkeitsphase.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CALM` | Viel Zeit. |
| `WARNING` | Zeit wird knapp. |
| `CRITICAL` | Letzter Augenblick. |
| `EXPIRED` | Abgelaufen. |

## `CrossExaminationController.Action`

Paket `de.swfdtf.narrative`. Spieleraktion.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NEXT_STATEMENT` | Nächste Aussage. |
| `PRESS_STATEMENT` | Zur Aussage nachhaken. |
| `PRESENT_EVIDENCE` | Beweis vorlegen. |

## `CrossExaminationController.State`

Paket `de.swfdtf.narrative`. Zustand.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TESTIMONY` | Aussage wird vorgetragen. |
| `PRESSING` | Nachfrage läuft. |
| `SOLVED` | Widerspruch aufgedeckt (Endzustand). |

## `GuardExpr.LiteralKind`

Paket `de.swfdtf.narrative`. Art eines Literals.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NUMBER` | Ganz- oder Gleitkommazahl im Quelltext. |
| `STRING` | Zeichenkette (Inhalt ohne Anführungszeichen, Escapes unverändert). |
| `BOOLEAN` | `true`/`false` bzw. `True`/`False`. |
| `NULL` | `null`/`None`. |

## `HintCode`

Paket `de.swfdtf.narrative`. Definiertes Ergebnis eines Kombinationsversuchs (`#4231`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SUCCESS` | Neue Erkenntnis gewonnen. |
| `TOO_FEW` | Weniger als zwei verschiedene Hinweise. |
| `UNKNOWN_CLUE` | Mindestens eine ID ist unbekannt. |
| `NOT_DISCOVERED` | Mindestens ein Hinweis wurde noch nicht gefunden. |
| `INCOMPLETE` | Richtige Richtung, aber es fehlt noch mindestens ein Hinweis. |
| `SURPLUS` | Die Auswahl enthält eine gültige Kombination plus Überflüssiges. |
| `NO_MATCH` | Keine Regel passt. |
| `ALREADY_DEDUCED` | Die Erkenntnis ist bereits bekannt. |

## `InterruptPriorityArbiter.Priority`

Paket `de.swfdtf.narrative`. Priorität, aufsteigend deklariert.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AMBIENT_BARK` | Beiläufiges Gerede. |
| `TIMED_INTERRUPT` | Zeitgebundener Einwurf. |
| `CRITICAL_STORY` | Handlungskritischer Dialog. |

## `InterruptPriorityArbiter.State`

Paket `de.swfdtf.narrative`. Zustand eines Streams.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ACTIVE` | Spielt im Vordergrund. |
| `DUCKED` | Spielt leiser. |
| `PAUSED` | Angehalten. |
| `QUEUED` | Wartet auf den ersten Start. |
| `ABORTED` | Abgebrochen. |
| `DROPPED` | Verworfen, ohne je zu starten. |
| `FINISHED` | Regulär beendet. |

## `InterruptPriorityArbiter.Strategy`

Paket `de.swfdtf.narrative`. Behandlung eines verdrängten Streams.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ABORT` | Abbrechen. |
| `PAUSE` | Anhalten und später fortsetzen. |
| `DUCK` | Mit `InterruptPriorityArbiter#DUCK_GAIN` weiterspielen. |

## `RelationAxis`

Paket `de.swfdtf.narrative`. Getrennte Achsen einer gerichteten Beziehung im `RelationshipGraph` (`#4223`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AFFECTION` | Zuneigung. |
| `TRUST` | Vertrauen. |
| `RIVALRY` | Rivalität. |
| `FEAR` | Furcht. |

## `RelationshipThresholdBus.Op`

Paket `de.swfdtf.narrative`. Vergleichsoperator der Schwelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GREATER_OR_EQUAL` | Wert ≥ Schwelle; scharf wieder bei Wert &lt; Schwelle − Hysterese. |
| `GREATER` | Wert &gt; Schwelle; scharf wieder bei Wert ≤ Schwelle − Hysterese. |
| `LESS_OR_EQUAL` | Wert ≤ Schwelle; scharf wieder bei Wert &gt; Schwelle + Hysterese. |
| `LESS` | Wert &lt; Schwelle; scharf wieder bei Wert ≥ Schwelle + Hysterese. |

## `TimedChoiceScheduler.Cause`

Paket `de.swfdtf.narrative`. Grund einer Auflösung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PLAYER` | Spielerauswahl. |
| `TIMEOUT` | Timer abgelaufen, Fallback-Kante gewählt. |
| `INTERRUPTED` | Durch Interrupt abgebrochen. |

## `TimedChoiceScheduler.InterruptDecision`

Paket `de.swfdtf.narrative`. Entscheidung eines Interrupt-Hooks.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IGNORE` | Timer läuft unverändert weiter. |
| `SUSPEND_TIMER` | Timer ruht für die Dauer der Replik. |
| `CANCEL_CHOICE` | Auswahl wird abgebrochen (`Cause#INTERRUPTED`). |

## `BitStreamCodec.FieldKind`

Paket `de.swfdtf.net`. Feldarten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BOOL` | Ein Bit. |
| `UINT` | Vorzeichenlose Ganzzahl fester Breite. |
| `SINT` | Vorzeichenbehaftete Ganzzahl fester Breite (Zweierkomplement). |
| `VAR_UINT` | Vorzeichenlose Ganzzahl variabler Länge. |
| `VAR_SINT` | Vorzeichenbehaftete Ganzzahl variabler Länge (ZigZag). |
| `QUANTIZED_FLOAT` | Auf einen Bereich quantisierter Float. |
| `FLOAT32` | 32-Bit-Float (Rohbits). |

## `ChatService.Channel`

Paket `de.swfdtf.net`. Unterstützte Chat-Kanaltypen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOBBY` | Öffentlicher Raum- bzw. Lobby-Chat. |
| `TEAM` | Team-interner Chat. |
| `PRIVATE` | Direktnachricht zwischen zwei Spielern. |

## `ChatService.SendStatus`

Paket `de.swfdtf.net`. Ergebnisstatus eines Sendeversuchs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DELIVERED` | Nachricht wurde zugestellt. |
| `MUTED` | Absender ist derzeit stummgeschaltet. |
| `RATE_LIMITED_AND_MUTED` | Absender hat das Rate-Limit überschritten und wurde sofort stummgeschaltet. |
| `BLOCKED` | Empfänger hat den Absender blockiert (bei Privatnachrichten). |
| `NOT_IN_CHANNEL` | Absender ist kein Mitglied des angegebenen Lobby- oder Team-Kanals. |
| `EMPTY_MESSAGE` | Leere oder nur aus Leerzeichen bestehende Nachricht. |

## `CongestionController.Mode`

Paket `de.swfdtf.net`. Phase der Schätzung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STARTUP` | Exponentielles Hochfahren der Rate. |
| `DRAIN` | Abbau des in der Startphase aufgebauten Rückstaus. |
| `PROBE_BW` | Stationäre Phase mit periodischem Sondieren. |
| `PROBE_RTT` | Kurzes Entleeren der Leitung (4 Pakete in der Luft), um `minRtt` ohne Rückstau neu zu messen. |

## `ConnectionLifecycle.Reason`

Paket `de.swfdtf.net`. Grund eines Verbindungsendes; `code()` wird beim Trennen übertragen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Noch kein Ende. |
| `NORMAL` | Reguläres Trennen auf Wunsch einer Seite. |
| `TIMEOUT` | Keine Lebenszeichen innerhalb des Timeouts. |
| `CONNECT_TIMEOUT` | Verbindungsaufbau blieb unbeantwortet. |
| `KICKED` | Von der Gegenstelle ausgeschlossen. |
| `ERROR` | Protokoll- oder Anwendungsfehler. |
| `SHUTDOWN` | Gegenstelle fährt herunter. |

## `ConnectionLifecycle.State`

Paket `de.swfdtf.net`. Zustand der Verbindung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONNECTING` | Aufbau läuft (HELLO wird gesendet oder erwartet). |
| `CONNECTED` | Verbunden, Keepalives laufen. |
| `DISCONNECTING` | Lokales Trennen läuft, wartet auf die Bestätigung der Gegenstelle. |
| `DISCONNECTED` | Getrennt (siehe `ConnectionLifecycle#reason()`). |

## `HostMigrator.Phase`

Paket `de.swfdtf.net`. Lebenszyklus-Phase einer Host-Migration.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ACTIVE` | Aktiver Host liefert regelmäßig Heartbeats. |
| `ELECTING` | Ausfall erkannt, deterministische Wahl des neuen Hosts. |
| `TRANSFERRING` | Übertragung des letzten bestätigten Zustands an alle verbleibenden Peers. |
| `MIGRATED` | Neuer Host hat übernommen und die Session läuft weiter. |
| `FAILED` | Migration gescheitert (kein Kandidat oder Übertragung fehlgeschlagen). |

## `KagTransport.Channel`

Paket `de.swfdtf.net`. Übertragungskanäle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNRELIABLE` | Unzuverlässig, unsortiert, keine Wiederholung. |
| `RELIABLE_ORDERED` | Zuverlässig und in Sendereihenfolge ausgeliefert. |
| `RELIABLE_UNORDERED` | Zuverlässig, Auslieferung sofort bei Ankunft (genau einmal). |

## `LobbyService.Result`

Paket `de.swfdtf.net`. Ergebnis einer Operation.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OK` | Erfolgreich. |
| `ROOM_NOT_FOUND` | Raum existiert nicht. |
| `ROOM_FULL` | Raum ist voll. |
| `WRONG_PASSWORD` | Falsches oder fehlendes Passwort. |
| `ALREADY_IN_ROOM` | Der Client ist bereits in einem Raum. |
| `NOT_IN_ROOM` | Der Client ist in keinem Raum. |
| `LIMIT_REACHED` | Die Raumgrenze des Dienstes ist erreicht. |
| `INVALID` | Ungültige Parameter. |
| `NOT_HOST` | Nur der Host darf das. |

## `MessageFragmenter.SendState`

Paket `de.swfdtf.net`. Ausgang einer gesendeten Nachricht.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PENDING` | Noch nicht vollständig bestätigt. |
| `DELIVERED` | Vollständig bestätigt. |
| `FAILED` | Abgebrochen (Timeout ohne Fortschritt). |
| `UNKNOWN` | Unbekannte oder bereits vergessene Nachricht. |

## `NatPuncher.State`

Paket `de.swfdtf.net`. Zustand des Clients.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IDLE` | Noch nicht gestartet. |
| `DISCOVERING` | STUN-Anfrage läuft. |
| `REGISTERING` | Anmeldung beim Koordinator läuft. |
| `READY` | Angemeldet, bereit für Verbindungen. |
| `REQUESTING` | Verbindungsanfrage an den Koordinator gesendet. |
| `PUNCHING` | Hole-Punching läuft. |
| `CONNECTED` | Direkter Pfad steht. |
| `FAILED` | Gescheitert (siehe `NatPuncher#failure()`). |

## `NatTestbed.NatType`

Paket `de.swfdtf.net`. Verhalten eines NAT-Geräts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FULL_CONE` | Full Cone. |
| `RESTRICTED_CONE` | Address-Restricted Cone. |
| `PORT_RESTRICTED` | Port-Restricted Cone. |
| `SYMMETRIC` | Symmetrisch (Abbildung je Ziel). |

## `NetConditionSimulator.Direction`

Paket `de.swfdtf.net`. Richtung des Pfads.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `A_TO_B` | Von Endpunkt A nach Endpunkt B. |
| `B_TO_A` | Von Endpunkt B nach Endpunkt A. |

## `NetRpc.ArgKind`

Paket `de.swfdtf.net`. Typ eines Arguments.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BOOL` | Wahrheitswert. |
| `INT` | Ganzzahl mit Wertebereich. |
| `FLOAT` | Gleitkommazahl (32 Bit, endlich) mit Wertebereich. |
| `STRING` | UTF-8-Text mit Längengrenze in Bytes. |
| `BYTES` | Bytefolge mit Längengrenze. |

## `NetRpc.Reliability`

Paket `de.swfdtf.net`. Zuverlässigkeit der Übertragung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RELIABLE` | Zugestellt und in Reihenfolge. |
| `UNRELIABLE` | Darf verloren gehen. |

## `NetRpc.Side`

Paket `de.swfdtf.net`. Rolle eines Endpunkts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SERVER` | Autoritativer Server. |
| `CLIENT` | Client. |

## `NetRpc.Target`

Paket `de.swfdtf.net`. Welche Seite eine Methode ausführt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SERVER` | Der Client ruft, der Server führt aus. |
| `CLIENT` | Der Server ruft gezielt einen Client, dieser führt aus. |
| `MULTICAST` | Der Server ruft alle Clients, jeder führt aus. |

## `PartyService.Result`

Paket `de.swfdtf.net`. Ergebnisstatus einer Party-Operation.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OK` | Erfolgreich ausgeführt. |
| `NOT_FOUND` | Party existiert nicht. |
| `ALREADY_IN_PARTY` | Spieler befindet sich bereits in einer Party. |
| `NOT_LEADER` | Nur der Party-Leader darf diese Aktion ausführen. |
| `PARTY_FULL` | Maximale Gruppengröße erreicht. |
| `NOT_MEMBER` | Spieler ist kein Mitglied dieser Party. |
| `NOT_INVITED` | Keine gültige Einladung vorhanden. |
| `INVALID_ARGUMENT` | Ungültige Parameter. |
| `LOBBY_FAILED` | Gemeinsamer Lobby-Beitritt fehlgeschlagen (z. B. zu wenig freie Plätze). |

## `PresenceService.Status`

Paket `de.swfdtf.net`. Präsenzstatus eines Spielers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OFFLINE` | Nicht verbunden. |
| `ONLINE` | Online im Hauptmenü. |
| `AWAY` | Abwesend / inaktiv. |
| `IN_LOBBY` | Befindet sich in einer Multiplayer-Lobby. |
| `IN_GAME` | Befindet sich in einer laufenden Partie. |

## `ReconnectService.ReconnectStatus`

Paket `de.swfdtf.net`. Ergebnisstatus eines Wiederverbindungsversuchs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ACCEPTED` | Token gültig innerhalb des Fensters; `SyncBundle` bereitgestellt. |
| `INVALID_TOKEN` | Unbekannter Client oder ungültiges Sitzungs-Token. |
| `SESSION_EXPIRED` | Wiederverbindungsfenster abgelaufen. |
| `NO_SNAPSHOT` | Noch kein Vollsnapshot auf dem Server vorhanden. |

## `RelayTransport.Path`

Paket `de.swfdtf.net`. Aktueller Datenpfad.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PUNCHING` | Punching läuft, Nutzdaten gehen über den Relay. |
| `DIRECT` | Direkte Verbindung zur Gegenstelle. |
| `RELAYED` | Dauerhaft über den Relay. |

## `CldrPluralRules.Category`

Paket `de.swfdtf.parser`. CLDR-Pluralkategorien.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ZERO` | `zero`. |
| `ONE` | `one`. |
| `TWO` | `two`. |
| `FEW` | `few`. |
| `MANY` | `many`. |
| `OTHER` | `other`. |

## `CodexLinkTokenizer.LinkKind`

Paket `de.swfdtf.parser`. Art eines Links.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CODEX` | Codex-Eintrag (`[[codex:...]]`). |
| `EVENT` | Beweisstück/Ereignis (`[[ev:...]]`). |

## `DialogueBeatTokenizer.Kind`

Paket `de.swfdtf.parser`. Art eines Regie-Markers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BEAT` | Pause (`[beat Nms]`). |
| `OVERLAP` | Relative Überlappung/Verschiebung (`[overlap +Nms]`). |
| `BREATH` | Atempause (`[breath]`). |
| `CUT` | Harter Schnitt (`[cut]`). |

## `DialogueMarkupParser.Problem`

Paket `de.swfdtf.parser`. Art eines Problems.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNCLOSED_TAG` | Öffnendes Paar-Tag ohne schließendes Gegenstück. |
| `UNEXPECTED_CLOSE` | Schließendes Tag ohne passendes öffnendes Tag. |
| `UNTERMINATED_TAG` | Öffnende Klammer \{ ohne schließende \} . |
| `EMPTY_TAG` | Leeres Tag \{\} . |
| `INVALID_TAG` | Inhalt der Klammern ist kein gültiges Tag. |
| `UNTERMINATED_INTERPOLATION` | Öffnende Klammer \[ ohne schließende \] . |

## `GameClass.Kind`

Paket `de.swfdtf.parser`. Art eines Ereignisses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FRAME` | `@EveryFrame`. |
| `LABEL` | `@OnLabel`. |
| `CLICK` | `@OnClick`. |
| `ZONE` | `@OnZone`. |
| `SAVE` | `@OnSave`. |
| `LOAD` | `@OnLoad`. |
| `DRAW` | `@Draw`. |

## `IcuMessageCompiler.ArgType`

Paket `de.swfdtf.parser`. Abgeleiteter Argumenttyp.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ANY` | Beliebiger Wert (über `String#valueOf(Object)`). |
| `NUMBER` | Zahl (`plural`, `selectordinal`, `number`). |
| `DATE` | Datum/Zeit (`date`, `time`). |
| `SELECT` | Auswahlschlüssel (`select`). |
| `LIST` | Aufzählung (`list`). |

## `IcuMessageExtractor.Kind`

Paket `de.swfdtf.parser`. Art eines ICU-Auswahlarguments.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PLURAL` | Kardinalplural. |
| `SELECTORDINAL` | Ordinalplural. |
| `SELECT` | Schlüsselauswahl. |

## `LanguageEdition`

Paket `de.swfdtf.parser`. Sprachversions-Editionen einer `.vjava`-Datei (`#5335`). Eine Datei erklärt ihre Edition in einer Kommentarzeile im Dateikopf (vor dem ersten Befehl), etwa `// vJava-Edition: 1.1`. Fehlt die Angabe, gilt `CURRENT`. Edition `1.1` ist der heutige Sprachstand: ihre Schlüsselwörter sind die bestehenden, daher wird eine so gekennzeichnete Datei unverändert geparst. Weitere Editionen und Migrationshilfen sind in der Spezifikation noch nicht festgelegt; unbekannte Editionen werden mit einem Parsefehler abgelehnt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `V1_1` | vJava 1.1: heutiger Sprachstand mit den bestehenden Schlüsselwörtern. |

## `LayoutResolver.Kind`

Paket `de.swfdtf.parser`. Art eines Layout-Tokens.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LINE` | Inhaltszeile. |
| `INDENT` | Virtueller Blockbeginn. |
| `DEDENT` | Virtuelles Blockende. |

## `ModalLexer.Kind`

Paket `de.swfdtf.parser`. Tokenart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WHITESPACE` | Leerzeichen und Tabulatoren. |
| `NEWLINE` | Zeilenumbruch (CODE). |
| `COMMENT` | Zeilenkommentar `#` oder `//`. |
| `WORD` | Bezeichner oder Schlüsselwort. |
| `NUMBER` | Zahl. |
| `OPERATOR` | Operator oder Interpunktion. |
| `STRING_OPEN` | Öffnendes Anführungszeichen. |
| `STRING_TEXT` | Text im String. |
| `STRING_ESCAPE` | Escape-Sequenz ( \n , \[\[ , \{\{ ). |
| `STRING_CLOSE` | Schließendes Anführungszeichen. |
| `INTERPOLATION_OPEN` | `[` der Interpolation. |
| `INTERPOLATION_CLOSE` | `]` der Interpolation. |
| `MARKUP_OPEN` | \{ des Tags. |
| `MARKUP_NAME` | Tag-Name ohne führenden Schrägstrich. |
| `MARKUP_VALUE` | Argumenttext eines Tags. |
| `MARKUP_CLOSE` | \} des Tags. |
| `JAVA_OPEN` | @-&gt;\{ . |
| `JAVA_TEXT` | Java-Quelltext. |
| `JAVA_CLOSE` | \}&lt;&lt; . |
| `GLSL_OPEN` | Öffnendes Anführungszeichen (bzw. Textblock) eines GLSL-Strings. |
| `GLSL_TEXT` | GLSL-Quelltext. |
| `GLSL_CLOSE` | Schließendes Anführungszeichen (bzw. Textblock) eines GLSL-Strings. |

## `ModalLexer.Mode`

Paket `de.swfdtf.parser`. Lexer-Modus, in dem ein Token entstanden ist.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CODE` | vJava-Code. |
| `STRING` | Text eines Strings. |
| `INTERPOLATION` | Ausdruck in `[ … ]` innerhalb eines Strings. |
| `MARKUP` | Inline-Tag `{ … }` innerhalb eines Strings. |
| `JAVA` | Eingebetteter Java-Block. |
| `GLSL` | In Java eingebetteter GLSL-Text. |

## `NarrativeSymbolResolver.RefKind`

Paket `de.swfdtf.parser`. Art einer narrativen Referenz.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JUMP` | Sprung auf ein Label. |
| `CALL` | Unterprogrammaufruf eines Labels. |
| `FLAG` | Story-Flag bzw. -Variable. |
| `CODEX` | Codex-Eintrag (`codex://`). |
| `EVIDENCE` | Beweisstück (`evidence://`). |

## `PrattExpressionParser.Assoc`

Paket `de.swfdtf.parser`. Assoziativität eines Infix-Operators.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | `(a op b) op c`. |
| `RIGHT` | `a op (b op c)`. |

## `RecoveryStrategy.Kind`

Paket `de.swfdtf.parser`. Ursache einer Diagnose.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MISSING_CLOSING_DELIMITER` | Eine geöffnete Klammer wurde nicht geschlossen. |
| `UNEXPECTED_CLOSING_DELIMITER` | Eine schließende Klammer hat keine passende Öffnung. |
| `MISSING_COLON` | Hinter einem Blockkopf fehlt der Doppelpunkt. |
| `UNTERMINATED_STRING` | Ein String ist nicht geschlossen. |
| `UNTERMINATED_JAVA_BLOCK` | Ein Java-Block `@->{ … }<<` ist nicht geschlossen. |
| `INVALID_CHARACTER` | Ein Zeichen gehört nicht zur Sprache. |

## `ScriptDebugger.BreakKind`

Paket `de.swfdtf.parser`. Grund eines Halts, der nicht von einem normalen Breakpoint stammt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DATA_WATCH` | Schreibzugriff oder Löschung eines beobachteten State-Keys. |
| `SCRIPT_ERROR` | Die Anweisung würde eine Skriptausnahme auslösen. |
| `MISSING_ASSET` | Die Anweisung würde auf ein fehlendes Asset zurückfallen. |

## `ScriptDebugger.DebugMode`

Paket `de.swfdtf.parser`. Debugger execution state.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RUNNING` | Free execution until breakpoint hit or prompt pause. |
| `PAUSED` | Suspended at an instruction or breakpoint. |

## `ScriptRuntime.Status`

Paket `de.swfdtf.parser`. Execution states of the `ScriptRuntime` state machine.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `READY` | Runtime initialized or ready to advance to the next statement. |
| `WAITING_DIALOGUE` | Paused on a dialogue line awaiting `advance()`. |
| `WAITING_MENU` | Paused on a choice menu awaiting `choose(int)` or timeout. |
| `WAITING_INPUT` | Paused on a text input prompt awaiting `submitInput(String)`. |
| `PAUSING` | Paused on a timed or click-skipped `pause` statement. |
| `ENDED` | Script execution reached top-level `return` or end of entry label. |
| `EXPLORING` | Waiting while the player walks the 3D stage (`explore3d`). |

## `VJavaAdtValue.Kind`

Paket `de.swfdtf.parser`. Art des Werts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RECORD` | Unveränderlicher Value-Record. |
| `STRUCT` | Veränderlicher Struct. |
| `ENUM_VARIANT` | Enum-Variante. |

## `VJavaAudioGraphAnalyzer.Code`

Paket `de.swfdtf.parser`. Stabile Fehlercodes der Audio-Graph-Analyse.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AUDIO_GRAPH_CYCLE` | Zyklus in den `dsp_bus`-Verbindungen. |
| `STEM_DURATION_MISMATCH` | Stems desselben Zustands haben unterschiedliche Längen. |
| `UNREACHABLE_MUSIC_STATE` | Zustand ist vom Startzustand aus über keine Transition erreichbar. |
| `MISSING_STEM_FILE` | Referenzierte Stem- oder Stinger-Datei existiert nicht. |
| `STEM_SAMPLE_RATE_MISMATCH` | Stems eines `music_graph` haben unterschiedliche Abtastraten. |

## `VJavaCapabilityChecker.Capability`

Paket `de.swfdtf.parser`. Deklarierbare Berechtigungen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `StateAccess` | Lesen und Schreiben von `state`. |
| `PersistentAccess` | Persistente Daten. |
| `EngineAccess` | Engine-Fassade. |
| `SceneAccess` | Bühne: `scene`-Fassade sowie `scene`/`show`/`hide`. |
| `AudioAccess` | Wiedergabe: `play`/`queue`/`stop`/`voice`. |

## `VJavaCoreAst.RecordKind`

Paket `de.swfdtf.parser`. Art eines Produkttyps.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RECORD` | Unveränderlicher Value-Record (`record`). |
| `STRUCT` | Veränderlicher Struct (`struct`). |

## `VJavaCoreAst.SelectKind`

Paket `de.swfdtf.parser`. Art eines `select`-Zweigs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RECV` | `recv(ch) [as v]:`. |
| `SEND` | `send(ch, wert):`. |

## `VJavaCoreAst.Variance`

Paket `de.swfdtf.parser`. Varianzannotation eines Typparameters (`+T`, `-T`); wird erfasst, aber nicht erzwungen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INVARIANT` | Keine Annotation. |
| `COVARIANT` | `+T`. |
| `CONTRAVARIANT` | `-T`. |

## `VJavaDiagnostic.Code`

Paket `de.swfdtf.parser`. Diagnosecodes der vJava-Kernsprache.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TYPE_MISMATCH` | Zwei Typen lassen sich nicht vereinheitlichen. |
| `UNKNOWN_SYMBOL` | Unbekannter Bezeichner. |
| `UNKNOWN_TYPE` | Unbekannter Typname. |
| `UNKNOWN_FIELD` | Unbekanntes Feld eines Records/Structs. |
| `AMBIGUOUS_FIELD` | Feldzugriff auf einen nicht eindeutig bestimmbaren Typ. |
| `ARITY_MISMATCH` | Falsche Anzahl an Argumenten oder Typargumenten. |
| `INFINITE_TYPE` | Rekursiver (unendlicher) Typ, Occurs-Check verletzt. |
| `IMMUTABLE_ASSIGNMENT` | Zuweisung an unveränderliche Variable oder Record-Feld. |
| `NON_EXHAUSTIVE_MATCH` | `match` über einen `sealed`-Typ deckt nicht alle Varianten ab. |
| `AWAIT_OUTSIDE_ASYNC` | `await` außerhalb einer `async def`. |
| `AWAIT_POSITION` | `await` an einer nicht unterstützten Position (nur auf Statement-Ebene erlaubt). |
| `DUPLICATE_SYMBOL` | Doppelt deklariertes Symbol. |
| `CYCLIC_MODULE_IMPORT` | Zirkuläre Modulabhängigkeit. |
| `UNKNOWN_MODULE` | Importiertes Modul existiert nicht. |
| `DUPLICATE_MODULE` | Zwei Einheiten deklarieren denselben Modulnamen. |
| `SYMBOL_NOT_EXPORTED` | Zugriff auf ein nicht exportiertes Symbol eines anderen Moduls. |
| `UNSUPPORTED_BYTECODE` | Funktion kann nicht in Bytecode übersetzt werden. |
| `UNSATISFIED_TYPE_BOUND` | Typargument erfüllt eine Trait-Schranke nicht (Meldung nennt die fehlende Trait-Signatur). |
| `NULLABLE_DEREF` | Zugriff auf einen optionalen Typ `T?` ohne Null-Prüfung. |
| `INVALID_TAILREC` | `@tailrec`-Funktion enthält einen rekursiven Aufruf, der nicht in Endposition steht. |
| `MISSING_TRAIT_METHOD` | `impl`-Block lässt eine Pflichtmethode des Traits ohne Default-Implementierung aus. |
| `INVALID_TYPE_DECLARATION` | Unzulässige Verwendung von Typ-Aliasen, Union-Typen oder Newtypes. |
| `INVALID_TRY_OPERATOR` | `?` in einer Funktion ohne `Result`/`Option`-Rückgabe (`#1057`). |
| `UNREACHABLE_MATCH_ARM` | `match`-Zweig, den frühere Zweige vollständig abdecken (`#1063`). |
| `AMBIGUOUS_METHOD` | Methodenname für einen Typ mehrfach durch `extend`/`impl` definiert (`#1055`). |
| `MIXED_INDENTATION` | Tabs und Leerzeichen in der Einrückung gemischt (`#5332`). |
| `INCONSISTENT_DEDENT` | Ausrückung passt zu keinem offenen Block (`#5332`). |
| `IMPURE_IN_PURE_FN` | `@pure`-Funktion schreibt globalen Zustand (`#1070`). |
| `ORPHAN_IMPL_FORBIDDEN` | `impl` eines fremden Traits für einen fremden Typ (`#1112`). |
| `UNDECLARED_EFFECT` | Aufruf mit einem Effekt, den der Aufrufer nicht deklariert (`#1113`). |
| `REFINEMENT_OUT_OF_RANGE` | Konstante verletzt einen Refinement-Typ (`#1114`). |
| `DEPRECATED_SYMBOL` | Aufruf einer mit `@deprecated` markierten Funktion (`#1069`). |
| `HIGH_COGNITIVE_COMPLEXITY` | Kognitive Komplexität einer Funktion überschreitet den Schwellwert (`#1167`). |

## `VJavaDiagnostic.Severity`

Paket `de.swfdtf.parser`. Schweregrad einer Diagnose.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ERROR` | Fehler: Übersetzung schlägt fehl. |
| `WARNING` | Warnung: Übersetzung läuft weiter. |

## `VJavaInputAst.ActionValueType`

Paket `de.swfdtf.parser`. Statischer Werttyp einer deklarierten Input-Aktion.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DIGITAL` | Binärer Tastendruck oder gerichtete Halbachse (`key:`, `pad:`, `mouse:`, `axis+:`). |
| `ANALOG` | Kontinuierliche Achse (`axis:`). |

## `VJavaInputDslParser.DiagnosticSeverity`

Paket `de.swfdtf.parser`. Schweregrad einer Input-DSL-Diagnose.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ERROR` | Kompilierung oder Validierung blockierender Fehler. |
| `WARNING` | Nicht-fataler Hinweis (z. B. Doppelbelegung einer Taste). |

## `VJavaLexer.TokenType`

Paket `de.swfdtf.parser`. Token categories emitted by `VJavaLexer`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INDENT` | Increases indentation block depth. |
| `DEDENT` | Decreases indentation block depth back to a prior stack level. |
| `LINE` | Single logical Visual Novel script line (with trailing comments stripped). |
| `JAVA_BLOCK` | Native Java block delimited by `@->{ ... }<<`. |
| `EOF` | Synthetic end-of-file marker. |

## `VJavaModuleSystem.SymbolKind`

Paket `de.swfdtf.parser`. Art eines Modulsymbols.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FUNCTION` | Funktion (`def`/`async def`). |
| `VALUE` | Modulkonstante oder -variable (`let`/`var`). |
| `CONSTRUCTOR` | Record-/Struct-Konstruktor. |
| `VARIANT` | Enum-Variante. |
| `TYPE` | Typname (Record, Struct, Enum). |

## `VJavaSsaIr.TerminatorKind`

Paket `de.swfdtf.parser`. Art des Blockabschlusses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JUMP` | Unbedingter Sprung. |
| `BRANCH` | Bedingte Verzweigung. |
| `RETURN` | Rückkehr. |

## `VJavaSsaIr.ValueKind`

Paket `de.swfdtf.parser`. Art eines SSA-Werts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONST` | Konstante. |
| `PARAM` | Funktionsparameter. |
| `BINARY` | Arithmetik (`+ - * / %`). |
| `COMPARE` | Vergleich (Ergebnis `BOOL`). |
| `NEGATE` | Arithmetische Negation. |
| `NOT` | Logische Negation. |
| `BUILTIN` | Eingebaute Konvertierung/Funktion (`toFloat`, `toInt`, `sqrt`). |
| `CALL` | Aufruf einer anderen Funktion des Moduls. |
| `PHI` | Phi-Knoten. |

## `VJavaSsaIr.ValueType`

Paket `de.swfdtf.parser`. JVM-nahe Werttypen der IR.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INT` | vJava `Int` → JVM `long`. |
| `FLOAT` | vJava `Float` → JVM `double`. |
| `BOOL` | vJava `Bool` → JVM `boolean` (int 0/1). |
| `VOID` | vJava `Unit` → JVM `void`. |

## `VJavaSyntaxKind`

Paket `de.swfdtf.parser`. Token- und CST-Knotenarten der vJava-Grammatik (`#5226`). GENERIERT aus vjava.ungram durch VJavaGrammarCodegen — nicht von Hand bearbeiten (./gradlew generateVJavaGrammar).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WHITESPACE` | Trivia-Token `whitespace`. |
| `NEWLINE` | Trivia-Token `newline`. |
| `COMMENT` | Trivia-Token `comment`. |
| `IDENT` | Literal-Token `ident`. |
| `INT_NUMBER` | Literal-Token `int_number`. |
| `FLOAT_NUMBER` | Literal-Token `float_number`. |
| `STRING` | Literal-Token `string`. |
| `JAVA_BLOCK` | Literal-Token `java_block`. |
| `ERROR_TOKEN` | Fehler-Token `error_token` (unbekanntes Zeichen, offener String/Java-Block). |
| `MODULE_KW` | Schlüsselwort `module`. |
| `IMPORT_KW` | Schlüsselwort `import`. |
| `AS_KW` | Schlüsselwort `as`. |
| `FROM_KW` | Schlüsselwort `from`. |
| `EXPORT_KW` | Schlüsselwort `export`. |
| `PUB_KW` | Schlüsselwort `pub`. |
| `ASYNC_KW` | Schlüsselwort `async`. |
| `DEF_KW` | Schlüsselwort `def`. |
| `RECORD_KW` | Schlüsselwort `record`. |
| `STRUCT_KW` | Schlüsselwort `struct`. |
| `SEALED_KW` | Schlüsselwort `sealed`. |
| `ENUM_KW` | Schlüsselwort `enum`. |
| `LET_KW` | Schlüsselwort `let`. |
| `VAR_KW` | Schlüsselwort `var`. |
| `DEFINE_KW` | Schlüsselwort `define`. |
| `DEFAULT_KW` | Schlüsselwort `default`. |
| `LABEL_KW` | Schlüsselwort `label`. |
| `MENU_KW` | Schlüsselwort `menu`. |
| `IF_KW` | Schlüsselwort `if`. |
| `ELIF_KW` | Schlüsselwort `elif`. |
| `ELSE_KW` | Schlüsselwort `else`. |
| `WHILE_KW` | Schlüsselwort `while`. |
| `JUMP_KW` | Schlüsselwort `jump`. |
| `CALL_KW` | Schlüsselwort `call`. |
| `RETURN_KW` | Schlüsselwort `return`. |
| `THEN_KW` | Schlüsselwort `then`. |
| `TRUE_KW` | Schlüsselwort `true`. |
| `FALSE_KW` | Schlüsselwort `false`. |
| `NOT_KW` | Schlüsselwort `not`. |
| `AWAIT_KW` | Schlüsselwort `await`. |
| `MATCH_KW` | Schlüsselwort `match`. |
| `DOT` | Interpunktion . . |
| `COMMA` | Interpunktion , . |
| `AT` | Interpunktion &#64; . |
| `L_CURLY` | Interpunktion &#123; . |
| `R_CURLY` | Interpunktion &#125; . |
| `EQ` | Interpunktion = . |
| `COLON` | Interpunktion : . |
| `L_BRACK` | Interpunktion \[ . |
| `R_BRACK` | Interpunktion \] . |
| `L_PAREN` | Interpunktion ( . |
| `R_PAREN` | Interpunktion ) . |
| `THIN_ARROW` | Interpunktion -&gt; . |
| `DOLLAR` | Interpunktion $ . |
| `COLON2` | Interpunktion :: . |
| `FAT_ARROW` | Interpunktion =&gt; . |
| `PIPE2` | Interpunktion \|\| . |
| `AMP2` | Interpunktion &amp;&amp; . |
| `EQ2` | Interpunktion == . |
| `NEQ` | Interpunktion != . |
| `LT` | Interpunktion &lt; . |
| `LTEQ` | Interpunktion &lt;= . |
| `GT` | Interpunktion &gt; . |
| `GTEQ` | Interpunktion &gt;= . |
| `PLUS` | Interpunktion + . |
| `MINUS` | Interpunktion - . |
| `STAR` | Interpunktion \* . |
| `SLASH` | Interpunktion / . |
| `PERCENT` | Interpunktion % . |
| `BANG` | Interpunktion ! . |
| `SEMICOLON` | Interpunktion ; . |
| `QUESTION` | Interpunktion ? . |
| `PIPE` | Interpunktion \| . |
| `AMP` | Interpunktion &amp; . |
| `CARET` | Interpunktion ^ . |
| `TILDE` | Interpunktion ~ . |
| `SOURCE_FILE` | CST-Knoten `SourceFile`: Item\* . |
| `BLOCK` | CST-Knoten `Block`: Item\* . |
| `NAME` | CST-Knoten `Name`: 'ident' \| Keyword . |
| `PATH` | CST-Knoten `Path`: Name ('.' Name)\* . |
| `MODULE_DECL` | CST-Knoten `ModuleDecl`: 'module' Path . |
| `IMPORT_DECL` | CST-Knoten `ImportDecl`: 'import' Path ('as' alias:Name)? . |
| `FROM_IMPORT_DECL` | CST-Knoten `FromImportDecl`: 'from' Path 'import' ImportItem (',' ImportItem)\* . |
| `IMPORT_ITEM` | CST-Knoten `ImportItem`: Name ('as' alias:Name)? . |
| `EXPORT_DECL` | CST-Knoten `ExportDecl`: 'export' Name (',' Name)\* . |
| `JAVA_IMPORT_DECL` | CST-Knoten `JavaImportDecl`: '&#64;' 'ident' 'import' '&#123;' (Path (',' Path)\*)? '&#125;' . |
| `FN_DECL` | CST-Knoten `FnDecl`: ('pub' \| 'export')? 'async'? 'def' Name TypeParamList? ParamList RetType? ('=' Expr)? (':' Block?)? . |
| `RECORD_DECL` | CST-Knoten `RecordDecl`: ('pub' \| 'export')? ('record' \| 'struct') Name TypeParamList? ParamList . |
| `ENUM_DECL` | CST-Knoten `EnumDecl`: ('pub' \| 'export')? 'sealed'? 'enum' Name TypeParamList? ':' Block? . |
| `ENUM_VARIANT` | CST-Knoten `EnumVariant`: Name ParamList? . |
| `TYPE_PARAM_LIST` | CST-Knoten `TypeParamList`: '\[' Name (',' Name)\* '\]' . |
| `PARAM_LIST` | CST-Knoten `ParamList`: '(' (Param (',' Param)\*)? ')' . |
| `PARAM` | CST-Knoten `Param`: Name TypeAnnotation? ('=' defaultValue:Expr)? . |
| `TYPE_ANNOTATION` | CST-Knoten `TypeAnnotation`: ':' TypeRef . |
| `RET_TYPE` | CST-Knoten `RetType`: '-&gt;' TypeRef . |
| `PATH_TYPE` | CST-Knoten `PathType`: Path TypeArgList? . |
| `TYPE_ARG_LIST` | CST-Knoten `TypeArgList`: '\[' TypeRef (',' TypeRef)\* '\]' . |
| `FN_TYPE` | CST-Knoten `FnType`: '(' (TypeRef (',' TypeRef)\*)? ')' '-&gt;' TypeRef . |
| `LET_STMT` | CST-Knoten `LetStmt`: ('pub' \| 'export')? ('let' \| 'var') Name TypeAnnotation? '=' Expr (':' Block?)? . |
| `ASSIGN_STMT` | CST-Knoten `AssignStmt`: '$'? target:Expr '=' value:Expr (':' Block?)? . |
| `DEFINE_DECL` | CST-Knoten `DefineDecl`: ('define' \| 'default') Path '=' Expr . |
| `LABEL_DECL` | CST-Knoten `LabelDecl`: 'label' Name ParamList? ':' Block? . |
| `MENU_STMT` | CST-Knoten `MenuStmt`: 'menu' (Name \| 'string')? ':' Block? . |
| `IF_STMT` | CST-Knoten `IfStmt`: 'if' Expr ':' Block? ElifClause\* ElseClause? . |
| `ELIF_CLAUSE` | CST-Knoten `ElifClause`: 'elif' Expr ':' Block? . |
| `ELSE_CLAUSE` | CST-Knoten `ElseClause`: 'else' ':' Block? . |
| `WHILE_STMT` | CST-Knoten `WhileStmt`: 'while' Expr ':' Block? . |
| `JUMP_STMT` | CST-Knoten `JumpStmt`: 'jump' Name . |
| `CALL_STMT` | CST-Knoten `CallStmt`: 'call' Name ArgList? . |
| `RETURN_STMT` | CST-Knoten `ReturnStmt`: 'return' Expr? (':' Block?)? . |
| `SAY_STMT` | CST-Knoten `SayStmt`: speaker:Name? 'string' Expr\* MenuCondition? ChoiceAction? (':' Block?)? . |
| `CHOICE_ACTION` | CST-Knoten `ChoiceAction`: '-&gt;' Item . |
| `MENU_CONDITION` | CST-Knoten `MenuCondition`: 'if' Expr . |
| `JAVA_BLOCK_STMT` | CST-Knoten `JavaBlockStmt`: JavaDescription? 'java\_block'? . |
| `JAVA_DESCRIPTION` | CST-Knoten `JavaDescription`: '::' 'ident'\* . |
| `MATCH_ARM` | CST-Knoten `MatchArm`: pattern:Expr '=&gt;' body:Expr . |
| `COMMAND_STMT` | CST-Knoten `CommandStmt`: '$'? (Expr \| Keyword) (Expr \| Keyword \| '=')\* (':' Block?)? . |
| `KEYWORD` | CST-Knoten `Keyword`: 'module' \| 'import' \| 'from' \| 'export' \| 'pub' \| 'async' \| 'def' \| 'record' \| 'struct' \| 'enum' \| 'sealed' \| 'let' \| 'var' \| 'define' \| 'default' \| 'label' \| 'menu' \| 'elif' \| 'else' \| 'while' \| 'jump' \| 'call' \| 'return' \| 'then' \| 'as' . |
| `LITERAL` | CST-Knoten `Literal`: 'int\_number' \| 'float\_number' \| 'string' \| 'true' \| 'false' . |
| `NAME_REF` | CST-Knoten `NameRef`: 'ident' . |
| `PAREN_EXPR` | CST-Knoten `ParenExpr`: '(' (Expr TypeAnnotation? (',' Expr TypeAnnotation?)\*)? ')' . |
| `LIST_EXPR` | CST-Knoten `ListExpr`: '\[' (Expr (',' Expr)\*)? '\]' . |
| `CALL_EXPR` | CST-Knoten `CallExpr`: Expr ArgList . |
| `ARG_LIST` | CST-Knoten `ArgList`: '(' (Arg (',' Arg)\*)? ')' . |
| `ARG` | CST-Knoten `Arg`: (Name '=')? Expr . |
| `FIELD_EXPR` | CST-Knoten `FieldExpr`: Expr '.' Name . |
| `INDEX_EXPR` | CST-Knoten `IndexExpr`: base:Expr '\[' index:Expr '\]' . |
| `BIN_EXPR` | CST-Knoten `BinExpr`: lhs:Expr op:('\|\|' \| '&amp;&amp;' \| '==' \| '!=' \| '&lt;' \| '&lt;=' \| '&gt;' \| '&gt;=' \| '+' \| '-' \| '\*' \| '/' \| '%') rhs:Expr . |
| `PREFIX_EXPR` | CST-Knoten `PrefixExpr`: op:('-' \| '!' \| 'not' \| 'await') Expr . |
| `IF_EXPR` | CST-Knoten `IfExpr`: 'if' cond:Expr 'then' then:Expr 'else' otherwise:Expr . |
| `MATCH_EXPR` | CST-Knoten `MatchExpr`: 'match' Expr . |
| `LAMBDA_EXPR` | CST-Knoten `LambdaExpr`: params:Expr '=&gt;' body:Expr . |
| `ERROR` | Fehlerknoten: unerwartete Token bzw. (ohne Kinder) ein fehlendes Element. |

## `VJavaSyntaxKind.Category`

Paket `de.swfdtf.parser`. Grobe Klasse einer Art.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TRIVIA` | Leerraum, Zeilenumbruch, Kommentar. |
| `LITERAL` | Token mit variablem Text (Bezeichner, Zahl, String, Java-Block). |
| `ERROR` | Fehler-Token des Lexers. |
| `KEYWORD` | Schlüsselwort. |
| `PUNCT` | Interpunktion/Operator. |
| `NODE` | CST-Knoten. |

## `VJavaType.Constraint`

Paket `de.swfdtf.parser`. Operator-Einschränkung einer Typvariablen (leichtgewichtige Typklassen).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Keine Einschränkung. |
| `ORDERED` | Vergleichbar mit `< <= > >=`: Int, Float, String. |
| `ADDABLE` | Addierbar mit `+`: Int, Float, String. |
| `NUMERIC` | Numerisch (`- * / %`): Int, Float. |

## `YarnLexer.Kind`

Paket `de.swfdtf.parser`. Art eines Tokens.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HEADER` | Node-Kopfzeile; `text` = Schlüssel, `arg` = Wert. |
| `BODY_START` | Trenner `---` zwischen Kopf und Rumpf. |
| `NODE_END` | Trenner `===` am Node-Ende. |
| `TEXT` | Dialog- oder Textzeile. |
| `OPTION` | Shortcut-Option `-> Text`; `arg` = optionale Inline-Bedingung. |
| `COMMAND` | Befehl `<<…>>`; `text` = Inhalt ohne Klammern. |

## `Body2D.ShapeType`

Paket `de.swfdtf.physics`. Form eines 2D-Körpers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CIRCLE` | Kreis um den Ursprung. |
| `BOX` | Achsenparalleler Quader im Körperraum (rotiert mit `angle`). |

## `CcdMode`

Paket `de.swfdtf.physics`. Modus der kontinuierlichen Kollisionserkennung eines `RigidBody` (`#3634`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Keine kontinuierliche Erkennung (diskrete Schritte). |
| `SWEPT` | Swept-Test mit Conservative Advancement: Die Positionsintegration wird auf den Time of Impact begrenzt. |

## `CombineMode`

Paket `de.swfdtf.physics`. Regel, nach der zwei Material-Werte (Reibung bzw. Restitution) zu einem Kontaktwert verschmolzen werden (`#3651`). Haben beide Materialien unterschiedliche Modi, gewinnt der Modus mit der höheren `priority()` (`AVERAGE` &lt; `MIN` &lt; `MULTIPLY` &lt; `MAX`), wie bei gängigen Physik-Engines.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AVERAGE` | Arithmetisches Mittel `(a + b) / 2`. |
| `MIN` | Kleinerer Wert. |
| `MULTIPLY` | Produkt `a · b`. |
| `MAX` | Größerer Wert. |

## `SolverMode`

Paket `de.swfdtf.physics`. Wählbarer Löser-Modus einer `PhysicsWorld` (`#3642`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SEQUENTIAL_IMPULSE` | Sequential Impulses / PGS mit persistenten Manifolds (Standard). |
| `XPBD` | Extended Position-Based Dynamics: Substepping, positionsbasierte Kontakte und Kugelgelenke mit physikalisch skalierter Nachgiebigkeit `alpha / h²`, Geschwindigkeiten aus Positionsdifferenzen. Sehr stabil bei hohen Massenverhältnissen und langen Ketten. Scharnier- und Schubgelenke werden positionsbasiert (hart) projiziert, Motoren und Geschwindigkeits-Limits dieser Gelenke entfallen. |

## `AudioSessionPolicy.Category`

Paket `de.swfdtf.platform`. Audiositzungs-Kategorie von `AVAudioSession`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AMBIENT` | Respektiert den Stummschalter; mischt sich mit fremder Audioausgabe. |
| `PLAYBACK` | Ignoriert den Stummschalter; für Spielmusik mit eigener Audioausgabe. |

## `CertificationEvent`

Paket `de.swfdtf.platform`. Pflichtereignisse für Plattformzertifizierungen (`#5493`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `USER_SWITCH` | Der angemeldete Nutzer wurde gewechselt. |
| `STORAGE_NOTICE` | Das System meldet, dass Speicherplatz knapp ist oder ein Speichersymbol angezeigt wird. |
| `NETWORK_LOSS` | Die Netzwerkverbindung ist verloren gegangen. |
| `SYSTEM_MENU_PAUSE` | Das Systemmenü hat die Anwendung pausiert. |

## `CloudSaveProvider.Choice`

Paket `de.swfdtf.platform`. Auswahl im Konfliktdialog.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOCAL` | Lokalen Stand behalten. |
| `CLOUD` | Cloud-Stand übernehmen. |

## `CloudSaveProvider.Outcome`

Paket `de.swfdtf.platform`. Ergebnis eines Abgleichs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNCHANGED` | Beide Seiten sind identisch oder unverändert. |
| `UPLOADED` | Der lokale Stand wurde in die Cloud geschrieben. |
| `DOWNLOADED` | Der Cloud-Stand wurde übernommen. |
| `CONFLICT_RESOLVED_LOCAL` | Nach einem Konflikt wurde der lokale Stand gewählt. |
| `CONFLICT_RESOLVED_CLOUD` | Nach einem Konflikt wurde der Cloud-Stand gewählt. |

## `DialogSpeechAnnouncement.Api`

Paket `de.swfdtf.platform`. Native Barrierefreiheits-API, die die Ansage empfängt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VOICEOVER` | macOS VoiceOver über NSAccessibility. |
| `NVDA` | Windows-Screenreader NVDA über UI Automation. |

## `DisplayModeController.Mode`

Paket `de.swfdtf.platform`. Aktiver Anzeigemodus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WINDOWED` | Fenster mit Rahmen. |
| `BORDERLESS` | Rahmenloses Fenster in Monitorgröße. |
| `EXCLUSIVE` | Exklusives Vollbild mit eigenem Videomodus. |

## `DrivingState`

Paket `de.swfdtf.platform`. Fahrzustand eines Fahrzeugs (`#5605`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PARKED` | Fahrzeug steht im Parkzustand. |
| `DRIVING` | Fahrzeug fährt (oder ist fahrbereit). |
| `UNKNOWN` | Zustand unbekannt; wird wie Fahrt behandelt. |

## `EInkPanelSimulator.Waveform`

Paket `de.swfdtf.platform`. Ansteuerung eines Bereichs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FAST` | Schnell, ohne Löschen; hinterlässt Geisterbilder. |
| `CLEARING` | Mit Löschphase; ohne Rückstände. |

## `EmergencySaveHook.Outcome`

Paket `de.swfdtf.platform`. Ausgang einer Notsicherung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SAVED` | Neuer Stand liegt vollständig und atomar auf dem Ziel. |
| `OVERRUN` | Zeitbudget überschritten; der vorherige Stand blieb unverändert. |
| `FAILED` | Kodierung oder Schreiben fehlgeschlagen; der vorherige Stand blieb unverändert. |

## `FileDialogs.Sandbox`

Paket `de.swfdtf.platform`. Art der Sandbox des Prozesses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Keine Sandbox. |
| `FLATPAK` | Flatpak. |
| `SNAP` | Snap. |

## `FoldPostureListener.Orientation`

Paket `de.swfdtf.platform`. Ausrichtung des Scharniers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HORIZONTAL` | Waagerechtes Scharnier (Tabletop). |
| `VERTICAL` | Senkrechtes Scharnier (Buch). |

## `FoldPostureListener.Posture`

Paket `de.swfdtf.platform`. Haltung des Geräts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLAT` | Flach oder nicht gefaltet. |
| `TABLETOP` | Halb geöffnet, waagerechtes Scharnier. |
| `BOOK` | Halb geöffnet, senkrechtes Scharnier. |

## `GazeProvider.Kind`

Paket `de.swfdtf.platform`. Art der Quelle; die Reihenfolge der Konstanten ist die Auswahlpriorität (genauester Tracker zuerst).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TOBII_STREAM_ENGINE` | Tobii Stream Engine (dedizierter Infrarot-Tracker). |
| `OPENXR_EYE_GAZE` | OpenXR-Erweiterung `XR_EXT_eye_gaze_interaction` (Headset). |
| `WEBCAM` | Kamerabasierte Schätzung über eine Webcam. |

## `GlfwPlatformSelector.Backend`

Paket `de.swfdtf.platform`. Gewähltes Backend.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WAYLAND` | Natives Wayland. |
| `XWAYLAND` | X11 über XWayland innerhalb einer Wayland-Sitzung (Rückfall). |
| `X11` | Natives X11 (z. B. unter Xvfb oder einer X11-Sitzung). |
| `COCOA` | macOS Cocoa. |
| `WIN32` | Windows Win32. |
| `NONE` | Kein Display erreichbar (headless). |

## `GpuDriverBlocklist.Api`

Paket `de.swfdtf.platform`. Grafik-API, auf die die Sperrliste entscheidet.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VULKAN` | Vulkan 1.3. |
| `GLES` | OpenGL ES 3 als Rückfall für Vulkan. |
| `GL` | OpenGL 3.3 Core. |

## `HandheldPerformanceProfile`

Paket `de.swfdtf.platform`. Wählbare Leistungsprofile für Handhelds (`#5492`): Bildrate, Renderauflösung und Effektstufe. Die Profile liefern nur Sollwerte. Die tatsächliche Leistungsaufnahme wird nicht gemessen, da hier kein Energiemessgerät angebunden ist. Die Werte werden als Konfigurationsschlüssel ausgegeben, wie bei `DeviceProfile#toConfig()`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BATTERY` | Akku: niedrigste Bildrate und Auflösung, reduzierte Effekte. |
| `BALANCED` | Ausgewogen: 60 Hz bei reduzierter Auflösung und mittleren Effekten. |
| `PERFORMANCE` | Leistung: 60 Hz bei voller Auflösung und allen Effekten. |

## `HandheldReferenceSpecification.GraphicsApi`

Paket `de.swfdtf.platform`. Grafik-API, die ein Referenzgerät mindestens bereitstellt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GLES_3_0` | OpenGL ES 3.0. |
| `GL_3_3` | OpenGL 3.3 Core. |

## `HdrOutputPath.Mode`

Paket `de.swfdtf.platform`. Ausgabemodus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SCRGB_WINDOWS` | Windows scRGB (lineare Werte über 1,0). |
| `EDR_MACOS` | macOS Extended Dynamic Range. |
| `SDR` | Kein HDR, Werte bleiben im Bereich 0 bis 1. |

## `HidDescriptorAst.ReportType`

Paket `de.swfdtf.platform`. Typ eines Main-Item-Felds.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INPUT` | Input-Report. |
| `OUTPUT` | Output-Report. |
| `FEATURE` | Feature-Report. |

## `HidReportDescriptor.ReportType`

Paket `de.swfdtf.platform`. Report-Typ eines Felds.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INPUT` | Input-Report (Gerät → Host). |
| `OUTPUT` | Output-Report (Host → Gerät). |
| `FEATURE` | Feature-Report (bidirektional). |

## `HostOs`

Paket `de.swfdtf.platform`. Betriebssystemfamilie des Hosts für die Desktop-Integrationen (`#5456` bis `#5460`). Erkannt wird über `os.name`; alle übrigen Systeme ergeben `OTHER`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MACOS` | macOS (Darwin). |
| `WINDOWS` | Windows. |
| `LINUX` | Linux und andere freedesktop-kompatible Systeme. |
| `OTHER` | Alle übrigen Systeme. |

## `IndexedDbSaveStore.Result`

Paket `de.swfdtf.platform`. Ausgang eines Schreibvorgangs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SAVED` | Gespeichert. |
| `SAVED_LOW_SPACE` | Gespeichert, aber der Speicher wird knapp (Warnung wurde gemeldet). |
| `QUOTA_EXCEEDED` | Nichts gespeichert, weil die Quota überschritten würde (Meldung wurde abgesetzt). |

## `LowMemoryResponder.Category`

Paket `de.swfdtf.platform`. Kategorie eines registrierten Caches.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TEXTURE` | Textur- und Bild-Caches. |
| `AUDIO` | Audio-Puffer-Caches. |
| `SCRIPT` | Skript- und Parser-Caches. |

## `LowMemoryResponder.Level`

Paket `de.swfdtf.platform`. Speicherdruck-Stufe, aufsteigend nach Schwere.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MODERATE` | Leichter Druck: günstige Räumung. |
| `LOW` | Mittlerer Druck: auch Texturen werden halbiert. |
| `CRITICAL` | Kritischer Druck: alle registrierten Caches werden geleert. |

## `MacMenuBar.Item`

Paket `de.swfdtf.platform`. Menüeintrag des Anwendungsmenüs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ABOUT` | „Über …“. |
| `PREFERENCES` | „Einstellungen …“ mit Cmd+Komma. |
| `QUIT` | „Beenden“ mit Cmd+Q. |

## `MacNotchLayout.Mode`

Paket `de.swfdtf.platform`. Anordnung der Inhaltsfläche um die Aussparung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BELOW_NOTCH` | Inhalt beginnt unterhalb der Aussparung. |
| `AROUND_NOTCH` | Inhalt nutzt die breitere Seite neben der Aussparung. |

## `NativeFileDialog.Os`

Paket `de.swfdtf.platform`. Betriebssystemfamilie.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MACOS` | macOS. |
| `WINDOWS` | Windows. |
| `LINUX` | Linux und andere Unix-Systeme. |

## `PlatformCapabilities.Feature`

Paket `de.swfdtf.platform`. Einzeln abschaltbares Merkmal.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MULTITHREADING` | Hintergrund-Threads. |
| `FLOAT_RENDER_TARGETS` | Float-Render-Targets. |
| `WRITABLE_STORAGE` | Persistenter Schreibzugriff. |
| `CURSOR` | Mauszeiger. |
| `LARGE_TEXTURES` | Texturen ab `LARGE_TEXTURE_SIZE`. |

## `PlatformKind`

Paket `de.swfdtf.platform`. Plattformfamilie eines `PlatformServices`-Backends (`#5422`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DESKTOP` | Desktop (Windows, macOS, Linux) mit GLFW-Fenster und blockierender Schleife. |
| `WEB` | Browser (WebAssembly/WebGL 2) mit `requestAnimationFrame`. |
| `ANDROID` | Android mit `Choreographer`. |
| `IOS` | iOS mit `CADisplayLink`. |

## `PointerFrameStream.GestureType`

Paket `de.swfdtf.platform`. Art einer Trackpad-Geste.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PAN` | Zwei-Finger-Verschieben/Scrollen. |
| `PINCH` | Zoomen per Pinch. |
| `ROTATE` | Rotieren. |

## `PointerFrameStream.Phase`

Paket `de.swfdtf.platform`. Phase eines Pointer- oder Gesten-Ereignisses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DOWN` | Kontakt beginnt bzw. Geste startet. |
| `MOVE` | Kontakt bewegt sich bzw. Geste aktualisiert. |
| `UP` | Kontakt endet bzw. Geste endet. |
| `CANCEL` | Kontakt wurde abgebrochen (z. B. verlorenes UP, Systemgeste). |
| `HOVER` | Bewegung ohne Kontakt (Maus, Stift in Reichweite). |

## `PointerFrameStream.PointerKind`

Paket `de.swfdtf.platform`. Geräteart eines Pointers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MOUSE` | Maus (eine persistente pointerId je Sitzung). |
| `TOUCH` | Finger auf einem Touchscreen. |
| `PEN` | Stift mit Druck, Tilt und Hover. |
| `TRACKPAD` | Trackpad (nur Gesten). |

## `PointerFrameStream.Units`

Paket `de.swfdtf.platform`. Einheit der Rohkoordinaten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `POINTS` | Fenster-Punkte (GLFW-Cursor, macOS/Windows-Points); werden mit dem Content-Scale multipliziert. |
| `PIXELS` | Physische Pixel (Android/iOS-Touch in Pixeln, Web mit devicePixelRatio). |

## `QuitCoordinator.Answer`

Paket `de.swfdtf.platform`. Antwort des Nutzers im Speichern-Dialog.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SAVE` | Speichern und danach beenden. |
| `DISCARD` | Änderungen verwerfen und beenden. |
| `CANCEL` | Beenden abbrechen. |

## `RenderBackendSelector.Backend`

Paket `de.swfdtf.platform`. Render-Backend.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GL` | OpenGL 3.3 Core. |
| `VK` | Vulkan 1.3. |

## `SceneFrameRatePolicy.Scene`

Paket `de.swfdtf.platform`. Szenentyp, der die Bildrate bestimmt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DIALOGUE` | Dialogszene mit Text, ohne Bewegung. |
| `ANIMATION` | Übergang oder Animation. |
| `STATIC` | Standbild ohne Eingabe. |

## `SteamInputBridge.Backend`

Paket `de.swfdtf.platform`. Aktives Eingabe-Backend.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STEAM_INPUT` | Steam Input über die native Bibliothek. |
| `GLFW_HID_FALLBACK` | Steam nicht verfügbar: natives GLFW/HID. |

## `StorefrontKind`

Paket `de.swfdtf.platform`. Vertriebsplattform, unter der das Spiel läuft (`#2826`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STEAM` | Valve Steam (Steamworks-SDK). |
| `GOG` | GOG Galaxy (GOG-Galaxy-SDK). |
| `EPIC` | Epic Games Store (Epic Online Services). |
| `STANDALONE` | DRM-freie Standalone-Version ohne Store-SDK (lokaler Offline-Dienst). |

## `StorefrontService.OverlayStatus`

Paket `de.swfdtf.platform`. Zustand des Store-Overlays.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNAVAILABLE` | Kein Overlay vorhanden (z. B. Standalone oder SDK offline). |
| `INACTIVE` | Overlay verfügbar, aber geschlossen. |
| `ACTIVE` | Overlay ist geöffnet (Spiel sollte pausieren). |

## `SystemThemeProbe.Appearance`

Paket `de.swfdtf.platform`. Erscheinungsbild des Betriebssystems.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LIGHT` | Hell. |
| `DARK` | Dunkel. |

## `ThermalGovernor.Level`

Paket `de.swfdtf.platform`. Gemeinsame Thermikstufe, aufsteigend nach Schwere.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NOMINAL` | Keine Maßnahmen nötig. |
| `ELEVATED` | Leichte Absenkung der Auflösung. |
| `HOT` | Stärkere Absenkung von Auflösung und Bildrate. |
| `CRITICAL` | Drosselung steht unmittelbar bevor. |

## `VrrFrameLimit.Sync`

Paket `de.swfdtf.platform`. Synchronisationsfähigkeit eines Displays.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ADAPTIVE` | G-Sync, FreeSync oder Adaptive-Sync. |
| `FIXED` | Feste Bildwiederholrate. |
| `UNKNOWN` | Fähigkeit nicht ermittelt. |

## `AutoCipherSelector.CipherId`

Paket `de.swfdtf.state`. Supported ciphers; the ordinal is the header id.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AES_256_GCM` | AES-256 in GCM mode. |
| `XCHACHA20_POLY1305` | XChaCha20-Poly1305. |

## `CloudSyncManifestLog.EntryKind`

Paket `de.swfdtf.state`. Art des synchronisierten Objekts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SLOT` | Save-Slot. |
| `BRANCH` | Timeline-Ast. |

## `FactionReputationSystem.Tier`

Paket `de.swfdtf.state`. Rufstufe mit inklusiver Untergrenze.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HOSTILE` | Feindselig: `-1000..-301`. |
| `NEUTRAL` | Neutral: `-300..299`. |
| `FRIENDLY` | Freundlich: `300..799`. |
| `EXALTED` | Ehrfürchtig: `800..1000`. |

## `FieldMergePolicy`

Paket `de.swfdtf.state`. Deklarative Konfliktregel für eine Spielvariable beim Drei-Wege-Merge zweier Geräte (`#2236`). Angewendet wird die Regel nur bei echtem Konflikt (beide Seiten haben das Feld unterschiedlich geändert).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LWW` | Last-Writer-Wins: kausal neuere Vektoruhr, bei Nebenläufigkeit der spätere Zeitstempel. |
| `MAX` | Der höhere Wert gewinnt (Zahlen numerisch, sonst natürliche Ordnung). |
| `SET_UNION` | Vereinigung beider Mengen/Listen. |
| `COUNTER_SUM` | Zähler: Basis plus beide Zuwächse (`b + (l - b) + (r - b)`). |
| `PROMPT_USER` | Nicht automatisch auflösbar; der Nutzer entscheidet (siehe `ConflictQuarantineStore`). |

## `KeyDerivationVault.Platform`

Paket `de.swfdtf.state`. Unterstützte Plattform-Schlüsselbunde.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MACOS` | macOS Keychain über `security`. |
| `WINDOWS` | Windows DPAPI (`CurrentUser`) über PowerShell, Blob im Benutzerprofil. |
| `LINUX` | Linux Secret Service über `secret-tool`. |

## `KeyRotationMigrator.Phase`

Paket `de.swfdtf.state`. Phase innerhalb eines Slots (für Fortschritt und Fehlerinjektion).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `READ` | Slot gelesen und mit dem alten Schlüssel geöffnet. |
| `TEMP_WRITTEN` | Neuer Container in die Temp-Datei geschrieben und synchronisiert. |
| `VERIFIED` | Temp-Datei zurückgelesen und verifiziert. |
| `SWAPPED` | Temp-Datei atomar über den Slot gelegt. |

## `PredictedProjectile.Authority`

Paket `de.swfdtf.state`. Autoritätsstatus eines verfolgten Projektils.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PREDICTED` | Lokal vorhergesagt, noch nicht vom Server bestätigt. |
| `CONFIRMED` | Vorhergesagt und mit einem autoritativen Server-Projektil verschmolzen. |
| `REMOTE` | Autoritativer Spawn eines anderen Spielers ohne lokale Vorhersage. |

## `QuestDefinition.ObjectiveKind`

Paket `de.swfdtf.state`. Art eines Ziels.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `REQUIRED` | Pflichtziel; sein Scheitern lässt die Quest scheitern. |
| `OPTIONAL` | Nicht-blockierendes optionales Ziel (`OptionalObjective`). |

## `QuestGraph.NodeKind`

Paket `de.swfdtf.state`. Knotenart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `START` | Einstiegsphase (genau einer). |
| `OBJECTIVE` | Ziel, das abgeschlossen werden muss, bevor Kanten weiterführen. |
| `ENDING` | Quest-Ende (keine ausgehenden Kanten). |

## `QuestJournal.Status`

Paket `de.swfdtf.state`. Quest-Status.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOCKED` | Gesperrt, bis eine Kante sie freischaltet. |
| `INACTIVE` | Registriert, nicht begonnen. |
| `ACTIVE` | Läuft. |
| `COMPLETED` | Regulär abgeschlossen. |
| `FAILED` | Gescheitert. |

## `QuestTracker.Status`

Paket `de.swfdtf.state`. Status einer Quest.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INACTIVE` | Nicht begonnen. |
| `ACTIVE` | Läuft. |
| `COMPLETED` | Ein Ende wurde erreicht. |

## `RelationshipAffinityTracker.RelationshipTier`

Paket `de.swfdtf.state`. Qualitative relationship tiers derived from numeric affinity points. • `HOSTILE`: `points < 0` • `STRANGER`: `0 <= points < 10` • `ACQUAINTANCE`: `10 <= points < 25` • `FRIEND`: `25 <= points < 50` • `TRUSTED`: `50 <= points < 80` • `DEVOTED`: `points >= 80`

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HOSTILE` | Negative affinity (`points < 0`). |
| `STRANGER` | Initial neutral tier (`0 <= points < 10`). |
| `ACQUAINTANCE` | Casual acquaintance tier (`10 <= points < 25`). |
| `FRIEND` | Friendly tier (`25 <= points < 50`). |
| `TRUSTED` | Trusted ally tier (`50 <= points < 80`). |
| `DEVOTED` | Highest devotion tier (`points >= 80`). |

## `ReplicaAdapter.FieldType`

Paket `de.swfdtf.state`. Primitive Feldtypen mit ihrer Breite auf dem Draht.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BOOLEAN` | `boolean`, 1 Byte. |
| `BYTE` | `byte`, 1 Byte. |
| `SHORT` | `short`, 2 Byte. |
| `CHAR` | `char`, 2 Byte. |
| `INT` | `int`, 4 Byte. |
| `FLOAT` | `float`, 4 Byte. |
| `LONG` | `long`, 8 Byte. |
| `DOUBLE` | `double`, 8 Byte. |

## `RollbackEventFilter.Kind`

Paket `de.swfdtf.state`. Art eines rollback-gefilterten Ereignisses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AUDIO` | Akustisches Ereignis (Sound-Effekt, Trefferklang). |
| `VFX` | Visuelles Effekt-Ereignis (Partikel, Hit-Spark, Screen-Flash). |

## `RollbackPhysicsAdapter.ShapeKind`

Paket `de.swfdtf.state`. Körperform der 2D-Physik.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CIRCLE` | Kreis mit Radius in `halfW`. |
| `BOX` | Achsenparalleles Rechteck mit halber Breite `halfW` und halber Höhe `halfH`. |

## `SchemaEvolutionValidator.Compatibility`

Paket `de.swfdtf.state`. Kompatibilitätsmodus eines Snapshots.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BACKWARD` | Neuer Code liest alte Spielstände. |
| `FORWARD` | Alter Code liest neue Spielstände. |
| `FULL` | Beides. |

## `SealedSaveEnvelope.Failure`

Paket `de.swfdtf.state`. Why a save could not be opened.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HEADER_CORRUPT` | Preamble damaged or foreign. |
| `AEAD_TAG_MISMATCH` | Content or metadata changed. |
| `TRUNCATED_STREAM` | File ends early. |
| `WRONG_KEY_ID` | Sealed with another key. |

## `SkipModeController.SkipMode`

Paket `de.swfdtf.state`. Dialogue skip strategy modes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OFF` | Skipping is inactive. |
| `READ_ONLY` | Only previously read dialogue lines are skipped. |
| `ALL` | Both read and unread dialogue lines are skipped. |

## `StreamingSaveReader.Codec`

Paket `de.swfdtf.state`. Speicherform eines Segments.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STORED` | Unverändert (z. B. bereits komprimiertes PNG). |
| `DEFLATE` | Deflate-komprimiert. |

## `StreamingSaveReader.Segment`

Paket `de.swfdtf.state`. Segmentart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `METADATA` | Slot-Metadaten. |
| `THUMBNAIL` | Vorschaubild (z. B. PNG). |
| `TIMELINE` | Timeline-/Verlaufsdaten. |
| `STATE` | Spielzustand. |

## `StructSchema.Kind`

Paket `de.swfdtf.state`. Art des Schemas.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STRUCT` | Struct/Record mit benannten Feldern. |
| `ENUM` | Enum mit Varianten. |

## `ThreeWayMergeEngine.Resolution`

Paket `de.swfdtf.state`. Wie ein einzelnes Feld aufgelöst wurde.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOCAL` | Nur lokal geändert. |
| `REMOTE` | Nur remote geändert. |
| `SAME` | Beide Seiten identisch geändert oder unverändert. |
| `CLOCK_LOCAL` | Konflikt, lokale Uhr ist kausal neuer. |
| `CLOCK_REMOTE` | Konflikt, Remote-Uhr ist kausal neuer. |
| `COMBINED` | Konflikt bei nebenläufigen Uhren, deterministisch kombiniert. |

## `TimelineGarbageCollector.PinKind`

Paket `de.swfdtf.state`. Art eines Pins.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STORY_ANCHOR` | Story-Anker (z. B. Kapitelbeginn). |
| `ENDING` | Erreichtes Ende. |
| `NAMED_SAVE` | Benannter, manueller Spielstand. |
| `BOOKMARK` | Lesezeichen. |
| `HEAD` | Aktiver Timeline-Kopf. |

## `UiBindingTransaction.Phase`

Paket `de.swfdtf.state`. Zustand der Transaktion.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CLEAN` | Keine ungespeicherten Änderungen. |
| `EDITING` | Formularänderungen gesammelt, noch nicht angewendet. |
| `AWAITING_CONFIRMATION` | Grafikwechsel angewendet, Bestätigung ausstehend. |

## `VectorClock.Order`

Paket `de.swfdtf.state`. Kausale Beziehung zweier Vektoruhren.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BEFORE` | Diese Uhr liegt kausal vor der anderen. |
| `AFTER` | Diese Uhr liegt kausal nach der anderen. |
| `EQUAL` | Beide Uhren sind identisch. |
| `CONCURRENT` | Keine Uhr dominiert (nebenläufige Änderungen). |

## `WorldClock.DayPart`

Paket `de.swfdtf.state`. Tagesabschnitte; `NIGHT` reicht über Mitternacht hinweg bis zum Morgengrauen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DAWN` | Morgengrauen. |
| `DAY` | Tag. |
| `DUSK` | Abenddämmerung. |
| `NIGHT` | Nacht. |

## `WorldClock.EventKind`

Paket `de.swfdtf.state`. Art eines Uhr-Ereignisses; die Ordinalzahl bestimmt die Reihenfolge innerhalb derselben Minute.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DAY_CHANGED` | Ein neuer Kalendertag beginnt (Mitternacht). |
| `WEEK_CHANGED` | Ein neuer Wochenzyklus beginnt (erster Wochentag). |
| `MONTH_CHANGED` | Ein neuer Monat beginnt. |
| `DAY_PART_CHANGED` | Der Tagesabschnitt wechselt. |
| `WINDOW_ENTERED` | Ein Zeitfenster beginnt. |
| `WINDOW_EXITED` | Ein Zeitfenster endet. |

## `ActionPlatformerStarter.EnemyType`

Paket `de.swfdtf.tools`. Die drei Gegnertypen des Side-Scrolling-Levels.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PATROL_SLIME` | Bodenpatrouille. |
| `FLYING_BAT` | Fliegender Luftgegner. |
| `GUARD_KNIGHT` | Gepanzerter Wächter vor dem Endgegner-Tor. |

## `AnimGraphDocument.Kind`

Paket `de.swfdtf.tools`. Knotenart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CLIP` | Clip. |
| `BLEND_SPACE` | Eindimensionaler Blend-Space. |
| `IK` | Zwei-Gelenk-IK auf eine Eingangspose. |
| `STATE_MACHINE` | Zustandsautomat. |

## `AnimGraphDocument.Op`

Paket `de.swfdtf.tools`. Vergleichsoperator einer Übergangsbedingung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GT` | Größer. |
| `GE` | Größer oder gleich. |
| `LT` | Kleiner. |
| `LE` | Kleiner oder gleich. |
| `EQ` | Gleich. |
| `NE` | Ungleich. |

## `AnimGraphLinter.IssueKind`

Paket `de.swfdtf.tools`. Art eines gefundenen Graph-Fehlers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MISSING_OUTPUT` | Kein Ausgangsknoten definiert oder Ausgang existiert nicht. |
| `UNREACHABLE_NODE` | Knoten ist vom Ausgang nicht erreichbar. |
| `UNREACHABLE_STATE` | Zustand ist vom Startzustand nicht erreichbar. |
| `MISSING_TRANSITION` | Übergang fehlt oder referenziert einen unbekannten Zustand. |
| `CYCLE_WITHOUT_EXIT` | Stark zusammenhängende Komponente von Zuständen besitzt keinen Ausgang. |
| `UNUSED_PARAMETER` | Deklarierter Parameter wird nirgends referenziert. |

## `AssetBatchProcessor.Operation`

Paket `de.swfdtf.tools`. Operation.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ALPHA_TRIM` | Transparente Ränder abschneiden. |
| `HALVE` | Auf halbe Kantenlänge verkleinern. |
| `TO_PNG` | Nur als PNG neu schreiben. |

## `AssetLatencyHistogram.Phase`

Paket `de.swfdtf.tools`. Ladephase.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IO` | Datei lesen. |
| `DECODE` | STB-Dekodierung. |
| `UPLOAD` | Textur-Upload. |

## `AssetMetadataInspector.MediaType`

Paket `de.swfdtf.tools`. Coarse media classification for project assets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IMAGE` | Raster image asset (e.g., `.png`, `.jpg`, `.webp`). |
| `AUDIO` | Audio asset (e.g., `.wav`, `.ogg`). |
| `FONT` | Font asset (e.g., `.ttf`, `.otf`). |
| `VIDEO` | Video asset (e.g., `.mp4`, `.webm`, `.ogv`). |
| `OTHER` | Any unrecognized asset file type. |

## `AstExplorerView.Pane`

Paket `de.swfdtf.tools`. Ebenen des Explorers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CST` | Konkreter Syntaxbaum mit Token-Bereichen. |
| `AST` | Abstrakter Syntaxbaum auf Label-Ebene. |
| `KIR` | Zwischensprache des Kompilers, auf Funktionsebene. |

## `AttachmentFormat`

Paket `de.swfdtf.tools`. Pixelformate von Render-Attachments im `FrameCapture` (`#4645`) samt Dekodierung der rohen Rücklesebytes (little endian) in `float`-Werte und in eine 8-Bit-Anzeige. `decode(byte[], int, float[])` liefert immer RGBA: fehlende Farbkanäle sind `0`, Alpha `1`; Tiefenformate liefern `(d, d, d, 1)`. sRGB-Formate werden nach linear umgerechnet.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RGBA8_UNORM` | 4 × 8 Bit normalisiert, Reihenfolge R G B A. |
| `RGBA8_SRGB` | 4 × 8 Bit, RGB sRGB-kodiert, Alpha linear. |
| `BGRA8_UNORM` | 4 × 8 Bit normalisiert, Reihenfolge B G R A. |
| `R8_UNORM` | Ein 8-Bit-Kanal. |
| `RG8_UNORM` | Zwei 8-Bit-Kanäle. |
| `RGBA16F` | 4 × 16-Bit-Gleitkomma (IEEE binary16). |
| `R16F` | Ein 16-Bit-Gleitkommakanal. |
| `RGBA32F` | 4 × 32-Bit-Gleitkomma. |
| `R32F` | Ein 32-Bit-Gleitkommakanal. |
| `DEPTH32F` | 32-Bit-Gleitkomma-Tiefe. |

## `AutomatedPlaythroughRunner.ChoiceStrategy`

Paket `de.swfdtf.tools`. Strategy used to select an enabled choice when encountering `ScriptRuntime.Status#WAITING_MENU`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FIRST_CHOICE` | Always selects the first visible and enabled menu option. |
| `LAST_CHOICE` | Always selects the last visible and enabled menu option. |
| `ROUND_ROBIN` | Cycles across visible and enabled options based on cumulative choices taken. |

## `BlockScriptBridge.Comparison`

Paket `de.swfdtf.tools`. Vergleichsoperator.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EQ` | Gleich. |
| `NE` | Ungleich. |
| `LT` | Kleiner. |
| `LE` | Kleiner-gleich. |
| `GT` | Größer. |
| `GE` | Größer-gleich. |

## `BuildModule`

Paket `de.swfdtf.tools`. Baustein einer Cross-Build-Distribution mit den Betriebssystemen, auf denen er lauffähig ist (`#5426`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ENGINE_CORE` | Engine-Kern (`de.swfdtf.core`, `state`, `math`, `ecs`, `physics`). |
| `SCRIPT_RUNTIME` | vJava-Lexer, -Parser und Interpreter ohne Laufzeit-`javac`. |
| `JAVA_BLOCK_COMPILER` | In-Memory-`javac` für `@->{ … }<<`-Blöcke (`javax.tools`, nur volle JDK-Laufzeit). |
| `RENDER_GL33` | `Gl33RenderDevice`. |
| `RENDER_GLES3` | `Gles3RenderDevice`. |
| `RENDER_WEBGL2` | `WebGl2RenderDevice`. |
| `LWJGL_GLFW` | LWJGL GLFW (Fenster, Input). |
| `LWJGL_OPENGL` | LWJGL OpenGL-Bindings. |
| `LWJGL_OPENAL` | LWJGL OpenAL (Audio). |
| `LWJGL_STB` | LWJGL STB (Bild-/Font-/Vorbis-Dekodierung, auch als Android-JNI). |
| `AUDIO_WEBAUDIO` | Web-Audio-Ausgabe. |
| `AUDIO_AAUDIO` | AAudio-Ausgabe (Android). |
| `VFS_HTTP` | `HttpVfsSource` als `res://`-Quelle. |
| `VFS_VPAK` | `.vpak`-Archivquelle. |
| `STUDIO_TOOLS` | Studio-IDE und Entwicklerwerkzeuge. |
| `GIT_CLI` | Git-CLI-Anbindung des Studios. |

## `CardDeckbuilderStarter.Node`

Paket `de.swfdtf.tools`. Knoten im Laufpfad.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ENCOUNTER` | Gegner-Begegnung. |
| `PATH_CHOICE` | Pfad-Auswahl: Kartenshop oder direkt weiter zum nächsten Kampf. |
| `BOSS` | Bosskampf am Ende des Laufs. |

## `CompilerPluginHost.Target`

Paket `de.swfdtf.tools`. Codegen-Zielsprache.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JAVASCRIPT` | `IrToJsEmitter`. |
| `WASM` | `IrToWasmEmitter`. |

## `ContextualMtPipeline.Flag`

Paket `de.swfdtf.tools`. Grund einer Markierung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PLACEHOLDERS_LOST` | Das Modell hat Platzhalter verändert; der Entwurf ist nicht übersetzt. |
| `UNCHANGED` | Die Ausgabe entspricht dem Quelltext. |
| `LENGTH_MISMATCH` | Die Länge weicht um mehr als den Faktor zwei ab. |
| `MODEL_UNSURE` | Das Modell hat die Stelle selbst mit `[?]` als unsicher gekennzeichnet. |

## `ContinuityChecker.TimeOfDay`

Paket `de.swfdtf.tools`. Tageszeiten in Kreisreihenfolge.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DAWN` | Morgendämmerung. |
| `MORNING` | Vormittag. |
| `NOON` | Mittag. |
| `AFTERNOON` | Nachmittag. |
| `EVENING` | Abend. |
| `NIGHT` | Nacht. |

## `CoopGateStarter.Mode`

Paket `de.swfdtf.tools`. Spielmodus des Zwei-Spieler-Koop-Levels.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOCAL_SPLITSCREEN` | Lokaler Splitscreen mit getrennten Kameras und Eingabeprofilen. |
| `LOOPBACK_ONLINE` | Loopback-Netzwerk-Session mit Lobby und zwei virtuellen Clients. |

## `DependencyAuditor.Kind`

Paket `de.swfdtf.tools`. Art eines Befunds.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VULNERABILITY` | Bekannte Schwachstelle. |
| `LICENSE` | Lizenz fehlt oder ist nicht erlaubt. |
| `OUTDATED` | Es gibt eine neuere Version. |

## `DetectiveCaseVerifier.Severity`

Paket `de.swfdtf.tools`. Schweregrad einer Fall-Diagnose.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ERROR` | Blockierender Lösbarkeitsfehler. |
| `WARNING` | Hinweis oder nicht-blockierender Befund. |

## `DeviceLogBridge.Level`

Paket `de.swfdtf.tools`. Log-Pegel, aufsteigend nach Schwere.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VERBOSE` | Ausführlich. |
| `DEBUG` | Debug. |
| `INFO` | Information. |
| `WARN` | Warnung. |
| `ERROR` | Fehler oder Fatal. |

## `DeviceLogBridge.Source`

Paket `de.swfdtf.tools`. Herkunft einer Log-Zeile.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOGCAT` | Android-logcat. |
| `IOS_SYSLOG` | iOS-Syslog. |
| `BROWSER_CONSOLE` | Browser-Konsole. |

## `DialogScriptGitDiffService.ChangeKind`

Paket `de.swfdtf.tools`. Granular change classification for a label or dialogue/choice entry.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ADDED` | Label or entry exists in working tree but not in Git `HEAD`. |
| `REMOVED` | Label or entry existed in Git `HEAD` but was removed. |
| `MODIFIED` | Label or dialogue entry exists in both versions with modified content. |

## `DslFuzzer.FindingKind`

Paket `de.swfdtf.tools`. Art eines Fundes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CRASH` | Unbehandelte Ausnahme oder `Error`. |
| `TIMEOUT` | Zeitlimit je Eingabe überschritten. |
| `OOM` | `OutOfMemoryError`. |

## `EffectAnalyzer.Effect`

Paket `de.swfdtf.tools`. Seiteneffekt; eine Funktion ohne Effekte ist rein.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `READS_STATE` | Liest State. |
| `WRITES_STATE` | Schreibt State oder verändert ein von außen sichtbares Objekt. |
| `IO` | Ein-/Ausgabe, Kanäle, Tasks, Zeit. |
| `UNKNOWN` | Aufruf, dessen Ziel nicht bekannt ist. |

## `ExperimentalSyntaxGate.Feature`

Paket `de.swfdtf.tools`. Bekannte experimentelle Features.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PIPE` | Pipe-Operator `\|>`. |

## `ExportPreFlightChecker.CheckStatus`

Paket `de.swfdtf.tools`. Outcome status of a single pre-flight validation check.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PASS` | Check succeeded without issues. |
| `WARN` | Non-fatal warning that does not block release readiness. |
| `FAIL` | Critical failure that blocks release export. |

## `FlowCoverageGraph.Shade`

Paket `de.swfdtf.tools`. Farbstufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GREEN` | In allen Logs. |
| `AMBER` | In einem Teil der Logs. |
| `RED` | Nie besucht. |

## `FrameCapture.CommandKind`

Paket `de.swfdtf.tools`. Art eines Befehls im Pass.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DRAW` | Zeichenaufruf. |
| `DISPATCH` | Compute-Dispatch. |

## `GiBakeJob.AtlasState`

Paket `de.swfdtf.tools`. Zustand eines einzelnen Atlas.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PENDING` | Wartet. |
| `BAKING` | Wird gebacken. |
| `DONE` | In diesem Lauf fertig gebacken. |
| `RESUMED` | Aus einem früheren Lauf übernommen (Manifest und SHA-256 geprüft). |

## `GiBakeJob.State`

Paket `de.swfdtf.tools`. Zustand des Gesamtjobs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IDLE` | Noch nicht gestartet. |
| `RUNNING` | Läuft. |
| `PAUSED` | Pausiert zwischen zwei Sample-Blöcken. |
| `CANCELLED` | Abgebrochen; keine halbfertigen Dateien. |
| `COMPLETED` | Alle Atlanten fertig. |
| `FAILED` | Mit Fehler beendet. |

## `GlossaryStemmer`

Paket `de.swfdtf.tools`. Sprachspezifische, lemmagestützte Stammformerkennung für den `GlossaryVerifier` (`#2640`). Statt Wörter blind auf einen Stamm zu kürzen (was „Messe“ und „Messer“ zusammenwirft), werden zu jeder bekannten Benennung die erlaubten Flexionsformen und die plausiblen, aber falschen Formen gebildet. Deutsch kennt Genus-Paradigmen (Genitiv, Dativ Plural, n-Deklination, Umlautplural), Englisch Plural und Genitiv.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GERMAN` | Deutsch. |
| `ENGLISH` | Englisch. |

## `GlossaryVerifier.Kind`

Paket `de.swfdtf.tools`. Art eines Befunds.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FORBIDDEN_SYNONYM` | Verbotene Benennung. |
| `WRONG_INFLECTION` | Falsch gebeugte Fachbenennung. |
| `SPELLING_VARIANT` | Abweichende Umschrift eines Namens, z. B. `Kagajaki` (`#2741`). |

## `HotReloadChangeSet.Kind`

Paket `de.swfdtf.tools`. Art einer Änderung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ADDED` | Datei neu hinzugekommen. |
| `CHANGED` | Datei geändert. |
| `REMOVED` | Datei entfernt. |

## `HumanoidAvatarMapper.HumanoidBone`

Paket `de.swfdtf.tools`. Standardisierte Pflicht-Bones eines Humanoid-Avatars.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HIPS` | Hüfte / Becken (Wurzel). |
| `SPINE` | Wirbelsäule. |
| `HEAD` | Kopf. |
| `LEFT_UPPER_ARM` | Linker Oberarm. |
| `LEFT_LOWER_ARM` | Linker Unterarm. |
| `LEFT_HAND` | Linke Hand. |
| `RIGHT_UPPER_ARM` | Rechter Oberarm. |
| `RIGHT_LOWER_ARM` | Rechter Unterarm. |
| `RIGHT_HAND` | Rechte Hand. |
| `LEFT_UPPER_LEG` | Linker Oberschenkel. |
| `LEFT_LOWER_LEG` | Linker Unterschenkel. |
| `LEFT_FOOT` | Linker Fuß. |
| `RIGHT_UPPER_LEG` | Rechter Oberschenkel. |
| `RIGHT_LOWER_LEG` | Rechter Unterschenkel. |
| `RIGHT_FOOT` | Rechter Fuß. |

## `ImportProtocolModel.Filter`

Paket `de.swfdtf.tools`. Schweregrad-Filter der Ansicht.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ALL` | Alle Zeilen. |
| `WARNINGS` | Nur Warnungen. |
| `ERRORS` | Nur Fehler. |

## `ImportProtocolModel.Severity`

Paket `de.swfdtf.tools`. Schweregrad einer Protokollzeile.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OK` | Asset ohne Befunde. |
| `WARNING` | Warnung. |
| `ERROR` | Fehler. |

## `IrExplorerView.Kind`

Paket `de.swfdtf.tools`. Art einer Diff-Zeile.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SAME` | Unverändert. |
| `REMOVED` | Nur vor dem Pass vorhanden. |
| `ADDED` | Nur nach dem Pass vorhanden. |

## `IrVerifier.Code`

Paket `de.swfdtf.tools`. Regelgruppe eines Verstoßes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STRUCTURE` | Graphstruktur (Blöcke, Kanten, Vorgänger, Erreichbarkeit, Phi-Platzierung). |
| `DEFINITION` | Fehlende oder mehrfache Definition. |
| `TYPE` | Typverstoß. |
| `DOMINANCE` | Verstoß gegen die Dominanzbeziehung. |
| `TERMINATOR` | Fehlender oder ungültiger Terminator. |
| `ANCHOR` | Fehlender oder ungültiger Positionsanker. |

## `KagayakiIr.Opcode`

Paket `de.swfdtf.tools`. Opcode einer Instruktion.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ADD` | Addition. |
| `SUB` | Subtraktion. |
| `MUL` | Multiplikation. |
| `DIV` | Division. |
| `REM` | Rest. |
| `CMP_EQ` | Gleichheit. |
| `CMP_NE` | Ungleichheit. |
| `CMP_LT` | Kleiner. |
| `CMP_LE` | Kleiner-gleich. |
| `CMP_GT` | Größer. |
| `CMP_GE` | Größer-gleich. |
| `NEG` | Arithmetische Negation. |
| `NOT` | Logische Negation. |
| `CALL` | Aufruf einer Modulfunktion. |
| `BUILTIN` | Eingebaute Funktion (`toFloat`, `toInt`, `sqrt`). |
| `PHI` | Phi-Knoten. |

## `KagayakiIr.Type`

Paket `de.swfdtf.tools`. Werttyp.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INT` | 64-Bit-Ganzzahl (vJava `Int`). |
| `FLOAT` | IEEE-754-double (vJava `Float`). |
| `BOOL` | Wahrheitswert (vJava `Bool`). |
| `VOID` | Kein Wert (vJava `Unit`, nur Rückgabe). |

## `KagProfile.Highlight`

Paket `de.swfdtf.tools`. Markierung einer Vergleichszeile.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RED` | Regression. |
| `GREEN` | Verbesserung. |
| `NONE` | Unverändert. |

## `KagRecording.Kind`

Paket `de.swfdtf.tools`. Ereignisart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FRAME` | Frame; `a` = Delta in Nanosekunden. |
| `KEY` | Taste; `a` = GLFW-Keycode, `b` = Aktion. |
| `MOUSE` | Maus; `a` = x, `b` = y, `c` = Aktion (1 = Klick). |
| `CHOICE` | Menüwahl; `a` = Optionsindex. |

## `LocalizationAudit.IssueKind`

Paket `de.swfdtf.tools`. Art eines Audit-Befunds.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MISSING_KEY` | Schlüssel aus der Basis-Locale fehlt oder ist leer. |
| `ORPHAN_KEY` | Eintrag in der Zielsprache existiert nicht in der Basis-Locale. |
| `PLACEHOLDER_MISSING` | Platzhalter aus der Quelle fehlt in der Übersetzung. |
| `PLACEHOLDER_EXTRA` | Übersetzung enthält einen zusätzlichen Platzhalter ohne Quelle. |
| `PLACEHOLDER_TYPE_MISMATCH` | Format- oder ICU-Typ eines Platzhalters weicht von der Quelle ab. |
| `ICU_ERROR` | Ungültige ICU-Syntax in der Übersetzung. |

## `LocalizationWorkspace.Status`

Paket `de.swfdtf.tools`. Bearbeitungsstand einer Zeile.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OPEN` | Noch ohne Übersetzung. |
| `DRAFT` | Übernommen oder geändert, noch zu prüfen. |
| `DONE` | Aus den Projektdateien. |

## `LqaAuditRunner.Category`

Paket `de.swfdtf.tools`. MQM-Kategorie.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ACCURACY` | Inhaltliche Treue. |
| `FLUENCY` | Sprachfluss. |
| `TERMINOLOGY` | Fachbegriffe. |
| `DESIGN` | Markup und Layout. |

## `LqaAuditRunner.Severity`

Paket `de.swfdtf.tools`. MQM-Schweregrad.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MINOR` | Geringfügig. |
| `MAJOR` | Erheblich. |
| `CRITICAL` | Kritisch. |

## `MaterialBackendLinter.Severity`

Paket `de.swfdtf.tools`. Schweregrad eines Linter-Befunds.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ERROR` | Knoten ist auf dem Ziel-Backend nicht ausführbar und erfordert einen Ersatzknoten. |
| `WARNING` | Knoten läuft nur mit Qualitäts- oder Funktionsverlust über Fallback. |

## `MaterialBackendLinter.TargetBackend`

Paket `de.swfdtf.tools`. Ziel-Render-Backend für die Kompatibilitätsprüfung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VULKAN_1_3` | Vulkan 1.3 mit Erweiterungen (alle Vulkan-Knoten verfügbar). |
| `OPENGL_3_3` | OpenGL 3.3 Core (keine Vulkan-exklusiven Knoten). |
| `OPENGL_4_6` | OpenGL 4.6 Core (keine Vulkan-exklusiven Knoten). |
| `OPENGLES_3_0` | OpenGL ES 3.0 (keine Vulkan-exklusiven Knoten). |
| `WEBGL_2` | WebGL 2.0 (keine Vulkan-exklusiven Knoten). |

## `MaterialPreviewModel.Environment`

Paket `de.swfdtf.tools`. Prozedurale Umgebungsvorgaben. Echte HDRI-Dateien liegen im Repository nicht vor; diese Vorgaben ersetzen sie als Farbtönung der Beleuchtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STUDIO` | Neutrale Studiobeleuchtung. |
| `DUSK` | Warmes Abendlicht. |
| `NIGHT` | Kühles Nachtlicht. |

## `MaterialPreviewModel.Shape`

Paket `de.swfdtf.tools`. Vorschauform.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SPHERE` | UV-Kugel. |
| `CUBE` | Würfel. |
| `SPRITE_QUAD` | Quad in Bildschirmkoordinaten (ohne Projektion). |

## `MaterialPreviewModel.Update`

Paket `de.swfdtf.tools`. Ergebnis einer Aktualisierung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RECOMPILED` | Struktur geändert oder erste Übersetzung: neues Programm nötig. |
| `UNIFORMS_ONLY` | Nur Konstantenwerte geändert: Uniform-Update genügt. |

## `ModLocLayering.Kind`

Paket `de.swfdtf.tools`. Art einer Lage.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BASE` | Das Spiel. |
| `DLC` | Offizielle Erweiterung. |
| `MOD` | Mod der Community. |

## `MutationTestingGate.Operator`

Paket `de.swfdtf.tools`. Mutationsoperator.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONDITIONALS_BOUNDARY` | `<` ↔ `<=`, `>` ↔ `>=`. |
| `NEGATE_CONDITIONALS` | `==` ↔ `!=`, `<` → `>=` usw. |
| `MATH` | `+` ↔ `-`, `*` ↔ `/`, `%`, Bit- und Schiebeoperatoren. |
| `LOGICAL` | `&&` ↔ `\|\|`. |
| `BOOLEAN_RETURN` | `return true;` ↔ `return false;`. |

## `MutationTestingGate.Status`

Paket `de.swfdtf.tools`. Status eines Mutanten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KILLED` | Mindestens ein Test schlug fehl. |
| `TIMED_OUT` | Zeitlimit überschritten (zählt als getötet). |
| `SURVIVED` | Alle Tests bestanden. |
| `NON_VIABLE` | Mutant kompiliert nicht (zählt nicht). |

## `NarrativeFlowExtractor.EdgeKind`

Paket `de.swfdtf.tools`. Art einer Kante.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JUMP` | Sprung über `jump` oder über den Abschluss eines Zweiges. |
| `MENU` | Auswahl einer Menüoption, die zu einem anderen Label führt. |

## `NarrativeLinter.Severity`

Paket `de.swfdtf.tools`. Schweregrad einer Diagnose.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ERROR` | Fehler: lässt `checkNarrative` scheitern. |
| `WARNING` | Warnung: wird gemeldet, bricht den Lauf aber nicht ab. |
| `INFO` | Hinweis. |

## `PackagingAndDistributionServices.PlatformTarget`

Paket `de.swfdtf.tools`. Target OS distribution filter trimming unused native libraries (`#0776`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MACOS_ONLY` | macOS Intel + ARM64 only. |
| `WINDOWS_ONLY` | Windows x64 + ARM64 only. |
| `LINUX_ONLY` | Linux x64 + ARM64 only. |
| `ALL_DESKTOP` | All desktop OSes combined. |

## `PerformanceBudgetGate.Status`

Paket `de.swfdtf.tools`. Ergebnis eines Einzelvergleichs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OK` | Innerhalb des Budgets. |
| `IMPROVED` | Schneller als die Baseline (informativ). |
| `REGRESSION` | Zeit/Durchsatz verschlechtert sich um mehr als die Schwelle. |
| `ALLOCATION_REGRESSION` | Allokationsrate wächst um mehr als die Schwelle. |
| `MISSING` | Benchmark der Baseline fehlt im Profil. |

## `PlatformCapabilityMatrix.RenderFeature`

Paket `de.swfdtf.tools`. Die 30 erfassten Render-Features der KAGAYAKI-Render-Pipeline.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DYNAMIC_RENDERING` | Vulkan 1.3 Dynamic Rendering ohne RenderPass/Framebuffer. |
| `SYNCHRONIZATION_2` | Synchronization2 (`vkQueueSubmit2` und Split-Barrieren). |
| `TIMELINE_SEMAPHORE` | Timeline-Semaphoren für Frames-in-Flight. |
| `BINDLESS_DESCRIPTORS` | Bindless-Descriptor-Heap (`UPDATE_AFTER_BIND`). |
| `BUFFER_DEVICE_ADDRESS` | 64-Bit-Buffer-Device-Address (Vertex-Pulling). |
| `MULTI_DRAW_INDIRECT_COUNT` | Multi-Draw-Indirect-Count mit GPU-Culling. |
| `MESH_SHADERS` | Hardware-Mesh-Shader (`VK_EXT_mesh_shader`). |
| `RAY_QUERY` | Inline-Ray-Query-Schatten und Reflexionen. |
| `VARIABLE_RATE_SHADING` | Variable-Rate-Shading-Maske. |
| `SPARSE_RESIDENCY` | Sparse-Binding-Megatexturen. |
| `TRANSIENT_LAZY_ATTACHMENTS` | Transiente Lazily-Allocated-Attachments für Tile-GPUs. |
| `DESCRIPTOR_BUFFER` | Descriptor-Buffer-Pfad (`VK_EXT_descriptor_buffer`). |
| `SHADER_OBJECTS` | Shader-Object-Pfad ohne Pipeline-Objekte. |
| `EXTENDED_DYNAMIC_STATE3` | Extended-Dynamic-State-3-Pipeline-Reduktion. |
| `FRAGMENT_SHADER_INTERLOCK` | Fragment-Shader-Interlock für programmierbares Blending. |
| `NATIVE_BC_TEXTURES` | Native BC1–BC7-Texturkompression ohne Transcode. |
| `NATIVE_ASTC_TEXTURES` | Native ASTC-Texturkompression ohne Transcode. |
| `HDR_SURFACE_OUTPUT` | HDR10- und scRGB-Swapchain-Ausgabe. |
| `PRESENT_WAIT_PACING` | Frame-Pacing mit `VK_KHR_present_wait`. |
| `MULTIVIEW_RENDERING` | Multiview-Rendering für Stereo und Cubemaps. |
| `SUBGROUP_OPERATIONS` | Subgroup-Intrinsics (Ballot, Shuffle, Reduce). |
| `PACKED_MATH_FP16_DOT4` | FP16- und Integer-Dot-Product-Shader-Arithmetik. |
| `REVERSED_Z_DEPTH` | Reversed-Z-Tiefenpuffer (`DEPTH32F`, `GL_GREATER`). |
| `CLUSTERED_FORWARD_PLUS` | Clustered-Forward+-Lichtgitter. |
| `CASCADED_SHADOW_MAPS` | Kaskadierte Shadow-Maps mit PCF/PCSS. |
| `MULTI_SCATTER_GGX` | Kulla-Conty-Multi-Scattering-GGX. |
| `IES_LIGHT_PROFILES` | IES-Profil-Texturarray für Spot- und Punktlichter. |
| `COMPUTE_SHADERS` | Hardware-Compute-Shader für Culling und Post-FX. |
| `TEMPORAL_UPSCALING` | Temporaler Upscaler (FSR / XeSS / DLSS). |
| `SHADER_DEBUG_PRINTF` | Shader-Printf-Debugging (`GL_EXT_debug_printf`). |

## `PlatformCapabilityMatrix.SupportLevel`

Paket `de.swfdtf.tools`. Unterstützungsstatus eines Render-Features auf einem Zielgerät.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ACTIVE` | Nativ auf der Hardware aktiv. |
| `EMULATED` | Über CPU- oder Shader-Fallback emuliert. |
| `DISABLED` | Auf dieser Plattform deaktiviert. |

## `PortabilityDashboard.BuildStatus`

Paket `de.swfdtf.tools`. Ergebnis des letzten Builds einer Zielplattform.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NOT_BUILT` | Noch kein Build für dieses Ziel. |
| `PASSED` | Build erfolgreich. |
| `FAILED` | Build fehlgeschlagen. |

## `PortabilityLinter.Target`

Paket `de.swfdtf.tools`. Zielplattform, für die ein Finding gilt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WEB` | Browser (WebAssembly / WebGL2). |
| `IOS` | iOS (AOT, kein Dynamic Class Loading). |
| `ANDROID` | Android. |

## `PortingAssistant.Step`

Paket `de.swfdtf.tools`. Schritte des Assistenten in ihrer festen Reihenfolge.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TARGET` | Auswahl der Zielplattform. |
| `PROFILE` | Auswahl des Build-Profils. |
| `LINT_REVIEW` | Durchsicht der Linterbefunde. |
| `TEST_BUILD` | Testbuild der Zielplattform. |

## `PostFxNodeEditor.Kind`

Paket `de.swfdtf.tools`. Knotenarten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SOURCE` | Szenenbild (genau einmal). |
| `BLUR` | Weichzeichner. |
| `BLOOM` | Bloom. |
| `LUT` | Farbtabelle. |
| `BLEND` | Mischen zweier Bilder. |
| `OUTPUT` | Bildschirm (genau einmal). |

## `ProfilerTraceExporter.Category`

Paket `de.swfdtf.tools`. Kategorie einer Profiler-Span.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CPU` | Prozessor-Zeit der Simulation und Ausgabe. |
| `GPU` | Grafikkarten-Zeit. |
| `SCRIPT` | Skript-Laufzeit (vJava). |
| `AUDIO` | Audio-Verarbeitung. |

## `ProjectRefactorService.VersionBump`

Paket `de.swfdtf.tools`. Semantic version bump component (`#0166`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PATCH` | Increments the patch component (`x.y.Z -> x.y.(Z+1)`). |
| `MINOR` | Increments the minor component and resets patch (`x.Y.z -> x.(Y+1).0`). |
| `MAJOR` | Increments the major component and resets minor/patch (`X.y.z -> (X+1).0.0`). |

## `ProjectTemplateGenerator.TemplateType`

Paket `de.swfdtf.tools`. Available project scaffolding templates offered in Studio and CLI generators.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FULL_DEMO` | Full playable demo template with Main Menu, Save/Load screens, branching story, and WASD arena. |
| `STARTER` | Classic compact visual-novel starter template (3 labels, layeredimage, HUD, EN translation). |
| `MINIMAL` | Lightweight minimal project skeleton with entry label and HUD badge. |
| `ACTION_ADVENTURE_2D` | Walkable 2D action-adventure template with platforms, NPCs, dialog zones, and key puzzle. |
| `HYBRID_3D_EXPLORATION` | Hybrid 3D exploration template with 3D hall/pillar meshes, WASD3D camera, fog, and 2D backdrop fallback. |
| `HYBRID_3D_MYSTERY` | Hybrid 3D mystery interrogation template combining 3D scene clues with ADV questioning (#0867). |
| `NVL_LITERARY` | Literary NVL narrative preset with full-screen prose, epigraphs, and glossary cards (#0868). |
| `TUTORIAL_5_MIN` | Five-minute interactive walkthrough covering say, menu, show, move, WASD, collide &amp; Java (#0869). |
| `SANDBOX_2D_LAB` | Open 2D WASD + physics playground laboratory for rapid DSL prototyping (#0900). |
| `TOP_DOWN_RPG` | Walkable top-down RPG: layered tilemap, village NPCs, quest log, inventory, dungeon portal (#3028). |
| `TURN_TACTICS` | Turn-based 12x12 tactics battle with 3 hero classes, terrain heights, AP, and enemy AI (#3030). |
| `DETECTIVE_BOARD` | Detective mystery with crime-scene hotspots, 10 clues, interrogations, and pinboard (#3032). |
| `ACTION_PLATFORMER_2D` | Side-scrolling 2D platformer with 3 enemy types, checkpoints, moving platforms, and boss (#3034). |
| `COOP_LOCAL_ONLINE` | Two-player co-op switch puzzle playable in local splitscreen or loopback online session (#3036). |
| `CARD_DECKBUILDER` | Card deckbuilder with 18 starter cards, 3 encounters, path map, card shop, and boss (#3038). |
| `FARMING_LIFE_SIM` | Farming life sim with 24 plots, 3 seed types, watering can, shipping box, and 2 NPC schedules (#3040). |

## `PseudoLocEngine.Profile`

Paket `de.swfdtf.tools`. Pseudolokalisierungs-Profil mit Locale-Kennung, Präfix-Kürzel, Längenfaktor in Prozent und Füllzeichen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DE_EXPANSION` | Expansions-Simulation: `de-PSEUDO`, +35 %. |
| `ACCENTED` | Diakritika-Stress: `acc-PSEUDO`, +20 %. |
| `CJK_FULLWIDTH` | CJK-Vollbreite: `ja-PSEUDO`, +30 %. |
| `RTL_MIRROR` | RTL-Simulation: `ar-PSEUDO`, +30 %. |

## `RoadSplineEditor.Mode`

Paket `de.swfdtf.tools`. Interpolationsart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CATMULL_ROM` | Zentripetaler Catmull-Rom-Spline. |
| `HERMITE` | Kubischer Hermite-Spline mit (optional) eigenen Tangenten. |

## `RpgBalancePreview.ImbalanceKind`

Paket `de.swfdtf.tools`. Art einer rechnerisch erkannten Balance-Unwucht.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ZERO_DAMAGE_HERO_HIT` | Held verursacht 0 Schaden pro Treffer — Gegner ist im regulären Kampf unbesiegbar. |
| `UNWINNABLE_DAMAGE_CURVE` | Gegner besiegt den Helden schneller, als der Held den Gegner besiegen kann. |
| `ZERO_DAMAGE_ENEMY_HIT` | Gegner verursacht 0 Schaden pro Treffer — Begegnung stellt keine Bedrohung dar. |

## `SavegameFuzzCorpus.Format`

Paket `de.swfdtf.tools`. Format eines Testfalls.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KSAV` | GZIP-komprimiertes JSON (`.ksav`). |
| `KSTATE_V2` | Binäres `KST2`-Containerformat. |

## `ScenePacingDashboard.Column`

Paket `de.swfdtf.tools`. Sortierspalte.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SCRIPT` | Dateiname aufsteigend. |
| `WORDS` | Wortzahl absteigend. |
| `CHOICE_DENSITY` | Choice-Dichte aufsteigend. |
| `MINUTES` | Spieldauer absteigend. |
| `VOICE` | Voice-Abdeckung aufsteigend. |
| `ASSET_BYTES` | Asset-Größe absteigend. |
| `CHOICE_DISTANCE` | Längste Strecke ohne Menü absteigend. |

## `ScopedSearchReplace.Mode`

Paket `de.swfdtf.tools`. Suchbereich.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DIALOGUE_ONLY` | Nur angezeigter Dialogtext. |
| `CODE_ONLY` | Nur Code außerhalb von Zeichenketten und Kommentaren. |
| `COMMENTS` | Nur Kommentare. |
| `LABEL` | Alles innerhalb eines bestimmten Labels. |

## `ScriptFlowGraphExporter.EdgeKind`

Paket `de.swfdtf.tools`. Kind of directed control-flow transition in a `FlowGraph`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JUMP` | Direct `jump` statement or screen `Jump(...)` action. |
| `CALL` | Subroutine `call` statement or screen `Call(...)` action. |
| `MENU` | Choice branch inside a `menu` block. |
| `MENU_TIMEOUT` | Automatic timeout branch on a `menu` block. |
| `ENTRY` | Synthetic entry edge targeting the project's entry label. |

## `ShaderGraphDiffView.ChangeKind`

Paket `de.swfdtf.tools`. Änderungskategorie eines Knotens oder einer Verbindung mit zugehöriger Studio-Markierungsfarbe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNCHANGED` | Unverändert zwischen Basis- und Zielrevision. |
| `ADDED` | In der Zielrevision neu hinzugefügt. |
| `REMOVED` | Gegenüber der Basisrevision entfernt. |
| `MODIFIED` | Knoten-Eigenschaften (Typ, Ports oder Werte) geändert. |

## `ShaderGraphDocument.PortType`

Paket `de.swfdtf.tools`. Typ eines Ports.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOAT1` | Skalar. |
| `FLOAT2` | Zweikomponentiger Vektor. |
| `FLOAT3` | Dreikomponentiger Vektor. |
| `FLOAT4` | Vierkomponentiger Vektor. |
| `TEXTURE2D` | 2D-Textur. |
| `SAMPLER` | Texturabtaster. |

## `SkeletonImporter.SourceFormat`

Paket `de.swfdtf.tools`. Erkanntes Quellformat.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GLTF` | glTF 2.0 JSON mit eingebetteten Puffern. |
| `GLB` | glTF 2.0 Binärcontainer. |
| `FBX_BINARY` | FBX-Binärformat (7.x). |

## `StandaloneBuilder.ExportProfile`

Paket `de.swfdtf.tools`. Target export profile for Standalone packaging (`#0126`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WINDOWS` | Windows desktop distribution profile. |
| `MACOS` | macOS desktop distribution profile requiring `-XstartOnFirstThread`. |
| `LINUX` | Linux desktop distribution profile. |
| `DEBUG` | Diagnostic debug profile enabling assertions and verbose logging. |
| `RELEASE` | Optimized release profile. |

## `StateWatchHistory.Change`

Paket `de.swfdtf.tools`. Änderungsart mit Anzeigefarbe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ADDED` | Neu (grün). |
| `MODIFIED` | Geändert (gelb). |
| `REMOVED` | Entfernt (rot). |

## `StoryDecision.Kind`

Paket `de.swfdtf.tools`. Art der Entscheidung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CHOICE` | Menüauswahl. |
| `INPUT` | Texteingabe. |
| `TIMEOUT` | Ablauf eines Menü-Zeitlimits. |

## `StoryGraphStructuralDiff.ChangeKind`

Paket `de.swfdtf.tools`. Art einer Änderung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NODE_ADDED` | Knoten neu hinzugefügt. |
| `NODE_REMOVED` | Knoten entfernt. |
| `NODE_KIND_CHANGED` | Knoten mit gleichem Schlüssel, aber anderer Art (Szene oder Verschmelzung). |
| `EDGE_ADDED` | Kante neu hinzugefügt. |
| `EDGE_REMOVED` | Kante entfernt. |
| `EDGE_REROUTED` | Kante mit gleicher Identität, aber anderem Ziel. |

## `StoryPlaythroughFuzzer.Strategy`

Paket `de.swfdtf.tools`. Auswahlstrategie für ausgehende Kanten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MONTE_CARLO` | Gleichverteilte Zufallswahl unter den ausgehenden Kanten. |
| `COVERAGE_GUIDED` | Bevorzugt die bisher am seltensten besuchte Kante (Coverage-Guided). |

## `Studio3DInspectorService.GizmoAxis`

Paket `de.swfdtf.tools`. Gizmo translation axis for 3D prop dragging in Studio.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `X` | World X axis. |
| `Y` | World Y axis. |
| `Z` | World Z axis. |

## `StudioAuthoringToolkit.ScreenAspectPreset`

Paket `de.swfdtf.tools`. Target aspect ratio presets supported by the Studio Screen preview simulator (`#0123`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RATIO_16_9` | Standard 16:9 widescreen (`1920x1080`). |
| `RATIO_16_10` | Tall 16:10 laptop/tablet viewport (`1920x1200`). |
| `RATIO_4_3` | Classic 4:3 viewport (`1600x1200`). |
| `RATIO_21_9` | Ultrawide 21:9 cinema viewport (`2560x1080`). |

## `StudioTutorialOverlay.Panel`

Paket `de.swfdtf.tools`. Studio-Bereiche, über denen markiert wird.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EDITOR` | Skript-Editor. |
| `SCENE_CANVAS` | Szene-Canvas. |
| `INSPECTOR` | Inspector. |

## `StudioTutorialOverlay.StudioEventType`

Paket `de.swfdtf.tools`. Ereignisarten, die das Studio meldet.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FILE_OPENED` | Eine Datei wurde im Editor geöffnet. |
| `TEXT_EDITED` | Text im Editor wurde geändert. |
| `SCENE_NODE_SELECTED` | Ein Knoten im Szene-Canvas wurde ausgewählt. |
| `SCENE_NODE_MOVED` | Ein Knoten wurde verschoben. |
| `INSPECTOR_FIELD_EDITED` | Ein Inspector-Feld wurde geändert. |
| `PROJECT_RUN` | Das Projekt wurde im Live-Fenster gestartet. |

## `StudioUndockedWindowManager.DockablePanel`

Paket `de.swfdtf.tools`. Studio tool panels eligible for multi-monitor undocking.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOW_GRAPH` | Interactive Story Flow Graph panel. |
| `LIVE_VARIABLES` | Live StateStore / Persistent variable inspector panel. |
| `SCRIPT_LINTER` | Project lint diagnostics panel. |
| `CONSOLE` | Engine log and live Java evaluation console panel. |

## `StudioWindowController.StudioView`

Paket `de.swfdtf.tools`. Active top-level Studio view in Window A.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MAIN_MENU` | Project Hub / Main Menu showing engine &amp; project versions, New Project, and Recent Projects. |
| `WORKSPACE` | Full 3-column Studio IDE workspace with Explorer, Linter, Live Variables, and Console. |

## `SyncHazardTimeline.DiagnosticKind`

Paket `de.swfdtf.tools`. Kategorie einer Barrieren-Diagnose.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `REDUNDANT_DUPLICATE` | Doppelte oder durch eine unmittelbar vorherige Barriere bereits abgedeckte Barriere. |
| `NO_OP_BARRIER` | Barriere ohne Layoutwechsel und ohne relevante Stage-/Access-Masken. |
| `OVERLY_BROAD_STAGE` | Zu breite Pipeline-Stage-Maske (z. B. `ALL_COMMANDS`). |

## `TabularLocalizationBridge.Format`

Paket `de.swfdtf.tools`. Unterstützte Dateiformate.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CSV` | Komma-getrennt, UTF-8 mit BOM. |
| `TSV` | Tab-getrennt, UTF-8 mit BOM. |
| `XLSX` | Office Open XML, erstes Arbeitsblatt. |

## `TargetTriple.Arch`

Paket `de.swfdtf.tools`. Zielarchitektur.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AARCH64` | 64-Bit-ARM (Desktop-Bezeichnung). |
| `X86_64` | 64-Bit-x86. |
| `WASM32` | 32-Bit-WebAssembly. |
| `ARM64` | 64-Bit-ARM (Android-Bezeichnung). |

## `TargetTriple.Os`

Paket `de.swfdtf.tools`. Zielbetriebssystem.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MACOS` | macOS. |
| `LINUX` | Linux. |
| `WINDOWS` | Windows. |
| `WEB` | Browser (WebAssembly). |
| `ANDROID` | Android. |

## `TemplateBotRunner.BotAction`

Paket `de.swfdtf.tools`. Aktionskategorie des Bots.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MOVE` | Bewegungseingabe über `move_*`-Aktionen der Input-Map. |
| `COMBAT` | Kampfaktion (Grid-/Party-Modul oder eingebautes Duell). |
| `CARDS` | Kartenwahl im Deckbuilding-Modul. |
| `DIALOGUE` | Dialog fortsetzen bzw. Menüoption wählen. |
| `GENRE` | Sonstiger Befehl eines aktiven Genre-Moduls. |

## `TemplateValidationGate.Stage`

Paket `de.swfdtf.tools`. Prüfstufen in Ausführungsreihenfolge.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MANIFEST` | Manifest-v2-Schema. |
| `LINT` | Statische Skriptprüfung. |
| `ASSET_BUDGET` | Asset-Budgets laut Manifest. |
| `PLAYTHROUGH` | Deterministischer Headless-Playthrough. |
| `VPAK_ROUNDTRIP` | `.vpak`-Pack/Entpack-Roundtrip. |
| `SAVE_LOAD` | Save/Load-Invariante des Playthrough-Endzustands. |

## `TerrainSculptor.Falloff`

Paket `de.swfdtf.tools`. Gewichtskurve von der Pinselmitte (`t = 0`) zum Rand (`t = 1`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONSTANT` | Konstant 1 im ganzen Radius. |
| `LINEAR` | Linear fallend. |
| `SMOOTH` | Glatt (`smoothstep`). |
| `SPHERICAL` | Kuppelförmig (`sqrt(1 − t²)`). |
| `SHARP` | Spitz (`(1 − t)²`). |

## `TerrainSculptor.Mode`

Paket `de.swfdtf.tools`. Pinselart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RAISE` | Hebt das Gelände an. |
| `LOWER` | Senkt das Gelände ab. |
| `SMOOTH` | Mischt gegen den 3×3-Mittelwert. |
| `FLATTEN` | Mischt gegen eine feste Zielhöhe. |
| `RAMP` | Mischt gegen eine geneigte Ebene durch die Pinselmitte. |
| `NOISE` | Addiert deterministisches Wertrauschen. |

## `TexelDensityOverlay.DensityStatus`

Paket `de.swfdtf.tools`. Bewertung der Texeldichte eines Meshes relativ zum Zielwert.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNDER_DENSE` | Deutlich zu grob: Dichte kleiner als `target / outlierFactor`. |
| `OPTIMAL` | Innerhalb des zulässigen Bereichs `[target / outlierFactor, target * outlierFactor]`. |
| `OVER_DENSE` | Deutlich zu fein: Dichte größer als `target * outlierFactor`. |

## `TokenDiff.Kind`

Paket `de.swfdtf.tools`. Art eines Stücks.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SAME` | In beiden Texten. |
| `ADDED` | Nur im neuen. |
| `REMOVED` | Nur im alten. |

## `TranslationExportService.ExportFormat`

Paket `de.swfdtf.tools`. Supported localization interchange file formats.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PO` | GNU Gettext Portable Object format (`.po`). |
| `CSV` | RFC-4180 comma-separated spreadsheet format (`.csv`). |
| `XLIFF` | OASIS XLIFF 1.2 XML localization interchange format (`.xliff`). |

## `TranslationFuzzyIndex.Tier`

Paket `de.swfdtf.tools`. Match-Stufe eines Vorschlags.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IN_CONTEXT` | Quelltext und Kontext identisch (101 %). |
| `EXACT` | Quelltext identisch (100 %). |
| `FUZZY` | 75 bis 99 %. |
| `NO_MATCH` | Unter 75 %. |

## `TranslationStatusStore.Status`

Paket `de.swfdtf.tools`. Bearbeitungsstand.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DRAFT` | Entwurf. |
| `TRANSLATED` | Übersetzt. |
| `LQA_CHECKED` | Geprüft. |
| `LOCKED` | Gesperrt. |

## `TranslationWordCounter.Category`

Paket `de.swfdtf.tools`. Kategorie nach bester TM-Übereinstimmung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EXACT` | 100 % und besser. |
| `HIGH` | 95 bis 99 %. |
| `FUZZY` | 75 bis 94 %. |
| `NEW` | Unter 75 %. |

## `TurnTacticsStarter.HeroClass`

Paket `de.swfdtf.tools`. Heldenklasse mit Basiswerten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KNIGHT` | Nahkämpfer mit hoher Lebensenergie. |
| `ARCHER` | Fernkämpfer mit großer Reichweite. |
| `MAGE` | Magier mit hohem Schaden auf kurze Distanz. |

## `TurnTacticsStarter.Side`

Paket `de.swfdtf.tools`. Seite einer Einheit.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HERO` | Spielerseite. |
| `ENEMY` | Gegnerseite. |

## `UiLayoutAuditGate.FindingKind`

Paket `de.swfdtf.tools`. Art eines Layout-Befunds.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WIDGET_OVERLAP` | Zwei sichtbare Geschwister-Widgets überlappen sich. |
| `LABEL_TRUNCATION` | Ein Label-Text überschreitet die Innenfläche seines Widgets. |

## `VfxAssetDiff.ChangeKind`

Paket `de.swfdtf.tools`. Art einer festgestellten Änderung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HEADER_CHANGED` | Kopfdatenfeld geändert. |
| `MODULE_ADDED` | Modul hinzugefügt. |
| `MODULE_REMOVED` | Modul entfernt. |
| `PARAM_CHANGED` | Parameterwert innerhalb eines Moduls geändert. |

## `VisemeMapper.Viseme`

Paket `de.swfdtf.tools`. Mundstellungen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `A` | wie in „Vater“. |
| `E` | wie in „See“, auch ä. |
| `I` | wie in „nie“, auch y. |
| `O` | wie in „Ofen“, auch ö. |
| `U` | wie in „Uhr“, auch ü und w im Englischen. |
| `M` | geschlossene Lippen: m, b, p. |
| `REST` | Ruhe und übrige Konsonanten. |

## `VisemeTrackEditor.Mouth`

Paket `de.swfdtf.tools`. Mundform.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CLOSED` | Geschlossen. |
| `HALF` | Halb offen. |
| `OPEN` | Offen. |
| `SMILE` | Lächeln. |

## `VJavaLinter.Severity`

Paket `de.swfdtf.tools`. Diagnostic severity level emitted by `VJavaLinter`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ERROR` | Fatal issue blocking standalone builds or safe execution. |
| `WARNING` | Non-fatal diagnostic such as unreachable labels or undefined speaker IDs. |
| `INFO` | Informational hint such as unused symbols that does not fail `LintReport#isClean()`. |

## `VJavaSyntaxHighlighter.TokenType`

Paket `de.swfdtf.tools`. Highlight token categories for `.vjava` syntax elements.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KEYWORD` | Structural DSL keywords (`label`, `show`, `jump`, etc.). |
| `STRING` | Double- or single-quoted string literals. |
| `COMMENT` | Line comments (`//` or `#`). |
| `VARIABLE` | `$`-prefixed variable declarations or inline references. |
| `JAVA_BLOCK` | Embedded `@->{ ... }<<` native Java blocks. |
| `NUMBER` | Numeric literals. |
| `DEFAULT` | Unhighlighted source spans (identifiers, whitespace, punctuation). |

## `VoiceCodingCommands.Status`

Paket `de.swfdtf.tools`. Ergebnis-Status eines Sprachbefehls.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JUMPED` | Der Befehl ist erkannt und das Label wurde gefunden. |
| `LABEL_NOT_FOUND` | Der Befehl ist erkannt, aber das Label existiert nicht in der Datei. |
| `PARSE_FAILED` | Die Datei konnte nicht geparst werden, daher gibt es keine Sprungziele. |
| `NOT_RECOGNIZED` | Der Text entspricht keinem unterstützten Befehl. |

## `VoiceCueSheet.Order`

Paket `de.swfdtf.tools`. Sortierung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CHRONOLOGICAL` | Reihenfolge im Skript. |
| `BY_SPEAKER` | Nach Sprecher gruppiert, innerhalb chronologisch. |

## `Xliff21Bridge.SegmentState`

Paket `de.swfdtf.tools`. XLIFF-Segmentstatus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INITIAL` | Unübersetzt. |
| `TRANSLATED` | Übersetzt. |
| `REVIEWED` | Geprüft. |
| `FINAL` | Final. |

## `ZstdAssetDictionaries.AssetClass`

Paket `de.swfdtf.tools`. Asset-Klasse mit eigenem Wörterbuch.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VJAVA` | vJava-Skripte. |
| `JSON` | Dialog-JSONs und UI-Layouts. |

## `AccessibilityRole`

Paket `de.swfdtf.ui`. Plattformneutrale Barrierefreiheits-Rolle eines `UiNode` (`#1827`); die Backends von `NativeAccessibilityBackends` übersetzen sie in `AXRole`, UIA-`ControlType` bzw. AT-SPI-Rollen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WINDOW` | Fenster bzw. Screen. |
| `GROUP` | Gruppierender Container. |
| `BUTTON` | Schaltfläche. |
| `CHECKBOX` | Ankreuzfeld oder Kippschalter. |
| `SLIDER` | Schieberegler. |
| `TEXT_FIELD` | Texteingabefeld. |
| `STATIC_TEXT` | Statischer Text. |
| `PROGRESS` | Fortschrittsanzeige. |
| `LIST` | Auswahlliste. |
| `LIST_ITEM` | Listeneintrag. |
| `COMBO_BOX` | Aufklappliste. |
| `TAB_LIST` | Reiter-Container. |
| `IMAGE` | Bild bzw. Bildschaltfläche ohne Text. |

## `AccessibilitySimulatorToolbar.Mode`

Paket `de.swfdtf.ui`. Simulationsmodus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Ohne Filter. |
| `PROTANOPIA` | Rotblindheit. |
| `DEUTERANOPIA` | Grünblindheit. |
| `TRITANOPIA` | Blaublindheit. |
| `BLUR` | Unschärfe. |
| `MONOCHROME` | Graustufen. |
| `HIGH_CONTRAST` | Hoher Kontrast. |

## `ActionGlyphResolver.DeviceFamily`

Paket `de.swfdtf.ui`. Gerätefamilie des zuletzt benutzten Eingabegeräts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KEYBOARD_MOUSE` | Tastatur und Maus. |
| `XBOX` | Xbox-Controller. |
| `PLAYSTATION` | PlayStation-Controller (DualShock/DualSense). |
| `NINTENDO` | Nintendo-Controller. |
| `STEAM_DECK` | Steam Deck (Rückgriffe L4/L5/R4/R5). |
| `GENERIC_PAD` | Sonstiges Gamepad. |
| `TOUCH` | Touchscreen. |

## `AnchorConstraints.Edge`

Paket `de.swfdtf.ui`. Kante oder Mitte eines Ziels bzw. des verankerten Kindes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Linke Kante. |
| `CENTER_X` | Waagerechte Mitte. |
| `RIGHT` | Rechte Kante. |
| `TOP` | Obere Kante. |
| `CENTER_Y` | Senkrechte Mitte. |
| `BOTTOM` | Untere Kante. |

## `AnchoredPopoverOverlay.Side`

Paket `de.swfdtf.ui`. Seite des Ziels.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BOTTOM` | Darunter. |
| `TOP` | Darüber. |
| `RIGHT` | Rechts. |
| `LEFT` | Links. |

## `AnimationTrack.Clock`

Paket `de.swfdtf.ui`. Zeitquelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GAME` | Spielzeit (`dt` des Screens, pausiert mit dem Spiel). |
| `REAL` | Realzeit. |

## `AnimationTrack.LoopMode`

Paket `de.swfdtf.ui`. Wiederholungsart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Einmal; am Ende stehen bleiben. |
| `LOOP` | Von vorn. |
| `PINGPONG` | Vor und zurück. |

## `AnimationTrack.Property`

Paket `de.swfdtf.ui`. Animierbare Eigenschaft.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OPACITY` | Deckkraft. |
| `SCALE` | Skalierung. |
| `TRANSLATE_X` | Verschiebung in x. |
| `TRANSLATE_Y` | Verschiebung in y. |
| `ROTATE` | Drehung in Grad. |
| `COLOR` | Farbe als `0xRRGGBB`. |

## `AsyncImageStreamer.State`

Paket `de.swfdtf.ui`. Zustand eines Bildes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOADING` | Angefordert oder in Dekodierung bzw. wartet auf VRAM-Platz. |
| `READY` | Textur ist hochgeladen und zeichenbar. |
| `FAILED` | Dekodierung oder Upload ist fehlgeschlagen. |

## `AudioSpectrumHudWidget.Style`

Paket `de.swfdtf.ui`. Darstellung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BARS` | Balken vom unteren Rand. |
| `WAVEFORM` | Symmetrisch um die Mittellinie (Sprachausgabe). |

## `CalibrationWizardScreen.Step`

Paket `de.swfdtf.ui`. Schritte des Assistenten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `REST` | Controller ruht. |
| `SWEEP` | Volle Kreise. |
| `TUNE` | Nachstellen und speichern. |

## `CameraRail.Kind`

Paket `de.swfdtf.ui`. Kurventyp.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CATMULL_ROM` | Glatt durch alle Stützpunkte. |
| `BEZIER` | Kubisch mit freien Anfassern je Stützpunkt. |

## `CaptionStylePresetsBar.Preset`

Paket `de.swfdtf.ui`. Vorgabe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CINEMA_SHADOW` | Weiße Schrift mit Schatten ohne Kasten. |
| `BAND` | Durchscheinendes Band. |
| `BOX` | Deckender Kasten. |
| `HIGH_CONTRAST` | Gelb auf Schwarz. |

## `CodeMinimap.MarkerKind`

Paket `de.swfdtf.ui`. Art einer Markierung; spätere Werte überdecken frühere in derselben Spur.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GIT_ADDED` | Hinzugefügte Zeile (linke Spur). |
| `GIT_MODIFIED` | Geänderte Zeile (linke Spur). |
| `GIT_DELETED` | Gelöschte Zeile (linke Spur). |
| `WARNING` | Linter-Warnung (rechte Spur). |
| `BREAKPOINT` | Breakpoint (rechte Spur). |
| `ERROR` | Linter-Fehler (rechte Spur). |

## `ColorPickerDock.Format`

Paket `de.swfdtf.ui`. Kopierformat.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HEX_ARRAY` | JSON-Array aus Hex-Werten. |
| `CSS` | CSS `linear-gradient`. |
| `THEME_TOKENS` | `--gradient-n`-Token für `UiThemeTokenSheet`. |

## `ColorPickerDock.Harmony`

Paket `de.swfdtf.ui`. Farbharmonie.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `COMPLEMENT` | Komplementär. |
| `TRIAD` | Triade. |
| `ANALOGOUS` | Analog. |

## `CompassBarWidget.MarkerKind`

Paket `de.swfdtf.ui`. Art eines Markers (bestimmt die Farbe).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WAYPOINT` | Wegpunkt. |
| `NPC` | Nicht-Spieler-Figur. |

## `ControlsScreen.Category`

Paket `de.swfdtf.ui`. Binding category filter.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ALL` | Show all binding categories. |
| `KEYBOARD` | Keyboard bindings only. |
| `MOUSE` | Mouse bindings only. |
| `GAMEPAD` | Gamepad bindings only. |

## `CsvTableModel.CellType`

Paket `de.swfdtf.ui`. Spaltentyp.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TEXT` | Beliebiger Text. |
| `INTEGER` | Ganzzahl im 64-Bit-Bereich. |
| `DECIMAL` | Endliche Dezimalzahl mit Punkt. |

## `DataTableWidget.ColumnType`

Paket `de.swfdtf.ui`. Datentyp einer Spalte.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NUMBER` | Numerisch sortiert. |
| `TEXT` | Lexikografisch sortiert. |

## `DialogueToneWheelWidget.Tone`

Paket `de.swfdtf.ui`. Haltung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DIPLOMATIC` | Diplomatisch: Waage. |
| `DIRECT` | Direkt: Pfeil. |
| `HUMOROUS` | Humorvoll: Lachen. |
| `SKEPTICAL` | Skeptisch: schiefer Mund. |

## `DirectionalAudioRadarHud.Category`

Paket `de.swfdtf.ui`. Geräuschart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FOOTSTEPS` | Schritte (Icon: zwei Punkte). |
| `ALARM` | Alarm (Icon: Ausrufezeichen). |
| `DOOR` | Tür (Icon: Rahmen). |
| `SPEECH` | Sprache (Icon: drei Balken). |
| `EXPLOSION` | Explosion (Icon: Stern). |

## `DockLayoutEngine.DockSide`

Paket `de.swfdtf.ui`. Seite, an die ein Panel relativ zu einem Tab-Container angedockt wird.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CENTER` | Als zusätzlicher Reiter im Ziel-Container. |
| `LEFT` | Links neben dem Ziel. |
| `RIGHT` | Rechts neben dem Ziel. |
| `TOP` | Über dem Ziel. |
| `BOTTOM` | Unter dem Ziel. |

## `DockLayoutManager.Zone`

Paket `de.swfdtf.ui`. Andockzone relativ zur Mittelfläche.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NORTH` | Oben. |
| `SOUTH` | Unten. |
| `EAST` | Rechts. |
| `WEST` | Links. |

## `DragItem.DropFeedback`

Paket `de.swfdtf.ui`. Rückmeldung am Ziel während eines Zugs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Kein Zug darüber. |
| `ALLOWED` | Ablage möglich. |
| `FORBIDDEN` | Ablage verboten. |

## `EasingCurveEditorWidget.Mode`

Paket `de.swfdtf.ui`. Vorschauart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BEZIER` | Bezierkurve. |
| `SPRING` | Feder. |

## `EditorKeymap.Mode`

Paket `de.swfdtf.ui`. Vim-Modus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NORMAL` | Befehle. |
| `INSERT` | Texteingabe. |
| `VISUAL` | Auswahl. |
| `EX` | Ex-Befehlszeile. |

## `EditorKeymap.Style`

Paket `de.swfdtf.ui`. Belegung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DEFAULT` | Standard. |
| `VIM` | Vim. |
| `EMACS` | Emacs. |

## `EquipmentDollWidget.Slot`

Paket `de.swfdtf.ui`. Slot-Typ.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HEAD` | Kopf. |
| `CHEST` | Brust. |
| `WEAPON` | Waffe. |
| `SHIELD` | Schild. |
| `LEGS` | Beine. |
| `FEET` | Füße. |

## `FlexLayoutSolver.Align`

Paket `de.swfdtf.ui`. `align-items` bzw. `align-self`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AUTO` | Nur für `align-self`: übernimmt `align-items` des Containers. |
| `FLEX_START` | Am Querachsen-Anfang. |
| `FLEX_END` | Am Querachsen-Ende. |
| `CENTER` | Zentriert. |
| `STRETCH` | Auf Zeilenhöhe strecken (nur bei `auto`-Quergröße). |

## `FlexLayoutSolver.AlignContent`

Paket `de.swfdtf.ui`. `align-content`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLEX_START` | Zeilen am Querachsen-Anfang. |
| `FLEX_END` | Zeilen am Querachsen-Ende. |
| `CENTER` | Zeilen zentriert. |
| `SPACE_BETWEEN` | Freiraum zwischen den Zeilen. |
| `SPACE_AROUND` | Freiraum um jede Zeile. |
| `SPACE_EVENLY` | Gleicher Freiraum überall. |
| `STRETCH` | Freiraum gleichmäßig auf die Zeilen verteilen (`normal`). |

## `FlexLayoutSolver.Direction`

Paket `de.swfdtf.ui`. `flex-direction`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ROW` | Hauptachse horizontal, links nach rechts. |
| `ROW_REVERSE` | Hauptachse horizontal, rechts nach links. |
| `COLUMN` | Hauptachse vertikal, oben nach unten. |
| `COLUMN_REVERSE` | Hauptachse vertikal, unten nach oben. |

## `FlexLayoutSolver.Justify`

Paket `de.swfdtf.ui`. `justify-content`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLEX_START` | Am Hauptachsen-Anfang. |
| `FLEX_END` | Am Hauptachsen-Ende. |
| `CENTER` | Zentriert. |
| `SPACE_BETWEEN` | Freiraum zwischen den Elementen. |
| `SPACE_AROUND` | Freiraum um jedes Element (halber Rand). |
| `SPACE_EVENLY` | Gleicher Freiraum überall. |

## `FlexLayoutSolver.Wrap`

Paket `de.swfdtf.ui`. `flex-wrap`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NOWRAP` | Einzeilig. |
| `WRAP` | Mehrzeilig, Zeilen in Querrichtung vorwärts. |
| `WRAP_REVERSE` | Mehrzeilig, Zeilen in Querrichtung rückwärts. |

## `FontPairingTester.Level`

Paket `de.swfdtf.ui`. WCAG-Stufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FAIL` | Nicht erreicht. |
| `AA` | AA. |
| `AAA` | AAA. |

## `GamepadChordHintBar.Modifier`

Paket `de.swfdtf.ui`. Modifikatortaste.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LB` | Linke Schultertaste. |
| `LT` | Linker Trigger. |

## `GridLayoutSolver.Kind`

Paket `de.swfdtf.ui`. Art einer Track-Grenze.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FIXED` | Feste Länge in Pixeln. |
| `PERCENT` | Prozent der Containergröße (nur bei definiter Größe, sonst `auto`). |
| `AUTO` | Inhaltsbasiert. |
| `FLEX` | Flexibler Anteil (`fr`, nur als Maximum). |

## `HoverPreviewResolver.Kind`

Paket `de.swfdtf.ui`. Art eines Ziels.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IMAGE` | Bild. |
| `AUDIO` | Audiodatei. |
| `CHARACTER` | Charakterkarte. |
| `LABEL` | Label-Zusammenfassung. |

## `LockScrollLink.Mode`

Paket `de.swfdtf.ui`. Kopplungsart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LINE` | Fester Abstand der Zeilennummern. |
| `ANCHOR` | Übereinstimmende Anker. |

## `LoudnessAuditPanel.Column`

Paket `de.swfdtf.ui`. Sortierspalte.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FILE` | Dateiname. |
| `LUFS` | Lautheit. |
| `PEAK` | True Peak. |

## `MotionSensitivityMatrix.Effect`

Paket `de.swfdtf.ui`. Einzeln abwählbare Bewegungsarten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STAGE_SHAKE` | Bühnen-Erschütterung. |
| `UI_PARALLAX` | Parallaxe der Oberfläche. |
| `AUTO_SCROLL` | Selbsttätiges Scrollen. |
| `SPRING_OVERSHOOT` | Überschwingen von UI-Federn. |

## `MultiModeCommandPalette.Mode`

Paket `de.swfdtf.ui`. Palettenmodus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `COMMAND` | Befehle. |
| `SYMBOL` | Symbole und Labels. |
| `LINE` | Zeilensprung. |
| `ASSET` | Asset-Tags. |

## `MultiMonitorWindowManager.SharedKind`

Paket `de.swfdtf.ui`. Art einer geteilten Ressource.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TEXTURE` | Textur (z. B. Panel-Inhalt, Icon-Atlas). |
| `VERTEX_BUFFER` | Vertex-Puffer. |
| `FONT_ATLAS` | Font-Atlas-Textur. |

## `MusicMoodCaptionBadge.Edge`

Paket `de.swfdtf.ui`. Bildschirmrand.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TOP` | Oben. |
| `BOTTOM` | Unten. |

## `NineSliceEdgeEditorWidget.Edge`

Paket `de.swfdtf.ui`. Schnittlinie.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Links. |
| `TOP` | Oben. |
| `RIGHT` | Rechts. |
| `BOTTOM` | Unten. |

## `OneHandedAccessibilityMode.Side`

Paket `de.swfdtf.ui`. Bildschirmseite.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Links. |
| `RIGHT` | Rechts. |

## `OnScreenVirtualKeyboard.InputMode`

Paket `de.swfdtf.ui`. Eingabeart mit Controller.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GRID` | Tastenraster (Touch, Maus, Steuerkreuz). |
| `DAISYWHEEL` | Zwei-Stick-Daisywheel. |

## `OnScreenVirtualKeyboard.Layout`

Paket `de.swfdtf.ui`. Belegung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `QWERTZ` | Deutsch. |
| `QWERTY` | Englisch. |
| `KANA` | Hiragana. |

## `OnScreenVirtualKeyboard.Shift`

Paket `de.swfdtf.ui`. Umschaltzustand.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OFF` | Klein. |
| `ONCE` | Nur nächstes Zeichen groß. |
| `LOCK` | Feststellen. |

## `PhotoModeHudScreen.Border`

Paket `de.swfdtf.ui`. Bildrahmen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Keiner. |
| `PASSEPARTOUT` | Weißes Passepartout. |
| `CINEMA` | Kinobalken oben und unten. |

## `PhotoModeHudScreen.Filter`

Paket `de.swfdtf.ui`. Farbfilter.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Unverändert. |
| `MONO` | Schwarzweiß. |
| `SEPIA` | Sepia. |
| `WARM` | Warm. |

## `PlatformAccessibilityBridge.PlatformAction`

Paket `de.swfdtf.ui`. Aktion einer Hilfstechnologie.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FOCUS` | Fokus setzen. |
| `PRESS` | Standardaktion (`AXPress`, UIA `Invoke`, AT-SPI `doAction(0)`). |
| `INCREMENT` | Wert erhöhen (`AXIncrement`). |
| `DECREMENT` | Wert verringern (`AXDecrement`). |

## `PlatformAccessibilityBridge.Politeness`

Paket `de.swfdtf.ui`. Dringlichkeit einer Ansage bzw. Live-Region.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `POLITE` | Ansage nach laufender Ausgabe (`aria-live=polite`). |
| `ASSERTIVE` | Unterbricht die laufende Ausgabe (`aria-live=assertive`). |

## `ProjectSymbolIndex.Kind`

Paket `de.swfdtf.ui`. Symbolart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LABEL` | `label`. |
| `CHARACTER` | `define x = Character(…)`. |
| `SCREEN` | `screen`. |
| `TRANSFORM` | `transform`. |
| `ASSET` | `image`/`layeredimage`-Alias oder Asset-Datei. |

## `PseudoLocPreview.Mode`

Paket `de.swfdtf.ui`. Anzeigearten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OFF` | Originaltext. |
| `EXPANDED` | Akzente und 40 % länger. |
| `RTL` | Rechts-nach-links erzwungen. |

## `QuakeStyleDevConsole.Level`

Paket `de.swfdtf.ui`. Art einer Zeile; bestimmt Farbe und Filter.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OUTPUT` | Ausgabe eines Befehls, immer sichtbar. |
| `INFO` | Log: Hinweis. |
| `WARN` | Log: Warnung. |
| `ERROR` | Log: Fehler. |

## `QuestJournalViewModel.Category`

Paket `de.swfdtf.ui`. Journal-Kategorie.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ACTIVE` | Laufende Quests. |
| `COMPLETED` | Abgeschlossene Quests. |
| `FAILED` | Gescheiterte Quests. |

## `ReadingModeController.Typeface`

Paket `de.swfdtf.ui`. Gewählte Schriftprofile des Lesemodus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SERIF` | Serifenschrift für Fließtext. |
| `DYSLEXIC` | Dyslexie-freundliche Schrift. |
| `SPACED` | Serifenlose Schrift mit weiterem Zeilenabstand. |

## `SaveLoadScreen.FilterTab`

Paket `de.swfdtf.ui`. Slot filter category tab.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MANUAL` | Manual option. |
| `QUICK` | Quick option. |
| `AUTO` | Auto option. |

## `SaveLoadScreen.Mode`

Paket `de.swfdtf.ui`. Active interaction mode.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SAVE` | Save option. |
| `LOAD` | Load option. |

## `SceneTimeline.TrackKind`

Paket `de.swfdtf.ui`. Art einer Spur.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CHARACTER` | Charakter. |
| `CAMERA` | Kamera. |
| `AUDIO` | Audio-Cue. |
| `LIGHT` | Licht. |
| `SAY` | Say-Segment. |

## `SparklineAndRadarChartWidget.Mode`

Paket `de.swfdtf.ui`. Darstellung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SPARKLINE` | Linie mit Fläche. |
| `RADAR` | Spinnennetz. |

## `SpatialFocusNavigator.Direction`

Paket `de.swfdtf.ui`. Navigationsrichtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UP` | Nach oben. |
| `DOWN` | Nach unten. |
| `LEFT` | Nach links. |
| `RIGHT` | Nach rechts. |

## `SpatialUiAudioCueEngine.Kind`

Paket `de.swfdtf.ui`. Art der Bedienung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HOVER` | Zeiger oder Fokus erreicht ein Widget. |
| `CLICK` | Aktivierung. |
| `SCROLL` | Scrollrad. |
| `TICK` | Reglerschritt. |
| `OPEN` | Modaler Screen öffnet sich. |

## `SpeakerCaptionStyler.Direction`

Paket `de.swfdtf.ui`. Anzeige der Sprecherrichtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Sprecher links im Bild: `<Name`. |
| `RIGHT` | Sprecher rechts im Bild: `Name>`. |
| `NONE` | Mittig oder unbekannt: kein Pfeil. |

## `SplitNode.Orientation`

Paket `de.swfdtf.ui`. Teilungsrichtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HORIZONTAL` | Kinder nebeneinander (vertikaler Splitter-Griff). |
| `VERTICAL` | Kinder übereinander (horizontaler Splitter-Griff). |

## `SplitPaneWidget.Orientation`

Paket `de.swfdtf.ui`. Teilungsrichtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HORIZONTAL` | Panels nebeneinander, vertikaler Divider. |
| `VERTICAL` | Panels übereinander, horizontaler Divider. |

## `SpringTransitionEngine.VisualState`

Paket `de.swfdtf.ui`. Visueller Interaktionszustand.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NORMAL` | Ruhezustand. |
| `HOVER` | Maus über dem Element. |
| `PRESSED` | Gedrückt. |
| `FOCUSED` | Fokussiert (Tastatur/Gamepad). |
| `DISABLED` | Deaktiviert. |

## `StatusPalette.Status`

Paket `de.swfdtf.ui`. Statusarten mit redundantem Symbol (7×7-Raster, `#` = gefüllt).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SUCCESS` | Erfolg: Haken. |
| `WARNING` | Warnung: Dreieck. |
| `ERROR` | Fehler: Kreuz. |
| `INFO` | Hinweis: i. |

## `StatusTelemetryBar.Badge`

Paket `de.swfdtf.ui`. Badge-Art.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GIT` | Git-Status. |
| `LINTER` | Linter-Zähler. |
| `PERFORMANCE` | Bildrate und Grafikspeicher. |
| `HOT_SWAP` | Hot-Swap-Status. |
| `INDEXING` | Indexierungs-Fortschritt. |

## `StatusVignetteOverlay.Status`

Paket `de.swfdtf.ui`. Zustand mit Farbe und Pulsfrequenz.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CRITICAL_HEALTH` | Kritische Gesundheit. |
| `POISON` | Vergiftet. |
| `FROST` | Frost. |

## `StealthAwarenessArcWidget.Level`

Paket `de.swfdtf.ui`. Wahrnehmungsstufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNAWARE` | Nichts bemerkt. |
| `SUSPICIOUS` | Misstrauisch. |
| `SEARCHING` | Sucht. |
| `ALERTED` | Alarmiert. |

## `StructuredQueryFilterBar.SpanKind`

Paket `de.swfdtf.ui`. Bedeutung eines eingefärbten Abschnitts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TEXT` | Freies Wort. |
| `FIELD` | Feldname. |
| `OPERATOR` | Operator. |
| `VALUE` | Wert. |
| `ERROR` | Fehlerhaftes Token. |

## `StudioCueService.Event`

Paket `de.swfdtf.ui`. Ereignis.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BUILD_FINISHED` | Build abgeschlossen. |
| `LINT_ERROR` | Linter-Fehler. |
| `BREAKPOINT_HIT` | Breakpoint erreicht. |

## `StudioPerspectiveManager.Perspective`

Paket `de.swfdtf.ui`. Die vier Perspektiven; die Reihenfolge entspricht den Kurzbefehlen 1 bis 4.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STORY` | Schreiben. |
| `DIRECTOR` | Inszenieren. |
| `DEBUGGER` | Fehlersuche. |
| `PROFILER` | Leistungsmessung. |

## `StudioRoleProfile`

Paket `de.swfdtf.ui`. Produktionsrollen im Studio (`#1333`): ausgeblendete Docking-Panels, standardmäßig aktive Linter-Regeln und bevorzugte Befehle der Command-Palette.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WRITER` | Autorinnen und Autoren. |
| `ARTIST` | Grafik. |
| `ENGINEER` | Technik. |
| `QA` | Qualitätssicherung. |

## `SubtitleTrack.KaraokeKind`

Paket `de.swfdtf.ui`. Karaoke-Art einer Silbe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Kein Karaoke. |
| `K` | `\k`: Silbe springt zu Beginn auf die Füllfarbe. |
| `KF` | `\kf`/`\K`: Füllfarbe läuft während der Silbe von links nach rechts durch. |
| `KO` | `\ko`: wie `\k`, aber die Kontur erscheint erst zu Beginn der Silbe. |

## `TelemetryCornerHud.Corner`

Paket `de.swfdtf.ui`. Ecke.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TOP_LEFT` | Oben links. |
| `TOP_RIGHT` | Oben rechts. |
| `BOTTOM_LEFT` | Unten links. |
| `BOTTOM_RIGHT` | Unten rechts. |

## `ThemePalette.ThemeVariant`

Paket `de.swfdtf.ui`. Curated Studio &amp; UI color theme variants (`#0129`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DARK_SLATE` | Default KAGAYAKI Dark Slate palette. |
| `MIDNIGHT_HIGH_CONTRAST` | High-contrast dark palette for accessibility and bright studio rooms. |
| `DAYLIGHT` | Soft daylight palette for brightly lit workspaces. |

## `TimelineCues.Action`

Paket `de.swfdtf.ui`. Was ein Marker auslöst.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PLAY_SFX` | `play sfx`. |
| `SCREEN` | `screen`. |
| `EVENT` | Benutzerdefiniertes Signal. |

## `TransformGizmo.Handle`

Paket `de.swfdtf.ui`. Griffarten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MOVE` | Verschieben (Fläche). |
| `ROTATE` | Drehen (Griff über dem Pivot). |
| `SCALE` | Skalieren (Eckgriff). |
| `PIVOT` | Pivot-Punkt. |

## `UiAccessibilityAuditRunner.Severity`

Paket `de.swfdtf.ui`. Schwere eines Befunds.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CRITICAL` | Verstoß, der den CLI-Lauf scheitern lässt. |
| `WARNING` | Hinweis ohne Einfluss auf den Exit-Code. |

## `UiBindingExpression.Kind`

Paket `de.swfdtf.ui`. Art der Direktive.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BIND` | Reaktiv: folgt dem State. |
| `TWO_WAY` | Reaktiv in beide Richtungen. |
| `EXPR` | Einmalig beim Aufbau berechnet. |

## `UiBindingExpression.Type`

Paket `de.swfdtf.ui`. Statischer Typ eines Ausdrucks.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NUMBER` | Zahl. |
| `STRING` | Zeichenkette. |
| `BOOLEAN` | Wahrheitswert. |
| `UNKNOWN` | Nicht statisch bestimmbar. |

## `UiCanvasParticleSystem.Effect`

Paket `de.swfdtf.ui`. Art eines Ausbruchs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEVEL_UP` | Aufsteigende goldene Funken (Level-Up). |
| `CARD_GLITTER` | Kurzes Glitzern an Ort und Stelle (Karten). |
| `CONFETTI` | Fallendes Konfetti. |

## `UiEventReplayHarness.Type`

Paket `de.swfdtf.ui`. Ereignisart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MOVE` | Zeiger bewegt. |
| `DOWN` | Maustaste gedrückt. |
| `UP` | Maustaste losgelassen. |
| `SCROLL` | Mausrad. |
| `KEY` | Taste. |
| `CHAR` | Zeichen. |
| `FOCUS` | Fokus weiter (`code = 0`) oder zurück (`code = 1`). |
| `RESIZE` | Fenstergröße geändert. |

## `UiGestureRecognizer.Edge`

Paket `de.swfdtf.ui`. Rand, an dem eine Wischgeste beginnt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Links. |
| `RIGHT` | Rechts. |
| `TOP` | Oben. |
| `BOTTOM` | Unten. |

## `UiGestureRecognizer.Verdict`

Paket `de.swfdtf.ui`. Sieger der Arena.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNDECIDED` | Noch offen. |
| `SCROLL` | Der Scroll-Container erhält die Bewegung. |
| `ZOOM` | Zoom oder Drehung. |
| `EDGE_SWIPE` | Wischen vom Rand. |

## `UiLayoutDirection`

Paket `de.swfdtf.ui`. Schreib- und Layoutrichtung der Oberfläche (`#2634`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LTR` | Links nach rechts. |
| `RTL` | Rechts nach links (Arabisch, Hebräisch, Persisch, Urdu …). |

## `UiPolishAndServices.AdaptiveDialogueBoxCalculator.NameBoxAlignment`

Paket `de.swfdtf.ui`. Plaque alignment relative to character stage position.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Align speaker plaque left above left-stage characters. |
| `CENTER` | Align speaker plaque center above centered characters or narrator. |
| `RIGHT` | Align speaker plaque right above right-stage characters. |

## `UiPolishAndServices.InputDevicePromptFamily`

Paket `de.swfdtf.ui`. Active input device family controlling prompt glyphs (`#0411`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KEYBOARD` | Standard PC keyboard and mouse glyphs. |
| `XBOX` | Xbox / XInput controller glyphs. |
| `PLAYSTATION` | PlayStation controller glyphs. |
| `NINTENDO` | Nintendo Switch controller glyphs. |

## `UiPolishAndServices.UiCue`

Paket `de.swfdtf.ui`. UI audio cues routed by `UiSoundCueRouter` (`#0381`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HOVER` | Pointer or keyboard focus entered a widget. |
| `CLICK` | Button or menu option activated. |
| `BACK` | Screen closed or navigated back. |
| `SAVE` | Game progress saved to a slot. |

## `UiResponsive.Kind`

Paket `de.swfdtf.ui`. Art der Abfrage.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MEDIA` | Viewport-Abfrage. |
| `CONTAINER` | Abfrage der Elterncontainer-Fläche. |

## `UiStateStyles.Pseudo`

Paket `de.swfdtf.ui`. Unterstützte Pseudo-Klassen in aufsteigender Priorität.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HOVER` | Zeiger über dem Widget. |
| `FOCUS` | Widget hat den Fokus. |
| `FOCUS_VISIBLE` | Fokus per Tastatur oder Gamepad. |
| `CHECKED` | Checkbox oder Schalter ist an. |
| `INVALID` | Als ungültig markiert. |

## `VectorIcon`

Paket `de.swfdtf.ui`. Strich-Icons als Vektorpfade auf einem 24er-Raster (`#1357`). Gerastert wird mit analytischer Kantenglättung aus dem Abstandsfeld direkt in der Zielauflösung, nie durch Hochskalieren einer Bitmap.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HOME` | Startseite. |
| `NEW` | Neu. |
| `SAVE` | Speichern. |
| `LINT` | Prüfen. |
| `PLAY` | Abspielen. |
| `PAUSE` | Pause. |
| `RELOAD` | Neu laden. |
| `ARROW` | Mauszeiger (Cursor-Theme). |
| `HAND` | Zeigehand (Cursor-Theme). |
| `IBEAM` | Texteinfügemarke (Cursor-Theme). |

## `VirtualTouchOverlay.StickMode`

Paket `de.swfdtf.ui`. Verhalten des Sticks.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOATING` | Ursprung entsteht am Touch-Punkt innerhalb der Stick-Zone. |
| `FIXED` | Ursprung ist fest, der Stick ist nur nahe dem Ursprung greifbar. |

## `WindowSnapGrid.Edge`

Paket `de.swfdtf.ui`. Fensterkante.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LEFT` | Links. |
| `TOP` | Oben. |
| `RIGHT` | Rechts. |
| `BOTTOM` | Unten. |

## `WorldMapCanvasWidget.Layer`

Paket `de.swfdtf.ui`. Schaltbarer Layer.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TILES` | Kacheln. |
| `VECTOR` | Vektorlinien. |
| `PATH` | Pfad-Overlay. |
| `PINS` | Schnellreise und Markierungen. |

## `WorldProjectedFloatingText.Behind`

Paket `de.swfdtf.ui`. Verhalten für Punkte hinter der Kamera.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DISCARD` | Nicht zeigen. |
| `PIN_BOTTOM` | An den unteren Rand pinnen. |

## `CpuParticleListener.Kind`

Paket `de.swfdtf.vfx`. Art des Ereignisses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `COLLISION` | Aufprall auf eine Kollisionsebene. |
| `DEATH` | Ende der Lebensdauer. |

## `ParticleAttributeLayout.AttributeType`

Paket `de.swfdtf.vfx`. Typ eines benutzerdefinierten Partikel-Attributs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOAT` | Einzelner 32-Bit-Float (4 Bytes). |
| `VEC2` | 2D-Float-Vektor (8 Bytes). |
| `VEC3` | 3D-Float-Vektor (12 Bytes). |
| `VEC4` | 4D-Float-Vektor bzw. RGBA-Farbe (16 Bytes). |
| `INT` | Einzelner 32-Bit-Integer (4 Bytes). |

## `SubEmitterModule.Trigger`

Paket `de.swfdtf.vfx`. Auslösende Ereignisse.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BIRTH` | Partikel entsteht. |
| `DEATH` | Lebenszeit endet (auch durch Kollision). |
| `COLLISION` | Partikel unterschreitet die Kollisionsebene (und stirbt dabei). |

## `VfxModuleType`

Paket `de.swfdtf.vfx`. Katalog der Partikel-Module mit Stufe und typisiertem Parameterschema (`#4825`). Das Schema legt Namen, Typ, Standardwert und Reihenfolge der Parameter fest; die Reihenfolge ist zugleich die kanonische Reihenfolge in `.kagvfx`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SPAWN_RATE` | Kontinuierliche Rate in Partikeln je Sekunde. |
| `SPAWN_BURST` | Einmaliger Burst je Zyklus. |
| `INIT_LIFETIME` | Lebensdauer gleichverteilt in `[min, max]` Sekunden. |
| `INIT_POSITION_SPHERE` | Startposition gleichverteilt in einer Kugel. |
| `INIT_VELOCITY_CONE` | Startgeschwindigkeit in einem Kegel (Öffnungswinkel in Grad). |
| `INIT_SIZE` | Startgröße gleichverteilt. |
| `INIT_COLOR` | Startfarbe. |
| `UPDATE_GRAVITY` | Konstante Beschleunigung. |
| `UPDATE_DRAG` | Lineare Dämpfung je Sekunde. |
| `UPDATE_COLOR_OVER_LIFE` | Farbverlauf zur Endfarbe über die Lebensdauer. |
| `UPDATE_SIZE_OVER_LIFE` | Größenverlauf zum Endfaktor über die Lebensdauer. |
| `RENDER_SPRITE` | Kamerazugewandte Sprites. |
| `RENDER_RIBBON` | Bandspuren. |
| `RENDER_MESH` | Instanziierte Meshes. |

## `VfxParameterBinding.Target`

Paket `de.swfdtf.vfx`. Zielparameter einer laufenden CPU-Effekt-Instanz.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SPAWN_RATE` | Spawn-Rate in Partikeln pro Sekunde. |
| `SIZE_SCALE` | Multiplikative Größenskalierung. |
| `COLOR` | Multiplikative RGBA-Tönung. |

## `VfxParamType`

Paket `de.swfdtf.vfx`. Typ eines Modulparameters (`#4825`); bestimmt die JSON-Kodierung in `.kagvfx`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOAT` | 32-Bit-Gleitkommazahl (JSON-Zahl). |
| `INT` | 32-Bit-Ganzzahl (JSON-Zahl ohne Bruchteil). |
| `BOOL` | Wahrheitswert. |
| `VEC3` | Vektor `[x, y, z]`. |
| `COLOR` | Farbe `[r, g, b, a]`. |
| `STRING` | Zeichenkette (z. B. Textur-Pfad). |

## `VfxSimTarget`

Paket `de.swfdtf.vfx`. Simulationsziel eines Emitters (`#4825`, `#4826`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CPU` | Simulation auf der CPU in `VfxWorld`. |
| `GPU` | Simulation über ein `GpuParticleBackend`. |

## `VfxStage`

Paket `de.swfdtf.vfx`. Stufe eines Partikel-Moduls im Modul-Stack eines `EmitterAsset` (`#4825`). Die Deklarationsreihenfolge ist die einzig gültige Reihenfolge im Stack: alle `SPAWN`-Module vor allen `INIT`-Modulen, diese vor `UPDATE` und zuletzt `RENDER`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SPAWN` | Erzeugungsrate und Bursts. |
| `INIT` | Initialisierung neuer Partikel. |
| `UPDATE` | Simulation je Frame. |
| `RENDER` | Darstellung. |

## `AstronomyCycle.TwilightPhase`

Paket `de.swfdtf.world`. Dämmerungsphase nach Sonnenhöhe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DAY` | Sonne über dem Horizont. |
| `CIVIL` | Bürgerliche Dämmerung (0° bis −6°). |
| `NAUTICAL` | Nautische Dämmerung (−6° bis −12°). |
| `ASTRONOMICAL` | Astronomische Dämmerung (−12° bis −18°). |
| `NIGHT` | Nacht (unter −18°). |

## `BiomeClimateMap.Biome`

Paket `de.swfdtf.world`. Biome mit Whittaker-Prototyp (Temperatur, Niederschlag, Höhe; jeweils 0–1).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OCEAN` | Meer. |
| `TUNDRA` | Tundra. |
| `TAIGA` | Taiga. |
| `TEMPERATE_FOREST` | Gemäßigter Wald. |
| `GRASSLAND` | Grasland. |
| `DESERT` | Wüste. |
| `SAVANNA` | Savanne. |
| `RAINFOREST` | Tropischer Regenwald. |
| `MOUNTAIN` | Gebirge. |

## `OffMeshLink.Kind`

Paket `de.swfdtf.world`. Art der Spezialverbindung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JUMP` | Sprung über Gräben oder von Kanten. |
| `LADDER` | Leiter. |
| `ZIPLINE` | Seilrutsche. |
| `DOOR` | Tür. |

## `TileProjection.Mode`

Paket `de.swfdtf.world`. Projektionsmodus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ORTHOGONAL` | Rechteckraster. |
| `ISOMETRIC` | Isometrisches 2:1-Diamantraster, `x` nach rechts-unten, `y` nach links-unten. |
| `STAGGERED_ISOMETRIC` | Gestaffelt-isometrisch (Diamant-Kacheln in versetzten Zeilen). |
| `HEX_POINTY` | Hexagone mit Spitze nach oben, Odd-R-Offset. |
| `HEX_FLAT` | Hexagone mit flacher Oberkante, Odd-Q-Offset. |

## `WangTileSolver.Mode`

Paket `de.swfdtf.world`. Art der Randbedingung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EDGE` | Kanten-Farben in der Reihenfolge Nord, Ost, Süd, West. |
| `CORNER` | Ecken-Farben in der Reihenfolge Nordost, Südost, Südwest, Nordwest. |

## `WfcTile.Symmetry`

Paket `de.swfdtf.world`. Symmetrieklasse der Variantenableitung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Nur die Kachel selbst. |
| `ROTATE` | Die vier Drehungen (C4). |
| `D4` | Alle acht Elemente der Diedergruppe D4 (Drehungen und Spiegelungen). |

## `WorldGridCell.State`

Paket `de.swfdtf.world`. Streaming-Zustand einer Zelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNLOADED` | Nicht geladen. |
| `LOADING` | Abhängigkeiten und Zellnutzlast werden im Hintergrund geladen. |
| `LOADED` | Geladen, wartet auf (budgetierte) Aktivierung im Hauptthread. |
| `ACTIVATING` | Aktivierung läuft schrittweise im Hauptthread. |
| `ACTIVE` | Vollständig aktiv. |
| `FAILED` | Laden ist fehlgeschlagen. |

## `WorldSpace.Kind`

Paket `de.swfdtf.world`. Art eines Raums.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EXTERIOR` | Außenwelt. |
| `INTERIOR` | Gekapseltes Interior-Sublevel. |

## `StereoMode`

Paket `de.swfdtf.xr`. Stereo-Renderpfade des `StereoRenderer` (`#6024`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MONO` | Ein Auge, eine Ansicht (Referenz für Draw-Call-Vergleiche). |
| `MULTIVIEW` | `OVR_multiview2`: ein Draw-Call rendert beide Ebenen, Matrixwahl über `gl_ViewID_OVR`. |
| `LAYERED` | Layered-Rendering: ein instanzierter Draw-Call, `gl_Layer = gl_InstanceID % 2`. |
| `PER_EYE` | Naiver Rückfall: jedes Auge einzeln (doppelte Draw-Calls). |

## `XrPlayProfile`

Paket `de.swfdtf.xr`. Nutzungsprofil für XR-Sitzungen (`#6061`): bestimmt Standard-Augenhöhe, Bühnenabstand und sicheren Bewegungsradius.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SEATED` | Sitzende Nutzung; Bühne wird passend zur niedrigeren Augenhöhe abgesenkt. |
| `STANDING` | Stehende Nutzung auf fester Grundfläche. |
| `ROOM_SCALE` | Raumnutzung mit Bodenreferenz bei `y = 0`. |

## `XrReferenceSpace`

Paket `de.swfdtf.xr`. Referenzräume nach OpenXR `XrReferenceSpaceType` (`#6028`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STAGE` | Spielbereich: Ursprung auf dem Boden, wird von der Neuzentrierung nicht bewegt. |
| `LOCAL` | Sitzposition: Ursprung und Blickrichtung (nur Gierwinkel) der letzten Neuzentrierung. |
| `VIEW` | Kopffest: Ursprung und Orientierung des Kopfes. |

## `XrRoomPlane.Kind`

Paket `de.swfdtf.xr`. Art einer erkannten Raumfläche.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOOR` | Bodenfläche. |
| `TABLE` | Waagerechte Ablage oder Tischfläche. |
| `WALL` | Senkrechte Wandfläche. |
| `CEILING` | Deckenfläche. |

## `XrSceneComfortAnalyzer.Severity`

Paket `de.swfdtf.xr`. Schweregrad eines Komfortbefunds.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INFO` | Hinweis ohne akutes Risiko. |
| `WARNING` | Spürbares Risiko, sollte entschärft werden. |
| `CRITICAL` | Hohes Übelkeitsrisiko. |

## `XrSessionState`

Paket `de.swfdtf.xr`. Sitzungszustände nach OpenXR `XrSessionState` (`#6023`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNKNOWN` | Unbekannt bzw. noch nicht gemeldet. |
| `IDLE` | Sitzung angelegt, Laufzeit wartet. |
| `READY` | Laufzeit bereit; die Anwendung soll `xrBeginSession` aufrufen. |
| `SYNCHRONIZED` | Frame-Schleife mit der Laufzeit synchronisiert, nichts sichtbar. |
| `VISIBLE` | Inhalte sichtbar, aber ohne Eingabefokus. |
| `FOCUSED` | Inhalte sichtbar mit Eingabefokus. |
| `STOPPING` | Anwendung soll `xrEndSession` aufrufen. |
| `LOSS_PENDING` | Sitzung geht verloren (z. B. Gerät getrennt); Instanz neu aufbauen. |
| `EXITING` | Anwendung soll die Sitzung zerstören und beenden. |
