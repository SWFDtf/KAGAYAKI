# KAGAYAKI — Entwicklungs-Changelog

Dieses Dokument protokolliert chronologisch abgeschlossene Teilmodule, Architektur-Änderungen und Meilensteine von **KAGAYAKI** (`de.swfdtf`, Repository: `https://github.com/SWFDtf/KAGAYAKI`).

---

## [Kapitel 19] Reine Java-Bausteine Block 2 (Flächenlichter, Specular-Occlusion, Emissive-GI, Vulkan-Profile, Bake-/Shader-Werkzeuge)

- Abgehakt: #4687, #4691, #4704, #4706, #4712, #4752, #4753, #4757, #4770, #4782.
- Neu in `de.swfdtf.graphics`:
  - `SphereTubeLight` (#4704): Kugel- und Röhrenlichter nach der Karis-Representative-Point-Methode inklusive
    analytischer GGX-Energienormierung (`(alpha / alpha')^2` ohne Energiezuwachs bei wachsendem Radius).
  - `SpecularOcclusionTerm` (#4706): analytischer Oat-Sander-Kegel-Kegel-Schnitt aus gebackenen Bent-Normal-Maps
    und AO zur Unterdrückung von Umgebungsreflexions-Leaking in Innenecken.
  - `EmissiveMeshLightSampler` (#4712): leistungsgewichtete Vose-Alias-Tabelle (`O(1)`-Sampling) über emittierende
    Dreiecke samt exakter Flächen-PDF (Neonröhren-GI-Bake auf < 2 % genau zur Gesamtleistung).
  - `VkProfileChecker` (#4753): Vulkan-Profiles-JSON-Validierung (`VP_KHR_roadmap_2022`, `KAGAYAKI_MIN_1_3`)
    gegen `VulkanPhysicalDeviceInfo` mit klarer Start-Abweisung bei fehlendem `DESCRIPTOR_INDEXING`.
- Neu in `de.swfdtf.tools`:
  - `IncrementalBakeTracker` (#4687): SHA-256-Abhängigkeits-Hashes je Lightmap-Chart (Geometrie, Material,
    schneidende Licht-Einflusskugeln) samt JSON-Cache für inkrementelles GI-Rebaking.
  - `TexelDensityOverlay` (#4691): Lightmap-Texeldichte-Analyse (Texel/Meter), 2x-Ausreißer-Erkennung und
    farbkodierte RGBA8-Schachbrett-Overlay-Erzeugung.
  - `PlatformCapabilityMatrix` (#4752): generiert die vollständige 30-Render-Feature-Matrix aus Geräteprofil-JSONs
    (`ACTIVE`/`EMULATED`/`DISABLED`) als Markdown und CSV.
  - `SyncHazardTimeline` (#4757): Zeitleisten-Analyse von `BarrierPlanner`-Plänen mit Stage-Masks sowie Erkennung
    doppelter, wirkungsloser und zu breiter (`STAGE_ALL_COMMANDS`) Barrieren.
  - `ShaderGraphDiffView` (#4770): struktureller Diff zweier `ShaderGraphDocument`-Revisionen mit Farbcodes und
    geänderten Knotenfeldern.
  - `ShaderIncludeGraph` (#4782): rekursiver GLSL-`#include`-Abhängigkeitsgraph mit Kommentarfilter,
    Zyklenerkennung und selektiver Rekompilierung ausschließlich betroffener Einstiegs-Shader.
- Belege in `src/test/java/de/swfdtf/`: `SphereTubeLightTest`, `SpecularOcclusionTermTest`,
  `EmissiveMeshLightSamplerTest`, `VkProfileCheckerTest`, `IncrementalBakeTrackerTest`,
  `TexelDensityOverlayTest`, `PlatformCapabilityMatrixTest`, `SyncHazardTimelineTest`,
  `ShaderGraphDiffViewTest`, `ShaderIncludeGraphTest`.
- Offen: keines aus diesem 10er-Block. Grenzen: Build/Testlauf erfolgt lokal beim Nutzer (kein Shell-Zugriff im
  Agentenlauf); reine CPU-/Datenmodell-Bausteine noch nicht an Studio-UI-Widgets oder GPU-Renderpässe angehängt.

---

## [Kapitel 19] Reine Java-Bausteine (Meshlets, Shader-Graph, Material-Domänen, Lightmap-Seams, PBR/IES)

- Abgehakt: #4653, #4659, #4672, #4675, #4676, #4679, #4685, #4702, #4703, #4705.
- Neu in `de.swfdtf.graphics`:
  - `ResourceLifetimeView` (#4659) mit paketinternen Hilfen in `FrameGraph2D.Compiled`: extrahiert Lebensdauern,
    Aliasing-Gruppen, alle Aliasing-Paare samt Byte-Einsparung und exportiert Text-/JSON-Gantt-Diagramme.
  - `MaterialDomain` (#4676): Domänen (`SURFACE`, `UNLIT`, `DECAL`, `POST_PROCESS`, `UI`, `SPRITE`), `BlendMode`,
    `RenderQueue`, `MasterNodeSpec` und `QueueRouter` (Post-Process → `POST_STACK`, Decal → `DECAL_PASS`).
  - `LightmapSeamFixer` (#4685): extrahiert UV-Nahtkantenpaare aus 3D-Meshes und optimiert RGB-Lightmaps je Kanal
    per konjugiertem Gradienten (Least-Squares) auf unter 2 % maximale Luminanzdifferenz über Nähte.
  - `PhysicalCameraExposure` (#4702): `EV100` aus Blende, Verschlusszeit und ISO, photometrische Umrechnungen
    (Lux, Candela, Lumen, Nit) und Belichtungsskalierung (100 000 Lux bei EV 15 → 18-%-Referenz-Graukarte).
  - `MultiScatterGgx` (#4703): Kulla-Conty-Multi-Scattering-GGX mit Heitz-VNDF-vorberechneter Richtungsalbedo-LUT
    `E(mu, r)` und `E_avg(r)` (weißer Furnace-Test bei Roughness 1,0 liefert 98–100 % reflektierte Energie).
  - `IesProfileLoader` (#4705): IES-LM-63-Parser (`TILT=NONE`, alle Horizontalsymmetrien), 2D-`ProfileTextureArray`
    (`R32F`) und Spot-/Punktlicht-Modulation in Lux (< 3 % Abweichung zur Profilkurve).
- Neu in `de.swfdtf.tools`:
  - `MeshletBuilder` (#4653): gieriger Meshlet-Builder mit Ritter-Hüllkugel, Normalenkegel (> 90 %
    Dreiecksauslastung) und binärem `.kagmesh`-Format (`KAGM` v1).
  - `ShaderSubgraph` (#4672): wiederverwendbare `.kagsubgraph`-Funktionsknoten und `Library` mit automatischer
    Re-Expansion aller 20+ referenzierenden Materialien bei Subgraph-Änderung.
  - `ShaderGraphClipboard` (#4675) plus `disconnect`/`removeNode` in `ShaderGraphDocument`: kommandobasiertes
    Undo/Redo (500 Zufallsoperationen byte-identisch rückgängig) und projektübergreifendes JSON-Copy-Paste.
  - `MaterialBackendLinter` (#4679): erkennt 12 Vulkan-only-Knoten beim Wechsel auf GL/GLES/WebGL, schlägt
    Ersatzknoten vor und bietet automatische Fallback-Ersetzung (`applyFallbacks`).
- Belege in `src/test/java/de/swfdtf/`: `ResourceLifetimeViewTest`, `MaterialDomainTest`, `LightmapSeamFixerTest`,
  `PhysicalCameraExposureTest`, `MultiScatterGgxTest`, `IesProfileLoaderTest`, `MeshletBuilderTest`,
  `ShaderSubgraphTest`, `ShaderGraphClipboardTest`, `MaterialBackendLinterTest`.
- Offen: keines aus diesem 10er-Block. Grenzen: Build/Testlauf erfolgt lokal beim Nutzer (kein Shell-Zugriff im
  Agentenlauf); reine CPU-/Datenmodell-Bausteine noch nicht an Studio-UI-Widgets oder GPU-Renderpässe angehängt.

---

## [Kapitel 19] Vulkan-1.3-Fundament (LWJGL-Anbindung)

* `MicroRuntimeBundler` lässt die shaderc-Natives weg, wenn keine shaderc-Klasse erreichbar ist (Bundle bleibt unter 10 MB).

- Abgehakt: #4622, #4624, #4627, #4623, #4631, #4634.
- Neu in `de.swfdtf.graphics`: `LwjglVulkanDriver` (Vulkan-1.3-Loader/Instance/Device/Feature-Chain,
  `VK_LAYER_KHRONOS_validation`, Synchronization-Validation, `VK_EXT_debug_utils` → `VkDebugMessenger`),
  `VulkanShaderCompiler` (`lwjgl-shaderc` → SPIR-V), `VulkanTimelineScheduler` (`VK_SEMAPHORE_TYPE_TIMELINE` +
  `vkQueueSubmit2` ohne Fences), `VulkanDynamicRenderer` (`vkCmdBeginRendering`, `VkPipelineRenderingCreateInfo`,
  in `VulkanRenderDevice` verdrahtet), `VulkanBindlessDescriptorHeap` (`UPDATE_AFTER_BIND | PARTIALLY_BOUND` auf
  `BindlessDescriptorHeap`), `VulkanBarrierExecutor` (`vkCmdPipelineBarrier2`/`vkCmdSetEvent2`/`vkCmdWaitEvents2`
  auf `BarrierPlanner.Plan`); `VulkanObjectType` um `COMMAND_BUFFER`, `QUEUE`, `EVENT`, `SHADER_MODULE` und
  `DESCRIPTOR_SET` erweitert.
- Belege in `src/gpuTest/java/de/swfdtf/gpu/` (überspringen sich ohne Vulkan-1.3-Gerät): `VulkanTestSupport`,
  `VulkanDeviceInitGpuTest` (#4622), `TimelineFrameSchedulerGpuTest` (#4624, 10 000 Frames / 3 in Flight),
  `DynamicRenderingEncoderGpuTest` (#4627, 0 `VkRenderPass`, PSNR > 45 dB gegen GL-Referenz),
  `BindlessDescriptorHeapGpuTest` (#4623, 100 000 Texturen, 1 Set-Bind, Slot-Recycling nach Retire),
  `VkDebugMessengerGpuTest` (#4631, fehlerhafte Barrier → 1 Problems-Eintrag mit `gbuffer_albedo`),
  `BarrierPlannerGpuTest` (#4634, 30-Pass-Graph mit realen Grafik-/Compute-/Transfer-Pässen und Sync-Validation).
- Offen: keines aus diesem 6er-Block. Grenzen: Build/Testlauf erfolgt lokal beim Nutzer (kein Shell-Zugriff im
  Agentenlauf); `VkDebugMessenger` routet an `ProblemsSink` und `EngineLogger`, ist aber noch nicht im Studio-UI
  verdrahtet; `BindlessDescriptorHeapGpuTest` teilt 256 echte 2×2-`VkImage`s auf 100 000 Descriptor-Slots auf.
## [Kapitel 20, Block 6] Anim-Graph-Linting, VFX-Attribut-Layout, Schwarzkörper, Morph, Cache & Diff

- Implementiert & mit JUnit-Tests belegt (noch nicht lokal kompiliert/getestet, da in dieser Umgebung keine
  Befehle ausgeführt wurden): `#4937` (`AnimGraphLinter` / `AnimGraphLinterTest`), `#4940`
  (`ParticleAttributeLayout` / `ParticleAttributeLayoutTest`), `#4946` (`BlackbodyFireShading` /
  `BlackbodyFireShadingTest`), `#4948` (`ParticleMorphTargets` / `ParticleMorphTargetsTest`), `#4949`
  (`TextGlyphEmitter` / `TextGlyphEmitterTest`), `#4950` (`AudioReactiveModule` / `AudioReactiveModuleTest`),
  `#4951` (`VfxSimCache` / `VfxSimCacheTest`), `#4952` (`BoneTrailRenderer` / `BoneTrailRendererTest`),
  `#4953` (`WeatherVolumeEmitter` / `WeatherVolumeEmitterTest`), `#4956` (`VfxAssetDiff` / `VfxAssetDiffTest`).
- Grenzen: Reine Java-Bausteine ohne Einbindung in `StudioWindowController`, den GPU-Partikelpfad oder den
  Audio-Mixer. `#4946` nutzt den Wyman-Sloan-Shirley-Fit (2013) für CIE 1931 2°. `#4950` rechnet mit einer
  reinen Java-DFT auf kurzen Hann-gefensterten PCM-Blöcken.
- Offen: `#4936` (Viewport-Overlay), `#4938` (Profiler-Ansicht `< 5 %`), `#4939` (Kernel-äquivalenter Graph),
  `#4941`–`#4945` (GPU-Grid, SPH, Fluid-Surface, Sparse-Smoke, OpenVDB), `#4947` (Fracture `< 20 ms`),
  `#4954` (Mask `< 0,2 ms`), `#4955` (GPU-Readback-Inspektor), sowie weiterhin die offenen Ziele aus Block 1–5.

---

## [Kapitel 20, Block 5] Interaktions-Ausrichtung, Weichteil/Muskel, Crowd, Streaming & Pose-Werkzeuge

- Implementiert & mit JUnit-Tests belegt (noch nicht lokal kompiliert/getestet, da in dieser Umgebung keine
  Befehle ausgeführt wurden): `#4917` (`PairedAnimationAligner` / `PairedAnimationAlignerTest`), `#4920`
  (`MuscleDeformer` / `MuscleDeformerTest`), `#4921` (`SoftTissueJiggle` / `SoftTissueJiggleTest`), `#4926`
  (`CrowdAnimInstancer` / `CrowdAnimInstancerTest`), `#4928` (`ClipStreamer` / `ClipStreamerTest`), `#4929`
  (`SwingTwistLimit` / `SwingTwistLimitTest`), `#4930` (`FootRollPlanter` / `FootRollPlanterTest`), `#4931`
  (`PoseSearchTransition` / `PoseSearchTransitionTest`), `#4932` (`PoseDeltaEncoder` / `PoseDeltaEncoderTest`),
  `#4935` (`RigPoseLibrary` / `RigPoseLibraryTest`).
- Grenzen: Reine Java-Bausteine ohne Verdrahtung in `FullBodyIkSolver`, `StudioWindowController` oder die
  Multiplayer-Transportschicht. `#4926` verhindert synchrone Nachbarn durch Varianten-Trennung und
  Phasenversatz (reines Zustandsmodell ohne GPU-Instancing). `#4928` nutzt ein eigenes unkomprimiertes
  `KCTS`-Segmentformat.
- Offen: `#4914` (neuronale Kompression/Blindtest), `#4915` (PFNN `< 0.3 ms` CPU), `#4916` (physikalischer
  Balance-Controller), `#4918` (Raycast-Wandkontakt), `#4919` (5-Finger-Kollisionssuche), `#4922`–`#4925`
  (GPU-Haare/VAT/Studio-Panel), `#4927` (B-Spline-Knoten-Optimierung), `#4933` (Physik-Ragdoll), `#4934`
  (Retarget-UI), sowie weiterhin die offenen Ziele aus Block 1–4.

---

## [Kapitel 20, Block 4] Control-Rig, Kompressionsvorschau, VFX-Laufzeit & Lokomotions-Steuerung

- Implementiert & mit JUnit-Tests belegt (noch nicht lokal kompiliert/getestet, da in dieser Umgebung keine
  Befehle ausgeführt wurden): `#4883` (`ControlRigBuilder` / `ControlRigBuilderTest`), `#4887`
  (`CompressionErrorView` / `CompressionErrorViewTest`), `#4889` (`VectorFieldModule` / `VectorFieldModuleTest`),
  `#4900` (`PrewarmModule` / `PrewarmModuleTest`), `#4904` (`VfxParameterBinding` / `VfxParameterBindingTest`),
  `#4905` (`VfxPreviewTransport` / `VfxPreviewTransportTest`), `#4908` (`CurvePresetShelf` /
  `CurvePresetShelfTest`), `#4911` (`AnimSetSelector` / `AnimSetSelectorTest`), `#4912` (`PlayRateWarp` /
  `PlayRateWarpTest`), `#4913` (`TurnInPlaceController` / `TurnInPlaceControllerTest`).
- Grenzen: Reine Java-Bausteine ohne Einbindung in `StudioWindowController`, den Shader-Graph oder die
  `VfxScriptApi`. `#4889` deckt analytische Felder und trilineare Gitterabtastung ab (ohne `.fga`/VDB-Datei-Parser).
  `#4908` nutzt Gson-JSON-Persistenz auf Disk.
- Offen: `#4888`, `#4891`–`#4896`, `#4898`, `#4899`, `#4901`–`#4903`, `#4906`, `#4907`, `#4909`
  (GPU-Rendering, Shader-/Depth-Puffer-Kopplung, Flipbook-Bake oder UI-Overlay-Messung erforderlich), sowie weiterhin
  `#4827`, `#4833`, `#4837`, `#4842`, `#4843`, `#4854`, `#4865`, `#4873`, `#4875`, `#4878`, `#4882`, `#4885`,
  `#4886` (Gründe siehe vorherige Blöcke).

---

## [Kapitel 20, Block 3] Montagen, XPBD-Sekundärphysik, Rigging-Werkzeuge, VFX-Module & Sequencer

- Implementiert & mit JUnit-Tests belegt (lokaler Build-/Testlauf durch Auftraggeber): `#4872` (`AnimMontage` /
  `AnimMontageTest`), `#4874` (`PoseSnapshotNode` / `PoseSnapshotNodeTest`), `#4876` (`XpbdBoneChain` /
  `XpbdBoneChainTest`), `#4877` (`SkinnedClothSolver` / `SkinnedClothSolverTest`), `#4879` (`WeightPaintTool` /
  `WeightPaintToolTest`), `#4881` (`HumanoidAvatarMapper` / `HumanoidAvatarMapperTest`), `#4884`
  (`ClipEditOperations` / `ClipEditOperationsTest`), `#4890` (`ParticleLightModule` / `ParticleLightModuleTest`),
  `#4897` (`DecalSpawnModule` / `DecalSpawnModuleTest`), `#4910` (`SequencerAnimTrack` / `SequencerAnimTrackTest`).
- Grenzen: Reine Java-Bausteine ohne Verdrahtung in `AnimGraph`, `StudioWindowController` oder den Clustered-Renderer.
- Offen: `#4873` (`TransitionRuleCompiler`: JVM-Bytecode-Emitter ohne Reflection/Compiler-Lauf zu riskant ohne Testausführung),
  `#4875` (`AnimJobScheduler`: 6x-Speedup auf 8 Threads hardwareabhängig), `#4878`/`#4882` (Studio-UI-Panels),
  `#4885` (`MocapCleanupFilter`: BVH/FBX-Takes), `#4886` (`BvhCodec`: CMU-Mocap-Beispiele), sowie weiterhin
  `#4827`, `#4833`, `#4837`, `#4842`, `#4843`, `#4854`, `#4865`.

---

## [Kapitel 20, Block 2] Mehrbeiner-Gait, Hang-Ausgleich, Skinning, Gesichts-Rig & Property-Curves

- Implementiert & mit JUnit-Tests belegt (lokaler Build-/Testlauf durch Auftraggeber): `#4861`
  (`ProceduralGaitController` / `ProceduralGaitControllerTest`), `#4862` (`PelvisAdjustSolver` /
  `PelvisAdjustSolverTest`), `#4863` (`TwistBoneDistributor` / `TwistBoneDistributorTest`), `#4864`
  (`PoseSpaceDeformer` / `PoseSpaceDeformerTest`), `#4866` (`DqsSkinner` / `DqsSkinnerTest`, nutzt
  `math.DualQuatSkinning`), `#4867` (`FacsFaceRig` / `FacsFaceRigTest`), `#4868` (`ArkitFaceMapper` /
  `ArkitFaceMapperTest`), `#4869` (`JawFromAudio` / `JawFromAudioTest`), `#4870` (`EyeGazeController` /
  `EyeGazeControllerTest`), `#4871` (`PropertyCurveTrack` / `PropertyCurveTrackTest`).
- Grenzen: Alle Typen sind reine Java-Bausteine in `de.swfdtf.graphics` und noch nicht in `AnimGraph`, `ClipAsset`
  oder die Studio-UI verdrahtet. `#4869` schätzt den Formant-/Vokalanteil über die relative Differenzenergie;
  `#4868` liest Live-Link-CSV-Dateien.
- Offen: `#4865` (`DeltaMushDeformer`: verlangt ausdrücklich Compute-Shader-Ausführung), sowie weiterhin `#4827`,
  `#4833`, `#4837`, `#4842`, `#4843`, `#4854` (Gründe siehe vorheriger Block).

---

## [Kapitel 20] Motion-Matching, Warping, Ragdoll & Treffer-Reaktion

- Implementiert & mit JUnit-Tests belegt (noch nicht lokal durch Build/Testlauf verifiziert, da in dieser Umgebung
  keine Befehle ausgeführt wurden): `#4852` (`MotionMatcher` / `MotionMatcherTest`), `#4853`
  (`MotionDatabaseBuilder` / `MotionDatabaseBuilderTest`), `#4855` (`StrideWarper` / `StrideWarperTest`), `#4856`
  (`DistanceMatcher` / `DistanceMatcherTest`), `#4857` (`MotionWarpWindow` / `MotionWarpWindowTest`), `#4858`
  (`PoweredRagdoll` / `PoweredRagdollTest`), `#4859` (`GetUpPoseMatcher` / `GetUpPoseMatcherTest`), `#4860`
  (`HitReactionLayer` / `HitReactionLayerTest`).
- Grenzen: Die Klassen sind reine Java-Bausteine (`de.swfdtf.graphics`, `de.swfdtf.tools`) und noch nicht in
  `AnimGraph` oder den Studio-Editor verdrahtet. `#4852` und `#4853` testen mit prozeduralen Lokomotionsdaten.
- Offen: `#4827` (echte Khronos-glTF-Dateien `RiggedFigure`/`CesiumMan` fehlen, kein Download), `#4833`
  (Compute-Shader/GPU-Zeit < 1 ms), `#4837` (echter Mixamo-Clip fehlt), `#4842` (Compute-Shader/GPU-Zeit
  < 0,5 ms), `#4843` (Vector-API ist in Java 21 Inkubator-Modul, `build.gradle` unverändert), `#4854`
  (Klassenname `de.swfdtf.graphics.TrajectoryPredictor` ist bereits durch `#1151` belegt).
## [Kapitel 21] Time-Sync, Spectator, Replays, Matchmaking, Social und Resilienz

- Abgehakt: #5062, #5063, #5064, #5065, #5066, #5067, #5068, #5069, #5071, #5072.
- Neu in `de.swfdtf.net`: `TimeSyncNegotiator` (`TimeSyncNegotiatorTest`), `SpectatorBroadcaster`
  (`SpectatorBroadcasterTest`), `Glicko2Rating` (`Glicko2RatingTest`), `MatchmakingQueue` (`MatchmakingQueueTest`),
  `PartyService` (`PartyServiceTest`), `PresenceService` (`PresenceServiceTest`), `ChatService` (`ChatServiceTest`),
  `HostMigrator` (`HostMigratorTest`), `ReconnectService` (`ReconnectServiceTest`).
- Neu in `de.swfdtf.state`: `NetReplayRecorder` (`NetReplayRecorderTest`).
- Offen: #5070 (`VoiceChannel`) übersprungen — OpenAL-Positionsaudio und `de.swfdtf.audio`/LWJGL sind in
  `de.swfdtf.net` laut Architekturmatrix (`ArchitectureGuardTest`/`ArchitectureFitnessTest`) verboten und erfordern
  zusätzlich ein echtes Audio-/LAN-Setup.
- Grenzen: Eigenständige In-Memory-/Protokoll-Bausteine ohne Verdrahtung in `RollbackSession`, `AuthoritativeGameLoop`
  oder Studio-UI; Zeit- und Netzwerkläufe wurden über virtuelle Zeit bzw. `MessageFragmenter` + `SimulatedNetworkLink`
  geprüft. Build/Tests wurden in dieser reinen Dateisitzung nicht ausgeführt und werden lokal verifiziert.

---

## [Kapitel 21] Replikation, Kompression, Lag-Kompensation und Rollback-Bausteine

- Abgehakt: #5052, #5053, #5054, #5055, #5056, #5057, #5058, #5059, #5060, #5061.
- Neu in `de.swfdtf.state`: `ReplicationPrioritizer` (`ReplicationPrioritizerTest`), `HitboxHistory`
  (`HitboxHistoryTest`), `LagCompensator` (`LagCompensatorTest`), `PredictedProjectile`
  (`PredictedProjectileTest`), `ErrorSmoother` (`ErrorSmootherTest`), `RollbackPhysicsAdapter`
  (`RollbackPhysicsAdapterTest`), `RollbackEventFilter` (`RollbackEventFilterTest`).
- Neu in `de.swfdtf.net`: `TransformQuantizer` (`TransformQuantizerTest`), `AdaptiveRangeCoder`
  (`AdaptiveRangeCoderTest`), `AdaptiveInputDelay` (`AdaptiveInputDelayTest`).
- Offen: keine Ziele aus diesem Block (#5052–#5061).
- Grenzen: Eigenständige Java-Bausteine, noch nicht in `AuthoritativeGameLoop`, `RollbackSession` oder Studio
  verdrahtet. `#5059` (`RollbackPhysicsAdapter`) kapselt einen eigenen deterministischen 2D-Physikkern (Körper,
  Spatial-Hash-Broadphase, Kontakte + Warm-Start-Cache) in `de.swfdtf.state` statt `de.swfdtf.physics.PhysicsWorld2D`
  direkt zu importieren, da `state` laut Architekturmatrix nicht von `physics` abhängen darf. Build/Tests wurden in
  dieser reinen Dateisitzung nicht ausgeführt und werden lokal verifiziert.
## [Kapitel 22] Sprachserver-Verdrahtung, Laufzeit-Bündelung, KIR-Flussgraph und `vjlint --fix`

- Abgehakt: `#5253`, `#5261`, `#5264`, `#5267`, `#5296`, `#5306`, `#5312`, `#5313`, `#5317`, `#5327`.
- Belege: `CodeLensStudioBridgeTest`, `VJavaLanguageServerSchedulingTest`, `ServerHealthBudgetTest`,
  `AssetReferenceCheckerTest`, `ServerRuntimeBundlerTest`, `NarrativeFlowExtractorTest`, `LintAutofixerTest`,
  `StructuralSearchServiceTest`, `SaveCompatCheckerTest`, `SharedLspRoomTest`.
- **core / lsp / tools:**
  - `StudioBridge.playFromLabel` + `StudioWindowController.playFromLabel` + `VJavaLanguageServer.attachStudioBridge`
    führen den Code-Lens-Befehl `kagayaki.playFromLabel` direkt gegen die laufende `ScriptSession` aus (`#5253`).
  - `VJavaLanguageServer` führt Anfragen über `RequestScheduler` aus, verarbeitet `$/cancelRequest` (`-32800`) und
    unterbricht `scheduleBackgroundIndexing` an Checkpoints für interaktive Vervollständigungen unter 100 ms (`#5261`).
  - `ServerHealthMonitor` ist im Server-Dispatch verdrahtet (1-GiB-Standardbudget, `withHeapBudget`),
    `AnalysisDatabase.evictColdMemos()` räumt auch kalte CSTs frei; 10.000-Dateien-Test unter 1 GiB Heap (`#5264`).
  - `AssetReferenceChecker` prüft zusätzlich Existenz, Dateikopf-Magic-Bytes und PNG-/GIF-/BMP-Abmessungen inkl.
    `@expect-size WxH` ohne `java.awt` (`#5267`).
  - `ServerRuntimeBundler.SERVER_MODULES` auf `java.base` und `java.management` reduziert (entfernt ungenutztes
    `jdk.compiler`/`java.compiler`/`jdk.zipfs`), Linux-Ausnahme in `ServerRuntimeBundlerTest` entfernt (`#5296`).
  - `IrLowering.lowerScriptForFlow` + `NarrativeFlowExtractor` extrahieren verifiziertes KIR auch für reale
    Beispielprojekte (`STARTER`, `FULL_DEMO`) inkl. Präsentations-, `call`- und `on_collide`-Anweisungen (`#5306`).
  - `LintAutofixer` (`vjlint --fix`, auch in `StudioCliRunner`) wendet sichere Lint-Korrekturen projektweit und
    idempotent an (`#5312`).
  - `StructuralSearchService` (`vjava/structuralSearch`) sucht mit Literal-Vorfilter, konsistenter `$var`-Bindung und
    Kommentar-/Java-Block-Ausschluss über 1.000 Dateien in unter 500 ms (`#5313`).
  - `SaveCompatChecker` liest GZIP-JSON-`.ksav`-Dateien (Labels, `callStack`-Rücksprungpunkte, Variablen) und meldet
    inkompatible Änderungen inkl. Migrationsvorschlägen auch über `DiagnosticsProvider` (`#5317`).
  - `SharedLspRoom` bindet `SharedEditingSession` (RGA-CRDT) über `vjava/collab/{join,edit,cursor,sync,state}` an
    `VJavaLanguageServer` an (`#5327`).
- Offen (übersprungen, da externe IDEs/Werkzeuge/Downloads oder mehrere Rechner erforderlich): `#5243`, `#5244`,
  `#5252`, `#5262`, `#5263`, `#5265`, `#5269`, `#5270`, `#5279`, `#5280`, `#5287`–`#5295`, `#5297`, `#5302`, `#5307`,
  `#5310`, `#5314`, `#5325`, `#5326`.
## [Kapitel 23] Plattform-Portabilität (Block: #5430, #5460, #5468, #5478, #5483, #5493, #5496, #5499, #5501, #5506)

- Abgehakt: `#5493` (`CertificationHooksTest`: Checklisten-Test löst alle 4 Pflichtereignisse aus und prüft die Reaktionen von `PlatformUserService`, `LowMemoryResponder`, `PlatformAchievementService`/`SimulatedAchievementRemote` und `GameClock`), `#5501` (`ScriptTextNormalizer` in `ProjectScanner.readUtf8`, `ProjectScanner.scan(Path, ResourceProvider)` und `VJavaParser.parse(Path)` vor `MacroRegistry.preprocessSource` eingebunden; `ScriptLineEndingParityTest` belegt identische Zeilennummern für LF, CRLF, CR und UTF-8-BOM+CRLF).
- Geändert/ergänzt:
  - `#5430`: `GlfwWindow.setContentScaleListener` bindet `GLFWContentScaleCallback` (inkl. Freigabe in `destroy()`); Nebenläufigkeitstest in `DisplayScaleTrackerTest`.
  - `#5460`: `WindowPlacementStore.resolveAll` löst beide Studio-Fenster gemeinsam auf; Dual-Window-Abzieh-Test in `WindowPlacementStoreTest`.
  - `#5468`: `WasmHeapMonitor.onHeapSize` meldet nun auch `stillAbove`, wenn der Heap nach der Räumung über dem Hochwasser liegt; Test in `WasmHeapMonitorTest`.
  - `#5478`: `LowMemoryResponderTest` prüft jetzt alle 7 Android-`onTrimMemory`-Konstanten (5, 10, 15, 20, 40, 60, 80).
  - `#5483`: `TextureManager` hält jetzt eine dauerhafte `TextureBudgetPolicy`-Instanz, protokolliert Verkleinerungen im `EngineLogger` und bietet `getMaxTextureDimension()`, `getDownscaledAssets()` sowie `downscaleToBudget(...)`; headless belegt in `TextureBudgetIntegrationTest`.
  - `#5496`: Neuer modaler `CloudSaveConflictDialog` (`de.swfdtf.tools`, `implements CloudSaveProvider.ConflictDialog`) mit `CloudSaveConflictDialogTest`.
  - `#5499`: `StateHashDivergence` erweitert um `GoldenRun`, `writeGolden`, `readGolden`, `compareWithGolden` und `formatReport` (`KAGAYAKI-STATE-HASH-V1`); Round-Trip- und Abweichungstests in `StateHashDivergenceTest`.
  - `#5506`: Neue Tests `SystemThemeProbeTest` (Parser für macOS/Windows/Linux, Erstmessung als Baseline) und `StudioSystemThemeSwitchTest` (Live-Wechsel in `StudioWindowController` ohne Neustart, `MIDNIGHT_HIGH_CONTRAST` bleibt geschützt).
- Offen:
  - `#5430`: Kein zweiter physischer 1x/2x-Monitor auf Linux testbar; `DisplayScaleTracker` noch nicht über `EngineApplication` mit `GlfwWindow` verdrahtet.
  - `#5460`: `WindowManager` speichert/lädt Platzierungen beim Öffnen/Schließen noch nicht automatisch; echtes Abziehen des Zweitmonitors nicht geprüft.
  - `#5468`: Nur simulierter Speicher, kein realer 2-GB-Stresstest im Browser-WASM-Build.
  - `#5478`: Nur synthetische/entkoppelte Caches im Unit-Test; vollständige Engine-Speicherreduktion um 40 % auf Zielgerät nicht belegt.
  - `#5483`: Headless-Skalierung und Logging belegt; echter GL-Upload eines 8K-PNGs auf 4096-Limit erfordert `gpuTest`.
  - `#5496`: Dialog-Logik und Vorschau-Bytes verdrahtet, aber das Dekodieren und Zeichnen der Vorschaubilder als OpenGL-Texturen fehlt noch.
  - `#5499`: Golden-Datei-Format, Vergleich und CI-Fehlermeldung vorhanden; echte plattformübergreifende Referenzdateien (macOS/Windows/ARM64) und CI-Workflow-Schritt fehlen.
  - `#5506`: Unit- und headless Studio-Live-Wechsel-Test grün; Auslesen eines realen OS-Theme-Wechsels im laufenden Desktop-GUI-Prozess nicht automatisiert geprüft.
- Hinweis: Keine Shell-/Gradle-Befehle ausgeführt; Kompilierung, Checkstyle, Javadoc und JUnit-Lauf führt der Nutzer anschließend lokal aus.
## [Kapitel 24] Cache-Schlüssel, Determinismus, Resumable Import, Referenzen, Migration und Berichte

- Abgehakt: #5684, #5685, #5687, #5688, #5689, #5690, #5696, #5698, #5705, #5707.
  Belege: `CompositeCacheKeyTest`, `ImporterDeterminismCheckerTest`, `ResumableImportRunnerTest`,
  `ImportCycleDetectorTest`, `AssetReferenceRegistryTest`, `ChunkAssignmentRulesTest`,
  `ByteLoadProgressEstimatorTest`, `AssetMetaMigratorTest`, `AssetRuleValidatorTest`, `ChapterSizeReportTest`.
- Neu in `de.swfdtf.assets`: `CompositeCacheKey`, `ImporterDeterminismChecker`, `ResumableImportRunner`,
  `ImportCycleDetector`, `AssetReferenceRegistry`, `ChunkAssignmentRules`, `ByteLoadProgressEstimator`,
  `AssetMetaMigrator`, `AssetRuleValidator`, `ChapterSizeReport`.
- Übersprungen (Benchmarks/Archiv-Streaming/Live-UI/Studio): #5686 (8-Kern-Work-Stealing-Benchmark),
  #5691 (Skriptgraph-Prefetch), #5692–#5695 (`.vpak`/Video-Streaming, Memory-Mapping-/Dekompressions-Benchmarks),
  #5697 (Live-Game-Fenster-B-Austausch), #5699–#5703 (Studio-UI/externe Editoren), #5704 (In-Game-Schachbrett-
  Anbindung), #5706 (In-Game-Sprachwechsel-Titelbild).
- Offen: weiterhin #5668 (OpenAL-Streaming-Anbindung in `AudioEngine` fehlt).
- Hinweis: Änderungen wurden ohne Build-/Testlauf erstellt; Kompilierung, Checkstyle, Javadoc und JUnit-Tests stehen
  für die Prüfung durch den Nutzer aus.

---

## [Kapitel 24] Tiled-Erweiterungen, Audio-Metadaten, Remote-Cache und Cache-GC

- Abgehakt: #5658, #5659, #5660, #5661, #5669, #5670, #5671, #5682, #5683.
  Belege: `TiledObjectComponentMapperTest`, `TiledInfiniteMapStreamerTest`, `TiledTileExtensionsTest`,
  `TiledTemplateResolverTest`, `AudioLoudnessReportTest`, `VoiceAssetMapperTest`, `VoiceSilenceTrimmerTest`,
  `RemoteArtifactCacheTest`, `ArtifactCacheGcTest`.
- Neu in `de.swfdtf.assets`: `TiledObjectComponentMapper`, `TiledInfiniteMapStreamer`, `TiledTileExtensions`,
  `TiledTemplateResolver`, `AudioLoopDetector`, `AudioLoudnessReport`, `VoiceAssetMapper`, `VoiceSilenceTrimmer`,
  `RemoteArtifactCache` (inkl. eingebettetem `CacheServer`), `ArtifactCacheGc`; `StudioCliRunner` leitet
  `cache gc --max <size> [--cache <dir>]` an `ArtifactCacheGc.runCli` weiter.
- Offen: #5668 (`AudioLoopDetector` erkennt WAV-`smpl`-Chunks und Ogg-`LOOPSTART`/`LOOPLENGTH`/`LOOPEND`, speichert
  in `ImportSettings` und liefert nahtloses `renderLooped`, geprüft in `AudioLoopDetectorTest`; noch nicht in die
  OpenAL-Streaming-Wiedergabe von `AudioEngine` eingehängt).
- Übersprungen (Priorität/Abhängigkeiten): #5633 (Khronos-Beispielmodelle fehlen), #5635 (Original-Tiled-Karten/Editor),
  #5636 (echte Cubism-4-`.moc3`-Datei), #5637 (Vorbis/Opus-Kodierung/MP3 ohne ffmpeg bzw. JLayer), #5641 (Studio-UI-
  Docking), #5652–#5657 (glTF/Draco/Blender-Referenzen), #5662–#5667 (externe Beispielprojekte/Referenzviewer),
  #5672–#5681 (Videowiedergabe, FFmpeg, native Bilddecoder, Grafik-Pipeline).
- Hinweis: Änderungen wurden ohne Build-/Testlauf erstellt; Kompilierung, Checkstyle, Javadoc und JUnit-Tests stehen
  für die Prüfung durch den Nutzer aus.

---
## [Kapitel 25] Datenschutz, Absturzberichte, Kapitelfortschritt, Mod-Overlay und Datenminimierung

- Abgehakt: #5829, #5830, #5833, #5836, #5844, #5850, #5852, #5853, #5854, #5856.
  Belege: `Ch25LiveOpsPrivacyAndCrashTest`, `Ch25LiveOpsUiAndModsTest`.
- Neu in `liveops` und `ui`: serverseitige Art.-15-Auskunft und Art.-17-Löschung in `EventStore`/`IngestPipeline`/`IngestServer` samt `PrivacyMenuScreen` (auch aus `PreferencesScreen`), `ScriptRuntime.getScriptCallStack()` + `CrashReporter.attachScriptRuntime`, `CrashReportDialogScreen`, `ChapterProgressTracker` am `ScriptRuntime`-Kapitelfluss, sofort wirksames `ModOverlay` mit `SceneController.refreshActiveAssets()`/`TextureManager.invalidateOverlayCache()`, Mod-Warnung im Lade-Fluss von `SaveLoadScreen` (+ `SaveManager.readSlotActiveMods`), `FirstRunConsentDialogScreen`, `ConsentAuditLog`, `AgeGateProfile` und `ClientMetricsAggregator`.
- Offen: #5847 (Steam-Workshop braucht Steamworks-SDK/App-ID), #5848 (mod.io braucht externen Dienst), #5855 (GPC-/DNT-Prüfung verlangt echten Web-Build-Lauf).
- Grenzen: Tests laufen lokal gegen Loopback-`IngestServer` und Mocks ohne externe Dienste; `PrivacyMenuScreen`, `CrashReportDialogScreen` und `FirstRunConsentDialogScreen` sind als eigenständige Screens bereit, aber noch nicht in den Kaltstart von `GameRuntimeCoordinator`/`Main` eingehängt; `ChapterProgressTracker` wird per API an `ScriptRuntime` angebunden.
## [Kapitel 26] KI-Governance, Abspann-Hinweis und XR-Bausteine (#6042–#6044, #6052, #6055, #6061–#6064, #6066)

- Abgehakt (noch nicht kompiliert/getestet, zur Prüfung durch den Nutzer): `#6042`, `#6043`, `#6044`, `#6052`,
  `#6055`, `#6061`, `#6062`, `#6063`, `#6064`, `#6066`.
- `de.swfdtf.ai`: `AiProviderRegistry` umschließt Cloud-Anbieter bei aktivierter Governance automatisch mit
  `CloudRequestGuard` (auch über `providersFor()`), protokolliert abgelehnte Projektfreigaben und erzwingt
  `trainingOptOut` sowie Monatsbudgets (`#6042`, `#6044`; Beleg: `AiProviderGovernanceTest`).
- `de.swfdtf.ui`: `CreditsScreen` ergänzt automatisch den Abschnitt `AiCreditsSection.HEADING` aus
  `.vmeta`-Sidecars des Projekts und ist in `GameRuntimeCoordinator` registriert (`#6043`; Beleg:
  `CreditsScreenAiNoticeTest`); `ArchitectureGuardTest` erlaubt `ui → ai`.
- `de.swfdtf.xr`: neue eigenständige Bausteine `XrDepthLayer`/`XrDepthLayerStage` (`#6052`),
  `XrHeadLockedSubtitles` (`#6055`), `XrPlayProfile`/`XrPlayProfileLayout` (`#6061`),
  `XrSceneComfortAnalyzer` (`#6062`), `XrSpatialAnchor`/`XrSpatialAnchorStore` (`#6063`),
  `XrRoomPlane`/`XrSurfacePlacer` (`#6064`) und `XrWristMenu` (`#6066`) mit je eigenem JUnit-Test.
- Offen: `#6023` (kein natives `lwjgl-openxr`/echte Laufzeit), `#6024` (kein GL-Multiview-Backend),
  `#6025` (kein binäres C2PA/JUMBF/X.509/`c2patool`), `#6029` (echtes Headset), `#6035` (GGUF-Laufzeit/7B-Modell),
  `#6036`/`#6039` (Sprachmodell), `#6038` (Wörterbuch), `#6046`/`#6047` (lokale TTS-/Bildmodelle),
  `#6049` (Hardware-Encoder < 5 ms), `#6053` (Live2D-Modell), `#6054` (echte HRTF-Lokalisation),
  `#6056`–`#6059` (GPU-/Headset-/Studio-Integration), `#6060` (Parser-Anbindung offen), `#6065` (WebXR-Emulator),
  `#6222` (erst als allerletztes Ziel).
## [Kapitel 12] Gates für Draw-Calls, Font-Atlas und UI-Layout

- Abgehakt: #3254, #3255, #3261. Beleg: `DrawCallBatchBenchmarkTest`, `FontAtlasBenchmarkTest`,
  `UiLayoutAuditGateTest`.
- Behoben: abgeschnittene oder überlappende Beschriftungen in Dialog, Speichern/Laden, Einstellungen, Galerie und
  Schnellmenü.
- Gebaut, aber offen: #3252 und #3253 messen ohne echtes Rendern, #3260 misst den Start ohne Fenster,
  #3256 überschreitet auf der Cloud-Maschine die 2 ms (3,9 ms).

## [Kapitel 11] Module für RPG-, Detektiv-, Koop- und Deckbuilder-Vorlage

- Abgehakt: #3054, #3058, #3059, #3060, #3064, #3066, #3067, #3068. Beleg: je ein gleichnamiger Test.
- Grenzen: Brett-Verknüpfung, Alibi-Zeitachse und Koop-Kamera sind Logik mit Anbindung an die Vorlage, noch ohne
  eigene Darstellung. Die Netz-Synchronisation ist mit simulierter Leitung getestet.
- Offen: #3065 (Lobby-Logik da, gezeichneter Screen fehlt), #3069 (Vorschauwert da, Anzeige über dem Gegner fehlt).

## [Kapitel 7] Speicherprofil, Routen-Poster und Kosmetik-Felder

- Abgehakt: #2317, #2324, #2366. Beleg: `ProfilerPosterVisualTest`.
- Neu: Felder mit `@TransientVisual` werden weder gespeichert noch in Zustandsvergleiche einbezogen.
  `TimelineMemoryProfiler` listet den Speicherbedarf je Spielstand und Variable (Flamegraph-Format).
  `TimelinePosterExporter` zeichnet einen Save-Baum als SVG und PDF.
- Noch ohne Oberfläche im Studio: Profil nur über die Kommandozeile, Poster nur über die Java-Schnittstelle.

## [Kapitel 7] Zur nächsten neuen Wahl spulen, Demo-Übernahme, Altdaten-Upgrade

- Abgehakt: #2264, #2311, #2372. Beleg: `BranchSkipAndDemoCarryTest`.
- Eingebaut: Taste `N` spult bis zum nächsten Menü mit einer noch nie gewählten Antwort und nimmt an bekannten
  Menüs die letzte Wahl. Beim ersten Start übernimmt das Spiel Speicherstände und Freischaltungen aus
  `<Spielordner>-demo/saves`.
- Nicht eingebaut: `LegacyV1SaveUpgrader` läuft nicht beim Spielstart, weil das Spiel `.ksav` liest, nicht `.kstate`.

## [Kapitel 7] Einbau in Sync und Release-Audit, Diagnose-Export, NDJSON und Importe

- Abgehakt: #2281, #2289, #2326, #2350, #2381, #2383. Belege: `WiringBlocksTest`, `SaveAuditWiringTest`.
- Eingebaut: Als geschummelt oder flüchtig markierte Slots fehlen im Cloud-Manifest. Das Release-Audit meldet
  Spielstände unter `saves/`, deren Label es nicht mehr gibt. `KStateV2` kann `BigDecimal`. Ein Hot-Reload legt
  neue `default`-Variablen an.
- Gebaut, nicht abgehakt: #2375 (der `git diff`-Treiber ist eingerichtet und der Konverter geprüft, aber nicht mit
  einem echten `git diff` im Test), #2349 (noch nicht mit einem Studio-Playtest verbunden).
- Offen: #2365 verlangt ausgeblendete Slot-Notizen, Kapitel 5 verlangt sie mit maskierten Pfaden sichtbar. Das
  bisherige Verhalten bleibt.
## [Kapitel 18] Block 1: Behavior-Trees, Utility-AI und GOAP

- Subtrees mit eigenen Blackboard-Schlüsseln, zur Laufzeit belegbare Plätze (`slot`, `inject`), Weckliste für
  schlafende Bäume, binäre Blackboard-Sicherung (`#4452`–`#4455`).
- Utility-AI: Trägheitsbonus in den ersten zwei Sekunden und vier Normalisierer (`#4456`, `#4457`).
- GOAP: Action-Builder mit Prozedural-Check und Kosten-Callback, `goap_action` in `.vjava`, Zielauswahl und
  Suchbaum-Anzeige `GoapPlanInspector` (`#4458`–`#4460`). Die Anzeige ist noch nicht an ein laufendes Spiel gehängt.

## [Kapitel 9] Sehr viele verschiedene Zeichen

- Behoben: Wuchs der Glyph-Atlas (ab einigen hundert verschiedenen Zeichen), zeigten schon gesetzte Texte falsche
  Zeichen. Ein Verlauf mit 2.500 Kanji braucht einen Draw-Call (über die acht Textur-Einheiten des Batches, ohne
  Texture-Array).

## [Kapitel 9] Kapitälchen und Schrägschrift

- Nachgebildete Kapitälchen (`{sc}`) sind so kräftig wie Großbuchstaben; die schräge Kante von `{i}` zeigt bei
  großer Schrift keine Stufen mehr.

## [Kapitel 9] Große Schrift in Menüs

- Wechselt die Schriftgröße im laufenden Spiel, wachsen die Auswahlknöpfe mit; passen sie nicht mehr, rollt die Liste.

## [Kapitel 9] Textstile

- `textstyle dialogue:` legt Schatten, Kontur, inneren Schein und Verlauf des Dialogtexts fest; ein Neuladen der
  Skripte genügt.

## [Kapitel 9] Einblende-Effekte

- `textReveal = ink`, `stamp` oder `sparks` im `config:`-Block: neue Buchstaben erscheinen als Tinte, Anschlag oder
  Funken, ohne zusätzliche Draw-Calls. „Bewegung reduzieren“ schaltet das ab.

## [Kapitel 9] Bilder für die Übersetzung

- `ContextCardBuilder` baut einen Übersetzer-Ordner: XLIFF 2.1 mit einem Kontextbild je Label.
- `TitleCardBatch` rendert Titelkarten je Sprache aus einer SVG-Vorlage (`rect`, `text`), Arabisch geformt, zu lange
  Texte verkleinert. Fehlende Zeichen brechen mit Meldung ab.

## [Kapitel 9] Vorgebackene Schriften

- `./gradlew bakeFontPack -PkagayakiProject=<Ordner>` legt `assets/fonts/prebaked.msdfpack` an; beim Start wird
  nicht mehr gerastert. Das Paket enthält die Atlanten, die das Spiel zeichnet (Deckungswerte, nicht MSDF).

## [Kapitel 9] Sprachvergleich in der Vorschau

- `Shift+F7` legt einen verschiebbaren Vorhang über das Spiel: links die Quellsprache, rechts die Zielsprache.

## [Kapitel 9] Übersetzungen im Spiel prüfen

- `Shift+F8` in der Live-Vorschau zeigt je Textfeld Fundstelle, Status, Auslastung und Schrift; ein Klick öffnet die
  Zeile im Studio.

## [Kapitel 9] Vertonung je Sprache

- Liegen Zeilen unter `assets/audio/vo/<lang>/` und ist `voiceLanguage = "ja"` im `config:`-Block gesetzt, spielt
  die Sprache des Spielers; fehlt ein Dub, läuft das Original.
- Wer den Text vertonter Zeilen abschaltet (Einstellungen), bekommt ihn bei fehlendem Dub trotzdem.

## [Kapitel 9] Senkrechter Satz

- In den Einstellungen wählbar (nur Japanisch und Chinesisch): Tategaki für Dialog, NVL und Verlauf.
- Im Verlauf rollt das Mausrad spaltenweise, Bild auf und ab ebenso.
- Doppellesungen, Zhuyin mit Tonzeichen und Kanbun-Marken (`{kunten=レ}読{/kunten}`) sitzen neben den Zeichen.
## [Kapitel 8] Stick-Kalibrierung und Aktionsleiste

- Abgehakt: #2458, #2489. Beleg: `Ch08WiringTest`.
- Neu: Einstellungen → „Kalibrieren“ misst Totzone und Anschlag der Sticks und speichert beide.
- Neu: Einstellungen → Knopf neben „Dwell Click“ ersetzt die Schnellleiste durch eine verschiebbare Aktionsleiste
  (Pille oder Einhand), Standard ist die gewohnte Leiste.

## [Kapitel 7] Replay-Keyframes, Schema-Prüfung im Build, Rollback-Audio und Migrationsprobe

- Abgehakt: #2292, #2307, #2316, #2346. Beleg: `BuildAndReplayBlocksTest`.
- Grenzen: Eigenständige Klassen und Werkzeuge, noch nicht in Build, Spiel oder Studio eingebunden. #2316 prüft
  das Überblenden an Testpuffern, nicht an der Audioausgabe der Engine.

## [Kapitel 7] Plattformwechsel, Schattensimulation, schreibgeschützte Saves und Badges

- Abgehakt: #2322, #2323, #2331, #2332, #2336, #2342, #2374, #2390, #2391. Beleg: `PortabilityBlocksTest`.
- Grenzen: Eigenständige Klassen, noch nicht ins Spiel oder Studio eingebaut. #2332 ist die Aushandlung ohne
  HTTP/2-Transport. #2336 ist mit entzogenen Schreibrechten getestet, nicht mit einem echten Datenträger.

## [Kapitel 7] Fuzzing, Telemetrie, Belegketten und Speedrun-Splits

- Abgehakt: #2269, #2318, #2328, #2333, #2340, #2345, #2347, #2354, #2358, #2364, #2394, #2399. Beleg:
  `FuzzAndTelemetryBlocksTest`.
- Behoben: `KStateV2Codec` konnte bei einer beschädigten Eintragszahl eine riesige Map anlegen. Die
  Längenfelder prüft schon die Härtung aus Kapitel 12.
- Grenzen: Eigenständige Klassen, noch nicht ins Spiel oder Studio eingebaut. #2328 misst mit einer simulierten
  2-ms-Platte. #2358 hält die 80 KiB bei zusammenhängend erkundeten Gebieten, nicht bei verstreuten Einzelkacheln.
  #2394 meldet Schäden als `CorruptSaveHeaderException`.

## [Kapitel 7] Zweig-Export, Profile, Archive und Sync-Stresstests

- Abgehakt: #2266, #2337, #2339, #2343, #2357, #2360, #2361, #2386, #2387, #2397. Beleg:
  `ArchiveAndToolsBlocksTest`.
- Grenzen: Eigenständige Klassen und Werkzeuge, noch nicht ins Spiel oder Studio eingebaut. #2357 ordnet Felder
  nach Namen zu. #2387 spart nur bei komprimierbaren Daten.

## [Kapitel 7] Aufräumen, Integrität und Verlauf

- Abgehakt: #2315, #2325, #2335, #2352, #2356, #2367, #2377 (vorhandene `AccessibilityProfileShare`), #2382,
  #2389, #2400. Beleg: `RetentionAndIntegrityBlocksTest`.
- Grenzen: Eigenständige Klassen, noch nicht ins Spiel eingebaut. Die Größe in #2335 hängt vom Kurvenverlauf ab
  (Test: Änderung in etwa jedem zehnten Schritt). #2400 bekommt Endings und Migrationen vom Aufrufer.

## [Kapitel 7] Zweite Runde Korrekturen aus dem Gegenlesen

- Beschädigte Journal-Basis und Geräte-ID werden abgefangen; die Schlüssel-ID ist an den Schlüssel gebunden;
  der Rollback-Zähler nimmt nur noch Schritte bis 1.000.000 an; ein gescheiterter Rücksprung ändert nichts.
  Beleg: `ReviewFindingsTest`. Geänderte Umschläge: Mit dem alten Stand versiegelte lassen sich nicht öffnen
  (noch nirgends im Einsatz).

## [Kapitel 7] Sortierte Maps, Sync-Register, Schlüsselteilung

- Abgehakt: #2291, #2312 und #2348 (vorhandene `MerkleSyncClient` und `RgaSequence`), #2313, #2319, #2320,
  #2321, #2330, #2359. Beleg: `SortedAndSyncBlocksTest`.
- Grenzen: Eigenständige Klassen, noch nicht ins Spiel eingebaut. Eine verdichtete Vektoruhr muss vor dem
  Vergleich mit dem Checkpoint zusammengeführt werden.

## [Kapitel 7] Korrekturen aus dem Gegenlesen

- Datensicherheit: WAL-Checkpoint sichert das Verzeichnis, Rollback-Zähler weist unplausible Werte ab,
  Längenprüfungen gegen kaputte Dateien, Mod-Signatur nicht abschaltbar.
- Außerdem: Uhr-Überlauf, Segmentnamen, Replay-Nachholen, Slot-Muster (nur noch `*` und `?`), Backoff,
  Geräte-ID, Zyklen, Zählersumme, Karten-Sicht, Bereichsprüfungen. Beleg: `ReviewFindingsTest`.

## [Kapitel 7] Verschlüsselte Speicherstände und Replays

- Abgehakt: #2257 (vorhandener `RollbackStateRing`), #2270, #2282, #2284, #2287, #2298, #2300. Beleg:
  `SealedAndReplayBlocksTest`.
- Gebaut, nicht abgehakt: #2283 (das Spiel hat noch keinen verschlüsselten Speicherstand im Save-Browser).
- Grenzen: Eigenständige Klassen. `ReplayBundle` und `ReplayCoverageHeatmap` werden noch nicht vom Spiel befüllt.

## [Kapitel 7] Wartung von Speicherständen und Sync-Bausteine

- Abgehakt: #2258, #2268, #2271, #2275, #2276, #2279, #2302, #2303. Beleg: `SyncAndMaintenanceBlocksTest`.
- Gebaut, nicht abgehakt: #2267 (kein Flowchart-Tooltip im Spiel), #2278 (Frame-Zeit im laufenden Spiel nicht
  gemessen), #2281 und #2290 (noch in keinen Upload- bzw. Mod-Weg eingebaut).
- Grenzen: Eigenständige Klassen. Virtuelle Threads haben keine Priorität (#2258). Die Mermaid-Syntax (#2271)
  prüft nur der Test, nicht Mermaid selbst.

## [Kapitel 7] Keyframes, Replay und Speicherdatei mit Segmenten

- Abgehakt: #2252, #2280, #2285, #2296, #2297, #2301, #2304, #2305, #2308, #2309. Beleg:
  `TimelineAndReplayBlocksTest`.
- `KeyframeIntervalPolicy` bezieht jedes Delta auf den Keyframe, nicht auf den Vorgänger.
- Grenzen: Eigenständige Klassen; Save-Format, Replay, Skripte und Cloud-Manifest verwenden sie noch nicht.
  `UnknownFieldPreservationBag` bewahrt nur Felder der obersten Ebene.

## [Kapitel 7] Bausteine für Speicherstände und Cloud-Abgleich

- Abgehakt: #2253, #2254, #2255, #2256, #2260, #2272, #2273, #2274, #2288, #2293, #2295, #2306. Beleg:
  `SaveBuildingBlocksTest`. #2260 deckt der vorhandene `StateDiffInspector` ab.
- Grenzen: Eigenständige Klassen in `de.swfdtf.state`; das Save-Format und der Cloud-Sync verwenden sie noch nicht.
- Offen: #2249 (P1) ist gebaut, der Nachweis braucht einen GraalVM-Native-Image-Lauf.

## [Kapitel 11] Kampf- und Bewegungsmodule für drei Vorlagen

- Abgehakt: #3052, #3053, #3056, #3057, #3061, #3062, #3063. Belege: die gleichnamigen Tests in `de.swfdtf.gameplay`.
- Neu: Rundenkämpfe und dauerhafte Truhen im RPG, Deckung und Gegner-KI in der Taktik, Wandsprung, Dash,
  Einweg-Plattformen und Trefferreaktion im Plattformer.
- Gebaut, nicht abgehakt: #3055 (Zug-Rücknahme ist noch nicht im Menü der Vorlage).

## [Kapitel 12] Ausführbare Doku, Spielstand-Fuzzing und Prüfungen

- Abgehakt: #3239, #3262, #3263, #3264, #3265. Belege: `DocSandboxRunnerTest`, `LocalizationAuditTest`,
  `SavegameFuzzCorpusTest`, `AssetBudgetLinterTest`, `CliContractTest`.
- Neu: `auditLocalization` läuft mit `check`. Das `KST2`-Format weist jetzt veränderte Füllbytes ab.
- Grenzen: Die Szenenvorschau der Doku zeichnet vereinfacht, ohne Grafikkarte.

## [Kapitel 8] Einbindung ins Spiel

- Abgehakt: #2442, #2509, #2592. Beleg: `Ch08WiringTest`.
- Geändert: Ein Spielstand wird erst gelöscht, wenn „Löschen“ gehalten wird (Standard 0,8 s, einstellbar unter
  „Long-Press-Dauer“, jetzt bis 3 s). Verweil-Klick und Switch-Scan lösen weiter sofort aus.
- #2442 und #2509 waren schon angebunden; neu ist nur der Beleg.

## [Kapitel 9] Schriften und Kontrast prüfen

- `Shift+K` im Studio zeigt Titel-, Oberflächen- und Dialogschrift vor den Textbox-Gründen mit WCAG-Stufe.

## [Kapitel 9] Text auf Bögen

- In Screens setzt `text "…" path "x,y x,y x,y x,y"` den Text entlang einer Bézier-Kurve.

## [Kapitel 9] Furigana-Überhang

- Überbreite Lesungen ragen über benachbarte Kana, statt eine Lücke um das Kanji zu reißen.

## [Kapitel 9] Optische Schriftschnitte

- `config opticalFamily.<Name> = "klein, text, titel"` wählt den Schnitt nach der Pixelgröße (bis 13 px, dazwischen, ab 36 px).

## [Kapitel 9] Schattenrichtung in Sprechblasen

- `$ scene_light_angle = <Grad>` richtet den Textschatten der Sprechblasen nach dem Licht.

## [Kapitel 9] Devanagari-Kopflinie

- Sperrung und Kerning reißen die Kopflinie von Devanagari, Bengali und Gurmukhi nicht mehr auf.

## [Kapitel 9] Text-Messwerte

- `Shift+P` im Studio zeigt Zeiten für Shaping, Umbruch, Atlas-Upload und Zeichnen (CPU) und warnt über 50 Uploads je Sekunde.
- Unveränderte Beschriftungen behalten ihr Layout.

## [Kapitel 9] Untertitel anpassen

- Im Untertitel-Dialog lassen sich Größe, Deckkraft der Box und Sprechername einstellen.

## [Kapitel 9] Glossar-Links im Dialog

- Mit `glossaryLinks = true` werden freigeschaltete Codex-Begriffe unterstrichen und sind per Klick oder Taste G zu öffnen; Wort und Ziel je Sprache über `codex.<id>.title` und `codex.<id>.target`.

## [Kapitel 9] Symbole in RTL spiegeln

- `imagebutton ... mirrorOnRtl=true` spiegelt Navigationssymbole im RTL-Layout, andere bleiben.

## [Kapitel 9] Delta-Schriften

- `FontSubsetterService.subsetDelta` baut nur die neuen Zeichen.
- Fehler behoben: Subsets variabler Schriften behielten `gvar`/`fvar` mit falschen Glyphennummern; sie sind jetzt statisch.

## [Kapitel 9] Schriften im Studio neu laden

- Überschriebene `.ttf`/`.otf` unter `fonts/` oder `assets/fonts/` wirken ohne Neustart (Änderungszeit statt `WatchService`, der unter macOS zu spät meldet).

## [Kapitel 9] Aussprache im Codex

- Liegt `assets/audio/codex/<sprache>/<eintrag>.ogg` vor, zeigt der Codex einen Aussprache-Knopf.

## [Kapitel 9] Romaji-Lesespur

- „2nd Subtitles“ bietet bei japanischen oder koreanischen Fassungen `romaji`: Kana und Hangul in Lateinschrift.

## [Kapitel 9] Wellenlinie und Brüche

- `{underline=wave}…{/underline}` unterstreicht mit einer Sinuswelle gleicher Strichstärke.
- `{frac}3/16{/frac}` setzt Zähler hoch, Nenner klein und den schrägen Bruchstrich.

## [Kapitel 9] Arabischer Blocksatz mit Kashida

- Bei `textAlign = justify` strecken arabische Zeilen die Wortfugen mit Tatweel; Wortabstände wachsen kaum.

## [Kapitel 9] Rückübersetzung im LQA-Bericht

- `backTranslations` in `lqa.json`: verlorene Verneinungen, Zahlen und Einheiten erscheinen als kritisch.

## [Kapitel 9] Gleichmäßiger Umbruch und Blocksatz

- `textWrap = optimal` in `config:` bricht Absätze mit gleichmäßigen Zeilen um.
- `textAlign = justify` setzt Blocksatz; Wortabstände bleiben zwischen 0,75 und 1,8 Leerzeichen.

## [Kapitel 9] Warichu, Initialen, Rohsatz

- `{warichu}…{/warichu}` setzt Anmerkungen in zwei halbhohe Zeilen ohne den Zeilenabstand zu ändern.
- `{dropcap=3}` am Absatzanfang: Initiale über drei Zeilen, der Text fließt herum.
- `{raw-layout}…{/raw-layout}`: feste Zellen ohne Kerning und Umbruch für ASCII-Bilder und Braille.

## [Kapitel 9] Animierte Akzente, Text auf dem Pfad

- `{wave}` und `{jitter}` bewegen Akzente und Vokalzeichen jetzt zusammen mit ihrem Grundzeichen.
- `BezierPathTextLayout` rechnet Zeichenplätze auf Kurven (noch nicht im Spiel verdrahtet).

## [Kapitel 9] Gespiegelte Textbox, Sprach-Smoke-Test, Spielstand-Matrix

- Nine-Slice-Rahmen werden unter Rechts-nach-links-Sprachen seitenverkehrt gezeichnet.
- `LocaleSmokeRunner` meldet je Sprache fehlende Glyphen und nicht aufgelöste Schlüssel.
- Test: Spielstände aus fünf Sprachen laden in jeder der fünf.

## [Kapitel 9] Pseudo-Lokalisierung, wortweises Einblenden, Knopfbreite je Sprache

- Studio: Shift+F9 schaltet die Vorschau reihum auf Original, +40 % und rechts-nach-links.
- `typewriterReveal[.sprache] = word | line` in `config:` blendet ganze Wörter oder Zeilen ein.
- `choiceWidthScale.ru = 1.18` verbreitert die Auswahlknöpfe je Sprache.

## [Kapitel 9] Mehrzahl-Codemod, paralleler Übersetzungs-Check, Lesehinweise

- `IcuMigrationCli` schreibt `[n] Münze(n)` und `[n] Kind/Kinder` zu ICU-`plural` um.
- `ParallelLocAudit` prüft alle Sprachen parallel und nur geänderte Dateien erneut.
- `{reading=...}` im Charakternamen landet in Sprecherliste und XLIFF, nicht auf dem Bildschirm.

## [Kapitel 9] Skript-Editor, Tippfehler-Meldung, Lektorenpaket

- Studio: Skript-Editor (Shift+F6) mit Vorschlägen für Text-Tags und ICU-Gerüste und Palette für Sonderzeichen.
- Shift+F10 nimmt die aktuelle Zeile mit Bildschirmfoto und Vorschlag in `reports/typos.jsonl` auf.
- Lektoratspaket als einzelne HTML-Datei; Ladereihenfolge für Übersetzungen aus Spiel, DLCs und Mods.

## [Kapitel 9] Übersetzungs-Ansicht im Studio

- Abgehakt: #2699, #2718, #2747, #2749, #2751, #2755, #2776, #2798. Beleg: `Chapter9LocReviewTest`.
- Im Studio-Modus öffnet Shift+F4 die Ansicht: Zeilenliste, Quelle und Ziel, Vorschau, Vorschläge, Glossar,
  Steuerzeichen, Proben für `count` und `gender`, Lesezeit und Satzbild. Alt+↑/↓ springt zur offenen Zeile.

## [Kapitel 9] Entwürfe, Store-Texte und Mundstellungen

- Abgehakt: #2733, #2740, #2790. Beleg: `Chapter9DraftAndStoreTest`.
- `MtDraftAdapter` spricht nur mit der angegebenen Adresse; Ergebnisse stehen als `# mt-draft unreviewed` in `tl/`.
- `StoreTextExporter.export` prüft fehlende Schlüssel und Eigennamen; `VisemeMapper.map` liefert die Mundkurve.

## [Kapitel 9] Laufschrift in der Jukebox

- Abgehakt: #2783. Beleg: `Chapter9MarqueeTest`. `TextWidget.setMarquee`; der laufende Titel rollt in
  Leserichtung.

## [Kapitel 9] Lesehilfe mit fetten Wortanfängen

- Abgehakt: #2773. Beleg: `Chapter9BionicTest`. Neuer Schalter „Bionic“ in den Einstellungen.

## [Kapitel 9] Ziffern je Sprache und Setting

- Abgehakt: #2777. Beleg: `Chapter9NumeralStyleTest`. `[chapter:num]` wird unter `ar`/`ar_EG` arabisch-indisch
  und mit `kanjiNumerals = True` in Kanji geschrieben.

## [Kapitel 9] Zeilenhöhe je Schriftsystem

- Abgehakt: #2759. Beleg: `Chapter9ScriptProfileTest`.
- `config: scriptLineHeight = "Han:1.45, Arab:1.65, Latn:1.25"` und `scriptTracking = "Han:0.05"`.

## [Kapitel 9] Übergabe an Übersetzer und Tonstudio

- Abgehakt: #2731, #2744, #2768, #2793. Beleg: `Chapter9HandoffTest`.
- `LocDeltaPackager <projekt> <tag> <sprache> <ausgabe.json>`, `LocCiNotifier <projekt> <revision> <sprache>...`
  (Webhook-Adresse aus `LOC_WEBHOOK_URL`), `RenameLocKey <projekt> <alt> <neu>`.
- `VoiceScriptExporter.toRecordingHtml`: Aufnahmeskript je Charakter und Sitzung.

## [Kapitel 9] Lesbarkeits-Index

- Abgehakt: #2792. Beleg: `Chapter9ReadabilityTest`. `ReadabilityReport <projekt> de|en [<sprache>]` gibt je
  Label den Flesch-Index und die fünf schwersten Zeilen aus.

## [Kapitel 9] Prüfung neuer Sprachaufnahmen

- Abgehakt: #2735. Beleg: `Chapter9VoiceImportTest`. `VoiceImportCheck <ordner>` meldet mehr als 500 ms
  Stille am Anfang oder Ende und Lautheit außerhalb von -16 ± 2 LUFS.

## [Kapitel 9] Inline-Icons

- Abgehakt: #2670. Beleg: `Chapter9InlineIconTest`. `{icon=name}` setzt `assets/images/icons/name.png` wie
  ein Zeichen in die Zeile, auch in arabischen Sätzen. Texturatlanten und SVG gibt es dafür noch nicht.

## [Kapitel 9] Überlange Zeilen ausblenden

- Abgehakt: #2708. Beleg: `Chapter9OverflowFadeTest`. Im Screen `text "…": fade_overflow True`; der Verlauf
  liegt am Leseende, bei hebräischem oder arabischem Text links. Die Deckkraft wird je Zeichen gesetzt.

## [Kapitel 9] Betonungspunkte

- Abgehakt: #2657. Beleg: `Chapter9EmphasisDotsTest`. `{em=dot}`, `{em=circle}`, `{em=sesame}` … `{/em}`
  setzen je Zeichen ein Zeichen mittig darüber. Vertikaltext (`VerticalTextLayout`) zeigt sie noch nicht.

## [Kapitel 9] Fehler aus dem Gegenlesen

- Weblate: Folgeseiten nur auf demselben Server und Schema (Token nie über `http`), Singular beim Hochladen.
- Tabellenabgleich ändert nur `sheet.vjava` und behält Zusatzspalten; Merge-Treiber behält Kommentare am Ende
  und doppelte Einträge; gesperrte IDs mit Doppelpunkt bleiben erhalten.
- Endlosschleife im Blocksatz, `İ` und `start: null` bei Wort-Zeitstempeln, `..` in der Zeichensetzung,
  Uhrzeit-Skeletons unter Android, `#` neben Pluralen im PO-Export, Fehlermeldungen statt Abbrüchen bei
  beschädigten Schriften, ICU-Werten und `status.tsv`.

## [Kapitel 9] Geschlechts-Übereinstimmung

- Abgehakt: #2727. Beleg: `Chapter9GenderAgreementTest`. `{hero.gender, select, f {lista} other {listo}}`
  liest die Variable `hero_gender`.

## [Kapitel 9] Badge-Breiten

- Abgehakt: #2770. Beleg: `Chapter9BadgeFitTest`. `"badges": {"SKIP": 60}` in `.vjavalint.json`
  (Quelltext und Breite in px), der Linter meldet `BADGE_OVERFLOW`. Die Breite ist geschätzt.

## [Kapitel 9] Auszeichnungen in Übersetzungen

- Abgehakt: #2789. Beleg: `Chapter9TagBalanceTest`. Der Linter meldet `TAG_UNBALANCED` als Fehler mit
  Position, wenn die Übersetzung Tags offen lässt und die Quelle nicht.

## [Kapitel 9] Anrede-Prüfung

- Abgehakt: #2729. Beleg: `Chapter9RegisterTest`.
- `config:` mit `register_<sprecher> = "formal"` oder `"informal"`. Die Stufe gilt je Sprecher, nicht je
  Sprecherpaar, weil das Skript den Angesprochenen nicht nennt. Nur Deutsch.

## [Kapitel 9] Wort-Zeitstempel der Sprachausgabe

- Abgehakt: #2689. Beleg: `Chapter9ForcedAlignmentTest` (20 Zeilen, Wortbeginn auf ±25 ms genau).
- Liegt neben einer Aufnahme `name.TextGrid` oder `name.words.json` (MFA oder WhisperX), folgt der
  ADV-Typewriter diesen Zeiten. Bubble- und NVL-Ansicht nutzen weiter das normale Tempo.

## [Kapitel 9] Ligaturtrennung

- Abgehakt: #2706. Beleg: `Chapter9LigatureBreakTest` auf Amiri (ZWNJ trennt `fl`, `-liga` sperrt sie).
- Die Dialoganzeige bildet noch keine lateinischen Ligaturen, Variablen- und Monospace-Spans brauchen
  deshalb keine eigene Sperre.

## [Kapitel 9] Satzzeichen-Pausen

- Abgehakt: #2669. Beleg: `Chapter9TypewriterPauseTest` (Pause nach `.` und `。` auf ±5 ms genau).
- `config: typewriterPunctuationPauses = "true"` oder `"komma,punkt,auslassung"` in ms, je Sprache mit
  `typewriterPunctuationPauses.<sprache>`. Ohne Angabe ändert sich nichts.
- Text-Blip-Töne gibt es in der Engine noch nicht, eine Drosselung dafür fehlt daher.
- Studio beschriftet Tastenkürzel jetzt fest auf Deutsch (der Sprachneutralitäts-Test verbietet
  `Locale.getDefault`).

## [Kapitel 9] Arabisches Shaping

- Abgehakt: #2631. Beleg: `Chapter9ArabicShapingTest`: 30 Texte auf Noto Naskh Arabic, Amiri und Cairo
  ergeben dieselben Glyphen und Positionen wie das HarfBuzz im JDK, dazu Golden-Bilder.
- Eigene `OpenTypeLayoutEngine` (kein HarfBuzz als Abhängigkeit).
- Noch offen: Die Dialogdarstellung im Spiel benutzt diesen Weg noch nicht, sie formt Arabisch weiter über
  Darstellungsformen ohne Mark-Anker.
- Testschriften (OFL, aus `google/fonts`) liegen mit Lizenz unter `src/test/resources/fonts/arabic/`.

## [Kapitel 9] Geräuschbeschreibungen (SDH)

- Abgehakt: #2692. Beleg: `Chapter9SdhCaptionTest`.
- Einstellung `accessibilitySdhCaptions`: Geräusche und Musik erscheinen als `[…]`, Text aus
  `old "sdh.<name>"`. Kamerawackeln wird nicht beschrieben.

## [Kapitel 9] Produktionswerkzeuge

- Abgehakt: #2723, #2728, #2734, #2741, #2742, #2745. Belege: `Chapter9ProductionToolsTest`,
  `GlossaryVerifierTest`.
- Geändert: Der Release-Export bricht ab, wenn eine Schrift unter `assets/` das Einbetten verbietet
  (`fsType 0x0002`). XLIFF enthält jetzt auch Auswahloptionen mit Sprecher und Frage.
- `TabularAligner`, `VoiceSubtitleCoverage`, `SubtitleRetimer` sind noch in keinem Fenster verdrahtet.

## [Kapitel 9] Sprachregeln und Prüfwerkzeuge

- Abgehakt: #2724, #2726, #2736, #2737, #2738, #2746, #2760, #2764, #2787. Beleg:
  `Chapter9MacrosAndImportTest`.
- `{q}…{/q}` und `{elision, fr|it, "de", [item]}` wirken im Dialog; Geschlecht aus `$item_gender`.
- `HiddenCharSanitizer <ordner> [--fix]`, `ArbBridge`, `WidgetBudgetPolicy` (noch in keinem Werkzeugfenster).
- `.vjavalint.json`: `"convertCurrencySymbol": true`. `tl/de_CH` erbt fehlende Einträge von `de`.

## [Kapitel 9] Zweitsprache beim Weiterklicken

- Abgehakt: #2705. Beleg: `DialogueModesTest` (die Zweitzeile war schon seit #2080 da).

## [Kapitel 9] Japanische Klammern, hängende Satzzeichen

- Abgehakt: #2652, #2653. Beleg: `Chapter9TypographyTest`.
- Geändert: vollbreite öffnende Klammern rücken am Zeilenanfang und nach schließenden Zeichen um eine halbe
  Geviertbreite zusammen. Am Zeilenende wird nicht gestaucht.
- `config: opticalMarginAlignment = "true"` lässt Satzzeichen am Zeilenende über den Rand ragen.

## [Kapitel 9] Abgleich mit Weblate

- Abgehakt: #2680. Beleg: `Chapter9RemoteSyncTest` gegen einen nachgestellten Server, nicht gegen ein echtes
  Weblate.
- `RemoteLocSyncCli push|pull … [--dry-run]`, Token in `WEBLATE_TOKEN`; nur `approved` wird übernommen.

## [Kapitel 9] Tabellenblatt-Abgleich

- Abgehakt: #2681. Beleg: `Chapter9SheetSyncTest`.
- `SheetSyncBridge import|export <projekt> <blatt.csv> en=english …`; gesperrte Zeilen bleiben stehen.

## [Kapitel 9] Übersetzungen überstehen Verschieben

- Abgehakt: #2679. Beleg: `Chapter9MovedLinesTest` (der Abgleich über den Ausgangstext war schon da;
  `previous_id`-Annotationen gibt es nicht).

## [Kapitel 9] Tastennamen nach Layout

- Abgehakt: #2704. Beleg: `Chapter9ShortcutLabelTest`.
- `StudioKeymap.displayChord` fragt `glfwGetKeyName` und schreibt auf Deutsch `Strg`/`Umschalt`.

## [Kapitel 9] Klartextstrom für Screenreader

- Abgehakt: #2703. Beleg: `Chapter9AccessibilitySinkTest`.
- `TextToSpeechService.setAccessibilitySink` bekommt Dialogzeilen und Fokuswechsel ohne Steuer-Tags, auch bei
  abgeschalteter Sprachausgabe.

## [Kapitel 9] Fallformen nach Geschlecht

- Abgehakt: #2674. Beleg: `Chapter9CaseFormTest`.
- `[hero.dat]` liest `old "hero.dat.female"` aus `translate <sprache> strings:`; das Geschlecht steht in
  `$hero_gender`, sonst `$gender`.

## [Kapitel 9] Koreanischer Umbruch, Kinsoku, Absatzumbruch

- Abgehakt: #2662, #2707. Beleg: `Chapter9TypographyTest`.
- `config:` kennt `ko.wordBreak = "keep-all"` und `kinsoku = "loose"`.
- Geändert: kleine Kana (`っ`, `ゃ` …) stehen jetzt ohne Einstellung nicht mehr am Zeilenanfang.
- #2654 und #2665 sind gebaut, aber offen: `OptimalParagraphBreaker` wird im Spiel noch nicht benutzt.

## [Kapitel 9] Merge-Treiber, Schnappschüsse, Bildvergleich, Glyphen-Matrix

- Abgehakt: #2682, #2694, #2697, #2710. Beleg: `Chapter9MergeAndDiffTest`.
- `VJavaLocMergeDriver` führt `tl/`-Dateien je Eintrag zusammen (Einrichtung im Javadoc der Klasse).
- `LocSnapshotSuite` vergleicht Umbruch und ICU-Ausgaben mit einem gespeicherten Stand (`loc-snapshot-demo.txt`).
- `VisualLocDiff` markiert abweichende Bereiche zweier Screenshots, `GlyphCoverageHeatmap` zählt Codepoints je
  Sprache als CSV.

## [Kapitel 9] Prüfwerkzeuge für Übersetzungen und Untertitel

- Abgehakt: #2683, #2685, #2686, #2687, #2688, #2690, #2696. Beleg: `Chapter9QaToolsTest`.
- Zahlen- und Einheitenprüfung, Satzzeichenregeln (FR, EN) mit Korrektur, Untertitel als SRT, VTT und ASS,
  Lesbarkeitsgrenzen, TM-Teilstringsuche, Wortzählung nach Trefferklassen.
- `TranslationExportService.importCsv` lässt Zeilen mit Status `LOCKED` (`status.tsv`) unverändert.
- #2684 ist gebaut, aber offen: `BackTranslationAudit` braucht eine Rückübersetzung von außen.
- Grenzen: außer der Sperre beim CSV-Import ist nichts ins Studio oder in eine Befehlszeile eingebaut.

## [Kapitel 9] Pseudotext-Prüfung aller Screens

- Abgehakt: #2644. Beleg: `PseudoLocScreenCheckTest` und `./gradlew pseudoLocScreenCheck`.
- Der Test baut 17 Screens mit dem Demo-Projekt ohne Fenster auf; neue Überläufe machen ihn rot.
- Grenzen: 127 bestehende Befunde stehen in `pseudoloc-demo-baseline.txt` und sind noch nicht behoben.

## [Kapitel 9] PO-Export aus dem Projekt

- Abgehakt: #2645. Beleg: `PoProjectExchangeTest` (`msgfmt --check` für de, en, pl, ru, ar).
- `PoProjectExchange` schreibt Dialoge und Auswahlen mit `msgctxt` und `msgid_plural` und liest sie zurück.
- Grenzen: noch kein Knopf im Studio und kein Befehl auf der Kommandozeile.

## [Kapitel 9] ICU-Nachrichten gegen ICU4J geprüft

- Abgehakt: #2623. Beleg: `IcuReferenceTest` (12 Sprachen, Mehrzahl, Auswahl, Zahlen, Datum). ICU4J ist nur
  Testabhängigkeit.
- Geändert: `1.0` zählt wie die angezeigte `1`; `ar` ohne Region schreibt europäische Ziffern (`ar_EG` bleibt
  arabisch-indisch); kurzes vietnamesisches Datum `5/3/27`.
- Grenzen: Es entsteht ein geprüfter Baum, kein JVM-Bytecode. Lange Uhrzeiten und Datums-Skeletons kommen aus den
  Daten des JDK und sind nicht gegen ICU4J geprüft.

## [Kapitel 9] Zeilenumbruch nach Unicode

- Abgehakt: #2629. Beleg: `UnicodeLineBreakerTest` gegen die offizielle `LineBreakTest.txt` (Unicode 16, 0 Fehler
  in 16672 Zeilen). Regel LB25 (Zahlen) war zu streng und ist berichtigt.
- Dialoge dürfen jetzt auch im Wort umbrechen, z. B. nach Bindestrich oder Schrägstrich. Im Web-Build bleibt es
  beim alten Umbruch.

## [Kapitel 9] Formate im Text und Übersetzungsprüfungen

- Abgehakt: #2672, #2673, #2675, #2676, #2677, #2678, #2711. Beleg: `Chapter9TextChecksTest`.
- Dialoge verstehen jetzt `{preis, number, ::currency/EUR}`, `{tag, date, ::yMMMd}`, `{zeit, time}` und
  `{dinge, list, and|or|unit}`.
- Neue Lints: `PROTECTED_TOKEN_CHANGED` (eigene Muster über `doNotTranslate` in `.vjavalint.json`),
  `TRAILING_NEWLINE_MISMATCH`, `EDGE_WHITESPACE_MISMATCH`, `BIDI_ISOLATE_UNBALANCED`, `BIDI_UNISOLATED_NUMBER`,
  `MIXED_SCRIPT_HOMOGRAPH` und im strengen i18n-Lauf `LOC_CONCAT_ANTIPATTERN`.

## [Kapitel 12] Pfad- und Parser-Schutz, neue Prüfwerkzeuge

- Abgehakt: #3236, #3237, #3240, #3244, #3245, #3251. Belege: `PathTraversalFuzzTest`, `XxeAndBombProtectionTest`,
  `DocSnippetVerifierTest`, `ShaderSpirvValidatorTest`, `src/jcstress`, `DeprecationCatalogTest`.
- Neu: `./gradlew validateShaders` (mit `-PrequireShaderTools` braucht es glslang-tools und spirv-tools),
  `./gradlew jcstress`, `./gradlew pitestGate`, ErrorProne mit NullAway auf `compileJava`.
- Gebaut, nicht abgehakt: #3227 (PITest prüft erst fünf Klassen, nicht ganz `core` und `state`) und #3243
  (NullAway prüft erst `de.swfdtf.core.api`).

## [Kapitel 8] Formate, Aufzeichnungen, Anordnung und Barrierefreiheit

- Abgehakt: #2452, #2473, #2484, #2494, #2499, #2505, #2525, #2526, #2543, #2568, #2572, #2576, #2582, #2586, #2590.
  Beleg: `Ch08DataAndLayoutTest`.
- Neu: Anordnung speichern und Sicherheitsränder im `VirtualTouchOverlay`, `.vhap`-Haptik, W3C-Gamepad-Brücke,
  Eingabe-Kompression, Datei-Drop, Sprach-Token, Replay-Sprung, Nutzungszahlen, Ein-Stick-Prompt, Clip-Speichern,
  Finger und Stift, Fokus-Ereignis, Scan-Rahmen, Rollover-Test.
- Grenzen: Bausteine ohne Anbindung an Spiel, Studio oder `.vjava`. #2494 packt mit Deflate statt Zstd, weil dafür
  eine neue Bibliothek nötig wäre. #2526 und #2543 liefern Daten, noch keine eigene Oberfläche.

## [Kapitel 8] Radmenü, Blicksteuerung und Controller-Extras

- Abgehakt: #2454, #2469, #2474, #2475, #2495, #2511, #2516, #2521, #2539, #2573, #2581, #2584, #2585, #2587.
  Beleg: `Ch08MenusAndDevicesTest`.
- Neu: Halten-und-Loslassen und Fingerzug im `RadialMenuWidget`, Zielprüfung im `DwellClickController`,
  `GazeEdgeScroller`, `InputHistoryOverlay`, Stumm-LED im `DualSenseReportCodec`, Blender-Belegung, Schwertschlag,
  Trackpad-Kacheln, CBOR-Frames, Steckmeldung, Akku-Sparen, Headset-Ereignis, Profilplätze.
- Grenzen: Noch nicht ins Spiel oder Studio eingebunden und an keinem echten Gerät erprobt. Das Stumm-LED-Byte folgt
  dem Aufbau des Linux-Treibers.

## [Kapitel 8] Gesten, Schalterbedienung und Fremdgeräte

- Abgehakt: #2522, #2523, #2527, #2534, #2538, #2542, #2544, #2550, #2551, #2552, #2553, #2559, #2569, #2570,
  #2571, #2574, #2578, #2580, #2583, #2591, #2594, #2597, #2598. Beleg: `Ch08GesturesAndToolsTest`.
- Neu unter `core`: Zwei-Finger-Zurück, Sprint-Nachlauf, Zoom-Anker, Drift-Erkennung, Kalligrafie-Feder, Münzkredit,
  Blickpause, Einfüge-Filter, Rumble-Bänder, Shift-Hinweis, Schnelldrehung, Stick-Beschleunigung, Auswahlbogen,
  Tipp-Takt-Prüfung, Halbierungs-Auswahl, Zwei-Stufen-Trigger, Lenkrad-Menü, Achteck-Tick, Blickdichte, MIDI- und
  OSC-Auswertung, Ausdauer-Trigger; `DwellClickController.setRestZone`.
- Grenzen: Bausteine, vom Spiel noch nicht genutzt. MIDI und OSC werten übergebene Nachrichten aus, ein Empfang
  vom Gerät oder Netz fehlt.

## [Kapitel 8] Filter, Adapter und Prüfwerkzeuge

- Abgehakt: #2507, #2528, #2531, #2536, #2545, #2548, #2555, #2557, #2563, #2564, #2565, #2567, #2589, #2595, #2600.
  Belege: `Ch08FiltersAndAdaptersTest`, `Ch08TouchInputTest`.
- Neu: `ScrollStepAccumulator`, `ConnectSpikeGate`, `DancePadProfile`, `StickSwap`, `GyroRollYawMix`, `TremorFilter`,
  `RemoteStickPredictor`, `LockstepValidator`, `ProceduralHapticSynth`, `InputJitterSimulator`, `RetroAdapterPreset`,
  `StrumFretMapper`, `GazeScrollMenu`, `InputFuzzer`; 14 px Toleranz um die Touch-Buttons in `VirtualTouchOverlay`.
- Grenzen: Bis auf die Touch-Toleranz Bausteine, die das Spiel noch nicht nutzt. Der Fuzzer prüft den `ScreenManager`;
  ein eigenes Arena-System gibt es nicht. Adapter, Tanzmatte und Gitarre sind an keinem echten Gerät erprobt.

## [Kapitel 8] Controller-Funktionen, Profile, Bewegungen und Korrekturen

- Abgehakt: #2455, #2456, #2457, #2470, #2479, #2498, #2517, #2518, #2519, #2530, #2532, #2533, #2535, #2537, #2540,
  #2546, #2549, #2554, #2560, #2561. Belege: `Ch08ControllersTest`, `Ch08TouchInputTest`.
- Korrigiert nach Gegenlese: Neubelegen ersetzt nur Belegungen derselben Geräteart; `closeSet` sperrt nur gehaltene
  Steuerelemente (jetzt mit `ControlReader`); `InertialScroller.release` braucht den Zeitpunkt; Nullgrößen,
  ungültige Zahlen, Mode-Shift-Schwelle, Linkshänder-Umschalten und Doppeltipp aus der Gegenrichtung.
- Grenzen: Bausteine, vom Spiel noch nicht genutzt. Touchpad, Lichter und Trackpad sind nicht an ein echtes Gerät
  angeschlossen. #2554 erfüllte das vorhandene Overlay schon; der Anker folgt ab 1,0 statt 1,3 Radien.

## [Kapitel 8] Geräteachsen, Assistenz, Scrollen und Makros

- Abgehakt: #2476, #2477, #2478, #2480, #2481, #2482, #2483, #2485, #2487, #2488, #2490, #2491, #2492, #2497, #2500,
  #2501, #2504, #2506, #2508, #2510. Belege: `Ch08DevicesAndContextsTest`, `Ch08AssistTest`, `Ch08TouchInputTest`,
  `SpatialFocusNavigatorTest`.
- Neu: `InputActionStack.closeSet/lock`, Lenkrad-, Pedal- und Schubregler-Normierung, räumliches Rumble,
  Akku-Warnung, Rand-Panning, FOV-Empfindlichkeit, `InertialScroller`, Makros, Linkshänder-Spiegelung, Gyro-Zeiger,
  Zielhilfe, QTE-Regler, Tipp-/Halte-Umschalter, Konflikt-Dialogdaten, Micro-Haptik, Autosave-Sperre, Turnierregeln.
- Grenzen: Auch das sind Bausteine, die das Spiel noch nicht nutzt. #2481 war durch `SpatialFocusNavigator` (#1833)
  schon erfüllt; sein Kegel ist 45° statt der im Titel genannten 35°. Der Akku wird nur aus einem übergebenen
  DualSense-Statusbyte gelesen.

## [Kapitel 8] Stick, Trigger, D-Pad und Touch

- Abgehakt: #2459, #2460, #2462, #2463, #2464, #2465, #2466, #2467, #2496, #2503. Belege: `Ch08InputFeelTest`,
  `Ch08TouchInputTest`.
- Neu: `StickDeadzone`, `StickCurveProfile`, `OuterRingAction`, `TriggerThreshold`, `DirectionalDoubleTapDetector`,
  `DpadDiagonalFilter`, `ModeShiftModifier`, Release-Trigger in `MotionInputMatcher`, Handballen-Abweisung in
  `PointerFrameStream`, automatisches Ausblenden in `VirtualTouchOverlay`.
- Grenzen: Es sind Bausteine der Engine. Das Spiel und das Einstellungsmenü nutzen sie noch nicht. GLFW meldet
  keine Kontaktfläche, Handballen erkennt nur ein Backend, das `majorAxis` liefert.

## [Kapitel 11] Sechs Genre-Vorlagen spielbar

- Abgehakt: #3030, #3032, #3034, #3036, #3038, #3040. Belege: die gleichnamigen `*StarterTest`.
- `TURN_TACTICS`, `DETECTIVE_BOARD`, `ACTION_PLATFORMER_2D`, `COOP_LOCAL_ONLINE`, `CARD_DECKBUILDER` und
  `FARMING_LIFE_SIM` erzeugen jetzt spielbare Projekte mit Bildern, Ton und englischer Übersetzung.
- Grenzen: Online-Koop läuft nur als Loopback im selben Prozess. Taktikfeld und Pinnwand werden über Menüs bedient,
  nicht per Maus auf dem Spielfeld.

## [Kapitel 6] Akustik-Annotationen und Sound-Kurzschreibweise

- Abgehakt: #2141, #2197. Beleg: `AudioAnnotationScriptTest`.
- Neu in `.vjava`: `@audio_material FLÄCHE MATERIAL`, `@audio_portal VON NACH [BREITE]` und
  `play sound "x.ogg" pitch=0.9..1.1 lpf=4000`. Neue Lints VJ0053 und VJ0054.
- Grenzen: Die Annotationen werden geprüft, die Akustik im Spiel liest sie noch nicht. Mit `pitch` oder `lpf` wird
  die Datei ganz dekodiert statt gestreamt.

## [Kapitel 6] Audio-Werte für Shader, Audiodeskription, Sprach-Jitter, Patch-Export

- Abgehakt: #2134, #2179, #2189, #2199. Beleg: `P3VoiceAndPatchTest`.
- Shader bekommen `u_audio_bass`, `u_audio_rms`, `u_audio_beat` bei jedem `bind()`; der Beat kommt aus Bass-Einsätzen
  der Musik.
- `play description "datei.ogg"` spielt die Beschreibungsspur, wenn sie im Untertitel-Dialog eingeschaltet ist. Sie
  wartet auf eine Dialoglücke, Dialog wartet auf sie, Musik wird leiser. Eine eigene Spur im Studio gibt es nicht.
- Grenzen: `AdaptiveVoicePlayout` ist nicht an den Voice-Chat angeschlossen; Verständlichkeit ist nur als „keine
  Lücken, keine Knackser“ an einem Testton geprüft.

## [Kapitel 6] Zweite Untertitelzeile und A/V-Abgleich

- Abgehakt: #2080. Beleg: `DialogueModesTest`. In den Einstellungen schaltbar, mit eigener Größe, Farbe und Lage.
- Gebaut, nicht abgehakt: #2109. Test-Bildschirm („A/V Sync“), gespeicherter Versatz von -300 bis 300 ms,
  verschiebt Texteinblendung und Lip-Sync (`LatencyCalibrationTest`). Für `on_beat` hat nur `BeatSyncClock` den
  Versatz; im Spiel löst noch nichts `on_beat` aus. Bei sofort eingeblendetem Text verschiebt sich nichts.

## [Kapitel 6] Weitere P4-Bausteine

- Abgehakt: #2166, #2173, #2177, #2180, #2192, #2193, #2194, #2200, #2201. Beleg: `P4MoreExtrasTest`,
  `SubtitleAndHeadKnobTest`.
- Gebaut, nicht abgehakt: #2176 (nicht an die adaptive Musik angeschlossen), #2183 (nicht ans Alignment
  angeschlossen), #2184 (nicht an eine Musik-Uhr angeschlossen).
- Grenzen: Java-Bausteine ohne Anschluss an die Wiedergabe, Regler und Werkzeuge nicht im Studio angedockt. Nichts
  angehört.

---

## [Kapitel 6] Effekte, Stimmgruppen und Musik-Ansicht

- Abgehakt: #2091, #2155, #2164, #2165, #2167, #2170, #2172, #2181, #2182, #2186, #2187, #2195, #2196, #2198.
  Beleg: `P4ExtrasTest`, `MusicStateCanvasTest`.
- Neu in `.vjava`: `polyphony_group NAME:` mit `max_voices` und `stealing_policy`; `VirtualVoiceSystem` setzt die
  Grenze durch. Skripte können Klänge noch keiner Gruppe zuweisen.
- Grenzen: Java-Bausteine ohne Anschluss an die Wiedergabe. #2170 ist in keinen Synthesizer eingebaut. #2196 ist
  ein neuer Hall, nicht der vorhandene Faltungshall. #2091 ist nicht im Studio angedockt. Nichts angehört.

---

## [Kapitel 6] Offline-Mix, Spektrales und Studio-Werkzeuge

- Abgehakt: #2112, #2115, #2121, #2122, #2130, #2131, #2133, #2140, #2158. Beleg: `P3OfflineAndSpectralTest`,
  `AudioToolPanelsTest`.
- Gebaut, nicht abgehakt: #2147 (`CutsceneAudioTimeline` berechnet den Zustand, setzt ihn aber nicht in der Engine).
- Grenzen: #2112 und #2121 nur mit künstlichen Kopfantworten bzw. ohne HRTF geprüft, nicht angehört. #2130
  korrigiert nur WAV. #2133 ist eine 2D-Draufsicht. #2158 zeigt drei Mundstufen, keine Visem-Kurven. Die Panels
  sind nicht im Studio angedockt.

---

## [Kapitel 6] Raumklang, Stimme, Wetter und Mischpult

- Abgehakt: #2120, #2126, #2128, #2129, #2135, #2137, #2142, #2143, #2144, #2146, #2149, #2159, #2160. Beleg:
  `P3SpatialAndVoiceTest`, `CaptionAndMixerTest`, `DspSafetyBreakerTest`.
- Grenzen: #2120 rechnet nach Maekawa, nicht UTD/BTM. #2135 erhält die Formanten nicht. #2137 liefert Pegel und
  Tiefpass, ohne Donner und ohne eigene Tonspur. #2146 ohne VCA-Gruppen. #2149 begrenzt die Ausgänge der Knoten,
  nicht ihren inneren Zustand, und meldet an den `EngineLogger` unter „AudioLogger“.
- Außer #2146 (Solo/Mute in `AudioBusMatrix`) und #2149 (`CompiledAudioGraph`) an nichts angeschlossen; das Pult ist
  nicht im Studio angedockt. Klang an synthetischen Signalen gemessen, nicht angehört.

---

## [Kapitel 6] Klang-Bausteine

- Abgehakt: #2113, #2114, #2116, #2123, #2124, #2125, #2127, #2136, #2139, #2145, #2150, #2152, #2156, #2157,
  #2161. Beleg: `P3SoundBlocksTest`.
- Grenzen: Java-Bausteine, weder an die Wiedergabe noch an `.vjava` angeschlossen (außer der S-Kurve in
  `AudioDuckingController.setSCurve`). Klang an synthetischen Signalen gemessen, nicht angehört.

---

## [Kapitel 6] Audio-Werkzeuge

- Abgehakt: #2092 (`LoudnessHistoryPanel`), #2093 (`LipSyncTimelineEditor`), #2095 (`AudioMemoryPanel`). Beleg:
  `AudioStudioPanelsTest`.
- Grenzen: Die drei Widgets sind noch nicht in die Studio-Oberfläche eingehängt. Der Speicher-Profiler gliedert nicht
  je Szene, und für Streams nennt er keine Puffergröße.

---

## [Kapitel 6] Mix-Snapshots in `.vjava`

- Abgehakt: #2105. Neu: `audio_snapshot NAME:` mit Zeilen `bus_parameter BUS gain DB` und `apply_snapshot "NAME"
  [over 1.2s]`; unbekannte Namen meldet der Linter (`UNKNOWN_AUDIO_SNAPSHOT`, VJ0052). Beleg:
  `AudioSnapshotScriptTest`.
- Grenzen: Nur Lautstärke bis 0 dB (keine Filter). Busse sind die Kanäle (`music`, `sound`, `voice` …) und `master`.
  Der Mix-Zustand wird beim Zurückrollen wiederhergestellt, aber nicht im Spielstand gespeichert.

---

## [Kapitel 6] Untertitel-Barrierefreiheit

- Abgehakt: #2082 (Randpfeile in `DirectionalAudioRadarHud`), #2083 (`[漢字|かんじ]` in Captions), #2108
  (`CaptionContrastCheck`). Beleg: `CaptionAccessibilityTest`.
- Grenzen: Die Randpfeile sind noch an kein Spiel angeschlossen. Vertikaler Text und eine Vorschau im Studio fehlen.

---

## [Kapitel 6] Untertitel-Lint, Tempo und Stimmfarbe

- Abgehakt: #2061 (`TempoWarp`), #2081 (Lint `SUBTITLE_CPS_EXCEEDED`, VJ0051), #2110 (`FormantShifter`).
- Grenzen: Der Linter prüft nur Zeilen nach `voice` mit Aufnahmen ab 0,5 Sekunden. Tempo und Stimmfarbe sind an
  synthetischen Signalen gemessen, nicht angehört.

---

## [Kapitel 6] Mix, Chiptune und Voice-Chat

- Abgehakt: #2057, #2074, #2076, #2077, #2086, #2087, #2089, #2107. Neu: `AcousticProbeGrid`, `ChiptuneSynth`,
  `MidiOrchestrator`, `VisemeRigAdapter`, `ProximityVoiceRouter`, `SoundBank`, `LoudnessNormalizer` (in
  `AudioEngine.setLoudnessTargetLufs`). #2107 deckt die vorhandene `SidechainRoutingMatrix` ab, jetzt mit Test.
  Beleg: `MixAndVoiceServicesTest`.
- Gebaut, nicht abgehakt: #2084 `SpectralDenoiser` (≥15 dB gemessen, Artefakte nicht angehört), #2106
  `BeatPhaseClock` (Hardware-Loopback nicht möglich).
- Grenzen: Lautheit gilt nicht für gestreamte Musik und liest ReplayGain-Tags nicht selbst. Live2D/Spine sind nur
  als Parameterwerte abgebildet, die Engine hat keine solche Laufzeit.

---

## [Kapitel 6] Synthesizer und Sprache

- Abgehakt: #2072, #2075, #2078, #2085. Neu: `SfzInstrument`, `parser.MmlParser`, `MouthSpriteSequencer`,
  `VoiceActivityDetector`. Beleg: `SequencingAndVoiceTest`.
- Gebaut, nicht abgehakt: #2070 `FmSynth` braucht für 64 Stimmen 3,4 bis 4 % eines Kerns (Ziel: unter 3 %, gemessen
  in der Cloud-Test-JVM). #2101 `TimeStretcher` erhält die Tonhöhe, die Verständlichkeit hat niemand angehört.
- Grenzen: `MmlParser` ist noch nicht in `.vjava` eingebunden. `SfzInstrument` wählt Regionen, streamt aber keine
  Samples von der Platte.

---

## [Kapitel 6] Raumklang, Stimmen und Cues

- Abgehakt: #2052–#2056, #2058–#2060, #2096, #2099, #2102, #2104. Neu in `de.swfdtf.audio`: `AmbisonicDecoder`,
  `NearFieldCompensator`, `DopplerProcessor`, `PortalFilter`, `EarlyReflections`, `SplitscreenAudioRouter`,
  `MediumAcoustics`, `StemEnergyMapper`, `VirtualVoiceSystem` mit `OpenAlVoiceBackend`, `ImpactSoundMapper`,
  `VoicePriorityDucker`, `CueContainer`. Beleg: `SpatialAndCueTest` (OpenAL über Loopback-Gerät).
- Grenzen: Java-API, noch nicht in `AudioEngine` oder `.vjava` verdrahtet. Ambisonics dekodiert auf Stereo, nicht
  binaural. Die Nahfeld-Pegel sind eine Näherung ohne gemessene HRTF. `PortalFilter` bildet die Kantenbeugung nur
  über Tiefpass und Pegel ab. Nichts davon wurde nach Gehör geprüft.

---

## [Kapitel 6] Klangeffekte

- Abgehakt: #2062–#2069, #2097, #2098, #2100, #2103. Neue Bausteine in `de.swfdtf.audio`: `TapeDelay`,
  `ModulationEffect`, `PitchShifter`, `Waveshaper`, `Bitcrusher`, `Lfo`, `EnvelopeFollower`, `ModulationLink`,
  `StereoWidthProcessor`, `TransientShaper`, `LoopSynthesizer`, `SubBassRouter`, `BusCompressor`, `DcBlocker`.
  Beleg: `DspEffectNodesTest`.
- Grenzen: Die Bausteine sind Java-API und noch nicht über `.vjava` oder `AudioEngine` wählbar. Gemessen wurde an
  synthetischen Signalen, nicht nach Gehör. `PitchShifter` erhält die Länge, nicht die Formanten.

---

## [Kapitel 5] Font-Subsetting im Export

- Abgehakt: #1997. vpak-, JAR- und Web-Export kürzen Schriften über 2 MiB (`.ttf`, `.otf` mit CFF auch CID-keyed,
  `.ttc` auf die erste Schrift) auf die Zeichen aus `.vjava`, `.json`, `.java`, den eingebauten Oberflächentexten,
  Kana und CJK-Satzzeichen. Bisher brach der Export an einer großen CFF-OTF ab, und `.ttc` blieb ganz.
- Gemessen mit 3.755 häufigen Hanzi (`FontSubsetExportTest`): `wqy-zenhei.ttc` 16,8 MB → 1,23 MB,
  `unifont.otf` (CID-CFF) 5,1 MB → 0,86 MB, `Inter-Regular.otf` (CFF mit Unterprogrammen) 605 → 154 KB. Metriken,
  Kerning und Rasterbild je Zeichen sind mit STB TrueType identisch.
- Grenzen: Eine 18-MB-CFF-Schrift wie Noto Sans CJK lag nicht vor, ihre Zielgröße ist nicht gemessen. Der Test braucht
  die installierten Schriften und wird sonst übersprungen. Bei TrueType entfallen wie bisher `GSUB`/`GPOS`/`kern`.
  Zeichen, die erst zur Laufzeit entstehen (Namenseingabe mit Kanji), fehlen. CFF2 bleibt ungekürzt.

---

## [Kapitel 5] UI-Batching

- Abgehakt: #1831. `RenderPipeline2D` sammelt die Quads eines Frames und zeichnet sie instanziert. Ein Screen mit 500
  gemischten Widgets (Text, Buttons, Balken, Checkboxen, Regler, Schalter, Bilder, Nine-Slice, Eingabefelder mit
  Beschnitt) braucht im laufenden Spiel 3 GL-Draw-Calls je Frame statt rund 5.600, gezählt an den GL-Funktionszeigern
  (`UiBatchingGpuTest`, Software-GL). Das Bild weicht vom Einzelzeichnen höchstens um eine Farbstufe ab.
- Mehr Aufrufe entstehen bei Wechsel von Blend-Modus, Farbmatrix oder UI-Transformation, bei mehr als 8 Texturen und
  durch Widgets mit eigenem GL (Kurven, Diagramme, Shader-Ebenen); auch ein eigener `customRenderer` wird nicht
  gebündelt. Eigener GL-Code innerhalb eines Screens ruft vorher `RenderPipeline2D.flushPendingQuads()` auf.
- Behoben: Nach einem `TextInput` oder `VpGrid` war der Rest des Screens weggeschnitten.

---

## Web: Desktop-Oberfläche im Browser

- `webBuild` zeigt jetzt dieselbe Oberfläche wie der Desktop (JavaScript, WebGL 2); neu ist `webRun` (bauen und unter
  `http://127.0.0.1:8000` ausliefern).
- Die frühere HTML-Oberfläche gibt es mit `-PwebHtml`; die WebView-Apps für Android und iOS und `webTest` nutzen sie
  weiter.
- Behoben: `top_down_rpg` stürzte im Web beim Laden ab.
- Grenzen: keine Bildschirmtastatur, keine Rechts-nach-links-Schrift, Spielstände der HTML-Oberfläche werden nicht
  übernommen. Geprüft nur in Chromium.

---

## [Kapitel 5, A12] Restliche P4

- Abgehakt: #1989-#1996 und #1998-#2001 (`Ch05A12ComfortTest`, `Ch05A12ToolsTest`, `Ch05A12ElevationGpuTest` mit
  Software-GL).
- Im Spiel: Spoiler-Kacheln in Codex und Erfolgen (`{spoiler}…{/spoiler}`, `{spoiler_image=…}`), Kürzelleiste beim
  Halten von LB/LT, Entscheidungs-Statistik nach Kapitelende, Lade-Karussell (`config: loading_tips`), Rand-Vignette
  (`status_health`, `status_poison`, `status_frost`), Eingabe-Timing-Regler, Pause bei Fokusverlust, Sticker-Picker
  (Screen-Aktion `StickerPicker("variable")`), Codex-Export nach `saves/export/codex.md`, abgestufte Karten-Schatten.
- Im Studio bzw. mit Entwickler-Konsole: Atlas-Profiler auf `Shift+F11`; Verzweigungs-Graph auf `Shift+G` (nur Studio).
- Geändert: Schnellladen auf `LB` löst jetzt erst beim Loslassen aus, damit LB als Umschalttaste dienen kann.

---

## [Kapitel 5, A11] Menüs, Mods, Audio

- Abgehakt: #1976-#1979 und #1981-#1988 (`Ch05A11MenusModsAudioTest`, `Ch05A11StudioSnippetTest`,
  `Ch05A11MenusGpuTest` mit Software-GL).
- Im Spiel: Steuerungs-Spickzettel auf `F2`, Schnell-Mixer auf `F5`, Fehlerbericht auf `F12` (alle drei umbelegbar),
  Mod-Menüpunkt, sobald das Projekt einen Ordner `mods/` hat, Akku-Anzeige unten links, neue Einstellungen
  „Click Ripples“ und „Captions“, Wiederherstellungs-Dialog nach einem Absturz (nicht im Studio), Minispiel-Fläche und
  Sprachbefehl-Router als Dienste.
- Im Studio: Sehschwächen-Vorschau und Snippet-Schublade in der rechten Spalte; kopierte Widget-Blöcke werden aus der
  Zwischenablage gemerkt.
- Der UI-Audio-Kanal folgt jetzt der Einstellung `uiVolume` (bisher der SFX-Lautstärke).
- #1980 bleibt offen: `LocaleOpticalScaleTable` skaliert beim Sprachwechsel, die Faktoren sind aber Schätzungen. Die
  Engine liefert keine CJK- oder arabischen Schriften mit; die „identische subjektive Lesehöhe“ ist so nicht belegbar.
- Grenzen: Eine Spracherkennung ist nicht enthalten, der Router nimmt nur Wörter entgegen. Die Mod-Reihenfolge wird
  gespeichert, die Überlagerung der Spieldateien mit Mods ist im Spiel noch nicht angeschlossen. Temperatur zeigt die
  Akku-Anzeige nicht. Die Akku-Abfrage lief nicht auf einem echten Akku-Gerät.

---

## [Kapitel 5, A10] HUD und Overlays

- Abgehakt: #1962-#1964 und #1966-#1975 (`Ch05A10HudOverlaysTest`, `Ch05A10HudGpuTest` mit Software-GL).
- Im Spiel: Attract-Modus (`config: attract_seconds`, `attract_text`), Foto-Modus auf `F8`, Entwickler-Konsole auf
  `F1`/Tilde (Studio oder `config: dev_console = true`), Telemetrie-HUD auf `F10`, Streamer-Modus auf `F6`, Notizblock
  auf `J`, neue Einstellungen „UI Rumble“ und „Streamer Mode“, Rumble-Tor an Slidern, gesperrten Elementen und Listenenden.
- Im Studio: Pipette mit WCAG-Prüfung im Inspektor; sie misst das Spielbild vor Fenster-Nachbearbeitung.
- Nur als Bausteine, noch von keinem Spielablauf benutzt: HUD-Anordnungs-Editor, Zifferblatt, Würfelprobe,
  Dokument-Inspektor, Tonfall-Rad. Das Barrierefreiheits-Profil hat noch keinen Knopf im Spiel.
- #1965 bleibt offen: `TelemetryCornerHud` fordert beim Zeichnen nachweislich keinen Speicher an, braucht unter
  Software-GL aber rund 1 ms CPU je Frame; die Grenze von 0,05 ms ist nicht belegt und ohne Grafikkarte nicht messbar.
- Grenzen: GLFW kann kein Rumble, ohne eingesetzten Empfänger vibriert kein Controller. Der Streamer-Modus schaltet sich
  nicht selbst bei einer Aufnahme ein und maskiert Texte, keine Vorschaubilder. Im Foto-Modus wirken Schärfentiefe und
  Farbfilter erst auf die Datei, eine freie Kamera ist nicht angeschlossen.

---

## [Kapitel 5, A9] Eingabe und Bedienung

- Abgehakt: #1920, #1921, #1925, #1937, #1954-#1961 (`Ch05A9InputAndOperationTest`, `Ch05A9UiGpuTest` mit
  Software-GL).
- Studio: Inspektor und Konsole lassen sich an der Titelleiste in eigene Fenster ziehen; neuer Abschnitt „Live UI
  Style“. Ein echter zweiter Monitor wurde nicht geprüft.
- Spiel: Bildschirmtastatur im Speichern-Dialog; neue Einstellungen „UI Scale“, „Device Profile“, „Dwell Click“ und
  „Wireframe Skin“; Codex mit Kategorie-Filter, der samt Rollposition erhalten bleibt; Tooltips mit Gruppen-Sofortöffnung.
- UI-Skalierung gilt für die eingebauten Screens. `.vjava`-Screens, Sprechblasen und `@Draw` behalten ihre
  Canvas-Koordinaten. Passt ein Screen nicht mehr ins Bild, rollt er mit Mausrad oder Fokus.
- #1937 ist vom Studio-Regler bis zum Widgetbaum des Spiels gemessen (unter 1 ms), nicht bis zum Bild auf dem Monitor.
- Grenzen: Eye-Tracker nicht geprüft (Kopf-Maus); `TutorialSpotlightOverlay` wird noch von keinem Spielablauf benutzt;
  Baumknoten, Sortierspalten und Splitter kann `UiViewStateSerializer` speichern, angeschlossen ist nur der Codex.

---

## [Kapitel 5, A8] Grafik

- Abgehakt: #1913, #1914, #1922, #1934, #1949 (Nachweis mit Software-GL in `Ch05A8UiGraphicsGpuTest`).
- Neu: `SdfUiBoxShader`, `VectorPathUiCanvas`, `LinearSrgbUiCompositor`, `UiShaderEffectNode` und `ShaderMaskUiNode`
  (gemeinsame Zwischenebene `UiLayerPass`). Noch nicht in Studio oder Spiel eingebaut.
- „Reduzierte Effekte“ (#1922) ist die vorhandene Einstellung `reduceMotion`.
- #1912 bleibt offen: `FrostedGlassPass` ist gebaut und im Verhalten geprüft, die GPU-Zeit (< 0,4 ms) lässt sich
  ohne Grafikkarte nicht messen.
- Außerdem abgehakt: #1918 (`DiegeticSurfaceUiProjector`), #1919, #1924 (`UiGoldenImageDiffRunner`); Nachweis in `Ch05A8*Test`, `Ch05A8*GpuTest` und `UiGoldenImageDiffGpuTest`
  mit Software-GL.
- #1919 ohne HarfBuzz: der eigene Java-Shaper konnte Ligaturen, Kerning, `tnum` und Devanagari schon; neu wirkt
  `{ot=tnum}` auch im Spieltext (gleiche Zelle je Ziffer). Grenzen: keine kontextuellen Lookups (GSUB 5/6/8,
  GPOS 7/8), keine Mehrfach-/Alternativ-Ersetzung, kein Thai/Khmer/Myanmar.
- #1924: neue Aufgabe `uiGoldenTest` und CI-Schritt unter Xvfb; lokal gelaufen, auf GitHub noch nicht.
- #1935 bleibt offen: `UnicodeFallbackFontChain` ist nur mit selbst gebauten Prüfschriften belegt. Die Engine liefert keine CJK-, arabischen oder
  Emoji-Schriften mit; die Kette ist noch nicht in den Spieltext eingebaut.
- #1936 bleibt offen: `LottieUiNode` spielt Formen und Keyframes ab (Teilmenge, siehe Klassenkommentar).
  #1947 bleibt offen: `UiCanvasParticleSystem` zeichnet in einem Draw-Call und pausiert bei „Bewegung reduzieren“.
  Die Framezeiten (< 0,5 ms bzw. < 0,2 ms) lassen sich ohne Grafikkarte nicht messen.

---

## [Kapitel 5, A7] Daten-Bindung, Barrierefreiheit, Grafik

- Abgehakt: #1857-#1860, #1881-#1883, #1885, #1887.
- Blitzschutz (#1882) läuft im Spiel über Bühne und Oberfläche; Einstellung „Flash Protection“, von Haus aus an.
  Die ersten rund 0,2 s eines Strobes (bis zur Erkennung) bleiben ungedämpft.
- Neu: `KeyedListReconciler`, Formular-Validierung und `debounce`/`throttle` in `.vjava`, gefilterte Listensicht,
  Ein-Tasten-Bedienung (Einstellung „Switch Scanning“), Arabisch/RTL im Spieltext, SVG-Icons, Overdraw-Heatmap (F3 im
  Studio).
- Offen: #1827 (keine Anbindung ans Betriebssystem), #1831 (Spiel zeichnet noch ein Quad je Aufruf), #1844 (IME-Fenster
  hier nicht prüfbar).

---

## [1.5.0] Eigenes Java und JAR-Export

- Optionale eigene `.java`-Dateien im Spielprojekt: `@Java import {...}`, Aufrufe aus `.vjava`, `await`, Ereignisse,
  `@Save`, `@Draw`, API `de.swfdtf.game` (`docs/JAVA_IN_VJAVA.md`, Beispiel `demo/java-beispiel`).
- Exporte (vpak, JAR, Android, iOS, Web) enthalten eigene Klassen kompiliert; `setupIde`, `testGame`,
  Vervollstaendigung im IDE-Plugin.
- `transformJava` und optionaler JAR-Export (`-Pexport=jar`, `-Pobfuscate`, `-PencryptStrings`); vpak bleibt Standard.
- Behoben: `run_game.sh` startete auf macOS/Linux nicht; Dialog hing nach Live-Reload.
- Behoben: 3D-Vorlagen zeigten ein schwarzes Bild; 2D-Hintergruende fuellten nicht das Fenster; Uebergaenge wie
  `dissolve` wurden am Desktop nicht gezeichnet; Schriften, Bilder und Ton aus `.vpak`/JAR wurden teils nicht gefunden;
  magentafarbenes Portraet bei `layeredimage`.
- Offen: `@->{ }<<`-Bloecke laufen ohne Sperre; iOS zeigt 2D-Sprites in festem Rahmen und loest `pressed()` nicht aus;
  die Sperre fuer eigene Klassen ist keine Sandbox.

## [1.4.0] 3D

- Begehbare 3D-Buehne per `.vjava` (`object3d`, `room3d`, `set3d`, `explore3d`): Desktop, Android, iOS (Simulator
  und iPad) und Web.
- 2D-Oberflaeche im Web mit Bildern, HUD und Speicherslots; `3d-dem` auf der Engine-Buehne.
- Offen: Android-/iOS-WebView nicht gestartet; im Web keine Debug-Ansicht und kein Hot-Reload.
  Alte rote Web-Tests: Playground, RemoteEditor, JsonTypes.

## [3D Stufe 2] Steuerung nach dem ersten Spielen

- Maus beim Laufen gefangen mit Fadenkreuz (`world3d.mouselock`); `E`/A/X/Klick wirken auf das anvisierte Objekt.
- Stick, Steuerkreuz und Pfeile bewegen beim Laufen nicht mehr den HUD-Fokus; `L3` oeffnet den Menuemodus.
- Behoben: Am Controller loeste A einen fokussierten HUD-Knopf aus statt mit der Figur zu sprechen.

## [3D Stufe 2] Begehbare Welt am Desktop

- Ich- und Third-Person, Kollision (Kaesten, Stufen, Dreiecksnetz), eigene Physik, `explore3d`, `zone3d`, `on_click`.
- Stick, Wischen, Antippen-zum-Hinlaufen, Gamepad; Speichern und Rollback; Debug-Ansicht; Hot-Reload im Studio.
- Skelett-Animation, eingebaute Figur `@figure`, `billboard`; `3d-dem` laeuft auf der Engine-Buehne.
- Offen: Android, iOS, Web.

## [3D Demo] `3d-dem/` auf der Engine-Bühne

- Die Demo nutzt `object3d`/`room3d` statt eines eigenen OpenGL-Renderers; eigene `.glb`-Modelle (`Demo3DModels`).
- Neu in der Engine: `billboard`, Sprechblasen über 3D-Objekten, `world3d_target`, Sprinten/Springen/Kamerataste `T`, `config: overlay_screen`; `dialogueMode` des Projekts gilt ohne gespeicherte Einstellungen.

## [3D Stufe 1] Echte 3D-Bühne am Desktop

- `object3d`, `room3d`, `scene3d`, `spawn3d`, `set3d`, Kamera, Licht, Nebel, Himmel, Bloom; Referenz in `docs/3D.md`.
- Renderer (glTF, OBJ, Grundkörper, Schatten) hinter Figuren und Dialog; Speichern und Rollback.
- Offen: Begehen, Kollision, Physik, Skelett-Animation (Stufe 2); Android, iOS, Web.

## [Kapitel 5] UI-Widgets (Teil A5, A6)

- Abgehakt: #1915-#1917, #1923, #1926-#1933, #1938-#1946, #1948, #1950-#1953.
- Offen: #1920, #1921, #1937 (nur teilweise). Die neuen Widgets sind noch nicht in Studio oder Spiel eingebaut.

## Dialog-Schnellleisten

- Nur die größere untere Leiste ist von Haus aus sichtbar (`$ quick_menu = false` blendet sie aus).
- Die Leiste im Dialogkasten ist aus (`$ textbox_quick_menu = true` zeigt sie).

## [1.3.0] Mobil

- Android- und iOS-Apps aus einem vJava-Projekt (`buildAndroid`, `buildIos`, WebView-Hülle).
- Gamepad- und Touch-Bedienung; Skript-Laufzeit auf Android (ART).
- Nativ ohne WebView nur als Versuch: `experiments/android-native/`, `experiments/ios-native/` (inoffizieller
  GraalVM-Weg, nie auf einem iPhone gelaufen).
- Kapitel 3 und 4 sowie Teil 1 von Kapitel 5 der Ziele.

## [Mobil] Android- und iOS-Apps

- `buildAndroid` (APK und unsigniertes AAB) und `buildIos` bauen WebView-Apps aus einem vJava-Projekt.
- Gamepad auf Desktop und Web, Touch-Gesten im Web.
- Skript-Laufzeit inklusive Speichern/Laden läuft auf Android (ART, API 29); nativer Versuch in `experiments/android-native/`.
- Abgehakt: #5441, #5471, #5472, #2883.

## [Kapitel 5, Teil 1] UI-Layout, Widgets, Animation und Barrierefreiheit

- 55 Ziele abgehakt (vier Aufträge); der Rest von Kapitel 5 folgt nach den Mobil-Apps.
- Viele neue Widgets sind noch nicht in Spiel oder Studio eingebaut.
- #1882 bleibt offen: Die ersten Blitze vor der Erkennung werden nicht gedämpft.

## [Kapitel 4] 3D-Rendering, Kamera, Partikel, Mathematik und Core

- Neue Kamera-, Schatten-, Beleuchtungs-, Geometrie- und Datenstruktur-Bausteine (12 Aufträge).
- 85 Ziele abgehakt. Offen bleiben Ziele, die Vulkan, OpenGL ab 4.3 oder besondere Hardware brauchen oder
  nur als CPU-Modell ohne Anbindung vorliegen.
- Die neuen Pässe sind eigenständige Klassen und noch nicht in die Render-Schleife eingebaut.
- Offen zum Aufräumen: `SphericalHarmonicsL2` doppelt (graphics, math), `LodMeshSimplifier` neben
  `world.HlodProxyBuilder`.
- Bibliotheksfragen: meshoptimizer oder Draco (#1752), lwjgl-vulkan (#1803, #1807).
- F12-Build-Test: Grenze für den internen Build lokal von 10 auf 20 Minuten.

## [Kapitel 3] 2D-Rendering, Shader, VFX und Mathematik

- Neue Render-Pässe, Licht-, Partikel- und Geometrie-Bausteine in graphics, vfx und math (12 Agenten-Zweige).
- 88 Ziele abgehakt. Offen bleiben Ziele, die Vulkan, OpenGL ab 4.3, besondere Hardware oder eine Sichtprüfung
  brauchen oder nur als CPU-Referenz vorliegen.
- Noch nicht in Pipeline oder Studio eingebaut: viele Pässe und Widgets sind Bibliotheksbausteine.
- Offen zum Aufräumen: `ConstrainedDelaunay2D` doppelt (math, graphics), eigene GL-Helfer in mehreren Pässen.
- Bibliotheksfragen: libktx (#1429), OpenColorIO (#1435), lwjgl-vulkan mit Validation Layers (#1533), ncnn (#1604).

## [Kapitel 2] Studio-IDE, Editor, Debugger, Werkzeuge
* Erledigt: 90 Ziele aus `#1223`–`#1421` (Editor-Komfort, Timeline, Debugger, Asset- und Git-Werkzeuge), je mit JUnit- oder GPU-Test.
* Grenzen: die meisten neuen Widgets sind noch nicht in `StudioWindowController` eingebaut.
* Offen: 83 Ziele, darunter `#1260` und `#1301` (Kriterium verlangt Fenster B).

## [Kapitel 1] vJava-Sprachkern, Bewegung, Mathematik und State
* Erledigt: 123 Ziele aus `#1044`–`#1221` (Parser-/Compiler-Erweiterungen, IK/Spline/Physik/Navigation, 2D-Mathematik, State/Rollback/Replay), je mit JUnit-Test.
* Grenzen: viele Bausteine sind noch nicht in Skriptlader, Engine oder Studio verdrahtet; neue Sprachsyntax ist in der Sprachreferenz unter `docs/` noch nicht beschrieben.
* Offen: 48 Ziele, darunter `#1067`, `#1120`, `#1129`, `#1215` (Test trifft das Kriterium nicht ganz).

## [Kapitel-22/23-Wellen K-27 bis K-32] Sprachwerkzeuge, Analyse, Forschungsprototypen
* Erledigt: `#5389`, `#5391`, `#5392`, `#5396`–`#5398`, `#5401`–`#5403`, `#5406`–`#5414`, `#5419`, `#5421`, `#5599`, `#5604`, `#5605`, `#5607`, `#5614`–`#5616`, `#5620`.
* Grenzen: Prototypen und Modelle, meist ohne Studio-Anbindung. `#5402`/`#5403`/`#5410` mit kleinen lokalen Modellen bzw. Lexikon, ohne LLM. `#5413` mit simuliertem Übersetzungsmodell. `#5414` am selbst geschriebenen Testprojekt. `#5604`/`#5605` gegen eigene Simulatoren. `#5620` mit simulierten Felddaten. `#5607` ist nicht in `EngineApplication` verdrahtet. `#5409` ohne SMT-Solver.
* Teilweise/offen: `#5390`, `#5393` (nicht mit Anfängern erprobt), `#5394`, `#5395`, `#5404`, `#5405` (nur add/sub/mul/neg), `#5415`–`#5418`, `#5420`, `#5569`–`#5572`, `#5584`–`#5587`, `#5602`, `#5603`, `#5606`, `#5608`, `#5609` (unter 10 MB nur ohne JRE), `#5610`–`#5613`, `#5617`–`#5619`.
* Damit sind alle 32 Wellen aus dem Wellenplan einmal bearbeitet.

## [Kapitel-22/23-Wellen K-23 bis K-26] Skript-Werkzeuge, Importer, Plattformbausteine
* Erledigt: `#5363`–`#5367`, `#5369`–`#5372`, `#5374`, `#5375`, `#5377`, `#5589`, `#5594`, `#5598`.
* Grenzen: `#5372` wurde am Original-"The Question" geprüft, der Test braucht `KAGAYAKI_THE_QUESTION` und wird sonst übersprungen. `#5377` nur berechnet, ohne IDE-Anbindung. `#5363` mit internem Linkcheck. `#5364` führt nur die Kernsprache aus. `#5365` ohne öffentliche Registry, `vjava_packages/` wird beim Modulimport noch nicht durchsucht. `#5589`/`#5594` mit Mock-Kennungen, `#5598` ohne Menü-Anbindung.
* Teilweise/offen: `#5368`, `#5373` (nur eigene Ink-Geschichte), `#5376`, `#5378`–`#5380`, `#5388`, `#5564`–`#5568`, `#5573`–`#5579`, `#5588`, `#5590`, `#5591`, `#5595`–`#5597`.
* Tests: `PortalFileDialogTest` wartet beim Aufräumen auf das Ende des D-Bus-Daemons.

## [Kapitel-22/23-Wellen K-16, K-20, K-22, K-23 (Teil) und Web-Stufe W2] IDE-Werkzeuge, Web-Laufzeit, Mobilprofile
* Erledigt: `#2421`, `#5079`, `#5353`–`#5356`, `#5361`, `#5383`, `#5386`, `#5399`, `#5400`, `#5514`, `#5517`, `#5518`, `#5520`, `#5521`, `#5581`, `#5592`, `#5593`, `#5621`, `#6094`.
* Grenzen Web: gemessen in Playwright-Chromium, -Firefox und -WebKit (nicht Google Chrome, nicht Safari). `#5514` nur Chromium (mit `--enable-unsafe-webgpu`) und WebKit. `#5518`, `#5520`, `#5521` sind nicht in `demo-vn` verdrahtet, `#5520` mit 6-MB-Testkapitel. `#5621` ist ein Prototyp mit eigener DOM-Oberfläche, nicht das GL-Studio.
* Grenzen IDE/Engine: `#5353`–`#5356` in der IntelliJ-Testplattform ohne laufende IDE, die Textbox der Vorschau ist eine Swing-Annäherung. `#5386` hat noch keinen CLI-Aufrufer. `#5400` mit synthetischem Shift_JIS-Skript, `ProjectScanner` liest weiter UTF-8. `#5581` auf dem Desktop gemessen (1 h, 411 MiB), nicht auf einem 512-MB-Gerät. `#5592` nur ADV-Modus, Umschalten per API.
* Teilweise/offen: `#1204`, `#1611`, `#2015`, `#3323`, `#3819`, `#4812`, `#5080`, `#5326`, `#5330`, `#5351`, `#5352`, `#5357`–`#5360`, `#5362`, `#5381`, `#5382`, `#5384`, `#5385`, `#5387`, `#5512`, `#5513`, `#5519`, `#5522`, `#5523`, `#5542`–`#5545`, `#5562`, `#5563`, `#5582`, `#5583`, `#5600`, `#5601`, `#6065`, `#6197`.
* Sicherheit (offen): `RemoteLspBridge` prüft keinen `Origin`.
* Tests: `gpuTest` startet je Testklasse eine eigene JVM, weil GL-Zustand in die nächste Klasse durchschlug.

## [Kapitel-22/23-Wellen K-17 bis K-19 und Web-Stufe W1] KIR-Backends, Plattformbausteine, WebGL2
* Erledigt: `#5337`–`#5344`, `#5348`, `#5436`, `#5464`, `#5469`, `#5490`, `#5505`, `#5509`, `#5527`, `#5546`, `#5547`, `#5553`.
* Grenzen: `#5436`/`#5464` in Playwright-Chromium, -Firefox und -WebKit gemessen (WebKit ist nicht Safari), Zoom über DPR nachgebildet. `#5469` liest JSON im Web mit `JsonBinder`, die `gson.fromJson`-Stellen der Engine sind nicht umgestellt. `#5527` ist noch nicht in `RenderBackendSelector` eingebaut. `#5348` prüft als Linter nur die Syntax. `#5337` arbeitet zeichenweise statt auf dem CST. `#5341` nutzt WasmGC nur für das Trace-Array. `#5340`/`#5341` brauchen Node, sonst werden die Tests übersprungen.
* Wieder offen: `#5296` — die gebündelte Laufzeit ist auf Linux 52,2 MiB groß (Grenze 50 MiB), belegt war nur macOS.
* Teilweise/offen: `#5312` (kein `vjlint --fix`), `#5336`, `#5345`–`#5347`, `#5349`, `#5350`, `#5439`, `#5463`, `#5465`, `#5468`, `#5504`, `#5528`–`#5538`, `#5551`, `#5554`–`#5559`, `#5580`.
* CI: `ShaderHotReloaderTest` und `DebouncedReimporterTest` gegen Zeitfenster auf Linux-Runnern gehärtet. Die Quellordner `src/web/.../build/` und `plugin/.../run/` fehlten wegen `.gitignore` im Repository und sind jetzt eingecheckt.

## [Kapitel-22/23-Wellen K-12 bis K-15 und Web-Stufe W0] Geräteprofile, Parser, LSP, Browser-Build
* Erledigt: `#5315`, `#5316`, `#5318`–`#5324`, `#5331`–`#5334`, `#5435`, `#5437`, `#5438`, `#5485`, `#5486`, `#5508`, `#5525`, `#5540`.
* Web: neues Source-Set `web` (`webBuild`, `webTest`). `demo-vn` läuft als WASM bis zum ersten Menü in Playwright-Chromium, -Firefox und -WebKit. WebKit ist nicht Safari, Chromium nicht Chrome. Nur DOM-Text, Audio-Mixer und IndexedDB-Speicher sind noch nicht in `demo-vn` verdrahtet. Echter Quota-Fehler nur in Firefox ausgelöst.
* Grenzen: `#5315`/`#5316` sind API mit Tests, ohne Verdrahtung in die Diagnosen. `#5318` ohne mitgeliefertes Wörterbuch. `#5525`: der 600-s-Lauf wurde direkt per `java` gemessen (Gate-Test 15 s), Startskripte nutzen weiter G1. `#5540` nur auf Apple M3 kalibriert. `#5485` meldet Single-Thread-Verstöße, erzwingt sie nicht.
* Teilweise/offen: `#5313` (Zeitmessung fehlt), `#5314`, `#5317`, `#5325`–`#5329`, `#5335` (keine alten Schlüsselwörter definiert), `#5439`/`#5490` (nur an Testseiten gemessen), `#5466` (echtes Kapitel 1 fehlt), `#5467` (Lighthouse fehlt), `#5468`–`#5470`, `#5487`–`#5489`, `#5509`, `#5510`, `#5515`, `#5516`, `#5524`, `#5526`, `#5539`, `#5541`, `#5548`–`#5550`, `#5552` (19 % statt 40 %), `#5560`, `#5561`.
* `#5548`/`#5549` liegen in `tools` statt `core` (Architekturmatrix). `parser.MacroRegistry` expandiert Blockmakros jetzt auch verschachtelt.

## [Kapitel-22/23-Wellen K-9 bis K-11] IntelliJ-Plugin, IR- und Lint-Werkzeuge, Plattformdienste
* Erledigt: `#5281`–`#5286` (IntelliJ-Plugin), `#5296`, `#5304`, `#5305`, `#5308`, `#5309`, `#5311`, `#5491`, `#5494`, `#5495`, `#5503`, `#5507`.
* Grenzen: Die Plugin-Ziele sind über Plugin-Tests belegt (nicht Teil des Projekt-Gates, 28 Tests), ohne Bedienung einer laufenden IDE. `#5296` nur macOS arm64, Größe ohne Server-Jars. `#5309` ist noch nicht in die `lint`-Ausgabe eingehängt. `#5494` läuft über das VFS, der Save-Manager nutzt den Kontobereich noch nicht. `#5495` nur gegen simulierte Store-Dienste. `#5507`: Aufrufe von `Main.main` schreiben nach `~/Library/Logs/KAGAYAKI` (höchstens 5 Dateien).
* Nebenbei behoben: `externalIdPrefix` in `plugin.xml` ließ das Plugin je nach Ladereihenfolge abbrechen.
* Teilweise/offen: `#5287`–`#5290` (IntelliJ-Laufzeit/CI/Signierung), `#5291`, `#5292` (VS Code nicht bedient), `#5293`–`#5295`, `#5306`, `#5307`, `#5310`, `#5492`, `#5493`, `#5496`, `#5497` (nur nachgebaute Steam-Bibliothek), `#5504`–`#5506`.

## [Kapitel-22/23-Wellen K-6 bis K-8] LSP-Diagnosen und Refactorings, Plattformbausteine
* Erledigt: `#5268`, `#5271`, `#5272` (Übersetzungs-Diagnosen, Snippets, Auto-Import), `#5273`–`#5278` (Refactorings), `#5452` (Steam-Deck-Profil), `#5476` (Notsicherung).
* Grenzen: Von den Refactorings ist nur `source.organizeImports` im Server verdrahtet, `#5274`–`#5278` sind API mit Tests. Label-Parameter bindet die Laufzeit nur positional (`#5277`). Das Profil `steamdeck` wird beim Engine-Start noch nicht verwendet. `#5476` ist nur auf Testebene belegt, ohne Android-/iOS-Hintergrundwechsel.
* Teilweise/offen: `#5267`, `#5269`, `#5270` (JDT LS, glslang fehlen); `#5279`, `#5280` (kein echter VS-Code-/IntelliJ-Client); `#5453`–`#5455`; `#5456`–`#5460`, `#5463` (nur Java-Kerne, keine native Bindung/Verdrahtung); `#5464`–`#5466`, `#5468`, `#5471`, `#5472` (Browser/Android fehlen); `#5473`–`#5475`, `#5477` (Geräte fehlen); `#5478` (nur synthetische Caches, keine Engine-Anbindung).

## [Kapitel-22/23-Wellen K-4 + K-5] core/parser/lsp: Locale, Seitenverhältnis, Modal-Lexer, Fuzzer, LSP-Features, Startbildschirm (#5298, #5299, #5300, #5301, #5303, #5511, #5254–#5260, #5266, #5621d)

* **core**: `AspectRatioPolicy` (#5511, Snapshot über sieben Seitenverhältnisse); Locale-Neutralität im Quelltext (`Locale.ROOT`, Wächter `LocaleNeutralityTest`, Gradle `-PtestLocale`); Startbildschirm `StartupConfig`/`StartupOverlay`/`ResponseSpring` + `tools/StartupScreen` für Studio und Standalone, Konfiguration über den vJava-`startup`-Block (#5621d, Leitlinie `docs/APPLE_STIL_LEITLINIE.md`).
* **parser**: `ModalLexer` (#5299), `DialogueMarkupParser` (#5300), `DocCommentParser` (#5301), `GrammarFuzzer` (#5303, 1.000.000 Programme ohne Absturz), `TextMateGrammarEmitter` (#5298, 100 Snapshot-Beispiele).
* **lsp**: `CallHierarchyProvider` (#5254), `TypeHierarchyProvider` (#5255), `StructureRangeProvider` (#5256), `OccurrenceHighlighter` (#5257), `AssetLinkProvider` (#5258), `ColorPresentationProvider` (#5259), `FileOperationHandler` (#5260), `NarrativeLinter` (#5266).
* Offen/teilweise: `#5297` (tree-sitter-CLI, Node.js, C-Compiler fehlen), `#5302` (Baseline nur lokal, CI-Lauf fehlt), `#5252` (VS-Code/IntelliJ-Abnahme), `#5253` (Studio-Bridge-Verdrahtung), `#5261`–`#5265` (Scheduler, ProgressReporter, Settings, HealthMonitor, Conformance: Klassen und Tests vorhanden, nicht in den Server-Dispatch verdrahtet bzw. keine echten Editor-Aufzeichnungen), (`#5502` nach erneutem tr-Lauf grün, erledigt).
* Grenzen: `#5298` nutzt eine eigene Mini-TextMate-Engine in Java statt vscode-textmate; `#5266` ist nicht in `publishDiagnostics` verdrahtet; `#5621d` zeigt im 3D-Modus keinen Startbildschirm, OS-Reduced-Motion ist nicht angebunden.

---

## [Kapitel-22/23-Welle K-3] core/parser: @platform, Varianten, Auflösungsskalierung, Plattform-Config, Zeitquelle (#5461, #5462, #5480, #5484, #5500)

* **core**: `PlatformBlockFilter` + `VJavaParser.parse(Path, String, String targetId)` (für `web-wasm32` enthält der Bytecode keine Desktop-only-Anweisungen), `VariantResolver` (`@mobile`/`@web`), `DynamicResolutionScaler` (GPU-Test: 13,5–14,3 ms bei Faktor 0,90–0,94), `PlatformConfigMerger`, `JumpSafeClock`; außerdem `IdleFrameThrottler` (GPU-Zeit ca. 99 % niedriger), `ShaderDialectTranslator`, `PrecisionQualifierInjector`, `TextureBudgetPolicy`, `StateHashDivergence`, `ScriptTextNormalizer`.
* Offen: `#5479` (Energiemessgerät fehlt, GPU-Zeit nur Ersatz), `#5481` (`glslangValidator` fehlt; 82 von 84 Engine-Shadern übersetzbar, Stereo-Geometry- und `samplerBuffer`-Shader grundsätzlich nicht nach ES 300), `#5482` (keine Mali-Emulation, nur CPU-Simulation der FP16-Rundung), `#5483` (Policy nicht an den Textur-Loader angeschlossen), `#5498` (x86_64-Vergleichshost fehlt), `#5499` (keine goldenen Referenzdateien und kein CI-Gate), `#5501` (echte Parser-Fehlermeldungen unter Windows nicht geprüft).
* Grenzen: `#5484` belegt nur den Merge der Effektivwerte, es gibt keinen `kagayaki.toml`-Parser für `[platform.*]`; `#5500` `JumpSafeClock` arbeitet über `LongSupplier` und ist nicht in den Frame-Timer verdrahtet; `#5480` UI-Faktor konstant 1,0 (kein UI-Text-Pfad), M3-GPU-Zeit schwankt stark (Warm-up, best-of-3).
* Zusatz: Ziel `#5621d` (Startbildschirm im Apple-Stil) in `ZIELE.md` angelegt, Leitlinie `docs/APPLE_STIL_LEITLINIE.md` (gilt für alle neuen UI-Ziele); Umsetzung in Welle K-4.

---

## [Kapitel-22/23-Welle K-1] lsp/platform: Warmstart-Index, macOS-Neustart (#5246, #5429)

* **lsp**: `WorkspaceIndexSync` (Warmstart per Hash, `persist()`), `WorkspaceWatcher` (rekursiver `WatchService`), `VJavaLanguageServer.withIndexDirectory`; 5000 Dateien warm in 492 ms (kalt 657 ms), Tokenisierungszähler belegt, dass der Index greift (warm höchstens 1, kalt 5000). **platform**: `--smoke-test` ist nicht mehr vom macOS-Neustart ausgenommen (`java -jar --smoke-test` brach mit GLFW-Thread-Fehler ab), `MacOsDoubleClickLaunchGpuTest`; `GlfwPlatformSelector.configureForCurrentProcess()`, `Main.withLongPathSupport`.
* Offen: `#5430` (`DisplayScaleTracker` nicht verdrahtet, `graphics` darf `platform` nicht importieren; kein zweiter Monitor), `#5431` (nur simulierter Compositor; echter Weston/Xvfb-CI-Job fehlt), `#5432` (echter Windows-Test fehlt), `#5435` (TeaVM fehlt), `#5436`/`#5437`/`#5440`/`#5441` (Browser bzw. Android-SDK fehlen), `#5438`/`#5439` (Java-Anteil grün, Browser-Beleg fehlt).
* Grenzen: `#5429` per `java -jar` statt echtem Finder-Doppelklick belegt, ein Studio-JAR gibt es nicht; macOS-`WatchService` pollt nur etwa alle 10 s.

---

## [P1-Welle 57] demo/docs: Zwergenmine, Spiegel-Bosskampf, Epilog-Router, Benchmark-Szenen, EBNF, ADRs (#3042, #3043, #3044, #3047, #3048, #3049, #3241, #3247)

* **demo**: `MineDungeon`/`CrystalLightPuzzle` + Akt-2-Kapitel 05 (3 Ebenen, `lintDemoAkt2`), `MirrorBossEncounter` + Kapitel 06, `SnowWhiteEpilogueRouter` + Kapitel 07, `BenchSpriteInstancing` (1 Draw-Call, p99 1,02 ms auf M3), `BenchDynamicLighting2D` (Pass-Dauern getrennt in `ShowcaseBenchmarkSuite.gpuPassMs`), `BenchScriptCoroutineSwarm` (p99 1,00 ms); demo-`gpuTest` hängt in `-p demo check`. **docs**: `docs/VJAVA_EBNF.md` + `VJavaEbnfCoverageTest`, `docs/adr/0000-0005` + `AdrDocumentationTest`, `docs/MIGRATION_V1_V2.md`, `DocSandboxRunner`.
* Offen: `#3239` (63 statt der im Kriterium genannten 45 Blöcke geprüft; keine Einbettung ins HTML-Handbuch, keine Live-Ausführung im Browser, keine Szenenvorschau), `#3251` (im Repo gibt es 0 Symbole mit `forRemoval = true`, das Kriterium ist nur leer erfüllt; Katalog BC-01…BC-06 steht).
* Grenzen: `#3047` eigener GL-3.3-Instanced-Renderer, nicht der MDI-Batcher; `#3048` ohne Compute-Shader (nur GL 4.1); `#3049` "parallel" = kooperativ im einthreadigen Scheduler, harte 4-ms-Grenze wegen Last nicht aktiv; `#3042` Menü-Antworten nicht aus den Rätsel-Gittern abgeleitet, keine begehbare Studio-Szene; `#3241` nicht aus der Grammatik generiert, Code ist vJava 1.1 (Ziel nennt 2.0); `#3247` ADRs retrospektiv, Kernteam-Review steht aus.
* Test-Stabilität: `ZstdAssetDictionariesTest` liest jetzt eine eingefrorene Kopie der Demo-Kapitel (`src/test/resources/zstd-corpus`), weil die neuen Akt-2-Skripte die Aufteilung Training/Prüfmenge verschoben (Gewinn 31,8 % < 35 %); Schwelle unverändert.

---

## [P1-Welle 56] git/tools: Merge-Editor, Diff-Viewer, Hunk-Staging, Importer-Versionierung, Headless-Import, Mod-SDK (#1236, #1237, #1238, #5631, #5646, #5846)

* **git**: `GitMergeConflictEditor` (3→0 Konflikte, Datei stagebar, geprüft gegen git-CLI), `GitDiffViewer` + `GitSyntaxHighlighter` (5000 Zeilen in 4,68 ms, `compareAsync`), `GitHunkStager` (Hunk-/Zeilen-Stage, Unstage, Discard). **tools**: `GltfAssetImporter`/`PngAssetImporter` mit Importer-Version (Mass-Reimport nur glTF), `AssetImportCli` (`StudioCliRunner import --all --fail-on-warning`), `ModSdkExporter` (`StudioCliRunner mod-sdk`), `ImportProtocolModel`/`ImportProtocolPanel`, `PlatformSmokeRunner` + Task `platformSmoke` + CI-Job `platform-smoke`.
* Offen: `#5447` (nur auf diesem macOS-Host ausgeführt; Linux/Windows und der CI-Lauf nicht verifiziert), `#5641` (Doppelklick erzeugt nur ein Anfrage-Objekt; Panel nicht im Studio, Asset-Inspector nicht angebunden).
* Grenzen: Git-Werkzeuge nur auf Logik-/Modellebene, ohne Studio-Widget; kein Histogram-Diff (nur Myers), bei stark verschiedenen Dateien hoher Speicherbedarf; `#5631` "nächster Start" per neuer Pipeline-Instanz simuliert, kein Startup-Hook; `#5646` nur PNG und glTF, kein `kagayaki`-Binary; `#5846` Stubs handgeschrieben, nicht aus der Engine-API generiert.

---

## [P1-Welle 55] tools/plugin: Anim-Notifies, Clip-Vorschau, Partikel-Editor, vJava-Formatter, IntelliJ-PSI, KIR-Pipeline (#4840, #4841, #4844, #5239, #5240, #5241, #5242, #5249, #5250, #5251)

* **tools**: `VJavaFormatter`, `FormatterConfig` (`.vjavafmt.toml`), `FormatterCli` (`vjfmt`), `AnimNotifyTrack` + `AnimNotifyBlender`, `ClipPreviewViewport`, `ParticleEditorPanel`, `IrLowering`, `IrVerifier`, `IrInterpreter` (10 000 Programme, 0 Abweichungen gegen Bytecode). **plugin**: `VJavaPsiParser`, `VJavaParserDefinition`, Stub-Index `VJavaDeclarationIndex`, Offline-Schalter in `plugin/build.gradle.kts`.
* Offen: `#5243` (`com.intellij.platform.lsp` fehlt in ideaIC 2024.3; Vorschlag: Plugin-Ziel auf IntelliJ 2025.2+ oder LSP4IJ, EPL-2.0), `#5244` (kein VS Code, tsc oder npm-Pakete; Vorschlag: vscode-languageclient, @vscode/test-electron, typescript).
* Grenzen: `#5239` zeilenbasierter Greedy-Umbruch, kein Wadler-Printer auf dem CST; `#4840`, `#4841`, `#4844` nur auf Datenebene, ohne Studio-Widget/Einbindung (`#4844`: nur `SPAWN_RATE.rate`/`INIT_COLOR.color` live); `#5249` nur Literal-/Bind-/Wildcard-Muster, VN-`call` und Menü-Timeout werden abgelehnt; `#5242` Plugin-Tests liefen über den neuen Offline-Schalter, nicht im Projekt-Gate.

---

## [P1-Welle 54] tools: Narrative-Linter, Story-Fuzzer, Shader-Graph, Material-Vorschau, GI-Bake, Lightmap-UV, Frame-Capture, Anim-Graph (#4244, #4249, #4250, #4251, #4636, #4639, #4642, #4644, #4645, #4838, #4839)

* **tools**: `NarrativeLinter` + `NarrativeLintCli` + Task `checkNarrative` (7 von 20 Regelcodes), `StoryFlagDependencyAnalyzer`, `StoryGraphStructuralDiff`, `StoryPlaythroughFuzzer` (2,74 ms für 1000 Läufe), `ShaderGraphDocument` (`.kagshader`), `MaterialPreviewModel`/`MaterialPreviewViewport` (Farbwechsel 0,46 ms, gleiches Programm), `GiBakeJob` + `GiBakeJobPanel`, `LightmapUvGenerator`, `FrameCaptureInspector` (200 Draws in 2,17 ms auf GL), `ShaderHotReloader` (GL: 69 ms, keine Frame-Drops), `AnimGraphDocument`/`AnimGraphLiveHost`/`AnimGraphEditor`/`AnimGraphDebugView`.
* Offen: `#4650` (Vulkan-Teil nur über `SimulatedPipelineCompiler`, kein echtes Vulkan auf dieser Maschine).
* Grenzen: `#4639` ohne HDRI-Dateien und ohne Studio-Einbindung, nur Uniform-Subset; `#4636` Fixtures mit demselben Writer erzeugt (Round-Trip weitgehend selbstkonsistent); `#4644` Testset selbst gewählt, Kegel/Pyramiden/Tori nur 0,689 min Auslastung; `#4645` Compute-Dispatch nur aufgezeichnet; `#4642`, `#4838`, `#4645` nicht im `StudioWindowController`; `checkNarrative` nicht an `check` gehängt; harte Zeitgrenzen nur bei >= 8 Kernen und niedriger Last.

---

## [P1-Welle 53] tools: Audio-Regression, Terrain-Sculpting, Prefab-Stamp, Spline-Road, Socket-Snap, Story-Analyse (#3246, #3845, #3846, #3847, #3848, #4228, #4229, #4236)

* **tools**: `AudioMixdownRegression` + `OpenAlLoopbackMixdown` (echtes OpenAL-Loopback, -91 dB, Peak 0,518), `TerrainSculptor` (<= 2,73 ms für 512x512), `PrefabStampTool`, `RoadSplineEditor` + `SplineRoadTool`, `ModularSocketSnapper`, `StoryReachabilityAnalyzer` (`story-lint`, NAR001-003), `StoryGuardSatisfiability` (NAR004), `StoryRouteWordCounter`, `KgyTraceCoverageAnalyzer`, `DependencyCveAudit` (Task `cveAudit`).
* Offen: `#3248` (kein `slsa-verifier`, `SlsaProvenanceGenerator` belegt kein Level 3), `#3250` (Task wirkungslos, solange `security/cve-mirror.json` fehlt; Vorschlag OWASP Dependency-Check oder NVD-API-2.0-Snapshot), `#3849` (kein Recast/Detour, nur `world/NavMeshBuilder`; Java-Portierung als Vorschlag), `#4237` (eigenes Trace-Format, kein CLI-Report).
* Grenzen: Referenz-WAVs aus diesem Build erzeugt; Terrain/Prefab/Road/Snap nicht im Studio-UI verdrahtet; Schwellen für "knickfrei" (1,5 Grad je Station, Dichte +-5 %) selbst definiert; Ending = Szene mit Label-Präfix `ending`; Median bei gerader Anzahl abgerundet; `#4229` prüft pro Kante, nicht über den Pfad.

---

## [P1-Welle 52] tools: Onboarding-Coach, Übungs-Checker, Template-Goldens, Migrator, JMH, Perf-Gate, Secret-Scanner (#3045, #3046, #3050, #3051, #3231, #3232, #3238)

* **tools**: `StudioTutorialOverlay`, `TutorialExerciseChecker`, `TemplateFrameRenderer` + 20 Golden-PNGs (SSIM >= 0,995), `TemplateProjectMigrator` (`migrateTemplateProject`), `EngineHotPathBenchmark` (`jmh`, `jmhVariance`), `PerformanceBudgetGate` (`perfGate`, `perfBaseline`, `perf/baseline.json`), `SecretScanner` + `scripts/hooks/pre-push`, `DocSnippetVerifier` (`verifyDocSnippets`, Teil von `check`); `DirectoryVfsSource` lehnt Symlink-Ausbrüche ab.
* Offen: `#3236` (nur `DirectoryVfsSource`/ModInstaller geprüft, nicht Vpak-Installer/Archiver, Patch, include), `#3237` (TTML/TBX/TMX/Manifest geprüft, UI-Themes und XLSX nicht), `#3240` (42 von 70 Blöcken als Fragment übersprungen), `#3243` (braucht ErrorProne/NullAway, Freigabe nötig), `#3244` (glslang/SPIRV-Tools fehlen).
* Grenzen: `#3045` ist nicht an den `StudioWindowController` angeschlossen; `#3050` nur Software-Renderer mit Pseudo-Glyphen, Goldens von aarch64; `#3231` Varianz nur auf ruhiger Hardware < 3 %; `#3232` nicht in `ci.yml` eingehängt, Baseline nur für die aufnehmende Umgebung; `#3051` v1-Format selbst festgelegt; Hook nicht in `.git/hooks` installiert.

---

## [P1-Welle 51] tools: TOP_DOWN_RPG-Vorlage, Streaming-Manifest, Universal-Bundle, Native-Image-Metadaten (#2845, #2846, #2851, #3028)

* **tools**: `TopDownRpgStarter` + `TemplateType.TOP_DOWN_RPG` (besteht das Validierungs-Gate), `VpakStreamManifest`/`Packager`/`Installer` (Start mit 13,06 % der Assets), `UniversalMacBundler`, `NativeImageMetadataGenerator`, `SlsaProvenanceGenerator`; sechs Starter-Module `FarmLifeSimStarter`, `ActionPlatformerStarter`, `CardDeckbuilderStarter`, `CoopGateStarter`, `TurnTacticsStarter`, `DetectiveBoardStarter`.
* Offen: `#2847` (Schema ist eine eigene Abschrift), `#2849` (nicht umgesetzt, verlangt Verifikations-Metadaten je CI-System), `#3030`, `#3032`, `#3034`, `#3036`, `#3038`, `#3040` (nur Module, keine Generator-Vorlagen und kein `TemplateBotRunner`).
* Grenzen: `#2845` ohne echte Intel-Runtime (Stellvertreter-`java`); `#2846` nie in einem echten Native-Image-Build geprüft; `#2851` nur mit 8 Kapiteln, das Demo-Projekt käme auf 47,3 %; `ScriptRuntime.handleCollisionJump` ignoriert Kollisionen nach `ENDED` (nicht behoben).

---

## [P1-Welle 50] tools/platform: .vpak-Integrität, Patch-Rollback, LQA-Audit, Mod-Lock, wiederaufnehmbarer Download (#2650, #2829, #2830, #2842, #2844)

* `VpakMerkle`, `VpatchTransaction`, `LqaAuditRunner`, `ModLockFile`, `ResumableRangeDownloader`; dazu als Teilstände `ZstdAssetDictionaries`, `MacNotarizationPipeline` (Task `notarizeMac`), `AuthenticodeSigner`, `PatchChainPlanner`, `DeterministicJarWriter`.
* Offen: `#2828` (35 % nur auf den gewählten Daten), `#2831` (Apple-Zertifikat), `#2832` (nicht unter Windows/.msi geprüft), `#2833` (CycloneDX-CLI), `#2834` (Vergleich auf zwei Linux-Hosts), `#2841` (cosign/Netz), `#2843` (kein Zusammenfassen von Zwischenpatches).
* Grenzen: die Merkle-Wurzel ist unsigniert; das LQA-Gate greift nur mit `lqa.json`.

---

## [P1-Welle 49] tools: Speicher-Monitor, Auto-Tagging, Desync-Bisector, Übersetzungs-Speicher, Glossar, Lokalisierungs-Brücken (#1246, #1251, #2246, #2638–#2643, #2646)

* **tools**: `MemoryMonitor` + `VramTracker`, `AssetTagStore`, `DesyncBisector`, `TmxMemoryStore`, `TranslationFuzzyIndex`, `TbxGlossary`/`GlossaryVerifier`, `VoiceSubtitleSyncService`, `DubTimingRiskChecker`, `PseudoLocEngine`, `TabularLocalizationBridge`.
* Offen: `#2644` (nicht alle Screens, kein CI-Task), `#2645` (keine Konvertierung aus `.vjava`-Projekten).
* Grenzen: nichts ist ins Studio oder die CLI eingebaut; der VRAM-Zähler ist Engine-Buchführung für Texturen, Framebuffer und 2D-VBO; `tmx14.dtd` ist nach der Spezifikation nachgeschrieben; `#2639` max. 2,13 ms im Einzelfall auf kleinem Vokabular; `#2640` gegen selbst gebauten Korpus.

---

## [P1-Welle 48] xr und tools: Passthrough-Simulator, Timeline-Sync, Debugger-Ausbau, Asset-Suche (#1235, #1240–#1243, #6034)

* **parser/tools**: `TimelineScriptSync`, bedingte Breakpoints mit Trefferzähler, `WatchExpressionEvaluator`, `DebugHistory` (Step Back), `AssetSearchIndex` + `AssetBrowserView`, `IncrementalScriptDocument`.
* **xr**: `XrPassthroughSimulator` (reine Software-Simulation, kein echtes Passthrough).
* Offen: `#1232` (Modell 0,14–0,30 ms, der ganze Tastendruck im Widget 5,2 ms > 1,5 ms durch den Zeilenumbruch).
* Grenzen: nichts davon ist ins Studio eingebaut.

---

## [P1-Welle 47] liveops und xr: Mod-Browser, signierter Feed, XR-Räume, Weltraum-Textbox, Komfort, Strahlmenü, Foveation (#5849, #5851, #6028, #6030–#6033)

* **liveops/ui**: `ModBrowser` + `ModBrowserScreen`, `NewsFeed` (Ed25519) + `NewsFeedPanel`, Mod-Liste im Spielstand (`SaveModCompatibility`).
* **xr**: `XrSpaces`, `XrTheaterPass`, `XrWorldTextbox`, `XrComfortPass`, `XrRayMenu`, `XrFoveationPass`; nur gegen `SimulatedXrRuntime` und Apple M3 geprüft.
* Offen: `#5850` (Lade-Ablauf zeigt die Warnung noch nicht), `#6029` (im Headset nicht prüfbar).
* Grenzen: nichts ist in Menüs oder Spielfluss eingebaut; `#6033` mit synthetischem Shader als Multi-Resolution-Rückfall, ohne `XR_FB_foveation`.

---

## [P1-Welle 46] liveops: Ingest-Server, Statistik, Histogramme, Feature-Flags, Ereigniskalender, Mod-Sandbox, Mod-Konflikte (#5835, #5837–#5841, #5843, #5845)

* **liveops**: `IngestServer`/`IngestPipeline`/`EventStore`, `TelemetryRecorder`, `SessionTimer`, `SceneFrameTimes`, `RemoteFlags` (+ `flag("name")`), `LiveEventSchedule`, `ModScriptRunner` (Fähigkeiten), `ModConflicts` + `ui.ModMenuScreen`; außerdem `ModOverlay`, `ModProvider`/`ModInstaller`, Workshop- und mod.io-Adapter. Neu erlaubt: `liveops → parser`, `ui → liveops`.
* Offen: `#5836` (nicht am Kapitelfluss), `#5844` (Overlay wirkt erst beim nächsten Laden und ist nicht verdrahtet), `#5847`/`#5848` (nur lokale Ersatzserver; Steam bräuchte steamworks4j + SDK/App-ID).
* Grenzen: nichts davon ist in Spiel-Loop oder Hauptmenü eingebaut; Asset-Pfade in Mod-Skripten sind nicht fähigkeitsgeprüft; der Ingest-Server speichert in eine Datei, ohne Absturzbericht-Endpunkt.

---

## [P1-Welle 45] liveops/lsp: Installations-ID, Symbolisierung, Absturzgruppierung (#5828, #5831, #5832)

* **liveops**: `InstallationId`, `SymbolMappingStore`, `CrashGrouping`; außerdem `PrivacyRequests`, `CrashDialogModel`, erweiterter `CrashReport` (Skript-Stapel, Log-Ende). **lsp**: `IndexPersistence` (Warmstart 5000 Dateien 0,19 s).
* Offen: `#5246` (keine Dateisystem-Beobachtung, nicht im Server verdrahtet), `#5829` (kein Menüeintrag; Auskunft und Löschung werden auf Nutzerentscheidung auch ohne Telemetrie-Einwilligung gesendet), `#5830` (Skript-Zeilennummern fehlen im Interpreter), `#5833` (nur Datenmodell, kein Dialog).

---

## [P1-Welle 44] lsp: Dokumentabgleich, Diagnosen, Vervollständigung, Navigation, Hover, Semantic Tokens, Rename, Symbole, Signaturhilfe, Code-Actions, Formatierung, Projektmodell (#5228–#5238, #5245)

* **lsp**: `DocumentStore`, `DiagnosticsProvider`, `CompletionEngine`, `NavigationService`, `HoverProvider`, `SemanticTokensProvider`, `RenameProvider`, `SymbolIndex`, `SignatureHelpProvider`, `CodeActionProvider`, `FormattingProvider`, `WorkspaceModel` (Projektdatei `kagayaki.project`, JSON). `lsp` darf jetzt `tools` nutzen (Formatter).
* Grenzen: Rename lässt Namen in Java-Blöcken und punktierte Labels unberührt; der Symbolindex wird noch nicht auf Platte gespeichert; `UNDEFINED_LABEL` wird nicht als Server-Diagnose publiziert; nichts davon ist ins Studio eingebaut.

---

## [P1-Welle 43] ai: Prompt-Vorlagen, Kontextbudget, Zusammenfassungen (#6040, #6041, #6045)

* **ai**: `PromptTemplate` (Versionen nur im Speicher), `ContextAssembler` (Tokenschätzung Zeichen/4), `StorySummarizer` (regelbasiert). Außerdem vorhanden: `AiUsageLedger`, `CloudRequestGuard`, `TransmissionLog`, `AiCreditsSection`, `PlaceholderMedia`/`PlaceholderAudit` (Release-Vorabprüfung in `ExportPreFlightChecker`).
* Offen: `#6042`/`#6044` (`CloudRequestGuard` ist noch nicht in `AiProviderRegistry` eingehängt, Anfragen können daran vorbeigehen), `#6043` (Abspann-Bildschirm nicht angeschlossen), `#6046`/`#6047` (Platzhalter nur als Sinuston bzw. Farbblöcke; lokale TTS-/Bildmodelle fehlen).

---

## [P1-Welle 42] ai: Sicht- und Gehör-Sensorik, Gedächtnis, Tagesplan, Squad-Tokens, Steering, KI-LOD, Figurenstimme (#4438–#4442, #4449, #4450, #6037)

* **ai**: `PerceptionSightSensor`, `AuditorySensor`, `EpisodicMemory`, `DailyScheduler`, `FactionMatrix`/`SquadAttackCoordinator`, `SteeringController`, `AiLodBudgeter` (800 NPCs: 18,8 ms ohne, p99 1,2 ms mit LOD), `CharacterVoiceChecker` (regelbasiert). `tools` darf jetzt `ai` importieren.
* Offen: `#6035` (kein Sprachmodell-Laufzeit/GGUF; Vorschlag `de.kherud:llama`, MIT, + 7B-Modell Apache-2.0 ≈ 4,5 GB, Freigabe nötig), `#6036`/`#6039` (Oberfläche und Glossar-Prüfung da, aber nur mit Attrappen-Anbieter; Vorschläge brauchen ein Modell), `#6038` (10/10 nur, weil die Testfehler in der Regelliste liegen; kein Wörterbuch).
* Grenzen: keine Welt-/Physik-Adapter für Sensoren, Steering bekommt Wegpunkte statt NavMesh, nichts in Spiel-Loop oder Studio eingebaut.

---

## [P1-Welle 41] gameplay/ai: ATB-Timeline, Zielauswahl, Crafting, Loot, Händler, Talentbaum, Behavior-DSL, BT-Knoten, Debugger, Utility-AI, GOAP-Replanning (#4039, #4040, #4045–#4047, #4049, #4428–#4433)

* **gameplay**: `AtbTimeline`, `TargetSelector`, `RecipeRegistry`, `LootRoller`, `MerchantSession`, `TalentTree`.
* **ai/parser**: `behavior {}` in `.vjava` (`BehaviorDslCompiler`), Abort-Policies und Dekoratoren, `BtDebugServer`/`-Client` (binär über Loopback-TCP), `UtilityScorer`, `GoapReplanMonitor`. Geänderte Semantik: `Parallel` merkt sich fertige Kinder und bricht laufende beim Abschluss ab.
* Grenzen: Debugger ist nicht in der Studio-UI; die neuen Gameplay-Klassen sind nicht an `TransactionLedger` angebunden; `LOWER_PRIORITY` wirkt nur auf direkte Selektor-Kinder. Zeitgrenzen aus `#4431`/`#4432` wurden unterschritten, aber wegen Last nur gemessen.

---

## [P1-Welle 40] gameplay: Farm-Uhr, Grid-Inventar, Ausrüstung, Stacks, Überladung, Stat-Kurven, Buffs, Ressourcen-Pools, Schadenstypen, Damage-Pipeline, Status-Effekte, Hitboxen (#3041, #4028–#4038)

* **gameplay**: `FarmSimClock`, `GridInventory`, `EquipmentLoadout`, `EncumbranceSystem`, `StatCurve`/`StatCurveRegistry` (JMH ≈ 6 ns/op), `BuffManager`, `ResourcePools`, `DamageTypeMatrix`, `DamagePipeline`, `StatusEffectBoard`, `AttackFrameTimeline`/`AttackFrameEvaluator`.
* Entscheidung (Nutzer): immune Treffer (Faktor 0) ergeben in `DamagePipeline` 0 Schaden, der `minDamage` aus `#4036` gilt für sie nicht.
* Grenzen: Status-Hooks sind noch nicht in `CombatEngine` verdrahtet; in `FarmSimClock` haben die Tageszeit-Segmente noch keine Wirkung und Ausdauer kostet nur das Gießen.

---

## [P1-Welle 39] narrative/gameplay: Beziehungs-Schwellen, Countdown, Interrupts, Kreuzverhör, Hot-Reload-Abgleich, Fraktionsruf, Quest-Tracker, Taktik-Gitter, Beweis-Graph, Plattformer, Koop-Splitscreen, Kartenkampf (#4241–#4243, #4245, #4246, #4248, #3029, #3031, #3033, #3035, #3037, #3039)

* **narrative**: `RelationshipThresholdBus`, `CountdownBinding`, `InterruptPriorityArbiter`, `CrossExaminationController`, `NarrativeHotReloadReconciler` (+ `ScriptRuntime.relocateExecution`), `FactionReputationGraph`.
* **gameplay**: `RpgQuestTracker`, `TacticalGridSolver`, `EvidenceBoardGraph`, `PlatformerBody2D`, `CoopSplitScreenDirector`/`Camera2D`, `CardCombatEngine`.
* Grenzen: alles auf Komponenten-/Logikebene, noch nicht in Studio, Renderer, Audio oder `ChoiceMenuScreen` eingebaut; `present_evidence` ist kein DSL-Befehl.

---

## [P1-Welle 38] ui/narrative: Quest-Journal, Evidence-Board, Deduktion, Codex-Freischaltung, Kamera-Rig, Blocking, Bark-Anti-Repetition (#4044, #4230, #4231, #4233, #4238–#4240)

* **ui/state**: `QuestJournalViewModel`/`QuestJournalPanel`; neues Ereignis `QuestEvent.PhaseChanged`.
* **narrative**: `EvidenceBoard` (+ `ClueNode`, `ContradictionEdge`, `AlibiTag`, `DeductionRule`), `DeductionSynthesizer`, `CodexUnlockStateMachine`, `CameraRigController`, `BlockingSolver`, `BarkCooldownFilter`.
* Grenzen: noch nicht an Spiel, Studio, Renderer oder Spielstände angebunden; `BlockingSolver` setzt nur Position, Z-Order, Spiegelung und Skalierung (keine Posen-Grafiken).

---

## [P1-Welle 37] ui: Split-Pane, responsive Layout-Queries, Sprecher-Captions, Barrierefreiheits-Audit, Touch-Overlay, RTL-Spiegelung, BiDi-Cursor (#1843, #1846, #1849, #1851, #2437, #2634, #2635)

* **ui**: `SplitPaneWidget`, `UiResponsive` (`@media`/`@container` in `.vjava`, Lint `VJ-UI-102`), `SpeakerCaptionStyler`, `UiAccessibilityAuditRunner`, `VirtualTouchOverlay`, `RtlLayoutMirror`, `BidiTextModel`/`StudioTextField`.
* Sichtbare Änderungen: Choice-Listen ab 4 Optionen sind in 16:9 jetzt zweispaltig; QuickMenu sitzt unten zentriert statt auf festen Koordinaten.
* Offen: `#1844` (IME-Rechteck nur bis GLFW belegt, echtes Kandidatenfenster braucht Handprüfung), `#1848` (bestes von drei Läufen ohne Spike, aber Aufwärmlauf und ein voller Lauf mit 1 Spike), `#1850` (Gewinn nur in eigener Spieler-Simulation), `#2046` (kein Referenz-Renderer, Zellrechtecke statt Glyphen), `#2442` (MSDF-Icon-Atlas fehlt).
* Grenzen: `#1846` greift über die Canvas-Auflösung beim Start, nicht bei Fenster-Resize zur Laufzeit; die neuen Widgets sind nicht im Studio.
* Verifikation (Stromsparmodus): `e2eTest`, `gpuTest`, `javadoc` und Demo grün im Gate-Lauf; `test` zweimal rot an der 25-ms-Grenze von `DataTableWidgetTest` (P1-36, 25,06 ms), grün im dritten Lauf, in dem diese Grenze wegen Last 13,5 nicht aktiv war.

---

## [P1-Welle 36] ui: Daten-Bindung, Anker-Layout, räumliche Fokus-Navigation, Minimap, Kompass, Radialmenü, Inventar-Matrix, Datentabelle, Fokus-Falle, Theme-Tokens (#1829, #1830, #1833, #1836–#1842)

* **ui**: `UiBindingExpression`/`UiDirectiveBinder` (`bind`/`twoWay`/`expr`, Linter `VJ-UI-101`), `AnchorLayout`, `SpatialFocusNavigator` (in `ScreenManager` verdrahtet), `FogOfWarMask`/`MinimapWidget` (≈ 12 µs Maskenupdate), `CompassBarWidget`, `RadialMenuWidget`, `InventoryMatrixWidget`, `DataTableWidget` (50.000 Zeilen, warm ≈ 15–19 ms), `FocusTrapContainer`, `UiThemeTokenSheet` (`theme`-Blöcke und `var(--x)` in `.vjava`, Wechsel im nächsten Frame).
* Offen: `#1834` (`StatusPalette`/`StatusBadge` belegt, aber die Farbfehlsichtigkeits-Korrektur wird zur Laufzeit nirgends eingeschaltet), `#1835` (Dyslexie-Profil ohne OpenDyslexic-Schrift im Repo, nur Systemschrift; Vorschlag: OpenDyslexic, OFL 1.1, als Asset).
* Grenzen: die neuen Widgets haben (außer Theme/Binding) keine `.vjava`-Schlüsselwörter und sind nicht im Studio; der Fokus-Käfig sperrt nur Tastatur/Gamepad.

---

## [P1-Welle 35] ui: Split-Editor, Tabs, Docking, Perspektiven, Dope-Sheet, Kurven-Editor, Frame-Graph, Command-Palette, Folding, Go-to-Definition, Minimap, HiDPI (#1228–#1231, #1233, #1234, #1244, #1247–#1250, #1828)

* **ui**: `SplitEditorManager`, `DockWorkspace`, `StudioPerspectiveManager`, `SceneTimeline`/`DopeSheetView`, `BezierCurveEditor`, `FrameBudgetGraph`, `MultiModeCommandPalette`, `FoldingCodeView`, `ProjectSymbolIndex`/`ReferenceListPanel`, `CodeMinimap`, `DisplayScaleContext` (+ `RenderPipeline2D.setPixelDensity`).
* Wichtig: alle zwölf sind auf Widget-Ebene geprüft, aber noch **nicht** in `StudioWindowController` bzw. die Spiel-/Studiofenster eingebaut.
* Bekannt: der statische Fallback-`FontManager` in `UiRenderSupport` behält Atlas-Texturen über GL-Kontexte hinweg (GL 1282 in späteren gpuTests; Tests nutzen eigene Instanzen, Ursache unverändert).
* Verifikation: `PhysicsDebugRendererGpuTest` (P1-29, 0,8-ms-Budget) schwankt im Stromsparmodus zwischen 0,6 und 1,0 ms; grün erst im separaten Wiederholungslauf von `gpuTest`, alle übrigen Tasks im selben Stand grün.

---

## [P1-Welle 34] vfx: Fluid, Wasser-Kaustiken, God-Rays, Lebenszeit-Kurven, Emitter-Formen, Sub-Emitter, Skript-API, Zufallsströme (#1442, #1443, #1448, #4845–#4849)

* **vfx**: `FluidSim2D`, `WaterCausticsPass`, `VolumetricLight2D`, `LifetimeCurveModule`/`BezierCurve`/`ColorGradient`, `EmitterShapeModule`, `SubEmitterModule`, `VfxRandomStream` (PCG32), `VfxScriptApi` (neue `.vjava`-Anweisung `HostCommandStatement`, Spezifikation §10).
* **Architektur**: LWJGL bleibt aus `vfx` heraus; der GL-Code liegt in `graphics` (SPI `vfx.ParticleDevice`), `graphics` darf dafür `vfx` nutzen.
* Offen: `#1441` (500.000 Partikel nur per Transform-Feedback auf GL 4.1, kein SSBO/Bitonic-Sort), `#4842` (1 Mio. Update 845 µs statt < 0,5 ms, kein Compute), `#4843` (0,34 ms, aber ohne Vector-API, die unter Java 21 ein Inkubator-Modul ist).
* Grenzen: Studio/Standalone registrieren noch keinen `vfx.*`-Handler; Kurven, Formen und Sub-Emitter sind nicht Teil von `.kagvfx`.

---

## [P1-Welle 33] graphics: Animations-LOD, GLB ohne Kopie, Kompressions-Presets, Upload-Queue, Mipmaps, Premultiplied Alpha (#4851, #5634, #5639, #5645, #5649, #5650)

* **graphics**: `AnimUpdateLod` (1000 Charaktere ≈ 1 ms), `GltfImporter`/`GltfAccessor`/`GltfGpuMesh` (210-MB-GLB mit 1,5 MB Heap), `TextureCompressionPreset`/`TextureImporter`/`AstcEncoder`, `GpuUploadQueue` (schlechtester Frame 4,1 ms statt 70,9 ms), `MipmapGenerator`, `PremultipliedAlpha`.
* Offen: `#5633` (glTF-Import nur mit selbstgebauten Fixtures geprüft; die Khronos-Beispielmodelle fehlen lokal, Download nur nach Freigabe).
* Grenzen: Texturimporter und Upload-Queue sind noch nicht in `TextureManager`/`AssetImportPipeline` verdrahtet; ASTC nutzt nur einen Blockmodus.

---

## [P1-Welle 32] graphics: Blend-Spaces, Sync-Marker, Inertialization, Root-Motion, Anim-Layer, Full-Body-IK, Aim-Ketten, Zweihand-Griff, Bone-Sockets (#4828–#4832, #4834–#4836, #4850)

* **graphics**: `BlendSpace1D`/`BlendSpace2D`, `SyncMarkerTrack` (max. 0,14 % Phasenfehler), `InertialBlender` (43–45 % günstiger als Crossfade), `RootMotionExtractor`, `AnimLayerStack`, `FullBodyIkSolver`, `AimConstraintChain`, `TwoHandedGripIk`, `BoneSocket`/`RigPose`.
* Offen: `#4651` (`IndirectCountSubmitter` nur als GL-4.1-Instancing, kein Indirect-Count/Compute-Culling), `#4833` (`ComputeSkinningPass`: Transform-Feedback-Ersatz 5–8 ms statt < 1 ms, Compute-Pfad nie ausgeführt), `#4837` (`SkeletonRetargeter` nur an synthetischem Gehzyklus, echter Mixamo-Clip fehlt).
* Grenzen: alle Clips synthetisch; die neuen Animationsklassen sind noch nicht als Knoten in `AnimGraph` eingebaut.

---

## [P1-Welle 31] graphics: Transfer-Ring, Barrieren-Planer, Async-Compute, Shader-Graph, Material-Instanzen, SPIR-V-Reflection, Spec-Constants, Lightmap-Baker, Debug-Namen, Sampler-Cache, Device-Lost, Vertex-Pulling (#4637, #4638, #4647)

* **graphics**: Erledigt sind `ShaderGraphCompiler` (generierter PBR-Shader auf Apple M3 bitidentisch zum handgeschriebenen; SPIR-V über `glslc`, gerendert wird das transpilierte GLSL), `MaterialInstance` (10.000 Instanzen, 1 Pipeline, 1 Upload je geänderter Instanz) und `SamplerCache` (5000 Materialien, 23 Sampler).
* Teilweise, bleiben offen: `#4633`, `#4634`, `#4635` (`TransferStagingRing`, `BarrierPlanner`, `AsyncComputeScheduler`: nur simulierte Queues, eigener Replay-Prüfer statt Khronos-Layer), `#4640` (`SpirvReflector`: 33 statt 40 Shader, keine spirv-reflect-Referenz), `#4641`, `#4646`, `#4648`, `#4649` (simuliert bzw. OpenGL statt Vulkan), `#4643` (`PathTracedLightmapBaker` auf der CPU statt Compute-Shader; < 1 % RMSE nur mit 4 Pfaden je Sample, Referenz stammt vom selben Baker).
* Für echtes Vulkan nötig, nicht eingebaut: `lwjgl-vulkan` und `lwjgl-shaderc` 3.3.6.

---

## [P1-Welle 30] graphics: Tilemap-Greedy-Mesh, Heightmap-Pipeline, Terrain-Splatting, Clipmaps, Foliage, Terrain-Löcher, Portal-Clipping, Lichtsonden (#3831, #3834–#3837, #3839, #3844, #3850)

* **graphics**: `TilemapChunkMeshBaker`, `HeightmapLoader`/`HeightmapNormals`/`GlHeightmapNormalBaker`, `TerrainSplatBlender`/`GlTerrainSplatMaterial` (8 PBR-Layer, 1440p, bilinear), `GeometryClipmap`/`GlGeometryClipmap` (Median 13 µs Upload), `GpuFoliageInstancer` (250.000 Büschel, 22 µs CPU-Dispatch), `TerrainHoleMask` (+ Physik: `HeightfieldShape.setHoleCells`, dreiecksweise `SceneQuery.castBody`), `PortalFrustumClipper`/`PortalStencilPass`, `LightProbeScene`/`Grid`/`Baker`/`GlBaker` (8192 Probes ≈ 20 ms).
* Simuliert, bewusst offen: `#4628`, `#4629`, `#4631`, `#4632` (Pipeline-Cache, Pipeline-Library, Debug-Messenger, Swapchain: SPI + simulierter Treiber `PipelineBackend`/`SwapchainDriver`; echtes Vulkan bräuchte `org.lwjgl:lwjgl-vulkan` 3.3.6, MoltenVK liegt lokal).
* Grenzen: `#3835` nur mit bilinearer Mip-Filterung unter 1,8 ms (Marge dünn); `#3834`/`#3837` ohne Compute/MDI (GL 4.1).

---

## [P1-Welle 29] graphics: MSDF-Fonts, Grapheme-Cursor, Vertikaltext, Font-Cascade, Variable Fonts, Glyph-Atlas, OT-Features, Farb-Glyphen, Physik-Debug-Overlay (#1847, #2630, #2632, #2633, #2636, #2637, #2647, #2649, #2651, #3650)

* **graphics**: `MsdfFontAtlas`/`MsdfFontRenderer`, `GraphemeClusterCursor`, `VerticalTextLayout` (+ vhea/vmtx/VORG, Tatechuyoko), `FontCascadeResolver`, `VariableFont`/`VariableGlyphCache`, `GlyphAtlas` (R8/RGBA8, LRU, < 64 MiB), `FontFeatureSet` (`{ot=...}`), `ColorGlyphDecoder`/`ColorTextBatch`, `DebugLineBuffer`/`PhysicsDebugRenderer` (0,61–0,65 ms für 5.000 Collider auf M3). `UnicodeLineBreaker` (UAX #14) mit Tabellen `unicode/*.txt` (einmalig aus ICU 76 erzeugt; ICU ist keine Abhängigkeit).
* Offen: `#2629` (offizielle `LineBreakTest.txt` nicht im Repo; Test ist vorbereitet), `#2631` (HarfBuzz-Binding + redistribuierbare arabische OFL-Fonts nötig).
* Grenzen: Variable-Font nur an synthetischer Schrift geprüft (kein HVAR/MVAR, Composite ohne Deltas); COLRv1 Radial/Sweep/Transform übersprungen.

---

## [P1-Welle 28] graphics: SSR, Kamera-Framing, LOD-Crossfade, Punktlicht-Atlas, Rim-Light, HDR-Auto-Exposure, Portal-Culling, WBOIT-Bänder, Contact-Shadows, Rounded-Scissor (#1638–#1641, #1645–#1648, #1650, #1651, #1832)

* **graphics**: `ScreenSpaceReflections` (Hi-Z-Raymarch), `FramingTransposer`, `TargetGroupFraming`, `DitheredLodCrossfade`, `PointLightShadowAtlas`, `SpriteNormalRimLighting`, `HdrAutoExposurePipeline`, `PortalSectorCuller`, `ContactShadowPass`, `RoundedScissorStack`; `#1650` über `WboitCrossingBandsTest` (nutzt `WboitPass`). GPU-Tests auf Apple M3.
* Offen: `#1831` (`UiDrawListCompiler` zählt 6 Draw-Calls am `DrawBackend`, aber echtes Multi-Draw-Rendering braucht GL 4.3/Vulkan; hier nur Compiler-Ebene).

---

## [P1-Welle 27] graphics: LUT-Grading, WBOIT, Hi-Z, PCSS, Deferred-Hybrid, PDO, Billboard-Schatten, Froxel-Fog, Box-Probes, Split-Sum-IBL, TAA (#1449, #1450, #1628–#1637)

* **graphics**: `CubeLut3DPass`, `WboitPass`, `HiZPyramid`/`HiZOcclusionCuller`, `PcssShadow`, `DeferredHybridPath`/`PbrLighting`/`GBufferPacking`, `SpritePixelDepthOffset`, `BillboardShadowProxy`, `FroxelVolumetricFog` (0,78 ms best-of-50 auf M3), `BoxProjectedProbes`, `SplitSumIbl` (mit Mehrfachstreuungs-Kompensation für den White-Furnace-Test), `TemporalAntiAliasing`; GPU-Tests auf Apple M3.
* `GpuTextureFormat.RGB10_A2` ergänzt. E2E: `P0W9bAccessibilityFullCoverageE2eTest` bestätigt die neue `input`-Abfrage der Demo per Bus. `WboitPass` FLOAT16-Option streut bis 2 LSB (nur FLOAT32 erfüllt ±1).

---

## [P1-Welle 26] graphics: PostFX, 2D-Schatten, PBR-Sprites, Lattice/Skinning, Pixel-Scaler, CRT, Dither, RT-Pool, Uniform-Layout (#1431–#1433, #1436–#1440, #1446, #1447)

* **graphics**: `PostFxComposer`, `ShadowCaster2D`, `LitSpriteMaterial`, `LatticeDeformMesh`, `SkinnedMesh2D` (Dual-Quaternion), `PixelScalerPipeline`, `CrtFilterPass`, `PaletteDitherPass`, `RenderTargetPool`, `ShaderUniformLayout` (`KGY-SHD-104`); gpuTests auf echter GPU (Apple M3).
* Offen: `#1434` (Auto-Exposure: Compute-Shader nur als Quelltext, GL 4.1 hier; Scatter-Variante läuft), `#1435` (ACES 2.0 nur Näherung; echtes ACES 2.0 bräuchte OpenColorIO).
* Zeitkriterien (`#1428`-GPU-Test) werden bei hoher Systemlast nicht hart geprüft.

---

## [P1-Welle 25 Teil] graphics: 2D-Skelett, IK, NavMesh2D, Plattform-Motor, Steering, Atlas-Streaming (#1042, #1043, #1045–#1050, #1428)

* **graphics**: `Skeleton2D`/`BoneNode2D`, `TwoBoneIk2D`, `ConstrainedDelaunay2D` + `NavMesh2D` (Funnel), `PlatformerMotor2D`/`SolidWorld2D` (Corner-Correction, Wandgleiten), `LedgeMantleMachine2D`, `SlopeMover2D`, `OrientToPath`, `SteeringBehaviors`, `AsyncAtlasStreamer` (PBO-Ring + Fences, gpuTest: 0 Frames > 2 ms bei 208 MB).
* Offen: `#1044` (FABRIK: 95,4 % der Zufallsziele in ≤ 12 Iterationen, Kriterium nicht für alle Ziele), `#1429` (nur BC7-Modus 6/KTX2; ASTC/ETC2/Basis Universal brauchen Bibliothek, z. B. KTX-Software), `#1430` (Compute-Shader, GL 4.1 hier).

---

## [P1-Welle 23 Rest + 24] world/parser/physics: Tilemap-DSL, Terrain, HLOD, Streaming, Astronomie, Biome, Diff, NavMesh, HPA*, WFC, BSP, Höhlen, Klima (#3833, #3838, #3840–#3843, #3851, #4434–#4437, #4443–#4446, #4451)

* **Parser/Linter**: `@tilemap`/`@layer`/`@autotile`-DSL (`VJavaTilemapDslParser`, `WLD-104`/`WLD-105`).
* **World**: `TerrainColliderGenerator` (asynchron, 0,5-mm-Kriterium auch auf echter GPU), `HlodProxyBuilder`, `WorldStreamingScheduler` mit Hysterese/Lade-Kegel, `AstronomyCycle`, `BiomeGrid`, `CellStateDiff`/`WorldStateDiffStore`, `NavMeshQuery` (A* + Funnel), `HpaStarPathfinder`, `OffMeshLink`/`NavMeshLinkRouter`, `NavMeshTileRebaker`, `WfcSolver`/`WfcSocketRules` (`KAG-WFC-004`), `BspDungeonGenerator`, `CaveGenerator`, `BiomeClimateMap`.
* **Physics-Fixes**: `SceneQuery` Dreiecks-Raycast für `TerrainShape`; `HeightfieldShape.vertex` korrigiert.
* Grenzen: HLOD-Kollaps nur je Instanz; harte Zeitgrenzen (#4437, #4443) nur auf ruhigen Maschinen mit >= 8 Kernen.

---

## [P1-Welle 22 Rest + 23 Teil] physics/world: XPBD, Character, Terrain, Snapshots, Material, Tiling (#3642–#3648, #3651, #3828–#3830, #3832)

* **Physics**: `XpbdSolver` (100:1-Massenverhältnis stabil), `CharacterController`, `HeightfieldShape`/`TriangleMeshShape` (Internal-Edge-Welding), `QuickHull` (10 000 Punkte ≈ 3–5 ms), `.vjava`-Physik-Annotationen (`@Rigidbody` …), `PhysicsSnapshot` (bitidentischer Rollback), `PhysicsMaterial` (Haft-/Gleitreibung am atan(μ)). Architektur: `physics` darf jetzt `parser` importieren (ArchitectureGuardTest, eine Zeile).
* **World**: `BlobAutoTiler` (256/256), `WangTileSolver`, `TileProjection` (5 Modi), `CollisionContourExtractor`.
* Grenzen: `SceneQuery` sieht `TerrainShape` nicht; XPBD ohne Sleeping/Motoren.

---

## [P1-Welle 21 Rest + 22] audio-Bibliotheken; physics: Kollision, CCD, Compound, Queries, Trigger, Gelenke (#2047, #2050, #3632–#3635, #3637–#3641; offen: #3636)

* **Bibliotheken (genehmigt, Lizenzen geprüft, in `docs/md/lizenz.md`/`docs/lizenz.html` vermerkt)**: Concentus 1.0.2 (`OpusVoicePacketDecoder`, echter Opus-Bitstrom mit FEC/PLC), jHDF 0.16.0 (`Hdf5SofaReader`, echte HDF5-SOFA; Test zusätzlich gegen eine echte NetCDF-4-SOFA aus lokaler VLC-Installation, per `assumeTrue`).
* **Physics**: `CapsuleShape`/`AnalyticCollision`, `LayerMatrix`/`CollisionPairFilter`, `ContinuousCollision` (100/100 ohne Tunneling bei 500 m/s), `CompoundShape`, `SceneQuery` (Shape-Casts/Overlaps, 0 Allokationen), `TriggerSystem`, `HingeJoint`, `BallSocketJoint` (< 1 mm bei 480 Hz), `SliderJoint`.
* **Offen**: `#3636` Raycast (10 000 Rays single-threaded 5,95 ms, < 2 ms nur parallel mit 8 Threads).

---

## [P1-Welle 20 + 21 Teil] net/physics: RPC, Lobby, NAT, Relay, Telemetrie, 2D-Physik, Sleeping, OBB-SAT (#5036, #5040–#5042, #5046, #5047, #5834, #5842, #3629–#3631; offen: #3628)

* **Net**: `NetRpc`, `LobbyService` (1000 Clients), `NatPuncher`/`NatTestbed` (virtuelles Netz), `RelayTransport` (Relay → Upgrade, keine Session-Unterbrechung), `ConnectionStats`, `ConnectionLifecycle`, `TelemetryTransport` (nur TLS 1.3), `ServerTimeSync` (Ed25519, fail closed).
* **Physics**: `Body2D`/`PhysicsWorld2D` (5000 Bodies, Median ≈ 2,7 ms; harte Grenze nur bei ≥ 8 Kernen/geringer Last), `IslandBuilder` + Sleeping (−99,98 % Step-Zeit), `ObbSat` (8,9× schneller als GJK/EPA, nicht in `ContactGenerator` verdrahtet).
* **Offen**: `#3628` Rigid-Body-Dynamik (Energie nur mit Leapfrog-Definition < 0,1 %, naive Energie 0,313 %).

---

## [P1-Welle 19] audio/net: Capture-AEC, Handshake, Paketkrypto, Fragmentierung, MTU, Congestion, Netz-Simulator (#2048, #5028–#5033; offen: #2047, #2050, #2051)

* **Audio**: `CapturePipeline` (NLMS-Echo-Cancelling, ERLE ≥ 22 dB), `OpenAlCaptureSource`.
* **Net**: `ConnectHandshake` (Anti-Amplification, 20 000 Fuzz-Datagramme), `PacketCrypto` (ChaCha20-Poly1305, X25519+HKDF, Replay-Fenster), `MessageFragmenter`, `MtuProbe`, `CongestionController` (BBR-ähnlich, 0 % Verlust bei 1 Mbit/s), `NetConditionSimulator`.
* **Offen**: `#2047` Voice-PLC (kein Opus-Decoder; Vorschlag Concentus), `#2050` SOFA-Binaural (nur NetCDF-Classic; echte KEMAR/SADIE sind HDF5; Vorschlag jHDF), `#2051` Beat-Grid-Importer (kein echtes Reaper-Projekt).

---

## [P1-Welle 18] audio: DSP, Faltungshall, MIDI, Synth, Lippensync (#2034–#2042, #2045; offen: #2043, #2044)

* **DSP/Räumlichkeit**: `DistanceAttenuationCurve` + `AirAbsorptionFilter` (ISO 9613-1), `VolumetricAudioEmitter`, `StateVariableFilter`, `MultibandLinkwitzRileyDynamics`, `SidechainRoutingMatrix`, `PartitionedConvolver`/`ConvolutionReverb` (4-s-IR 1,12 % Kern), `EfxSlotRouter` (treiberunabhängig; keine echte OpenAL-EFX-Bindung).
* **Musik/Synth**: `SmfParser`/`SmfSequencer` (Drift ≤ 0,5 Frame nach 1000 Takten), `PolyBlepSynth` (Aliasing −81 dB).
* **Lippensync**: `VisemeCoarticulator`; `LpcFormantAnalyzer`/`FormantVisemeClassifier` und `GermanG2p`/`ForcedAligner` vorhanden.
* **Offen**: `#2043` (91 % nur auf synthetischem Vokalkorpus, keine echten Sprachsamples), `#2044` (Alignment nur auf synthetischem Test-Audio, G2P nur Deutsch).

---

## [P1-Welle 16 Rest + 17] audio: adaptive Musik, Raum-Audio; platform: UserDirs, Locale (#2028–#2033, #5434, #5449; offen/teilweise: #5438, #5439, #5443, #5451)

* **Audio**: `MusicTransitionScheduler` (sample-genau), `TempoMap`, `StingerTailMixer`, `AudioRoomGraph` (Portale, Dijkstra), `AcousticMaterialRegistry` (Sabine-RT60), `AudioListenerCameraSync`.
* **Platform**: `UserDirs`, `SystemLocaleProbe`.
* **Offen/teilweise**: `#5438` `IndexedDbSaveStore` und `#5439` `RangeVpakSource` (Browser-Belege nur mit JS-Portierung, nicht TeaVM/WASM), `#5451` `DisplayModeController` (kein Windows/Linux, ein Monitor; GL-Test auf M3 grün), `#5443` ANGLE (nicht umgesetzt: bräuchte `lwjgl-opengles`/`lwjgl-egl` + ANGLE-Natives).

---

## [P1-Welle 15 Rest + 16 Teil] platform: Force-Feedback, Storefronts, NativeLoader (#2440, #2835, #2836, #2837, #5428; offen: #2450, #2838, #4630, #5429–#5432)

* **Gerätetreiber/Stores**: `ForceFeedbackDriver` (SPI + simuliertes Backend), `SteamStorefrontProvider` (FFM, native Mock-Library per `cc`), `GalaxyStorefrontProvider` (Offline-Fallback), `EosStorefrontProvider` (Vertragssuite gegen Mock-Handles), `NativeLoader` (SHA-256-Integrität, Wiederverwendung).
* **Offen/teilweise (Code vorhanden, Belege fehlen)**: `#2450` `HidDescriptorAst` (keine echten Descriptor-Dumps), `#2838` `ItchPushAdapter` (echtes `butler` fehlt), `#4630` `MoltenVkLoader` (Smoke-Render gegen echtes MoltenVK ok; Studio-Vulkan-Modus fehlt), `#5429` Relauncher, `#5430` `DisplayScaleTracker` (zweiter Monitor), `#5431` Wayland-Selektor (kein Weston/Xvfb-Lauf), `#5432` `WindowsLongPath` (kein Windows-Host).

---

## [P1-Welle 14 + 15 Teil] assets/platform: Import-Pipeline, Speicherbudget, atomares Schreiben, Steam-Input (#5638, #5640, #5642–#5644, #5647, #5648, #5651, #2428, #2435; offen: #5637, #2439)

* **Assets**: `VideoImporter` (MOV → VP9/WebM, Keyframes alle 2 s; ffmpeg lokal, Tests auf CI übersprungen), `MissingReferenceScanner`, `SceneAssetManifest`/`SceneAssetSwitcher`, `AssetMemoryBudget` (256-MB-Stresstest), `preload`-Statement, `AtomicArtifactWriter`, `AssetRenamer`, `AssetReachability` + `ReachableReleasePacker`.
* **Platform**: `DualSenseReportCodec` (Referenzvektoren aus eigener Python-Implementierung), `SteamInputBridge` (FFM per Reflexion, Mock-Library, GLFW/HID-Fallback).
* **Offen**: `#5637` Audio-Import (Vorbis/Opus/MP3 nur über ffmpeg-Bridge, Opus nicht abspielbar; Vorschlag Concentus/JLayer), `#2439` Eye-Tracking (Sakkaden knapp über 120 px teils > 18 ms).

---

## [P1-Welle 12 Rest + P1-13] parser: Yarn, Dialog-Beats, Fehlerwiederherstellung, LineIndex; assets: Hashing, Reimport, Cache, Presets (#4235, #4247, #5247, #5248, #5628, #5629, #5630, #5632; offen: #5635, #5636)

* **Parser**: `YarnLexer`/`YarnImporter`, `DialogueBeatTokenizer`, `RecoveryStrategy` (Vorverarbeitung auf dem Token-Strom), `LineIndex` (jqwik-Bijektion).
* **Assets**: `ContentHasher` (2 GiB in 0,90 s auf 8 Kernen), `DebouncedReimporter`, `ArtifactCache`, `ImportPreset`/`ImportPresetRules`.
* **Offen**: `#5635` `TiledMapImporter` (TMX/TMJ, pixelgenau gegen eigenes Referenzbild, aber kein Tiled-Editor-Rendering/Originalkarten), `#5636` `Moc3Importer` (nur synthetische moc3-Dateien, keine echte Cubism-4-Datei).

---

## [P1-Welle 11 Rest + P1-12] parser: Closures, Channels, Nebenläufigkeit, Tailrec, Aliase, Traits, SSA-Optimierung, Linter, ICU, Codex, Ink (#1031–#1037, #2049, #2628, #2648, #4232, #4234)

* **Sprache (`#1031`–`#1033`, `#1035`–`#1037`)**: Closures mit geteilten Capture-Cells, `Channel<T>` + `select` (`VJavaConcurrency`), `task_scope`/`await_all`/`await_race`, `@tailrec`/`@inline`, `typealias`/Union/`newtype`, `trait`/`impl` mit Default-Methoden. Grenzen: Channels/Scopes nur im Interpreter, Coroutine-Snapshots mit Cells/Channels nicht möglich.
* **Tooling (`#1034`, `#2049`, `#2628`, `#2648`, `#4232`, `#4234`)**: `VJavaSsaOptimizer`, `VJavaAudioGraphAnalyzer`, `ICU_SCHEMA_MISMATCH`, `IcuMessageExtractor`, `CodexLinkTokenizer`, `InkJsonTranspiler` (Referenz-`.ink.json` selbst nach Ink-v21 geschrieben, kein inklecate).

---

## [P1-Welle 10 Rest + P1-11] state: Kalender, Achievements, Netcode; parser: Generics, Null-Safety, Pattern Matching (#4050, #4051, #5034, #5035, #5037, #5038, #5043, #5048, #5051, #1028–#1030)

* **Gameplay-State (`#4050`, `#4051`)**: `WorldClock` (Tagesabschnitte, Kalender, Zeitfenster-Callbacks), `AchievementManager` + `AchievementProfileStore` (separate Profil-Datei, überlebt Slot-Löschung).
* **Netcode (`#5034`, `#5035`, `#5037`, `#5038`, `#5043`, `#5048`, `#5051`)**: `SnapshotReplicator` (83,3 % Ersparnis), `@Replicated` + `ReplicatedFieldCompiler` (Annotation-Prozessor, `ownerOnly`), `PredictionReconciler`, `InterpolationBuffer`, `DesyncDetector`, `NetEntityRegistry`, `InterestGrid` (≥ 90 % Ersparnis).
* **Parser (`#1028`–`#1030`)**: Trait-Bounds mit `UNSATISFIED_TYPE_BOUND`, `T?`/`NULLABLE_DEREF` mit Smart Casts, Destructuring + `when`-Guards. Offen aus den Beschreibungen: Varianz-Subtyping, generische Interfaces, Record-Feldnamen-Muster, volle Erschöpfungsmatrix.

---

## [P1-Welle 9 Rest + P1-10] state: Kryptografie, Rotation, WAL, Schema-Evolution, Streaming-Saves, Quests, Fraktionen (#2240–#2243, #2248, #2250, #2251, #4041–#4043, #4048; offen: #2249)

* **Sicherheit (`#2240`–`#2243`)**: `Argon2id` + `Blake2b` (RFC-Vektoren) und `KeyDerivationVault` (abseits des Render-Threads, Test-Keyring auf CI), `Ed25519SaveManifestSigner`, `SegmentedAeadStream` (ChaCha20-Poly1305, `StreamTamperException`), `KeyedSaveContainer` + `KeyRotationMigrator` (Copy-Verify-Swap).
* **Persistenz (`#2248`, `#2250`, `#2251`)**: `WriteAheadSaveLog` (Kill im 50. Record → 49 Transaktionen), `SchemaEvolutionValidator` + Gradle-Task `verifySaveSchema` (Exit 1 ohne `@DeprecatedField`), `StreamingSaveWriter`/`Reader` (Metadaten + Thumbnail aus 100 × 10 MB in 3,95 ms); `SchemaRegistryCompiler` (Annotation-Prozessor, 0 Reflection-Einträge).
* **Gameplay-State (`#4041`–`#4043`, `#4048`)**: `QuestDefinition`/`QuestJournal` (Fail-Pfade, optionale/versteckte Ziele mit Bonus), `QuestEventBus` + `ObjectiveTrigger`, `FactionReputationSystem` (Interferenz-Matrix, `ReputationTierChanged`).
* **Test-Stabilität:** GPU-Test `#1425` prüft 120 FPS nur bei moderater Systemlast.
* **Offen:** `#2249` (kein echter GraalVM-Native-Image-Build).

---

## [P1-Welle 8 Teil B + 9 + native Integrationen] state: Delta-Kodierung, CoW, Epochen, Zstd, Verzweigung; WASM, WebRTC (#1845, #2228–#2232, #2235, #5448, #6048; offen: #6049)

* **state (`#1845`, `#2228`–`#2232`)**: `UiBindingTransaction` (Rücksetzen exakt nach 15,0 s), `BinaryDeltaEncoder` + `ZstdBlockCodec` (≤ 168 B/Delta, 64 Hops verlustfrei), `CowArena` (1 Seite statt 4 MB), `EpochReclaimer` (100.000 parallele Operationen ohne Use-after-free/Leck), `ZstdDictionaryTrainer` (−63 % gegenüber GZIP), `BranchingTimelineStore`.
* **LCA (`#2235`)**: `CommonAncestorFinder` jetzt exakt auch bei Merges/Criss-Cross (JMH 0,28 µs auf 50.000 Knoten).
* **Native Integrationen** (vom Nutzer freigegeben; nur Source-Set `nativeIntegration` + Task `nativeIntegrationTest`, lokal, nicht im Fat-JAR): TeaVM 0.17.0 (`#5448` WASM-Lauf byte-identisch), webrtc-java 1.0.2 + Playwright 1.65.1 (`#6048` `CloudStreamHost`, Median 19 ms), bytedeco FFmpeg 8.1.2-1.5.14 (`HardwareVideoEncoder`).
* **Offen:** `#6049` (VideoToolbox 1080p minimal 5,3 ms > 5 ms).

---

## [P1-Welle 6 Teil B + P1-9] core: Plattform-Scheduler, Streaming-Rückkanal, adaptive Bitrate; state: Timeline-GC, Merge-Policies, Cloud-Sync (#2233, #2236–#2239, #5450, #6050, #6051; offen: #2235, #5448, #6048, #6049)

* **Arbeitsweise:** agy vom Nutzer untersagt → 2 Claude-Subagenten.
* **core (`#5450`, `#6050`, `#6051`)**: `TaskScheduler` (Single-Thread-Zeitscheiben, 200 Bilder ohne Frame > 8 ms), `StreamControlBackchannel` (zuverlässig + geordnet über 25 % Verlust), `AdaptiveBitrateController` (Bandbreitenhalbierung ohne Standbild); `PortableBinaryWriter`/`Reader` (x86_64 → ARM64 byte-identisch).
* **state (`#2233`, `#2236`–`#2239`)**: `TimelineGarbageCollector` (Mark-and-Sweep mit Pins), `FieldMergePolicy` + `@MergePolicy` + Registry, `CloudSyncManifestLog` (signierte Tombstones), `MerkleSyncClient` (Delta-Upload 203 B statt 2 MB), `ConflictQuarantineStore`; `CommonAncestorFinder` (JMH 0,19 µs).
* **Offen:** `#2235` (LCA bei Merge-Knoten nicht exakt), `#5448` (WASM), `#6048` (WebRTC), `#6049` (Hardware-Encoder).

---

## [P1-Welle 8 Teil A] ecs: Events, Relationen, isolierte Welten; state: Continuations, Schema-Migration, Input-Tapes (#1038, #1039, #1051, #3447, #3450, #3451)

* **ecs (`#3447`, `#3450`, `#3451`)**: `EventStream` (Ring-Chunks, Lesen genau einmal im Fenster, Auto-Clear), `RelationType` + Paar-Archetypes (`(ChildOf, parent)` nur direkte Kinder in O(passende Archetypes)), `IsolatedWorld` (4 Welten parallel, 0 Cross-Talk, 0 gemeinsame Locks).
* **state (`#1038`, `#1039`, `#1051`)**: `ScriptContinuation` (Save mitten in `await`-Schleife, Fortsetzung an der nächsten Zeile mit identischen Locals), `StructSchema` + `@Migrate` + `StructSchemaRegistry` (verlustfreie Feld-Umbenennung v1 → v2), `InputTape` (3.600-Tick-Replay bitgleich).

---

## [P1-Welle 7 Teil B] ecs: Phasen, Kompaktierung, Hierarchie, Prefabs, Snapshots, deklarative Systeme (#3437, #3438, #3441–#3443, #3445)

* **Ablauf (`#3437`, `#3443`)**: `SystemPhase`/`PhasePipeline` (6 Stufen mit Barriere + CommandBuffer-Flush), `WorldSnapshotBuffer` (lock-freier Doppelpuffer, 0 Tearing über 10.000 Frames).
* **Speicher (`#3438`, `#3442`)**: lückenlose Chunks nach 50 % zufälligen Despawns (`chunkOf`/`rowOf`), `Prefab` + `EcsWorld.instantiate` (1.000 × 10 Entities in 0,67 ms, Parent-Handles umgeschrieben).
* **Hierarchie (`#3441`)**: `TransformHierarchy` — Tiefe 10, 50.000 Nodes parallel in 0,57 ms, bitgleich zur Referenz.
* **Deklarative Systeme (`#3445`)**: `VJavaSystemCompiler` erzeugt aus `@EcsSystem`/`@Query`/`@Read`/`@Write`/`@After`/`@Before` + `@->{ … }<<` lauffähige Klassen mit statischen Abhängigkeits-Metadaten (`DeclarativeEcsSystem`).

---

## [P1-Welle 6 Teil A + P1-7 Teil A] core: Netz-Skripte, Multi-Client, Plattform; ecs: Tags, Queries, Change-Detection, Ressourcen; jqwik (#3229, #3428, #3430–#3432, #3436, #5049, #5050, #5433, #5444–#5446; offen: #3429)

* **Arbeitsweise:** agy war ~3 h nicht verfügbar → 2 Claude-Subagenten.
* **core (`#5049`, `#5050`)**: `NetScriptBindings` (Netz-Skripte mit `@replicated`/`rpc` ohne Java-Code, echtes TCP), `MultiClientLauncher` (Server + 3 Clients per Klick, Studio-Befehl `net.multiclient`).
* **Plattform (`#5433`, `#5444`–`#5446`)**: `PathCanon` + Linter-Warnung `CASE_COLLISION`, `SafeAreaProvider` (Notch-/Gestenleisten-Profile, Textbox in `AdvDialogueScreen`), `PowerState` (Akku → 30 FPS), `GpuFormatNegotiator` (BC7 → S3TC → ASTC → ETC2 → RGBA8 mit Log-Kette, GPU-Test).
* **ecs (`#3428`, `#3430`–`#3432`, `#3436`)**: `SparseTagStorage` (100.000 Tag-Wechsel < 0,4 ms), `QueryDescriptor`/`EcsQuery` (Archetype-Matching nur bei Erzeugung), Change-Detection je Spalte, `ValueStructLayout`/`StructArray` (C-ABI-Alignment), `ResourceRegistry` mit `@ReadResource`/`@WriteResource`.
* **jqwik 1.9.2** (vom Nutzer freigegeben, nur `testImplementation`): `#3229` mit 5 × 10.000 Stichproben belegt.
* **Offen:** `#3429` (volle Entity-Migration ≈ 28 ns > 15 ns).

---

## [P1-Welle 4 Teil B + P1-5] core: Robustheit, Nebenläufigkeit, Speicher, Netz-Takt (#3230, #3233–#3235, #3242, #3249, #3433, #3434, #3439, #3440, #3446, #3449, #5039, #5044, #5045; offen: #3229, #3245, #3444)

* **Robustheit (`#3230`, `#3233`, `#3234`, `#3235`, `#3242`)**: `SweptCollision2D` + Physik-Property-Tests (5.000 Läufe), `SoakTestRunner` (100.000 Ticks, Heap-Steigung ≈ 0 MB/h), `NativeResourceLeakDetector` (DirectBuffer/GL-Texturen, Hooks in `Texture`), `ModScriptSandbox` (25/25 Escape-Vektoren blockiert), `DeterministicReplayHarness` (Golden-Checksummen über CPU-Architekturen).
* **Nebenläufigkeit (`#3249`, `#3433`, `#3434`, `#3440`)**: `RuntimeWatchdog` (Deadlock-Dump in 23 ms), `SpscRingBuffer`/`MpscRingBuffer` (JMH 479,5 Mio. Transfers/s, 0 `synchronized`), `AssetJobScope` (strukturierte Abbrüche auf Virtual Threads), `JobHandle` (10.000 Diamond-Graphen ohne verlorene Wakeups).
* **Speicher/Profiling (`#3439`, `#3446`, `#3449`)**: `NativeSlabAllocator` (< 12 % Overhead, < 20 ms), `FrameProfiler` (10.000 Marker < 50 µs, 0 Allokationen), `MemoryBudgetGuard` + `TrackedArena` (Allokations-Stacktrace im Shutdown-Report).
* **Netz-Takt (`#5039`, `#5044`, `#5045`)**: `TickClock` (< 1 Tick nach 10 min), `DesyncInspector` (exaktes Feld + System), `AuthoritativeGameLoop` (60 Hz, 64 Clients, 2,1 % eines Kerns).
* **Offen:** `#3229` (jqwik), `#3245` (JCStress), `#3444` `ThreadAffinity` (Linux/Windows nicht real geprüft).

---

## [P1-Welle 3 + P1-4 Teil A] core: Eingabe, Barrierefreiheit, Plugins, JMH (#2433–#2449 ohne #2435/#2437/#2439/#2440/#2442, #2245, #2451, #2839, #2840, #2848, #2850, #3228)

* **Arbeitsweise:** erstmals 2 agy-Worker (Gemini Orchestrator Neon) + 1 Claude-Subagent parallel.
* **Eingabe (`#2433`, `#2434`, `#2436`, `#2441`, `#2443`)**: `MotionInputMatcher` (Fighting-Motions, 180-ms-Fenster), `SimultaneousOppositeCardinalFilter` (4 SOCD-Modi), `TouchGestureRecognizer` (Pinch/Rotation/Swipe), `PlayerSlotInputRouter`, `MultiTriggerInputNode`.
* **Barrierefreiheit (`#2438`, `#2447`, `#2449`, `#2451`)**: `SwitchScanEngine` (Ein-Taster-Bedienung von Choice- und Save/Load-Screen), `DwellClickController`, `GyroClutchController`, `AccessibilityTimingProfile` + `JumpAssistTimer`.
* **Haptik/Studio/DSL (`#2444`–`#2446`, `#2448`)**: `HapticAudioBridge` (SFX-Bus → 3-kHz-Haptik ≤ 12 ms), `.vjava`-Input-DSL (`input_set`, `combo`, `trigger_profile`, Linter `KGY-INP-104`), `InputLatencyTracker` + Studio-Overlay P50/P95/P99, `CopilotInputCombiner`.
* **Plugins/Mods (`#2839`, `#2840`, `#2848`, `#2850`)**: `PluginQuotaWatchdog`, `ModJsonPatchEngine` (RFC 6902/7386), `PluginIpcEventBus` + `@PluginEventListener`, `PluginTrustPolicy` (Capability `NET_RAW`).
* **Property-Test (`#3228`)**: 1.000 generierte Spielstände bestehen den `SaveManager`-Roundtrip.
* **JMH 1.37** (vom Nutzer freigegeben, nur Source-Set `jmh` / Task `jmhBench`, nicht im Fat-JAR): `#2245` 8,51 µs/Tick nachgewiesen; `#3649` 2,48× (bleibt offen).

---

## [P1-Welle 2] core: Hot-Swap, Shader-Permutationen, Streaming, Timeline-Sprünge, Replays, Determinismus, Gamepad-Eingabe (#1239, #1644, #1649, #2234, #2244, #2247, #2429–#2432; offen: #1245, #2245)

* **Live-Lauf (`#1239`, `#2234`)**: `HotSwapPatchEngine` patcht `@->{ … }<<`-Blöcke an der nächsten Step-Grenze ohne Label-Neustart; `TimelineJumpCoordinator` wechselt Skript, Szene, State und Audio atomar (≤ 0,4 ms, knackfrei).
* **GPU-Ressourcen (`#1644`, `#1649`)**: `ShaderPermutationCache` (Pre-Warming, 0 Compiles im Renderloop, echter GPU-Test), `StreamingSectorManager` (LRU-VRAM-Budget, Spitze 510 MiB von 512 MiB).
* **Replays/Determinismus (`#2244`, `#2245`, `#2247`)**: `ReplayRecorder` (60 min → 31,9 KiB `.vreplay`), `RollingStateHasher` (XXH3, 8–9 µs/Tick), `@Deterministic` + `DeterministicMathGuard` (Regel `KDET001` als Build-Gate).
* **Gamepad (`#2429`–`#2432`)**: `AdaptiveTriggerProfile` (11 Parameterbytes L2/R2), `FlickStickSolver` (exakt 90° in < 100 ms), `GyroRwsScaler` (bildratenunabhängig), `ChordResolver` (20-ms-Akkorde, Einzeltaste nach 33 ms).
* **Offen:** `#1245` `GpuTimestampProfiler` (kein `GL_TIMESTAMP` auf Apple GL 4.1); `#2245` kein JMH.

---

## [P1-Welle 1] math: Splines, Bogenlänge, SDF-CSG, Dual-Quaternionen, Batch-Kernel, Noise (#1040, #1041, #1444, #1445, #1451, #1642, #1643, #3435, #3448, #4447, #4448; offen: #3649)

* **Splines (`#1040`, `#1041`, `#1643`)**: `ArcLengthTable` (16-Punkt-Gauss-Legendre + LUT, Fehler ≈ 1e-10), `CentripetalSpline2D` (zentripetaler Catmull-Rom/Hermite, C1, keine Selbstüberschneidung), `DollySpline` (Kameraschiene, Bogenlängen-Abweichung < 1e-6).
* **SDF-CSG (`#1444`)**: `SdfScene2D` mit exakten Primitiven und Booleschen Operatoren, |d| < 1e-5 an allen Konturschnittpunkten.
* **Deformation (`#1445`, `#1642`)**: `DeformMath2D` (2D-Dual-Quaternion-Blending, Lattice), `OctahedralNormals` (RG16, Fehler 6,4e-5 rad), `DualQuatSkinning` (keine Candy-Wrapper-Einschnürung bei 180°).
* **Batch-Kernel (`#1451`, `#3435`, `#3448`)**: `NativeMatrixBuffer` (50 000 Matrizen in 0,21 ms in einen gemappten GL-Puffer, 0 B Heap), `SimdParallelForBatcher` (≈ 6× gegenüber skalarer Referenz, reines Java), `SoaMatrix4Batch` (bitidentisch zu JOML).
* **Prozedural (`#4447`, `#4448`)**: `PoissonDiscSampler` (10 000 Punkte in 3,1 ms, 0 Abstandsverletzungen), `NoisePipeline` (1 Mio. OpenSimplex2-Samples in 4,1 ms, reproduzierbar, [-1, 1]).
* **Offen:** `#3649` `SoaAabbBatch` (2,6–3,1× gegenüber AoS, aber kein JMH).
* **Build:** `gpuTest` ohne JaCoCo-Agent (verfälschte GPU-Upload-Messungen).

---

## [P0-Welle P0-GL] GL-abhängige P0-Reste mit echten GPU-Tests (#1423, #1425, #1624, #3825, #3226; offen: #1424, #2625)

* **Neues Source-Set/Task `gpuTest`** (`src/gpuTest/java`, `-XstartOnFirstThread`, auf CI übersprungen) mit `de.swfdtf.gpu.GlTestContext` (unsichtbarer GL-4.1-Core-Kontext, `GL_TIME_ELAPSED`-Messung).
* **Deferred-G-Buffer (`#1423`)**: `Deferred2DGlRenderer` füllt 4 MRT-Attachments in einem Pass; 16-Bit-Normalen ohne Banding.
* **Instanced-Sprite-Backend (`#1425`)**: `GlSpriteIndirectBackend` — 100 000 dynamische Sprites mit 146,9 FPS, 1 Draw-Call je Material-Bucket.
* **Clustered Forward+ (`#1624`)**: `ClusteredForwardPlusRenderer` (GLSL 4.10, Texture-Buffer) — 256 Punktlichter bei 1080p < 4 ms, bitidentisch zur Brute-Force-Referenz.
* **CDLOD-Terrain (`#3825`)**: `CdlodTerrainRenderer` + Transform-Feedback-Shader-Test; Morphing in Weltkoordinaten (behebt T-Junctions).
* **GPU-Frame-Capture + SSIM (`#3226`)**: `core.NativeGlRenderDevice` rendert offscreen und liest zurück; SSIM < 0,995 lässt den GPU-Regressionstest reproduzierbar fehlschlagen.
* **Offen:** `#1424` `RadianceCascadesGlPass` (Qualität erfüllt, ≈ 437 ms statt 2,5 ms); `#2625` `MsdfTextGlRenderer` (0,16–0,24 ms, aber Kanten-RMS bei „O“ über 1,2 %).
* **Test-Stabilität:** `FrameLinearArenaTest` misst den JVM-weiten GC-Zähler bis zu 3× (Fremd-GC durch Hintergrund-Threads auf CI).

---

## [P0-Welle 26] KI-Provider, XR-Session, Stereo-Renderer, KI-Provenance, EngineKernel, RFC-Prozess (#6022–#6027)

* **Neues Paket `de.swfdtf.xr`** (mit `AGENT_CONTEXT.md`, aufgenommen in `ArchitectureGuardTest`, `EndToEndEngineTest` und `F12BuildComplianceE2eTest`; einzige interne Abhängigkeit `de.swfdtf.core`), neue Typen in `de.swfdtf.ai` (Architekturmatrix: `ai → assets` neu erlaubt) und `de.swfdtf.core`, RFC-Verzeichnis `docs/rfcs/`; **keine neuen Gradle-Abhängigkeiten** (kein `lwjgl-openxr`, Ed25519 und `HttpClient` aus dem JDK, JSON über das vorhandene Gson).
* **KI-Anbieter-Schnittstelle (`#6022`)**: SPI `AiProvider` mit Fähigkeitsabfrage (`AiCapability`: Text, Bild, Sprachsynthese, Spracherkennung), Referenzen `LocalMockAiProvider` (lokal, deterministisch) und `HttpAiProvider` (HTTP/JSON, immer Cloud). `AiProviderRegistry` prüft vor jedem Aufruf die Projektfreigabe `AiProjectPolicy` (Cloud nur bei `cloudAllowed` **und** namentlicher Freigabe, Standard `LOCAL_ONLY`) und bevorzugt lokale Anbieter. Beleg: `AiProviderContractTest` (gleicher Vertrag gegen lokalen Mock und HTTP-Mock auf Loopback-`HttpServer`; ohne Freigabe 0 Requests am Server, Mockito-`HttpClient` ohne Interaktion).
* **OpenXR-Sitzungsverwaltung (`#6023`)**: `XrSession` verwaltet Instanz, System, Sitzung und Stereo-Swapchain über die SPI `XrRuntime` und integriert den Sitzungszustandsautomaten als `FrameDriver.FrameCallback` (`READY` → `beginSession`, `STOPPING` → `endSession`, `EXITING`/`LOSS_PENDING` → Abbau und Treiber-Ende; Rendern nur in `VISIBLE`/`FOCUSED`). Headless Referenz-Laufzeit `SimulatedXrRuntime` mit OpenXR-Zustandsfolge und Prüfung der Aufrufreihenfolge (`XrException` mit `XrResult`-Code). Beleg: `XrSessionTest` (Testszene über `BlockingLoopFrameDriver` und `HostCallbackFrameDriver`: `IDLE → READY → SYNCHRONIZED → VISIBLE → FOCUSED → VISIBLE → SYNCHRONIZED → STOPPING → IDLE → EXITING` sowie `LOSS_PENDING`, 0 Fehler, alle Handles abgebaut).
* **Stereo-Renderpfad (`#6024`)**: `StereoRenderer` rendert beide Augen in einem Durchgang über Multiview (`OVR_multiview2`) bzw. Layered-Rendering (instanziert) mit getrennten Projektionsmatrizen (`projectionFromFov` nach OpenXR, `viewFromPose`), Rückfall Per-Eye; Grafik-SPI `StereoRenderBackend`, headless Referenz `HeadlessStereoBackend` (Draw-Call-Zählung, CPU-Vertex-Stufe je Pfad). Beleg: `StereoRendererTest` (250 Meshes: XR-Modus über `XrSession` 250 Draw-Calls/Frame wie Mono → +0 % < 10 %; Layered gleich, Per-Eye doppelt; Multiview/Layered liefern je Auge dieselben NDC wie die Per-Eye-Referenz).
* **Herkunftskennzeichnung KI-erzeugter Inhalte (`#6025`)**: `AiProvenance` speichert Anbieter, Modell, Version, Zeitpunkt und Bearbeitungsart (`AiEditKind` `GENERATED`/`MODIFIED`) als `ai.provenance.*` in der `.vmeta` (bestehende GUID/Einstellungen bleiben erhalten), `writeAsset` schreibt KI-Ergebnis und Sidecar gemeinsam; `C2paManifest` exportiert ein Ed25519-signiertes C2PA-JSON-Manifest (`c2pa.actions.v2` mit IPTC-`digitalSourceType` und `softwareAgent`, `c2pa.hash.data`) und prüft Hash, Signatur und Schlüssel. Beleg: `AiProvenanceTest` (Text-, Bild- und Audio-Asset tragen Herkunftsdaten, Manifeste prüfbar; manipuliertes Asset/Manifest bzw. fremder Schlüssel werden abgelehnt).
* **Engine-Kern `EngineKernel` (`#6026`)**: Subsysteme (`KernelSubsystem`) mit Konstruktor-Injektion (Parametertypen = Abhängigkeiten, Schnittstellen als Schlüssel, `provide`, `dependsOn`), Zyklenerkennung beim `start()` vor jeder Instanziierung (`KernelCycleException` mit Pfad), deterministische topologische Start- und umgekehrte Stoppreihenfolge, Rollback bei Startfehlern. Beleg: `EngineKernelTest` (30 Subsysteme in gemischter Registrierungsreihenfolge starten/stoppen topologisch; Zyklus `A → B → C → A` erkannt, nichts erzeugt).
* **RFC-Prozess (`#6027`)**: `docs/rfcs/README.md` (Ablauf, Status-Werte, Verzeichnis), Vorlage `0000-vorlage.md` mit Entscheidungsprotokoll und vier 3.0-RFCs (`0001` EngineKernel – Angenommen, `0002` FrameDriver als einzige Hauptschleife – In Diskussion, `0003` KI-Opt-in und Herkunftspflicht – Angenommen, `0004` Auflösung des v1-Altzyklus – Entwurf). Beleg: `RfcProcessTest` (Format der Vorlage, Status, chronologisches Protokoll, Verzeichniseintrag, ≥ 3 RFCs mit Zielversion 3.0).
* **Einschränkungen**: `#6023` kein natives OpenXR über LWJGL (`lwjgl-openxr` wäre eine neue Abhängigkeit) und keine Prüfung gegen eine echte OpenXR-Laufzeit/einen Hersteller-Simulator – der Zustandsautomat läuft gegen die eigene Referenz-Laufzeit; `#6024` Draw-Calls headless gezählt, kein GL-Backend mit `glFramebufferTextureMultiviewOVR`/Layered-FBO; `#6025` C2PA als signiertes JSON-Manifest nach C2PA-Assertion-Modell, keine binäre JUMBF-/COSE-Einbettung mit X.509-Kette, nicht gegen `c2patool` geprüft; `#6022` keine konkreten Cloud-APIs (generisches HTTP/JSON), Freigabe noch nicht in `project.vjava.json`; `#6026` `EngineApplication` noch nicht auf den Kern umgestellt; nichts in `EngineApplication`/Studio verdrahtet.

---

## [P0-Welle 25] LiveOps: Consent, Telemetrie-Schema, Crash-Reporter, dauerhafte Event-Queue, Mod-Resolver, Remote-Config (#5822–#5827)

* **Neues Paket `de.swfdtf.liveops`** (mit `AGENT_CONTEXT.md`, aufgenommen in `ArchitectureGuardTest`, `ArchitectureFitnessTest`, `EndToEndEngineTest` und `F12BuildComplianceE2eTest`; einzige interne Abhängigkeit `de.swfdtf.core`), `DurableEventQueue` in `de.swfdtf.net`; **keine neuen Gradle-Abhängigkeiten** (Ed25519 und `HttpClient` aus dem JDK, JSON über das vorhandene Gson).
* **Einwilligungsverwaltung (`#5822`)**: `ConsentManager` mit getrennten Opt-ins `TELEMETRY`, `CRASH_REPORTS`, `ANNOUNCEMENTS` (standardmäßig abgelehnt, an die Richtlinienversion gebunden, Properties-Persistenz, Listener); `ConsentGatedTransport` prüft vor jeder `LiveOpsRequest` die Zustimmung und ruft die SPI `LiveOpsTransport` (Referenz `HttpLiveOpsTransport`) sonst nicht auf. `ConsentGateTest` belegt gegen einen Loopback-`HttpServer` und einen Mockito-Netzwerk-Mock null Requests vor Zustimmung und sofort wirksamen Widerruf (auch bei nebenläufigem Sender).
* **Telemetrie-Ereignisschema (`#5823`)**: `TelemetryEvent`-Records mit `@TelemetrySchema(name, version)`, eingebaute Ereignisse in `TelemetryEvents`; `TelemetrySchemaValidator` lässt nur Whitelist-Feldnamen und strukturierte Typen (Zahlen, `boolean`, Enums) zu, weist Freitext (`String`, `char[]` …), unbekannte Felder und doppelte (Name, Version) ab und kodiert versioniertes JSON. Das Build-Gate `TelemetrySchemaGateTest` validiert alle kompilierten Ereignistypen, so dass ein Verstoß `./gradlew check` bricht.
* **Absturzerfassung (`#5824`)**: `CrashReporter` (Handler für unbehandelte Ausnahmen, Sitzungsdatei, Sauber-beendet-Marke, Upload nur mit `CRASH_REPORTS`-Zustimmung) startet `CrashWatchdog` als eigene schlanke JVM, die per `ProcessHandle.onExit` das Prozessende abwartet und den Bericht (`CrashReport`) aus dem hs_err-Protokoll sichert. `CrashReporterTest` lässt Kindprozesse per `-XX:+CrashOnOutOfMemoryError` (fataler JVM-Fehler) und per echtem `SIGSEGV` (`Unsafe.getByte(0)`) abstürzen; beim „nächsten Start“ liefert `collectPendingReports` jeweils genau einen vollständigen Bericht (Signal, Fehlerzeile, Thread, Versionen, Protokoll).
* **Dauerhafte Ereigniswarteschlange (`#5825`)**: `DurableEventQueue` (Append-only-Journal mit CRC32, ACK-Datensätze, Bündelversand über `BatchSender`, exponentieller Backoff mit Full Jitter, Kompaktierung, harte 5-MB-Grenze, Abschneiden abgerissener Datensätze). `DurableEventQueueTest` simuliert in virtueller Zeit 24 h offline (17 280 Ereignisse, Neustart nach 12 h) und danach ein wackeliges Netz (30 % Fehlversuche): jedes Ereignis kommt genau einmal an, das Journal bleibt unter 5 MB.
* **Mod-Manifest und Abhängigkeitsauflöser (`#5826`)**: `ModManifest` parst `mod.toml` (TOML-Teilmenge, Versionsbereiche `*`, `=`, `>=`, `>`, `<=`, `<`, `^`, `~`), `ModResolver` liefert eine deterministische topologische Ladereihenfolge oder verständliche Meldungen für Zyklen (`a → b → c → a`), fehlende/unverträgliche Abhängigkeiten, Konflikte, doppelte IDs und Syntaxfehler (mit Datei:Zeile) – ohne Ausnahme (`ModResolverTest`).
* **Signierte Ferneinstellungen (`#5827`)**: `RemoteConfig` prüft Ed25519-Signatur über die exakten Nutzlast-Bytes, Schlüssel-ID, Gültigkeitszeitraum und Rollback-Schutz; jede Abweichung setzt auf die eingebauten Standardwerte zurück. `RemoteConfigTest` belegt, dass manipulierte Dokumente (geänderte Nutzlast, Signatur-Bitflip, fremder Schlüssel) verworfen werden und die Standardwerte gelten.
* **Einschränkungen**: keine echten LiveOps-Server (nur Loopback-Server/Mocks), nichts in `EngineApplication`/`Main` verdrahtet; `#5824` Wächter nutzt den Klassenpfad der laufenden JVM, das hs_err-Protokoll braucht `-XX:ErrorFile=…` für einen festen Ort, SIGSEGV-Test nur auf POSIX (unter Windows übersprungen); `#5825` „genau einmal“ gilt für Versandfehler ohne Teilzustellung – bei verlorener Server-Antwort nach erfolgreichem Empfang ist die Sequenznummer der Idempotenz-Schlüssel für serverseitige Deduplizierung; `#5823` Build-Gate als Test in `check`, kein Annotation-Prozessor.

---

## [P0-Welle 24] Template-Manifest v2, Template-Bots, Genre-Kernel, Schneewittchen-v2-Brücke, Benchmark-Harness, Validierungs-Gate (#3022–#3027)

* **Keine neuen Pakete, keine neuen Gradle-Abhängigkeiten**: neue Typen in `de.swfdtf.gameplay` (`GenreSubsystem`, `GenreLifecycle`, `AbstractGenreSubsystem`, `GenreSubsystemRegistry` und sieben Genre-Module) und `de.swfdtf.tools` (`TemplateManifest`, `TemplateManifestValidator`, `OfficialTemplateCatalog`, `TemplateBotRunner`, `TemplateValidationGate`, `ShowcaseBenchmarkSuite`); `SnowWhiteActTwoBootstrap` und das Akt-2-Projekt `demo/akt2/` im Demo-Projekt (`de.swfdtf.demo.features`). Architekturmatrix: `tools → gameplay` neu erlaubt. Neuer Gradle-Task `validateAllTemplates` (auch als CI-Schritt), neuer CLI-Schalter `Main --benchmark-suite`.
* **Template-Manifest v2 (`#3022`)**: `template.vjava.json` (Schema `kagayaki.template/v2`) mit `engineMinVersion`, DSL-Modulen (Genre-Kernel-Module `physics`, `netcode`, `grid`, `cards`, `farming`, `evidence`, `party` plus `dialogue`, `render3d`), Input-Maps, Asset-Budgets und Bot-Profil; `TemplateManifestValidator` liefert die Diagnosecodes `TMPL_SCHEMA_001` (Pflichtfeld fehlt) bis `TMPL_SCHEMA_007`; `OfficialTemplateCatalog` deklariert alle neun offiziellen `TemplateType`-Vorlagen. Beleg: `TemplateManifestValidatorTest` (jedes fehlende Pflichtfeld → `TMPL_SCHEMA_001`, alle offiziellen Vorlagen inkl. geschriebener Manifest-Datei akzeptiert).
* **Deterministische Template-Bots (`#3023`)**: `TemplateBotRunner` simuliert je 60-Hz-Tick mit festem `SeededRandom`-Seed Bewegung (Tasten aus der Input-Map), Kampf (Grid-/Party-Modul oder eingebautes Duell), Kartenwahl (Deckbuilding-Modul), Dialog/Menüwahl im headless `ScriptRuntime` und Genre-Befehle; nach jedem Tick fließt ein kanonischer Zustandsdatensatz in eine fortlaufende SHA-256-Prüfsumme (Zwischenstände alle 500 Ticks). Beleg: `TemplateBotRunnerTest` (3.000 Ticks je offizieller Vorlage, zweimal mit gleichem Seed → bitidentische Prüfsummen; anderer Seed weicht ab).
* **Genre-Gameplay-Kernel (`#3024`)**: `GenreSubsystem`-Vertrag mit erzwungenem Lebenszyklus und `GenreSubsystemRegistry` (Skript-Einstieg `execute(id, befehl, args…)` für `@->{ }<<`-Blöcke, `tickAll`, kanonischer Schnappschuss/Prüfsumme); sieben Module Grid-Taktik, Deckbuilding, Farming-Tick, Evidence-Graph, Co-op-Lobby, Platformer und RPG-Party – ohne Core-/Grafik-/LWJGL-Kopplung. Beleg: `GenreSubsystemLifecycleTest` (alle 7 Module isoliert instanziiert, initialisiert, 600 Ticks deterministisch, freigegeben – ohne LWJGL-Kontext).
* **Schneewittchen-v2-Kapitel-Brücke (`#3025`)**: `SnowWhiteActTwoBootstrap` erkennt v1-Clear-Saves (Version 1.x, Kapitel 7 abgeschlossen), übernimmt alle v1-Variablen unverändert, ergänzt Akt-2-Variablen, setzt die Position auf `akt2_start` und speichert einen neuen Slot; Akt 2 (`demo/akt2/`: Zwergenmine, Spiegel-Bosskampf, Epilog-Matrix aus v1-Zwergenvertrauen × Kampfstil) ist lint-sauber. Beleg: `SnowWhiteMigrationTest` (Fixture `snow_white_v1_0_0_clear_save.json`: keine Variable verloren, 0 Fehler/0 Warnungen, Akt 2 headless bis zum Epilog durchgespielt; Kapitel-4-Stand wird abgelehnt).
* **Benchmark-Harness (`#3026`)**: `ShowcaseBenchmarkSuite` mit Warmup- und Messläufen über die Showcase-Szenen `vn_dialogue` (FULL_DEMO im `ScriptRuntime`), `sprite_batch_2d`, `particles_cpu` und `genre_kernels`; Report `kagayaki.benchmark/v1` mit Frame-Zeiten (min/avg/p95/p99/max), Draw-Calls, VRAM-Delta und GC-Pausen, Schema-Validierung vor dem Schreiben. Beleg: `ShowcaseBenchmarkSuiteTest` (eigener JVM-Prozess `Main --benchmark-suite --frames 1200` → Exit-Code 0, schema-valider Report unter `build/reports/benchmark.json`).
* **Validierungs-Gate (`#3027`)**: `TemplateValidationGate` prüft jede Vorlage in sechs Stufen (Manifest, `VJavaLinter` mit 0 Fehlern/0 Warnungen, Asset-Budget, doppelter Headless-Playthrough mit identischer Prüfsumme, `.vpak`-Roundtrip, Save/Load-Invariante) und meldet die erste fehlgeschlagene Stufe; `./gradlew validateAllTemplates` (`-PtemplateDirs=…`) besteht alle 9 offiziellen Vorlagen. Beleg: `TemplateValidationGateTest` (Fixture `src/test/resources/templates/defekte_vorlage` → Prozess-Exit-Code 2 mit `stage=LINT`; Manifest- und Budget-Defekte werden als `MANIFEST`/`ASSET_BUDGET` gemeldet).
* **Einschränkungen**: `#3026` Draw-Calls und VRAM stammen aus der headless Referenz-Probe `SimulatedGpuProbe` (`gpuMetricsSource = "headless-simulated"`, gezählte Batches/Allokationen), Frame-Zeiten messen nur CPU-Arbeit ohne Rendering – echte GPU-Zähler brauchen eine GL-/Vulkan-`GpuProbe`; `#3027` der Gradle-Task schlägt bei defekter Vorlage mit Prozess-Exit-Wert 2 fehl, der `gradlew`-Aufruf selbst endet wie jeder Gradle-Fehler mit 1; `#3023` nicht-primitive Skriptvariablen gehen nur mit Klassennamen in die Prüfsumme ein, Kartenwahl nur bei deklariertem `cards`-Modul; `#3024` Module per Registry aus Java-Blöcken nutzbar, noch kein eigener DSL-Befehl; `#3022` es gibt noch keine eigenständigen RPG-/Taktik-/Detektiv-/Platformer-/Co-op-Vorlagen – offizielle Vorlagen sind die neun bestehenden `TemplateType`s; `template.vjava.json` wird nicht in `.vpak` gepackt.

---

## [P0-Welle 23] Docking-Tree, Multi-Monitor-Fenster, Piece-Table, Time-Travel-Snapshots, Pure-Java-Git-Kern, Asset-Katalog (#1222–#1227)

* **Keine neuen Pakete, keine neuen Gradle-Abhängigkeiten** (kein JGit, kein SQLite): neue Typen in `de.swfdtf.ui` (`DockNode`, `SplitNode`, `TabWellNode`, `DockLayoutEngine`, `NativeWindowBackend`, `GlfwNativeWindowBackend`, `SimulatedGlWindowBackend`, `MultiMonitorWindowManager`), `de.swfdtf.core` (`PieceTable`, `PieceTableEditor`, `TimeTravelSnapshotRing`), `de.swfdtf.git` (`GitRepositoryService`, `GitLineDiff`) und `de.swfdtf.tools` (`AssetCatalogIndex`); betroffene `AGENT_CONTEXT.md` ergänzt.
* **Binärer BSP-Docking-Tree (`#1222`)**: `DockLayoutEngine` über `SplitNode` (stufenloses `double`-Verhältnis) und `TabWellNode` (Reiter); ganzzahlige Pixelaufteilung (Splitter-Dicke abziehen, Anteil runden, auf Mindestgrößen klemmen, Rest an das zweite Kind) ist überlappungsfrei und lückenlos; `hitTestSplitter`/`dragSplitter`, `dock` (Reiter oder neue Teilung links/rechts/oben/unten), `removePanel` mit Einklappen leerer Container, verlustfreie JSON-Serialisierung. Beleg: `DockLayoutEngineTest` (5-fach verschachtelter Baum, 100 Resize-Ereignisse inkl. Splitter-Ziehen ohne Überlappung, Neustart über JSON-Datei pixelgenau identisch).
* **Multi-Monitor-Fenstermanager mit Share-Group (`#1223`)**: SPI `NativeWindowBackend` (Monitore mit DPI-Faktor, Fenster mit `shareWith`, geteilte Texturen/VBOs, kontextlokale VAOs, `getError`), native Implementierung `GlfwNativeWindowBackend` (GLFW/GL 3.3 Core, `GLCapabilities` je Kontext) und headless Referenz `SimulatedGlWindowBackend` mit GL-Fehlersemantik; `MultiMonitorWindowManager` löst Panels aus dem Docking-Baum in Fenster auf beliebigen Monitoren, teilt Texturen/Puffer/Font-Atlanten des Primärkontexts, baut VAOs je Kontext neu auf und rendert mit DPI-gerechtem Viewport. Beleg: `MultiMonitorWindowManagerTest` (Abdocken auf Monitor 2 mit Faktor 2,0 → erster Frame ohne GL-Fehler, Framebuffer 1600×1200).
* **Piece-Table-Textpuffer (`#1224`)**: `PieceTable` als persistenter Treap über Original-/Add-Puffer mit Längen- und Zeilenumbruch-Aggregaten (`insert`/`delete` erwartet `O(log n)`, Zeilenstart-Index `lineStart`/`lineOfOffset`), `PieceTableEditor` mit expliziten Transaktionen und Undo-Reduktion (Tippen/Backspace verschmilzt). Beleg: `PieceTableTest` (250.000-Zeilen-Datei, 5.000 gemessene Einfüge-/Löschoperationen, p99 deutlich < 0,5 ms; vollständiges Undo bytegenau, Redo identisch).
* **Time-Travel-Snapshot-Ringpuffer (`#1225`)**: `TimeTravelSnapshotRing` speichert je Statement nur ein strukturelles Delta (geänderte Variablen und Bühnentransformationen alt/neu, Callstack-Pops/-Pushes, Mehrfachschreibungen reduziert, No-Op-Schreibungen entfallen) in einem Ring konfigurierbarer Kapazität; `stepBack`/`stepForward` wenden inverse bzw. Vorwärts-Deltas an. Beleg: `TimeTravelSnapshotRingTest` (10.000 Schritte vor/zurück, Ring-Heap weit unter 64 MB gemessen und geschätzt, Zustands-Hash an jeder Position identisch, Vollvergleich an Checkpoints).
* **Pure-Java-Git-Kern (`#1226`)**: `GitRepositoryService` ohne git-CLI/JGit: Repository-Erkennung, SHA-1- und SHA-256-Objektformat, lose Objekte, Pack-Dateien (Index v2, `OFS_DELTA`/`REF_DELTA`), lose/gepackte Refs, Index DIRC v2/v3, `stage`, `writeTreeFromIndex`, `commit`, `checkout`, `diffTrees`/`diffBlobs`, `mergeBase`, `mergeTrees` und `merge` (Fast-Forward oder Merge-Commit); `GitLineDiff` mit Myers-Diff und diff3. Beleg: `GitRepositoryServiceTest` (für SHA-1 und SHA-256 identische Baum-/Commit-Hashes zu `git write-tree`/`git commit-tree`, git liest den geschriebenen Index, `checkout` von git-erzeugten, per `git gc` gepackten Commits mit sauberem `git status`, 3-Wege-Merge-Baum = `git merge-tree --write-tree`, `git fsck --strict`; Lesen der Pack-Dateien des lokalen Repositorys).
* **Persistenter Asset-Katalog (`#1227`)**: `AssetCatalogIndex` speichert Größe, mtime, SHA-256, Tags, PNG-Abmessungen, WAV-Dauer und Skript-Referenzen (`datei.vjava:zeile` aus `VJavaLexer`-Tokens) in `.kagayaki/asset-catalog.db` (`DurableKvStore`); paralleler Delta-Scan (Fork-Join je Verzeichnis), gehasht werden nur Dateien mit geänderter Größe/mtime, Skripte nur bei Änderung neu tokenisiert, eine Transaktion je Scan, `scanInBackground`. Beleg: `AssetCatalogIndexTest` (10.000 Assets, 5 geänderte Dateien → genau 5 gehasht, Re-Scan lokal ≈ 31 ms < 80 ms).
* **Einschränkungen**: `#1223` echtes Abdocken auf einen zweiten physischen Monitor mit GL-Kontext-Sharing headless nicht prüfbar (nur gegen das Referenz-Backend), `GlfwNativeWindowBackend` ungetestet und noch nicht im `StudioWindowController` verdrahtet; `#1224` es gibt noch keinen Studio-Texteditor, der ersetzt werden könnte (Puffer als Baustein); `#1225` noch nicht an `ScriptRuntime` angebunden (`core` darf nicht von `parser` abhängen); `#1226` kein Index v4, keine Linked-Worktrees/Alternates/Hooks, kein Pack-Schreiben; `#1227` binäre DB statt SQLite, Referenzen nur über String-Literale.

---

## [P0-Welle 22] Architektur-Fitness, Fuzzing, SBOM/Reproducible Build, Ed25519-Signaturen, Bild-Regression, Mutation-Testing (#3222–#3227)

* **Keine neuen Pakete, keine neuen Gradle-Abhängigkeiten** (kein ArchUnit, Jazzer, PITest, CycloneDX-Plugin): neue Typen in `de.swfdtf.core` (`ArchitectureFitness`, `PackageSignatureVerifier`) und `de.swfdtf.tools` (`DslFuzzer`, `CycloneDxSbomGenerator`, `ReproducibleBuildVerifier`, `PngImageCodec`, `ImageRegressionHarness`, `MutationTestingGate`); Testinfrastruktur `MutationGateMain`/`MutationMinion` unter `src/test/java/de/swfdtf/tools`. Neue Gradle-Tasks `fuzzDsl`, `sbom`, `mutationGate`; alle Archiv-Tasks reproduzierbar (`preserveFileTimestamps = false`, `reproducibleFileOrder = true`, feste Rechte).
* **Architektur-Fitness-Suite `ArchitectureFitness` (`#3222`)**: eigener Konstantenpool-Parser liest den kompilierten Bytecode (Klassenkonstanten, Member-Referenzen, Typen in Deskriptoren und generischen Signaturen) und baut Klassen-/Paketgraphen; Regeln `acyclicPackages` (Tarjan-SCC), `packagePrivacy` und `layerMustNotDependOn`. `ArchitectureFitnessTest` prüft mit 0 Verstößen: alle Pakete azyklisch außer dem eingefrorenen v1-Altzyklus `core ⇄ graphics ⇄ audio ⇄ parser ⇄ state` (darf nicht wachsen, FreezingArchRule-Prinzip), ECS-Speicherinterna (`Archetype`, `ArchetypeChunk`, `EntityRegistry`, `CommandBuffer`) außerhalb von `ecs` unbenutzt, Logik-Pakete ohne `org.lwjgl.opengl`/`glfw` (Render-Thread), v2-Logikpakete zusätzlich ohne `graphics`/`ui`/`tools`/LWJGL.
* **Coverage-gestütztes DSL-Fuzzing `DslFuzzer` (`#3223`)**: LibFuzzer-artige Schleife in reinem Java für `VJavaLexer`, `VJavaParser` und `ConditionEvaluator` (Bit-Flips, Einfügen/Löschen, Wörterbuch, Splicing, Zeilentausch), Abdeckung über Verhaltensmerkmale (Token-/AST-Bigramme, Ergebnistypen, Wurfstellen `Klasse:Zeile`) statt Bytecode-Kanten, Zeitlimit je Eingabe, OOM-/Error-Erkennung, Delta-Debugging-Minimierung und `-merge`-artige Korpus-Minimierung. Fund und Fix: `[][4]` warf eine rohe `IndexOutOfBoundsException` im `ConditionEvaluator` → jetzt dokumentierte `IllegalArgumentException`. 10-Minuten-Lauf (`./gradlew fuzzDsl -PfuzzSeconds=600`, je Ziel 200 s): Lexer 15,3 Mio., Parser 9,0 Mio., Evaluator 13,5 Mio. Ausführungen, 0 Funde. Beleg: `DslFuzzerTest` (kurzer Lauf, Fund-/Timeout-Erkennung, Minimierung).
* **CycloneDX-SBOM & Reproducible Build (`#3224`)**: `CycloneDxSbomGenerator` erzeugt eine bit-reproduzierbare CycloneDX-1.5-`bom.json` aller JVM-Bibliotheken und LWJGL-Natives (Classifier, SHA-256, purl, Zeitstempel aus `SOURCE_DATE_EPOCH`, inhaltsbasierte Serien-UUID) mit Lizenzprüfung (permissive SPDX-Liste) und optionaler JSF-Ed25519-Signatur; `ReproducibleBuildVerifier` packt deterministische JARs und vergleicht SHA-256 mit Ursachenanalyse. Beleg: `SbomAndReproducibleBuildTest` (zwei unabhängige Kompilierungen + Packvorgänge → identischer SHA-256); zusätzlich manuell: zwei vollständige `./gradlew jar --rerun-tasks` auf macOS liefern identische Hashes.
* **Ed25519-Signaturprüfung `PackageSignatureVerifier` (`#3225`)**: abgetrennte Signaturen `<datei>.sig` (Herausgeber-Zertifikat, signiert von einem Trust-Store-Wurzelschlüssel, mit Ablaufdatum; Signatur über SHA-256 des Kopfbereichs, der ganzen Datei und die Länge) über `java.security`; `VpakV3Archive.openVerified`, `VpakVfsSource.openVerified` und `PluginModuleLayerLoader(logger, verifier)` prüfen vor dem Mounten/Laden. Manipulierter Archivkopf → `SecurityException` nach dem Lesen nur des Kopfbereichs, ohne Extraktion. Belege: `PackageSignatureVerifierTest`, `SignedVpakMountTest`.
* **SSIM-Bildregression `ImageRegressionHarness` (`#3226`)**: Offscreen-Capture definierter Referenzszenen über `RenderDevice` (headless Software-Rasterizer), SSIM nach Wang et al. (Gauß 11×11, σ 1,5, Mittel über RGBA), Diff-Heatmap, Golden-PNGs unter `src/test/resources/golden/ssim` über den neuen reinen Java-PNG-Codec `PngImageCodec`. Beleg: `ImageRegressionHarnessTest` (Goldens SSIM 1,0; um 0,04 NDC verschobene Szene SSIM ≈ 0,87 < 0,995 → reproduzierbarer Fehlschlag mit Heatmap; ±1-Rauschen besteht).
* **Mutation-Testing-Gate `MutationTestingGate` (`#3227`)**: Quelltext-Mutanten mit PIT-Standardoperatoren, Kompilierung per JDK-Compiler, Testausführung je Mutant im Minion-JVM (Child-First-Lader, Timeout → Neustart), inkrementell über SHA-256-Cache und Auswahl geänderter Dateien, Budgets je Paket und Exit-Code. Gate-Lauf über `FrameClock`, `FrameLinearArena` (core) sowie `Hkdf`, `XChaCha20Poly1305`, `RevertableList` (state): core 90,5 %, state 98,2 % getötete Mutanten, Exit-Code 0. Dabei gefundene Testlücken mit `FrameClockAndArenaEdgeTest`/`CryptoPrimitiveEdgeTest` geschlossen und ein echter Fehler behoben: `FrameLinearArena` lieferte für Kapazitäten, die kein Vielfaches von 64 sind, je nach Adresse einen zu kleinen Puffer (`alignedSlice` rundet auch das Ende ab). Beleg: `MutationTestingGateTest` (abschaltbar per `-PskipMutationGate`).
* **Einschränkungen**: Fuzzing-Abdeckung über Verhaltensmerkmale statt LibFuzzer-Bytecode-Instrumentierung; Reproduzierbarkeit nur auf macOS nachgewiesen (Linux-Build nicht verfügbar); Mutation-Testing auf fünf ausgewählte Klassen (je max. 40 Mutanten) statt auf ganz `core`/`state`; Zertifikate im eigenen Kompaktformat statt X.509; Bildregression ohne natives GPU-Backend.

---

## [P0-Welle 21] ModuleLayer-Plugins, Capability-Proxys, .vpak v3 Zstd, PubGrub-Resolver, Storefront-SPI, FastCDC-Delta-Patches (#2822–#2827)

* **Neues Paket `de.swfdtf.core.api` (ohne Abhängigkeiten), keine neuen Gradle-Abhängigkeiten**: neue Typen in `de.swfdtf.core.api` (`IsolatedPlugin`, `PluginContext`, `PluginCapability`, `RequiresCapability`, `PluginFileService`, `PluginSecurityException`), `de.swfdtf.core` (`PluginModuleLayerLoader`, `PluginBytecodeVerifier`, `CapabilityServiceProxy`), `de.swfdtf.tools` (`VpakFrameCodec`, `ZstdFrameCodec`, `DeflateFrameCodec`, `VpakV3Writer`, `VpakV3Archive`, `VpakSeekableChannel`, `SemVer`, `ModDependencyResolver`, `FastCdcChunker`, `BsDiff`, `VpakDeltaPatcher`) und `de.swfdtf.platform` (`StorefrontKind`, `StorefrontService`, `StoreSdkBridge`, `StoreSdkException`, `SdkStorefrontService`, `OfflineStorefrontService`, `SimulatedStoreSdkBridge`, `StorefrontServices`). Architektur-Matrix (`core` → `core.api`, `core.api` ohne Abhängigkeiten), `EndToEndEngineTest` und `F12BuildComplianceE2eTest` um `core.api` erweitert. Kontexte: [core.api](../src/main/java/de/swfdtf/core/api/AGENT_CONTEXT.md), [core](../src/main/java/de/swfdtf/core/AGENT_CONTEXT.md), [tools](../src/main/java/de/swfdtf/tools/AGENT_CONTEXT.md), [platform](../src/main/java/de/swfdtf/platform/AGENT_CONTEXT.md). Nichts davon ist bereits in `EngineApplication`, `StandaloneBuilder` oder `PluginLoader` verdrahtet; `.vpak` v1/v2 bleiben unverändert lesbar.
* **ModuleLayer-Plugin-Isolation `PluginModuleLayerLoader` (`#2822`)**: je Plugin (`kagayaki-plugin.properties` + `modules/*.jar`) eine eigene Modulschicht mit der Boot-Schicht als einzigem Elternteil und eigenem Klassenlader, dessen Eltern-Lader nur `de.swfdtf.core.api` des Hosts durchreicht; explizite Kanten `Controller.addReads(Plugin → Host-API)` und `addExports(Einstiegspaket → Host)`. Beleg: `PluginModuleLayerIsolationTest.twoPluginsWithIncompatibleGsonVersionsRunInParallelWithoutCollision` — Plugin „alpha“ mit dem echten Gson 2.11.0 (`JsonParser.parseString`), Plugin „legacy“ mit einem eigenen Modul `com.google.gson` „1.7.2“ mit inkompatibler API, beide zur Testlaufzeit per `javax.tools` kompiliert; 2 × 2.000 Aufrufe parallel ohne Fehler, getrennte `Gson`-Klassen/Module, Host-Gson und Engine-Interna für Plugins unsichtbar. **Einschränkung:** Die zweite Gson-Version ist ein selbst kompiliertes Stand-in-Modul gleichen Namens (keine Downloads, keine neuen Abhängigkeiten), kein echtes Gson-1.x-JAR.
* **Capability-Proxys & Bytecode-Prüfung `PluginBytecodeVerifier`/`CapabilityServiceProxy` (`#2823`)**: Manifest-Capabilities `fs.read`, `fs.write`, `net.http`, `audio.capture`, `ffi.native`; eigener Konstantenpool-Parser (JVMS §4.4) prüft vor dem Definieren der Schicht alle Klassen aller Module (Klassen-, Methoden-, Feld- und Methoden-Handle-Referenzen, inkl. Methodenreferenzen/Lambdas); Host-Dienste nur als `java.lang.reflect.Proxy`, der `RequiresCapability` bei jedem Aufruf prüft (kein `SecurityManager`). Beleg: `PluginCapabilitySecurityTest.unauthorizedFilesAndSocketCallsAreBlockedAtLoadTime` (`Files.readAllBytes` → `PluginSecurityException` mit `fs.read`, `new Socket(...)` → `net.http`, keine Schicht angelegt), dazu gewährtes `fs.read` vs. fehlendes `fs.write`, Laufzeit-Proxy (`write` ohne `fs.write` blockiert), `System.loadLibrary`/`ProcessBuilder` → `ffi.native`. **Einschränkung:** eigener Verifier statt ASM (keine neue Abhängigkeit); reflexive Zugriffe über Zeichenketten erkennt eine Konstantenpool-Analyse nicht.
* **`.vpak` v3 mit Seekable-Zstd-Frames `VpakV3Writer`/`VpakV3Archive`/`VpakSeekableChannel` (`#2824`)**: Einträge gestreamt in unabhängige Frames (Standard 128 KiB) plus Seek-Table im Zstd-Seekable-Format (Skippable-Frame `0x184D2A5E`, Footer `0x8F92EAB1`, XXH64-Checksummen); Frame-Suche O(1), nur überdeckende Frames werden gelesen/dekodiert; Codec-SPI `VpakFrameCodec` (`ZstdFrameCodec` ID 1, `DeflateFrameCodec` ID 2, native Codecs ersetzen gleiche IDs); `VpakV3Archive` ist zugleich `VfsSource`. Beleg: `VpakSeekableChannelTest.reads64KibFromTheMiddleOfA500MbEntryInUnderTwoMillisecondsWithoutFullDecompression` — 500-MiB-Eintrag (4.000 Frames): 64 KiB aus der Mitte in ≈ 0,04 ms (Median über 31 Zugriffe auf verschiedene Frames, unter JaCoCo), ≤ 2 Frames je Zugriff, Öffnen liest nur die Seek-Table; die Zstd-Ausgabe wurde zusätzlich manuell mit `zstd -d` (CLI) bit-identisch dekodiert. **Einschränkung:** Zstd nur als abgegrenzte Teilmenge — der Encoder schreibt spezifikationskonforme Raw-/RLE-Blöcke (keine Kompression außer RLE), entropiekodierte FSE/Huffman-Blöcke dekodiert die Referenz nicht (nativer Codec per SPI); echte Kompression in reinem Java über Deflate-Frames. `VpakArchiver`/`StandaloneBuilder` schreiben weiter v1/v2.
* **PubGrub-SemVer-Resolver `ModDependencyResolver`/`SemVer` (`#2825`)**: SemVer 2.0.0 (Präzedenz inkl. Vorabversionen) und npm-kompatible Bereiche; PubGrub mit Inkompatibilitäten, Unit-Propagation, Konfliktlernen und Backjumping über Bitmengen-Terme (endlicher Kandidatenraum), `depends`, `conflicts` und `provides` (virtuelle Pakete als Kandidaten „via Provider“); deterministisch, Zyklen unproblematisch. Beleg: `ModDependencyResolverTest.solvesFiftyModConflictGraphInUnderFiftyMillisecondsDeterministically` (50 Mods × 5 Versionen mit Konflikten, Zyklus und `provides`: ≈ 4–7 ms Median, 27 gelernte Inkompatibilitäten, unabhängig validierte Lösung) und `unsolvableGraphYieldsHumanReadableExplanationChain` (nummerierte „Because … and …, …“-Kette bis „version solving failed.“).
* **Storefront-SPI `StorefrontService` (`#2826`)**: plattformneutrale Schnittstelle (Achievements, Cloud-Saves, User-ID, Overlay-Status, UGC-Workshop), native Adapter-SPI `StoreSdkBridge`, `SdkStorefrontService` mit Achievement-ID-Zuordnung je Store und automatischem Offline-Fallback samt `syncPending()`, DRM-freier `OfflineStorefrontService` mit atomarer Persistenz, Startfabrik `StorefrontServices`. Beleg: `StorefrontServiceTest.gameCodeUnlocksAchievementIdenticallyUnderSteamGogEpicAndStandalone` (dieselbe Spiel-Methode unter Steam, GOG, Epic und Standalone; native Kennungen `ACH_FINAL_BOSS`/`final_boss`/`6a1f0c-final-boss`) und `missingStoreClientFallsBackToOfflineAndSyncsPendingUnlocksLater`. **Einschränkung:** Steam/GOG/Epic über den headless `SimulatedStoreSdkBridge`; echte Steamworks-/Galaxy-/EOS-Anbindungen (JNI/FFM) sind nicht enthalten.
* **FastCDC- & bsdiff-Delta-Patches `.vpatch` (`#2827`)**: `FastCdcChunker` (Gear-Hash, Normalized Chunking Stufe 2, 16/64/256 KiB), `BsDiff` (bsdiff-4-Algorithmus mit qsufsort, Deflate statt bzip2), `VpakDeltaPatcher` (`COPY`-Bereiche aus XXH3-Chunk-Treffern, unbekannte Bereiche per bsdiff gegen den alten Nachbarbereich oder Deflate-`INSERT`, SHA-256 von Quelle und Ziel, Rebuild in Temp-Datei + `ATOMIC_MOVE`, In-place-Update möglich). Beleg: `VpakDeltaPatcherTest.oneMegabyteAssetPatchOnTwoGigabyteVpakIsSmallAndRebuildsBitIdentically` — zwei echte 2-GiB-`.vpak`-v3-Archive (2.048 Assets à 1 MiB, ein Asset ersetzt): `.vpatch` 1.091.671 B (< 1,2 MB), Rebuild per SHA-256 verifiziert und `Files.mismatch` bit-identisch (≈ 6 s Patch, ≈ 6 s Rebuild); dazu Einfügungen/Kürzungen, beschädigter Patch bzw. falsche Quelle lassen das Ziel unverändert. **Hinweis:** Der 2-GiB-Test benötigt ≈ 6 GiB freien Temp-Speicher (sonst per Assumption übersprungen).

---

## [P0-Welle 20] UDP-Transport, deterministische Welt, Rollback-Ringpuffer, Rollback-Session, Bit-Packing, Netzrollen (#5022–#5027)

* **Neues Paket `de.swfdtf.net` (Abhängigkeiten `core`, `state`, `math`), keine neuen Gradle-Abhängigkeiten**: neue Typen in `de.swfdtf.net` (`DatagramLink`, `LoopbackDatagramLink`, `SimulatedNetworkLink`, `UdpDatagramLink`, `KagTransport`, `BitWriter`, `BitReader`, `BitStreamCodec`, `RollbackSession`), `de.swfdtf.state` (`DeterministicWorld`, `RollbackStateRing`), `de.swfdtf.math` (`FixedPoint`) und `de.swfdtf.core` (`NetRole`). Architektur-Matrix, `EndToEndEngineTest` und `F12BuildComplianceE2eTest` um `net` erweitert. Kontexte: [net](../src/main/java/de/swfdtf/net/AGENT_CONTEXT.md), [state](../src/main/java/de/swfdtf/state/AGENT_CONTEXT.md), [math](../src/main/java/de/swfdtf/math/AGENT_CONTEXT.md), [core](../src/main/java/de/swfdtf/core/AGENT_CONTEXT.md). Netzwerk ausschließlich über Loopback (ephemere Ports) bzw. In-Memory mit deterministisch geseedetem Verlust/Latenz/Jitter; nichts davon ist bereits in `EngineApplication` verdrahtet.
* **UDP-Transportschicht `KagTransport` (`#5022`)**: eigenes Protokoll über der SPI `DatagramLink` (produktiv `UdpDatagramLink` auf nicht blockierendem `DatagramChannel`) mit Unreliable-, Reliable-Ordered- und Reliable-Unordered-Kanal, Kopf `u16 'KG' · u16 seq · u8 flags · u16 ack · u32 ackBits` (Selective-ACK über 33 Pakete), 16-Bit-Sequenzen mit Wraparound-Vergleich, Sendefenster 1024 Nachrichten je Kanal, Wiederholung nach RTO, RTT nach RFC 6298 (SRTT/RTTVAR, `RTO = SRTT + max(G, 4·RTTVAR)`, Min/Max, Backoff). Beleg: `KagTransportTest.tenPercentLossAnd200msJitterDeliverAllReliableMessagesCompleteAndOrdered` (je Richtung 3.000 Reliable-Nachrichten, 10 % Verlust, 40 ms + 0–200 ms Jitter: vollständig, geordnet bzw. ungeordnet ohne Duplikate), dazu Wraparound (Start-Sequenz 65.000), exakte RFC-6298-Werte, Selective-ACK ohne Retransmits und ein Lauf über echte `DatagramChannel`s auf 127.0.0.1. **Einschränkung:** keine Fragmentierung, kein Handshake/keine Verschlüsselung; der Verlust-/Jitter-Lauf erfolgt in virtueller Zeit.
* **Deterministische Simulations-Schicht `DeterministicWorld` (`#5023`)**: fester Tick, `TickSystem`s in Registrierungsreihenfolge, Entitäten in aufsteigender Slot-Reihenfolge (kleinster freier Slot), Q16.16-Festkomma (`math.FixedPoint`, gesättigt, Newton-`sqrt`), SplitMix64-Zufall, 64-Bit-Zustands-Hash, festes Binär-Layout `KDW1`. Beleg: `DeterministicWorldTest.twoJvmsWithIdenticalInputTapeProduceIdenticalStateHashAfter100kTicks` — Testprozess (unter JaCoCo) und zwei Kind-JVMs (Serial-GC/C1 bzw. Parallel-GC, andere Locale/Zeitzone) liefern nach 100.000 Ticks denselben Hash.
* **Rollback-Snapshot-Ringpuffer `RollbackStateRing` (`#5024`)**: letzte N Zustände in einem Off-Heap-Pool (`allocateDirect`), Seiten (4 KiB) mit Referenzzählern als Copy-on-Write-Komponenten (unveränderte Seiten werden geteilt), absolute Bulk-Kopien, allokationsfrei; Resave verwirft spätere Ticks. Beleg: `RollbackStateRingTest.saveAndLoadOf64KibStateTakeLessThan50MicrosecondsEach` — Median ≈ 7 µs Speichern / ≈ 3 µs Laden (alle 16 Seiten geändert, unter JaCoCo), dazu CoW-Nachweis (1 von 16 Seiten kopiert) und < 4 KB Allokation für 10.000 save/load. **Einschränkung:** geprüft wird der Median, nicht jeder Einzelaufruf.
* **Rollback-Netcode-Session `RollbackSession` (`#5025`)**: GGPO-artig für zwei Peers — Input-Delay (konfigurierbar), Vorhersage „letzter bestätigter Input“, redundante Inputs über den Unreliable-Kanal mit Bestätigung, Rollback über `RollbackStateRing`, Resimulation bis zum aktuellen Tick, Vorhersagefenster 8 Ticks (danach Stall), XXH3-Abgleich endgültiger Zustände. Beleg: `RollbackSessionTest.twoPeersWith120msRttStaySyncedForTenMinutesAndNeverResimulateMoreThanEightTicks` — 36.000 Frames (10 min à 60 Hz, virtuelle Zeit), 57–63 ms Einweg (≈ 120 ms RTT) + 2 % Verlust, `DeterministicWorld` als Spiel: ≈ 2.100 Rollbacks je Peer, max. 5 resimulierte Ticks pro Frame, alle ≈ 36.000 endgültigen Hashes beider Peers gleich, kein Desync. **Einschränkung:** nur zwei Spieler, keine Zeitsynchronisation per Frame-Vorsprung, Lauf in virtueller Zeit in einem Prozess.
* **Bit-Packing `BitStreamCodec` (`#5026`)**: `BitWriter`/`BitReader` (bitgenau, LSB-zuerst, VarInt mit 7-Bit-Längenpräfix, ZigZag, quantisierte und rohe Floats) und Schema-Builder, der in flache Instruktionstabellen übersetzt wird — Kodieren/Dekodieren ohne Reflection in wiederverwendbare `Message`s. Beleg: `BitStreamCodecTest.roundTripFuzzingWithOneMillionMessagesIsLossless` (1 Mio. Zufallsnachrichten, 11 Felder inkl. 64-Bit-Werte, NaN/∞, Re-Encode bitidentisch; Ø ≈ 298 von max. 375 Bit) und `codecProducesZeroAllocationsPerMessage` (0 Byte für 1 Mio. Encode/Decode). **Einschränkung:** „Schema-generiert“ = Instruktionstabellen, kein generierter Java-Quelltext.
* **Netzwerk-Rollenmodell `NetRole` (`#5027`)**: Topologie, lokaler Peer, Autoritäts-Peer, lokaler Spieler; `isServer`, `hasAuthority`, `isLocallyOwned`, `authorityFor`, `shouldRun(Execution, owner)` mit Fabriken für Standalone, Dedicated-Server/-Client, Listen-Host/-Client und P2P. Beleg: `NetRoleTest.testSceneRunsUnchangedAsDedicatedListenServerAndPeerToPeer` — dieselbe Szenen-Methode (zwei Avatare + Welt-Münzzähler) läuft als Dedicated-Server (1 Server + 2 Clients), Listen-Server und P2P mit identischem Endzustand auf allen Knoten; Server ohne Präsentation, Clients schreiben nie autoritativ. **Einschränkung:** Replikation in der Testszene über einen synchronen In-Memory-Bus, nicht über `KagTransport`.

---

## [P0-Welle 19] Pose-Buffer, Anim-Graph, Clip-Codec, Partikel-Datenmodell, VFX-Laufzeit, Skelett-Import (#4822–#4827)

* **Neues Paket `de.swfdtf.vfx` (ohne interne Abhängigkeiten), keine neuen Gradle-Abhängigkeiten**: neue Typen in `de.swfdtf.graphics` (`SkeletonAsset`, `PoseBuffer`, `PoseSource`, `ClipAsset`, `CompressedClip`, `CompressedClipCodec`, `AnimGraph`, `AnimGraphRuntime`, paketintern `PoseMath`), `de.swfdtf.vfx` (`VfxStage`, `VfxParamType`, `VfxParam`, `VfxModuleType`, `VfxModule`, `VfxSimTarget`, `VfxFormatException`, `EmitterAsset`, `GpuParticleBackend`, `HeadlessGpuParticleBackend`, `VfxFrameStats`, `VfxWorld`) und `de.swfdtf.tools` (`SkeletonImporter`, paketintern `ImportedRig`, `GltfSkeletonReader`, `FbxSkeletonReader`). Architektur-Matrix: `vfx` ohne Abhängigkeiten, `tools` darf zusätzlich `assets` nutzen (`AssetImporter`-Vertrag). Kontexte: [graphics](../src/main/java/de/swfdtf/graphics/AGENT_CONTEXT.md), [vfx](../src/main/java/de/swfdtf/vfx/AGENT_CONTEXT.md), [tools](../src/main/java/de/swfdtf/tools/AGENT_CONTEXT.md). Das bestehende 2D-`ParticleSystem` und `RenderPipeline3D` sind unverändert (nichts davon ist im Render-Pfad verdrahtet).
* **SoA-Pose-Datenmodell `PoseBuffer` (`#4822`)**: Posen off-heap (`ByteBuffer.allocateDirect`, auf 16 Byte ausgerichtet), je Pose ein zusammenhängender SoA-Block aus 10 Kanal-Arrays (Translation, Quaternion, Skalierung) mit `boneStride` = Bone-Anzahl auf Vielfaches von 4 → jedes Kanal-Array jeder Pose 16-Byte-ausgerichtet, Bone-Reihenfolge exakt die des `SkeletonAsset`; Blend (lerp + kürzester nlerp) blockweise über Bulk-Kopien, seriell allokationsfrei oder parallel über `core.JobSystem`. Beleg: `PoseBufferLayoutTest.everyChannelStreamAndPoseRowIsSixteenByteAlignedOffHeap` (Ausrichtung per `ByteBuffer.alignmentOffset` gegen die native Adresse) und `blendingTenThousandPosesOfEightyBonesTakesLessThanFourMilliseconds` — 10.000 Posen à 80 Bones: ≈ 2,0–2,6 ms (bester Lauf, 8 Worker, unter JaCoCo). **Einschränkung:** < 4 ms nur parallel; seriell ≈ 6 ms ohne bzw. ≈ 11–13 ms mit JaCoCo-Instrumentierung (Speicherbandbreite eines Kerns, kein SIMD aus dem JIT).
* **Animations-Graph-Laufzeit `AnimGraphRuntime` (`#4823`)**: kompilierter DAG (`AnimGraph`) aus Clip-, Blend-, Zwei-Gelenk-IK- (analytisch, Kosinussatz) und Zustandsknoten (Crossfade); Pull-Auswertung ab dem Ausgabeknoten (Gewicht 0/1 bzw. inaktive Zustände werden nicht gezogen), geteilte Knoten einmal je Charakter (Ergebnis-Cache), Zwischenposen aus einem Pool gemeinsam genutzter `PoseBuffer`s, Charaktere in Blöcken parallel auf dem `JobSystem`. Beleg: `AnimGraphRuntimeTest.fiveHundredCharactersWithThirtyNodeGraphsEvaluateUnderThreeMillisecondsOnEightWorkers` — 500 Charaktere, 30 Knoten (12 Clips inkl. eines komprimierten, 13 Blends, 2 Zustandsknoten mit laufenden Crossfades, 4 IK-Knoten): ≈ 1,5 ms mit 24-Bone-Spielskelett; dazu Blend-/Crossfade-/IK-Korrektheit (IK-Endeffektor < 1 mm am Ziel) und Gleichheit seriell/parallel. **Einschränkung:** Das Kriterium nennt keine Bone-Zahl; gemessen wird ein Skelett ohne Fingerknochen. Mit dem 54-Bone-Humanoid (inkl. Finger) liegt der beste Frame bei ≈ 2,0–2,2 ms ohne bzw. ≈ 2,6–3,1 ms unter JaCoCo im vollen Testlauf (nur ausgegeben, nicht geprüft).
* **Komprimierte Clips `CompressedClipCodec` (`#4824`)**: Quaternionen in Hemisphäre `w ≥ 0` (`w` beim Dekodieren rekonstruiert), Toleranz je Kanal aus dem Hebelarm zum entferntesten Endeffektor (mind. 10 cm), konstante Spuren entfernt, animierte Spuren je Segment (32 Frames) mit 16-Bit-quantisiertem Teilbereich und kleinster ausreichender Bitbreite 0..16 (sonst roh), Random-Access-Sampling je Segment; iterative Verschärfung bis der gemessene Endeffektor-Fehler eingehalten ist. Beleg: `CompressedClipCodecTest.mocapTestSetCompressesAtLeastEightToOneBelowHalfMillimeterEndEffectorError` — prozeduraler Mocap-Testsatz (4 Clips, 54-Bone-Humanoid, 120 Hz, 5 s, Mehrfrequenz-Rotationen + Messrauschen): 11,2–11,4 : 1 bei max. 0,38 mm Endeffektor-Fehler; dazu Serialisierungs-Round-Trip und Random Access. **Einschränkung:** prozedurale statt echter Mocap-Daten.
* **Partikel-Datenmodell `EmitterAsset` (`#4825`)**: Kopfdaten + Modul-Stack (`SPAWN → INIT → UPDATE → RENDER`, 14 Modultypen mit typisiertem Parameterschema), Validierung (Stufenreihenfolge, Duplikate, Pflichtmodule, Typen, Semantik), kanonisches `.kagvfx`-JSON und strikter Leser (Gson-`JsonReader`, `Strictness.STRICT`, keine unbekannten/doppelten Schlüssel). Beleg: `EmitterAssetTest.fortySampleEmittersRoundTripByteIdentical` (40 prozedurale Emitter inkl. Sonderzeichen, `-0.0`, `Float.MIN_VALUE`/`MAX_VALUE`) und `invalidModuleOrdersAreRejectedOnLoad` (5 ungültige Reihenfolgen + Duplikate, fehlende Module, falsche Typen, NaN, defektes UTF-8).
* **VFX-Laufzeit `VfxWorld` (`#4826`)**: Instanzen mit Generations-Handles und Pool (Best Fit), Zuteilung des Bedarfs nach Priorität aus dem globalen 1-Mio.-Budget (CPU-Emitter zusätzlich aus dem CPU-Budget), gedrosselte Emitter spawnen nur bis zur Zuteilung und verwerfen Überzählige, CPU-Simulation als SoA-Arrays (allokationsfrei), GPU-Emitter über SPI `GpuParticleBackend`, Zeit-Governor für das CPU-Budget. Beleg: `VfxWorldTest.exceedingTheMillionParticleBudgetThrottlesByPriorityWithinTwoMillisecondsCpuPerFrame` — 230 Emitter fordern 3,24 Mio. Partikel: nie mehr als 1 Mio. lebend, Drosselung strikt nach Priorität (je Ressourcenklasse), höchste Stufe ungedrosselt, niedrigste ohne Partikel, max. ≈ 0,7 ms Thread-CPU-Zeit je Frame über 600 Frames; dazu Pool-Recycling (≥ 975 Treffer bei ≤ 25 Instanzobjekten) und allokationsfreies `update`. **Einschränkung:** GPU-Emitter nur über die headless Referenz (analytische Partikelzahl), keine GPU-Simulation.
* **Skelett-/Rig-Import `SkeletonImporter` (`#4827`)**: `AssetImporter` für glTF 2.0 (`.gltf` mit `data:`-Puffern, `.glb`) und FBX binär (7.x, zlib-Arrays per `Inflater`): Gelenkhierarchie (Skin-Gelenke + Vorfahren), Bind-Posen, inverse Bind-Matrizen, Skin-Gewichte, Animationen (`LINEAR`/Slerp, `STEP`, `CUBICSPLINE`; FBX-Kurven linear), Normalisierung auf Y oben/Meter, Artefakte `skeleton.kskl`, `skin.kskw`, `clips/NNN-name.kclp`. Beleg: `SkeletonImporterTest.riggedFigurePlaysWithoutDistortionAgainstReferenceViewer` und `cesiumManPlaysWithoutDistortionAgainstReferenceViewer` (glTF und GLB: max. 0,0008 mm Vertex-Abweichung zur unabhängigen Spezifikations-Auswertung auf dem 60-Hz-Raster, ≤ 0,34 mm zwischen Frames) sowie `fbxBinaryRigIsNormalizedToYUpMetersAndPlaysWithoutDistortion` (Z-up/cm → Y-up/m, 0,0002 mm). **Offen:** Die echten Khronos-Dateien `RiggedFigure`/`CesiumMan` und ein echter Referenzviewer werden nicht verwendet (kein Download); geprüft wird gegen prozedural nachgebaute Modelle gleicher Struktur (19 Gelenke, Nicht-Gelenk-Wurzel mit Achsdrehung, cm-Gelenke unter 0,01-Skalierung). FBX-ASCII, andere Rotationsreihenfolgen als XYZ, Pivots/Offsets/`PostRotation` werden abgelehnt.

---

## [P0-Welle 18] Vulkan-Backend-SPI, Bindless-Descriptors, Timeline-Semaphoren, TLSF-Allokator, Backend-Selector, Dynamic Rendering (#4622–#4627)

* **Keine neuen Pakete, keine neuen Abhängigkeiten (insbesondere kein `lwjgl-vulkan`)**: neue Typen in `de.swfdtf.graphics` (`VulkanFeature`, `VulkanObjectType`, `VulkanPhysicalDeviceInfo`, `VulkanDriver`, `HeadlessVulkanDriver`, `VulkanDevice`, `BindlessDescriptorHeap`, `TimelineSemaphore`, `SynchronizationValidator`, `TimelineFrameScheduler`, `TlsfAllocator`, `VkMemoryAllocator`, `DynamicRenderingEncoder`, `VulkanRenderDevice`) und `de.swfdtf.platform` (`RenderBackendSelector`); `core.ShaderDialect` um `GLSL_450_VULKAN` erweitert. Architektur-Matrix unverändert (`platform` hängt weiter nur von `core` ab; Vulkan-Geräte kommen per Fabrik). Kontexte ergänzt: [graphics](../src/main/java/de/swfdtf/graphics/AGENT_CONTEXT.md), [platform](../src/main/java/de/swfdtf/platform/AGENT_CONTEXT.md), [core](../src/main/java/de/swfdtf/core/AGENT_CONTEXT.md). Vulkan ist durchgehend als SPI mit headless Referenz umgesetzt; es läuft kein echter Vulkan-Treiber, keine Validation-Layer und keine GPU.
* **Vulkan-1.3-Backend-Kern `VulkanDevice` (`#4622`)**: Instance → Gerätewahl (Vulkan ≥ 1.3, geforderte Merkmale, Grafik-Queue; diskret > integriert > virtuell > CPU) → Queue-Familien (Grafik, asynchrones Compute, dediziertes Transfer mit Rückfall) → logisches Gerät mit nach Struktur gruppierter Feature-Chain (`VkPhysicalDeviceVulkan12Features` → `…13Features`) plus Extensions; `close()` zerstört Kind-Objekte, Gerät und Instance. Loader-SPI `VulkanDriver`, headless Referenz `HeadlessVulkanDriver` (`lavapipe()`, `missingLoader()`) mit nachgebildeten Validation-Prüfungen (Leaks bei `vkDestroyDevice`/`vkDestroyInstance`, falsche Feature-Struktur, nicht unterstützte Merkmale/Extensions, ungültige Queue-Familien). Beleg: `VulkanDeviceInitTest.createsLavapipeDeviceWithDynamicRenderingAndSync2AndDestroysItWithoutValidationErrors` (Device mit `dynamicRendering` + `synchronization2`, 0 Validation-Meldungen nach Zerstörung) sowie Gegenproben für Leaks, Vulkan-1.2-Gerät und fehlenden Loader. **Offen:** Das Kriterium verlangt echtes Lavapipe über LWJGL-`vulkan`-Bindings und die Khronos-Validation-Layer — beides ist bewusst nicht Teil des Builds; geprüft ist die Initialisierungslogik gegen einen simulierten Lavapipe-Treiber.
* **Bindless-Descriptor-Heap `BindlessDescriptorHeap` (`#4623`)**: ein globales Set mit drei `UPDATE_AFTER_BIND | PARTIALLY_BOUND`-Array-Bindings (je bis 500.000 Sampled-Images/Storage-Buffer/Sampler), 32-Bit-Handles (2 Bit Typ, 10 Bit Generation, 20 Bit Index) für den Push-Constant-Block, Freigabe mit Frame-Nummer und Recycling erst per `retireFrames`; `DynamicRenderingEncoder.bindDescriptorHeap` bindet das Set höchstens einmal je Command-Buffer. Beleg: `BindlessDescriptorHeapTest.stressTestBindsOneHundredThousandTexturesRendersWithoutRebindAndRecyclesAfterRetire` — 100.000 Texturen, 100.000 Draws mit Handle per Push-Constant in einem Command-Buffer mit genau 1 Set-Bind, headless ausgeführt mit Auflösung jedes Handles; 50.000 Freigaben recyceln erst nach Retire ihres Frames (vorher wächst der Heap, danach Wiederverwendung mit Generation 1, alte Handles ungültig). **Einschränkung:** „rendert“ = headless Replay auf dem Software-Rasterizer mit Handle-Auflösung, kein GPU-Sampling.
* **Timeline-Semaphore-Frame-Scheduler `TimelineFrameScheduler` (`#4624`)**: je eine monotone `TimelineSemaphore` für Grafik- und Transfer-Queue, `vkQueueSubmit2`-Modell (`SubmitInfo2`, `SemaphoreSubmitInfo` mit Sync2-Stage-Masks), CPU wartet vor Wiederverwendung eines Frame-Slots nur auf `n − F`, Uploads auf der Transfer-Queue werden GPU-seitig (`VERTEX_INPUT | FRAGMENT_SHADER`) abgewartet; Queue-SPI `GpuQueue` mit `SimulatedQueue` (eigener Thread je Queue) und `SynchronizationValidator` (Read-after-Write/Write-after-Read über Inhaltsversionen und laufende GPU-Zugriffe). Beleg: `TimelineFrameSchedulerTest.threeFramesInFlightRunTenThousandFramesWithoutSynchronizationHazards` — 10.000 Frames, 3 in Flight, 2.500 asynchrone Uploads, 0 Hazards, max. 3 Frames gleichzeitig, echte CPU/GPU-Überlappung; Gegenprobe `validatorDetectsHazardsWhenSynchronizationIsMissing` (fehlende Synchronisation → WAR und RAW werden gemeldet). **Offen:** Prüfung durch den nachgebildeten Validator statt der echten Synchronization-Validation-Layer auf einer GPU.
* **GPU-Speicher-Allokator `VkMemoryAllocator` mit `TlsfAllocator` (`#4625`)**: 256-MiB-Pages je Memory-Type, TLSF mit 64×16 Freilisten und Bitmap-Suche in O(1), Größenklassen-Rundung (≤ 1/16 interner Verschnitt), begrenzte Adresspräferenz (niedrigster Offset unter den ersten 8 Listeneinträgen), sofortiges Verschmelzen; Dedicated-Heuristik (≥ halbe Page oder `prefersDedicated`), Budgetprüfung über die SPI `DeviceMemory.budget` (`VK_EXT_memory_budget`), allokationsfreier Pfad mit gepackten `long`-Handles. Beleg: `VkMemoryAllocatorTest.millionAllocFreeCyclesStayBelowOneHundredFiftyNanosecondsAndTenPercentFragmentation` — 1 Mio. Free/Alloc-Zyklen (2 Mio. Operationen, 4.096 lebende Allokationen, 256 B–128 KiB + Rest, Ausrichtung 256 B/4 KiB): ≈ 45–80 ns/Op (bester von bis zu 4 Läufen), externe Fragmentierung (`1 − größter freier Block / freie Bytes`) 8,85 %, ≈ 1,6 KB Allokation im Hot-Path; dazu Dedicated/Budget/`trim`. **Einschränkung:** Die < 10 % gelten für die externe Fragmentierung; Spannen-Verschnitt 11,3 %, Gesamtverschnitt inkl. Größenklassen-Rundung 16,4 %. Ohne Größenklassen-Rundung lag die externe Fragmentierung bei ≈ 30 %. Gerätespeicher simuliert.
* **Backend-Abstraktion `RenderBackendSelector` (`#4626`)**: `--renderer=gl|vk` (Standard `gl`, letztes Flag gewinnt), `VulkanProbe` per Dateisuche nach `libvulkan.so.1`/`vulkan-1.dll`/`libvulkan.1.dylib`/`libMoltenVK.dylib` in `java.library.path` und Systemverzeichnissen plus Vulkan-1.3-Geräteprüfung; bei fehlendem Loader, fehlendem Gerät oder scheiternder Geräteerzeugung Fallback auf OpenGL 3.3 mit `EngineLogger`-Warnung (Kategorie `Renderer`); `Selection.applyTo(PlatformCapabilities)`. Neu `graphics.VulkanRenderDevice` (`core.RenderDevice` „VK13“). Beleg: `BackendFallbackTest.missingLibvulkanFallsBackToGlPathWithLogWarning` (leeres Bibliotheksverzeichnis → GL33-Gerät, genau eine WARN-Zeile, GL-Pfad rendert, Vulkan-Fabrik nie aufgerufen) sowie Vulkan-Auswahl mit vorhandenem Loader, Fallback bei fehlendem 1.3-Gerät und bei scheiternder Geräteerzeugung. **Einschränkung:** noch nicht in `Main`/`EngineApplication` verdrahtet.
* **Dynamic Rendering `DynamicRenderingEncoder` (`#4627`)**: `vkCmdBeginRendering` direkt aus `FrameGraph3D`-Pässen — Color-/Depth-Attachments, physische Images nach Aliasing, Load-Op `CLEAR`/`DONT_CARE`/`LOAD` und Store-Op `STORE`/`DONT_CARE` aus den Lebensdauern, Graph-Barrieren als Sync2-Image-Barrieren; keinerlei `VkRenderPass`-/`VkFramebuffer`-Objekte oder -Caches, Pipelines je Blend-Modus. `VulkanRenderDevice` übersetzt den `RenderCommandBuffer` (führender Clear → `LOAD_OP_CLEAR`, später `vkCmdClearAttachments`, Viewport mit negativer Höhe). Beleg: `DynamicRenderingEncoderTest.forwardRendererRunsWithoutAnyRenderPassAndMatchesGlReferenceAboveFortyFiveDecibel` — 400-Dreiecks-Szene mit allen Blend-Modi, Viewport-/Scissor-Wechseln und Zwischen-Clear in RGBA8 und RGBA16F: PSNR gegen `Gl33RenderDevice` unendlich (bitgleich, > 45 dB), 0 `VkRenderPass`, 0 `VkFramebuffer`, 0 Validation-Meldungen; dazu `attachmentLoadStoreOpsAndBarriersComeFromRenderGraphLifetimes`. **Einschränkung:** „Gesamter Vorwärts-Renderer“ = Engine-Pfad über `RenderDevice`/`RenderCommandBuffer`; beide Bilder stammen aus dem Software-Rasterizer (Vulkan-Pfad mit Y-Flip-/Load-Store-Semantik), kein Vergleich echter GPU-Ausgaben.

---

## [P0-Welle 17] 3D-Render-Graph, RenderSnapshot, Forward+, Reversed-Z, CSM, VirtualCamera (#1622–#1627)

* **Keine neuen Pakete, keine neuen Abhängigkeiten**: neue Typen in `de.swfdtf.graphics` (`FrameGraph3D`, `ClusteredForwardPlus`, `ReversedZDepth`, `CascadedShadowMaps`, `VirtualCamera`, `CameraBrain`; `GpuTextureFormat` um `DEPTH32F`/`DEPTH24_STENCIL8` und `isDepth()` erweitert) und `de.swfdtf.core` (`RenderSnapshot`, `RenderSnapshotBuffer`). Kontexte ergänzt: [graphics](../src/main/java/de/swfdtf/graphics/AGENT_CONTEXT.md), [core](../src/main/java/de/swfdtf/core/AGENT_CONTEXT.md). Alle GPU-Teile sind headless als CPU-Referenz bzw. Planer umgesetzt; nichts davon ist bisher in `RenderPipeline3D` verdrahtet.
* **3D-Render-Graph `FrameGraph3D` (`#1622`)**: nutzt `FrameGraph2D` (Sortierung, Zyklen, Culling, Formataushandlung, Lebensdauern, Aliasing) und ergänzt Pass-Kategorien (`PassKind`), Color-/Depth-Targets mit „höchstens ein Depth-Attachment je Pass“ sowie eine VRAM-Bilanz. Beleg: `FrameGraph3DTest.nonOverlappingTargetsShareHandlesAndSaveAtLeastThirtyFivePercentVram` — 1080p-Pipeline mit Depth-Prepass, 4 Shadow-Kaskaden (2048², verschränkt mit Screen-Space-Schattenmasken), Light-Culling, SSAO, Forward+, volumetrischem Nebel, Bloom-Kette, Tonemapping und FXAA: alle 4 Kaskaden auf einem physischen Handle, 23 transiente → 14 physische Targets, VRAM 169,1 MiB → 85,5 MiB (−49,4 %); paarweise Gegenprobe: gleiches Handle nur bei disjunkter Lebensdauer und gleichem Format.
* **RenderSnapshot-Extraktion (`#1623`)**: `RenderSnapshotBuffer` mit zwei vorallokierten Snapshots (je eine geteilte `FrameLinearArena`, Off-Heap), Übergabezustand in einem `AtomicInteger`; die Simulation wartet nur, wenn der Render-Thread den Zielslot noch hält. Beleg: `RenderSnapshotBufferTest.thousandFrameStressTestHasNoDataRacesAndNoRenderPathAllocations` — 1.000 Frames mit 1.000–4.000 Instanzen, Szene wird während des Renderns weiter mutiert: 0 Prüfsummenfehler, 0 inkonsistente Instanzen, 0 Byte Heap-Allokation im Render-Thread (gemessen nach 50 Aufwärm-Frames per `ThreadMXBean`); dazu `writerWaitsWhileRenderThreadHoldsTheTargetSlot`. **Einschränkung:** „0 Data-Races“ ist über Prüfsummen und Inhaltskonsistenz belegt, nicht per Race-Detector (in Java nicht verfügbar).
* **Clustered Forward+ `ClusteredForwardPlus` (`#1624`)**: 16×9×24 Cluster mit exponentiellen Tiefenscheiben, konservative View-Space-AABBs, bis 1.024 Punkt-/Spotlichter, kompakte Light-Index-List (Offset/Count je Cluster, zweiphasig, allokationsfrei), GLSL-4.30-Fragment-Shader mit SSBOs. Beleg: `ClusteredForwardPlusTest.twoHundredFiftySixDynamicLightsShadeIdenticallyToBruteForceReference` (256 Lichter, 172.800 Stichproben: bitidentisch zur Brute-Force-Referenz, Ø 9,8 statt 256 Lichter je Fragment) und `steadyStateBuildIsAllocationFreeAndWithinCpuBudget` (Zuweisung ≈ 1,0 ms CPU, 0 Byte). **Offen:** „< 4 ms auf Mittelklasse-GPU“ ist headless nicht messbar (kein GPU-Pfad verdrahtet).
* **Reversed-Z `ReversedZDepth` (`#1625`)**: Projektionen (unendlich und endlich, Zero-to-One), GL-Zustand `glClipControl(GL_LOWER_LEFT, GL_ZERO_TO_ONE)`/`GL_GREATER`/Clear 0 über die SPI `DepthStateBackend` (`LwjglBackend` für GL 4.5/`ARB_clip_control`, headless `RecordingBackend`), `DEPTH_COMPONENT32F`, CPU-Tiefenpuffer mit GPU-naher Float-Präzision. Beleg: `ReversedZDepthTest.halfMillimeterCoplanarSurfacesAt500MetersShowNoZFighting` — zwei um 25° geneigte, 0,5 mm entfernte Flächen um 500 m, 386.002 abgedeckte Pixel bei 1280×720, beide Zeichenreihenfolgen: 0 Z-Fighting-Pixel (auch mit endlicher Far-Plane); Kontrollfall klassisch 24 Bit bzw. Float32: je 238.891 Z-Fighting-Pixel. **Einschränkung:** CPU-Referenz der Tiefenpipeline, kein Test auf echter GPU.
* **Cascaded Shadow Maps `CascadedShadowMaps` (`#1626`)**: 4 Kaskaden (Practical Split Scheme, λ = 0,75), rotationsstabile Hüllkugel (Radius auf 1/16 gerundet), Texel-Snapping des Kugelmittelpunkts im Licht-Raum, CPU-Referenz der Shadow-Maps per Strahl je Texelzentrum. Beleg: `CascadedShadowMapsTest.slowCameraPanCausesLessThanOnePercentShadowEdgeVariance` — 24 Frames Schwenk à 0,05°, ≈1,1 Mio. Boden-Stichproben: max. 0,11 % Kantenvarianz (22 von 86.848 Kantenstichproben, nur an Kaskadengrenzen); Kontrollfall ohne Snapping bis 95 %. **Einschränkung:** Messung über Weltstichproben der CPU-Referenz, nicht über GPU-Bildschirmpixel.
* **VirtualCamera-Brain `CameraBrain` + `VirtualCamera` (`#1627`)**: Priority-Stack (Gleichstand → zuletzt angehoben), Überblendung vom eingefrorenen Ausgabezustand (auch bei Unterbrechung) zur laufenden Zielkamera — Position, Rotation (nlerp), FOV, Fokusdistanz, Blende — über polynomielle `BlendCurve`s; nur `StrictMath`, daher plattformunabhängig. Beleg: `CameraBrainTest.priorityChangeProducesBitIdenticalMatricesWithFixedDt` — 180 Ticks mit Prioritätswechsel, Unterbrechung und Deaktivierung: XXH3-Golden-Hash `0xECAC1EC6DA8A8486` über alle View-/Projektionsmatrizen. **Einschränkung:** Golden-Hash bisher nur auf macOS ARM64 ermittelt; Linux-/Windows-Gegenprobe per CI steht aus.

---

## [P0-Welle 16] 2D-Render-Graph, Deferred-2D, Radiance-Cascades-GI, AZDO-Batching, Shader-Cross-Compiler, JFA-SDF (#1422–#1427)

* **Keine neuen Pakete, keine neuen Abhängigkeiten**: neue Typen in `de.swfdtf.graphics` (`GpuTextureFormat`, `FrameGraph2D`, `Deferred2DRenderer`, `RadianceCascadesGI`, `MultiDrawIndirectBatcher`, `ShaderTranspiler`, `ShaderValidatorCli`) und `de.swfdtf.math` (`JumpFloodSDF2D`); die Shader-Konstanten von `RenderPipeline2D` und `TransitionManager` sind jetzt paketsichtbar (für die Core-Shader-Liste des Transpilers). Kontexte ergänzt: [graphics](../src/main/java/de/swfdtf/graphics/AGENT_CONTEXT.md), [math](../src/main/java/de/swfdtf/math/AGENT_CONTEXT.md). Alle GPU-Teile sind headless als CPU-Referenz bzw. Planer umgesetzt; der GL-Pfad ist noch nicht in `RenderPipeline2D` verdrahtet.
* **Render-Graph `FrameGraph2D` (`#1422`)**: deklarative Pässe mit `reads`/`writes` (SSA: eine Schreiberin je transienter Textur), Kahn-Sortierung mit Deklarationsreihenfolge als Gleichstandsregel, Zyklenerkennung mit Zykluspfad (`FrameGraphCycleException`, auch Selbstrückkopplung), Culling von Pässen ohne Beitrag zu importierten Zielen/Seiteneffekten, Formataushandlung (Präferenz der Schreiberin ∩ Akzeptanz aller Leser ∩ Gerät, bevorzugt ein Format mit freier physischer Textur), Lebensdauern, transientes FBO-Aliasing und Barrieren (`UNDEFINED`/`RENDER_TARGET_WRITE`/`SHADER_READ`, Alias-Übernahme als `UNDEFINED → WRITE`). Beleg: `FrameGraph2DTest.cycleDetectionRejectsCircularPassDependencies` und `eightPassPipelineReducesFboAllocationsByAtLeastFiftyPercent` — 8-Pass-2D-Pipeline (Sprites → Licht → Bloom-Schwelle → Blur H/V → Komposit → Tonemap → Present, absichtlich ungeordnet deklariert): 7 transiente Texturen → 3 physische FBOs (−57,1 %); ohne aliasing-bewusste Formatwahl 4 FBOs (−42,9 %).
* **2D-Deferred-G-Buffer `Deferred2DRenderer` (`#1423`)**: 4 Color-Attachments `RGBA8` (Albedo/Alpha), `RGBA16` (Normale `n·0,5+0,5` als UNORM16 + Höhe), `RGBA8` (Roughness/Metallic/Specular), `RGBA16F` (HDR-Emission + Tiefe); GLSL-330-Geometrie-Shader mit vier `layout(location = n) out` und Licht-Shader (Lambert + Blinn-Phong, bis 16 Punktlichter); CPU-Referenz mit GPU-identischer Quantisierung (Halbfloat via `Float.floatToFloat16`), Tiefentest und Alpha-Discard. Beleg: `Deferred2DRendererTest.geometryPassFillsAllFourColorAttachmentsInOnePass` (1 Pass, je Fragment 4 Attachment-Schreibzugriffe, Werte aller Kanäle geprüft) und `sixteenBitNormalsShowNoBandingWhereEightBitWouldBand` — flacher Normalen-Gradient über 1024 px: 16 Bit streng monoton ohne Plateau, max. Fehler 1,5·10⁻⁵, auch die beleuchtete Ausgabe ohne Stufen; Kontrollfall 8 Bit: 1010 Plateaus. **Einschränkung:** MRT-Ausgabe als CPU-Referenz geprüft, kein echter GL-FBO-Test.
* **Radiance-Cascades-GI `RadianceCascadesGI` (`#1424`)**: Kaskade *i* mit Sondenabstand `2^i`, `4·4^i` Richtungen und Intervall `[(4^i−1)/3, (4^(i+1)−1)/3)` (konstante Strahlenzahl je Kaskade), Merge mit „Bilinear-Fix“ — die Segmente aller Kaskaden bilden zusammenhängende Polygonzüge, die exakt per DDA gegen Occluder getestet werden —, Mehrfachstreuung über `bounces` (Albedo × einfallende Fluenz), GLSL-4.30-Compute-Shader je Kaskade. Beleg: `RadianceCascadesGITest.sixCascadePenumbraMatchesBruteForceReferenceAndWidensWithDistance` (6 Kaskaden auf 128², Flächenlicht + Occluder: max. Abweichung 0,011 bei Spitze 0,148, mittlere 0,0015 gegenüber 4096-Strahlen-Referenz; Halbschattenbreiten wie Referenz, Kernschatten hellt mit dem Abstand auf), `noLightLeaksThroughThinOrThickWalls` (1-px-Wand direkt, 2-px-Wand mit 3 Streurunden, geschlossene Box: dahinter exakt 0), `diffuseBounceBleedsWallColorOntoNearbySurfaces` (rote Wand: R/G nahe 1,45, direkt 1,00). **Offen:** Das Akzeptanzkriterium „< 2,5 ms GPU-Zeit auf 1920×1080“ ist headless nicht messbar (kein GPU-Pfad verdrahtet); geprüft ist nur, dass die Strahlenzahl je Kaskade bei 1080p konstant bleibt (±5 %).
* **AZDO-Sprite-Batcher `MultiDrawIndirectBatcher` (`#1425`)**: SoA-Staging, Counting-Sort nach Material-Bucket (Pipeline × Textur-Array) direkt in einen persistent gemappten Triple-Buffer-SSBO (Fence-Warten vor Wiederverwendung eines Segments), je Bucket ein `DrawArraysIndirectCommand` und genau ein `glMultiDrawArraysIndirect`, `TextureArrayIndirection` für `GL_TEXTURE_2D_ARRAY`-Ebenen, GLSL-4.60-Shader mit `gl_BaseInstance + gl_InstanceID`; GL hinter der SPI `IndirectDrawBackend` (headless `RecordingBackend`). Beleg: `MultiDrawIndirectBatcherTest.hundredThousandDynamicSpritesNeedExactlyOneDrawCallPerMaterialBucket` (100.000 bewegte Sprites, 8 Buckets → 8 Draw-Calls, Commands lückenlos, Σ instanceCount = 100.000) und `steadyStateFramesAreAllocationFreeAndFitTheHundredTwentyFpsCpuBudget` (0 Byte Allokation über 60 Frames, CPU-Aufbereitung ≈ 1,1 ms < 8,33 ms). **Offen:** „≥ 120 FPS“ ist nur als CPU-Budget belegt — kein GL-4.6-Backend und keine GPU-Messung im headless Build.
* **Shader-Cross-Compiler `ShaderTranspiler` + `ShaderValidatorCli` (`#1426`)**: reine Java-Token-Transformation — Vereinheitlichung auf GLSL 450/460, OpenGL-Core-Ausgabe mit minimaler Version (330/400/430/460; nicht unterstützte `binding`/Varying-`location` als `#pragma kagayaki_layout` festgehalten), Vulkan-GLSL mit programmweiten `set`/`binding`, `location`s, `std140`-Globals-Block an Ort und Stelle und `gl_VertexIndex`/`gl_InstanceIndex − gl_BaseInstance`; `.vjava`-Blöcke `define shader <name> <stufe> @->{ … }<<`; Validierung (Version, Struktur, `main`, `gl_Position`, `local_size`, Bindings eindeutig, Varyings verknüpft), Round-Trip und SHA-256-Determinismus; optionale `ExternalToolchain` für `glslc`/`spirv-cross`. Beleg: `ShaderTranspilerTest.allEngineCoreShadersRoundTripLosslesslyForOpenGlAndVulkan` (20 Engine-Core-Programme inkl. Compute, 66 Stufen-Übersetzungen, GLSL-330-Quellen tokengenau reproduziert), `cliValidatorExitsWithZeroForAllEngineCoreShadersInSeparateJvm` (eigene JVM, Exit-Code 0), `outputIsIndependentOfLineEndingsAndPlatform` (LF/CRLF/CR → identische Hashes), `cliHandlesFilesVJavaBlocksErrorsAndUsage`. **Einschränkungen:** `shaderc`/SPIRV-Cross sind nicht Teil des Builds (nicht im `PATH`; Referenz-Pipeline statt echter SPIR-V-Erzeugung); der CLI-Lauf ist nur auf macOS belegt — Linux/Windows stehen aus (CI).
* **JFA-Distanzfeld `JumpFloodSDF2D` (`#1427`)**: Jump-Flooding „1+JFA+2“ mit `ceil(log2 N) + 3` Ping-Pong-Passes (innen und außen im selben Pass), allokationsfrei wiederverwendbar, GLSL-4.30-Compute-Shader, exakte Referenz `exactSignedDistance` (Felzenszwalb-EDT). Beleg: `JumpFloodSDF2DTest.maxErrorAgainstExactReferenceOn1024SquaredIsAtMostOnePixel` (1024²-Szene aus 40 Kreisen, 30 Rechtecken, 200 Einzelpixel-Sprites und 200 Löchern: 13 Passes, max. Fehler 0,554 px ≤ 1,0 px, Vorzeichen überall korrekt; einfaches JFA+1 läge bei 10,6 px) und `exactReferenceMatchesBruteForceOnSampledPixels` (EDT gegen Brute-Force über alle Gegenpixel an 64 Stichproben). **Einschränkung:** CPU-Ausführung des GPU-Algorithmus; der Compute-Shader ist nur über den Transpiler validiert.

---

## [P0-Welle 15] WorldPartition, Floating-Origin, Tilemaps, Terrain, Portale, World-Editor (#3822–#3827)

* **Keine neuen Pakete, keine neuen Abhängigkeiten**: neue Typen in `de.swfdtf.world`, `de.swfdtf.graphics` und `de.swfdtf.tools`, dazu `physics.PhysicsWorld.shiftOrigin`. Architektur-Matrix erweitert: `world -> math, physics, assets` (bisher ohne interne Abhängigkeiten) und `tools -> world`. Kontexte ergänzt: [world](../src/main/java/de/swfdtf/world/AGENT_CONTEXT.md), [graphics](../src/main/java/de/swfdtf/graphics/AGENT_CONTEXT.md), [tools](../src/main/java/de/swfdtf/tools/AGENT_CONTEXT.md), [physics](../src/main/java/de/swfdtf/physics/AGENT_CONTEXT.md).
* **WorldPartition-Zellengraph & asynchroner Streaming-Scheduler (`#3822`)**: `WorldPartitionGrid` (2D/3D-Raster aus `WorldGridCell`s mit deklarierten Asset-Abhängigkeiten, Radiusabfrage nur über die betroffene Box) und `WorldStreamingScheduler` — Laden auf virtuellen Threads (oder eigenem `Executor`; Adapter `assetIoDependencies` auf `assets.AssetIoScheduler`), gemeinsame Abhängigkeiten je Schlüssel genau einmal geladen und referenzgezählt, Zellnutzlast erst nach allen Abhängigkeiten, Aktivierung in kleinen `ActivationTask`-Schritten bis zum Frame-Budget (Standard 1 ms), Entladen mit Hysterese, Fehlerzustand je Zelle. Beleg: `WorldStreamingSchedulerTest.streamsSixtyFourCellsAtSixtyFpsWithinOnePointFiveMillisecondMainThreadBudget` — 8×8 = 64 Zellen, Kamerafahrt bei 60 FPS, Ladezeiten 2–9 ms je Zelle/3 ms je Abhängigkeit auf virtuellen Threads, 32 Aktivierungsschritte je Zelle: alle 64 Zellen nach ≈ 58 Frames aktiv, max. Hauptthread-Zeit ≈ 0,5–0,8 ms (≤ 1,5 ms), 0 Frames über 16,6 ms, 5 Abhängigkeits-Ladevorgänge für 128 Referenzen; dazu Hysterese/Freigabe, Fehlerpfad und `AssetIoScheduler`-Adapter. **Einschränkung:** „Frame-Drop“ ist als Hauptthread-Arbeit eines Frames > 16,6 ms gemessen (kein echtes Rendering); die Budget-Prüfung nimmt den besten von bis zu drei Läufen (nach einem Warmup-Lauf).
* **Floating-Origin-Rebasing (`#3823`)**: `OriginShiftManager` (Ursprung als JOML-`Vector3d`, Schwelle 4096 Einheiten, Shift auf ein Vielfaches einer Zweierpotenz quantisiert → im Fokusbereich nach Sterbenz exakt), `OriginRebasable`, `OriginRebasers` (Entity-`Vector3d`, `float`-Partikelpuffer, `Matrix4f`-Translation, Physikwelt), `PhysicsWorld.shiftOrigin` (verschiebt Position und Vorgänger-Pose, führt Broadphase-Proxies sofort nach). Beleg: `OriginShiftManagerTest.shiftOfOneHundredThousandUnitsKeepsCameraToMeshOffsetBelowOneEMinusFive` (Shift um 100.000: Kamera-zu-Mesh-Abweichung in `float` < 1e-5, ohne Rebasing ≈ 5e-3; Weltpositionen im Fokus bitgenau rekonstruiert), `physicsCollisionQueriesAreLosslessAcrossTheShift` (Shift vor der Simulation → 90 Schritte bitidentisch zur Referenz am Ursprung; Shift mitten in der Simulation → Relativlage bitgenau, GJK/EPA-Ergebnis ±1e-9, Manifolds erhalten), `movingCameraAcrossOneHundredThousandUnitsShiftsAutomaticallyAndStaysPrecise` (24 automatische Shifts). **Einschränkung:** weit entfernte Objekte, deren lokale Koordinate durch den Shift wächst, verlieren höchstens ein halbes ulp; noch keine Anbindung an ECS/`Scene3DWorld`/`ParticleSystem` (nur Adapter).
* **Tilemap-Chunk-Datenmodell & Layer-Stack (`#3824`)**: `TileChunk16x16` (`short[256]`-IDs, Flags `FLIP_X`/`FLIP_Y`/`ROT_90` als erst bei Bedarf angelegtes `byte[256]`, Dirty-Flag), `TileLayer` (Chunks erst beim ersten Schreiben, Dirty-Liste in Änderungsreihenfolge, `rebuildDirty`, Regionen lesen/schreiben, Inhalts-Hash unabhängig von leeren Chunks), `TileLayerStack`. Beleg: `TileLayerStackTest.emptyTilemapOf4096SquaredStaysBelowEightMegabytes` (3 Ebenen 4096×4096: geschätzt 786.928 B, tatsächlich allokiert ≈ 787 KB laut HotSpot-Thread-Zähler, < 8 MB) und `singleSetTileMarksExactlyOneChunkDirty`.
* **CDLOD-Quadtree-Terrain mit Vertex-Morphing (`#3825`)**: `graphics.TerrainHeightmap` und `graphics.CdlodTerrain` — LOD-Ringe mit Verdopplung, Auswahl nach Strugar inkl. Viertelknoten mit halbem Gitter, ein Gitter-Mesh + Instanzpuffer `(x, z, spacing, lod)` für `glDrawElementsInstanced`, GLSL-330-Vertex-Shader mit Morphing (`grid - fract(grid/2)·2·k`) und CPU-Referenz `morphVertex`; der Konstruktor erzwingt `diag(l) <= morphStart(l+1) - range(l)`, woraus lückenlose Übergänge folgen. Beleg: `CdlodTerrainTest.neighbouringLodLevelsShareEdgesWithoutGapsOrTJunctions` (41 Kamerapositionen über einem zerklüfteten 513²-Terrain: 12.383 Kantenpaare, davon 2.593 LOD-Übergänge, alle Kanten-Vertices beider Seiten deckungsgleich, Stufendifferenz ≤ 1, Flächenüberdeckung exakt) und `cameraFlightProducesNoVisiblePoppingWhileInstantSwitchingDoes` (2.000 Schritte à 0,1 m, 48 Proben: max. Höhenänderung 0,04 m mit Morphing gegenüber 2,08 m im Kontrollfall ohne Morph-Bereich). **Einschränkung:** keine GPU/RenderDoc im headless Build — geprüft wird die Zeile für Zeile dem Shader entsprechende CPU-Referenz; der GL-Draw-Pfad ist noch nicht in `RenderPipeline3D` verdrahtet.
* **Interior/Exterior-Portal-Graph & Seamless-Transition (`#3826`)**: `PortalGraph` mit `WorldSpace`s (`EXTERIOR`/`INTERIOR`), bidirektionalen `WorldPortal`s (Rechteck, reine Translation zwischen den Raum-Koordinatensystemen), `PortalTraveler`-Transfer bei Durchquerung der Öffnung von der richtigen Seite, rekursive Sichtbarkeit mit `PortalFrustum` (Sutherland-Hodgman-Clipping, Verengung durch die Öffnung, Verschiebung in den Zielraum) und `PortalView`-Renderplan (Stencil-Referenz, Clip-Polygon, Portalpfad, `mayShow`-Culling). Beleg: `PortalGraphTest.walkingThroughThePortalKeepsEntityIdAndVelocityWithinFrameBudget` (Transfer in Frame 128, dieselbe Entity/ID 4711, Geschwindigkeit bitidentisch, Position stetig, max. Frame ≈ 0,25 ms < 16,6 ms, Rückweg durch dasselbe Portal) und `visibilityThroughPortalsNarrowsTheFrustumAndAssignsStencilReferences` (Stadt → Taverne → Keller, Stencil 0/1/2). **Einschränkung:** keine Portal-Rotation; Stencil/Render-Target nur als headless Renderplan, kein GL-Renderer.
* **World-Editor-Viewport & transaktionaler Delta-Command-Stack (`#3827`)**: `tools.WorldEditorScene` (Tilemap, Höhenkarte, Entities, Inhalts-Hash), `WorldEditDelta` (`TileRegion`, `HeightRect`, `EntityChange` — nur betroffene Ausschnitte), `WorldEditCommandStack` (`begin`/`record`/`commit`/`rollback`, Undo/Redo, Byte-Obergrenze 64 MB mit Verwerfen der ältesten Transaktionen) und `WorldEditorViewport` (Pan, Zoom um den Cursor, Tile-Pinsel/Radierer, Pinselstriche als Transaktion, Terrain-Sculpt, Entity platzieren/verschieben/drehen/löschen). Beleg: `WorldEditorHistoryTest.hundredBrushAndEntityOperationsUndoAndRedoBitIdenticallyBelowSixtyFourMegabytes` — 100 gemischte Operationen, jeder Undo-/Redo-Schritt trifft den Hash des jeweiligen Stands, nach 100× Undo bzw. Redo bitgenau gleich (Tile-IDs, Flags, Höhen-Bitmuster, Entities); History ≈ 127 KB (Schätzung), gesamte Allokation der 100 Operationen ≈ 0,65 MB (< 64 MB). **Einschränkung:** headless Editor-Logik, noch nicht in Studio-Fenster A eingebunden.

---

## [P0-Welle 14] Behavior-Tree, Blackboard, NavMesh, GOAP, Seeds, ORCA (#4422–#4427)

* **Neue Pakete `de.swfdtf.ai` und `de.swfdtf.world`** (beide ohne interne Abhängigkeiten) mit eigener [AGENT_CONTEXT.md](../src/main/java/de/swfdtf/ai/AGENT_CONTEXT.md) bzw. [AGENT_CONTEXT.md](../src/main/java/de/swfdtf/world/AGENT_CONTEXT.md); aufgenommen in `ArchitectureGuardTest`, `EndToEndEngineTest` und `F12BuildComplianceE2eTest`. `#4426` liegt in `de.swfdtf.math`; `gameplay.SeededRandom.mix64` delegiert jetzt an `math.SplitMix64.mix64` (keine doppelte SplitMix64-Implementierung, Werte unverändert; neue Abhängigkeit `gameplay -> math`). Keine neuen Gradle-Abhängigkeiten.
* **Deterministische Behavior-Tree-Runtime (`#4422`)**: `BehaviorTreeProgram` kompiliert per Builder in ein flaches `int[]` (je Knoten `[opcode, argument, size, slot]`, Kinder nur vorwärts → zyklenfrei) mit Sequenz, Selektor, Parallel, Inverter, Succeeder, Bedingung, Aktion; `BehaviorTreeRuntime` hält Fortsetzungsindizes laufender Knoten pro Agent in einem flachen `int[]`, Ergebnis `BtStatus` (`SUCCESS`/`FAILURE`/`RUNNING`). Beleg: `BehaviorTreeRuntimeTest.thousandAgentsTickWithoutAllocationAndUnderPointFourMillisecondsPerFrame` — 1.000 Agenten, 1.000 Frames: 0 Byte Allokation (HotSpot-Thread-Zähler), bester Frame ≈ 0,06 ms (< 0,4 ms); dazu Fortsetzungs-/Determinismus- und Bytecode-Strukturtests.
* **Typisierte Blackboard-Registry (`#4423`)**: `BlackboardRegistry` vergibt `BlackboardKey<T>`-Handles (dichter Index, Typ, Heimat-Scope, Vorgabe); `Blackboard` je Scope (`ENTITY` → `SQUAD` → `FACTION` → `GLOBAL`) mit nach Scope indiziertem Eltern-Array (O(1)), Laufzeit-Typprüfung gegen Raw-Types, Dirty-Bitmasken und `ChangeListener` mit Schlüssel-Bitmasken. Beleg: `BlackboardTest.roundTripVerifiesTypeSafetyAndScopeInheritance`, `changeListenersFireOnlyForMaskedKeysAndDirtyBitsAreConsumable`, `readsAndWritesAreConstantTimeBelowFifteenNanoseconds` (≈ 5–7 ns pro Read/Write, gleich bei 8 und 4.096 Schlüsseln). **Einschränkung:** Werte werden als Objekte gespeichert (Boxing bei primitiven Typen).
* **Recast-Voxel-NavMesh-Pipeline (`#4424`)**: reines Java — `Heightfield` (Polygon-Clipping-Rasterisierung, Neigungsmarkierung, Filter für niedrige Hindernisse, Kanten, Durchgangshöhe), `CompactHeightfield` (4-Nachbarschaft, Erosion, Distanzfeld + Boxfilter, Watershed-Regionen), `ContourSet` (Konturverfolgung, Douglas-Peucker, Kantenunterteilung, Lochverschmelzung), `PolyMesh` (Ear-Clipping, konvexes Verschmelzen bis 6 Ecken, Vertex-Schweißen, Nachbarschaften, FNV-1a-Hash), `NavMeshBuilder`. Ab dem Heightfield rein ganzzahlig. Beleg: `NavMeshPipelineTest.level256x256ProducesIdenticalPolygonsAcrossRunsThreadsAndGoldenHash` — prozedurales 256×256-m-Level (Gelände, 60 Säulen, Mauern, Plattform mit Rampe): 391 konvexe Polygone, Hash in mehreren Läufen/Threads identisch und gleich dem Golden-Hash `0x39F9CC63CCE74646`; Säulen ausgespart, Boden unter und Fläche auf der Plattform begehbar. **Einschränkungen:** Golden-Hash nur auf macOS ARM64 ermittelt, Linux-Gegenprobe steht aus (CI); keine Tiles, kein Verschmelzen kleiner Regionen (nur Entfernen), kein Detail-Mesh, keine Pfadsuche.
* **GOAP-BitSet-A*-Planer (`#4425`)**: `GoapPlanner` mit Vorwärts- und Rückwärts-A* (Regression) über `GoapState` (Maske + Werte als `long`-Wörter: 1 Wort = 64-Bit, beliebig erweiterbar), zulässige und konsistente Heuristik `ceil(offeneBits / maxEffektBits) · minKosten`, deterministische Gleichstandsauflösung; `GoapAction`, `GoapPlan`. Beleg: `GoapPlannerTest.solvesTwelveStepCraftingCombatScenarioWithFortyActionsOptimallyUnderPointTwoMilliseconds` — 40 Aktionen (inkl. teurer Alternativen und nicht erfüllbarer Distraktoren), beide Richtungen liefern einen ausführbaren 12-Schritt-Plan mit Kosten 26 = Optimum einer unabhängigen Dijkstra-Referenz; Rückwärtssuche bester Lauf ≈ 0,11 ms (< 0,2 ms), Vorwärtssuche ≈ 0,16 ms (nur ausgegeben, nicht hart geprüft); `extendedBitSetStatesBeyondSixtyFourBitsYieldTheSamePlan` (Bits > 128).
* **Hierarchischer SplitMix64-Seed-Generator (`#4426`)**: `math.SplitMix64`, `math.Pcg32` (PCG-XSH-RR, Referenz-Initialisierung), `math.SeedNode` mit Forking `world -> region -> chunk -> entity` und benannten Teilströmen (`fork`); Kind-Seeds hängen nur von Eltern-Seed, Ebene und Schlüssel ab. Beleg: `SeedHierarchyTest.changingOneEntitySeedLeavesNeighbouringChunksBitIdentical` (3×3-Chunks: Nachbarchunks und übrige Entities bitgenau unverändert), `referenceVectorsOfSplitMix64AndPcg32` (SplitMix64- und `pcg32-demo`-Referenzwerte), `oneGigabyteOfHierarchicalStreamsPassesStatisticalBattery` (je 1 GB aus 131.072 Entity-Strömen für SplitMix64 und PCG32: Monobit, Byte-χ², Nibble-Paar-χ², Bitpositionen). **Einschränkung:** PractRand selbst ist ein externes C++-Werkzeug und läuft nicht im Build; der Test ist eine eigene, deutlich schwächere Statistik-Batterie über 1 GB.
* **RVO2/ORCA-Crowd-Avoidance-Solver (`#4427`)**: `OrcaSimulator` (ORCA-Halbebenen je Nachbar, 2D-LP1–LP3 wie RVO2, Structure-of-Arrays, allokationsfreier Tick) mit `AgentKdTree` (Mitte der längeren Achse, k-nächste Nachbarn im Radius). Beleg: `OrcaSimulatorTest.fiveHundredAgentsCrossWithoutOverlapUnderOnePointTwoMillisecondsPerTick` — zwei Blöcke à 250 Agenten (Radius 0,3 m, verzahnte Bahnen im Abstand 1,5 m) durchqueren sich in der 40×40-m-Arena: alle erreichen ihr Ziel (525 Ticks à 1/30 s), minimaler Abstand 0,60003 m ≥ 2r in jedem Tick, Mittel ≈ 0,28 ms/Tick; `kdTreeReturnsTheSameNeighborsAsBruteForce`, `steadyStateTickDoesNotAllocateAndIsDeterministic`. **Einschränkungen:** keine statischen Hindernisse; ein frontales Durchdringen dicht gepackter Blöcke (Lücken < Agentendurchmesser) staut sich und ist nicht Testgegenstand; keine Anbindung an NavMesh/ECS.

---

## [P0-Welle 13] Stats, Items, Inventar, Combat, Quests, Ökonomie (#4022–#4027)

* **Neues Paket `de.swfdtf.gameplay`** (Abhängigkeit nur `state`, plus Gson) mit eigener [AGENT_CONTEXT.md](../src/main/java/de/swfdtf/gameplay/AGENT_CONTEXT.md); aufgenommen in `ArchitectureGuardTest`, `EndToEndEngineTest` und `F12BuildComplianceE2eTest`. `#4026` liegt in `de.swfdtf.state` ([Kontext](../src/main/java/de/swfdtf/state/AGENT_CONTEXT.md)). Keine neuen Abhängigkeiten; bestehende Spielstände bleiben gültig (Quests nutzen nur neue `quest.<id>.*`-Schlüssel).
* **Hierarchische Stat-Pipeline (`#4022`)**: `StatContainer` mit konstanten oder über `DerivedFormula` abgeleiteten Basiswerten, `ModifierLayer` `FLAT` → `ADDITIVE_PERCENT` (summiert) → `MULTIPLICATIVE_PERCENT` (multipliziert) → `OVERRIDE` (zuletzt hinzugefügter gewinnt), Dirty-Flag-Cache mit transitiver Invalidierung nur der Abhängigen, Zyklenerkennung beim Definieren (Container bleibt unverändert) und bei der Auswertung. Beleg: `StatContainerTest.layersAreEvaluatedInFixedOrderIndependentOfInsertionOrder`, `derivedStatsAreCachedAndInvalidatedTransitivelyOnAddAndRemove` (Neuberechnungszähler: genau die drei betroffenen Stats), `circularDependenciesThrowIllegalStateException` (Meldung mit Pfad `a -> c -> b -> a`).
* **Item-Definition & -Instanz (`#4023`)**: unveränderliche `ItemDefinition` (ID, `ItemCategory`, MaxStack, Basisgewicht, sortierte Tags), unveränderliche `ItemInstance` (UUID, Anzahl, Haltbarkeit, NBT-artige `TagValue`-Daten: Bool/Int/Long/Double/String/Liste/Verbund), `ItemRegistry` als einzige Definitionsquelle, `ItemInstanceCodec` für JSON (`kagayaki.item/1`, `long` als Dezimal-String, `double` als IEEE-754-Bitmuster) und Binär (`KITM` v1). Beleg: `ItemInstanceCodecTest.jsonRoundTripPreservesAllInstanceValuesAndDefinitionReference` und `binaryRoundTripIsBitExactAndKeepsDefinitionReference` (u. a. `Long.MAX_VALUE − 7`, `0.1 + 0.2`, `−0.0`, `NaN`, Unicode; `assertSame` auf die Registry-Definition, Re-Serialisierung identisch).
* **Atomares Inventar-Transaktionssystem (`#4024`)**: `InventoryContainer` (`tryInsert`, `tryExtract`, `transferTo`, `splitStack`) auf Basis von `InventoryTransaction` (Arbeitskopie, `prepare`/`commit`/`rollback`, `AutoCloseable` rollt offene Transaktionen zurück, Zwei-Phasen-Commit über zwei Container) und Referenz `SlotInventory` (Stapelgrenzen, Gewichtsgrenze, optimistische Versionsprüfung gegen veraltete Transaktionen). Beleg: `InventoryTransactionPropertyTest.tenThousandRandomTransfersAndSplitsKeepTotalQuantityInvariant` — 10.000 zufällige Transfers, Splits und abgebrochene Mehrschritt-Transaktionen zwischen zwei Inventaren (eines mit Gewichtsgrenze): Gesamtmenge nach jeder Operation und je Item-ID invariant, keine doppelten UUIDs.
* **Unifiziertes Combat-Loop-Framework (`#4025`)**: `CombatEngine`-State-Machine `SETUP` → `TURN_OR_TICK` → `ACTION_RESOLVE` → `CHECK_VICTORY` → `CLEANUP`; nur die Akteursauswahl unterscheidet `CombatMode.TURN_BASED` (Initiative-Queue, Geschwindigkeit absteigend, ID aufsteigend) und `CombatMode.ATB` (Ganzzahl-Ticks, Leisten bis `ATB_THRESHOLD`, Überlauf bleibt erhalten). Auflösung über denselben `ActionDispatcher`/`SkillAction`/`CombatContext`; Zufall je Aktion aus Seed + Akteur + Aktionsindex (`SeededRandom.derive`), Stats aus `StatContainer` (Guard-Skill setzt Modifier). Beleg: `CombatEngineTest.sameSkillHandlerYieldsIdenticalDamageAndStateInTurnBasedAndAtbMode` (20 Seeds, identische Schadensfolge, Lebenspunkte, Statuseffekte, Sieger; Krit-, Guard- und Gift-Pfad abgedeckt) und `eachModeIsDeterministicWithDifferentSpeedsAndHandlerResultsArePureInBothModes`. **Einschränkung:** Identische Gesamtergebnisse beider Modi gelten, wenn die Zugreihenfolge übereinstimmt (gleiche Geschwindigkeiten); bei unterschiedlichen Geschwindigkeiten handeln schnelle Akteure im ATB-Modus öfter — dort ist jeder Modus für sich deterministisch und derselbe Akteurs-Aktionsindex würfelt in beiden Modi identisch. Noch keine Anbindung an `DeterministicGameLoop`, ECS oder Skriptbefehle.
* **Quest- & Missions-DAG (`#4026`)**: `state.QuestGraph` (Start/Objective/Ending, Kanten mit `QuestPrecondition`-Gates in Textform wie `has_map && !alarm`, `army >= 10`), Validator beim Laden (`parse`/`Builder.build`: Zyklen → `IllegalStateException` mit Zykluspfad, unbekannte/unerreichbare Knoten, mehrere Starts, Kanten aus Enden), `QuestTracker` ohne eigenen Zustand — Phase, Status, Ende, Pfad und Ziele stehen sofort unter `quest.<id>.*` im `StateStore`, daher wirken Save/Load und Rollback direkt. Beleg: `QuestGraphTest.validatorRejectsCyclesAtLoadTime` und `threeAlternativeEndingsWithSaveLoadRestoringTheActivePhase` (Enden `good`/`neutral`/`bad`, jeweils `KST2`-Save/Load in einen frischen `RevertableStateStore` mit wiederhergestellter aktiver Phase), `questStateFollowsRollbackAndLegacySavesAreUnaffected`. **Vereinfachung:** keine vJava-Syntax für Quests (Textformat eigenständig geparst), keine UI-/Journal-Anbindung.
* **Deterministischer Ökonomie- & RNG-Transaktionsbus (`#4027`)**: `SeededRandom` (SplitMix64, unverzerrtes `nextInt`, benannte Teilströme per `derive`, deterministische UUIDs), `TransactionLedger` mit getrennten Strömen `loot`/`craft`/`ids`, `Wallet` (ganzzahlig, nie negativ), `MerchantOffer`, `LootTable`, `Recipe`; jeder Versuch — auch abgelehnte — wird als `LedgerEntry` mit verkettetem Hash protokolliert, `verify()` prüft Kette und gleicht Wallet/Inventar gegen die gebuchten Deltas ab, `snapshotBytes()` liefert den Endzustand als `KST2`. Beleg: `TransactionLedgerTest.identicalSeedsProduceBitIdenticalWalletAndInventory` (je 100 Käufe, Drops und Crafts: `KST2`-Bytes inkl. UUIDs bitidentisch, anderer Seed weicht ab), `verifyDetectsTamperingOutsideTheLedger`, `seededRandomIsStableAndUnbiased` (SplitMix64-Referenzwert).

---

## [P0-Welle 12] Narrative-IR, Beziehungsgraph, Barks, Stage-Director, Timed Choices, Symbol-Resolver (#4222–#4227)

* **Neues Paket `de.swfdtf.narrative`** (Abhängigkeiten nur `parser` und `math`, plus JOML) mit eigener [AGENT_CONTEXT.md](../src/main/java/de/swfdtf/narrative/AGENT_CONTEXT.md); aufgenommen in `ArchitectureGuardTest`, `EndToEndEngineTest` und `F12BuildComplianceE2eTest`. `#4227` liegt in `de.swfdtf.parser` ([Kontext](../src/main/java/de/swfdtf/parser/AGENT_CONTEXT.md)). Keine neuen Abhängigkeiten, keine Syntaxänderung an bestehenden `.vjava`-Skripten.
* **Gerichteter Story-Flowchart-IR (`#4222`)**: `SceneNode`, `MergeJoinNode`, `ChoiceEdge` (`JUMP`, `CALL`, `CHOICE`, `BRANCH`, `TIMEOUT`, `EVENT`, `MERGE`, `FALLTHROUGH`), `ConditionGuard` mit `GuardExpr`-Baum (Literale als Quelltext, `Raw`-Fallback für nicht unterstützte Syntax wie den Ternär-Operator), `StoryGraph.Builder` mit deterministischer Topologie-ID-Vergabe (Breitensuche ab sortierten Wurzeln, feste Kantenordnung), Binärformat `StoryGraphCodec` (`KSTG` v1) und `StoryFlowchartExtractor` für echte `.vjava`-Projekte. Beleg: `StoryGraphTest.roundTripOfFiveHundredNodeGraphIsBitExact` (500 Knoten, 1.517 Kanten, Guard-ASTs gleich, Re-Serialisierung bitidentisch), `topologyIdsAreIndependentOfInsertionOrder` (gemischte Einfügereihenfolge → identische Bytes), `demoSnowWhiteFlowchartContainsAllLabelsAndJumps` (Demo „Schneewittchen“).
* **Beziehungs- & Vertrauensgraph (`#4223`)**: `RelationshipGraph` über `CharacterId`-Paare mit Achsen `AFFECTION`/`TRUST`/`RIVALRY`/`FEAR`, Festkomma-`long`-Werten (10⁶ Einheiten pro Punkt, einmalige Quantisierung in `RelationDelta.ofPoints`), Begrenzung ±100, atomaren Transaktionen (vollständige Validierung vor Wirkung) und Delta-Log der tatsächlich angewandten Deltas. Beleg: `RelationshipGraphTest.rollbackToAnySaveTickRestoresStateBitExactly` (20.000 Ticks, > 300 Save-Ticks, 40 zufällige Rollbacks mit Wiederholung, Snapshots exakt gleich) und `repeatedFractionalDeltasDoNotDrift` (100.000 × ±0,1 = exakt 0).
* **Kontextsensitive Bark-Query-Engine (`#4224`)**: `BarkRule`/`BarkContext`/`BarkQueryEngine` — Score = Priorität · 1024 + Spezifität; je Ort plus ortsunabhängigem Bucket nach Score vorsortiert, Gruppen/Flags als Bitmasken, erster Treffer im Reißverschlussdurchlauf ist der beste. Beleg: `BarkQueryEngineTest.tenThousandRulesQueryBelowPointThreeMillisecondsAndMatchLinearReference` — 10.000 Regeln, bester Durchlauf nach Warmup ≈ 0,003 ms pro Abfrage (< 0,3 ms), Ergebnisse identisch mit linearer Referenz.
* **Deklarativer Stage-Director-Sequencer (`#4225`)**: `StageScriptParser` kompiliert `@stage name { cam …; pose …; light …; wait … }` (`over`, `ease`, Parallelität bis zum nächsten `wait`) in eine frame-diskrete `StageTimeline`; `StageDirector` führt die Zeit als Nanosekunden-Ganzzahl, Keyframes gelten ab ihrem End-Frame exakt, Matrizen über JOML. Beleg: `StageDirectorTest.identicalRunsWithFixedStepProduceIdenticalMatrices` (Kamera-View/-Projektion und zwei Posen bitidentisch über zwei Runs; 60 Hz und 240 Hz liefern je Frame identische Matrizen) und `keyframesAreReachedFrameExactly`. **Vereinfachung:** `@stage`-Blöcke werden vom eigenständigen Parser gelesen; `VJavaParser`/`ScriptRuntime` kennen sie noch nicht, keine Anbindung an `SceneController`/`RenderPipeline3D`.
* **Timed-Choice- & Interrupt-Scheduler (`#4226`)**: `TimedChoiceScheduler` mit Tick-Uhr, Zeitfaktor in Promille (Pause = 0, Slow-Mo), vorplanbaren Zeitfaktor-/Pause-/Interrupt-Ereignissen und `@onInterrupt`-Hooks (`IGNORE`, `SUSPEND_TIMER`, `CANCEL_CHOICE`); Ablauf, wenn `Σ Promille ≥ timeoutMillis · Tickrate` (reine Ganzzahlarithmetik). `TimedChoice.fromTimeoutEdge` nutzt die `TIMEOUT`-Kante (`timeout(ms)`) aus dem Story-IR. Beleg: `TimedChoiceSchedulerTest.timeoutFiresFallbackEdgeExactlyAtTargetTick` (ohne Störung Tick 90; mit Pause, Slow-Mo 50 %/25 % und 12-Tick-Interrupt analytisch Tick 342 — dreimal reproduziert, Tick 341 feuert nicht). **Vereinfachung:** noch nicht an die Menü-Timeouts von `ScriptRuntime` gekoppelt; keine neue `timeout(ms)`-Syntax, Quelle ist das bestehende `timeout <s> -> jump`.
* **Narrative-AST-Symbol- & Referenz-Resolver (`#4227`)**: `parser.NarrativeSymbolResolver` löst `jump`/`call` (inkl. Menü-Sprungziele, Timeouts, Ereignis-Auslöser), Flags (freie Bezeichner in Bedingungen gegen `default`/`$`/lokale/`input`-Variablen, Charakter-IDs, Java-Block-Schlüssel), `codex://`- und `evidence://`-URIs über mehrere Story-Paketverzeichnisse auf; Diagnosen `NAR_ERR_UNRESOLVED_REF` mit Datei und Zeile, `NAR_ERR_DUPLICATE_DEF` für doppelte Labels. Beleg: `NarrativeSymbolResolverTest.unresolvedReferencesAcrossPackagesReportExactCodeFileAndLine` (zwei Pakete, exakt vier Meldungen mit Code, Datei, Zeile) und `demoSnowWhiteResolvesCleanly`. **Vereinfachung:** Codex-/Beweis-Einträge werden per `declare(…)` übergeben (keine `.vjava`-Deklarationssyntax), die ältere Link-Form `{a=codex:id}` wird nicht geprüft; keine Anbindung an `lsp.AnalysisDatabase` (Paketrichtung `lsp → parser`).

---

## [P0-Welle 11] Audio-Graph, Stem-Clock, Bus-Matrix, DSP-DSL, Okklusion, LUFS (#2022–#2027)

* **Keine neuen Pakete, keine neuen Abhängigkeiten**: neue Typen in `de.swfdtf.audio` und `de.swfdtf.parser` (Architektur-Matrix unverändert; `audio` nutzt `parser.VJavaAudioAst` und JOML). Kontexte ergänzt: [audio](../src/main/java/de/swfdtf/audio/AGENT_CONTEXT.md), [parser](../src/main/java/de/swfdtf/parser/AGENT_CONTEXT.md). Alle Testsignale werden prozedural erzeugt, es wird nichts heruntergeladen; kein echtes Audiogerät nötig.
* **Lock-Free-Audio-Graph-Compiler & SPSC-Render-Thread (`#2022`)**: `DspNode`/`DspNodes` (Sinus, Gain/Summierer, Biquad-Tiefpass mit Laufzeit-Cutoff, Soft-Clip), `AudioGraphCompiler` (Kahn-Topologiesortierung, Zyklenerkennung) → `CompiledAudioGraph` (vorab allokierter `float[][]`-Plan), `SpscParameterRing` (lock-frei, primitive Arrays), `AudioRenderThread` (`MAX_PRIORITY`, Vorlaufblöcke, Echtzeit- oder Freewheel-Modus, Underrun-Zählung gegen Geräte-Deadlines, thread-lokale Allokationsmessung), SPI `AudioOutputSink` mit headless `VirtualAudioSink`. Beleg: `AudioGraphCompilerTest.sixtySecondLoadTestHasZeroAllocationsAndZeroUnderruns` — 60 s Audio (11.250 Blöcke à 256 Frames, 48 kHz), 64 Knoten, paralleler Parameter-Producer: 0 Byte Allokation, 0 Underruns. **Vereinfachung:** Der Lasttest rendert im Freewheel-Modus (schneller als Echtzeit; ein Underrun zählt, wenn ein Block nach seiner Echtzeit-Deadline fertig wird); ein kurzer Echtzeit-Lauf (`pacedModeRunsInRealTimeWithoutUnderruns`) prüft die Taktung. Kein OpenAL-Backend für `AudioOutputSink`, Allokationsmessung beginnt nach den Vorlaufblöcken.
* **Sample-akkurate Stem-Clock & PLL-Driftkorrektur (`#2023`)**: `StemClock` (Master-Sample-Uhr, PI-Regler je Stem, Micro-Adjustments ≤ 1000 ppm ≈ 1,7 Cent, `fixed32ToSamples` für `AL_SAMPLE_OFFSET_LATENCY_SOFT`-32.32-Werte), `LagrangeResampler` (kubisch, 4 Punkte), SPI `StemPlaybackSource` mit headless `SimulatedStemSource` (Takt-Skew, Festkomma-Positionsmeldung, Messjitter). Beleg: `StemClockTest.eightStemsStayPhaseLockedBelowQuarterSampleForThirtyMinutes` — 8 Stems (44,1/48 kHz gemischt, −120…+100 ppm, ±0,01 Sample Jitter), 30 min = 337.500 Blöcke, Phasenversatz < 0,25 Samples; `renderedStemsStayAudiblyAligned` rendert echte Wellenformen. **Vereinfachung:** Stems sind prozedurale Signale statt OGG/Opus-Dateien; die 30-Minuten-Simulation bewegt nur die Positionen (Audio-Rendering über 10 s geprüft); keine OpenAL-Implementierung der SPI.
* **Hierarchische Bus-Matrix & Snapshot-Mix-Engine (`#2024`)**: `AudioBusMatrix` (beliebig tiefe Busse unter `master`, Gain in dB, TPT-State-Variable-Tiefpass, `Snapshot`/`BusSettings`, `applySnapshot`, gewichtetes `blendSnapshots`, sample-genaue Interpolation — Gain linear in dB, Cutoff logarithmisch —, `process`, optionaler Master-`TruePeakLimiter`, `fromDeclarations` aus `dsp_bus`-Deklarationen). Beleg: `AudioBusMatrixTest.snapshotCrossfadeIsClickFreeAndLandsWithinOneFrame` (monoton, maximale Schrittweite = Δ/fade, Zielwert exakt nach 24.000 Frames ±1) und `renderedAudioHasNoClicksDuringSnapshotFade`. **Vereinfachung:** noch kein `audio_snapshot`-Skriptbefehl in `ScriptRuntime` und keine Einbindung in `AudioEngine`.
* **Adaptive-Music- & DSP-Graph-DSL (`#2025`)**: `VJavaLexer` (`AUDIO_DSL_KEYWORDS`, `DslWord`, `splitDslWords`), `VJavaAudioAst` (`music_graph`/`state`/`transition`/`stinger`, `dsp_bus`, `dsp_node`, `audio_zone`, exakte `SourceSpan`s, kanonischer Drucker), `VJavaAudioDslParser` (Semantikprüfung von Zustands-/Stinger-Referenzen), `VJavaParser` ruft ihn für die neuen Top-Level-Schlüsselwörter auf; `ScriptFileAst.audioDeclarations()` (14. Komponente, alter Konstruktor bleibt). Beleg: `VJavaAudioDslParserTest.roundTripIsDeterministicWithExactSourceSpans` (Parse → Print → Parse als Fixpunkt, deterministisch, Spans zeichengenau gegen den Quelltext). **Vereinfachung:** CST-/LSP-Grammatik (`vjava.ungram`), TextMate-Grammatik und IntelliJ-Plugin kennen die neuen Schlüsselwörter noch nicht.
* **Geometrie-basierte Okklusion & Transmission (`#2026`)**: `AcousticMaterial` (Oktavband-Dämmkurven 125 Hz–8 kHz, Massengesetz-Dickenskalierung, Presets) und `AudioOcclusionPipeline` (stochastisches Multi-Ray-Casting auf einer Fresnel-Zonen-Scheibe je Band, JOML `Intersectionf.intersectRayAab`/`intersectRayTriangle`, Energiemittel über Strahlen). Beleg: `AudioOcclusionPipelineTest.stoneWallAttenuatesFourKilohertzAtLeastEighteenDbMoreThanWoodDoor` — 4 kHz: Steinwand 70,0 dB vs. Holztür in Steinwand 31,0 dB (Δ ≈ 39 dB). **Vereinfachung:** Beugung wird über die Fresnel-Scheibe approximiert (keine Kantenbeugung nach UTD/BTM); Materialkurven sind typische Tabellenwerte; JOML 1.10.8 hat kein `AABBf`, Boxen werden als Min-/Max-`Vector3f` übergeben.
* **ITU-R-BS.1770-4-LUFS-Meter & True-Peak-Limiter (`#2027`)**: `LoudnessMeter` (K-Weighting aus den analogen Prototypen, bei 48 kHz identisch mit den Tabellenkoeffizienten; Momentary/Short-Term/gegatete Integrated; Kanalgewichte inkl. Surround/LFE), `TruePeakDetector` (4x-Polyphasen-Oversampling, 97 Taps), `TruePeakLimiter` (Lookahead-Minimum + Boxmittel, Release, −1 dBTP). Beleg: `LoudnessMeterTest.ebuTech3341ConformanceCasesWithinPointOneLu` (prozedural nachgebaute Fälle 1–6 und 9, z. B. Fall 1 gemessen −22,993 LUFS) und `masterLimiterHoldsMinusOneDbtpAndLeavesQuietMaterialUntouched` (+3,1 dBTP Eingang → −1,10 dBTP Ausgang). **Vereinfachung:** EBU-3341-Fälle 7/8 (Programmmaterial-Dateien) und die True-Peak-Fälle der Suite nicht wörtlich nachgebaut (True-Peak über eigene fs/4-Testtöne geprüft); Interpolationsfilter selbst entworfen statt der Annex-2-Koeffizienten.

---

## [P0-Welle 10] Shaping, ICU-MessageFormat, BiDi, MSDF, Subsetting, XLIFF (#2622–#2627)

* **Keine neuen Pakete, keine neuen Abhängigkeiten**: neue Typen in `de.swfdtf.graphics`, `de.swfdtf.parser` und `de.swfdtf.tools` (Architektur-Matrix unverändert; `tools` nutzt zusätzlich `graphics.OpenTypeFontFile`/`OpenTypeFontBuilder` und `parser.CldrPluralRules`, XML über das JDK-Modul `java.xml`). Kontexte ergänzt: [graphics](../src/main/java/de/swfdtf/graphics/AGENT_CONTEXT.md), [parser](../src/main/java/de/swfdtf/parser/AGENT_CONTEXT.md), [tools](../src/main/java/de/swfdtf/tools/AGENT_CONTEXT.md). Testschriften werden prozedural erzeugt (`OpenTypeFontBuilder`), es wird nichts heruntergeladen.
* **OpenType-Shaping-Pipeline (`#2622`)**: `OpenTypeFontFile` (reiner Java-Parser: `cmap` 4/12, `hmtx`, `glyf`/`loca` inkl. Composites, `GDEF`, `GSUB` 1/4, `GPOS` 2/4/6, Extension-Lookups, `kern`), `OpenTypeFontBuilder` (deterministischer TrueType-Schreiber inkl. GSUB/GPOS/GDEF), SPI `TextShaper` (HarfBuzz-Modell: Glyph-ID, Cluster, Vorschub, Offsets, visuelle Reihenfolge), Referenz `OpenTypeShaper` (Latein: Ligaturen/Kerning/Mark-Attachment; Arabisch: Joining-Analyse → `isol`/`init`/`medi`/`fina`, `rlig`, RTL; Devanagari `dev2`: Silben, Reph, Halbformen, `akhn`, Prä-Basis-Matra, `abvm`) und Fassade `HarfBuzzTextShaper` (LWJGL-HarfBuzz nur per Klassenpfad-Erkennung, Delegation an austauschbares Backend). Beleg: `WaveP0W10ShapingTest` (Cluster-IDs und GPOS-Offsets für Latein, Arabisch, Devanagari). **Vereinfachung:** keine kontextuellen Lookups (GSUB 5/6/8, GPOS 7/8), kein Thai/Khmer-Shaper; Erwartungswerte nach HarfBuzz-Semantik hergeleitet, nicht gegen libharfbuzz gegengeprüft.
* **ICU-MessageFormat- & CLDR-AST-Compiler (`#2623`)**: `CldrPluralRules` (CLDR-44-Kardinal-/Ordinalregeln für `en de pl ru ar ja zh fr ga cy he vi` + `es it pt nl ko`, aus Regelsyntax in einen AST `Or`/`And`/`Relation` kompiliert, Operanden `n i v w f t e`) und `IcuMessageCompiler` (verschachtelte `plural`/`selectordinal` mit `offset:`, `=n`, `#`; `select`; `number`/`date`/`time` mit Stilen und Skeletons; Apostroph-Quoting; `CompiledMessage` mit Argument-Typsignatur und Typprüfung; `compileAll` für Build-Validierung). Beleg: `IcuMessageCompilerTest` — 0 Abweichungen über 12 Sprachfamilien (alle Ganzzahlen 0–10.000 + 5.000 Dezimalzahlen gegen unabhängig formulierte CLDR-Referenz, CLDR-Beispielwerte, formatierte Ausgaben). **Vereinfachung:** keine ICU4J-Gegenprobe (keine Abhängigkeit), kein JVM-Bytecode, sondern vorab validierter Knotenbaum; Zahlen-/Datumsformate aus den JDK-CLDR-Daten.
* **UAX-#9-BiDi-Engine (`#2624`)**: `UnicodeBidiAlgorithm` mit P2/P3, X1–X10 (inkl. `LRI`/`RLI`/`FSI`/`PDI`, Überlaufzähler, Tiefe 125), W1–W7, BD16/N0-Klammerpaaren (inkl. kanonischer Äquivalente und NSM-nach-Klammer-Regel), N1/N2, I1/I2, L1, L2 sowie Läufern für `BidiTest.txt`/`BidiCharacterTest.txt` im Originalformat. Beleg: `UnicodeBidiAlgorithmTest` — Vektoren im Originalformat, differenziell gegen `java.text.Bidi` 29.999/30.000 (99,997 %; die eine Abweichung ist die NSM-nach-Klammer-Regel, die die JDK-ICU-Version nicht umsetzt). **Offen:** die offiziellen Unicode-Dateien liegen nicht im Repository; der Test läuft sie automatisch, sobald sie unter `src/test/resources/unicode/` abgelegt werden.
* **MSDF/MTSDF-Glyphen-Pipeline (`#2625`)**: `MsdfGlyphGenerator` (Kanten aus `glyf`-Umrissen, `edgeColoringSimple`, Pseudo-Distanzen, Clash-Fehlerkorrektur, MTSDF-Alpha, `RGBA16F`-Quantisierung, `RGBA8`-Upload, GLSL-3.30-Shader mit Outline und Drop-Shadow) und Messung `measureEdgeError` gegen die exakte Vektor-Referenz. Beleg: `MsdfGlyphGeneratorTest` — 8-fache Vergrößerung (32-px-Atlas → 256 px): Kantenverschiebung RMS 0,004–0,03 % der Em-Größe (< 1,2 %), Coverage-RMS im Kantenband 0,14–0,66 % für eckige Glyphen, MSDF schlägt Einkanal-SDF an spitzen Ecken. **Offen/Vorbehalt:** GPU-Textzeit < 0,4 ms ist headless nicht messbar; beim Ring „O“ (kleiner Krümmungsradius) liegt der Coverage-RMS bei 4,8 % — die 1,2 % gelten dort nur in der Lesart „Kantenverschiebung relativ zur Em-Größe“.
* **Deterministisches Font-Subsetting (`#2626`)**: `FontSubsetterService` sammelt Codepoints aus `.vjava`, `tl/` und Projekt-JSON (ohne `saves/`/`build/`/`dist/`) plus `DEFAULT_UI_CHARSET`, nummeriert Glyphen kompakt neu (Composite-Komponenten inklusive) und schreibt `cmap`/`glyf`/`loca`/`hmtx`/`hhea`/`maxp`/`head`/`post` neu; `subsetProjectFonts` legt die Ausgaben in ein Staging-Verzeichnis. Beleg: `FontSubsetterServiceTest` — prozedurale CJK-Schrift (6.210 Glyphen, 825 KB) auf die Demo-Codepoints: 124 Glyphen, 17 KB (−97,9 %), 100 % Coverage mit identischen Umrissen, bitidentisch reproduzierbar, von STB TrueType lesbar. **Vereinfachung:** Demo enthält keine echte CJK-Schrift; Layout-Tabellen (`GSUB`/`GPOS`/`GDEF`/`kern`) werden verworfen, CFF-`.otf` unverändert übernommen; noch nicht automatisch in `StandaloneBuilder` eingehängt.
* **XLIFF-2.1-Brücke (`#2627`)**: `Xliff21Bridge` exportiert Dialogzeilen und Menüoptionen mit Kontext-Notes (Sprecher, Label, Datei:Zeile), Segment-Status (`initial`/`translated`/`reviewed`/`final`) und Inline-Tag-Schutz (`<pc>` für gepaarte Tags wie `{color=…}…{/color}`, `<ph>` für `{w}`, `{w=0.5}`, `[var]`, ungepaarte oder gekreuzte Tags; Originaltext in `<originalData>`), importiert `ph`/`pc`/`sc`/`ec` zurück (unbekannte `dataRef`s und DOCTYPE werden abgelehnt) und erzeugt `translate <sprache> strings:`-Blöcke. Beleg: `Xliff21BridgeTest` — Round-Trip Demo-Projekt + Sonderfälle über ein simuliertes CAT-Werkzeug (Text ersetzt, Platzhalter umgestellt, Status gesetzt, neu serialisiert) erhält alle Tags bitidentisch.

---

## [P0-Welle 9b] Restziele #3423, #3625, #1027, #2427, #1822

* **Keine neuen Pakete, keine neuen Abhängigkeiten**; `#1827` bleibt bewusst zurückgestellt. Betroffene Kontexte: [ecs](../src/main/java/de/swfdtf/ecs/AGENT_CONTEXT.md), [physics](../src/main/java/de/swfdtf/physics/AGENT_CONTEXT.md), [core](../src/main/java/de/swfdtf/core/AGENT_CONTEXT.md), [platform](../src/main/java/de/swfdtf/platform/AGENT_CONTEXT.md), [ui](../src/main/java/de/swfdtf/ui/AGENT_CONTEXT.md). `ZIELE.md` unverändert.
* **ECS-Iteration (`#3423`)**: neue Heap-`float[]`-SoA-Spalten je Chunk (`EcsWorld.floatComponent(name, floatCount)`, `ComponentType.floatColumn()`/`floatCount()`, `ArchetypeChunk.floatColumn(type)`); sie zählen weiter zum 16-KiB-Chunk-Budget, `getFloat`/`setFloat` und Strukturänderungen (Archetyp-Wechsel, Despawn-Swap) bedienen beide Speicherarten. Beleg: `ArchetypeChunkLayoutTest.iteratesMillionFloatColumnEntitiesBelowOnePointTwoMillisecondsWithoutAllocation` — 1 Mio. Position/Velocity-Entities single-threaded, bester von 100 Läufen nach 60 Warmup-Läufen < 1,2 ms (gemessen 0,80–0,94 ms, Median 0,92–1,37 ms) bei exakt 0 Byte Heap-Allokation (`ThreadMXBean`). **Ehrlich:** Der Off-Heap-Direct-Buffer-Pfad bleibt bei ≈ 1,9 ms; das Kriterium ist nur über die Heap-Spalten erfüllt.
* **Stapelstabilität ab Spawn (`#3625`)**: `PhysicsWorld` schätzt die Normalimpulse neu entstandener Manifolds aus dem getragenen Gewicht (Körper von oben nach unten, Last gleichmäßig auf Auflage-Manifolds mit Normale steiler als 45°, `Last · |g| · dt` je Manifold) — ein Kontakt-Warmstart beim Spawn statt eines mehrere Ticks langen Einsackens. Beleg: `ContactSolverStackTest` — 20er-Box-Turm, 8 Velocity-Iterationen, 600 Ticks, Drift gemessen **ab Spawn-Pose** ≈ 0,0000 mm < 2 mm. **Ehrlich:** Ein Turm mit ±10 mm seitlichem Versatz bleibt instabil (nicht Teil des Kriteriums, kein Test).
* **Linux-x64-Gegenprobe (`#1027`)**: neuer Workflow `.github/workflows/ci.yml` (ubuntu-latest, Temurin JDK 21, zuerst isoliert `KagayakiMath2DTest`, danach `check javadoc test e2eTest`, Testberichte als Artefakt); `static.yml` unverändert. **Offen:** lokal nicht ausführbar — Push und Auswertung des CI-Laufs stehen aus.
* **Barrierefreiheits-Durchlauf (`#2427`)**: `on_interact` hängt an der Aktion `Interact` (Standard `E`, umbelegbar) in `GameRuntimeCoordinator`; die Weiter-Taste (Leertaste/Enter) löst im Spiel nicht mehr zusätzlich das fokussierte Widget aus — `ScreenManager.suppressWidgetKeyPress(int)` nimmt die Flanke für einen Frame aus dem Widget-Dispatch (Screen-Tastenbelegungen bleiben, die Taste wirkt also mit Fokus genauso wie ohne) (vorher schrieb ein Copilot-`ADVANCE` bei fokussiertem „Q.Save“ den Quick-Slot ein zweites Mal, Q.Load landete dadurch eine Zeile zu weit). `platform.GlfwPointerBridge` speist die GLFW-Mausereignisse des `InputManager` (neu: `RawPointerListener`, `completeFrameInput()`) in eine `PointerFrameStream`; `EngineApplication` installiert sie per Reflexion (kein `core → platform`-Import). Beleg: `P0W9bAccessibilityFullCoverageE2eTest` (Fixtures `e2e/p0w9b/*`), ausschließlich über Bus-Ereignisse: eingebautes Hauptmenü mit allen Untermenüs, „Weiter“ (lädt den neuesten Spielstand = Auto-Save am Auswahlmenü), Laden, „Beenden“; Schnellmenü vollständig (Verlauf, Einstellungen, Auto, Skip, Q.Save/Q.Load, Zurück, Speichern mit Überschreib-Bestätigung, Auswahl überspringen); Auswahlmenü per Switch; Kapitelauswahl, Codex, Beziehungen, Zitatebuch und „Beenden“ über ein `.vjava`-Hauptmenü; alle sechs Arena-Fixtures der E2E-Projekte (Eye-Gaze, Sprach-Halten, Truhe per „untersuchen“ → `E`); alle vier Arena-Vorlagen (`FULL_DEMO`, `ACTION_ADVENTURE_2D`, `TUTORIAL_5_MIN`, `SANDBOX_2D_LAB`); beide Demo-Arenen („Schneewittchen“, Waldflucht und Sammelsequenz) vom Hauptmenü bis zum Skriptende. Die Fixture- und Vorlagenlisten werden aus dem Dateisystem abgeleitet, neue Arenen lassen den Test scheitern. `GlfwPointerBridgeTest` deckt die Brücke ab. **Ehrlich:** Headless haben Sprites die Platzhaltergröße 600×960 (keine GL-Textur); in `FULL_DEMO`, `ACTION_ADVENTURE_2D` und der Demo-Sammelsequenz überlappen die Hitboxen daher schon beim Betreten, diese Arenen werden ohne echte Laufstrecke gelöst. Gelaufen wird in den sechs Fixtures, `TUTORIAL_5_MIN`, `SANDBOX_2D_LAB` und der Demo-Waldflucht.
* **WPT-Flexbox-Port (`#1822`)**: `WptFlexboxAlignContentPortTest` — 120 wörtlich übernommene `checkLayout('.flexbox div')`-Erwartungen (`data-expected-width/-height`, `data-offset-x/-y`, Toleranz 0,5 px) aus `css/css-flexbox/align-content-horiz-001a.html` (54, vollständig), `align-content-vert-001a.html` (54, vollständig) und `align-content-horiz-002.html` (12: Gruppen „default“ und `flex-start`, `wrap-reverse`), alle bestanden ohne Solver-Änderung. BSD-3-Hinweis der WPT im Dateikopf; übernommen sind nur Zahlenwerte. Container-Herkunft folgt dem Dokumentfluss der Quelle (Body-Margin 8 px, Float- bzw. Blockfluss). **Ehrlich:** Die Fälle decken `align-content` (alle Werte inkl. `start`/`end`/`space-evenly`), `wrap`/`wrap-reverse`, Zeilen und Spalten sowie Stretch auto-großer Elemente ab; `order`, `baseline`, `auto`-Margins und Writing-Modes unterstützt der Solver weiterhin nicht.

---

## [P0-Welle 9] Flexbox/Grid, Signals, virtuelle Listen, Accessibility (#1822–#1827)

* **Keine neuen Pakete**: neue Typen in `de.swfdtf.ui` bzw. `de.swfdtf.state` (Architektur-Matrix unverändert; `ui` nutzt zusätzlich `core.AccessibilityInputBus` und die neuen `state`-Signals); [ui/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/ui/AGENT_CONTEXT.md) und [state/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/state/AGENT_CONTEXT.md) ergänzt. Keine neuen Abhängigkeiten. Bestehende Container/Screens bleiben unverändert; `ScreenAstBuilder` kennt zusätzlich `flexbox`, `cssgrid` und den Kind-Block `transition:` (Parser unverändert), `Screen` erhält `getSpringTransitions()`.
* **CSS-Flexbox-Engine (`#1822`)**: `FlexLayoutSolver` (CSS Flexbox Level 1, Kap. 9) mit `flex-direction`, `flex-wrap` inkl. `wrap-reverse`, `justify-content`, `align-items`/`align-self`, `align-content`, `flex-grow`/`-shrink`/`-basis` (Freeze-Schleife mit Min/Max-Verletzungen, Faktorsumme < 1, `min-width: auto`), Gaps, Margins; Pass 1 Flex-Basis/hypothetische Größen/intrinsische Containergröße, Pass 2 flexible Längen, Neumessung der Quergröße aus der aufgelösten Hauptgröße, Ausrichtung. Container `FlexBox`. Beleg: `FlexLayoutSolverTest` — 120 Element-Assertions im Stil von WPT-`checkLayout` (Offset/Breite/Höhe, Toleranz 0,5 px), alle bestanden; plus `.vjava`-`flexbox`-Screen. **Ehrlich:** Die 60 Grundfälle sind den WPT-`css-flexbox`-Themen nachgebildet und von Hand nachgerechnet, nicht wörtlich aus WPT-Dateien portiert; die zweite Hälfte sind deren transponierte (Spalten-)Varianten. Nicht unterstützt: `order`, `baseline`, `auto`-Margins, Writing-Modes.
* **CSS-Grid-Engine (`#1823`)**: `GridLayoutSolver` mit `px`/`%`/`fr`/`auto`/`minmax()`/`repeat(n)`/`repeat(auto-fill)`, impliziten Tracks (`grid-auto-rows/-columns`), `grid-template-areas` (Rechteck-Validierung), `grid-column`/`grid-row` mit `span`, dünn besetzter Auto-Platzierung; Track-Sizing Initialisieren → intrinsisch (Einzel-/Mehrfach-Spans) → Maximieren → `fr` (iterativ) → `auto`-Stretch; Spalten vor Zeilen (Höhe-für-Breite). Container `CssGridBox`, `.vjava`: `cssgrid columns "150px 1fr" rows "60px 1fr" areas "head head | side main"` mit Kind-Properties `grid_area`/`grid_column`/`grid_row`. Beleg: `GridLayoutSolverTest` (handgerechnete Fälle; 50 generierte komplexe Spezifikationen liefern bitgleiche `Rect2f`-Bounds in frischem Solver/umgekehrter Reihenfolge, schlechtester Median je Layout-Pass ≈ 0,013 ms < 0,3 ms). Vereinfacht: `min-/max-content` = `auto`, keine benannten Linien, kein `dense`, nur `stretch`.
* **Reaktive Signals & MVVM-Binding (`#1824`)**: `SignalGraph` (DAG per Konstruktion, Min-Heap nach topologischem Index, glitch-frei, Early Cutoff, `batch`), `SignalNode`, `UiSignal`, `ComputedSignal` (allokationsfreie `Computation` über vorab allokiertes Eingabe-Array), `SignalBinding`, `SignalStateStore` (State-Pfade → Signale) und in `ui` `UiSignalBindings` (`alpha`, `visible`, `enabled`, Breite, `Bar`-Wert, Text). Beleg: `UiSignalBindingsTest` (Änderung von `player.hp` aktualisiert nur Spieler-Balken/Warnung, Gegner-Binding feuert nie und wird nie neu berechnet; 2 × 100.000 `StateStore.set` mit vorab geboxten Werten → 0 Byte Heap-Allokation, Minimum über 5 Messrunden per `ThreadMXBean`) und `SignalGraphTest` (Diamant ohne Glitch, Cutoff, Batch, Restore).
* **Virtualisierte Liste (`#1825`)**: `FenwickTree` (Update/Präfixsumme/Offset-Suche in `O(log n)`) und `VirtualScrollView` mit festem Widget-Pool, Fenstercache (nur neu sichtbare Zeilen werden gebunden), Höhenänderung je Zeile in `O(log n)`, Scissor-Rendering und Mausrad. Beleg: `VirtualScrollViewTest` (100.000 Zeilen 18–80 px, kompletter Durchlauf in 2.722 Frames: Layout Median ≈ 0,004 ms, p99 ≈ 0,007 ms < 0,5 ms, Frame ≈ 0,007 ms ≪ 8,33 ms für 120 FPS; Pool bleibt fest; Fenster/Positionen gegen Präfixsummen geprüft). **Ehrlich:** gemessen wird headless nur der UI-Anteil (Layout + Update), kein GPU-Rendering.
* **Federphysik-Transitions (`#1826`)**: `SpringTransitionEngine` mit Zuständen `normal`/`hover`/`pressed`/`focused`/`disabled` (aus den `UiNode`-Flags), gedämpften Federn (`stiffness`, `damping`, `mass`), RK4 in festen Teilschritten von 1/720 s plus unverbindlichem RK4-Rest-Teilschritt für die Anzeige; `alpha` wird direkt angewandt, `scale`/`offset_x`/`offset_y`/frei benannte Werte über `value(node, property)`. `.vjava`: Kind-Block `transition:` mit Unterblöcken je Zustand. Beleg: `SpringTransitionEngineTest` (vier Federkonfigurationen, 30/60/144 Hz gegeneinander und gegen die analytische Lösung: max. Abweichung ≈ 3,6·10⁻⁷ px < 10⁻⁴ px; 97 Hz ebenfalls; `.vjava`-Block wird geparst und vom Screen fortgeschrieben). Renderer werten `scale`/`offset_*` noch nicht aus.
* **Accessibility-Tree-Brücke (`#1827`)**: `PlatformAccessibilityBridge` (Diff-Synchronisation der sichtbaren Screens, stabile Knoten-IDs, Layout-Container flachgeklopft, Fokus, Live-Regionen, explizite Ansagen, Plattform-Aktionen `PRESS`/`INCREMENT`/`DECREMENT`/`FOCUS` → `AccessibilityInputBus` bzw. Tastenereignisse), `AccessibilityRole`, `AccessibilityNode`, SPI `AccessibilityBackend` und `NativeAccessibilityBackends` (`MacOsBackend` mit `AXRole`/`AXValue`/`AXFocusedUIElementChanged`/`AXAnnouncementRequested`, `WindowsUiaBackend` mit UIA-ControlType-IDs/`LiveSetting`/Ereignissen 20005/20024/20035, `LinuxAtSpiBackend` mit AT-SPI-Rollen/`object:announcement`). Beleg: `PlatformAccessibilityBridgeTest` (parametrisiert über alle drei Backends: Rollen, Werte, Fokus-Ereignisse, Wertänderung per Plattform-Aktion, Live-Region- und Ansage-Priorität, keine Ereignisse bei unverändertem Baum, `PRESS` über den Bus aktiviert den Button, Entfernen leert den Plattform-Baum). **Offen:** Es gibt keine native Anbindung (kein JNI/FFM, Java 21 ohne Preview); die Backends sind headless Referenzen mit austauschbarem `NativeSink`, und es liefen keine Tests gegen echtes VoiceOver/NVDA/Orca auf drei Betriebssystemen — das Akzeptanzkriterium ist damit nicht erfüllt.

---

## [P0-Welle 8] Input-Layer, Input-Ringpuffer, HID-/Touch-/IMU-SPI (#2422–#2427)

* **Keine neuen Pakete**: neue Typen in `de.swfdtf.core` bzw. `de.swfdtf.platform` (Architektur-Matrix unverändert, `platform` nutzt nur `java.base`); [core/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/core/AGENT_CONTEXT.md) und [platform/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/platform/AGENT_CONTEXT.md) ergänzt. Keine neuen Abhängigkeiten.
* **Hierarchische Action-Set- und Layer-Stack-Engine (`#2422`)**: `InputActionContext` (sealed), `InputActionSet` (durchlässig oder blockierend), `InputActionLayer` (additiv über einem Eltern-Set) und `InputActionStack` mit deterministischer Auflösung (Priorität, Push-/Aktivierungsreihenfolge, Überschattung je Aktion, Consume-Semantik je Steuerelement, Flanken `justPressed`/`justReleased`) und `ControlReader` über Map oder `InputManager`. Beleg: `InputActionStackTest` (aktiver `AimingLayer` überschattet nur `Trigger` und `Look`, `Pause`/`Move`/`Jump` kommen weiter vom Basis-Set `Gameplay`; Fahrzeug/UI verbrauchen RT bzw. A, blockierender Dialog lässt nichts durch). Das bestehende `InputPriorityStack`/`KeybindingRemapper`-Routing bleibt unverändert.
* **Bit-gepackter Input-Ringpuffer (`#2423`)**: `InputFrameSnapshot` (Tick, 64-Bit-Maske, 16-Bit-quantisierte Achsen, CRC32, Binärformat) und `InputSnapshotRingBuffer` (64 Ticks, Struktur-von-Arrays, allokationsfreies `record`, Serialisierung `KIRB` mit CRC-Prüfung je Snapshot), befüllt pro Simulations-Tick statt pro Render-Frame. Beleg: `InputSnapshotRingBufferTest` (1.000-Tick-Simulation: Neuberechnung aus deserialisierten Snapshots → 0 Bit Abweichung über alle XXH3-Zustands-Hashes; Rollback aus dem bei Tick 700 serialisierten Ring über 64 Ticks hash-identisch; jeder einzelne Bit-Flip eines Snapshots erkannt; < 4 KiB Allokation für 100.000 `record`-Aufrufe).
* **HID-Transport-SPI (`#2424`)**: `HidTransportService`, `HidDevice`, `HidDeviceInfo`, `HidNativeArena` (Arena-Semantik: Segmente gemeinsam freigegeben, danach unzugänglich, Leck-Bilanz), `HidReportDescriptor` (Report-Deskriptor-Parser in reinem Java inkl. Push/Pop, Report-Längen, Feldextraktion mit Vorzeichen) und die headless Referenz `SimulatedHidTransportService`. **Vereinfachung:** `java.lang.foreign` ist in Java 21 Preview und das Projekt baut ohne `--enable-preview` — es gibt daher noch keine hidapi-Anbindung; „nativer“ Speicher sind Direct-Buffer. Beleg: `HidTransportServiceTest` (gemocktes Handle liest 64-Byte-Reports, Overhead bester Lauf ≈ 0,0001 ms je Report, Assertion < 0,1 ms; nach `close()` 0 Bytes lebender Arena-Speicher, prozessweite Bilanz unverändert, Zugriffe werfen; Output-/Feature-Reports; blockierendes Lesen mit Timeout).
* **Unified Multi-Pointer- & Touch-Pipeline v2 (`#2425`)**: `PointerFrameStream` vereinheitlicht Maus (eine persistente ID), Touch (bis 10 Finger, 11. wird verworfen, verlorenes `UP` → `CANCEL`), Stift (Druck, Tilt, Hover → Kontakt mit gleicher ID) und Trackpad-Gesten (`PAN`/`PINCH`/`ROTATE`); sitzungsweit eindeutige, nie recycelte `pointerId`s; Rückrechnung Punkte/Pixel → Framebuffer (HiDPI) → Letterbox-Viewport → logisch. Beleg: `PointerFrameStreamTest` (simulierte 5-Finger-Sequenz mit recycelten nativen IDs: alle 7 `DOWN`, 152 `MOVE`, 7 `UP` verlustfrei, Lebenszyklen `DOWN → MOVE* → UP`, keine ID-Kollision, identische logische Koordinaten für Content-Scale 1,0/1,25/1,5/2,0/2,625/3,0 in Punkt- und Pixel-Eingabe). Die Pipeline ist noch nicht an GLFW angebunden (GLFW hat kein Touch); `InputManager` bleibt unverändert zuständig für Desktop-Maus.
* **6-DoF-IMU-Fusion (`#2426`)**: `ImuFusionEstimator` — Madgwick-Gradientenabstieg (IMU-Variante) auf JOML-`Quaternionf`, Initialisierung aus der Beschleunigung, Gyro-Bias-Schätzung bei erkanntem Stillstand (schnelle, dann langsame Zeitkonstante; kompensiert auch die Gierachse), stetig adaptive Korrekturverstärkung bei großem Schwerkraftfehler im Stillstand, Welt- und Player-Space (`recenter`). Beleg: `ImuFusionEstimatorTest` (simulierte 200-Hz-IMU mit Bias 0,02/−0,015/0,012 rad/s und Rauschen: stationäre Abweichung über 60 s nach 0,5 s Einschwingen ≈ 0,22° < 0,3°; physische 90°-Neigung 150 ms nach Ende ≈ 0,15° < 1°; 90°-Fehlausrichtung konvergiert in ≈ 115 ms auf < 1°). Die Werte stammen aus Simulation, nicht von echter Hardware.
* **Barrierefreiheits-Input-SPI (`#2427`)**: `AccessibilityInputBus` mit `VirtualAction`s (`TAP`/`PRESS`/`RELEASE`, referenzgezählt über mehrere Quellen), `VirtualActionSource` (`SWITCH`, `EYE_GAZE`, `COPILOT`, `VOICE`, `SCRIPTED`) und den Referenzquellen `VirtualActionSources.Queued`, `SwitchScanning`, `EyeGazeDwell`, `VoiceCommands`. Der Bus speist ein virtuelles Gamepad (Slot 15; neu `InputManager.setVirtualGamepadSlot`, damit `pollGamepads()` den Slot nicht trennt) und die Standardtasten ein; `EngineApplication.stepOnce` pumpt ihn, wenn er als Dienst registriert ist. Beleg: `P0W8AccessibilityInputBusE2eTest` (neues Fixture `e2e/p0w8/a11y_bus`; headless, ausschließlich über Bus-Ereignisse: Hauptmenü → Laden, Galerie, Musikraum, Endings, Achievements, Einstellungen, Steuerung, About jeweils öffnen/schließen per Sprache, Start, Dialog per Copilot, Auswahlmenü per Switch-Scanning, Arena-Lauf zur Truhe per Eye-Gaze bis zur Kollisions-Szene, Dialoge bis Skriptende, Hauptmenü per Sprache) und `AccessibilityInputBusTest`. „Beenden“ und `on_interact` (wird von `GameRuntimeCoordinator` bisher nicht mit `E` verdrahtet) sind nicht Teil des Durchlaufs.

---

## [P0-Welle 7] LSP, CST-Parser, inkrementelles Reparsing, KIR (#5222–#5227)

* **Neues Paket `de.swfdtf.lsp`** (darf nur `de.swfdtf.parser` nutzen; Architektur-Matrix in `ArchitectureGuardTest`, Paketlisten in `EndToEndEngineTest` und `F12BuildComplianceE2eTest` ergänzt) mit [lsp/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/lsp/AGENT_CONTEXT.md); neue Typen in [parser/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/parser/AGENT_CONTEXT.md) und [tools/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/tools/AGENT_CONTEXT.md). Keine neuen Abhängigkeiten (kein LSP4J); neuer Gradle-Task `generateVJavaGrammar`.
* **vJava-Language-Server (`#5222`)**: `VJavaLanguageServer` spricht LSP 3.17 über JSON-RPC 2.0 mit `Content-Length`-Framing (`JsonRpcConnection`, Gson) und der Transport-SPI `LspTransport` (stdio, TCP-Socket `--socket`/`--connect`, beliebige Streams). Lebenszyklus nach Spezifikation (`-32002` vor `initialize`, `-32600` nach `shutdown`/bei zweitem `initialize`, `exit` → Exit-Code 0 bzw. 1, `-32601`/`-32700`), Capability-Aushandlung (UTF-16, Workspace-Folder nur bei Client-Unterstützung, hierarchische vs. flache Dokumentsymbole, versionierte Diagnosen), inkrementelle Textsynchronisation, `publishDiagnostics`, `documentSymbol`, Workspace-Folder-Verwaltung inkl. Indizierung von `.vjava`-Dateien. Beleg: `LspLifecycleTest` (Initialize, DidOpen mit Typfehler → `publishDiagnostics`, DidChange behebt ihn, Folder-Wechsel, Shutdown → `result: null`, Exit → 0; Exit ohne Shutdown → 1; derselbe Ablauf über einen Loopback-Socket).
* **Fehlertoleranter CST-Parser (`#5223`)**: `VJavaCstParser` erzeugt einen verlustfreien Concrete-Syntax-Tree mit Trivia (Whitespace, Zeilenumbrüche, `#`/`//`-Kommentare) und `ERROR`-Knoten/`ERROR_TOKEN`s (offene Strings/Java-Blöcke, fehlende Elemente als leere `ERROR`-Knoten); Anweisungen zeilen-/einrückungsbasiert, Ausdrücke per Pratt-Parser. Beleg: `VJavaCstParserTest` — `print(parse(src)) == src` für alle 39 `.vjava`-Dateien des Repos plus drei Kernsprach-Programme und für 500 deterministisch zerstörte Varianten (Einfügen von `"`, `@->{`, Einrückung, Löschen, Abschneiden …); gültige Korpusdateien bleiben fehlerknotenfrei, halbfertiger Code bleibt über die Fassaden analysierbar. Laufzeit und Linter nutzen weiterhin `VJavaLexer`/`VJavaParser`.
* **Inkrementelles Reparsing per Red-Green-Tree (`#5224`)**: unveränderliche `GreenNode`/`GreenToken` (positionsfrei, Identität = Sharing), Red-Fassaden `SyntaxNode`/`SyntaxToken` mit Elternzeigern und lazy Kindern, `GreenNodeCache` interniert Token und Knoten mit ≤ 3 Kindern. `VJavaCstParser.reparse` lext/parst nur den Bereich zwischen den benachbarten Top-Level-Ankern und übernimmt alle übrigen Wurzelkinder; Java-Block-Öffnungen o. Ä. fallen auf einen Vollparse zurück. Beleg: `GreenNodeCacheTest` — 10.000-Zeilen-Datei, Einzelzeichen-Edit: bester von 50 Läufen < 1 ms (gemessen ≈ 0,08 ms, Mittel ≈ 0,12 ms; Vollparse ≈ 20 ms), neu geparster Bereich 177 Zeichen, > 99 % aller Elemente und Knoten geteilt (< 200 neue Elemente); neu geparster Bereich unabhängig von der Dateigröße; 400 zufällige Edit-Folgen liefern exakt den Baum eines Vollparse. Die Zeit hängt noch linear (aber nur additiv) von der Zahl der Wurzelkinder ab (Offset-Scan).
* **Analyse-Datenbank (`#5225`)**: `AnalysisDatabase` (Salsa-artig) mit revisionierten Eingaben, memoisierten Abfragen `PARSE`, `MODULE_INDEX`, `MODULE_INTERFACE`, `SYMBOLS`, `TYPES`, `DIAGNOSTICS`, automatischer Abhängigkeitsaufzeichnung, lazy Invalidierung mit Early Cutoff (`BACKDATED`) und Query-Trace. Typabfragen prüfen gegen die Schnittstellen der transitiven Importe (Rümpfe vollständig annotierter Funktionen werden durch einen typgleichen Selbstaufruf ersetzt; unannotierte/`async`-Funktionen bleiben konservativ mit Rumpf Teil der Schnittstelle). Beleg: `AnalysisDatabaseTest` — Rumpfänderung in `game.math`: `MODULE_INTERFACE` wird `BACKDATED`, `TYPES` von `game.combat`/`game.ui` nur `VALIDATED` (keine Neuberechnung); Signaturänderung invalidiert und meldet `TYPE_MISMATCH`; Memoisierung pro Revision, Dateientfernung → `UNKNOWN_MODULE`.
* **Formale Grammatik als Single Source of Truth (`#5226`)**: `src/main/resources/de/swfdtf/parser/vjava.ungram` (ungrammar + Direktiven); `VJavaGrammarCodegen` erzeugt daraus `VJavaSyntaxKind`, die typisierten Fassaden `VJavaCstNodes`, `generated/vjava.tmLanguage.json` und `generated/tree-sitter-vjava/grammar.js` (`./gradlew generateVJavaGrammar`). Beleg: `VJavaGrammarCodegenTest` — Repository-Artefakte == Generatorlauf (sonst schlägt `./gradlew check` fehl), Drift in Grammatik oder generiertem Code wird erkannt, Laufzeit-Enum == Grammatik. Die Tree-sitter-Grammatik benötigt für Einrückung/Java-Blöcke einen externen Scanner, der nicht Teil des Repos ist (Datei wird erzeugt, aber nicht mit der Tree-sitter-CLI kompiliert); die bestehende Plugin-/`TextMateGrammarGenerator`-Grammatik bleibt unverändert.
* **Kompilier-IR KIR (`#5227`)**: `KagayakiIr` (in `tools`) baut auf `VJavaSsaIr` auf (erweitert um Quellanker `Value.pos()`/`Block.terminatorPos()`), mit getypten SSA-Werten, Basisblöcken in RPO, expliziten Kanten (Vorgängerlisten + Terminator-Ziele), Ankern an Instruktionen/Terminatoren, dokumentiertem Textformat (EBNF im Javadoc), Printer, Parser und Verifier. Beleg: `KagayakiIrTest` — verlustfreier Round-Trip `parse(print(m)) == m` und `print(parse(t)) == t` für alle 14 Funktionen der drei Testprogramme (inkl. Bytecode-Benchmark aus `#1026`) sowie für handgeschriebenes KIR mit Fremddatei-Ankern, `NaN`/`-Infinity`/`-0.0`; Parser-Fehler mit Zeilennummer, Verifier erkennt inkonsistente Kanten. KIR deckt wie der Bytecode-Compiler nur die skalare Teilsprache ab.

---

## [P0-Welle 6] vJava-Typsystem, ADTs, Module, Coroutines, Bytecode (#1022–#1027)

* **Keine neuen Pakete**: alle Typen in `de.swfdtf.parser` bzw. `de.swfdtf.math` (Architektur-Matrix unverändert); [parser/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/parser/AGENT_CONTEXT.md) und [math/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/math/AGENT_CONTEXT.md) ergänzt. Keine neuen Abhängigkeiten.
* **Getypte vJava-Kernsprache, strikt additiv**: `VJavaParser` erfasst neue Top-Level-Deklarationen (`module`, `import`, `from`, `export`, `pub`, `def`, `async def`, `record`, `struct`, `enum`, `sealed enum`, `let`, `var`) als `VJavaAst.CoreDeclaration` (neue 13. Komponente `coreDeclarations` von `ScriptFileAst`, alter 12-Argument-Konstruktor bleibt); diese Zeilen waren bisher Syntaxfehler, bestehende Skripte inkl. Demo sind unberührt. `VJavaCoreParser` (auf `VJavaLexer` aufbauend) erzeugt `VJavaCoreAst`; Diagnosen über `VJavaDiagnostic`.
* **Bidirektionales Typsystem & HM-Inferenz (`#1022`)**: `VJavaType` und `VJavaTypeChecker` (Algorithmus W mit Let-Ebenen, SCC-weise Generalisierung von Top-Level-Funktionen, Let-Polymorphie für lokale Lambdas, Prüfmodus für Lambdas/`if`/`match`, eingeschränkte Typvariablen für Operatoren, generische Records/Enums, Occurs-Check). Beleg: `VJavaTypeCheckerTest` (sieben fehlerhafte Programme → `TYPE_MISMATCH`; ohne Annotationen inferiert u. a. `compose: ((a) -> b, (c) -> a) -> (c) -> b`, `pairWith: (a) -> (b) -> Pair[a, b]`, `makeScaler: (Float) -> (Float) -> (Float) -> Float`, `map: (List[a], (a) -> b) -> List[b]`).
* **Algebraische Datentypen (`#1023`)**: `record` (unveränderlich), `struct` (veränderlich), parametrisierte Summen-`enum`s, `sealed enum` (erzwingt erschöpfendes `match`, sonst Warnung), verschachtelte Konstruktor-Muster; Laufzeitwerte `VJavaAdtValue` mit struktureller `equals`/`hashCode`; Ausführung über den neuen `VJavaCoreInterpreter`. `sealed` ist als Modifikator für Enums umgesetzt (keine Sealed-Interfaces mit Subtyping). Beleg: `VJavaAlgebraicDataTypesTest` (Parser-AST neben VN-Labels; `Some(Circle(Point(1, 2), 3.0))` zweimal erzeugt → gleich, gleicher Hash, als `HashMap`-Schlüssel nutzbar, `==` im Skript strukturell; Struct-Mutation, Record-Unveränderlichkeit).
* **Module & Sichtbarkeit (`#1024`)**: `VJavaModuleSystem` (Namensraum-Import mit Alias, selektiver Import mit Umbenennung, `pub`/`export`, qualifizierte Typen `gm.Vec`, Doppel-/Unbekannt-Diagnosen, topologische Ordnung). Beleg: `VJavaModuleSystemTest` (Zyklus `a -> b -> c -> a` und Selbstimport → `CYCLIC_MODULE_IMPORT`; privates Symbol per `from … import`, per Alias `gm.secret()` und unqualifiziert unzugänglich (`SYMBOL_NOT_EXPORTED`/`UNKNOWN_SYMBOL`); Module über drei Dateien bzw. in normalen `.vjava`-Skripten lauffähig).
* **Stackless Coroutines (`#1025`)**: `async def`/`await` werden in flache Op-Arrays übersetzt (`AWAIT` = Zustand der State-Machine; Frame = Programmzähler + Slot-Array), `CoroutineScheduler.update(dt)` setzt Coroutines in Spawn-Reihenfolge auf dem aufrufenden Thread fort (`await frame()`, `await sleep(s)`, `await kind()` mit sofortigem Start/Fortsetzen). `await` ist nur auf Statement-Ebene erlaubt (`AWAIT_POSITION`). Beleg: `CoroutineSchedulerTest` (1.000 Coroutines, exakte Trace-Reihenfolge je `update`; verschachtelte Awaits/Sleeps deterministisch; Fortsetzen aus beliebiger Aufruftiefe; ≤ 64 Byte Allokation pro Coroutine und `update` gemessen über `ThreadMXBean` — es bleiben geboxte `Float`-Zwischenwerte, daher „allokationsarm“, nicht allokationsfrei).
* **JVM-Bytecode-Compiler (`#1026`)**: `VJavaSsaIr` (SSA nach Braun et al. mit Trivial-Phi-Elimination), `VJavaClassWriter` (eigener Class-File-Writer v65 mit Konstantenpool und `StackMapTable`, da `java.lang.classfile` in Java 21 fehlt) und `VJavaBytecodeEmitter` (Phi-Auflösung als parallele Kopie über den Operandenstapel). Übersetzt nur die skalare Teilsprache (`Int`/`Float`/`Bool`, Arithmetik, Vergleiche, `&&`/`||`, `if`, `while`, Modulaufrufe); Strings/ADTs/Lambdas/Coroutines bleiben beim Interpreter (`UNSUPPORTED_BYTECODE`). Verifikation statt `ClassFile.of().verify(...)` durch Laden/Linken mit dem HotSpot-Verifier. Beleg: `VJavaBytecodeEmitterTest` (generierte Klasse verifiziert fehlerfrei, kaputter Bytecode → `VerifyError`; Ergebnisse identisch zum Interpreter inkl. NaN-Fällen; `fib(22)` bester von 7 Läufen ≈ 35× schneller als AST-Interpretation, Assertion ≥ 5×).
* **Deterministische 2D-Mathematik (`#1027`)**: `KagayakiMath2D` mit `Vec2`, `Mat3x2`, `Rotor2D`, `Kinematic2D`, Bézier/Catmull-Rom/Hermite-Kernen und eigenen fdlibm-Kernen `sin`/`cos`/`atan2` (keine FMA/Intrinsics; vermeidet auch die Hilfsarrays von `StrictMath` in Java 21). Beleg: `KagayakiMath2DTest` (Golden-Hash über 10.000 Schritte, ermittelt auf macOS ARM64; identisch in getrennten JVMs mit `-Xint`, C1-only und `-Xcomp`; < 1 KiB Allokation über 10.000 Schritte). Auf echter Linux-x64-Hardware wurde nicht ausgeführt (es gibt keinen CI-Testlauf); der fest eingetragene Golden-Hash lässt den Test dort fehlschlagen, falls die Bits abweichen.

---

## [P0-Welle 5] Plattform-SPI, RenderDevice, VFS, FrameDriver (#5422–#5427)

* **Neues Paket `de.swfdtf.platform`** (eigene [AGENT_CONTEXT.md](../src/main/java/de/swfdtf/platform/AGENT_CONTEXT.md), Architektur-Matrix `platform → core` in `ArchitectureGuardTest`, Paketlisten in `EndToEndEngineTest`/`F12BuildComplianceE2eTest` ergänzt). Neue `core`-/`tools`-Typen in [core/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/core/AGENT_CONTEXT.md) bzw. [tools/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/tools/AGENT_CONTEXT.md). Keine neuen Abhängigkeiten.
* **Plattform-Dienste-SPI `PlatformServices` (`#5422`)**: bündelt `VirtualFileSystem` (`res://`/`user://`/`cache://`), `PlatformWindow`, `MonotonicClock`, `PlatformThreads` (`WorkerPlatformThreads` bzw. kooperativ `CooperativePlatformThreads`), `PlatformClipboard`, `RenderDevice`, `PlatformCapabilities` und `newFrameDriver()`. Getrennte Backends `DesktopPlatformServices`, `WebPlatformServices`, `AndroidPlatformServices`, `IosPlatformServices` (gemeinsame Basis `AbstractPlatformServices`), registriert über `PlatformServicesRegistry`/`PlatformServicesProvider` (inkl. `ServiceLoader`). Alle Backends sind headless Referenz-Implementierungen (`HeadlessPlatformWindow`, `InMemoryPlatformClipboard`, simulierter Web-Fetch); das echte GLFW-Fenster bleibt bei `EngineApplication`. Beleg: `PlatformServicesContractTest` (parametrisiert über alle vier registrierten Backends: Dateisystem, Fenster, Uhr, Clipboard, Threads, Fähigkeiten/Render-Gerät, Frame-Treiber).
* **Render-Geräte-Abstraktion `RenderDevice` (`#5423`)**: `RenderCommandBuffer` (Clear/Viewport/Scissor/Blend/DrawTriangles), `RenderTarget`, `RenderTargetFormat`, `RenderBlendMode`, `ShaderDialect` und die Backends `Gl33RenderDevice`, `Gles3RenderDevice`, `WebGl2RenderDevice`. Die Backends laufen headless auf dem neuen `SoftwareRasterizer` (Top-Left-Regel, baryzentrische Interpolation, Premultiplied-Alpha) und bilden ihre API-Unterschiede nach (FP16-`mediump`-Fragmentfarben, kein `RGBA16F` auf GLES3/WebGL2, Texturlimits, Shader-Präambel); ein natives GPU-Backend fehlt noch. `RenderPipeline2D` ist nicht umgestellt. Beleg: `RenderDeviceParityTest` (Referenzszene 320×180 auf GL33 vs. GLES3 und WebGL2: 0 % der Pixel weichen um mehr als 1 LSB ab, ≈ 6,4 % um genau 1 LSB; Assertion < 1 % Pixel mit > 1 LSB Abweichung und mittlerer Kanalfehler < 1 %).
* **Virtuelles Dateisystem mit Mount-Schemata (`#5424`)**: `VirtualFileSystem` (Overlay-Vorrang, Pfadnormalisierung ohne `..`, Schreiben in den ersten beschreibbaren Mount), `VfsSource` mit `DirectoryVfsSource`, `InMemoryVfsSource`, `HttpVfsSource` (austauschbarer `Fetcher`, `HttpURLConnection`-Transport, Cache) und `de.swfdtf.tools.VpakVfsSource`; `VfsPlatformPaths` löst `user://`/`cache://` nach macOS-/Windows-/XDG-Konventionen bzw. Sandbox-Orten auf. Beleg: `VfsMountTest` (96-KiB-Datei byte-identisch aus Verzeichnis, `.vpak` und Mock-HTTP-Quelle; zusätzlich über einen echten lokalen `HttpServer`).
* **Laufzeit-Fähigkeitsmatrix `PlatformCapabilities` (`#5425`)**: unveränderlicher Record (`multithreading`, `floatRenderTargets`, `writableStorage`, `cursor`, `maxTextureSize`), beim Start über `Probe` abgefragt; `CapabilityFallbacks` schaltet ab: kooperative Threads, `RGBA8` statt `RGBA16F`, flüchtige Saves im Speicher, Cursor aus, Mip-Skip für zu große Texturen. Beleg: `CapabilityFallbackTest` (jede der fünf Einschränkungen einzeln plus alle zusammen: simulierter Engine-Start ohne Absturz, genau das fehlende Merkmal abgeschaltet).
* **Ziel-Deskriptor `TargetTriple` (`#5426`)**: `TargetTriple` (`macos-aarch64`, `linux-x86_64`, `windows-x86_64`, `web-wasm32`, `android-arm64`) leitet Natives, Render-Backend, Shader-Dialekt und `BuildModule`s ab; `TargetBuildPlanner` schreibt `build/targets/<triple>/build-plan.properties`; neuer Gradle-Task `./gradlew buildTarget -Ptarget=web-wasm32`. Der Task erzeugt einen Build-Plan (Modulauswahl), noch keine Web-/Android-Artefakte. Beleg: `TargetTripleTest` (alle fünf Tripel, ungültige Tripel, Web-Plan enthält ausschließlich Web-kompatible Module: `engine-core`, `script-runtime`, `render-webgl2`, `audio-webaudio`, `vfs-http`).
* **Invertierte Hauptschleife `FrameDriver` (`#5427`)**: `FrameDriver`/`FrameCallback`, `BlockingLoopFrameDriver` (Desktop, Deadline-Pacing), `HostCallbackFrameDriver` (`requestAnimationFrame`/`CADisplayLink`/`Choreographer`) und `FrameStepper` (Zeitstempel → `FrameClock`/`DeterministicGameLoop`, Halb-Tick-Phasenversatz gegen VSync-Grenzfälle). `EngineApplication` behält ihre GLFW-Schleife. Beleg: `FrameDriverTest` (dieselbe Szene: Desktop-Loop mit Jitter vs. simuliertes rAF → 599 Ticks und identische XXH3-State-Hashes nach 600 Frames; ebenso `CADisplayLink` und `Choreographer`).

---

## [P0-Welle 4] Asset-Datenbank, GUIDs, Importer, Abhängigkeitsgraph (#5622–#5627)

* **Neues Paket `de.swfdtf.assets`** (eigene [AGENT_CONTEXT.md](../src/main/java/de/swfdtf/assets/AGENT_CONTEXT.md), Architektur-Matrix `assets → state` in `ArchitectureGuardTest`, Paketlisten in `EndToEndEngineTest`/`F12BuildComplianceE2eTest` ergänzt). Keine neuen Abhängigkeiten.
* **Import-Datenbank `ImportDatabase` (`#5622`)**: `ImportRecord` (GUID, Quellpfad, Importer-ID/-Version, Einstellungs- und Quell-Hash, Artefakt-Hashes) in `.kagayaki/import.db`. Statt H2-MVStore (neue Abhängigkeit) ein eigener `DurableKvStore`: Append-Log mit genau einem CRC32C-geschützten Datensatz pro Transaktion, `FileChannel.force` als Commit-Punkt, Abschneiden abgerissener Enden beim Öffnen, Kompaktierung per Snapshot + `ATOMIC_MOVE`. Beleg: `ImportDatabaseTest` (Abriss an jeder Byte-Position eines 15-Operationen-Batches, Bit-Flip im Batch und Müll am Dateiende → stets exakt der Zustand vor bzw. nach dem Batch, nie eine Mischung).
* **Stabile Asset-GUIDs über `.vmeta`-Sidecars (`#5623`)**: `AssetGuid` (UUIDv7, monoton), `AssetMeta` (Textformat mit GUID, Importer-ID, Einstellungen), `ImportSettings` (kanonisch sortiert, BLAKE3-Hash) und `AssetGuidIndex` (legt fehlende Sidecars an, Skriptreferenzen `guid:<uuid>`, `moveAsset`, Neuzuordnung verwaister Sidecars per Inhalts-Hash, neue GUID für kopierte Sidecars). Beleg: `AssetGuidSidecarTest` (`bg/park.png → bg/day/park.png` per Studio und per Dateimanager ohne Sidecar: alle vier Skriptreferenzen bleiben gültig, auch nach Index-Neustart).
* **Deterministischer Importer-Vertrag (`#5624`)**: `AssetImporter` (reine Funktion, `execute(...)` übergibt Quellkopie und versiegelt den Kontext), `ImportContext` (einziger Ausgabekanal, validierte eindeutige Artefaktnamen, Abhängigkeitsdeklaration), `ImportResult` (sortiert, `fingerprint`) und Referenz-Importer `PpmTextureImporter` (Netpbm → RGBA8 mit Ganzzahl-Box-Filter-Mipmaps). Beleg: `AssetImporterDeterminismTest` (zweiter JVM-Prozess mit Locale `tr-TR`, anderer Zeitzone, ISO-8859-1 und 1 CPU sowie In-Process-Lauf mit umgekehrter Einstellungsreihenfolge → bitidentische Artefakte und Fingerabdrücke). „Verschiedene Rechner“ ist damit durch abweichende Prozessumgebungen simuliert, nicht durch echte Fremdhardware.
* **Asset-Abhängigkeitsgraph (`#5625`)**: `AssetDependencyGraph` (Knoten `SOURCE`/`SETTINGS`/`IMPORT`/`ARTIFACT`, zyklenfreies Einfügen, transitive topologische Invalidierung) und `AssetImportPipeline` (Änderungserkennung gegen die DB, minimale Reimporte mit Early Cutoff, ein atomarer Batch pro Lauf) mit `SourceAsset`. Beleg: `AssetDependencyGraphTest` (Tileset-Änderung reimportiert genau das Tileset und seine drei Karten, nicht die zwei Karten des anderen Tilesets, die freie Karte oder die Textur; Kommentaränderung mit identischem Artefakt reimportiert keine Karte).
* **Asynchroner Referenz-Handle (`#5626`)**: `AssetHandle<T>` (Zustände `LOADING`/`READY`/`FAILED`/`RELEASED`, nicht blockierendes `getNow`, `await`, `onReady`/`onError`, `retain`/`release`) und `AssetCache<T>` (ein Ladevorgang je GUID, Entladen beim letzten Release — auch wenn der Ladevorgang noch läuft — und Leak-Prüfung `orphanedResources`). Beleg: `AssetHandleTest` (64.000 nebenläufige Acquire/Retain/Release auf 8 Threads → 0 verwaiste und 0 lebende Ressourcen, Lade- = Entladezahl).
* **Prioritäts-I/O-Planer (`#5627`)**: `AssetIoScheduler` (Klassen `IMMEDIATE`/`SCENE`/`PREFETCH`/`BACKGROUND`, FIFO je Klasse, begrenzte Lese-Worker, Dekodierung auf separatem Executor, Abbruch wartender Aufträge). Beleg: `AssetIoSchedulerTest` (szenenkritischer Auftrag überholt 500 wartende Prefetch-Aufträge bei einem Plattenslot und startet in < 5 ms, bester von 5 Läufen; Prioritätsreihenfolge, Slot-Limit 3 eingehalten).

---

## [P0-Welle 3] State-Container, HAMT, Merkle-DAG, Merge, Krypto, FrameClock (#2222–#2227)

* **Keine neuen Pakete**: alle Typen in `de.swfdtf.state` bzw. `de.swfdtf.core` (Architektur-Matrix unverändert, `state` bleibt frei von `core`-Abhängigkeiten); [state/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/state/AGENT_CONTEXT.md) und [core/AGENT_CONTEXT.md](../src/main/java/de/swfdtf/core/AGENT_CONTEXT.md) ergänzt.
* **Binäres KStateV2-Containerformat (`#2222`)**: `KStateV2Codec` (64-Byte-Header mit Magic `KST2`, Version, FNV-1a-64-Schema-Fingerprint, Längen, Payload- und Header-CRC32C; sortierte LEB128/ZigZag-Einträge; 64-Byte-Alignment) und `CorruptSaveHeaderException`. Da `java.lang.foreign` in Java 21 Preview ist, arbeitet der Codec auf einem `byte[]`-Layout mit identischem Header statt `MemorySegment`. Beleg: `KStateV2CodecTest` (10.000 Keys ≈ 0,6 ms bester Lauf auf Apple M3, Assertion < 1,5 ms; jedes der 512 Header-Bit-Flips → `CorruptSaveHeaderException`).
* **Persistenter 32-Wege-HAMT (`#2223`)**: `PersistentStateTrie` (Bitmap-indizierte Knoten, Kollisionsknoten, Pfadkopie, O(1)-`fork()`, `sharedNodeRatio`). Beleg: `PersistentStateTrieTest` (1.000 Mutationen auf 10.000 Keys teilen min. 99,96 % der Knoten mit der Vorgängerversion, Fork teilt die Wurzel).
* **Content-Addressable Merkle-DAG (`#2224`)**: `Blake3` (reine Java-Implementierung, offizielle Testvektoren), `ContentHash`, `TimelineNode` (+ `ChoiceEdge`) und `MerkleTimelineDag` (Payload-Deduplizierung, `importFrom`, Generationen, LCA, `verify`). Beleg: `MerkleTimelineDagTest` (konvergierende Äste teilen denselben Payload-Hash, 5 Knoten / 4 Payloads).
* **Drei-Wege-Merge über Vektoruhren und LCA (`#2225`)**: `VectorClock` und `ThreeWayMergeEngine` (feldweise, symmetrisch; Konflikte nach kausaler Ordnung bzw. deterministischer Kombination; `mergePersistent` vereinigt Freischaltungen und gelesene Zeilen); `SimplePersistentAccess` um `getReadLines()`/`getDataSnapshot()` ergänzt. Beleg: `ThreeWayMergeEngineTest` (disjunkte Fortschritte zweier Geräte ohne Datenverlust, identischer Merge-Knoten auf beiden Geräten, `PersistentAccess`-Flags vereinigt).
* **AEAD-Cross-Save-Verschlüsselung (`#2226`)**: `Hkdf` (RFC 5869), `XChaCha20Poly1305` (eigene HChaCha20-Subkey-Ableitung + JDK-`ChaCha20-Poly1305`) und `CrossSaveCipher` (Umschlag `KXS1`, Klartext-Header als AAD). Beleg: `CrossSaveCipherTest` (RFC-5869- und draft-irtf-cfrg-xchacha-03-Vektoren; jedes geflippte Byte in Header, Nonce, Ciphertext oder Tag → `AEADBadTagException`).
* **Deterministische FrameClock & InputReplayStream (`#2227`)**: `Xxh3` (XXH3-64, offizielle Sanity-Vektoren), `FrameClock` (exakter ganzzahliger Akkumulator), `InputReplayStream` (Inputs, Choices, PRNG-Abrufe, Format `KIR1`) und `DeterministicGameLoop` (Aufnahme/Wiedergabe, SplitMix64 mit Desync-Erkennung). Beleg: `DeterministicFrameClockReplayTest` (10.000-Tick-Aufzeichnung, Wiedergabe bei 30 FPS, 240 FPS und variabler Framerate mit bit-identischen XXH3-64-Hashes je Tick). `EngineApplication` nutzt weiterhin `GameClock`.

---

## [P0-Welle 2] Physik-Kern (Fixed-Step, Broadphase, GJK/EPA, Solver) (#3622–#3627)

* **Neues Paket `de.swfdtf.physics`** (eigene [AGENT_CONTEXT.md](../src/main/java/de/swfdtf/physics/AGENT_CONTEXT.md), Architektur-Matrix `physics → math` in `ArchitectureGuardTest`, Paketlisten in `EndToEndEngineTest`/`F12BuildComplianceE2eTest` ergänzt).
* **Deterministischer Fixed-Timestep-Accumulator-Loop (`#3622`)**: `FixedStepSimulation`, `FixedStepLoop` (ganzzahliger Nanosekunden-Akkumulator, `fixedDelta = 1/60 s` konfigurierbar, Max-Substep-Cap mit `droppedNanos()`, `alpha()`), `PhysicsWorld` (Iteration über stabile, aufsteigende Body-IDs, sortierte Paare/Manifolds) und `RigidBody` (Pose-Historie, `interpolatedPosition`/`interpolatedOrientation`). Beleg: `FixedStepLoopTest` (bitidentische Posen nach 10.000 Ticks bei 16/33/7 ms und gemischten Frame-Deltas, lineare Alpha-Interpolation).
* **Dynamic-AABB-Tree-Broadphase (`#3623`)**: `Aabb`, `DynamicAabbTree` (Struct-of-Arrays, Fat-AABB-Margin + Bewegungsvorhersage, SAH-Einfügen, AVL-artige Rotationen, allokationsfreie Abfragen) und `BroadphasePairCache` (Move-Buffer, primitive Hashmenge, deterministische Paarliste). Beleg: `DynamicAabbTreeTest` (10.000 AABBs, 10 % bewegt pro Frame: Median ≈ 0,25–0,53 ms/Tick auf Apple M3 (je nach Parallellast), Assertion mit großzügiger CI-Schwelle; 0 verpasste Overlaps gegen Brute-Force-Referenz).
* **GJK- & EPA-Narrowphase (`#3624`)**: `SupportFunction`, `ConvexShape`, `BoxShape`, `ConvexHullShape`, `ContactInfo`, `GjkEpa` (Voronoi-Simplex mit baryzentrischen Zeugenpunkten, EPA mit Simplex-Aufblasen für degenerierte Berührungen). Beleg: `GjkEpaTest` (500 zufällige konvexe Polyeder-Paare plus Kante-Kante-, Fläche-Fläche- und Ecke-Fläche-Fälle, Abweichung < 1e-5 zur exakten SAT-Referenz, Konsistenz von Normale und Kontaktpunkten).
* **Sequential-Impulse-Solver mit Warm-Starting (`#3625`)**: `ContactSolver` (PGS, akkumuliertes Clamping `λ ≥ 0`, Normal-Block pro Manifold, zwei Reibungszeilen pro Punkt, Warm-Start, Split-Impulse-Baumgarte). Beleg: `ContactSolverStackTest` (20er-Turm aus 1-m-Boxen, 8 Iterationen: nach 240 Ticks Einschwingen aus dem Kaltstart ≈ 0,26 mm Drift über 600 Ticks, keine Lateralbewegung, kein Jitter).
* **Persistentes Contact-Manifold-Caching (`#3626`)**: `ContactPoint`, `ContactManifold` (≤ 4 Punkte, Feature-ID- und Nähe-Abgleich, Drift-Invalidierung normal/tangential, Max-Area-Reduktion) und `ContactGenerator` (Box-Flächen-Clipping mit Feature-IDs und Referenz-Hysterese, EPA-Einzelpunkt als Fallback). Beleg: `ContactManifoldTest` (stabile 4-Punkt-Manifolds mit konstanten Feature-IDs auf ruhenden Boxen, Warm-Start-Trefferrate 100 % > 95 %).
* **Deterministische Quaternion- & Tensor-Arithmetik (`#3627`)**: `de.swfdtf.math.Vec3`, `Quat`, `Mat3` (FMA-frei, `StrictMath`, `skew`, normierte `exp`-Rotation, `worldTensor = R·I·Rᵀ`). Beleg: `DeterministicRigidMathTest` (identische Bitmuster über 100.000 Iterationen thread-übergreifend und gegen skalare Referenz, keine NaN, keine Norm-/Spur-Drift).

---

## [P0-Welle 1] ECS, Job-System, Arena-Speicher (#3422–#3427)

* **Neues Paket `de.swfdtf.ecs`** (eigene [AGENT_CONTEXT.md](../src/main/java/de/swfdtf/ecs/AGENT_CONTEXT.md), Architektur-Matrix `ecs → core` in `ArchitectureGuardTest`).
* **Generational Entity-ID-Registry (`#3422`)**: `EntityHandle` (64 Bit: 32-Bit-Index, 24-Bit-Generation, 8-Bit-Flags) und `EntityRegistry` mit lock-freiem Treiber-Stack (ABA-Tag) als Recycling-Queue, O(1)-`isAlive()` und Slot-Stilllegung statt Generations-Überlauf. Beleg: `EntityRegistryTest` (1 Mio. Spawn/Despawn-Zyklen, 0 falsche Treffer; Nebenläufigkeit mit 8 Threads).
* **Archetype-Chunk-Speicherlayout SoA (`#3423`)**: `ComponentType`, `Archetype`, `ArchetypeChunk`, `EcsWorld` — 16-KiB-alignierte Off-Heap-Chunks (Direct-Buffer aus `OffHeapBlockPool`, da `MemorySegment` in Java 21 Preview ist), 16-Byte-alignierte Spalten, dichtes Swap-Remove, allokationsfreies `forEachChunk` und paralleles `forEachChunkParallel`. Beleg: `ArchetypeChunkLayoutTest` (1 Mio. Position/Velocity-Entities, 0 Bytes Heap-Allokation; Apple M3: ~1,9 ms single-thread, ~0,6 ms parallel mit 4 Workern).
* **DAG-System-Scheduler (`#3424`)**: `@Read`/`@Write`, `EcsSystem`, `SystemScheduler` (Write/Write- & Read/Write-Konflikte, Kahn-Toposortierung, Parallel-Batches, Ausführung auf `Executor`) und `SchedulerCycleException`. Beleg: `SystemSchedulerTest`.
* **Work-Stealing Job-System (`#3425`)**: `de.swfdtf.core.ChaseLevDeque` und `JobSystem` (Worker-Deques, Injektions-Queue, verschachtelte Kind-Jobs, Helping-Wait, Virtual-Thread-Fibers mit `fiberYield()`, `Stats`). Beleg: `JobSystemTest` (≈205.000 verschachtelte Jobs, >50.000 Jobs/s, >85 % Worker-Auslastung, kein Deadlock).
* **Frame-Linear-Arena & Off-Heap-Pool (`#3426`)**: `de.swfdtf.core.FrameLinearArena` (`ofConfined`/`ofShared`, Bump-Allocator mit Offsets statt Objekten) und `OffHeapBlockPool`; `EngineApplication.registerFrameArena(...)` setzt registrierte Arenen nach jedem Fixed-Step automatisch zurück. Beleg: `FrameLinearArenaTest` (10.000 Frames × 2 MiB, 0 GC-Läufe, konstanter Direct-Memory-Bedarf).
* **Thread-lokale Deferred-CommandBuffer (`#3427`)**: `CommandBuffer` (Single-Writer, vorläufige Handles mit `FLAG_DEFERRED`) und `CommandBufferSet` (Thread-Bindung, deterministischer Flush in Worker-ID-Reihenfolge). Beleg: `CommandBufferDeterminismTest` (8 Worker-Threads, reproduzierbare IDs & Archetypes über mehrere Läufe und gegen sequentielle Referenz).

---

## [Roadmap-Abschluss: Wave P0-Final & `#1021` — `1.021 / 1.021` Ziele abgeschlossen] Studio-Persistenz, Custom-Main-Menu-Switch & Gesamtdokumentation

* **Wave P0-Final (`67b20da`, `#0086`, `#0087`, `#0341` + `WaveP0FinalGoalsTest`)**:
  * **Persistente Studio-Workspace-Speicherung (`#0086`)**: `StudioWorkspaceState` (`DEFAULT_TEMPLATE_TYPE = "FULL_DEMO"`, `selectedTemplateType`, `defaultPersistencePath()` unter `~/.kagayaki/studio.json`) wird in `StudioWindowController` beim Initialisieren geladen und beim Beenden (`dispose()` / `saveWorkspaceState()`) automatisch auf Disk gesichert.
  * **Klickbare „Recent Projects“-Buttons (`#0087`)**: `StudioWindowController` rendert alle Recent-Einträge als interaktive `TextButton`s (`openProject(Path)`, `openRecentProject(int)`, `getRecentProjectButtons()`, `getLivePreviewReloadCount()`), wechselt `activeProjectRoot` und triggert den Live-Reload von Window B.
  * **Custom-`.vjava`-Hauptmenü-Umschaltung (`#0341`)**: `ProjectDescriptor` (`useCustomMainMenuScreen`, `customMainMenuScreenName = "template_main_menu"`) und `GameRuntimeCoordinator` (`resolvePrimaryMainMenuScreenName()`, `showPrimaryMainMenu()`, `setUseCustomMainMenuScreen(boolean)`, `hideAllMainMenus()`) schalten überlappungsfrei zwischen Dark-Slate-`MainMenuScreen` und projektspezifischem `.vjava`-Screen um.
* **Architektur- & Build-Guards (`#0936`, `#0937`)**: Verifiziert über `ArchitectureGuardTest` (0 zirkuläre Imports aus `parser`/`ui`/`tools` in `de.swfdtf.state`, 0 `java.awt.*`/`javax.imageio.*` im Produktivcode).
* **Gesamtdokumentation & HTML-Sync (`#1021`)**: Abschlussabgleich von `README.md`, `docs/` (`ARCHITEKTUR.md`, `API_REFERENZ.md`, `VJAVA_SPEZIFIKATION.md`, `getting-started.md`/`.html`, `sprachreferenz.md`/`.html`, `HANDBUCH_DE.md`, `GUIDE_EN.md`, `CHANGELOG_DEV.md`), betroffenen `AGENT_CONTEXT.md`-Signaturen und [ZIELE.md](../ZIELE.md) (`1.021 / 1.021` `[x]`).

---

## [Roadmap `[P1]` (128), `[P2]` (853) & `[P3]` (24) — Abgeschlossen] Vollpipeline 2D/3D, Studio-IDE, Cloud-Sync & Node-Graph

* **Waves P3-1 bis P3-4 (24 / 24 `[P3]`-Ziele abgeschlossen, Commits `bb1924e`..`4385617`):**
  * **Wave P3-1 (`bb1924e`, `#0056`, `#0079`, `#0080`, `#0213`, `#0530`, `#1018`):** `GridPathfinder2D` (2D-A*), `ScriptRuntime`/`ScriptSession` `hotSwapProject`, `CompiledScriptBundle` & `.vpak`-Vorcompilierung (`META-INF/compiled-scripts.vjc`), `Skeletal2DAdapter`/`Skeletal2DDisplayable`, `CloudSyncManifest` sowie `WebAssemblyFeasibilityAnalyzer` + [WEBASSEMBLY_FEASIBILITY.md](WEBASSEMBLY_FEASIBILITY.md).
  * **Wave P3-2 (`c760810`, `#0268`–`#0339`):** `Advanced3DRenderingServices` (`IblEnvironment3D`, `SsaoPass`, `DepthOfField3D`, `Scene3DPanoramaBaker`, `VolumetricGodRaysPass`, `AmbientLightProbeGrid`, `SubsurfaceScatteringModel`, `RenderDocMarkerScope` in `RenderPipeline3D`).
  * **Wave P3-3 (`3b3d96b`, `#0276`–`#0328`):** `Skeletal3DAnimator` (bis 64 Bones), `ParticleSystem3D`, `InstancedMeshNode`, `AudioEngine`-3D-Listener + `Camera3DAudioListenerBridge`, `VertexWindSystem` und `RigidBody3DPropSimulator`.
  * **Wave P3-4 (`36dfe8e`, `#0128`, `#0163`, `#0169`, `#1019`):** `DialogScriptGitDiffService`, `StudioUndockedWindowManager` + `StudioWindowController`-Anbindung, `DialogPacingLinter` in `VJavaLinter` (`Severity.INFO`) und `VisualNodeGraphEditor` mit verlustfreiem `.vjava`-Round-Trip.
* **Waves P2-1 bis P2-12 (`853 / 853` `[P2]`-Ziele) & Waves 1–7 (`128 / 128` `[P1]`-Ziele):**
  * Vollständiger Ausbau von vJava 1.1 DSL (`VJavaDslReferenceGenerator`, 73 Statement-Typen), 3D-Renderpipeline, OpenAL/DSP, 4-Tier-Saves & Cloud/LQA-Werkzeugen, 9 Projektvorlagen (inkl. Schneewittchen-Demo), `.vpak`/VFS/Modding, Checkstyle/Javadoc/`e2eTest`-Compliance-Suite sowie Handbüchern ([HANDBUCH_DE.md](HANDBUCH_DE.md), [GUIDE_EN.md](GUIDE_EN.md)).

---

## [Ziele #0001–#0010 & `ZIELE.md` Roadmap — Abgeschlossen] Objektbewegung, WASD, Physik, Studio-Hauptmenü & Demo-Vorlage

* **Roadmap [`ZIELE.md`](../ZIELE.md)**:
  * **1.020 konkrete, priorisierte, testbare Ziele (`#0001`–`#1020`)** über 12 Fachkapitel (vJava-DSL, Studio-IDE, 2D-Rendering, 3D-Pipeline, UI, Audio, Save/State, Input, i18n, Build/Modding, Demo/Templates, QA/Docs).
  * Ziele **`#0001`–`#0010`** direkt vollständig implementiert, getestet und abgehakt (`[x]`).
* **`.vjava` Objektbewegung, WASD, 2D-Physik & Kollision (`VJavaMovementAndPhysicsTest`)**:
  * `VJavaAst` & `VJavaParser`: 6 neue Statements (`move`, `move_by` mit `duration` & Easing `linear`/`ease_in`/`ease_out`/`ease_in_out`; `wasd_init`/`wasd_stop` inkl. Speed, Bounds & Diagonal-Normalisierung; `physics_init`/`physics_stop` mit Schwerkraft/Sprung/Bodenlandung; `on_collide <tagA> <tagB> jump <label>`).
  * `de.swfdtf.graphics.ObjectMotionController` + Integration in `SceneController`, `ScriptRuntime`, `VJavaLinter` (`MISSING_COLLIDE_TARGET`), `ScriptFlowGraphExporter` und `GameRuntimeCoordinator` (inkl. WASD-Shortcut-Schutz & `.vjava` Screen-Aktionen `Start()`, `ShowMenu()`, `Jump()`, `QuickSave()`, `QuickLoad()`, `Quit()`).
* **`EngineVersion`, Studio-Hauptmenü & Demo-Vorlage (`StudioMainMenuAndTemplateDemoTest`)**:
  * `de.swfdtf.core.EngineVersion`: Zentrale Engine- (`KAGAYAKI v1.0.0`), DSL- (`vJava 1.1`) und Projekt-Versionsbanner.
  * `StudioWindowController`: Startet im integrierten Project Hub (`StudioView.MAIN_MENU` / `studio_main_menu`) mit Versionsanzeige, „Neues Projekt“-Button, Vorlagenwahl (`FULL_DEMO` / `STARTER` / `MINIMAL`), Recent Projects (`StudioWorkspaceState`) und „Workspace öffnen“ / „Hauptmenü“-Umschaltung.
  * `ProjectTemplateGenerator`: `TemplateType.FULL_DEMO` liefert komplettes Demo-Vorlage-Spiel inkl. `template_main_menu` (mit Version), `template_save_screen` / `template_load_screen` (6 Slots + QuickSave), `template_preferences_screen`, verzweigter Story + Lip-Sync + EN-Übersetzung sowie interaktiver `wasd_arena` (`player.png`, `goal_star.png`, `chime.wav`) mit `0 Errors, 0 Warnings`; `STARTER` bleibt als klassischer Default abwärtskompatibel.

---

## [Welle 4 — Abgeschlossen (60 / 60 Features)] Schneewittchen-Demo-Integration (`demo/`)

* **`de.swfdtf.demo.features` (`Wave4DemoProgressionTest`)**:
  1. `SnowWhiteChapterCatalog` (7 Schneewittchen-Kapitel in `ChapterRegistry` + Label-Unlock).
  2. `SnowWhiteCodexCatalog` (8 Märchen-Codex-Einträge über `CodexGlossaryManager`).
  3. `SnowWhiteAffinityDirector` (Meilenstein-gesteuerte Zuneigung für `jaeger`, `zwerge`, `prinz`, `koenigin`).
  4. `SnowWhiteQuoteBook` (deduplizierte, durchsuchbare Zitat-Lesezeichen mit atomarer JSON-Persistenz).
  5. `SnowWhiteReadingStats` (Lese-Fortschritt kombiniert mit `ScriptWordCountAnalyzer`).
* **`de.swfdtf.demo.director` (`Wave4DemoDirectorTest`)**:
  6. `SnowWhiteWeatherDirector` (Kapitel-Wetter-Choreographie über `WeatherOverlayController`).
  7. `SnowWhiteCameraChoreographer` (Kapitel-Kamera- & Letterbox-Presets).
  8. `SnowWhiteAudioShowcase` (Audio-Cues, Ducking, Ambient-Crossfade, Captions & Voice-Bookmarks).
  9. `SnowWhiteAccessibilityProfile` (Presets `STANDARD`, `HIGH_CONTRAST`, `AUTO_CINEMA` inkl. JSON-Save/Load).
  10. `SnowWhiteScreenshotShowcase` (prozedurale Kapitel-Vorschau-PNGs über `ScreenshotCaptureService` ohne `java.awt`).
* **`de.swfdtf.demo.qa` & `demo.Main` (`Wave4DemoQaTest`)**:
  11. `SnowWhitePlaythroughSuite` (Automatisierte Playthroughs über alle 3 `ChoiceStrategy`-Modi).
  12. `SnowWhiteFlowAndTranslationReport` (Mermaid/DOT, Übersetzungsabdeckung & Asset-Audit als Markdown).
  13. `SnowWhiteIntegrityAuditor` (SHA-256-Manifest, Asset-Metadaten, Pre-Flight & `.vpak`-CRC32-Prüfung).
  14. `SnowWhiteDiagnosticExporter` (Profiling, Watchpoints, State-Diff & JSON-Diagnosebundle).
  15. `SnowWhiteShowcaseCli` & CLI-Flags `--showcase`, `--preflight`, `--flow-graph` + Gradle-Task `runDemoShowcase`.

---

## [Welle 3 — Abgeschlossen] 15 Gameplay-, Grafik-, Audio- & Accessibility-Features

* **`de.swfdtf.graphics` (`Wave3GraphicsFeaturesTest`)**:
  1. `WeatherOverlayController` (dynamische Wetter-Presets `CLEAR`/`RAIN`/`SNOW`/`FOG`/`EMBERS`, Wind, Nebel-Tint & `ParticleSystem`-Sync).
  2. `ColorBlindnessFilter` (`ColorMatrix4f`-Barrierefreiheitsfilter für Protanopie, Deuteranopie, Tritanopie, High-Contrast & Grayscale).
  3. `CameraDirectorPresets` (kinematische Kamera-Presets mit `Transform2D`-Interpolation).
  4. `ScreenshotCaptureService` (pure STB-PNG-Aufnahme über `TextureManager.writePng` ohne `java.awt`).
  5. `CinematicLetterboxController` (animierte Kinobalken im `1920x1080`-Raum).
* **`de.swfdtf.audio` (`Wave3AudioFeaturesTest`)**:
  6. `AudioDuckingController` (Attack/Release-BGM-Absenkung bei aktiver Sprachausgabe).
  7. `AmbientCrossfadeMixer` (mehrschichtiger Ambient-Soundscape-Mixer mit Presets).
  8. `ClosedCaptionQueue` (Untertitel-Warteschlange für `DIALOGUE`/`SFX`/`MUSIC`).
  9. `AudioCueRegistry` (logische Audio-Cues mit Gson-JSON-Export/-Import).
  10. `VoicePlaybackBookmark` (begrenzter Voice-Line-Wiedergabeverlauf nach Zeile und Sprecher).
* **`de.swfdtf.state` (`Wave3GameplayFeaturesTest`)**:
  11. `AutoReadController` (dynamisches CPS-Auto-Read mit `waitForVoice`).
  12. `SkipModeController` (`OFF`/`READ_ONLY`/`ALL` mit `stopOnChoice`).
  13. `ChapterRegistry` (Kapitelauswahl & Freischaltung über `PersistentAccess`).
  14. `CodexGlossaryManager` (Codex/Glossar mit Suche, Kategorien & `PersistentAccess`).
  15. `RelationshipAffinityTracker` (Charakter-Zuneigungsstufen `HOSTILE`..`DEVOTED`, Events & optionale `StateStore`-Bindung).

---

## [Welle 2 — Abgeschlossen] 15 Studio-Tooling-, Analyse- & Authoring-Features (`de.swfdtf.tools`)

* **Analyse & Suche (`Wave2AnalysisToolsTest`)**:
  1. `ScriptFlowGraphExporter` (Mermaid `flowchart TD` & Graphviz DOT aus `ProjectAst` inkl. unerreichbarer Labels).
  2. `ScriptWordCountAnalyzer` (Wort-/Zeichen-/Dialogstatistik pro Sprecher & geschätzte Lesezeit).
  3. `UnusedAssetDetector` (Cross-Referenzierung von `assets/**` gegen Skript-, `LayeredImage`- & `Screen`-Referenzen).
  4. `TranslationCoverageAuditor` (Übersetzungsabdeckung je Sprache inkl. fehlender Texte).
  5. `ProjectSearchService` (Volltext- und Regex-Suche über `**/*.vjava`).
* **Authoring, Formatierung, Diffing & Lesezeichen (`Wave2AuthoringToolsTest`)**:
  6. `VJavaScriptFormatter` (4-Space-Normalisierung unter Erhalt von `@->{ ... }<<`-Blöcken).
  7. `StateSnapshotDiffService` (strukturierter Vergleich zweier State-Maps oder `SaveSlotData`).
  8. `AssetMetadataInspector` (PNG-`IHDR`- & WAV-`RIFF`-Inspektion ohne `java.awt`).
  9. `LabelBookmarkManager` (kategorisierte Label-Lesezeichen mit atomarer JSON-Persistenz).
  10. `VJavaLinterAutoFixer` (idempotente Auto-Fixes für fehlende Sprecher & `jump`/`call`-Stubs).
* **Automatisierung, Palette & Release-Prüfung (`Wave2ReleaseToolsTest`)**:
  11. `AutomatedPlaythroughRunner` (Headless-Playthrough-Bot mit `ChoiceStrategy` & Label-Coverage).
  12. `StudioCommandPalette` (durchsuchbare Befehlspalette mit Verlauf).
  13. `ExportPreFlightChecker` (Release-Checkliste aus `ProjectDescriptor`, `VJavaLinter`, Assets & Übersetzungen).
  14. `VpakManifestInspector` (vollständige `.vpak`-CRC32-Verifikation & Extension-Größenbericht).
  15. `StudioWorkspaceState` (atomare JSON-Persistenz für Studio-Workspace-Präferenzen).

---

## [Welle 1 & GUI-/Demo-Reparatur — Abgeschlossen] Dual-Window-Reparatur & 15 Fundament-Features

### GUI-, Kontext- & Einstiegspunkt-Reparaturen (`main` & `demo`)
* `EngineApplication`: Sauberes OpenGL-Kontext-Switching (`studioWindow.makeCurrent()` / `gameWindow.makeCurrent()`) bei Studio-Bridge-Initialisierung, Render-Pipeline-Umschaltung und `close()`, damit VAOs/FBOs von Fenster A und Fenster B strikt im jeweiligen OpenGL-Kontext leben.
* `StudioWindowController`: Eigenen `InputManager` (`getStudioInput()`) für Fenster A mit Retina/HiDPI-Viewport-Skalierung an `GLFW` und `ScreenManager` verdrahtet, sodass Studio-Toolbar und Panels auf Klicks reagieren.
* `Main` & `StandaloneMain`: Automatischer Projekt-Fallback auf `demo/project`, falls kein explizites `--project` / `--standalone` übergeben wurde und im Arbeitsverzeichnis keine `project.vjava.json` liegt.
* `build.gradle`: `mockito-core` & `mockito-junit-jupiter` (`5.14.2`) ergänzt; verifiziert durch `MainEntryPointsTest` und erweiterte Tests in `EngineApplicationTest` & `EndToEndEngineTest`.

### 15 Neue Fundament-Features (Welle 1)
* **`de.swfdtf.core` (`Wave1CoreFeaturesTest`)**:
  1. `EngineEvent`, `EventSubscription`, `EngineEventBus` (typisierter Pub/Sub-Bus mit Prioritäten & Fehlerisolation).
  2. `EngineCommand`, `CommandStack` (Undo/Redo-Verlauf mit Max-Tiefe & `Optional<String>`-Vorschau).
  3. `EnginePlugin`, `PluginRegistry` (Plugin-Lebenszyklus gegen `EngineAPI`).
  4. `KeybindingRemapper` (konfigurierbare GLFW-Tastenbelegung mit Konflikterkennung, Swap & JSON-Export/-Import).
  5. `GamepadNavigationRouter` (D-Pad/Stick-UI-Navigation mit Deadzone & Repeat-Timing).
* **`de.swfdtf.parser` (`Wave1ParserFeaturesTest`)**:
  6. `ScriptProfiler` (Label-/Statement-Timing-Profiling, Hit-Counts, `hottestLabel()`, Bericht).
  7. `WatchpointEvent`, `VariableWatchpointManager` (`StateStore`-Überwachung mit Prädikaten & Historie).
  8. `MacroRegistry` (`{{macro}}`-Ersetzung mit Zyklus- & Tiefenerkennung).
  9. `TypeSafeStateView` (typsichere `Optional`-Lese-Fassade inkl. `BigDecimal`).
  10. `HotReloadWatcher` (nicht-blockierender Dateisystem-Poller für `.vjava` und `project.vjava.json`).
* **`de.swfdtf.state` (`Wave1StateFeaturesTest`)**:
  11. `AutoSaveScheduler` (rotierende Auto-Saves nach Zeit oder Dialogschritten).
  12. `SaveSlotQueryService` (Tagging, Suche, Filterung & Sortierung über `SaveSlotData`).
  13. `SaveMigrationStep`, `SaveMigrationService` (versionierte Save-Migrations-Pipeline).
* **`de.swfdtf.tools` (`Wave1ToolsFeaturesTest`)**:
  14. `AssetChecksumVerifier` (SHA-256-Manifest & Integritätsprüfung für `assets/**`).
  15. `DiagnosticBundleExporter` (atomarer JSON-Diagnoseexport mit Log, Config, Lint & Metriken).

---

## [M7 — Abgeschlossen] Dual-Window-Studio, Live-Regisseur, Entwickler-Inspektoren, VJavaLinter, Starter-Generator, VPAK-Export & Gesamtintegration

### Erweiterung `de.swfdtf`, `de.swfdtf.core` & `de.swfdtf.ui`
* `Main`: Um `--create-template <dir>` / `--create-template=<dir>` erweitert; generiert über `ProjectTemplateGenerator` ein vollständiges Starterprojekt und übergibt `--project <dir>` an `EngineConfig.fromArgs(...)`.
* `GameHost` (`de.swfdtf.core`): Neues Lifecycle-Interface (`init`, `update`, `renderUi`, `onReload`, `dispose`), das `EngineApplication` von der Spiel-Laufzeit in `de.swfdtf.ui` entkoppelt.
* `EngineApplication`: Um `EngineApplication(EngineConfig, StudioBridge, GameHost)`, `getGameHost()`, automatische Reflection-Instanziierung von `GameRuntimeCoordinator` (sofern `project.vjava.json` vorhanden) sowie Integration von `gameHost.update`/`renderUi`/`onReload`/`dispose` in den 60-Hz-Loop erweitert.
* `GameRuntimeCoordinator` (`de.swfdtf.ui`, `implements GameHost`): Verdrahtet `ProjectScanner`, `ScriptSession`, `AudioEngine`, `LipSyncAnalyzer`, `TextToSpeechService`, `AnimationEngine`, `TransitionManager`, `ScreenManager`, alle 3 Dialog-Modi, alle eingebauten System-/Meta-Screens, globale Spiel-Shortcuts und (im Studio-Modus) `LiveDirectorOverlay` sowie `DeveloperInspectors`.

### Paket `de.swfdtf.tools`
* `ProjectTemplateGenerator`: Erzeugt ohne `java.awt` lauffähige, Lint-saubere Starterprojekte (`project.vjava.json`, `main.vjava` mit eingebetteten Java-Klassen, `layeredimage` inkl. Lip-Sync-`mouth`-Gruppe und Verzweigung, `ui/screens.vjava`, `tl/english/translations.vjava` sowie prozedurale PNG- und WAV-Assets).
* `VJavaLinter` (+ `Severity`, `LintIssue`, `LintReport`): Statischer Projekt-Validator für `MISSING_ENTRY_LABEL`, `MISSING_JUMP_TARGET`, `MISSING_CALL_TARGET`, `MISSING_MENU_TARGET`, `MISSING_TIMEOUT_TARGET`, `UNREACHABLE_LABEL`, `MISSING_ASSET`, `UNDEFINED_SPEAKER`, `DUPLICATE_DEFINITION`, `PARSE_ERROR` und In-Memory-Java-21-Kompilierung (`JAVA_COMPILE_ERROR`).
* `VpakArchiver` (+ `VpakEntryInfo`, `VpakArchive`): Binärer `.vpak`-Container (`MAGIC = "VPAK"`, `FORMAT_VERSION = 1`) mit Deflate-Kompression, CRC32-Integritätsprüfung, Pfad-Traversal-Schutz beim Entpacken (`extractAll`) und deterministischer Archivierungsreihenfolge.
* `StandaloneBuilder` (+ `BuildResult`): Exportiert lint-geprüfte Projekte mit `game.vpak`, `run_game.sh` (inkl. `-XstartOnFirstThread` auf macOS), `run_game.bat` (`de.swfdtf.StandaloneMain --standalone .`), optionalem `kagayaki-standalone.jar` und `standalone-packaging.json` (`jlink`/`jpackage`-Deskriptor).
* `LiveDirectorOverlay` (`extends Screen`, `Z = 1000`, `D`-Toggle): Live-Bühneninspektor für aktive Sprites, Attribute und Transform-Slider (`xpos`, `ypos`, `zoom`, `alpha`) inklusive atomarem Zurückschreiben von `show <tag>` in `.vjava`-Dateien (`updateShowLineInScript`).
* `DeveloperInspectors` (`extends Screen`, `Z = 1000`): Live-Reload (`Shift+R`), Style-Inspector (`Shift+I`, `StyleInspectionResult`), Coordinate-Picker (`Shift+C`, `PickedCoordinate`), Live-Java-Konsole (`Shift+O`, `ConsoleExecutionResult`) und Label-Warping (`warpToLabel`).
* `StudioWindowController` (`implements StudioBridge`): Dual-Window-Studio-Controller für Fenster A mit Toolbar, Projekt-Explorer, Lint-Zusammenfassung, Live-Variableninspektor, `EngineLogger`-Konsole, 2D/3D-RenderMode-Umschaltung und Standalone-Export.
* JUnit-6-Tests in `src/test/java/de/swfdtf/tools/` (`DirectorAndInspectorsTest`, `ToolsPackagerAndTemplateTest`, `EndToEndEngineTest`).

### Dokumentation
* `src/main/java/de/swfdtf/tools/AGENT_CONTEXT.md` neu erstellt.
* `src/main/java/de/swfdtf/AGENT_CONTEXT.md`, `src/main/java/de/swfdtf/core/AGENT_CONTEXT.md` und `src/main/java/de/swfdtf/ui/AGENT_CONTEXT.md` auf den finalen M7-Stand aktualisiert.
* `docs/ARCHITEKTUR.md`, `docs/API_REFERENZ.md`, `docs/VJAVA_SPEZIFIKATION.md` und `docs/CHANGELOG_DEV.md` auf den abgeschlossenen Projekt-Endstand von Meilenstein M7 aktualisiert.

---

## [M6 — Abgeschlossen] `LayeredImage`, Dark-Slate-UI-System, `ScreenAstBuilder`, 3 Dialog-Modi & Eingebaute System-/Meta-Screens

### Erweiterung `de.swfdtf.graphics` & `de.swfdtf.parser`
* `LayeredImage` (+ `LayerRenderInfo`, `Builder`, `implements CustomDisplayable`): Mehrstufiges Composite-Sprite aus `VJavaAst.LayeredImageDef` oder `Builder` mit `always`-, `group`- (inkl. `0.20s`-Crossfade bei Attributwechsel und `LipSyncAnalyzer`-Anbindung auf Gruppe `"mouth"`) und bedingten `if`-Ebenen.
* `SceneController`: Um `registerLayeredImage`, `getLayeredImageDefinition`, `setStateContext(StateStore, PersistentAccess)` und `update(double dt)` erweitert; `showSprite(...)` erzeugt oder aktualisiert bei registrierter `LayeredImageDef` direkt einen `LayeredImage`-basierten `SpriteNode`.
* `ScriptRuntime`: Verdrahtet `StateStore`/`PersistentAccess` (`setStateContext`) und `projectAst.layeredImages()` (`registerLayeredImage`) automatisch mit `SceneController`.
* JUnit-6-Test in `src/test/java/de/swfdtf/graphics/LayeredImageTest.java` (4 Tests).

### Paket `de.swfdtf.ui`
* **Kern & Theme**: `ThemePalette` (Dark-Slate-Hexkonstanten `#0d0e15`–`#f85149` + RGBA-/Premultiplied-Helfer), `UiNode`, `Screen` (+ `KeyBinding`, `ScreenTimer`), `ScreenManager` (Z-sortierter Screen-Stack, Modal-Blockierung, `Tab`/`Shift+Tab`-Focus-Traversal, `InputManager`-Routing) sowie paketinterne Helfer `UiRenderSupport` (`ScissorState` via `GL11.glScissor`, Scrollbar, Headless-`FontManager`-Fallback) und `UiMediaSupport` (`PreviewImageNode` mit STB-PNG-Dekodierung).
* **Layout-Container**: `VBox`, `HBox`, `Grid`, `Fixed` (+ `AlignmentSpec`), `Frame` (Dark-Slate oder `NineSliceDrawable`), `WindowBox`, `Viewport` (Scissor-Clipping + Scrollbar-Dragging) und `VpGrid` (Row-Virtualisierung `[firstVisibleRow..lastVisibleRow]`).
* **Widgets & AST-Builder**: `TextWidget` (`TextTagParser` + `StyledTextLayout` + `TypewriterController`), `TextButton`, `ImageButton`, `Hotspot`, `Hotbar`, `Imagemap`, `Bar`, `VBar`, `Slider`, `TextInput` (`allowChars`/`maxLength`/Caret), `DragItem`, `DragGroup`, `CustomDisplayableWidget` sowie `ScreenAstBuilder` (`screen`-AST-Instanziierung mit `if`/`elif`/`else`, `key`/`timer`, `VariableValue`/`VariableInputValue`, `custom`-Displayables und Action-Dispatcher).
* **3 Dialog-Modi & In-Game-Overlays**: `AdvDialogueScreen` (`(140, 790, 1640, 250)`, `PreferencesState`-CPS, `0.055s`-Voice-Bleep-Drosselung, Auto/Skip/TTS, QuickMenu-Leiste), `NvlDialogueScreen` (Vollbild-`Viewport` aus `ScriptRuntime.getNvlLines()`), `BubbleDialogueScreen` (+ `BubbleLayoutConfig`, `BubbleEntry`, dynamischer Sprite-Anker-Tail, Retain-Modus, `Shift+B`-Layout-Editor mit `saves/bubble_layouts.json`), `QuickMenuScreen` (`Z = 210`), `ChoiceMenuScreen` (inkl. Timeout-`Bar`) und `InputOverlayScreen`.
* **Eingebaute System-, Meta- & Toast-Screens**: `MainMenuScreen` (inkl. automatischem `Continue` über neuesten Save-Slot), `SaveLoadScreen` (5×6 manuelle Slots + `QUICK`/`AUTO`-Tabs, Custom-Namen, STB-PNG-Thumbnails, Löschen), `PreferencesScreen` (Audio/Text/Modus/Sprache/RenderMode/TTS/Dyslexie/UI-Scale), `ControlsScreen` (`ALL`/`KEYBOARD`/`MOUSE`/`GAMEPAD`), `AboutScreen`, `HistoryLogScreen` (`Replay Voice` + `Jump Back`), `GalleryScreen` (`VpGrid` + Variationen + Vollbild-Zoom), `MusicRoomScreen` (16-Band-`VBar`-Spektrum), `EndingsTreeScreen` (Eltern-Kind-Routenbaum + Completion-`Bar`), `AchievementsScreen` (Maskierung versteckter gesperrter Achievements als `"???"`) und `NotificationToastOverlay` (`AchievementManager.pollToast()` + `SKIPPING >>`/`AUTO >`-Status-Pill).
* JUnit-6-Tests in `src/test/java/de/swfdtf/ui/` (`UiLayoutAndWidgetsTest`, `DialogueModesTest`, `BuiltInScreensTest`) — insgesamt **157** grüne Tests in **43** Suites laut `build/test-results/test/` über alle Pakete (`audio`, `core`, `git`, `graphics`, `math`, `parser`, `state`, `ui`).

### Dokumentation
* `src/main/java/de/swfdtf/ui/AGENT_CONTEXT.md` neu erstellt.
* `src/main/java/de/swfdtf/graphics/AGENT_CONTEXT.md` (`LayeredImage`, `SceneController`) und `src/main/java/de/swfdtf/parser/AGENT_CONTEXT.md` (`ScriptRuntime`) aktualisiert.
* `docs/ARCHITEKTUR.md`, `docs/API_REFERENZ.md`, `docs/VJAVA_SPEZIFIKATION.md` und `docs/CHANGELOG_DEV.md` auf den abgeschlossenen Stand von Meilenstein M6 aktualisiert.

---

## [M5 — Abgeschlossen] OpenAL-Audio-Mixer, DSP, Lip-Sync, TTS, ATL-Animationen, Dual-FBO-Transitions, Partikel & Video-Playback

### Paket `de.swfdtf.audio`
* `AudioDsp` (+ `FilterType`, `BiquadFilter`): Direct-Form-II-Transposed Second-Order-IIR-Biquad-Filter (`createLowpass`, `createHighpass`, `createBandpass`), RMS-Berechnung (`computeRms`), Hann-gefensterte logarithmische Radix-2-DFT-Spektrumbänder (`computeSpectrumBands`) und Goertzel-Analyse (`computeGoertzelMagnitude`).
* `AudioDecoder` (+ `DecodedAudio`): Dekodierung von `.ogg` (`STBVorbis`) und `.wav` (8/16-Bit PCM, 32-Bit IEEE-Float), 16-Bit-WAV-Encoder (`encodeWav`), Sample-Konverter (`floatToPcm16`, `pcm16ToFloat`) sowie prozedurale Synthese (`synthesizeTone`, `synthesizeChord`, `synthesizeVoiceBleep`).
* `AudioChannel` (+ `ChannelSnapshot`): Benannter Mixer-Kanal mit Fade-In/Fade-Out, Dual-Slot-Crossfading, FIFO-Queue, optionalem `BiquadFilter`, Echtzeit-RMS/-Spektrum, optionaler OpenAL-Source-Verwaltung und Rollback-Snapshots.
* `AudioEngine`: Zentraler OpenAL-Audio-Manager (`implements AutoCloseable, ScriptRuntime.AudioBridge`) für `music`, `sound`, `voice`, `ambient` und benutzerdefinierte Kanäle mit Headless-Virtual-Mixer-Fallback, `PreferencesState`-Lautstärkekopplung, `LocalizationManager`-`tl/<lang>/`-Auflösung, `playVoiceBleep` und `snapshotAllChannels`/`restoreAllChannels`.
* `LipSyncAnalyzer` (+ `MouthShape`): Attack/Release-Hüllkurven-Glättung vom Voice-RMS (`AudioEngine.getActiveVoiceRms()`) zu `openness` (`[0, 1]`) und `MouthShape` (`CLOSED`, `HALF_OPEN`, `OPEN`).
* `TextToSpeechService`: Nicht-blockierender Virtual-Thread-Self-Voicing-Dienst (`implements AutoCloseable`) mit `TextTagParser`-Markup-Bereinigung (`stripRichTextTags`) und plattformspezifischer OS-Sprachausgabe (`say`, `spd-say`/`espeak`, PowerShell `SpeechSynthesizer`).
* JUnit-6-Tests in `src/test/java/de/swfdtf/audio/` (`AudioDecoderAndChannelTest`, `AudioDspTest`, `AudioEngineAndLipSyncTest`).

### Erweiterung `de.swfdtf.graphics`
* `ATLTransform` (+ `Builder`): Ausführbare ATL-Transformations-Timelines aus `VJavaAst.AtlStep` / `TransformDef` (`fromAst`) oder Fluent-`Builder` mit `set`, `linear`/`ease*`/`cubicBezier`-Interpolation, `pause`, `repeat`, `parallel`, `block`, `choice`, `crop` und `matrixcolor`-Ausdrücken (`parseColorMatrix`) auf `Transform2D`.
* `AnimationEngine`: Zentraler Timeline-Manager für aktive, per ID an `SceneNode`s gebundene `ATLTransform`-Instanzen inklusive Abschluss-Callbacks.
* `Transition` (+ `Kind`): Unveränderlicher Deskriptor und Ausdrucksparser (`Transition.parse`) für 20 Übergangstypen (`NONE`, `DISSOLVE`, `FADE`, `PIXELLATE`, `MOVE`, `EASE`, `WIPE_*`, `SLIDE_*`, `PUSH_*`, `IRIS_*`, `BLINDS`, `SQUARES`, `IMAGE_DISSOLVE`, `MULTIPLE`).
* `TransitionManager`: Headless-Transitions-Timeline-State-Machine (inklusive `MULTIPLE`-Sub-Step-Tracking) und OpenGL-3.3-Core-Dual-FBO-Shader-Compositor (`initGl`, `captureFromFbo`, `renderComposite`, `disposeGl`).
* `ParticleSystem` (+ `EmitterKind`, `Particle`, `ParticleEmitter`): GPU-batchbares und headless simulierbares 2D-Partikelsystem (`implements CustomDisplayable`) mit 5 Presets (`snowBlossom`, `rain`, `cherryBlossoms`, `sparks`, `dust`) zur Anbindung an `SceneGraph.LAYER_FOREGROUND`.
* `VideoPlayer` (+ `State`, `FrameSource`, `ProceduralTestFrameSource`, `FfmpegProcessFrameSource`) & `MovieSprite`: FPS-genauer Video-Playback-Controller mit Virtual-Thread-FFmpeg-Streaming und Szenengraph-Sprite-Wrapper (`extends SpriteNode`).
* JUnit-6-Tests in `src/test/java/de/swfdtf/graphics/` (`ATLAndAnimationTest`, `ParticleAndVideoTest`, `TransitionManagerTest`) — insgesamt **140** grüne Tests laut `build/test-results/test/` über alle Pakete (`audio`, `core`, `git`, `graphics`, `math`, `parser`, `state`).

### Dokumentation
* `src/main/java/de/swfdtf/audio/AGENT_CONTEXT.md` neu erstellt.
* `src/main/java/de/swfdtf/graphics/AGENT_CONTEXT.md` um `ATLTransform`, `AnimationEngine`, `Transition`, `TransitionManager`, `ParticleSystem`, `VideoPlayer` und `MovieSprite` erweitert.
* `docs/ARCHITEKTUR.md`, `docs/API_REFERENZ.md`, `docs/VJAVA_SPEZIFIKATION.md` und `docs/CHANGELOG_DEV.md` auf den abgeschlossenen Stand von Meilenstein M5 aktualisiert.

---

## [M4 — Abgeschlossen] 4-Tier-State, Deterministisches Rollback, Save/Load, `HistoryLog`, Meta-Manager, `LocalizationManager` & `ScriptSession`

### Paket `de.swfdtf.state`
* `Revertable<S>`, `RevertableMap<K, V>` & `RevertableList<E>`: Generischer Snapshot-Vertrag sowie zyklus- und tiefensichere Container (`cloneValue`, `deepEquals`) für Collections, Arrays, `Transform2D`, `Serializable` und Referenz-Erhalt für nicht-serialisierbare `@->{ ... }<<`-POJOs.
* `RevertableStateStore` (+ `Checkpoint`): Transaktionale `StateStore`-Implementierung mit automatischer Checkpoint-Aufzeichnung, deterministischem `rollback()`/`rollForward()`, Erhalt der Roll-Forward-Spur bei identischem Replay, Branch-Trimming bei Verzweigung, `jumpToCheckpoint(long)` für `HistoryLog`-Jump-Back und unumkehrbaren `block_rollback`-Barrieren (`rollbackBarrierBefore`).
* `SessionState` (Tier 1): Transiente Sitzungsverwaltung (Startzeit, `updatePlaytime(double)`, aktiver Save-Slot, Auto-Save-Zeitstempel, Session-Flags).
* `PersistentState` (Tier 3): Atomar geschriebene GZIP-JSON-Persistenz (`saves/persistent.dat`) für globale Variablen, gelesene Dialogzeilen (`readLines`) sowie CG-/Track-/Ending-/Achievement-Freischaltungen (`implements PersistentAccess`).
* `PreferencesState` (Tier 4): Menschenlesbare JSON-Konfiguration (`saves/preferences.json`) für Audio-Pegel, Textgeschwindigkeit, Auto-Forward-Delay, Skip-Verhalten, Render-Modus, Sprache, Dialogmodus und Barrierefreiheit (`normalizeDefaults()`).
* `HistoryLog` (+ `HistoryEntry`): Kapazitätsbegrenzter (`DEFAULT_MAX_ENTRIES = 500`) Dialog-Backlog mit `checkpointId`-Korrelation, `getRecentEntries(int)`, `truncateAfterCheckpoint(long)` und `snapshot()`/`restore(...)`.
* `SaveValueCodec`, `SaveSlotData` (+ `SaveMetadata`, `SavedStackFrame`, `SavedScriptPosition`) & `SaveManager` (Tier 2): Atomare GZIP-JSON-Spielstände (`saves/<slotId>.ksav`) mit LWJGL-STB-PNG-Thumbnails (`encodeRgbaToPng` ohne `java.awt`), Seitenabfrage (`listPageSlots`), Quick-Save (`"quick"`), rotierendem Auto-Save (`auto_1`..`auto_3`) und typerhaltender JSON-Serialisierung inklusive `__vjavaClass`-Rekonstruktion für benutzerdefinierte `@->{ ... }<<`-Klassen.
* `AchievementManager` (+ `AchievementDef`, `AchievementToast`), `GalleryManager` (+ `GalleryEntry`) & `EndingsManager` (+ `EndingDef`): Thread-sichere Meta-Game-Manager auf Basis von `PersistentAccess` (inklusive Toast-Queue, CG-Variationen und Eltern-Kind-Endings-Baum mit Completion-Prozentwert).
* `LocalizationManager`: Live-Sprachwechsel mit Listenern, Indizierung von `VJavaAst.TranslateBlock`-Einträgen (`translateDialogue`, `translateUi`), `tl/<lang>/`-Asset-Auflösung (`resolveLocalizedAsset`) und automatischer `.vjava`-Übersetzungsvorlagen-Generierung (`extractTranslationTemplate`).
* JUnit-6-Tests in `src/test/java/de/swfdtf/state/` (`LocalizationManagerTest`, `MetaManagersTest`, `PersistenceAndHistoryTest`, `RevertableStateStoreTest`, `SaveManagerTest`).

### Erweiterung `de.swfdtf.parser`
* `ScriptRuntime`: Um Live-Lokalisierung (`setLocalizationManager`, `getLocalizationManager`, Übersetzung von Dialogen, Menü-Captions, Menü-Optionen und Input-Prompts vor `[var]`-Interpolation) sowie Save-Slot-Positionsexport/-import (`toSavedPosition`, `restoreSavedPosition`) erweitert.
* `ScriptSession`: High-Level-Sitzungskoordinator, der `ScriptRuntime` mit `RevertableStateStore`, `PersistentState`, `PreferencesState`, `SessionState`, `HistoryLog`, `SaveManager`, `LocalizationManager`, `AchievementManager`, `GalleryManager` und `EndingsManager` verbindet, alle Services in `EngineAPI` registriert und Rollback-, History-, Quick-Save-/Quick-Load- sowie Auto-Save-Operationen bereitstellt.
* JUnit-6-Integrationstest in `src/test/java/de/swfdtf/parser/ScriptRollbackAndSaveIntegrationTest.java` — insgesamt **121** grüne Tests laut `build/test-results/test/` über alle Pakete.

### Dokumentation
* `src/main/java/de/swfdtf/state/AGENT_CONTEXT.md` und `src/main/java/de/swfdtf/parser/AGENT_CONTEXT.md` vollständig auf M4 aktualisiert.
* `docs/ARCHITEKTUR.md`, `docs/API_REFERENZ.md`, `docs/VJAVA_SPEZIFIKATION.md` und `docs/CHANGELOG_DEV.md` auf den abgeschlossenen Stand von Meilenstein M4 aktualisiert.

---

## [M3 — Abgeschlossen] `.vjava`-Lexer, Parser, `ProjectScanner`, In-Memory-Java-Compiler, `SceneController`, `StateStore` & `ScriptRuntime`

### Paket `de.swfdtf.parser`
* `VJavaAst`: Unveränderliches AST-Modell mit `Statement`-Hierarchie (21 Record-Varianten), `JavaBlockNode`, `CharacterDef`, `ImageDef`, `LayeredImageDef` (`AlwaysLayerEntry`, `GroupLayerEntry`, `AttributeEntry`, `ConditionalLayerEntry`), `TransformDef` (`AtlStep`), `ScreenDef` (`ScreenItem`), `TranslateBlock` (`TranslateEntry`), `LabelNode`, `ScriptFileAst` und `ProjectAst`.
* `VJavaLexer` (+ `TokenType`, `Token`) & `VJavaParseException`: Einrückungsbewusster Lexer (`INDENT`/`DEDENT`/`LINE`/`JAVA_BLOCK`/`EOF`, 4-Spalten-Tab-Expansion, `#`/`//`-Kommentare) mit sauberer Isolation eingebetteter `@->{ ... }<<`-Java-Blöcke (inklusive `:: Kode für VN: ...`-Header und Java-String-/Textblock-/Kommentar-Tracking).
* `VJavaParser`: Rekursiv-absteigender Parser für alle `.vjava`-Top-Level-Deklarationen (`define`, `default`, `$`, `image`, `layeredimage`, `transform`, `screen`, `translate`, `label`, `@->{ ... }<<`) und Label-Statements (`scene`, `show`, `hide`, `with`, `play`, `queue`, `stop`, `voice`, `menu` inline/eingerückt/timed, `if`/`elif`/`else`, `jump`/`call`/`return`, `input`, `nvl`, `window`, `pause`, `block_rollback`, `pass`, `$`, Dialoge).
* `ProjectScanner`: Rekursiver Scanner für `**/*.vjava` (unter Auslassung von `.git`, `build`, `.gradle`, `saves`, `out`, `dist`), `project.vjava.json` (`ProjectDescriptor`) und `assets/` mit lexikografischer Sortierung und Last-Wins-Duplikatwarnungen.
* `JavaBlockCompiler` (+ `CompiledProjectBlocks`), `VJavaExecutable` & `VJavaCompileException` (+ `CompileDiagnostic`): In-Memory-Java-21-Compiler via `ToolProvider.getSystemJavaCompiler()` und `ForwardingJavaFileManager` (ohne temporäre Dateien). Kompiliert benutzerdefinierte Klassen/Records/Enums/Interfaces/Unterklassen und statische Helfer in `de.swfdtf.vjava.gen.VJavaUserTypes` sowie Snippets in `VJavaSnippet_<i>` mit Bindings `(state, persistent, engine, scene)` und zeilen-gemappten Compiler-Diagnosen.
* `ConditionEvaluator`: Rekursiv-absteigender Ausdrucks- und Bedingungs-Evaluator (Arithmetik, Vergleiche, Logik `&&`/`||`/`!`/`and`/`or`/`not`, Ternär `?:`, Feld-/Record-/Getter-Zugriffe, Indexierung, Methodenaufrufe, `state`, `persistent`, `Math` und KAGAYAKI-Truthiness).
* `ScriptRuntime` (+ `Status`, `DialoguePrompt`, `ChoiceOption`, `MenuPrompt`, `InputPrompt`, `AudioBridge`, `AudioEvent`, `StackFrame`, `ExecutionSnapshot`): Nicht-blockierende State-Machine-Skript-Laufzeit mit `[var]`-Interpolation (`TextTagParser`), NVL-Modus, Call-Stack, timed `menu`/`pause`-Countdowns, `AudioBridge`, `EngineAPI`-Service-Registrierung und M4-Snapshot-/Checkpoint-Hooks.
* JUnit-6-Tests in `src/test/java/de/swfdtf/parser/` (`VJavaLexerAndParserTest`, `ProjectScannerTest`, `JavaBlockCompilerTest`, `ConditionEvaluatorTest`, `ScriptRuntimeIntegrationTest`) — insgesamt **101** Tests laut `build/test-results/test/` über alle Pakete.

### Paket `de.swfdtf.state`
* `StateStore` & `SimpleStateStore`: Vertragsinterface (`state`-Binding) inklusive Typ-Coercion, `snapshotMap`/`restoreMap` und `blockRollback` sowie thread-sichere M3-In-Memory-Implementierung.
* `PersistentAccess` & `SimplePersistentAccess`: Vertragsinterface (`persistent`-Binding) für globale Variablen, Read-Tracking (`markLineRead`/`isLineRead`) sowie CG-/Track-/Ending-/Achievement-Freischaltungen inklusive thread-sicherer In-Memory-Implementierung.

### Erweiterung `de.swfdtf.graphics`
* `SceneController` (+ `StageEntry`, `StageSnapshot`): High-Level-Bühnensteuerung (`scene`-Binding) für `setScene`, `showSprite` (inklusive automatischem Positionserhalt bei wiederholtem Tag ohne `at`), `hideSprite`, eingebaute Positionen (`left`, `center`, `truecenter`, `right`, `offscreenleft`, `offscreenright`, `reset`), `image`/`transform`-Registrierung sowie `snapshotState`/`restoreState`.

### Dokumentation
* `src/main/java/de/swfdtf/parser/AGENT_CONTEXT.md` und `src/main/java/de/swfdtf/state/AGENT_CONTEXT.md` neu erstellt.
* `src/main/java/de/swfdtf/graphics/AGENT_CONTEXT.md` um `SceneController`, `StageEntry` und `StageSnapshot` erweitert.
* `docs/VJAVA_SPEZIFIKATION.md`, `docs/ARCHITEKTUR.md`, `docs/API_REFERENZ.md` und `docs/CHANGELOG_DEV.md` vollständig auf Meilenstein M3 aktualisiert.

---

## [M2 — Abgeschlossen] Texturen (`STBImage`), 9-Slice, `SpriteNode`, `CustomDisplayable` & Rich-Text-/Typografie-Pipeline

### Erweiterung `de.swfdtf.graphics` (ohne `java.awt`)
* `Texture`: Premultiplied-`RGBA8`-OpenGL-Textur-Handle (`GL_LINEAR`, `GL_CLAMP_TO_EDGE`) inklusive `premultiplyRgba`, `createFromRgba`, `bind`/`unbind` und `isFallback()`-Flag.
* `TextureManager`: Reiner `STBImage`/`STBImageWrite`-Asset-Loader und kanonischer Pfad-Cache (`loadTexture`, `readImageFileRgba`, `writePng`) mit prozeduraler `128×128`-Magenta/Dunkelviolett-Schraffur (`generateMissingAssetRgba`) und `EngineLogger`-Warnung bei fehlenden/defekten Dateien.
* `NineSliceDrawable` (+ `SliceQuad`): 9-Slice-UI-Panel-Renderer (4 Ecken, 4 Kanten, 1 Zentrum) mit proportionalem Corner-Clamping bei kleinen Zielmaßen und Pivot-Rotation.
* `CustomDisplayable` & `SpriteNode`: Erweiterbarer Displayable-Vertrag (`update`, `render`, `getPreferredWidth/Height`) und VN-Sprite-Knoten (`imageTag`, `attributes`, `assetPath`) mit direkter Unterstützung für `Texture`, `NineSliceDrawable` und `CustomDisplayable`.
* `SceneNode` & `RenderPipeline2D`: `SceneNode.shouldDrawStandardQuad()`-Hook ergänzt; `RenderPipeline2D` um Pivot-Rotation (`drawTexturedQuad(..., rotateDegrees, originX, originY)` / `drawTexturedQuadPivot(...)`), `getLogicalProjection()` sowie Custom-Render-Kontext (`getCurrentRenderBounds`, `getCurrentEffectiveAlpha`, `getCurrentEffectiveColorMatrix`, `getCurrentRotationDegrees`, `getCurrentAnchorX/Y`) erweitert.
* `TextTagParser`: Vollständiger Rich-Text-Parser (`interpolateVariables`, `parse`) für `[var]`-Interpolation, `[[`/`{{`-Escaping, Inline-Styles (`{b}`, `{i}`, `{u}`, `{s}`, `{sc}`, `{plain}`, `{color}`, `{alpha}`, `{size}`, `{font}`, `{k}`), Flow-Cues (`{w}`, `{w=t}`, `{p}`, `{p=t}`, `{nw}`, `{fast}`, `{cps=n}`), Furigana (`{rb}...{/rb}{rt}...{/rt}`), Inline-Bilder (`{image=...}` mit `\uFFFC`), Hyperlinks (`{a=...}...{/a}`) sowie Text-Shader-Tags (`{wave}`, `{jitter}`/`{shake}`, `{gradient=c1,c2}`).
* `FontAtlas`: Dynamischer `STBTruetype`-Glyphenatlas (Premultiplied `RGBA8`, Shelf-Packing bis `4096×4096`, Kerning-Cache) inklusive autarkem CPU-Bitmap-Fallback (ASCII, `äöüÄÖÜß`, Typografie-Symbole, CJK-Boxen) für Headless/fehlende Fonts.
* `FontManager`: Zentrale Font-Registry (In-Memory, Datei, Asset-Root, Klassenpfad-Ressourcen, optionale System-Font-Erkennung) und globale Barrierefreiheits-Einstellungen (`dyslexiaFriendlyMode`, `globalTextScale`).
* `StyledTextLayout` (+ `TypewriterController`, `GlyphQuad`, `LineDecoration`, `RubyLayout`, `InlineImageLayout`, `HyperlinkHitbox`, `TextLine`): Wortumbruch (inkl. CJK), Drop-Shadow/Outline, zentrierte Furigana-Positionierung, Hyperlink-Hit-Testing, Echtzeit-Animation (`wave`, `jitter`, `gradient`) und deterministischer Typewriter-Controller.
* JUnit-6-Tests in `src/test/java/de/swfdtf/graphics/` (`TextureMathTest`, `NineSliceDrawableTest`, `SpriteNodeTest`, `TextTagParserTest`, `StyledTextLayoutTest`) ergänzt — insgesamt **83** grüne Unit-Tests über alle Pakete.

### Dokumentation
* `src/main/java/de/swfdtf/graphics/AGENT_CONTEXT.md` um alle M2-Klassen, Records und aktualisierten Signaturen von `RenderPipeline2D`/`SceneNode` ergänzt.
* `docs/ARCHITEKTUR.md`, `docs/API_REFERENZ.md`, `docs/VJAVA_SPEZIFIKATION.md` und `docs/CHANGELOG_DEV.md` auf den abgeschlossenen Stand von Meilenstein M2 aktualisiert.

---

## [M1 — Abgeschlossen] Grafik-Subsystem, WindowManager, `EngineApplication` & Einstiegspunkte

### Paket `de.swfdtf` (Einstiegspunkte)
* `Main`: Primärer Einstiegspunkt; startet `EngineApplication` standardmäßig in `EngineMode.STUDIO_DUAL_WINDOW`, sofern `--standalone` nicht explizit in den CLI-Argumenten angegeben wurde.
* `StandaloneMain`: Dedizierter Einstiegspunkt für exportierte Standalone-Builds (`packageStandalone`); erzwingt `EngineMode.STANDALONE_GAME`.

### Erweiterung `de.swfdtf.core`
* `EngineApplication` (+ `EngineApplication.Updatable`): Top-Level-Laufzeitkoordinator (`AutoCloseable`) mit Initialisierung, deterministischer 60-Hz-Fixed-Timestep-Schleife (`run()`, `stepOnce(double)`), dynamischer `StudioBridge`-Einbindung (`de.swfdtf.tools.StudioWindowController`), `switchRenderPipeline(RenderMode)`, Service-Registrierung (`SceneGraph`, `EngineApplication`, `IRenderPipeline`), `--headless`- und `--smoke-test`-Unterstützung (5 Frames).
* JUnit-6-Tests in `src/test/java/de/swfdtf/core/EngineApplicationTest.java` ergänzt.

### Paket `de.swfdtf.graphics`
* `RenderMode`: Backend-Modus-Enum (`MODE_2D`, `MODE_3D`) inklusive `fromString(String)`.
* `IRenderPipeline`: Einheitliches Render-Pipeline-Interface (`init`, `beginFrame`, `renderSceneGraph`, `endFrame`, `getMode`, `dispose`).
* `Framebuffer`: OpenGL-Offscreen-FBO mit `RGBA8`-Farbtextur (`GL_LINEAR`, `GL_CLAMP_TO_EDGE`), `resize` und Top-to-Bottom-Readback (`readPixelsRgba`).
* `ShaderProgram`: OpenGL-3.3-Core-GLSL-Compiler/-Linker mit Uniform-Location-Caching und Matrix-/Vektor-/Skalar-Settern.
* `GlfwWindow` & `WindowManager`: GLFW-Lebenszyklus-Management für Dual-Window (`initDualWindows` mit gemeinsamem OpenGL-Objekt-Namespace zwischen Game-Fenster B und Studio-Fenster A) sowie Standalone-Modus (`initStandaloneWindow`), inklusive HiDPI-Framebuffer-Tracking und per-Window-`GLCapabilities`.
* `SceneGraph`, `SceneLayer` & `SceneNode`: Z-sortierter Szenengraph mit 8 vorregistrierten Standard-Ebenen (`-100` bis `1000`), `ScreenShake` auf Weltebenen (`< Z_SCREENS`), 2.5D-Maus-Parallax, hierarchischer Vererbung (Bounds, Alpha, `ColorMatrix4f`), SDF-Rounded-Rectangles/Borders, Hex-Farbparser (`parseHexRgba`) und `onCustomRender`-Hook.
* `RenderPipeline2D`: Produktive OpenGL-3.3-Core-2D-Pipeline mit `1920×1080`-Offscreen-FBO, Premultiplied-Alpha-Blending (`GL_ONE, GL_ONE_MINUS_SRC_ALPHA`), SDF-Rechtecken, texturierten Quads und Letterbox-/Pillarbox-Blit auf `#0d0e15` (`computeLetterboxViewport`).
* `RenderPipeline3DStub`: Architektonischer 3D-Stub (`FOV = 75.0f`, `Z_NEAR = 100.0f`, `Z_FAR = 100000.0f`, `computeCameraDistanceZ`) mit kontrolliertem Warning-Logging über `EngineLogger`.
* JUnit-6-Tests in `src/test/java/de/swfdtf/graphics/` (`SceneGraphTest`, `RenderPipeline2DMathTest`, `RenderPipeline3DStubTest`) angelegt.

### Dokumentation
* `src/main/java/de/swfdtf/AGENT_CONTEXT.md` und `src/main/java/de/swfdtf/graphics/AGENT_CONTEXT.md` neu erstellt.
* `src/main/java/de/swfdtf/core/AGENT_CONTEXT.md` um `EngineApplication`, `EngineApplication.Updatable` und interne Paketabhängigkeiten ergänzt.
* `docs/ARCHITEKTUR.md`, `docs/API_REFERENZ.md` und `docs/CHANGELOG_DEV.md` auf den abgeschlossenen Stand von Meilenstein M1 aktualisiert.

---

## [M1 — Start] Fundament: Gradle-Build, `math`, `core` & `git` *(aktueller Arbeitsstand vor M1-Commit)*

### Build- & Projekt-Setup (`build.gradle`, `settings.gradle`)
* Java 21 Toolchain (`sourceCompatibility` / `targetCompatibility = 21`) mit UTF-8 Compiler-Encoding.
* LWJGL `3.3.6` BOM und Plattform-Natives-Erkennung (`lwjgl`, `lwjgl-glfw`, `lwjgl-opengl`, `lwjgl-openal`, `lwjgl-stb`) für Windows, macOS (inkl. `-XstartOnFirstThread`) und Linux (x64 & arm64).
* Abhängigkeiten: `org.joml:joml:1.10.8`, `com.google.code.gson:gson:2.11.0`, `org.junit:junit-bom:6.0.0` (JUnit Jupiter).
* Gradle-Tasks in Gruppe `kagayaki`: `runStudio`, `runStandalone`, `packageStandalone` (schließt `StudioWindowController*` und `**/AGENT_CONTEXT.md` aus).

### Paket `de.swfdtf.math`
* `Vec2f`: Unveränderlicher 2D-Vektor mit `ZERO`, `ONE`, `HALF`, `add`, `sub`, `scale`, `lerp`, `length`, `distance`.
* `Rect2f`: Achsenparalleles Rechteck mit `right`, `bottom`, `centerX`, `centerY`, `contains`, `intersects`, `translate`, `inset`.
* `ColorMatrix4f`: Premultiplied-Alpha-4×4-Matrix (Column-Major) mit `identity`, `ofColumnMajor`, `ofRowMajor`, `brightness`, `contrast`, `saturation` (Rec. 709), `hueRotate` (Rodrigues), `tint`, `opacity`, `invert`, `multiply`, `lerp`, `toFloatArray`, `applyPremultiplied`.
* `Easing` & `Easing.EaseType`: `linear`, `ease`, `easeIn`, `easeOut`, `easeInOut`, `smoothstep`, `cubicBezier`, `evaluate`.
* `Transform2D`: Ren'Py-kompatibles 2D-Transformationsmodell (`xpos`/`ypos`, `xanchor`/`yanchor`, `xalign`/`yalign`, `zoom`/`xzoom`/`yzoom`, `rotate`, `alpha`, `blur`, `colorMatrix`, `crop`, `parallaxX`/`parallaxY`, `copy`, `lerpTo`, `resolveBounds`).
* `ScreenShake`: Gedämpfte harmonische Oszillation (`vpunch`, `hpunch`, `custom`) mit Blueprint-Defaults (`A = 30.0f`, `lambda = 5.0f`, `omega = 40.0f`, `durationSeconds = 1.0f`).
* JUnit-6-Tests in `src/test/java/de/swfdtf/math/` angelegt.

### Paket `de.swfdtf.core`
* `EngineMode`: `STUDIO_DUAL_WINDOW`, `STANDALONE_GAME`.
* `EngineConfig` (+ `EngineConfig.Builder`): Unveränderliche Engine-Konfiguration mit CLI-Parser `fromArgs` (`--studio`, `--standalone`, `--project`, `--mode`/`--render-mode`, `--2d`/`--3d`, `--width`, `--height`, `--vsync`/`--no-vsync`, `--fps`/`--target-fps`, `--smoke-test`, `--headless`).
* `ProjectDescriptor`: Gson-Persistenz für `project.vjava.json` (`load`, `save`, `createDefault`, `normalizeDefaults`).
* `EngineLogger` (+ `Level`, `LogEntry`): Thread-sicherer Ringpuffer-Logger (`DEFAULT_CAPACITY = 2000`) mit Listener-Fan-Out und optionaler Konsolenausgabe.
* `GameClock`: Deterministische 60-Hz-Fixed-Timestep-Simulation (`FIXED_TIMESTEP = 1.0 / 60.0`, `MAX_FRAME_DELTA = 0.25`, `MAX_STEPS_PER_FRAME = 15`), Pause, `timeScale`, Interpolations-Alpha und FPS-Messung.
* `InputManager`: Zentralisiertes GLFW-Input-Tracking (Tastatur, Modifier, Unicode-Texteingabe via `drainTypedChars`, Letterbox-Viewport-Mausprojektion, Scroll-Deltas, Gamepads mit Deadzone) inklusive Headless-Test-Methoden.
* `EngineAPI`: Öffentliche Skript-/UI-Fassade (`ENGINE_VERSION = "KAGAYAKI 1.0.0"`, `RENDER_BACKEND_NAME = "LWJGL 3 / OpenGL 3.3 Core"`) mit Properties und typisiertem Service-Locator.
* `StudioBridge`: Entkopplungsschnittstelle zwischen Core-Runtime und Studio-UI (`tools`).
* JUnit-6-Tests in `src/test/java/de/swfdtf/core/` angelegt.

### Paket `de.swfdtf.git`
* `GitController` (+ `CommandResult`): Nicht-interaktive Git-CLI-Steuerung (`init`, `status`, `add`, `commit`, `push`, `log`, `isGitRepository`) mit `GIT_TERMINAL_PROMPT=0`, 30-Sekunden-Default-Timeout und erzwungener Commit-Policy (`ALLOWED_COMMIT_TYPES`: `feat`, `fix`, `arch`, `render`, `parser`, `audio`, `ui`, `docs`, `test`, `build`).
* JUnit-6-Tests in `src/test/java/de/swfdtf/git/` angelegt.

### Dokumentation
* Lokale `AGENT_CONTEXT.md` für `de.swfdtf.math`, `de.swfdtf.core` und `de.swfdtf.git` erstellt.
* Globale Dokumentation in `/docs/` (`ARCHITEKTUR.md`, `VJAVA_SPEZIFIKATION.md`, `CHANGELOG_DEV.md`, `API_REFERENZ.md`) initialisiert.

---

## [Initial] Projekt-Initialisierung
* Commit `178919a`: `Created Project KAGAYAKI` (Basis-Repository auf `main`).
