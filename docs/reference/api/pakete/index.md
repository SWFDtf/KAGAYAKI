# Java-API nach Paketen

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

Alle öffentlichen Typen der Engine mit Konstruktoren, Methoden, Argumenten, Rückgabewerten und Exceptions,
erzeugt aus Signatur und Javadoc. Für eigene Spiele ist zuerst
[`de.swfdtf.game`](de.swfdtf.game.md) gedacht; die übrigen Pakete sind die Bausteine der Engine und des Studios.

| Paket | Öffentliche Typen | Seiten |
| :--- | ---: | :--- |
| `de.swfdtf` | 2 | [alle Typen](de.swfdtf.md) |
| `de.swfdtf.ai` | 134 | [AabbOccluder bis TransmissionLog](de.swfdtf.ai-1.md)<br>[TransmissionLog.Entry bis WallSegment](de.swfdtf.ai-2.md) |
| `de.swfdtf.assets` | 135 | [ArtifactCache bis SceneAssetManifest.Kind](de.swfdtf.assets-1.md)<br>[SceneAssetSwitcher bis VoiceSilenceTrimmer.TrimResult](de.swfdtf.assets-2.md) |
| `de.swfdtf.audio` | 303 | [AcousticMaterial bis BrirSynthesizer.Path](de.swfdtf.audio-1.md)<br>[BusCompressor bis ProximityVoiceRouter](de.swfdtf.audio-2.md)<br>[RadioTuner bis ZeroLatencyConvolver](de.swfdtf.audio-3.md) |
| `de.swfdtf.core` | 679 | [AccessibilityInputBus bis DwellClickController.ClickKind](de.swfdtf.core-1.md)<br>[DwellClickController.DwellMode bis GyroRwsScaler](de.swfdtf.core-2.md)<br>[HapticAudioBridge bis JavaBlockDryRunner.Result](de.swfdtf.core-3.md)<br>[JobHandle bis PackageSignatureVerifier](de.swfdtf.core-4.md)<br>[PackageSignatureVerifier.PublisherCertificate bis RenderSnapshot.Writer](de.swfdtf.core-5.md)<br>[RenderSnapshotBuffer bis SwitchScanEngine.Config](de.swfdtf.core-6.md)<br>[SwitchScanEngine.Config.Builder bis ZoomAnchor](de.swfdtf.core-7.md) |
| `de.swfdtf.core.api` | 10 | [alle Typen](de.swfdtf.core.api.md) |
| `de.swfdtf.ecs` | 43 | [alle Typen](de.swfdtf.ecs.md) |
| `de.swfdtf.game` | 19 | [alle Typen](de.swfdtf.game.md) |
| `de.swfdtf.gameplay` | 235 | [AbstractGenreSubsystem bis EvidenceBoardGraph](de.swfdtf.gameplay-1.md)<br>[EvidenceBoardGraph.Claim bis TacticalUtilityAi.ActorState](de.swfdtf.gameplay-2.md)<br>[TacticalUtilityAi.MovePlan bis WorldInteractableMap.TriggerResult](de.swfdtf.gameplay-3.md) |
| `de.swfdtf.git` | 55 | [alle Typen](de.swfdtf.git.md) |
| `de.swfdtf.graphics` | 1418 | [AdaptiveFallbackGraph bis AudioSpectrumTexture](de.swfdtf.graphics-1.md)<br>[AutoExposurePass bis CdlodTerrain](de.swfdtf.graphics-2.md)<br>[CdlodTerrain.GridMesh bis Deferred2DRenderer.SurfaceSampler](de.swfdtf.graphics-3.md)<br>[DeferredHybridPath bis FootRollPlanter.Placement](de.swfdtf.graphics-4.md)<br>[FootstepEventDetector bis GlWaterCausticsRenderer](de.swfdtf.graphics-5.md)<br>[GlyphAtlas bis IndirectCountSubmitter.Backend](de.swfdtf.graphics-6.md)<br>[InertialBlender bis Material3D.ShaderStyle](de.swfdtf.graphics-7.md)<br>[MaterialDomain bis ObjectMotionBlurPass.GlPass](de.swfdtf.graphics-8.md)<br>[ObjectMotionController bis PeriodicGradientNoise3D](de.swfdtf.graphics-9.md)<br>[PeriodicPath2D bis RadianceCascadesGI.Scene](de.swfdtf.graphics-10.md)<br>[RadianceCascadesGlPass bis Scene3DAnimationAndPhysicsServices.VertexWindSystem](de.swfdtf.graphics-11.md)<br>[Scene3DWorld bis ShaderValidatorCli](de.swfdtf.graphics-12.md)<br>[ShaderVariantCache bis Ssao2DPass](de.swfdtf.graphics-13.md)<br>[StateDrivenCamera bis TextTagParser.TextSpan](de.swfdtf.graphics-14.md)<br>[TextTagParser.TextStyle bis UiLayerPass.Effect](de.swfdtf.graphics-15.md)<br>[UiOverdrawHeatmapPass bis VulkanShaderCompiler.Stage](de.swfdtf.graphics-16.md)<br>[VulkanTimelineScheduler bis XpbdParticleSolver2D](de.swfdtf.graphics-17.md) |
| `de.swfdtf.graphics.stage3d` | 30 | [alle Typen](de.swfdtf.graphics.stage3d.md) |
| `de.swfdtf.graphics.stage3d.render` | 4 | [alle Typen](de.swfdtf.graphics.stage3d.render.md) |
| `de.swfdtf.liveops` | 81 | [alle Typen](de.swfdtf.liveops.md) |
| `de.swfdtf.lsp` | 93 | [alle Typen](de.swfdtf.lsp.md) |
| `de.swfdtf.math` | 130 | [ArcLengthTable bis SdfScene2D.Union](de.swfdtf.math-1.md)<br>[SeedNode bis XpbdSystem3D](de.swfdtf.math-2.md) |
| `de.swfdtf.narrative` | 81 | [alle Typen](de.swfdtf.narrative.md) |
| `de.swfdtf.net` | 133 | [AdaptiveInputDelay bis PacketCrypto.KeyExchange](de.swfdtf.net-1.md)<br>[PacketSocket bis WebSocketTransport.Host](de.swfdtf.net-2.md) |
| `de.swfdtf.parser` | 573 | [AnsiHighlighter bis PrattExpressionParser.Operator](de.swfdtf.parser-1.md)<br>[PrecompiledGame bis VJavaAst.HitboxStatement](de.swfdtf.parser-2.md)<br>[VJavaAst.HostCommandStatement bis VJavaAudioDslParser](de.swfdtf.parser-3.md)<br>[VJavaAudioGraphAnalyzer bis VJavaCstNodes.LetStmt](de.swfdtf.parser-4.md)<br>[VJavaCstNodes.ListExpr bis VJavaType.Scheme](de.swfdtf.parser-5.md)<br>[VJavaType.Var bis YarnLexer.Token](de.swfdtf.parser-6.md) |
| `de.swfdtf.physics` | 65 | [alle Typen](de.swfdtf.physics.md) |
| `de.swfdtf.platform` | 346 | [AbstractPlatformServices bis GlfwPointerBridge](de.swfdtf.platform-1.md)<br>[GpuDriverBlocklist bis PointerFrameStream.GestureType](de.swfdtf.platform-2.md)<br>[PointerFrameStream.Letterbox bis WorkerPlatformThreads](de.swfdtf.platform-3.md) |
| `de.swfdtf.state` | 485 | [AccessibilityProfileShare bis EpochReclaimer.Guard](de.swfdtf.state-1.md)<br>[ErrorSmoother bis NetReplayRecorder.ReplaySimulation](de.swfdtf.state-2.md)<br>[NpcNavProgress bis RgaSequence.Op](de.swfdtf.state-3.md)<br>[RollbackAudioCrossfader bis SkeletonPoseSnapshot](de.swfdtf.state-4.md)<br>[SkeletonPoseSnapshot.IkTarget bis ZstdDictionaryTrainer](de.swfdtf.state-5.md) |
| `de.swfdtf.tools` | 1123 | [ActionPlatformerStarter bis ChurnHeatMap](de.swfdtf.tools-1.md)<br>[ChurnHeatMap.Commit bis DialogScriptGitDiffService.ChangeKind](de.swfdtf.tools-2.md)<br>[DialogScriptGitDiffService.LabelDiff bis GlFramebufferReader](de.swfdtf.tools-3.md)<br>[GlossaryStemmer bis LintAutofixer](de.swfdtf.tools-4.md)<br>[LintAutofixer.FixResult bis PackagingAndDistributionServices.ArchiveSecurityAndPerfUtils](de.swfdtf.tools-5.md)<br>[PackagingAndDistributionServices.ArchiveSecurityAndPerfUtils.DeltaPatchBundle bis QualityAssuranceAndReleaseServices.RoadmapProgressReporter](de.swfdtf.tools-6.md)<br>[QualityAssuranceAndReleaseServices.RoadmapProgressReporter.RoadmapSummary bis ShowcaseBenchmarkSuite.GpuProbe](de.swfdtf.tools-7.md)<br>[ShowcaseBenchmarkSuite.ShowcaseScene bis StudioUndockedWindowManager.GlContextIsolationToken](de.swfdtf.tools-8.md)<br>[StudioUndockedWindowManager.UndockedPanelWindow bis TranslationCoverageAuditor](de.swfdtf.tools-9.md)<br>[TranslationCoverageAuditor.CoverageReport bis VoiceSubtitleSyncService.SubtitleCue](de.swfdtf.tools-10.md)<br>[VoiceSubtitleSyncService.SyncResult bis ZstdFrameCodec](de.swfdtf.tools-11.md) |
| `de.swfdtf.ui` | 699 | [AboutScreen bis ColorPickerDock.PaletteMatch](de.swfdtf.ui-1.md)<br>[ColorPickerPopover bis FoldingCodeView](de.swfdtf.ui-2.md)<br>[FontPairingTester bis MiniInspectorScreen](de.swfdtf.ui-3.md)<br>[MinimapWidget bis ReorderableVirtualList](de.swfdtf.ui-4.md)<br>[RichCodeTextArea bis StickyScrollContainer](de.swfdtf.ui-5.md)<br>[StickyScrollHeader bis UiPolishAndServices.MusicRoomSeekController](de.swfdtf.ui-6.md)<br>[UiPolishAndServices.PromptGlyphMapper bis ZenMode.TypewriterView](de.swfdtf.ui-7.md) |
| `de.swfdtf.vfx` | 111 | [AcousticRippleField bis VfxSimTarget](de.swfdtf.vfx-1.md)<br>[VfxStage bis WetSurfacePass](de.swfdtf.vfx-2.md) |
| `de.swfdtf.world` | 86 | [alle Typen](de.swfdtf.world.md) |
| `de.swfdtf.xr` | 54 | [alle Typen](de.swfdtf.xr.md) |

[Alle Enums mit ihren Werten](enums.md) · [Alle Exceptions](exceptions.md)
