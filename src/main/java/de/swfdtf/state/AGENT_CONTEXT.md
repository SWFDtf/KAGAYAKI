# Package `de.swfdtf.state` — AGENT_CONTEXT

## Zweck des Pakets
Vollständige 4-Schichten-State-, Rollback-, Save/Load-, Verlaufs-, Meta-Progression- und Lokalisierungs-Architektur von KAGAYAKI (Meilenstein M3 + M4):
- **Tier 1 (Transient Runtime Session)**: `SessionState` (Sitzungsstart, Spielzeit, aktiver Save-Slot, Auto-Save-Zeitstempel, transiente Flags).
- **Tier 2 (Deterministic Rollback & Save Slots)**: `StateStore`, `Revertable<S>`, `RevertableMap<K, V>`, `RevertableList<E>`, `RevertableStateStore` (Checkpoints, Rollback/Roll-Forward, Branch-Trimming, `block_rollback`-Barrieren, `HistoryLog`-Jump-Back), `HistoryLog`, `SaveValueCodec` (typerhaltender Gson-Codec inkl. `__vjavaClass`-Rekonstruktion), `SaveSlotData` und `SaveManager` (atomare `.ksav`-GZIP-JSON-Dateien mit LWJGL-STB-PNG-Thumbnails, Quick-Save & rotierendem Auto-Save).
- **Tier 3 (Cross-Save Persistent Data)**: `PersistentAccess`, `SimplePersistentAccess`, `PersistentState` (atomare GZIP-JSON-Persistenz in `saves/persistent.dat`), `AchievementManager`, `GalleryManager` und `EndingsManager`.
- **Tier 4 (User Preferences & Live Localization)**: `PreferencesState` (`saves/preferences.json`), `TranslationEntry` und `LocalizationManager` (AST-freie `TranslationBlock`/`TranslationEntry`-Indizierung, Live-Sprachwechsel und `tl/<lang>/`-Asset-Auflösung).

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.graphics.stage3d`: 3D-Buehnenzustand (`Stage3D`, `Stage3DSnapshot`, `Stage3DBuiltins`).
- `de.swfdtf.math` (`Transform2D` in `RevertableMap`, `SaveValueCodec`; `ColorMatrix4f`, `Rect2f` in `SaveValueCodec`; `SplitMix64` in `DeterministicWorld`)
- `de.swfdtf.graphics` (`SceneController` in `SaveSlotData`)
- Externe Bibliotheken: `com.google.gson.*` (`PersistentState`, `PreferencesState`, `SaveManager`, `SaveValueCodec`), `org.lwjgl.stb.STBImageWrite` / `STBIWriteCallback` / `org.lwjgl.system.MemoryUtil` (`SaveManager`).

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `Romanizer` | `final class` | `#2767`: Kana und Hangul in Lateinschrift für die Lesespur. |
| `StateStore` | `interface` | Vertrag für den veränderbaren VN-Variablenspeicher (`state`) inklusive Typ-Coercion, Checkpoint-Snapshots (`snapshotMap`/`restoreMap`) und `blockRollback`-Sperre. |
| `PersistentAccess` | `interface` | Vertrag für globale, spielstandübergreifende Persistenz (`persistent`) für Variablen, gelesene Zeilen-IDs sowie freigeschaltete CGs, Musik-Tracks, Endings und Achievements. |
| `SimpleStateStore` | `class` | Thread-sichere In-Memory-Implementierung von `StateStore` (`LinkedHashMap` + `rollbackBlocked`-Flag) für leichtgewichtige M3-Laufzeiten und Unit-Tests. |
| `SimplePersistentAccess` | `class` | Thread-sichere In-Memory-Implementierung von `PersistentAccess` (`LinkedHashMap` + `LinkedHashSet`s) für leichtgewichtige M3-Laufzeiten und Unit-Tests. |
| `ReflectionAccess` | `final class` | Reflexionszugriff auf JDK und Android (ART): `tryOpen` (auf dem JDK `trySetAccessible`, auf ART ohne Module, nicht öffentliche Mitglieder von Plattformklassen bleiben gesperrt), `isRecord` auch für von D8 umgeschriebene Records. |
| `Revertable<S>` | `interface` | Generischer Vertrag für deterministische Snapshot-Erfassung (`captureState`) und -Wiederherstellung (`restoreState`). |
| `RevertableMap<K, V>` | `class` | `LinkedHashMap`-basierte `Revertable<Map<K, V>>`-Map mit zyklus- und tiefensicherem Cloning (`cloneValue`, `deepEquals`) für Container, Arrays, `Transform2D`, `Serializable` und Referenz-Erhalt für nicht-serialisierbare POJOs. |
| `RevertableList<E>` | `class` | `ArrayList`-basierte `Revertable<List<E>>`-Liste mit tiefensicherer Snapshot-Kopie und `modCount`-Pflege. |
| `RevertableStateStore` | `class` | Transaktionale `StateStore`-Implementierung auf Basis von `RevertableMap` mit Checkpoints (`Checkpoint`), Rollback, Roll-Forward, Branch-Trimming, `jumpToCheckpoint` und `block_rollback`-Barrieren. |
| `RevertableStateStore.Checkpoint` | `record` | Unveränderlicher Checkpoint (`id`, `variablesSnapshot`, `runtimeSnapshot`, `summary`, `rollbackBarrierBefore`). |
| `SessionState` | `final class` | Tier-1-Sitzungszustand für Startzeit, aktive Spielzeit (`updatePlaytime`), aktiven Save-Slot, Auto-Save-Zeitstempel und transiente Boolean-Flags. |
| `PersistentState` | `final class` | Tier-3-Dateipersistenz (`implements PersistentAccess`), atomar als GZIP-komprimiertes JSON unter `saves/persistent.dat` gespeichert. |
| `PreferencesState` | `final class` | Tier-4-Benutzereinstellungen (Audio-Pegel, Textgeschwindigkeit, Skip-Verhalten, Render-Modus, Sprache, Dialogmodus, Barrierefreiheit) in `saves/preferences.json`. |
| `UiViewStateSerializer` | `final class` | Ansichtszustand je Profil (`saves/ui-viewstate.json`): Rollposition, Mengen, Filter; genutzt von `CodexScreen` (`#1925`). |
| `HistoryLog` | `final class` | Kapazitätsbegrenzter (`DEFAULT_MAX_ENTRIES = 500`) chronologischer Dialogverlauf mit Checkpoint-Korrelation und `truncateAfterCheckpoint`. |
| `HistoryLog.HistoryEntry` | `record` | Unveränderlicher Backlog-Eintrag (`entryId`, `checkpointId`, `lineId`, `speakerName`, `speakerColorHex`, `text`, `voicePath`, `timestamp`). |
| `SaveValueCodec` | `final class` | Typerhaltender Gson-Codec für Primitive, `Long`/`Float`/`Short`/`Byte`/`Character`/`BigInteger`/`BigDecimal`, `Instant`, `UUID`, `Enum`, `Transform2D`, `ColorMatrix4f`, `Rect2f`, Collections, Arrays und beliebige `@->{ ... }<<`-Klassen (`__vjavaClass`). |
| `SaveSlotData` | `record` | Unveränderliches Spielstandsmodell (`metadata`, `variables`, `scriptPosition`, `historyEntries`, optional `SavedVoiceBookmark`, optional `activeMods`) für `.ksav`-Dateien. |
| `SaveSlotData.SavedMod` | `record` | Mod-Eintrag im Spielstand (`id`, `version`, `name`), gespeichert als optionales Feld `activeMods` (`#5850`). |
| `SaveModCompatibility` | `final class` | Vergleicht gespeicherte mit aktiven Mods und liefert Warnungen mit Anzeigenamen (fehlend, Version, zusätzlich aktiv) (`#5850`). |
| `SaveSlotData.SaveMetadata` | `record` | Leichtgewichtige Slot-Metadaten inklusive PNG-Thumbnail-Bytes (`slotId`, `customName`, `savedAt`, `currentLabel`, `dialoguePreview`, `playtimeSeconds`, `gameVersion`, `thumbnailWidth`, `thumbnailHeight`, `thumbnailPng`). |
| `SaveSlotData.SavedStackFrame` | `record` | Von AST-Objekten entkoppelter Call-/Block-Frame (`labelName`, `statementIndex`, `isCallBoundary`). |
| `SaveSlotData.SavedScriptPosition` | `record` | Entkoppelter Skript-Ausführungszustand inklusive NVL-Puffer, Voice-Pfad und `SceneController.StageSnapshot`. |
| `SaveManager` | `final class` | Tier-2-Save/Load-Manager für atomare `.ksav`-Dateien (`saves/<slotId>.ksav`), LWJGL-STB-PNG-Thumbnails (`encodeRgbaToPng`), Seiten-Listing, Mod-Listen-Leser (`readSlotActiveMods`, `#5850`), Quick-Save (`"quick"`) und rotierenden Auto-Save (`auto_1`..`auto_3`). |
| `AchievementManager` | `class` | Verwaltet Achievement-Definitionen (`AchievementDef`), persistenten Unlock-Status über `PersistentAccess`, Toast-Warteschlange (`AchievementToast`) und Unlock-Listener. |
| `GalleryManager` | `class` | Verwaltet CG-Galerie-Einträge (`GalleryEntry` mit Variationen/Kategorien) und deren persistenten Unlock-Status. |
| `EndingsManager` | `class` | Verwaltet verzweigte Story-Endings (`EndingDef` mit `parentEndingId`-Baumstruktur) inklusive Completion-Prozentwert. |
| `TranslationEntry` | `record` | AST-freier, unveränderlicher Übersetzungseintrag (`id`, `sourceText`, `translatedText`, `context`, `lineNumber`) mit Validierung `lineNumber >= 0`. |
| `LocalizationManager` | `class` | Verwaltet Live-Sprachwechsel mit Listenern, AST-freie Indizierung über `TranslationBlock`/`TranslationEntry`, `translateDialogue`/`translateUi` und `tl/<lang>/`-Asset-Auflösung. |
| `LocalizationManager.TranslationBlock` | `record` | AST-freier Übersetzungsblock (`language`, `id`, unveränderliche `List<TranslationEntry>`) für die blockweise Projektindizierung. |
| `AutoSaveScheduler` | `final class` | Konfigurierbarer Zeit-/Schritt-Scheduler für rotierende Auto-Saves (`auto_1`..`auto_<maxSlots>`) über `SaveManager`. |
| `SaveSlotQueryService` | `final class` | Tagging, Volltextsuche, Filterung nach Tag/Label und Sortierung (Zeitstempel/Spielzeit) über `SaveSlotData` mit `Optional`- und unveränderlichen Listen-Ergebnissen. |
| `SaveMigrationStep` | `interface` | Versionsschritt (`fromVersion()`, `toVersion()`, `migrate(SaveSlotData)`) für abwärtskompatible Spielstand-Migrationen. |
| `SaveMigrationService` | `final class` | Validierte Migrations-Pipeline für `SaveSlotData` inklusive Versions-Tracking (`__saveVersion`) und Migrationsprotokoll (`__migrationTrail`). |
| `AutoReadController` | `class` | Dynamische CPS-basierte Auto-Read-Steuerung (`startLine`, `update(dt, typewriterFinished, voicePlaying)`) mit optionalem Warten auf Sprachausgabe. |
| `SkipModeController` | `class` | Steuert Schnell-Überspringen (`OFF`, `READ_ONLY`, `ALL`) inklusive Schutz vor Ungelesenem und automatischem Stopp bei Auswahlmenüs. |
| `ChapterRegistry` | `class` | Kapitelauswahl- und Freischalt-Manager (`ChapterDef`) über `PersistentAccess` inklusive Fortschritts-Prozentwert. |
| `CodexGlossaryManager` | `class` | In-Game-Codex/Glossar (`CodexEntry`) über `PersistentAccess` mit Kategorie-Filter, Suche und Freischalt-Fortschritt. |
| `RelationshipAffinityTracker` | `class` | Charakter-Vertrauens-/Zuneigungs-Tracker (`RelationshipTier`: `HOSTILE`..`DEVOTED`) mit optionaler `StateStore`-Synchronisation und Listener-Events. |
| `IcuMessageFormatter` | `final class` | CLDR-ICU-Pluralisierungs- und Select-Formatter für `deutsch`, `english`, `polish`, `french`, `spanish` und `japanese` mit sicherer Degradation bei ungeschlossenen Klammern. |
| `TranslationMemory` | `final class` | Translation Memory mit exaktem 100%-Abgleich, Levenshtein-Fuzzy-Match (`# fuzzy`) und Schutz vor Falschtreffern. |
| `QuoteBook` | `class` | Persistent verwaltete Zitatensammlung (`QuoteEntry`) über `PersistentAccess` für favorisierte Dialogzeilen. |
| `AchievementBackend` | `interface` | Schlankes SPI-Interface (ohne `I`-Präfix) zur Entkopplung von Achievement-Backends (Steamworks/Epic/Offline via `OfflineAchievementBackend`). |
| `SaveRepository` | `interface` | Storage-SPI-Interface (ohne `I`-Präfix) für `.ksav`-Persistenz (`InMemorySaveRepository`, `FileSaveRepository` mit `validateSlotId`, `.tmp`-Cleanup und `.bak`-Rotation). |
| `StateCoreEnhancements` | `final class` | Enthält `TypeSafeStateView`, `ObservableStateBus` (mit Audit-Verlauf), `DeltaRollbackBuffer` (Delta-Replay & `history_clear`) und `ChapterEntryCheckpointService`. |
| `SaveWorkflowServices` | `final class` | Enthält `SaveIntegrityAndCodec` (HMAC-SHA256, GZIP-Magie-Erkennung, `.vsave`-Pakete, `.corrupt`-Repair, Snapshot-Diff), `CloudSyncAndProfileManager`, `SaveWorkflowController`, `formatWasdArenaBadge` und `SessionResetCoordinator`. |
| `KStateV2Codec` | `final class` | Binäres `KST2`-Containerformat (`#2222`): 64-Byte-Header (Magic, Version, Schema-Fingerprint FNV-1a-64, Längen, Payload-/Header-CRC32C), sortierte LEB128/ZigZag-Einträge, 64-Byte-Alignment; `byte[]`-Layout statt `MemorySegment` (Java-21-Preview). |
| `KStateV2Codec.Snapshot` | `record` | Dekodierergebnis (`schemaFingerprint`, `values`). |
| `EphemeralBrowserWasmSaveBridge` (+ `ChunkStore`) | `final class` / `interface` | `#2421`: Spielstand in `KStateV2`-Segmenten (große `byte[]` geteilt), Pause nach jedem Segment, Manifest zuletzt (voriger Stand bleibt bei Fehlern). Browser-Ablagen: `de.swfdtf.web.save`. `save(slot, state)`, `load(slot)`. |
| `CorruptSaveHeaderException` | `class` | Ungeprüfte Ausnahme für manipulierte/beschädigte `KST2`-Header, Längen oder Prüfsummen. |
| `PersistentStateTrie` | `final class` | Unveränderlicher 32-Wege-HAMT (Bitmap-Knoten, Kollisionsknoten) mit Copy-on-Write-Pfadkopie, O(1)-`fork()` und `sharedNodeRatio`-Messung (`#2223`). |
| `Blake3` | `final class` | Reine Java-BLAKE3-Implementierung (32-Byte-Hash, inkrementell), geprüft gegen offizielle Testvektoren (`#2224`). |
| `ContentHash` | `final class` | Unveränderliche 32-Byte-BLAKE3-Inhaltsadresse (`of`, `fromBytes`, `toHex`, vorzeichenlos vergleichbar). |
| `TimelineNode` | `record` | Inhaltsadressierter Story-Checkpoint (`id`, `payloadHash`, `parents`, `edge`); ID = BLAKE3 über Payload-Hash, Eltern und Kante. |
| `TimelineNode.ChoiceEdge` | `record` | Choice-Kanten-Metadaten (`choiceId`, `optionIndex`, `label`), `none(label)` für Wurzel/Merge. |
| `MerkleTimelineDag` | `final class` | Content-addressable Merkle-DAG mit Payload-Deduplizierung, `importFrom`-Vereinigung, Generationen, `ancestors`, deterministischem `lowestCommonAncestor` und `verify` (`#2224`). |
| `StringInternPoolSegment` | `final class` | `#2253`: String-Tabelle für Binär-Saves |
| `BitPackedFlagVector` | `final class` | `#2254`: Story-Flags in 64-Bit-Wörtern |
| `PrimitiveTypedArrayCodec` | `final class` | `#2255`: primitive Arrays ohne Boxing |
| `CopyOnWriteListView` | `final class` | `#2256`: Liste mit unveränderlichen Snapshots |
| `CopyOnWriteMapView` | `final class` | `#2256`: Map mit unveränderlichen Snapshots |
| `HybridLogicalClock` | `final class` | `#2272`: kausale Zeitstempel über Geräte |
| `ObservedRemoveSet` | `final class` | `#2273`: OR-Set-CRDT für Sammlungen |
| `PnCounterStateValue` | `final class` | `#2274`: Zähler über Geräte |
| `PerSlotNonceGenerator` | `final class` | `#2288`: 192-Bit-Nonces je Slot |
| `PrngStreamIsolator` | `final class` | `#2293`: getrennte Zufallsströme je Teilsystem |
| `FloatingPointStateSanitizer` | `final class` | `#2295`: findet NaN/Infinity mit Variablenpfad |
| `DefaultValueOmissionEncoder` | `final class` | `#2306`: speichert nur Abweichungen von `default` |
| `KeyframeIntervalPolicy` | `final class` | `#2252`: neuer Keyframe bei langer oder großer Delta-Kette |
| `DeviceSessionRegistry` | `final class` | `#2280`: Geräte mit dauerhafter UUID |
| `AntiRollbackMonotonicCounter` | `final class` | `#2285`: erkennt veraltete Spielstände |
| `DesyncStacktraceCapturer` | `final class` | `#2296`: Ringpuffer der letzten 64 Ereignisse |
| `ReplaySpeedController` | `final class` | `#2297`: 0,25x bis 16x mit festen Ticks |
| `DeterministicTimerScheduler` | `final class` | `#2301`: Timer in Logik-Ticks |
| `UnknownFieldPreservationBag` | `final class` | `#2304`: bewahrt unbekannte Felder |
| `SegmentDirectoryContainer` | `final class` | `#2305`, `#2308`: Segmente mit Inhaltsverzeichnis und eigener Prüfsumme |
| `TransactionalBatchCommitObserver` | `final class` | `#2309`: Listener erst nach sicherem Schreiben |
| `DeltaCompactionJob` | `final class` | `#2258`: fasst Delta-Ketten im Virtual Thread zusammen, Tausch per CAS. |
| `SiblingChoicePreview` | `final class` | `#2267`: Tooltip-Zeilen: gesehene Optionen im Klartext, Rest maskiert. |
| `AutoPruneTempBranches` | `final class` | `#2268`: entfernt alte Auto-/Quick-Blätter, schützt manuelle Saves und Endings. |
| `DotGraphTimelineExporter` | `final class` | `#2271`: Save-Baum als Mermaid oder Graphviz, CLI. |
| `CloudQuotaBudgeter` | `final class` | `#2275`: halbiert alte Thumbnails ab 90 % Quote. |
| `OfflineSyncOutboxQueue` | `final class` | `#2276`: persistente Sync-Warteschlange mit Idempotenz-Schlüsseln und Backoff. |
| `BandwidthThrottledSyncAdapter` | `final class` | `#2278`: Token-Bucket um einen Upload-Stream. |
| `SyncConflictDryRunSimulator` | `final class` | `#2279`: Drei-Wege-Vergleich zweier Verzeichnisse, nur lesend. |
| `SelectiveSlotSyncFilter` | `final class` | `#2281`: schließt Debug-, Ephemeral- und Glob-Slots vom Sync aus. |
| `ModPayloadNamespaces` | `final class` | `#2290`: getrennte Save-Namensräume je Mod, optional signiert. |
| `WalCheckpointCompactor` | `final class` | `#2302`: faltet das WAL in eine Basisdatei. |
| `SchemaMigrationChain` | `final class` | `#2303`: kürzester Migrationspfad im Speicher. |
| `RecoveryKeyCode` | `final class` | `#2282`: Base32-Transfercode für einen Save-Schlüssel. |
| `SealedSaveEnvelope` | `final class` | `#2283/#2284`: verschlüsselter Save mit lesbarem, authentifiziertem Vorspann und Fehlercodes. |
| `SaveInspectorDecryptionCli` | `final class` | `#2287`: entschlüsselt einen Umschlag für die Fehlersuche. |
| `TimelineUndoRedoStack` | `final class` | `#2270`: vor und zurück zwischen Sprüngen im Save-Baum. |
| `ReplayCoverageHeatmap` | `final class` | `#2300`: Label- und Choice-Abdeckung als coverage.json. |
| `ReplayBundle` | `record` | `#2298`: `.vreplay`-Container mit Prüfsumme und Versionswarnungen. |
| `PersistentRedBlackTree<K,V>` | `final class` | `#2313`: persistente sortierte Map mit allokationsfreier Bereichsabfrage. |
| `MultiValueRegister<V>` | `final class` | `#2320`: behält konkurrierende Werte bis zur Auflösung. |
| `ShamirSecretSharing` | `final class` | `#2321`: k-aus-n-Fragmente eines Schlüssels über GF(256). |
| `DeterministicGuidGenerator` | `final class` | `#2330`: UUIDv5 aus Run-Seed, Scope und Zähler. |
| `VectorClockCompactor` | `final class` | `#2319`: entfernt vom Cloud-Checkpoint gedeckte Geräte-Einträge. |
| `AutoCipherSelector` | `final class` | `#2291`: AES-GCM oder XChaCha, Cipher-ID im Header. |
| `DeterministicCallbackPriorityQueue` | `final class` | `#2359`: Callbacks eines Ticks in Registrierungsreihenfolge. |
| `TimelineMergeAnchor` | `final class` | `#2315`: Knoten mit zwei Routen als Eltern, Flag-Prüfung über Vorfahren. |
| `AdaptiveRollbackWindowManager` | `final class` | `#2325`: ausdünnender Rollback-Verlauf mit Byte-Grenze. |
| `ColumnarTimeSeriesSegment` | `final class` | `#2335`: Spalte als Delta-of-Delta, komprimiert. |
| `SaveBundleIntegrityScrubber` | `final class` | `#2352`: prüft Chunk-Dateien per BLAKE3 und stellt sie wieder her. |
| `AtomicMultiFileCommitBundle` | `final class` | `#2356`: mehrere Dateien gemeinsam ändern oder zurückrollen. |
| `SeasonalEventTimeLockFlag` | `final class` | `#2367`: Zeitfenster nur mit signiertem Server-Zeitstempel. |
| `MultiCurrencyPrecisionLedger` | `final class` | `#2382`: Append-Only-Buchungen mit BigDecimal. |
| `ConfigurableRetentionPolicy` | `record` | `#2389`: wählt aufzuräumende Saves. |
| `AuditTrailExportCsv` | `final class` | `#2400`: Profil-Ereignisse als CSV. |
| `TimelineSubtreeExporter` | `final class` | `#2266`: Zweig mit Vorgeschichte als `.vtree`. |
| `CloudSyncChaosProxy` | `final class` | `#2337`: Endpoint mit eingestreuten Netzwerkfehlern. |
| `StateCodecProvider<T>` | `interface` | `#2339`: ServiceLoader-SPI für eigene Codecs. |
| `MultiTenantProfileKeyring` | `final class` | `#2343`: Salt und Schlüssel je Profil. |
| `SchemaBackwardCompatGenerator` | `final class` | `#2357`: Gerüst für `SaveMigrationStep`, CLI. |
| `CrossSaveDowngradeExport` | `final class` | `#2397`: Abwärts-Export mit Warnungen. |
| `EncryptedTempSpillBuffer` | `final class` | `#2360`: verschlüsselte Temp-Datei für große Puffer. |
| `CloudSyncConflictSimulatorCli` | `final class` | `#2361`: Konvergenz-Stresstest der CRDTs, CLI. |
| `ReplayChecksumDiffReportHtml` | `final class` | `#2386`: eigenständige HTML-Diagnose bei Desync. |
| `SaveRunArchiver` | `final class` | `#2387`: alte Durchläufe als `.varchive`. |
| `SaveSlotStressFuzzCli` | `final class` | `#2394`: Fuzz gegen den KStateV2-Parser, CLI. |
| `RouteCompletionCalculator` | `final class` | `#2269`: Anteil besuchter Entscheidungskanten. |
| `SchemaMigrationFuzzHarness` | `final class` | `#2318`: Zufalls-Altstände durch die Migrationskette. |
| `WalGroupCommitScheduler` | `final class` | `#2328`: gemeinsamer Flush je Zeitfenster. |
| `TamperEvidenceReceiptChain` | `final class` | `#2333`: Hash-Kette über Checkpoints. |
| `SaveSizeAnomalyGuard` | `final class` | `#2340`: Warnung `KSTATE042` bei Wachstum. |
| `DeltaChainDepthHistogram` | `final class` | `#2345`: Telemetrie über Delta-Ketten. |
| `SchemaCanonicalFingerprint` | `final class` | `#2347`: SHA-256 über Feld-IDs und Typen. |
| `SubByteHuffmanEventEncoder` | `final class` | `#2354`: Huffman für Eingabe-Events. |
| `SparseTileGrid` | `final class` | `#2358`: dünn besetzte Weltkarte. |
| `SpeedrunSplitExporter` | `final class` | `#2364`: LiveSplit-Export aus signiertem Replay. |
| `BatteryAwareAutoSaveThrottler` | `final class` | `#2399`: Wartung pausiert bei wenig Akku. |
| `CrossSavePlatformIdMapper` | `final class` | `#2322`: Plattform-Tokens übersetzen. |
| `ShadowSimulationDesyncDetector<I>` | `final class` | `#2323`: Schatten-Simulation je Tick. |
| `MinigamePhysicsSnapshotAdapter` | `final class` | `#2331`: JOML-Werte bitgenau im Puffer. |
| `CloudDeltaPackNegotiator` | `final class` | `#2332`: Timeline-Abgleich mit Bloomfilter. |
| `ReadOnlySaveMount` | `final class` | `#2336`: Saves von schreibgeschützten Medien. |
| `SnapshotPinRegistry<T>` | `final class` | `#2342`: Pins halten Snapshot-Wurzeln fest. |
| `CommunityChallengeSeedBox` | `final class` | `#2374`: Challenge-Code mit Startzustand. |
| `SchemaDocMarkdownPublisher` | `final class` | `#2390`: Markdown-Referenz der Save-Typen. |
| `SaveSlotBadges` | `final class` | `#2391`: Badges in den Metadaten. |
| `ReplayKeyframeSeekIndex` | `final class` | `#2292`: Keyframes in `.vreplay` zum Vorspulen. |
| `SchemaRegistryDiffLinter` | `final class` | `#2307`: Build-Prüfung der Feld-IDs (`KSCHEMA001..005`). |
| `RollbackAudioCrossfader` | `final class` | `#2316`: Hann-Überblendung beim Rücksprung. |
| `SaveMigrationDryRunCli` | `final class` | `#2346`: Migrationsprobe über echte Saves. |
| `DiagnosticSaveRedactor` | `final class` | `#2289`: Spielstand ohne persönliche Daten. |
| `BinaryJsonDualCodecBridge` | `final class` | `#2326 #2375`: KStateV2 ↔ NDJSON, git-Textkonverter. |
| `RenpySaveMetadataImporter` | `final class` | `#2381`: Ren'Py-Flags nach KStateV2. |
| `LegacyV1SaveUpgrader` | Upgrades 1.x JSON saves to `KStateV2` with a `.v1.bak` copy (`#2311`). |
| `DemoSaveCarrier` | Carries demo saves into the full game on first start (`#2372`). |
| `VectorClock` | `final class` | Unveränderliche Vektoruhr (`increment`, `merge`, `compare` → `BEFORE`/`AFTER`/`EQUAL`/`CONCURRENT`) (`#2225`). |
| `ThreeWayMergeEngine` | `final class` | Deterministischer, symmetrischer Drei-Wege-Merge über LCA-Basis + Vektoruhren (`merge`, `mergeFields`, `mergePersistent`) inkl. Konfliktprotokoll (`FieldDecision`, `FieldMerge`, `MergeResult`, `Resolution`) (`#2225`). |
| `Hkdf` | `final class` | HKDF-SHA256 nach RFC 5869 (`extract`, `expand`, `derive`) (`#2226`). |
| `XChaCha20Poly1305` | `final class` | AEAD_XCHACHA20_POLY1305 (draft-irtf-cfrg-xchacha-03): eigene HChaCha20-Subkey-Ableitung + JDK-`ChaCha20-Poly1305` (`#2226`). |
| `CrossSaveCipher` | `final class` | Cross-Save-Umschlag `KXS1` (Klartext-Header als AAD, 24-Byte-Nonce, HKDF-abgeleiteter Schlüssel); jede Manipulation → `AEADBadTagException` (`#2226`). |
| `LocalizationAdvancedServices` | `final class` | Regionale Fallback-Ketten (`de_AT -> de -> default`), kulturabhängige Zeitstempel-Formatierung, Drop-In-`tl/<lang>/`-Packs, lokalisierte Asset-Swaps, idempotente Kontext-Extraktion, BOM/Windows-1252-Decode, Glossary-Consistency-Audit und `LocalizedMetadataRegistry`. |
| `CloudSyncManifest` | `final class` | Deterministische plattformübergreifende Cloud-Sync-Manifeste mit relativen Unix-Pfaden, UTF-8-JSON, SHA-256-Prüfsummen und UTC-ISO-8601-Zeitstempeln (`#0530`). |
| `DesyncDetector` | `final class` | P1-Welle 11 (`#5043`): Peers tauschen alle `interval` Ticks eine `Checksum(tick, hash)` aus (Hash über rohe Float-Bits, `hashFloats`), `receive` vergleicht auch vorab eingetroffene Prüfsummen; `Desync` meldet Prüfpunkt und letzten gemeinsamen Prüfpunkt, `localHistory`/`resolve` ermitteln daraus den exakten ersten abweichenden Tick. |
| `NetEntityRegistry` | `final class` | P1-Welle 11 (`#5048`): netzwerkweit eindeutige 64-Bit-IDs (`peerId << 32 \| Sequenz`), `NetEntity(id, prefab, initialState)`, binäre Spawn-/Despawn-Nachrichten (`encodeSpawn`/`encodeDespawn`), `apply` (idempotent, Prefab-Katalog-Prüfung), `snapshotMessages` für späte Beitritte. |
| `InterestGrid` | `final class` | P1-Welle 11 (`#5051`): gleichmäßiges Raster, Betrachter mit Radius und Sichtbarkeitsgruppen-Maske (`relevant`), Prioritätsakkumulation je (Client, Entität) unter Byte-Budget (`select`), serialisierte Aktualisierung (`encode`). |
| `AccessibilityProfileShare` | `final class` | Komfort- und Tastenprofil als JSON oder Code-String exportieren und importieren (`#1974`). |

| `SignalGraph` | `final class` | Gerichteter azyklischer Signal-Graph (`#1824`): topologische Min-Heap-Propagation, Early Cutoff, `batch`, im Steady-State allokationsfrei. |
| `SignalNode` | `abstract class` | Basis von `UiSignal`/`ComputedSignal` mit Wert, Abhängigen und Bindings (`bind`). |
| `UiSignal` | `final class` | Beschreibbares Quell-Signal (`setDouble`, `setValue`; gleicher Wert = No-Op). |
| `ComputedSignal` | `final class` | Abgeleitetes Signal über eine allokationsfreie `Computation` mit Neuberechnungszähler. |
| `ComputedSignal.Computation` | `interface` | `double compute(double[] inputs)`. |
| `SignalBinding` | `final class` | Bindung eines Signals an eine Senke (z. B. `UiNode`-Eigenschaft) mit Aufrufzähler und `dispose`. |
| `SignalBinding.Sink` | `interface` | Empfänger von Wertänderungen. |
| `SignalStateStore` | `final class` | `StateStore`-Dekorator, der State-Pfade als `UiSignal`s veröffentlicht (`signal(path)`) und Schreibzugriffe gezielt propagiert. |
| `KeyedListReconciler<T, K, N>` (+ `Host`) | `final class` | `#1857`: Schlüssel-Abgleich Liste → Knoten mit LIS; bekannte Knoten bleiben dieselbe Instanz, `reconcile` meldet nur Einfügen/Verschieben/Entfernen. Noch ohne `.vjava`-Listensyntax. |
| `FieldValidatorChain` | `final class` | `#1858`: Pflicht-, Regex-, Bereichs-, Eindeutigkeits- und asynchrone Regeln; veraltete Ergebnisse verfallen, `canSubmit` erst ohne Fehler und offene Prüfung. |
| `BindingRateLimiter<T>` | `final class` | `#1859`: `debounce`/`throttle`, Zeit nur über `update(dt)`, `flush`. |
| `ObservableFilteredList<K, E>` | `final class` | `#1860`: gefilterte, sortierte Sicht; `upsert`/`removeKey` per binärer Suche, `sync` auch aus `StateStore`-Listen. |
| `QuestGraph` | `final class` | Validierter Quest-/Missions-DAG (`#4026`): Start-, Ziel- und End-Knoten, Kanten mit `QuestPrecondition`-Gates; `parse` (Textformat), `builder`, Zyklenerkennung beim Laden (`IllegalStateException` mit Zykluspfad). |
| `QuestGraph.NodeKind` | `enum` | `START`, `OBJECTIVE`, `ENDING`. |
| `QuestGraph.Node` | `record` | Knoten (`id`, `kind`, `title`). |
| `QuestGraph.Edge` | `record` | Kante (`from`, `to`, `gate`). |
| `QuestGraph.Builder` | `final class` | `node`, `edge`, `build` (Validator). |
| `QuestPrecondition` | `interface` | Gate gegen den `StateStore` (`test`, `describe`); Fabriken `always`, `flag`, `notFlag`, `compare`, `equalsValue`, `all`, `parse`. |
| `QuestTracker` | `final class` | Zustandslose Quest-Laufzeit; schreibt Phase/Status/Ende/Pfad/Ziele sofort unter `quest.<id>.*` in den `StateStore` (Save/Load und Rollback ohne Zusatzcode). |
| `QuestTracker.Status` | `enum` | `INACTIVE`, `ACTIVE`, `COMPLETED`. |
| `DeterministicWorld` | `final class` | P0-Welle 20 (`#5023`): deterministische Simulations-Schicht — fester Tick, `TickSystem`s in Registrierungsreihenfolge, Entitäten (Q16.16-Position/-Geschwindigkeit + Datenfeld) in aufsteigender Slot-Reihenfolge, SplitMix64-Zufall, 64-Bit-`stateHash`, festes Binär-Layout `KDW1` (`writeTo`/`readFrom`). |
| `DeterministicWorld.TickSystem` | `@FunctionalInterface` | Spiellogik-System `tick(world, tick, input)`. |
| `InputTape` | `final class` | P1-Welle 8 (`#1051`): deterministisches Input-Tape (Run-Length `(tick, mask)`), Bewegungs-Snapshots als rohe Float-Bits, Headless-`replay` mit Bit-Vergleich, Binärformat `KTP1` mit CRC32C. |
| `InputTape.Simulation` | `interface` | Headless-Simulation (`step(tick, mask)`, `capture(float[])`). |
| `InputTape.ReplayResult` | `record` | `ticks`, `snapshots`, `firstMismatch`, `finalState`, `bitExact()`. |
| `StructSchema` | `record` | P1-Welle 8 (`#1039`): versioniertes Struct-/Enum-Schema (`kind`, `name`, `version`, `fields`) mit FNV-1a-64-`fingerprint` über die kanonische Form. |
| `StructSchema.Kind` / `StructSchema.Field` | `enum` / `record` | `STRUCT`/`ENUM`; Feld (`name`, `type`). |
| `Migrate` | `@interface` | Migrations-Hook `@Migrate(type, from, to)` auf `Map<String, Object> m(Map<String, Object>)` (`#1039`). |
| `StructSchemaRegistry` | `final class` | Verankert Schema-Version + Fingerprint im Savegame (`toJson`), migriert beim Laden über die Hook-Kette und lehnt verlustbehaftete oder unversionierte Änderungen ab (`fromJson`) (`#1039`). |
| `StructSchemaRegistry.Instance` / `SchemaMigrationException` | `record` / `class` | Struct-/Enum-Instanz (`type`, `fields`); Ladefehler. |
| `ScriptContinuation` | `record` | P1-Welle 8 (`#1038`): serialisierbarer Schnappschuss laufender `async`-Coroutines (Async-Stack, Programmzähler, nächste Zeile, Slots), binär `KCNT1` und JSON, verlustfrei. |
| `ScriptContinuation.CoroutineState` / `AdtValue` / `CoroutineRef` | `record` | Coroutine-Zustand; interpreterfreier Record-/Enum-Wert; Verweis auf eine Coroutine des Schnappschusses. |
| `RollbackStateRing` | `final class` | P0-Welle 20 (`#5024`): Rollback-Snapshot-Ring der letzten N Ticks in einem Off-Heap-Pool (`allocateDirect`), Seiten-Copy-on-Write mit Referenzzählern, allokationsfreies `save`/`load`, Resave verwirft Zukunft. |
| `TimelineGarbageCollector` | `final class` | P1-Welle 9 (`#2233`): Mark-and-Sweep über den `MerkleTimelineDag`; Pins (`PinKind`: Story-Anker, Ende, benannter Save, Bookmark, Kopf) + Zusatzwurzeln schützen ihre kompletten Merkle-Subtrees (alle Vorfahren), verworfene Auto-Abzweige und verwaiste Payloads werden entfernt (`Pin`, `GcReport`). |
| `CommonAncestorFinder` | `final class` | P1-Welle 9 (`#2235`): exakte LCA per Binary Lifting (`int`-Jump-Pointer-Tabellen) über den Primär-Eltern-Spannbaum (Elternteil mit höchster Generation) plus Merge-Stützmengen (Neben-Eltern über „nächster Merge auf dem Primärpfad"-Zeiger) und generationsbeschnittener Paarsuche; identisch zu `MerkleTimelineDag.lowestCommonAncestor` auch bei Merges/Criss-Cross; unveränderlicher Schnappschuss (`build`). |
| `FieldMergePolicy` | `enum` | P1-Welle 9 (`#2236`): `LWW`, `MAX`, `SET_UNION`, `COUNTER_SUM`, `PROMPT_USER`. |
| `MergePolicy` | `@interface` | Feld-Annotation `@MergePolicy(value, variable)`, Java-Gegenstück zu vJava `@MergePolicy(SET_UNION) default x = …` (`#2236`). |
| `FieldMergePolicyRegistry` | `final class` | Konfliktregeln je Variable (`register`, `registerAnnotated`, `registerFromVJava`) und feldweiser Policy-Merge (`merge` → `PolicyMerge` mit `PolicyDecision`s und `promptConflicts`); Felder ohne Regel nach `ThreeWayMergeEngine`-Standard (`#2236`). |
| `CloudSyncManifestLog` | `final class` | P1-Welle 9 (`#2237`): Sync-Index für Slots/Äste mit Revisionen und HMAC-SHA256-signierten `TombstoneEntry`s (TTL, `purgeExpired`); veraltete Einträge offline gewesener Geräte werden unterdrückt (`CatalogEntry`, `Snapshot`, `SyncResult`, JSON). |
| `MerkleSyncClient` | `final class` | P1-Welle 9 (`#2238`): inhaltsdefinierte 16–64-KiB-Chunks (Gear-Hash), Merkle-Wurzel, Aushandlung fehlender Hashes, Delta-Upload geänderter Chunks (Copy/Literal, 32-Byte-Blöcke) gegen cloud-bekannte Vorgänger; `CloudEndpoint`, `InMemoryCloud`, `Manifest`, `ChunkRef`, `UploadReport`. |
| `ConflictQuarantineStore` | `final class` | P1-Welle 9 (`#2239`): `mergeOrQuarantine` mergt per Policy-Registry oder isoliert `PROMPT_USER`-Divergenzen als auswählbare Konflikt-Äste (Gerät, Zeitstempel, Kapitelname); `resolve` archiviert statt zu verwerfen, `pinnedNodes` als GC-Wurzeln (`SaveVariant`, `ConflictBranch`, `ConflictCase`, `Outcome`). |
| `UiBindingTransaction` | `final class` | P1-Welle 8 (`#1845`): sammelt Formularänderungen (`set`), wendet sie als atomaren `DiffPatch` an (`apply(nowNanos)`) oder verwirft sie (`discard`); Grafikschlüssel starten einen 15,0-s-Bestätigungstimer (`CONFIRM_TIMEOUT_NANOS`), ohne `confirm` stellt `update(nowNanos)` ab exakt 15,0 s den Vorzustand wieder her (`Phase`, `DiffPatch`). |
| `ZstdBlockCodec` | `final class` | P1-Welle 8/9 (`#2228`, `#2231`): Zstd (RFC 8878) in reinem Java – LZ77-Hash-Kette (auch über ein Raw-Content-Wörterbuch), `Compressed`-Blöcke aus Raw-Literalen + FSE-Sequenzen (`Predefined_Mode`), Fallback Raw/RLE; mit `zstd -d [-D]` kompatibel. Decoder: Raw/RLE/Compressed mit Raw-/RLE-Literalen und vordefinierten Tabellen (keine Huffman-Literale fremder Encoder). |
| `BinaryDeltaEncoder` | `final class` | P1-Welle 8 (`#2228`): Deltas zwischen `KStateV2`-Keyframes – Segment-Ebene (`encode`/`apply`: COPY/INSERT-Byte-Patch, CRC32C) und Knoten-Ebene (`encodeNodes`/`applyNodes`: geänderte Einträge als `KST2`-Teilabbild + entfernte Schlüssel), beide als Zstd-Frame. |
| `CowArena` | `final class` | P1-Welle 8 (`#2229`): 4-KiB-Copy-on-Write-Seiten mit atomarem Referenzzähler für große Byte-/Float-Puffer (`Buffer`: `snapshot`, `get/setByte`, `get/setFloat`, `release`, `sharedPages`); Schreiben kopiert höchstens die betroffene Seite; freigegebene Seiten werden vergiftet (`UseAfterFreeException`); Zähler `livePages`, `copiedBytes`, `pageCopies`. |
| `EpochReclaimer` | `final class` | P1-Welle 9 (`#2230`): Epoch-Based Reclamation – `pin()` (verschachtelbarer `Guard`), `retire(Runnable)`, nicht blockierendes `reclaim`/`drain`; Freigabe ab Epoche `e + 2`, kein Stop-the-World (für `CowArena.Buffer`-Versionen und HAMT-Wurzeln). |
| `ZstdDictionaryTrainer` | `final class` | P1-Welle 9 (`#2231`): trainiert ein Raw-Content-Zstd-Wörterbuch (vereinfachter COVER: d-Gramm-Häufigkeiten, Epochen-Segmentwahl) aus Projekt-Tokens (`addTokens`: Keys, Labels, Enums) und Proben (`addSample`); `train()`. |
| `BranchingTimelineStore` | `final class` | P1-Welle 9 (`#2232`): Verlauf als DAG über `MerkleTimelineDag` – `start`, `advance`, `enterChapter`, `choose` (Kind mit `ChoiceEdge`), `load` (Kopf zurücksetzen ohne Löschen), `markEnding`; abweichende Wahl nach dem Laden erzeugt einen permanenten Geschwister-Ast (`children`, `pathTo`, `endings`, `branchCount`). |
| `Blake2b` | `final class` | P1-Welle 9/10 (`#2240`): BLAKE2b (RFC 7693, ohne Schlüssel, 1–64 Byte) in reinem Java; `hash`, inkrementell `update`/`updateLe32`/`digest`. |
| `Argon2id` | `final class` | P1-Welle 9/10 (`#2240`): Argon2id v1.3 nach RFC 9106 in reinem Java (`hash` mit Secret/AD, `Params(iterations, memoryKiB, parallelism, tagLength)`); RFC-Testvektor geprüft. |
| `KeyDerivationVault` | `final class` | P1-Welle 9/10 (`#2240`): leitet Master-Schlüssel per Argon2id (`DEFAULT_PARAMS` t=3, m=65536 KiB) asynchron auf dem Worker-Thread `kagayaki-kdf` ab (`deriveFromPassphrase`, `deriveBlocking` verweigert den gebundenen Render-Thread) oder bindet sie an den OS-Schlüsselbund (`platformMasterKey`); `detectKeyring` wählt im Headless-CI/ohne Schlüsselbund den `TestKeyring` (`Keyring`, `OsKeyring`, `Platform`). |
| `Ed25519` | `final class` | P1-Welle 9/10 (`#2241`): JDK-Ed25519 (`generateKeyPair`, `sign`, `verify`, `rawPublicKey`, `publicKeyFromRaw`). |
| `Ed25519SaveManifestSigner` | `final class` | P1-Welle 9/10 (`#2241`): signiert kanonische Export-Manifeste/Speedrun-/Achievement-Checkpoints (`KSIG`/`KSMF`) mit dem privaten Schlüssel; `verify` prüft nur mit dem öffentlichen. |
| `SegmentedAeadStream` | `final class` | P1-Welle 9/10 (`#2242`): STREAM-AEAD in 64-KiB-Chunks, HKDF-Rekeying je Chunk, ChaCha20-Poly1305, AAD = Chunk-Index + Last-Flag (`encrypting`, `decrypting`). |
| `StreamTamperException` | `class` | P1-Welle 9/10 (`#2242`): `IOException` bei Truncation/Reordering/Bitfehler mit `chunkIndex()`. |
| `KeyedSaveContainer` | `final class` | P1-Welle 10 (`#2243`): Save-Container `KRSV` mit authentifizierter `keyId` im Header (`seal`, `keyId`, `open`). |
| `KeyRotationMigrator` | `final class` | P1-Welle 10 (`#2243`): Umschlüsselung per Copy-Verify-Swap (`.rot.tmp`, `fsync`, Rücklese-Prüfung, atomarer Rename), mehrere aktive `keyId`s, Wiederaufnahme räumt Temp-Reste (`Phase`, `ProgressHook`, `Report`). |
| `WriteAheadSaveLog` | `final class` | P1-Welle 10 (`#2248`): Append-Only-WAL `KWAL` mit `CRC32C`-Record-Framing; `open` stellt bis zum ersten abgerissenen Record wieder her und schneidet den Rest ab (`replay`, `Recovery`, `checkpointCompleted`). |
| `SaveRecord` / `FieldId` | `@interface` | P1-Welle 10 (`#2249`): markiert Save-Records bzw. stabile Feldnummern der Komponenten. |
| `BinaryCodec` | `interface` | P1-Welle 10 (`#2249`): reflektionsfreier Binär-Codec (Tag-Varint-Format, unbekannte Felder übersprungen) mit `Writer`/`Reader`. |
| `SchemaRegistryCompiler` | `final class` | P1-Welle 10 (`#2249`): Annotation-Prozessor, erzeugt zur Compile-Zeit `<Name>BinaryCodec`-Adapter (`INSTANCE`) ohne Reflection/`ObjectInputStream` sowie leere Native-Image-`reflect-config.json` und Codec-Index. |
| `SchemaEvolutionValidator` | `final class` | P1-Welle 10 (`#2250`): prüft `@SaveRecord`-Records (Konstantenpool-Suche, da `CLASS`-Retention) gegen Snapshots `src/main/save-schemas/*.schema` auf `BACKWARD`/`FORWARD`/`FULL`; Pflichtfeld ohne `@DeprecatedField` entfernt, neues Pflichtfeld (BACKWARD/FULL), Typänderung → Exit-Code 1 im Gradle-Task `verifySaveSchema` (Teil von `check`); `Compatibility`, `FieldSpec`, `Snapshot`, `--update`. |
| `DeprecatedField` | `@interface` | P1-Welle 10 (`#2250`): wiederholbare Typ-Annotation `@DeprecatedField(name, fallback)` für bewusst entfernte Save-Felder (`DeprecatedField.List`). |
| `StreamingSaveWriter` | `final class` | P1-Welle 10 (`#2251`): segmentierter Save `KSSV` (METADATA/THUMBNAIL/TIMELINE/STATE je roh oder Deflate, CRC32C) mit TOC-Footer und 16-Byte-Trailer `KSSF`, atomar über `.tmp` (`SegmentData`). |
| `StreamingSaveReader` | `final class` | P1-Welle 10 (`#2251`): liest nur Trailer + TOC und dann positionsgenau einzelne Segmente (`read`, `readPreview` → `SlotPreview`) ohne Rest-Dekompression; `Segment`, `Codec`, `TocEntry`. |
| `QuestEvent` | `sealed interface` | P1-Welle 10 (`#4043`): `EntityKilled`, `ItemAcquired`, `LocationEntered`, `DialogueFlagSet` (Eingang); `ObjectiveProgressed`, `ObjectiveCompleted`, `ObjectiveFailed`, `QuestStatusChanged`, `PhaseChanged` (`#4044`), `RewardGranted` (Ausgang). |
| `QuestEventBus` | `final class` | P1-Welle 10 (`#4043`): synchroner, nach exaktem Typ indizierter Bus (`subscribe` → Abmelde-`Runnable`, `publish`, `listenerCount`); `state`-lokal, da kein `core`-Zugriff erlaubt. |
| `ObjectiveTrigger` | `sealed interface` | P1-Welle 10 (`#4043`): reaktive Ziel-Bindung `KillObjective`, `ItemObjective`, `LocationObjective`, `DialogueFlagObjective` (`eventType`, `increment`). |
| `QuestCondition` | `sealed interface` | P1-Welle 10 (`#4041`): `Done`, `AllOf`, `AnyOf`, `AtLeastN` (+ Fabriken `done`, `allOf`, `anyOf`, `atLeast`). |
| `QuestDefinition` | `final class` | P1-Welle 10 (`#4041`, `#4042`): Phasen-DAG (`Phase`, `Transition`, `FailTransition`), Ziele (`Objective`, `ObjectiveKind` `REQUIRED`/`OPTIONAL`, `hidden`, Bonus-Belohnung), `onFail`/`onSuccess`-Folge-Quests, Validierung inkl. Zyklen (`Builder`). |
| `QuestJournal` | `final class` | P1-Welle 10 (`#4041`–`#4043`): ereignisgetriebene Laufzeit (`register`, `start`, `status`, `phase`, `progress`, `journal` → `JournalEntry`); Pflichtziel-Fehlschlag → `Status.FAILED` + Aktivierung der Folge-Quests; Bonus je erledigtem optionalem Ziel. |
| `FactionReputationSystem` | `final class` | P1-Welle 10 (`#4048`): Ruf −1000..+1000, `Tier` (`HOSTILE`/`NEUTRAL`/`FRIENDLY`/`EXALTED`), Schwellenwerte, nicht kaskadierende Interferenz-Matrix; Ereignisse `ReputationChanged`, `ReputationTierChanged`, `ReputationThresholdCrossed`. |
| `WorldClock` | `final class` | P1-Welle 10/11 (`#4050`): Ingame-Kalender/Tageszeit-Scheduler (Minutenauflösung, `Config.timeScale`, `DayPart` `DAWN`/`DAY`/`DUSK`/`NIGHT`, `Calendar` mit Monaten/Wochentagen, `registerWindow` mit Enter/Exit-Callbacks); `advanceMinutes`/`advanceHours`/`advanceReal` liefern `ClockEvent`s (`EventKind`) strikt chronologisch. |
| `AchievementProfileStore` | `final class` | P1-Welle 10/11 (`#4051`): account-weite Profil-Datei (JSON, atomar) mit Unlock-Zeitstempeln und Fortschrittszählern, unabhängig von Save-Slots; `open`, `unlock`, `unlockTime`, `progress`, `setProgress`. |
| `Replicated` / `ReplicaAdapter` | `@interface` / `interface` | P1-Welle 10/11 (`#5035`): `@Replicated(ownerOnly)` markiert primitive Felder; der erzeugte `ReplicaAdapter` liefert `fieldCount`/`fieldType`/`ownerOnly`, `extract`/`apply` (Rohbits) und `dirtyMask`. |
| `ReplicatedFieldCompiler` | `final class` | P1-Welle 10/11 (`#5035`): Annotation-Prozessor (`-processor`, im Test-Source-Set aktiv), erzeugt `<Name>ReplicaAdapter` ohne Reflection. |
| `SnapshotReplicator` | `final class` | P1-Welle 10/11 (`#5034`): `Server` (`record`, `ack`, `encode` = Delta gegen bestätigten Snapshot mit Feld-Dirty-Masken, `encodeFull`) und `Client` (`apply`, `read`); `ownerOnly`-Felder nur an den Besitzer. |
| `PredictionReconciler` | `final class` | P1-Welle 10/11 (`#5037`): Client-Vorhersage (`predict`), Eingabepuffer und Neuabspielen nach `reconcile`; `maxCorrection`. |
| `InterpolationBuffer` | `final class` | P1-Welle 10/11 (`#5038`): Snapshot-Interpolation mit adaptivem Verzug (2 × Intervall + 4 × Jitter), stetiger Renderzeit, Extrapolation (max. 250 ms) und Ausblenden der Abweichung. |
| `StateCodec<T>` | `interface` | Ausbau-Ziel `#1106`: binärer Codec (`encode`/`decode`) für einen typisierten State-Wert. |
| `StateKey<T>` | `record` | Ausbau-Ziel `#1106`: statisch typisiertes Handle (`name`, `type`) für `TypedStateStore`; der Rückgabetyp folgt dem Handle. |
| `StateCodecRegistry` | `final class` | Ausbau-Ziel `#1106`: Codecs je Werttyp (eingebaut für Grundtypen, `registerEnum` über Namen, `register` für Structs), `codecFor`. |
| `TypedStateStore` | `final class` | Ausbau-Ziel `#1106`: `put`/`get`/`find`/`remove` über `StateKey`-Handles, `snapshot`, `encode`/`restore` über die Registry. |
| `SkeletonPoseSnapshot` | `record` | Ausbau-Ziel `#1107`: Momentaufnahme aus Knochenwinkeln, IK-Zielen (`IkTarget`) und Spring-Geschwindigkeiten; `encode`/`decode` bitgenau (`KPS1`), `sameBits`. |
| `NavPath` | `final class` | Ausbau-Ziel `#1108`: geschlossener Wegpunktpfad mit Bogenlängen-Parametrisierung (`pointAt`, `length`). |
| `NpcNavProgress` | `record` | Ausbau-Ziel `#1108`: Patrouillenfortschritt je NPC (Wegpunktindex, Bogenlänge, Pausenzeit); `encodeAll`/`decodeAll` (`KNP1`). |
| `MoveCommandLog` | `final class` | Ausbau-Ziel `#1109`: Event-sourced Zuglog mit Delta je geänderter Position; `move`, `endTurn`, `undo`. |
| `ModuleStateScopes` | `final class` | Ausbau-Ziel `#1110`: isolierte Namespaces (`GLOBAL` = `main`), `resetScope` löscht nur den genannten Namespace. |
| `GhostRecorder` | `final class` | Ausbau-Ziel `#1111`: Ring-Buffer (60 Hz) für Position, Rotation und Animationskennung; kubische Hermite-Interpolation (`sampleAt`), `memoryBytes`. |
| `FixedStateFrame` | `record` | Ausbau-Ziel `#1158`: Rollback-Snapshot aus Tick und 64-Bit-Worten mit CRC32 (`of`, `isValid`, `words`). |
| `StateTransaction` | `final class` | Ausbau-Ziel `#1159`: journalisierte Änderungen über `ModuleStateScopes` mit `commit`/`rollback`, `AutoCloseable` (Rollback ohne Commit). |
| `DeltaStreamCodec` | `final class` | Ausbau-Ziel `#1160`: geglättete Geschwindigkeitsvorhersage, Totzone `MAX_ERROR` = 0.09 px, Quantum `0.125` px, Lauflängen unveränderter Frames und Zigzag-Varint-Residuen (`encode`/`decode`). |
| `VarInt` | `final class` (paketintern) | Gemeinsame LEB128- und Zigzag-Hilfen für `DeltaStreamCodec` und `ReplayCompressor`. |
| `SplitMix64` | `final class` | Ausbau-Ziel `#1161`: Seed-Expansion, nicht kryptografisch. |
| `Xoroshiro128PlusPlus` | `final class` | Ausbau-Ziel `#1161`: 128-Bit-Zufallsgenerator (`nextLong`, `nextDouble`, `nextInt`). |
| `RandomStreams` | `final class` | Ausbau-Ziel `#1161`: je Systemname isolierter Strom, abgeleitet aus Hauptseed und FNV-1a des Namens. |
| `ReplayCompressor` | `final class` | Ausbau-Ziel `#1198`: verlustfreies Run-Length-Encoding von Eingabemasken mit Bit-Breiten-Packing (`encode`/`decode`). |
| `StateDiffInspector` | `final class` | Ausbau-Ziel `#1199`: pfadgenauer Diff (`Change(path, before, after)`) verschachtelter Snapshots. |
| `HotStateMigrator` | `final class` | Ausbau-Ziel `#1200`: `extend` übernimmt kompatible Felder, befüllt neue Felder mit Default und meldet `added`/`dropped`. |
| `InputMerkleProof` | `final class` | Ausbau-Ziel `#1220`: BLAKE3-Blätter je Eingabeframe, Hash-Kette (`chainNext`), Merkle-Wurzel mit Inklusionsbeweis (`prove`/`verify`). |
| `LwwElementSet<K, V>` | `final class` | Ausbau-Ziel `#1221`: Last-Writer-Wins-Set für `$`-Variablen mit Lamport-Stempeln, Grabsteinen und Delta (`drainChanges`/`apply`). |
| `RgaSequence<T>` | `final class` | Ausbau-Ziel `#1221`: RGA für geordnete Listen (Wegpunkte, Splines) mit Zwischenspeicher für fehlende Abhängigkeiten (`insertAfter`/`delete`/`apply`). |
| `ReplicationPrioritizer` | `final class` | Kapitel 21 (`#5052`): Prioritäts-Akkumulator für Snapshot-Budgets nach Distanz, Wichtigkeit, Wartezeit und Starvation-Boost (`Config`, `EntitySnapshotInfo`, `Allocation`). |
| `LagCompensator` | `final class` | Kapitel 21 (`#5055`): Server-seitige Trefferprüfung gegen historische OBB-Posen aus `HitboxHistory` mit geklemmtem Rückspulfenster (`RayHit`, `verifyShot`, `raycast`). |
| `HitboxHistory` | `final class` | Kapitel 21 (`#5056`): SoA-Ringpuffer pro Entität für die letzten 1000 ms mit O(log N)-Suche, linearer/NLERP-Interpolation und allokationsfreier Abfrage (`HitboxPose`, `PoseOut`, `sampleInto`). |
| `PredictedProjectile` | `final class` | Kapitel 21 (`#5057`): Client-Projektilvorhersage mit Spawn-ID-Abgleich, nahtlosem Verschmelzen ohne Doppel-Spawn, exponentiellem Versatz-Abbau und Timeout (`Authority`, `Snapshot`, `Stats`). |
| `ErrorSmoother` | `final class` | Kapitel 21 (`#5058`): Visuelle Fehlerglättung nach Reconciliation über exponentielles Abklingen mit Teleport-Snap ohne Veränderung der Simulationsposition (`Config`, `onReconciliation`, `update`). |
| `RollbackPhysicsAdapter` | `final class` | Kapitel 21 (`#5059`): Deterministischer 2D-Physikkern (Kreise/AABBs, Spatial-Hash-Broadphase, Kontakte + Warm-Start-Cache) mit bitidentischem `KP2D`-Snapshot/Restore und `RollbackStateRing`-Anbindung (`ShapeKind`, `ContactState`). |
| `RollbackEventFilter` | `final class` | Kapitel 21 (`#5060`): Rollback-sicherer Audio-/VFX-Ereignisfilter zur Duplikat-Unterdrückung bei Resimulation und Stornierung entfallener Vorhersage-Ereignisse (`Kind`, `EventKey`, `Listener`). |
| `NetReplayRecorder` | `final class` | Kapitel 21 (`#5064`): Deterministische `.kagreplay`-Aufzeichnung (`KRPL`, RLE + CRC32) bestätigter Mehrspieler-Eingaben samt Seed und End-Hash mit allokationsfreier Wiedergabe (`Header`, `ReplaySimulation`, `ReplayData`). |

## Öffentliche API-Signaturen

### `StateStore`
```java
public interface StateStore {
    void set(String key, Object value);
    Object get(String key);
    Object getOrDefault(String key, Object defaultValue);
    String getString(String key, String defaultValue);
    int getInt(String key, int defaultValue);
    double getDouble(String key, double defaultValue);
    boolean getBoolean(String key, boolean defaultValue);
    boolean has(String key);
    Object remove(String key);
    Set<String> keys();
    Map<String, Object> snapshotMap();
    void restoreMap(Map<String, Object> snapshot);
    void blockRollback();
    boolean isRollbackBlocked();
    void clear();
}
```

### `PersistentAccess`
```java
public interface PersistentAccess {
    void set(String key, Object value);
    Object get(String key);
    Object getOrDefault(String key, Object defaultValue);
    boolean has(String key);
    void markLineRead(String lineId);
    boolean isLineRead(String lineId);
    void unlockCg(String cgId);
    boolean isCgUnlocked(String cgId);
    void unlockTrack(String trackId);
    boolean isTrackUnlocked(String trackId);
    void unlockEnding(String endingId);
    boolean isEndingUnlocked(String endingId);
    void unlockAchievement(String achievementId);
    boolean isAchievementUnlocked(String achievementId);
    Set<String> getUnlockedCgs();
    Set<String> getUnlockedTracks();
    Set<String> getUnlockedEndings();
    Set<String> getUnlockedAchievements();
}
```

### `SimpleStateStore` & `SimplePersistentAccess`
```java
public class SimpleStateStore implements StateStore {
    // Alle StateStore-Methoden (synchronized) plus:
    public synchronized void resetRollbackBlock()
}

public class SimplePersistentAccess implements PersistentAccess {
    // Alle PersistentAccess-Methoden (synchronized)
}
```

### `Revertable`, `RevertableMap` & `RevertableList`
```java
public interface Revertable<S> {
    S captureState();
    void restoreState(S snapshot);
}

public class RevertableMap<K, V> extends AbstractMap<K, V> implements Revertable<Map<K, V>> {
    public RevertableMap()
    public RevertableMap(Map<? extends K, ? extends V> initial)
    public Map<K, V> captureState()
    public void restoreState(Map<K, V> snapshot)
    public static Object cloneValue(Object value)
    public static boolean deepEquals(Object a, Object b)
}

public class RevertableList<E> extends AbstractList<E> implements Revertable<List<E>> {
    public RevertableList()
    public RevertableList(int initialCapacity)
    public RevertableList(Collection<? extends E> initial)
    public List<E> captureState()
    public void restoreState(List<E> snapshot)
}
```

### `RevertableStateStore`
```java
public class RevertableStateStore implements StateStore {
    public record Checkpoint(long id, Map<String, Object> variablesSnapshot, Object runtimeSnapshot, String summary, boolean rollbackBarrierBefore) {}

    public RevertableStateStore()
    public synchronized void setRuntimeHooks(Supplier<Object> snapshotter, Consumer<Object> restorer)
    public synchronized long recordCheckpoint(String summary)
    public synchronized long recordCheckpoint(Object runtimeSnapshot, String summary)
    public synchronized boolean canRollback()
    public synchronized boolean rollback()
    public synchronized boolean canRollForward()
    public synchronized boolean rollForward()
    public synchronized boolean jumpToCheckpoint(long checkpointId)
    public synchronized Checkpoint getCurrentCheckpoint()
    public synchronized List<Checkpoint> getCheckpoints()
    public synchronized int getCursorIndex()
    public synchronized void clearCheckpoints()
    // + vollständige Implementierung aller StateStore-Methoden
}
```

### `SessionState`
```java
public final class SessionState {
    public SessionState()
    public synchronized void updatePlaytime(double dt)
    public synchronized void setFlag(String key, boolean value)
    public synchronized boolean getFlag(String key)
    public synchronized boolean getFlag(String key, boolean defaultValue)
    public synchronized boolean hasFlag(String key)
    public synchronized Boolean removeFlag(String key)
    public synchronized Map<String, Boolean> getSessionFlags()
    public synchronized Instant getSessionStartTime()
    public synchronized void setSessionStartTime(Instant sessionStartTime)
    public synchronized double getPlaytimeSeconds()
    public synchronized void setPlaytimeSeconds(double playtimeSeconds)
    public synchronized String getActiveSaveSlotId()
    public synchronized void setActiveSaveSlotId(String activeSaveSlotId)
    public synchronized Instant getLastAutoSaveTime()
    public synchronized void setLastAutoSaveTime(Instant lastAutoSaveTime)
    public synchronized void markAutoSaved()
    public synchronized void reset()
}
```

### `PersistentState` & `PreferencesState`
```java
public final class PersistentState implements PersistentAccess {
    public static final String FILE_NAME = "persistent.dat";

    public PersistentState()
    public static PersistentState load(Path savesDir) throws IOException
    public static PersistentState load(Path savesDir, ClassLoader optionalUserClassLoader) throws IOException
    public synchronized void save(Path savesDir) throws IOException
    public synchronized Set<String> getReadLines()
    public synchronized Map<String, Object> getDataSnapshot()
    public synchronized void clear()
    // + vollständige Implementierung aller PersistentAccess-Methoden
}

public final class PreferencesState {
    public static final String FILE_NAME = "preferences.json";

    public PreferencesState()
    public static PreferencesState load(Path savesDir) throws IOException
    public synchronized void save(Path savesDir) throws IOException
    public synchronized void normalizeDefaults()
    // Synchronized Getter & Setter für:
    // masterVolume, musicVolume, soundVolume, voiceVolume, ambientVolume,
    // textSpeedCps, autoForwardDelaySeconds, skipUnread, skipAfterChoices,
    // fullscreen, renderMode, language, dialogueMode, selfVoicing,
    // highContrastDyslexiaFont, uiTextScale
}
```

### `HistoryLog`
```java
public final class HistoryLog {
    public static final int DEFAULT_MAX_ENTRIES = 500;
    public record HistoryEntry(long entryId, long checkpointId, String lineId, String speakerName, String speakerColorHex, String text, String voicePath, Instant timestamp) {}

    public HistoryLog()
    public HistoryLog(int maxEntries)
    public synchronized HistoryEntry append(long checkpointId, String lineId, String speakerName, String speakerColorHex, String text, String voicePath)
    public synchronized HistoryEntry append(long checkpointId, String lineId, String speakerName, String speakerColorHex, String text, String voicePath, Instant timestamp)
    public synchronized void append(HistoryEntry entry)
    public synchronized List<HistoryEntry> getEntries()
    public synchronized List<HistoryEntry> getRecentEntries(int max)
    public synchronized void truncateAfterCheckpoint(long checkpointId)
    public synchronized void clear()
    public synchronized List<HistoryEntry> snapshot()
    public synchronized void restore(List<HistoryEntry> entries)
    public synchronized int size()
    public synchronized boolean isEmpty()
    public int getMaxEntries()
}
```

### `SaveValueCodec`, `SaveSlotData` & `SaveManager`

`public interface ProjectTypes`: `String typeName(Class<?> type)`, `Map<String, Object> saveState(Object value)`,
`Object restore(String typeName, Map<String, Object> state)`, `Object restoreEnum(String typeName, String constant)`,
`Object copy(Object value)`, `boolean sameState(Object a, Object b)`.
`static void registerProjectType(Class<?> type, ProjectTypes types)`,
`static ClassLoader projectLoader(ClassLoader parent, ProjectTypes types)`, `static boolean isProjectValue(Object value)`.
```java
public final class SaveValueCodec {
    public static final String KEY_VJAVA_CLASS = "__vjavaClass";
    public static final String KEY_FIELDS = "fields";
    public static final String KEY_KTYPE = "__ktype";

    public static Gson createGson(boolean prettyPrinting)
    public static JsonElement encode(Object value)
    public static JsonObject encodeMap(Map<String, ?> map)
    public static Object decode(JsonElement element, ClassLoader optionalUserClassLoader)
    public static Map<String, Object> decodeMap(JsonObject obj, ClassLoader optionalUserClassLoader)
}

public record SaveSlotData(SaveMetadata metadata, Map<String, Object> variables, SavedScriptPosition scriptPosition, List<HistoryLog.HistoryEntry> historyEntries) {
    public SaveSlotData withMetadata(SaveMetadata updatedMetadata)
    public record SaveMetadata(String slotId, String customName, Instant savedAt, String currentLabel, String dialoguePreview, double playtimeSeconds, String gameVersion, int thumbnailWidth, int thumbnailHeight, byte[] thumbnailPng) {}
    public record SavedStackFrame(String labelName, int statementIndex, boolean isCallBoundary) {}
    public record SavedScriptPosition(String currentLabel, int statementIndex, List<SavedStackFrame> callStack, String statusName, String activeSpeakerId, String activeSpeakerName, String activeDialogueText, boolean nvlMode, List<String> nvlLines, String activeVoicePath, SceneController.StageSnapshot stageSnapshot) {}
}

public final class SaveManager {
    public static final String SAVE_EXTENSION = ".ksav";
    public static final String QUICK_SAVE_SLOT = "quick";
    public static final String AUTO_SAVE_PREFIX = "auto_";
    public static final int DEFAULT_AUTO_SAVE_SLOTS = 3;

    public SaveManager(Path savesDir)
    public SaveManager(Path savesDir, int autoSaveSlotCount)
    public static byte[] encodeRgbaToPng(int width, int height, byte[] rgbaBytes)
    public static byte[] encodeRgbaToPng(int width, int height, byte[] rgbaBytes, boolean flipVertically)
    public static String slotIdForPage(int pageIndex, int slotIndexInPage, int slotsPerPage)
    public synchronized void saveSlot(String slotId, String customName, SaveSlotData data) throws IOException
    public synchronized void saveSlot(String slotId, SaveSlotData data) throws IOException
    public synchronized SaveSlotData loadSlot(String slotId) throws IOException
    public synchronized SaveSlotData loadSlot(String slotId, ClassLoader optionalUserClassLoader) throws IOException
    public synchronized Optional<SaveMetadata> readSlotMetadata(String slotId) throws IOException
    public synchronized List<SaveMetadata> listPageSlots(int pageIndex, int slotsPerPage) throws IOException
    public synchronized void quickSave(SaveSlotData data) throws IOException
    public synchronized SaveSlotData quickLoad(ClassLoader optionalUserClassLoader) throws IOException
    public synchronized SaveSlotData quickLoad() throws IOException
    public synchronized String autoSave(SaveSlotData data) throws IOException
    public synchronized boolean deleteSlot(String slotId) throws IOException
    public synchronized boolean slotExists(String slotId)
    public Path getSavesDir()
    public int getAutoSaveSlotCount()
}
```

### `AchievementManager`, `GalleryManager` & `EndingsManager`
```java
public class AchievementManager {
    public record AchievementDef(String id, String title, String description, String iconPath, boolean hidden) {}
    public record AchievementToast(AchievementDef achievement, Instant unlockedAt) {}

    public AchievementManager(PersistentAccess persistentAccess)
    public synchronized void register(AchievementDef achievement)
    public boolean unlock(String id)
    public synchronized boolean isUnlocked(String id)
    public synchronized Optional<AchievementToast> pollToast()
    public synchronized List<AchievementDef> getAllAchievements()
    public synchronized int getUnlockedCount()
    public synchronized int getTotalCount()
    public synchronized void setOnUnlockListener(Consumer<AchievementToast> listener)
}

public class GalleryManager {
    public record GalleryEntry(String id, String title, String category, String thumbnailPath, List<String> variationPaths, String description) {}

    public GalleryManager(PersistentAccess persistentAccess)
    public synchronized void register(GalleryEntry entry)
    public synchronized boolean unlock(String id)
    public synchronized boolean isUnlocked(String id)
    public synchronized List<GalleryEntry> getAllEntries()
    public synchronized List<GalleryEntry> getUnlockedEntries()
    public synchronized Optional<GalleryEntry> getEntry(String id)
    public synchronized int getUnlockedCount()
    public synchronized int getTotalCount()
}

public class EndingsManager {
    public record EndingDef(String id, String title, String description, String branchLabel, String parentEndingId) {}

    public EndingsManager(PersistentAccess persistentAccess)
    public synchronized void register(EndingDef ending)
    public synchronized boolean unlock(String id)
    public synchronized boolean isUnlocked(String id)
    public synchronized List<EndingDef> getAllEndings()
    public synchronized Optional<EndingDef> getEnding(String id)
    public synchronized List<EndingDef> getChildEndings(String parentEndingId)
    public synchronized double getCompletionPercentage()
    public synchronized int getUnlockedCount()
    public synchronized int getTotalCount()
}
```

### `TranslationEntry` & `LocalizationManager`
```java
public record TranslationEntry(String id, String sourceText, String translatedText, String context, int lineNumber) {}

public class LocalizationManager {
    public record TranslationBlock(String language, String id, List<TranslationEntry> entries) {}

    public LocalizationManager()
    public LocalizationManager(String defaultLanguage)
    public void setLanguage(String language)
    public synchronized String getCurrentLanguage()
    public synchronized String getDefaultLanguage()
    public synchronized void addLanguageChangeListener(Consumer<String> listener)
    public synchronized void removeLanguageChangeListener(Consumer<String> listener)
    public synchronized void indexTranslationBlocks(String projectDefaultLanguage, Collection<TranslationBlock> blocks)
    public synchronized void indexTranslations(String projectDefaultLanguage, Map<String, List<TranslationEntry>> entriesByLanguage)
    public synchronized void registerTranslation(String language, String keyOrOriginal, String translatedText)
    public synchronized void registerTranslation(String language, TranslationEntry entry)
    public synchronized String translateDialogue(String lineId, String originalText)
    public synchronized String translateUi(String key, String fallbackText)
    public synchronized String resolveLocalizedAsset(Path projectRoot, String assetPath)
    public synchronized Set<String> getAvailableLanguages()
}
```

### Erweiterte Wave P2-5..P2-9 State- & Save-APIs
- `PreferencesState`: Wave P2-5/6/7/8 Optionen sowie Wave P2-9 Typografie- & Lokalisierungs-Felder (`lineSpacing` `[1.0, 2.2]`, `letterSpacing` `[0.0, 8.0]`, `textCharFadeInEnabled`, `sharedReadLinesAcrossLanguages`).
- `PreferencesState.switchScanSeconds` `[0, 10]`: Taktintervall der Ein-Tasten-Bedienung, `0` = aus (`#1881`).
- `PreferencesState.flashProtection` (Voreinstellung `true`): Blitzschutz im Spiel (`#1882`).
- `StateStore`: atomare `transaction(Consumer<StateStore>)`-Methode; `RelationshipAffinityTracker.setBounds(min, max)` und `addTierThresholdListener`.
- `AchievementBackend` (`OfflineAchievementBackend`) sowie `SaveRepository` (`InMemorySaveRepository`, `FileSaveRepository` mit `cleanupOrphanedTempFiles` & `validateSlotId`).
- `StateCoreEnhancements` & `SaveWorkflowServices`: Typsichere Nested Views, `BigDecimal`-Währungsarithmetik, `ObservableStateBus`, `DeltaRollbackBuffer`, HMAC-SHA256-Integrität, `.vsave`-Pakete, Cloud-Sync-Union-Merge, Profil-Trennung, Quick-Save-Ring `quick-1..quick-3`, Trash-Undo, Batch-Migration-QA sowie JSON-Schema in `docs/SAVE_SCHEMA.md`.

### P0-Welle 3: Binär-Snapshots, HAMT, Merkle-DAG, Merge & Krypto (#2222–#2226)
```java
public final class KStateV2Codec {
    public static final int HEADER_SIZE = 64;
    public static final int FORMAT_VERSION = 2;
    public record Snapshot(long schemaFingerprint, Map<String, Object> values) {}
    public byte[] encode(Map<String, ?> state)
    public byte[] encode(Map<String, ?> state, long schemaFingerprint)
    public Snapshot decode(byte[] data)                // wirft CorruptSaveHeaderException
    public static byte[] leb128(long value)
}

public final class PersistentStateTrie {
    public static PersistentStateTrie empty()
    public static PersistentStateTrie of(Map<String, ?> values)
    public PersistentStateTrie put(String key, Object value)
    public PersistentStateTrie remove(String key)
    public Object get(String key)
    public boolean containsKey(String key)
    public int size()
    public PersistentStateTrie fork()                  // O(1), teilt die Wurzel
    public boolean sharesRootWith(PersistentStateTrie other)
    public void forEach(BiConsumer<String, Object> action)
    public int nodeCount()
    public static double sharedNodeRatio(PersistentStateTrie previous, PersistentStateTrie next)
}

public final class Blake3 {
    public static final int HASH_LENGTH = 32;
    public static byte[] hash(byte[] input)
    public Blake3 update(byte[] input, int offset, int length)
    public byte[] digest()
}

public final class ContentHash implements Comparable<ContentHash> {
    public static ContentHash of(byte[] data)
    public static ContentHash fromBytes(byte[] hashBytes)
    public byte[] toBytes()
    public String toHex()
}

public record TimelineNode(ContentHash id, ContentHash payloadHash, List<ContentHash> parents, ChoiceEdge edge) {
    public static TimelineNode create(ContentHash payloadHash, List<ContentHash> parents, ChoiceEdge edge)
    public static ContentHash computeId(ContentHash payloadHash, List<ContentHash> parents, ChoiceEdge edge)
    public record ChoiceEdge(String choiceId, int optionIndex, String label) {
        public static ChoiceEdge none(String label)
    }
}

public final class MerkleTimelineDag {
    public synchronized TimelineNode commit(byte[] payload, List<ContentHash> parents, TimelineNode.ChoiceEdge edge)
    public synchronized TimelineNode commitState(Map<String, ?> state, List<ContentHash> parents, TimelineNode.ChoiceEdge edge)
    public synchronized Optional<TimelineNode> node(ContentHash id)
    public synchronized Optional<byte[]> payload(ContentHash payloadHash)
    public synchronized Map<String, Object> state(ContentHash nodeId)
    public synchronized int nodeCount()
    public synchronized int payloadCount()
    public synchronized int generation(ContentHash nodeId)
    public synchronized Set<ContentHash> ancestors(ContentHash nodeId)
    public synchronized Optional<ContentHash> lowestCommonAncestor(ContentHash a, ContentHash b)
    public int importFrom(MerkleTimelineDag other)
    public synchronized boolean verify()
}

public final class VectorClock {
    public enum Order { BEFORE, AFTER, EQUAL, CONCURRENT }
    public static VectorClock empty()
    public static VectorClock of(Map<String, Long> counters)
    public VectorClock increment(String deviceId)
    public VectorClock merge(VectorClock other)
    public Order compare(VectorClock other)
    public long get(String deviceId)
    public Map<String, Long> counters()
}

public final class ThreeWayMergeEngine {
    public enum Resolution { LOCAL, REMOTE, SAME, CLOCK_LOCAL, CLOCK_REMOTE, COMBINED }
    public record FieldDecision(String key, Resolution resolution, Object value) {}
    public record FieldMerge(Map<String, Object> state, List<FieldDecision> conflicts) {}
    public record MergeResult(ContentHash head, Optional<ContentHash> base, Map<String, Object> state,
                              VectorClock clock, List<FieldDecision> conflicts) {}
    public MergeResult merge(MerkleTimelineDag dag, ContentHash localHead, VectorClock localClock,
                             ContentHash remoteHead, VectorClock remoteClock, String mergingDevice)
    public FieldMerge mergeFields(Map<String, ?> base, Map<String, ?> local, Map<String, ?> remote,
                                  VectorClock localClock, VectorClock remoteClock)
    public List<FieldDecision> mergePersistent(PersistentAccess base, PersistentAccess local, PersistentAccess remote,
                                               VectorClock localClock, VectorClock remoteClock, PersistentAccess target)
}

public final class Hkdf {
    public static byte[] extract(byte[] salt, byte[] ikm)
    public static byte[] expand(byte[] prk, byte[] info, int length)
    public static byte[] derive(byte[] salt, byte[] ikm, byte[] info, int length)
}

public final class XChaCha20Poly1305 {
    public static final int KEY_LENGTH = 32, NONCE_LENGTH = 24, TAG_LENGTH = 16;
    public static byte[] encrypt(byte[] key, byte[] nonce, byte[] aad, byte[] plaintext)
    public static byte[] decrypt(byte[] key, byte[] nonce, byte[] aad, byte[] ciphertext) throws AEADBadTagException
    public static byte[] hChaCha20(byte[] key, byte[] nonce16)
}

public final class CrossSaveCipher {
    public static final String HKDF_INFO = "KAGAYAKI/cross-save/v1";
    public record Opened(byte[] header, byte[] payload) {}
    public CrossSaveCipher(byte[] masterSecret, byte[] salt)
    public CrossSaveCipher(byte[] masterSecret, byte[] salt, SecureRandom random)
    public byte[] seal(byte[] header, byte[] payload)
    public byte[] seal(byte[] header, byte[] payload, byte[] nonce)
    public Opened open(byte[] envelope) throws AEADBadTagException
}
```
- `SimplePersistentAccess` ergänzt `getReadLines()` und `getDataSnapshot()` (Aufzählung für `mergePersistent`).

### P0-Welle 9: Reaktive Signals & MVVM-Data-Binding (#1824)
```java
public final class SignalGraph {
    public UiSignal signal(String name, double initial)
    public UiSignal signalOf(String name, Object initial)
    public ComputedSignal computed(String name, ComputedSignal.Computation computation, SignalNode... dependencies)
    public void batch(Runnable changes)
    public int size()
    public long propagations()
}

public abstract class SignalNode {
    public String name() / SignalGraph graph()
    public double getDouble() / Object getValue()
    public int dependentCount() / bindingCount()
    public SignalBinding bind(SignalBinding.Sink sink)
}

public final class UiSignal extends SignalNode {
    public void setDouble(double newValue)
    public void setValue(Object newValue)
}

public final class ComputedSignal extends SignalNode {
    public interface Computation { double compute(double[] inputs); }
    public long recomputeCount()
    public int dependencyCount()
}

public final class SignalBinding {
    public interface Sink { void onSignal(SignalNode node); }
    public SignalNode source() / long invocations() / boolean isDisposed()
    public void dispose()
}

public final class SignalStateStore implements StateStore {
    public SignalStateStore(StateStore delegate)
    public SignalStateStore(StateStore delegate, SignalGraph graph)
    public SignalGraph graph() / StateStore delegate()
    public UiSignal signal(String path)
    public Set<String> observedPaths()
}
```

### P0-Welle 13: Quest- & Missions-DAG (#4026)
```java
public final class QuestGraph {
    public enum NodeKind { START, OBJECTIVE, ENDING }
    public record Node(String id, NodeKind kind, String title) {}
    public record Edge(String from, String to, QuestPrecondition gate) {}
    public static Builder builder(String questId)
    public static QuestGraph parse(String text)          // IllegalStateException bei Zyklen
    public String id() / String startId() / Node node(String id) / List<Node> nodes() / List<Edge> edges()
    public List<Edge> outgoing(String nodeId) / List<String> endings()
    public static final class Builder {
        public Builder node(String id, NodeKind kind, String title)
        public Builder edge(String from, String to, QuestPrecondition gate)
        public QuestGraph build()
    }
}

public interface QuestPrecondition {
    boolean test(StateStore state);
    String describe();
    static QuestPrecondition always() / flag(String key) / notFlag(String key)
    static QuestPrecondition compare(String key, String operator, double value)
    static QuestPrecondition equalsValue(String key, String value, boolean negate)
    static QuestPrecondition all(List<QuestPrecondition> terms)
    static QuestPrecondition parse(String text)        // "has_map && !alarm && army >= 10"
}

public final class QuestTracker {
    public enum Status { INACTIVE, ACTIVE, COMPLETED }
    public QuestTracker(QuestGraph graph, StateStore state)
    public Status status() / String activePhase() / String ending() / List<String> path() / boolean isDone(String id)
    public String start()
    public String completeObjective(String objectiveId)
    public boolean advance()
}
```

### P0-Welle 20: Deterministische Welt & Rollback-Ring (#5023, #5024)
```java
public final class DeterministicWorld {
    public static final int MAGIC = 0x4B445731, HEADER_BYTES = 24, SLOT_BYTES = 24;
    @FunctionalInterface public interface TickSystem { void tick(DeterministicWorld world, long tick, long input); }
    public DeterministicWorld(long seed, int capacity)
    public DeterministicWorld addSystem(TickSystem system)
    public int spawn(int x, int y, int vx, int vy, int value); public boolean despawn(int id)   // kleinster freier Slot
    public void step(long input); public void run(long[] tape)
    public int nextAlive(int fromId); public boolean isAlive(int id)
    public long nextRandom(); public int nextInt(int bound)
    public int x(int id); y; vx; vy; data; setPosition(id, x, y); setVelocity(id, vx, vy); setData(id, v)
    public long tick(); public int entityCount(); public int capacity(); public long stateHash()
    public int serializedSize(); public void writeTo(ByteBuffer out); public void readFrom(ByteBuffer in)
}

public final class RollbackStateRing {
    public static final int DEFAULT_PAGE_SIZE = 4096;
    public RollbackStateRing(int capacity, int maxStateBytes); public RollbackStateRing(int capacity, int maxStateBytes, int pageSize)
    public void save(long tick, ByteBuffer state)        // [position, limit), Position bleibt; verwirft Ticks >= tick
    public int load(long tick, ByteBuffer dst)           // -1 wenn nicht vorhanden; rückt dst.position vor
    public boolean contains(long tick); public int length(long tick); public long oldestTick(); public long newestTick()
    public void clear(); public int size(); public int capacity(); public int pageSize(); public int freePages()
    public int poolBytes(); public int lastSaveCopiedPages(); public long pagesCopied(); public long pagesShared()
}
```
- Gemessen (`RollbackStateRingTest`, unter JaCoCo): 64-KiB-Zustand Median ≈ 7 µs speichern / ≈ 3 µs laden.
- `DeterministicWorld` vermeidet Gleitkomma vollständig; Hash-Gleichheit über getrennte JVMs (andere GC/JIT-Stufe/
  Locale/Zeitzone) prüft `DeterministicWorldTest` per Kindprozess.

### P1-Welle 8: Continuations, Schema-Migration & Input-Tape (#1038, #1039, #1051)
```java
public record ScriptContinuation(long tick, List<CoroutineState> coroutines, List<Integer> active) {
    public static final int MAGIC = 0x4B434E54, VERSION = 1;
    public static final Object UNIT;
    public record CoroutineState(String function, int state, int programCounter, int line, double sleepRemaining,
                                 boolean awaitPending, int waiterId, int childId, boolean registered, Object result,
                                 List<Object> slots)
    public record AdtValue(String kind, String typeName, String ctorName, List<String> fieldNames, List<Object> values)
    public record CoroutineRef(int id)
    public byte[] toBytes(); public static ScriptContinuation fromBytes(byte[] data)
    public String toJson(); public static ScriptContinuation fromJson(String json)
}

public record StructSchema(Kind kind, String name, int version, List<Field> fields) {
    public enum Kind { STRUCT, ENUM }
    public record Field(String name, String type)
    public static StructSchema struct(String name, int version, String... namesAndTypes)
    public static StructSchema enumeration(String name, int version, String... variants)
    public List<String> fieldNames(); public String canonicalForm(); public String fingerprint()
}

@Retention(RUNTIME) @Target(METHOD)
public @interface Migrate { String type(); int from(); int to(); }

public final class StructSchemaRegistry {
    public static final String FORMAT = "KSCHEMA1", VARIANT_FIELD = "$variant";
    public record Instance(String type, Map<String, Object> fields)
    public static final class SchemaMigrationException extends IllegalStateException
    public StructSchemaRegistry register(StructSchema schema); public StructSchema schema(String type)
    public StructSchemaRegistry migration(String type, int from, int to, UnaryOperator<Map<String, Object>> converter)
    public StructSchemaRegistry registerMigrations(Object holder)       // @Migrate-Methoden
    public String toJson(List<Instance> instances)
    public List<Instance> fromJson(String json)
}

public final class InputTape {
    public static final int MAGIC = 0x4B545031, VERSION = 1;
    public interface Simulation { void step(long tick, long mask); void capture(float[] out); }
    public record ReplayResult(long ticks, int snapshots, long firstMismatch, float[] finalState) { public boolean bitExact() }
    public InputTape(int snapshotWidth)
    public void record(long tick, long mask); public void recordSnapshot(long tick, float[] state)
    public long maskAt(long tick); public long length(); public int runCount(); public int snapshotCount()
    public int snapshotWidth()
    public ReplayResult replay(Simulation simulation, long ticks)
    public byte[] toBytes(); public static InputTape fromBytes(byte[] bytes)
}
```
- `ScriptContinuation` ist interpreterunabhängig (das Paket darf `parser` nicht importieren); Erzeugen/Anwenden über
  `de.swfdtf.parser.CoroutineScheduler.capture()`/`restore(...)`. Nicht serialisierbare Slot-Werte (Lambdas,
  Builtins) werden beim Capture abgelehnt.
- `@Migrate` ist das Java-Gegenstück zu `@migrate(from=1, to=2)`; die vJava-Syntax selbst wird vom Parser noch nicht
  erkannt.

### P1-Welle 9: Timeline-GC, LCA, Merge-Policies & Cloud-Sync (#2233, #2235–#2239)
```java
public final class TimelineGarbageCollector {
    public enum PinKind { STORY_ANCHOR, ENDING, NAMED_SAVE, BOOKMARK, HEAD }
    public record Pin(ContentHash node, PinKind kind, String name)
    public record GcReport(int markedNodes, int sweptNodes, int sweptPayloads, Set<ContentHash> swept)
    public TimelineGarbageCollector pin(ContentHash node, PinKind kind, String name)
    public boolean unpin(PinKind kind, String name); public List<Pin> pins()
    public Set<ContentHash> mark(MerkleTimelineDag dag, Collection<ContentHash> extraRoots)
    public GcReport collect(MerkleTimelineDag dag); public GcReport collect(MerkleTimelineDag dag, Collection<ContentHash> extraRoots)
}
// MerkleTimelineDag: neu public List<TimelineNode> nodesInTopologicalOrder(); package-privat int retainNodes(Set<ContentHash>)

public final class CommonAncestorFinder {
    public static CommonAncestorFinder build(MerkleTimelineDag dag)
    public Optional<ContentHash> lowestCommonAncestor(ContentHash a, ContentHash b)
    public int depth(ContentHash node); public int size(); public int mergeCount()
}

public enum FieldMergePolicy { LWW, MAX, SET_UNION, COUNTER_SUM, PROMPT_USER }
@Retention(RUNTIME) @Target(FIELD) public @interface MergePolicy { FieldMergePolicy value(); String variable() default ""; }
public final class FieldMergePolicyRegistry {
    public record Side(Map<String, ?> state, VectorClock clock, long timestampMillis)
    public record PolicyDecision(String key, FieldMergePolicy policy, Object value, boolean resolved)
    public record PolicyMerge(Map<String, Object> state, List<PolicyDecision> decisions, List<String> promptConflicts) { boolean needsUser() }
    public FieldMergePolicyRegistry register(String variable, FieldMergePolicy policy)
    public Optional<FieldMergePolicy> policy(String variable)
    public FieldMergePolicyRegistry registerAnnotated(Class<?> holder)
    public int registerFromVJava(String source)
    public PolicyMerge merge(Map<String, ?> base, Side local, Side remote)
}

public final class CloudSyncManifestLog {
    public enum EntryKind { SLOT, BRANCH }
    public record CatalogEntry(String id, EntryKind kind, long revision, String contentHashHex, long modifiedMillis, String deviceId)
    public record TombstoneEntry(String id, EntryKind kind, long deletedRevision, long deletedAtMillis,
                                 long expiresAtMillis, String deviceId, String signatureHex) { byte[] signedBytes() }
    public record Snapshot(List<CatalogEntry> entries, List<TombstoneEntry> tombstones)
    public record SyncResult(int adoptedEntries, int adoptedTombstones, int suppressedEntries, int rejectedTombstones)
    public CloudSyncManifestLog(String deviceId, byte[] signingKey, Duration ttl, LongSupplier clock)
    public CatalogEntry put(String id, EntryKind kind, String contentHashHex)
    public Optional<TombstoneEntry> delete(String id)
    public List<CatalogEntry> catalog(); public boolean contains(String id); public List<TombstoneEntry> tombstones()
    public boolean verify(TombstoneEntry tomb); public Snapshot snapshot()
    public SyncResult mergeFrom(Snapshot remote); public SyncResult syncWith(CloudSyncManifestLog other)
    public int purgeExpired(); public String toJson(); public static Snapshot snapshotFromJson(String json)
}

public final class MerkleSyncClient {
    public static final int MIN_CHUNK = 16384, MAX_CHUNK = 65536, DELTA_BLOCK = 32;
    public record ChunkRef(ContentHash hash, long offset, int length)
    public record Manifest(String saveName, ContentHash root, List<ChunkRef> chunks, long totalBytes)
    public record UploadReport(int totalChunks, int uploadedChunks, int deltaChunks, long payloadBytes,
                               long protocolBytes, ContentHash root)
    public interface CloudEndpoint { root, missing, putChunk, putDelta, commit }
    public static final class InMemoryCloud implements CloudEndpoint { byte[] download(String); long receivedPayloadBytes() }
    public MerkleSyncClient(CloudEndpoint cloud)
    public static Manifest manifest(String saveName, byte[] data)
    public UploadReport upload(String saveName, byte[] save)
    public static byte[] encodeDelta(byte[] base, byte[] target); public static byte[] applyDelta(byte[] base, byte[] delta)
}

public final class ConflictQuarantineStore {
    public record SaveVariant(String deviceId, ContentHash head, VectorClock clock, Instant savedAt, String chapterName)
    public record ConflictBranch(String branchId, SaveVariant variant, Map<String, Object> state) { String label() }
    public record ConflictCase(String conflictId, Optional<ContentHash> base, List<String> fields,
                               List<ConflictBranch> branches, Optional<String> chosenBranchId)
    public record Outcome(Optional<ContentHash> head, Optional<PolicyMerge> merge, Optional<ConflictCase> conflict) { boolean quarantined() }
    public ConflictQuarantineStore(MerkleTimelineDag dag, FieldMergePolicyRegistry policies)
    public Outcome mergeOrQuarantine(SaveVariant local, SaveVariant remote)
    public List<ConflictCase> pending(); public List<ConflictCase> all()
    public ConflictBranch resolve(String conflictId, String branchId); public Set<ContentHash> pinnedNodes()
}
```
- `CommonAncestorFinder` ist exakt (identisch zu `MerkleTimelineDag.lowestCommonAncestor`: höchste Generation,
  Gleichstand kleinster Hash), auch mit Merge-Knoten. Aufwand `O(m + |S(a)|·|S(b)|·log N)`, ohne Merges `O(log N)`.
  JMH: `CommonAncestorFinderBenchmark` (`./gradlew jmhBench -PjmhArgs=CommonAncestorFinder`).
- `@MergePolicy` in vJava wird von `FieldMergePolicyRegistry.registerFromVJava` gelesen, nicht vom Parser.
- `MerkleSyncClient` sendet Deltas nur, wenn die Cloud-Wurzel dem letzten eigenen Sync entspricht (Basis-Chunks
  nachweislich vorhanden); sonst vollständige Chunks.
- Tombstones schützen nur bis zur TTL; ein Gerät, das länger offline war, kann danach einen Zombie-Eintrag zurückbringen.

### P1-Welle 9/10: Schlüsseltresor, Signaturen, Segment-AEAD, Rotation, WAL & Save-Codecs (#2240–#2243, #2248, #2249)
```java
public final class Argon2id {
    public record Params(int iterations, int memoryKiB, int parallelism, int tagLength)
    public static byte[] hash(byte[] password, byte[] salt, Params params)
    public static byte[] hash(byte[] password, byte[] salt, byte[] secret, byte[] associatedData, Params params)
}

public final class KeyDerivationVault implements AutoCloseable {
    public static final Argon2id.Params DEFAULT_PARAMS; // t=3, m=65536 KiB, p=1, 32 Byte
    public interface Keyring { String name(); boolean isTestKeyring(); Optional<byte[]> load(String, String); void store(String, String, byte[]) }
    public static final class TestKeyring implements Keyring; public static final class OsKeyring implements Keyring
    public enum Platform { MACOS, WINDOWS, LINUX }
    public KeyDerivationVault(Keyring keyring, Argon2id.Params params)
    public static KeyDerivationVault createDefault()
    public static Keyring detectKeyring(Map<String, String> env, String osName, Predicate<String> commandAvailable)
    public void bindRenderThread(Thread thread)
    public CompletableFuture<byte[]> deriveFromPassphrase(char[] passphrase, byte[] salt)
    public byte[] deriveBlocking(char[] passphrase, byte[] salt)
    public CompletableFuture<byte[]> platformMasterKey(String account)
}

public final class Ed25519SaveManifestSigner {
    public Ed25519SaveManifestSigner(PrivateKey signingKey)
    public byte[] sign(Map<String, String> entries)
    public static SortedMap<String, String> verify(PublicKey publicKey, byte[] signedManifest) throws SignatureException
}

public final class SegmentedAeadStream {
    public static final int CHUNK_SIZE = 65536, TAG_LENGTH = 16, HEADER_LENGTH = 37;
    public static OutputStream encrypting(OutputStream sink, byte[] masterKey)
    public static InputStream decrypting(InputStream source, byte[] masterKey) // StreamTamperException
}

public final class KeyRotationMigrator {
    public enum Phase { READ, TEMP_WRITTEN, VERIFIED, SWAPPED }
    public record Report(int rotated, int alreadyCurrent, int staleTempFilesRemoved)
    public KeyRotationMigrator(Map<Integer, byte[]> activeKeys, SecureRandom random)
    public byte[] read(Path slot); public void write(Path slot, int keyId, byte[] plaintext)
    public Report rotate(List<Path> slots, int newKeyId, ProgressHook hook)
}

public final class WriteAheadSaveLog implements AutoCloseable {
    public record Recovery(int recoveredRecords, long truncatedBytes)
    public static WriteAheadSaveLog open(Path file, boolean syncEachRecord)
    public void append(byte[] payload); public List<byte[]> replay(); public void checkpointCompleted()
}

public interface BinaryCodec<T> {
    void encode(T value, Writer out); T decode(Reader in); byte[] toBytes(T value); T fromBytes(byte[] bytes)
}
public final class SchemaRegistryCompiler extends AbstractProcessor // javac -processor de.swfdtf.state.SchemaRegistryCompiler
```
- Argon2id läuft sequenziell über die Spuren (≈ 0,28 s für t=3, m=64 MiB auf Apple M3) und belegt 64 MiB Heap.
- `OsKeyring` ruft `security` (macOS), `secret-tool` (Linux, Geheimnis via stdin) bzw. PowerShell-DPAPI (Windows,
  Blob unter `%APPDATA%/KAGAYAKI/keyring`) auf; Tests führen diese Kommandos nicht aus.
- `SchemaRegistryCompiler` ist im Test-Source-Set aktiv (`testAnnotationProcessor` in `build.gradle`); Codecs
  unterstützen Primitive, `String`, `byte[]` und verschachtelte `@SaveRecord`-Records.

### P1-Welle 10: Schema-Evolution, Streaming-Saves, Quests, Fraktionen (#2250, #2251, #4041–#4043, #4048)
```java
public final class SchemaEvolutionValidator {
    public enum Compatibility { BACKWARD, FORWARD, FULL }
    public record FieldSpec(String name, String type, boolean required)
    public record Snapshot(String recordName, Compatibility compatibility, List<FieldSpec> fields) { static Snapshot parse(String); String format() }
    public static Snapshot snapshotOf(Class<?> recordType, Compatibility compatibility)
    public static List<String> validate(Snapshot historic, Class<?> recordType)
    public static List<String> discover(Path classesDir) throws IOException
    public static int run(String[] args, PrintStream out, PrintStream err)   // 0 ok, 1 Verstöße, 2 Fehler
    public static void main(String[] args)                                     // System.exit(1) bei Verstößen
}
public @interface DeprecatedField { String name(); String fallback(); }

public final class StreamingSaveWriter {
    public record SegmentData(StreamingSaveReader.Segment segment, byte[] data, StreamingSaveReader.Codec codec)
    public static void write(Path target, List<SegmentData> segments) throws IOException
}
public final class StreamingSaveReader implements AutoCloseable {
    public enum Segment { METADATA, THUMBNAIL, TIMELINE, STATE }
    public enum Codec { STORED, DEFLATE }
    public static StreamingSaveReader open(Path file) throws IOException
    public static SlotPreview readPreview(Path file) throws IOException
    public Optional<TocEntry> entry(Segment segment); public Optional<byte[]> read(Segment segment) throws IOException
}

public final class QuestEventBus {
    public <T extends QuestEvent> Runnable subscribe(Class<T> type, Consumer<? super T> listener)
    public void publish(QuestEvent event); public int listenerCount(Class<? extends QuestEvent> type)
}
public final class QuestDefinition {
    public static Builder builder(String questId)   // objective, phase, onFail, onSuccess, reward, build
    public List<Transition> transitions(String phaseId) // leer definiert = AllOf(Pflichtziele) → Abschluss
}
public final class QuestJournal {
    public enum Status { LOCKED, INACTIVE, ACTIVE, COMPLETED, FAILED }
    public QuestJournal(QuestEventBus bus)
    public void register(QuestDefinition def, boolean locked); public void start(String questId)
    public Status status(String questId); public String phase(String questId)
    public int progress(String questId, String objectiveId); public List<JournalEntry> journal(String questId)
}
public final class FactionReputationSystem {
    public void registerFaction(String faction, int initial)
    public void setInterference(String source, String target, double factor)
    public void addThreshold(String faction, int threshold); public void addListener(Consumer<ReputationEvent> l)
    public void change(String faction, int delta); public int reputation(String faction); public Tier tier(String faction)
}
```
- `verifySaveSchema` (in `check`): `-PsaveSchemaScan=<dir>`, `-PsaveSchemaSnapshots=<dir>`, `-PsaveSchemaUpdate`.
  Ohne Snapshot nur Warnung; im Main-Code gibt es derzeit keine `@SaveRecord`-Typen.
- `QuestJournal`/`QuestDefinition` ergänzen `QuestGraph`/`QuestTracker` (Phasen statt Einzelknoten); der
  Laufzeitzustand liegt im Speicher, nicht im `StateStore`.

### P1-Welle 10/11, Teil A: Kalender, Achievements, Replikation, Vorhersage (#4050, #4051, #5034, #5035, #5037, #5038)
```java
public final class WorldClock {
    public WorldClock(Config config); public WorldClock(Config config, long startMinutes)
    public void registerWindow(String id, int startMinuteOfDay, int endMinuteOfDay, Consumer<ClockEvent> onEnter, Consumer<ClockEvent> onExit)
    public void addListener(Consumer<ClockEvent> l); public void advanceMinutes(long m); public void advanceHours(long h); public void advanceReal(double s)
    public CalendarDate date(); public DayPart dayPart(); public long totalMinutes()
}
public class AchievementManager {   // zusätzlich zu register/unlock
    public void attachProfile(AchievementProfileStore store)
    public void registerCounter(String id, long target); public long addProgress(String id, long delta); public long getProgress(String id)
    public void registerTrigger(String id, BooleanSupplier c); public int evaluateTriggers(); public Optional<Instant> unlockTime(String id)
}
public final class SnapshotReplicator {
    public static final class Server<T> { Server(ReplicaAdapter<T> a); int record(Map<Integer,T> e, Map<Integer,Integer> owners); void ack(int client, int tick); byte[] encode(int client); byte[] encodeFull(int client) }
    public static final class Client<T> { Client(ReplicaAdapter<T> a); int apply(byte[] packet) /* -1 = verworfen */; boolean read(int id, T target); int latestTick() }
}
public final class PredictionReconciler<S, I> { int predict(I input); double reconcile(int ackSeq, S authoritative); S state(); double maxCorrection() }
public final class InterpolationBuffer { void add(double serverTime, double receiveTime, double[] v); double[] sample(double localTime); double currentDelay() }
```
- `ReplicatedFieldCompiler` ist zusammen mit `SchemaRegistryCompiler` per `-processor` für `compileTestJava` aktiv
  (`build.gradle`); Felder müssen nicht-privat/nicht-final/primitiv sein, maximal 64 je Klasse.
- Achievements: Die Profil-Datei (`attachProfile`) ist maßgeblich für Unlock-Status und -Zeitpunkt; ohne Profil
  bleibt das bisherige Verhalten über `PersistentAccess` unverändert.

### P1-Welle 10/11, Teil B: Desync-Erkennung, Netz-Entitäten, Interest-Management (#5043, #5048, #5051)
```java
public final class DesyncDetector {
    public record Checksum(long tick, long hash)
    public record Desync(String peer, long checkpointTick, long lastAgreedTick)
    public DesyncDetector(int interval, int historyTicks)
    public static long hashFloats(float[] values)                      // rohe Bitmuster, keine Toleranz
    public Optional<Checksum> recordLocal(long tick, long hash)        // Prüfsumme zum Senden, wenn tick % interval == 0
    public void receive(String peer, Checksum checksum)
    public long[] localHistory(long fromTick, long toTick)             // Antwort auf die Anfrage eines Peers
    public OptionalLong resolve(String peer, long fromTick, long[] peerHashes)   // exakter erster abweichender Tick
    public List<Desync> desyncs(); public OptionalLong firstDivergentTick()
}
public final class NetEntityRegistry {
    public record NetEntity(long id, String prefab, byte[] initialState)
    public NetEntityRegistry(int peerId, Set<String> knownPrefabs)
    public NetEntity spawn(String prefab, byte[] initialState); public boolean despawn(long id)
    public static byte[] encodeSpawn(NetEntity e); public static byte[] encodeDespawn(long id)
    public void apply(byte[] message); public List<byte[]> snapshotMessages()
    public NetEntity get(long id); public Map<Long, NetEntity> entities(); public int size()
}
public final class InterestGrid {
    public record Entry(int id, float x, float y, int groupMask, float priority, byte[] payload)
    public record Selection(int[] entityIds, int bytes)
    public InterestGrid(float cellSize)
    public void put(int id, float x, float y, int groupMask, float priority, byte[] payload); public void remove(int id)
    public void setViewer(int clientId, float x, float y, float radius, int groupMask); public void removeViewer(int clientId)
    public int[] relevant(int clientId)                                // sortiert, exakt (Kreis + Gruppen-Maske)
    public Selection select(int clientId, int budgetBytes)             // Prioritätsakkumulation, kein Verhungern
    public byte[] encode(int[] entityIds)
}
```
- Die Bandbreitenmessung (`InterestGridTest`) zählt serialisierte Bytes (`encode`) gegen einen Voll-Broadcast aller Entitäten.
- `DesyncDetector` erwartet, dass der Aufrufer die Tick-Hash-Historie lang genug hält (`historyTicks` ≥ Intervall + Latenz).

### `AccessibilityProfileShare` (#1974)
```java
public final class AccessibilityProfileShare { public static String exportJson(PreferencesState preferences, Map<String, Integer> keys); public static String exportCode(PreferencesState preferences, Map<String, Integer> keys); public static void importProfile(String profile, PreferencesState preferences, Map<String, Integer> known, ObjIntConsumer<String> bind) }
```
`SaveSlotData.journal` (`#1972`) trägt den Notizblock je Spielstand; `PreferencesState` hat neu `streamerMode`, `uiRumble` und `hudLayout`, seit Teil A11 auch `captionPreset` und `clickRipples`.

### Kapitel 5, A12 (Restliche P4)

- `PreferencesState`: Eingabe-Timing, `staticStatusVignette`, `pauseOnFocusLoss`, `resumeOnClick`.
- `QuestJournal.questIds()`.
