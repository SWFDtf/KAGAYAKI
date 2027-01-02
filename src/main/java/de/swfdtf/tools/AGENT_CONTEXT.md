# Package `de.swfdtf.tools` — AGENT_CONTEXT

## Zweck des Pakets
Entwickler-Werkzeuge, Dual-Window-Studio-UI und Standalone-Build-Pipeline von KAGAYAKI (Meilenstein M7): `ProjectTemplateGenerator` erzeugt lauffähige Starter-Projekte inklusive prozeduraler PNG-/WAV-Assets (ohne `java.awt`); `VJavaLinter` prüft `.vjava`-Skripte statisch auf fehlende Labels/Assets/Sprecher, unerreichbare Labels und In-Memory-Java-21-Kompilierbarkeit; `VpakArchiver` packt und verifiziert Deflate-/CRC32-komprimierte `.vpak`-Archive; `StandaloneBuilder` exportiert eigenständige Game-only-Distributionen; `LiveDirectorOverlay` (`D`) und `DeveloperInspectors` (`Shift+R`, `Shift+I`, `Shift+C`, `Shift+O`) bieten In-Engine-Regie-, Live-Reload-, Style-Inspektor-, Koordinaten-Picker-, Live-Java-Konsolen- und Warp-Werkzeuge; `StudioWindowController` (`implements StudioBridge`) betreibt Studio-Fenster A.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.graphics.stage3d`: 3D-Buehnenzustand (`Stage3D`, `Stage3DSnapshot`, `Stage3DBuiltins`).
- `de.swfdtf.core` (`EngineAPI`, `EngineApplication`, `EngineLogger`, `ProjectDescriptor`, `StudioBridge`; P0-Welle 5: `VfsSource` in `VpakVfsSource`, `RenderDevice`, `Gl33RenderDevice`, `Gles3RenderDevice`, `WebGl2RenderDevice`, `ShaderDialect` in `TargetTriple`/`TargetBuildPlanner`)
- `de.swfdtf.audio` (`AudioDecoder`)
- `de.swfdtf.graphics` (P0-Welle 19: `SkeletonAsset`, `ClipAsset`, `PoseBuffer` in `SkeletonImporter`; P0-Welle 15: `TerrainHeightmap` im World-Editor; `FontManager`, `RenderMode`, `RenderPipeline2D`, `SceneController`, `SceneLayer`, `SpriteNode`, `TextureManager`, `WindowManager`; P0-Welle 10: `OpenTypeFontFile`, `OpenTypeFontBuilder` in `FontSubsetterService`)
- `de.swfdtf.math` (`Rect2f`, `Transform2D`)
- `de.swfdtf.parser` (`JavaBlockCompiler`, `ProjectScanner`, `ScriptRuntime`, `ScriptSession`, `VJavaAst`, `VJavaCompileException`, `VJavaParseException`; P0-Welle 7: `VJavaBytecodeEmitter`, `VJavaCoreAst`, `VJavaModuleSystem`, `VJavaSsaIr`, `VJavaTypeChecker` in `KagayakiIr`; P0-Welle 10: `CldrPluralRules`, `ProjectScanner`, `VJavaAst` in `Xliff21Bridge`; P0-Welle 23: `VJavaLexer` in `AssetCatalogIndex`)
- `de.swfdtf.state` (`HistoryLog`, `PersistentAccess`, `SaveSlotData`, `StateStore`)
- `de.swfdtf.narrative` (P1-Welle 53 B: `StoryGraph`, `StoryNode`, `SceneNode`, `ChoiceEdge`, `ConditionGuard`, `GuardExpr`, `StoryFlowchartExtractor` in `StoryReachabilityAnalyzer`/`StoryGuardSatisfiability`/`StoryRouteWordCounter`/`StudioCliRunner` `story-lint`)
- `de.swfdtf.world` (`TileLayerStack`, `TileLayer` in `WorldEditorScene`/`WorldEditDelta`/`WorldEditorViewport`; P0-Welle 15)
- `de.swfdtf.assets` (`AssetImporter`, `ImportContext`, `ImportSettings` in `SkeletonImporter`; P0-Welle 19; `DurableKvStore` in `AssetCatalogIndex`; P0-Welle 23)
- `de.swfdtf.gameplay` (P0-Welle 24: `GenreSubsystem`, `GenreSubsystemRegistry`, `SeededRandom` in `TemplateManifestValidator`, `TemplateBotRunner`, `ShowcaseBenchmarkSuite`)
- `de.swfdtf.ai` (`DialogDraftProposal` in `DialogDraftPanel`; `#6036`)
- `de.swfdtf.vfx` (`VfxWorld`, `VfxModule`, `VfxModuleType`, `VfxParam`, `VfxStage`, `EmitterAsset` in `ParticleEditorPanel`; `#4844`)
- `de.swfdtf.platform` (`FileDialogs`, `FileDialogFilter`, `QuitCoordinator` im `StudioWindowController`; Welle K-7, `#5454`, `#5455`)
- `de.swfdtf.ui` (`Fixed`, `HBox`, `Screen`, `ScreenManager`, `Slider`, `TextButton`, `TextInput`, `TextWidget`, `ThemePalette`, `UiNode`, `VBox`, `Viewport`, `WindowBox`)
- Externe Bibliotheken: `com.google.gson.*` (`StandaloneBuilder`), `org.lwjgl.glfw.GLFW` (`LiveDirectorOverlay`, `DeveloperInspectors`); JDK `java.xml` (`org.w3c.dom`, `javax.xml.parsers`) in `Xliff21Bridge`.

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `CloudSaveConflictDialog` | `final class` | Modaler Auswahldialog (`extends Screen`, `implements CloudSaveProvider.ConflictDialog`) für divergierende Cloud-Spielstände (`#5496`): zeigt Metadaten, hält beide Vorschau-Byte-Arrays bereit, hebt die Vorauswahl hervor und löst erst bei Klick auf; GPU-Texturvorschau noch offen. |
| `TimelineDeadEndDetector` | `final class` | `#2350`: Speicherstände ohne passendes Label, Teil des Release-Audits. |
| `GoapPlanInspector` | `final class` | `#4460`: Suchbaum einer GOAP-Planung mit g/h/f, gewähltem Pfad und fehlenden Vorbedingungen |
| `AudioUnderrunMonitor` | `final class` | Stimmenpool, Puffer-Füllstand, Latenz und Underruns (`#1286`). |
| `AssetLatencyHistogram` | `final class` | I/O-, STB- und Upload-Latenz getrennt (`#1287`). |
| `KagProfile` | `final class` | `.kagprof`-Trace mit A/B-Vergleich (`#1288`). |
| `ReviewTaskIndex` | `final class` | Kommentar-Tags als Task-Panel (`#1292`). |
| `ScenePacingDashboard` | `final class` | Wortbudget und Pacing je Skript (`#1293`). |
| `StateWatchHistory` | `final class` | Delta-Baum je Debugger-Schritt (`#1296`). |
| `HotSwapCompatibilityCheck` | `final class` | Soft-Reset-Prüfung vor Hot-Swap (`#1297`). |
| `AssetImportAssistant` | `final class` | `snake_case`-Import mit `image`-Deklaration (`#1300`). |
| `JavaBlockImportAssistant` | `final class` | Vervollständigung samt Header-Import (`#1302`). |
| `VisemeTrackEditor` | `final class` | Editierbare Visem-Spur (`#1305`). |
| `ScopedSearchReplace` | `final class` | Suchen/Ersetzen mit Scope und Vorschau (`#1307`). |
| `TestRunMatrixPanel` | `final class` | Playthrough-/JUnit-Matrix (`#1309`). |
| `DuplicateAssetDetector` | `final class` | dHash und Audio-Fingerprint (`#1313`). |
| `StructuralAstReplace` | `final class` | Pattern-Variablen-Ersetzung (`#1314`). |
| `VJavaSourceRegions` | `final class` | Paketintern: Code/Text/Kommentar-Regionen. |
| `VoiceCueSheet` | `final class` | Aufnahmebogen CSV/JSON mit `MISSING`-Status (`#1325`) |
| `FlowCoverageGraph` | `final class` | Besuchsabdeckung im Flow-Graph, Mermaid (`#1331`) |
| `PlaythroughBudgetCheck` | `final class` | `perf-budget.json`-Gate, CLI `perf-budget`, Preflight (`#1326`) |
| `EditorMacro` | `final class` | Makro-Rekorder, `.kagmacro`, Command-Palette (`#1332`) |
| `SplitLanguagePreview` | `final class` | Gekoppelte Quell-/Zielsprachen-Viewports (`#1329`) |
| `SharedDebugSession` | `final class` | Geteilte Debug-Sitzung Host/Client über TCP (`#1319`) |
| `DrawCallInspector` | `final class` | Draw-Calls listen und hervorheben (`#1321`) |
| `SceneHierarchyInspector` | `final class` | Ebenen/Knoten mit Sichtbarkeits-Schalter (`#1334`) |
| `ShaderTuningEditor` | `final class` | Shader-Editor mit Fehlerzeile und `@uniform`-Slidern (`#1323`) |
| `ParticlePresets` | `final class` | Preset `snow_gentle` (`#1328`) |
| `EffectAnalyzer` | `final class` | Escape-/Effektanalyse, meldet unreine `@pure`-Funktionen (`#5339`). |
| `IrToJsEmitter` | `final class` | KIR → JavaScript (`#5340`). |
| `IrToWasmEmitter` | `final class` | KIR → WebAssembly-Binärmodul (`#5341`). |
| `IrBinaryFormat` | `final class` | Versioniertes KIR-Binärformat für Build-Caches (`#5342`). |
| `DebugLocationTracker` | `final class` | Erhält Quellpositionen durch KIR-Passes (`#5343`). |
| `CompilerPluginHost` | `final class` | Compiler-Plugin-API für Passes, Diagnosen, Codegen-Hooks (`#5344`). |
| `StrengthReductionPlugin` | `final class` | Beispiel-Plugin mit Pass `strength-reduce` (`#5344`). |
| `AssetImportCli` | `final class` | Headless-Import `import --all [--fail-on-warning] [--project <dir>]` über `StudioCliRunner import` (`#5646`): importiert alle PNG/glTF-Quellen über `AssetImporter.execute`, Exit 0/1/2, Fehler `[ERROR]` und Warnungen `[WARN]` auf stderr, Quellen über 64 MiB abgelehnt. |
| `AssetImportCli.Outcome` | `record` | Ergebnis eines Imports (`exitCode`, `assets`, `errors`, `warnings`, `protocol`). |
| `PngAssetImporter` | `final class` | Importer `kagayaki.texture.png` (`#5646`): dekodiert über `PngImageCodec`, Artefakte `texture.rgba` und `texture.size`, defekte Dateien als `IllegalArgumentException`. |
| `GltfAssetImporter` | `final class` | Importer `kagayaki.model.gltf` (`#5631`): reines glTF-2.0-JSON (GLB abgelehnt), Artefakt `model.summary`, Version `1` erhöht Reimporte nur für glTF-Assets. |
| `ImportProtocolModel` | `final class` | Datenmodell des Import-Protokolls (`#5641`): Zeilen je Asset bzw. Warnung/Fehler, Schweregrad- und Pfadfilter, `activate(row)` liefert `InspectorRequest`. |
| `ImportProtocolModel.Entry` / `Row` / `InspectorRequest` / `Severity` / `Filter` | `record` / `enum` | Protokolleintrag, sichtbare Zeile, Inspector-Anfrage, Schweregrad (`OK`, `WARNING`, `ERROR`) und Filter (`ALL`, `WARNINGS`, `ERRORS`). |
| `ImportProtocolPanel` | `final class` | Studio-Widget (`UiNode`) für das Import-Protokoll (`#5641`): ein `TextWidget` je Zeile, Doppelklick (400 ms) auf Warnung/Fehler sendet eine Inspector-Anfrage. Noch nicht in das Studio-Layout eingehängt. |
| `PlatformSmokeRunner` | `final class` | Headless-Smoke-Test (`#5447`, Gradle `platformSmoke`): Boot (Starterprojekt + Deskriptor), Szene laden (VJavaLinter ohne Fehler), Speichern (SaveManager-Slot zurücklesen); Gesamtbudget 60 s, Exit 1 bei Überschreitung. |
| `PlatformSmokeRunner.Step` / `StepResult` / `Report` | `record` | Schritt (Name, Callable), Schrittergebnis und Gesamtbericht. |
| `ModSdkExporter` | `final class` | Mod-SDK-Export `mod-sdk <projectDir> <outDir>` über `StudioCliRunner` (`#5846`): API-Stubs `de.swfdtf.modsdk` (`ModEntry`, `ModContext`), `schema/mod.schema.json`, Beispielmod `examples/hello-mod`, README; kein Spielquellcode. |
| `ModSdkExporter.Result` | `record` | Wurzelpfad und relative Dateiliste eines SDK-Exports. |
| `VSCodeLaunchConfigGenerator` | `final class` | VS-Code-Launch-Provider (`#5292`): erzeugt `.vscode/launch.json` mit Spiel-Start per Debugger (erste Konfiguration, `--standalone <projectDir>`), Start ab Label (`--start-label`) und Attach an JDWP-Port 5005; `write(projectDir)` schreibt die Datei. |
| `ProjectTemplateGenerator` | `final class` | Erzeugt vollständige, Lint-saubere KAGAYAKI-Starterprojekte (`project.vjava.json`, `main.vjava`, `ui/screens.vjava`, `tl/english/translations.vjava`) samt prozeduralen PNG- und WAV-Assets ohne `java.awt`. |
| `IdeSetup` | `final class` | `setupIde`: legt in einem bestehenden vJava-Projekt `build.gradle`/`settings.gradle` für die IDE an; überschreibt nichts, `createProject` ruft es nie auf. |
| `CreateProjectCli` | `final class` | Kommandozeilen-Einstieg für `createProject` (Gradle-Plugin, Maven-`exec`): `--dir` (Standard `project`), `--template` (Standard `STARTER`), `--with-main` (`game.Main`), `--java-dir`; überschreibt weder nicht leere Ordner noch eine vorhandene Startklasse. |
| `VJavaLinter` | `final class` | Statischer Projekt- und Compiler-Validator für Entry-Label, `jump`/`call`/`menu`-Ziele, Label-Erreichbarkeit, `assets/`-Existenz, Sprecherdefinitionen und `@->{ ... }<<`-Java-21-Kompilierung. P1-Welle 12: zusätzlich Audio-Graph-Diagnosen (`AUDIO_GRAPH_CYCLE`, `STEM_DURATION_MISMATCH`, `STEM_SAMPLE_RATE_MISMATCH`, `MISSING_STEM_FILE`, `UNREACHABLE_MUSIC_STATE`, `#2049`) über `parser.VJavaAudioGraphAnalyzer` und statische ICU-Argumentprüfung (`ICU_SCHEMA_MISMATCH`, `ICU_SYNTAX_ERROR`, `#2628`) gegen die `default`-/`$`-Variablen. P1-Welle 36: `VJ-UI-101` (ERROR) für unbekannte StateStore-Pfade und Typfehler in `bind`/`twoWay`/`expr` von Screens (`#1829`, über `ui.UiDirectiveBinder`). |
| `VJavaLinter.Severity` | `enum` | Schweregrad einer Lint-Diagnose (`ERROR`, `WARNING`). |
| `VJavaLinter.LintIssue` | `record` | Einzelne Lint-Diagnose mit `severity`, `code`, `message`, `sourceFile` und 1-basierter `lineNumber`. |
| `VJavaLinter.LintReport` | `record` | Aggregierter Lint-Bericht mit unveränderlicher `issues`-Liste sowie `errorCount`, `warningCount`, `isClean()` und `hasErrors()`. |
| `VJavaCodemod` | `final class` | Deklarative Umbau-Regeln für `.vjava`-Quelltext (`#5337`): `apply(source, rules)` benennt Aufrufstellen `alt(…)` in `neu(…)` um, zeichenweise mit Erkennung von Kommentaren, Strings und Blockkommentaren; alles außerhalb der Treffer bleibt byte-genau erhalten, Regeln werden in einem Durchlauf angewendet. |
| `VJavaCodemod.CallRule` | `record` | Regel `from` → `to` mit Bezeichnerprüfung im Konstruktor. |
| `VJavaCodemod.Result` | `record` | Umgeschriebener Text (`text`) und Anzahl ersetzter Aufrufstellen (`replacements`). |
| `VpakArchiver` | `final class` | Binärer `.vpak`-Packer und -Reader (`MAGIC = "VPAK"`, `FORMAT_VERSION = 1` bzw. `2` mit AES-256-CTR) mit Deflate-Kompression und CRC32-Integritätsprüfung pro Eintrag. |
| `ReachableReleasePacker` (+ `Result`) | `final class` | P1-Welle 14/15 (`#5651`): packt ein Projekt ohne unreferenzierte Assets (`AssetReachability`, `VpakArchiver.packExcluding`), Bericht listet Ausgeschlossenes. |
| `VpakArchiver.VpakEntryInfo` | `record` | Metadaten eines gepackten `.vpak`-Eintrags (`path`, `uncompressedSize`, `compressedSize`, `crc32`). |
| `VpakArchiver.VpakArchive` | `static final class` | Geöffnetes `.vpak`-Archiv-Handle (`implements AutoCloseable`) für indiziertes Lesen, Pfadprüfung und CRC32-verifiziertes Entpacken. |
| `SecretScanner` | `final class` | Pre-Push-Gate (#3238): sucht PEM-Privatschlüssel, AWS-/GitHub-Tokens und hartcodierte Zugangsdaten; Exit-Code `1` bei Fund (Hook `scripts/hooks/pre-push`). |
| `AssetBudgetLinter` | `final class` | Asset-Budget-Linter (#3264) für Texturgrößen, UI-Icons und Audiobitraten (`ASSET_BUDGET_EXCEEDED`). |
| `CliReportSchema` | `final class` | JSON-Berichtsformat und Schema-Prüfung der CLI-Unterkommandos (#3265). |
| `LocalizationAudit` | `final class` | Vollständigkeits- und Platzhalter-Audit der Sprachdateien (#3262). |
| `SaveLoader` | `final class` | Gehärteter Lader für `KST2`- und `.ksav`-Spielstände, wirft `SaveCorruptionException` (#3263). |
| `SavegameFuzzCorpus` | `final class` | Deterministischer Fuzzing-Corpus korrupter Spielstände (#3263). |
| `DocSnippetVerifier` | `final class` | Gradle-Task `verifyDocSnippets` (#3240): kompiliert `java`-Blöcke und linted `vjava`-Blöcke aus `docs/*.md`; Fragmente mit `<!-- verify: skip -->` werden übersprungen. |
| `PitestBudgetGate` | `final class` | Gradle-Task `pitestGate` (`#3227`): parst PITest-`mutations.xml` (XXE-gesichert), erzwingt paketweise Kill-Ratio-Budgets (`de.swfdtf.core`/`state >= 85 %`) und filtert inkrementelle Zielklassen. |
| `ShaderSpirvValidator` | `final class` | Gradle-Task `validateShaders` (`#3244`): prüft alle Engine-Core-Shader auf Uniform-Bindings über OpenGL Core und Vulkan sowie optional mit `glslangValidator` und `spirv-val`. |
| `DocSandboxRunner` | `final class` | Doku-Sandbox-Runner (#3239): `runAll(docsDir)` / `run(location, source)` übersetzt alle `vjava`-Blöcke aus `docs/*.md` (Zaun-Einrückung entfernt, Fragmente in `label`-Gerüst) und liefert SHA-256 der `ScriptFileAst`; `startWorker()` ist ein Loopback-Worker auf `127.0.0.1` (`POST /run`, Größenlimit `MAX_BODY_BYTES`). |
| `VpakResourceProvider` | `final class` | `ResourceProvider`-Implementierung auf Basis von `VpakArchiver.VpakArchive` zum direkten Booten aus `game.vpak` ohne Entpacken. |
| `StandaloneBuilder` | `final class` | `subsetLargeFonts` (`#1997`) kürzt Schriften über 2 MiB auch für JAR- und Web-Export. Exportiert lint-validierte Projekte in eigenständige Standalone-Distributionen (`game.vpak`, `run_game.sh`/`run_game.bat` für `de.swfdtf.StandaloneMain --standalone .`, optionales JAR, `standalone-packaging.json`). `#2650`: `RELEASE` mit `lqa.json` bricht unter der LQA-Schwelle ab. |
| `StandaloneBuilder.BuildResult` | `record` | Zusammenfassung eines abgeschlossenen Standalone-Exports mit Ausgabepfaden und Anzahl gepackter `.vpak`-Einträge. |
| `StandaloneBuilder.JarOptions` | `record` | Optionen des JAR-Exports (`obfuscate`, `encryptStrings`). |
| `VJavaToJava` | `final class` | `transformJava`: je `.vjava` eine Java-Klasse, die das AST aufbaut. |
| `JarExporter` | `final class` (intern) | Baut `game.jar` aus Skript- und Blockklassen und Projektdateien. |
| `ClassObfuscator` (+ `Result`) | `final class` / `record` | Umbenennen und Debug-Angaben entfernen auf Klassendatei-Ebene. |
| `LiveDirectorOverlay` | `class` | In-Engine-Live-Regie-Overlay (`extends Screen`, `Z = 1000`, `D`-Toggle) zur interaktiven Anpassung aktiver Bühnen-Sprites (`xpos`, `ypos`, `zoom`, `alpha`, Attribute) inklusive atomarem Zurückschreiben in `.vjava`. |
| `DeveloperInspectors` | `class` | Einheitliche Entwickler-Inspektor-Suite (`extends Screen`, `Z = 1000`) für Live-Reload (`Shift+R`), Style-Inspektor (`Shift+I`), Koordinaten-Picker (`Shift+C`), Live-Java-Konsole (`Shift+O`) und Label-Warping. |
| `DeveloperInspectors.StyleInspectionResult` | `record` | Schnappschuss-Bericht eines inspizierten `UiNode` inklusive `formatReport()`. |
| `DeveloperInspectors.PickedCoordinate` | `record` | Erfasste Koordinate im logischen `1920x1080`- und normierten `[0..1]`-Raum samt ATL-Snippets. |
| `DeveloperInspectors.ConsoleExecutionResult` | `record` | Ergebnis einer Ad-hoc-Java-Ausführung in der Live-Java-Konsole (`success`, `code`, `output`, `errorMessage`). |
| `StudioWindowController` | `final class` | Dual-Window-Studio-Controller (`implements StudioBridge`) für Fenster A mit dediziertem `InputManager`, Projekt-Explorer, Template-Generator, Live-Linter, State-Variablen-Inspektor, Konsole, 2D/3D-RenderMode-Umschalter, Live-Reload und Standalone-Exporter; Welle K-7: Speichern-Dialog beim Beenden mit ungespeicherten Änderungen (`#5455`) und Skript-Import über den nativen Dateidialog mit Filter `*.vjava` (`#5454`); Kap. 22: `playFromLabel(String)` startet die Spielvorschau per `StudioBridge` an einem Label (`#5253`). |
| `StartupScreen` (+ `StartupFrame`) | `final class` / `record` | Startbildschirm im Apple-Stil (`implements StartupOverlay`, `#5621d`): unterbrechbare Federeinblendung mit Geschwindigkeitsübergabe, Materialisieren (Skalierung + Versatz + Unschärfe + Deckkraft), transluzente Karte, größenabhängige Laufweite/Zeilenhöhe, Ladebalken, Reduced Motion als 200-ms-Cross-Fade, Mindestdauer inklusive Ausblendung, Überspringen per Taste; `frame(h)` liefert den GL-freien Zustand. |
| `StartupConfigLoader` | `final class` | Liest den `startup:`-Block der `main.vjava` (Verzeichnis oder `.vpak`), liefert Standardwerte für Studio/Standalone und installiert den `StartupScreen` an der `EngineApplication` (`Main`, `StandaloneMain`). |
| `AssetChecksumVerifier` | `final class` | SHA-256-Manifest-Erzeugung (`AssetManifest`) und Integritätsprüfung (`VerificationReport`) für `assets/**`. |
| `DiagnosticBundleExporter` | `final class` | Atomarer JSON-Diagnosebundle-Export (`DiagnosticReport`: Engine-Version, Konfiguration, `EngineLogger`-Einträge, optionaler `LintReport`, Metriken). |
| `ScriptFlowGraphExporter` | `final class` | Generiert gerichtete Label-/Transition-Graphen (`FlowGraph`) aus `ProjectAst` und exportiert Mermaid (`flowchart TD`) sowie Graphviz DOT. |
| `ScriptWordCountAnalyzer` | `final class` | Berechnet Wort-, Zeichen-, Dialogzeilen-Statistiken pro Sprecher und geschätzte Lesezeit unter Stripping von Rich-Text-Tags (`ScriptStatsReport`). |
| `ScriptMetricsReport` | `record` | Wörter je Charakter, zyklomatische Komplexität, Label-Größe, Verzweigungsgrad; `analyze`, `toHtml` (#5370). |
| `VoiceScriptExporter` | `final class` | Druckbares Sprecher-Drehbuch (HTML) mit Kontext und stabilen Zeilen-IDs; `collect`, `toHtml` (#5371). |
| `RenPyImporter` | `final class` | `convertProject(gameDir, target)`: `.rpy` samt Bildern/Audio in ein vJava-Projekt, Python als Java-Block mit Hinweis (#5372). |
| `NarrativeScriptImporter` | `final class` | `importScript(fileName, source)` für `.ink`, `.ink.json`, `.yarn` (#5373). |
| `InkSourceTranslator` | `final class` (intern) | Ink-Quelltext-Teilmenge nach vJava; Nichtunterstütztes wird gemeldet. |
| `TwineImporter` | `final class` | Twee 3 und Twine-2-HTML, Passagen als Labels, Links als `jump` (#5374). |
| `FountainImporter` | `final class` | Szenenüberschriften als Labels, Dialoge als Sprecherzeilen (#5375). |
| `ImportSupport` | `final class` (intern) | Bezeichner, Stringliterale und Projektausgabe der Importer. |
| `SayStatements` | `final class` (intern) | Vollständige AST-Traversierung in Quellreihenfolge. |
| `StoryReachabilityAnalyzer` (+ `Diagnostic`) | `final class` / `record` | P1-Welle 53 B (`#4228`): NAR001 (je unerreichbarem Teilgraph eine Diagnose), NAR002 (Sackgasse ohne Ending), NAR003 (Falle: Zyklus ohne Ausgang und Ending); Breitensuche + iteratives Tarjan. Ending = `SceneNode` mit Label-Präfix `ending`. |
| `StoryGuardSatisfiability` | `final class` | P1-Welle 53 B (`#4229`): dreiwertige Auswertung von `ConditionGuard` über alle booleschen Belegungen (≤ 16 Variablen); NAR004_UNSAT_GUARD je erreichbarer unerfüllbarer Kante. Unbekanntes gilt als erfüllbar. |
| `StoryRouteWordCounter` (+ `EndingStats`, `Report`) | `final class` / `record` | P1-Welle 53 B (`#4236`): alle einfachen Routen Start→Ending (≤ 100 000), Min/Max/ganzzahliger Median der Wortsummen, `toJson` (Gson). |
| `KgyTraceCoverageAnalyzer` (+ `Report`) | `final class` / `record` | P1-Welle 53 B (`#4237`): `.kgytrace`-Auswertung (`N <id>`, `E <id>`, Limits 4 MiB/1 000 000 Zeilen, unbekannte IDs abgelehnt), Knoten-/Kanten-/Choice-Abdeckung und ungetestete `CHOICE`-Kanten-IDs. |
| `ModularSocketSnapper` (+ `Point`, `Prefab`, `Socket`) | `final class` / `record` | P1-Welle 53 B (`#3848`): Socket-Snap mit exakten Vierteldrehungen um Y, `socketDeviation` (unabhängig gemessen), Grid-, Winkel- (15/45/90°), Vertex- und Surface-Ray-Snap. Nicht in der Studio-UI verdrahtet. |
| `AudioMixdownRegression` (+ `Result`) | `final class` / `record` | P1-Welle 53 A (`#3246`): FFT-Betragsspektrum-Vergleich (Hann 2048/1024) eines gerenderten Mixdowns gegen eine Referenz in dB plus Peak-/Clipping-Prüfung (`0.99f`); `passed()` = unter `-60 dB`. |
| `OpenAlLoopbackMixdown` (+ `Voice`) | `final class` / `record` | P1-Welle 53 A (`#3246`): rendert Mono-Stimmen über echtes OpenAL (`ALC_SOFT_loopback`, HRTF/Limiter aus) in einen Stereo-Float-Puffer; `isSupported`, `render`. |
| `TerrainSculptor` (+ `Mode`, `Falloff`, `Brush`, `StrokeResult`) | `final class` / `enum` / `record` | P1-Welle 53 A (`#3845`): 16-Bit-Heightmap-Pinsel (Raise, Lower, Smooth, Flatten, Ramp, Noise) mit Radius, Stärke, Falloff; ein `stroke` aktualisiert Heightmap, Normalmap und angeschlossenen `TerrainColliderGenerator`. |
| `PrefabStampTool` (+ `Surface`, `Hit`, `Part`, `Prefab`, `Settings`, `Placement`, `PlacedPart`) | `final class` / `interface` / `record` | P1-Welle 53 A (`#3846`): stempelt Prefabs auf Terrain oder Meshes mit Normalen-Ausrichtung, Zufallsdrehung und Maßstab-Jitter; Wurzelpunkte liegen bündig auf der Oberfläche. |
| `RoadSplineEditor` | `final class` | P1-Welle 53 A (`#3847`): Catmull-Rom-/Hermite-Spline-Editor für Straßen (Punkte setzen, verschieben, entfernen, Tangenten, `length`). |
| `SplineRoadTool` (+ `Config`, `Mesh`, `Report`, `Road`) | `final class` / `record` | P1-Welle 53 A (`#3847`): ebnet das Terrain unter einer Spline-Straße mit Böschung, malt Straße und Spurrillen in die Splatmap und extrudiert ein UV-korrektes Straßen-Mesh. |
| `DependencyCveAudit` (+ `Affected`, `Vulnerability`, `Suppression`, `Finding`, `Result`) | `final class` / `record` | P1-Welle 53 A (`#3250`): prüft Komponenten (inkl. LWJGL-Natives) gegen einen Offline-CVE-Spiegel, Exit 2 bei ungedeckter CVE ab CVSS 7.0; Suppressions brauchen Begründung. |
| `GiBakeJob` (+ `State`, `AtlasState`, `AtlasSpec`) | `final class` / `enum` / `record` | P1-Welle 54 B (`#4642`): GI-Lightmap-Bake als Hintergrundjob (Start, Pause, Abbruch, Fortsetzen); je Atlas KTX2 `R16G16B16A16_SFLOAT` über `.part` und atomares Verschieben, Manifest mit Eingabe-Fingerabdruck und SHA-256. |
| `GiBakeJobPanel` | `final class` | P1-Welle 54 B (`#4642`): Studio-Panel mit Starten/Pausieren/Abbrechen und `Bar` je Atlas; noch nicht in den `StudioWindowController` eingehängt. |
| `LightmapUvGenerator` (+ `Config`, `Mesh`, `Chart`, `Result`) | `final class` / `record` | P1-Welle 54 B (`#4644`): zweites UV-Set: Chart-Segmentierung nach Normalenwinkel, flächentreue Skalierung (gleiche Texeldichte), Packen per Texel-Maske mit 4 Drehungen und Gutter, Bestes aus mehreren Winkeln. |
| `AttachmentFormat` | `enum` | P1-Welle 54 B (`#4645`): Attachment-Pixelformate (RGBA8, sRGB, BGRA8, R8, RG8, RGBA16F, R16F, RGBA32F, R32F, DEPTH32F) mit Dekodierung nach linearem RGBA. |
| `FrameCapture` (+ `CommandKind`, `AttachmentDesc`, `Snapshot`, `Command`, `Pass`, `DecodedImage`) | `final class` / `enum` / `record` | P1-Welle 54 B (`#4645`): aufgezeichneter Frame (Pässe, Draws, Dispatches, Snapshots) und `decode(Snapshot)`. |
| `FrameCaptureRecorder` (+ `AttachmentReader`) | `final class` / `interface` | P1-Welle 54 B (`#4645`): Recorder (`beginFrame`, `beginPass`, `recordDraw`, `recordDispatch`, `endPass`, `endFrame`), Snapshots am Pass-Ende und optional je n-tem Befehl. |
| `FrameCaptureInspector` | `final class` | P1-Welle 54 B (`#4645`): Viewer als `UiNode` (virtualisierte Liste, Klick auf Eintrag und Attachment, `probe`); Texturanzeige nicht verdrahtet. |
| `CapturingRenderDevice` | `final class` | P1-Welle 54 B (`#4645`): `RenderDevice`-Dekorierer, der `submit`-Aufrufe als Pässe aufzeichnet. |
| `GlFramebufferReader` | `final class` | P1-Welle 54 B (`#4645`): liest FBO-Attachments per `glReadPixels` in ihrem Format (Zeile 0 oben). |
| `ShaderHotReloader` (+ `Program`, `SourceStage`, `PipelineFactory`, `Problem`, `ShaderCompileException`) | `final class` | P1-Welle 54 B (`#4650`): beobachtet `.vert/.frag/.comp/.glsl/.kagshader` per Polling, kompiliert im Hintergrund, tauscht nach `frameRetired` aus, Fehler im Problems-Panel mit alter Pipeline. |
| `GlShaderPipelineFactory` | `final class` | P1-Welle 54 B (`#4650`): OpenGL-Fabrik, kompiliert in einem geteilten Hintergrund-Kontext. |
| `VulkanBackendPipelineFactory` | `final class` | P1-Welle 54 B (`#4650`): Vulkan-Fabrik über `ShaderTranspiler` und den `PipelineBackend`-SPI (kein echtes Vulkan). |
| `MeshletBuilder` (+ `BoundingSphere`, `BoundingCone`, `Meshlet`, `MeshletData`) | `final class` | Kapitel 19 (`#4653`): gieriger Meshlet-Builder mit Hüllkugel, Normalenkegel (> 90 % Dreiecksauslastung) und binärem `.kagmesh`-Format. |
| `ShaderSubgraph` (+ `PortSpec`, `MaterialEntry`, `Library`) | `final class` | Kapitel 19 (`#4672`): wiederverwendbare `.kagsubgraph`-Funktionsknoten und Material-Bibliothek mit automatischer Re-Expansion aller referenzierenden Materialien bei Subgraph-Änderung. |
| `ShaderGraphClipboard` (+ `Command`) | `final class` | Kapitel 19 (`#4675`): kommandobasiertes Undo/Redo über `ShaderGraphDocument` (inkl. `disconnect`/`removeNode`) und projektübergreifendes JSON-Copy-Paste von Knotenselektionen samt interner Verbindungen. |
| `MaterialBackendLinter` (+ `TargetBackend`, `Severity`, `VulkanOnlyRule`, `Finding`, `LintReport`) | `final class` | Kapitel 19 (`#4679`): prüft `ShaderGraphDocument` auf 12 Vulkan-only-Knoten beim Backend-Wechsel (GL/GLES/WebGL), schlägt Ersatzknoten vor und bietet automatische Fallback-Ersetzung (`applyFallbacks`). |
| `IncrementalBakeTracker` (+ `ChartSpec`, `LightSpec`, `RebakePlan`) | `final class` | Kapitel 19 (`#4687`): hasht Geometrie, Materialien und einflussreiche Lichter je Lightmap-Chart (SHA-256) für inkrementelles GI-Rebaking nur betroffener Charts samt JSON-Cache. |
| `TexelDensityOverlay` (+ `DensityStatus`, `MeshEntry`, `MeshReport`, `OverlayReport`) | `final class` | Kapitel 19 (`#4691`): berechnet Lightmap-Texeldichte (Texel/Meter), erkennt > 2x-Ausreißer und erzeugt farbkodierte RGBA8-Schachbrett-Overlays. |
| `PlatformCapabilityMatrix` (+ `RenderFeature`, `SupportLevel`, `DeviceProfile`) | `final class` | Kapitel 19 (`#4752`): generiert die 30-Render-Feature-Matrix aus Geräteprofil-JSONs (`ACTIVE`/`EMULATED`/`DISABLED`) mit Markdown- und CSV-Export. |
| `SyncHazardTimeline` (+ `DiagnosticKind`, `Diagnostic`, `TimelineEntry`) | `final class` | Kapitel 19 (`#4757`): Zeitleisten-Analyse von `BarrierPlanner`-Plänen mit Stage-Masks und Erkennung doppelter/wirkungsloser sowie zu breiter (`STAGE_ALL_COMMANDS`) Barrieren. |
| `ShaderGraphDiffView` (+ `ChangeKind`, `NodeDiff`, `LinkDiff`) | `final class` | Kapitel 19 (`#4770`): struktureller Diff zweier `ShaderGraphDocument`-Revisionen mit farbkodierten Knoten- und Kantenmarkierungen sowie Feldänderungsliste. |
| `ShaderIncludeGraph` (+ `IncludeCycleException`, `ShaderRecompiler`, `RecompileResult`) | `final class` | Kapitel 19 (`#4782`): analysiert direkte und transitive GLSL-`#include`-Beziehungen (ohne Kommentare, mit Zyklenerkennung) und rekompiliert bei Änderungen nur betroffene Einstiegs-Shader. |
| `AnimGraphDocument` (+ `Kind`, `Op`, `BlendEntry`, `State`, `Condition`, `Transition`, `Node`, `MachineState`, `Compiled`) | `final class` / `enum` / `record` | P1-Welle 54 B (`#4838`, `#4839`): `.kaganim`-Dokument (Clips, Blend-Spaces, IK, Zustandsautomaten), Prüfung, Übersetzung nach `AnimGraph` mit Treibern und Gewichtsberechnung. |
| `AnimGraphLiveHost` (+ `DebugFrame`) | `final class` / `record` | P1-Welle 54 B (`#4838`): laufender Graph mit Austausch ohne Neustart (`reload`), Eingaben je Charakter, Treiber vor jedem Tick. |
| `AnimGraphEditor` | `final class` | P1-Welle 54 B (`#4838`): Knoteneditor als `UiNode` (Auswahl, Verschieben, Bedingungen, `save()` prüft, schreibt und lädt nach). |
| `AnimGraphDebugView` | `final class` | P1-Welle 54 B (`#4839`): Live-Debugger mit Gewichtsbalken je Clip, aktivem Zustand und Übergangsfortschritt. |
| `UnusedAssetDetector` | `final class` | Vergleicht `ProjectAst.discoveredAssets()` gegen Skript-, Charakter-, `LayeredImage`- und `Screen`-Referenzen (`AssetUsageReport`). |
| `TranslationCoverageAuditor` | `final class` | Prüft Dialogzeilen gegen `TranslateBlock`-Übersetzungen pro Sprache (`CoverageReport`, `LanguageCoverage`). |
| `TranslationExportService` | `final class` | Exportiert Projektdialoge als PO, CSV und XLIFF (`ExportFormat`) und importiert validiertes CSV zurück in `.vjava`-Übersetzungsblöcke. |
| `ProjectSearchService` | `final class` | Deterministische Volltext- und Regex-Suche über `**/*.vjava` (`SearchMatch`). |
| `VJavaScriptFormatter` | `final class` | Formatiert `.vjava`-Skripte (4-Space-Einrückung, Leerzeilen, Trailing-Whitespace) unter Erhalt von `@->{ ... }<<`-Java-Blöcken. |
| `VJavaFormatter` | `final class` | Deterministischer `.vjava`-Formatter (`#5239`): Breite, Einrückung, Klammerstil, Dialogumbruch; idempotent, Kommentare und Java-Blöcke bleiben erhalten; Zeilenumbruch greedy, kein Wadler-Printer auf dem CST. |
| `FormatterConfig` | `record` | Einstellungen aus `.vjavafmt.toml` (TOML-Teilmenge, `#5240`); `resolve(file, root)` vererbt nach Verzeichnissen, nächste Datei gewinnt je Schlüssel. |
| `FormatterCli` | `final class` | Kommandozeile `vjfmt` mit `--check`, `--diff`, `--stdin`, `--root`; parallele Verarbeitung, sortierte Ausgabe, Exit-Codes 0/1/2 (`#5241`). |
| `StableDiffFormatting` | `final class` | Diff-freundlicher Modus (`#5401`): einzeilige Listen `[a, b]` werden zu einer Zeile je Element mit nachgestelltem Komma; Indexzugriffe, Kommentare und Java-Blöcke bleiben unverändert. |
| `LineIdAssigner` | `final class` | Stabile Zeilen-IDs für Dialogzeilen (`#5398`): `# @id <ID>` als Kommentarzeile darüber; `assign(source)`, `idToContent(source)`; überlebt Formatierung und Blockverschieben. |
| `LanguageChangelog` | `final class` | Sprach-Changelog (`#5396`): `Snapshot(version, keywords, apiSymbols)` und `markdown(from, to)` mit Hinzugefügt/Entfernt je Schlüsselwörter und API. |
| `PluginIssueReporter` | `final class` | Fehlerbericht-Vorlage für das Plugin (`#5397`): `Input` mit Versionen, Server-Status und Logs; Quelltext nur mit `sourceConsent`, Benutzerpfade als `~`. Öffnet keinen Browser. |
| `EditorSupportMatrix` | `final class` | Plugin-Kompatibilitätsmatrix (`#5395`): liest JUnit-XML aus `support[<Editor>\|<Version>\|<Feature>]`-Testfällen und erzeugt Markdown-Tabellen. |
| `PortingAssistant` | `final class` | Schrittmodell des Portierungsassistenten (`#5569`): Zielwahl, Profil, Linterbefunde, Testbuild in fester Reihenfolge; ohne Studio-Oberfläche und Web-Build. |
| `VJavaCompilerApi` | `final class` | Stabile Fassade für Drittwerkzeuge: `format`, `parse`, `syntaxErrors`; `API_VERSION` 1.0.0 (SemVer), geprüft gegen eine Signatur-Basislinie (`#5345`). |
| `VJavaPreCommitHooks` | `final class` | Git-`pre-commit`-Hook für gestagte `.vjava`-Dateien: blockiert Syntaxfehler, korrigiert unformatierte Dateien und blockiert den Commit bis zum erneuten Stagen (`#5348`). |
| `VJavaGithubAnnotations` | `final class` | Formatiert `VJavaDiagnostic` als GitHub-Workflow-Befehl `::error|warning|notice file=…,line=…` für Inline-Annotationen in Pull-Requests (`#5349`, Teil). |
| `AnimNotifyTrack` | `final class` | Notify-Spur eines zyklischen Clips; `firedBetween(von, bis]` zählt jede Position genau einmal pro Umlauf (`#4841`). |
| `AnimNotifyBlender` | `final class` | Notify-Auswertung über überblendete Clips mit gemeinsamer Phase; nur der dominante Clip feuert, Kontakte genau einmal (`#4841`). |
| `ClipPreviewViewport` | `final class` | Vorschau-Zustand für Clips: bitgenaues Scrubbing über `ClipAsset.readFrame`, Zeit-Einrasten auf Frames, Abspielen ohne Drift, Bone-Kurven (`#4840`). Ohne Root-Motion-Spur und Widget. |
| `ParticleEditorPanel` | `final class` | Modul-Stack-Modell des Partikel-Editors: hinzufügen, umordnen (Stufenreihenfolge geprüft), parametrieren; Live-Wirkung über `VfxWorld` ohne Neustart (`#4844`). Ohne grafische Studio-Einbindung. |
| `StateSnapshotDiffService` | `final class` | Berechnet strukturierte Deltas (`StateDiff`: `added`, `removed`, `modified`) zwischen State-Maps oder `SaveSlotData`. |
| `AssetMetadataInspector` | `final class` | Liest PNG-`IHDR`-Dimensionen und WAV-`RIFF`-Metadaten (Samplerate, Kanäle, Dauer) ohne `java.awt`. |
| `LabelBookmarkManager` | `final class` | Verwaltet kategorisierte Label-Lesezeichen mit atomarer Gson-JSON-Persistenz (`LabelBookmark`). |
| `VJavaLinterAutoFixer` | `final class` | Idempotente, sichere Auto-Fixes für `UNDEFINED_SPEAKER` und fehlende `jump`/`call`-Ziel-Labels (`AutoFixResult`). |
| `AutomatedPlaythroughRunner` | `final class` | Headless-Playthrough-Bot für `ScriptRuntime` mit `ChoiceStrategy` (`FIRST_CHOICE`, `LAST_CHOICE`, `ROUND_ROBIN`) und Label-Coverage (`PlaythroughReport`). |
| `StudioUiStylePanel` | `final class` | Inspector-Abschnitt „Live UI Style“: Regler und Zahlenfeld patchen Knoten oder Theme-Token im laufenden Spiel (`#1937`). |
| `StudioCommandPalette` | `final class` | Durchsuchbare Studio-Befehlspalette (`PaletteCommand`) mit Shortcut-Metadaten und begrenzter Historie. |
| `ExportPreFlightChecker` | `final class` | Release-Vorabprüfung (`PreFlightReport`) über `ProjectDescriptor`, `VJavaLinter`, `assets/`, `tl/` und KI-Platzhalter (`PlaceholderAudit`, `#6046`/`#6047`: Stimmen FAIL, Bilder WARN) als Markdown-Checkliste. |
| `VpakManifestInspector` | `final class` | Prüft alle Einträge eines `.vpak`-Archivs inklusive CRC32-Verifikation, Kompressionsrate und Extension-Statistik (`VpakInspectionReport`). |
| `StudioWorkspaceState` | `final class` | Persistiert Studio-Workspace-Einstellungen (letztes Projekt, Recent-Projects, Panel-Auswahl) atomar als JSON. |
| `PerformanceBenchmarkRunner` | `final class` | Reproduzierbare Micro-Benchmark-Suite für Lexer, Parser, Motion-Controller, SceneGraph-Traversal und Rich-Text-Layout inkl. `docs/BENCHMARKS.md`-Export (`BenchmarkMetric`, `BenchmarkSuiteReport`). |
| `VJavaSyntaxHighlighter` | `final class` | Schneller Single-Pass-Lexikal-Tokenizer (`TokenType`, `TokenRun`) für `.vjava`-Code mit `< 2 ms` pro 1.000 Zeilen und Java-Block-Schutz (`"}<<"`). |
| `VJavaAutocompleteEngine` | `final class` | Kontextabhängige Code-Vervollständigung (`Suggestion`) für DSL-Keywords, Charaktere, Labels, Transforms und Projekt-Assets. |
| `ProjectRefactorService` | `final class` | Projekt-Refactoring (`renameLabel`, `renameAssetTag`, `duplicateProject`, `archiveProjectZip`, `createNewScript`, `bumpProjectVersion`, `importExternalAsset`, `formatAllScripts`). |
| `StudioAuthoringToolkit` | `final class` | Studio-Authoring-Helfer (`ScreenAspectPreset`, `TimelineCue`, `ProjectDescriptorFormModel`, `VoiceMatchProposal`, `LipSyncCalibration`, `ScreenshotDiffResult`, `AudioPeakDiagnostic`, `LayeredImage`/WCAG-Checks). |
| `StudioReportAndQaService` | `final class` | Übersetzungs-Matrix (`TranslationMatrixRow`), `ScriptProfiler`-Hotspots, `SaveSlotInspectionEntry` + Fixture-Export, 1:1 Java-Block-Diagnosen, HTML-Dashboard, Ending-Coverage & Release-Readiness. |
| `StudioWorkspaceAutoRecovery` | `final class` | Crash-sichere 30s-Auto-Recovery für ungesicherte Editor-Puffer unter `.studio_autosave`. |
| `UserTemplateRepository` | `final class` | Verwaltet benutzerdefinierte Projektvorlagen und `TemplatePreviewCard`-Vorschaukarten für den Projekt-Hub. |
| `StudioCliRunner` | `final class` | Headless CI/CD CLI-Runner für `lint`, `preflight`, `flow-graph`, `standalone-build`, `release-check` und `html-report` mit Exit-Codes. |
| `Studio3DInspectorService` | `final class` | Studio-exklusiver 3D-Autoring-Inspektor für Live-`Camera3D`-Parameter, X/Y/Z-Achsen-Gizmo-Drag mit Snap & `.vjava`-Snippet, Laufzeit-`Material3D`-JSON-Export und Studio-only-Nav-Pfad-Visualisierung. |
| `LocalizationToolingServices` | `final class` | Pseudo-Lokalisierungs-Generator, kapitelweise Übersetzer-Worklists, fehlende Quellwort-Statistik (Dialog vs. UI), 130%-Längen-Ampel, `## LQA Note:`-Extraktion, statischer Tag-/Escape-Validator, zweisprachige Suche und DE/EN-Komplettheitsaudit. |
| `GameVfsAndModServices` | `final class` | Zentrales `GameVfs` (`Mods > DLC-.vpak > Base > Classpath`) mit Traversal-Schutz, `ModManager` (Konflikte, Zyklen, Quarantäne, Starter-Mod), `PluginHotReloader` (`URLClassLoader.close`) und Multi-Modul-Resolver. |
| `PackagingAndDistributionServices` | `final class` | `.vpak`-Store-/Parallel-/Dedup-/Delta-/Ed25519-/Bomb-Utilities, `PlatformTarget`, Launcher-Generator (`-XstartOnFirstThread`, Java-21-Guard), Notice/HTML/Store-Manifeste sowie `build.gradle`-Versions-/Natives-Audit. |
| `TemplateEcosystemServices` | `final class` | Community-Template-Validator (`validateTemplate`), HTML-Showcase-Report-Exporter, Offline-Studio-Changelog, sichere OS-Explorer-Kommandos, Fallback-Auflösung und prozedurales WAV-Sound-Kit. |
| `TemplateManifest` | `record` | Template-Manifest v2 (`template.vjava.json`): Schema, ID, `engineMinVersion`, Genre, DSL-Module, Input-Maps, `AssetBudget`, `BotProfile`; `toJson`, `writeTo`, `actionsWithPrefix` (#3022). |
| `TemplateManifestValidator` | `final class` | Schema-Validator mit Diagnosecodes `TMPL_SCHEMA_001`–`007` (`Diagnostic`, `Result`, `knownModules`) (#3022). |
| `OfficialTemplateCatalog` | `final class` | Manifeste aller offiziellen `TemplateType`-Vorlagen und `materialize(type, dir)` (Vorlage + Manifest) (#3022). |
| `TemplateBotRunner` | `final class` | Deterministischer Headless-Bot (Bewegung, Kampf, Karten, Dialog, Genre-Befehle) mit fortlaufender SHA-256-Zustandsprüfsumme (`BotRun`, `BotAction`) (#3023). |
| `TemplateValidationGate` | `final class` | Sechsstufiges Vorlagen-Gate (`Stage`: Manifest, Lint, Asset-Budget, Playthrough, `.vpak`-Roundtrip, Save/Load); CLI/Gradle `validateAllTemplates`, Exit-Code 2 mit Prüfstufe (#3027). |
| `SnippetPack` (+ `Snippet`) | `final class` | Editor-unabhängige Snippets: `toVsCodeJson` (VSCode und Neovim/LuaSnip), `toIntelliJXml` mit Kontext `VJAVA` (K-26, #5376). |
| `VJavaColorThemes` (+ `Theme`) | `final class` | Schemata „Dark Slate“ und „Light“ für alle `TokenType`; `contrastRatio`, `wcagFailures` (WCAG AA 4,5:1), `toVsCodeTokenColors` (K-26, #5377). |
| `ExtensionWalkthrough` (+ `Step`) | `final class` | Rundgang Projekt anlegen, ausführen, prüfen, debuggen; `unresolvedCommands` prüft Befehle gegen `build.gradle` (K-26, #5378). |
| `ProjectTemplateWizard` (+ `Preset`) | `final class` | Assistent: Kinetic-Novel (Starter), Hybrid-Spiel (3D-Erkundung) über `OfficialTemplateCatalog`; `UNAVAILABLE` nennt Dating-Sim (K-26, #5379). |
| `FileIconTheme` (+ `Icon`) | `final class` | Icons für `.vjava`, `.kagshader`, `.kagvfx`, `.kagrec`, `.vpak`, `.ksav`; `svg`, `toVsCodeIconTheme`, `write` (K-26, #5380). |
| `AstExplorerView` (+ `Pane`, `Node`) | `final class` | CST-Knoten und Tokens, AST-Labels und KIR-Funktionen mit Quelltextbereich; `highlightedText` liefert den markierten Quelltext. Ohne Fensterdarstellung; KIR nur für Kernsyntax (K-26, #5388). |
| `StudioTutorialOverlay` | `final class` | Onboarding-Coach-Overlay (`UiNode`): Markierungen über Editor/Szene-Canvas/Inspector, Fortschritt nur durch das erwartete `StudioEvent`, atomar persistierter Abschlussstatus (#3045). |
| `TutorialExerciseChecker` | `final class` | Prüft Einsteiger-`.vjava` per Parser und AST-Prädikaten (menu mit ≥ 2 Optionen, jump auf vorhandenes Label), unabhängig von Formatierung und Namen (#3046). |
| `TemplateFrameRenderer` | `final class` | Deterministischer CPU-Renderer (640×360) für Startscreen und erste Gameplay-Szene der Vorlagen; Basis der SSIM-Goldens (#3050). |
| `TemplateProjectMigrator` | `final class` | `migrateTemplateProject`: v1-Manifest und -Skripte → v2/aktuelle Syntax per Regeln, mit Backup `<projekt>.backup-v1` (#3051). |
| `RpgBalancePreview` | `final class` | Studio-Inspector-Panel und Rechner für RPG-Loot-Tabellen (Gold/XP/Drops pro Dungeon-Ebene), 0-Schaden-Treffer-Unwuchten und unbesiegbare HP-/Schadenskurven (`#3054`); im `StudioWindowController` eingebunden (`rpgBalancePreview()`). |
| `DetectiveCaseVerifier` | `final class` | Statischer Lösbarkeits-Prüfer für `DETECTIVE_BOARD`-Projekte (`#3060`): prüft Sackgassen (`CASE_DEADEND_001`), fehlende Endings (`CASE_DEADEND_002`), fehlende Tatmotive (`CASE_DEADEND_003`) und unerreichbare Pflichtindizien (`CASE_DEADEND_004`). |
| `PerformanceBudgetGate` | `final class` | JMH-JSON-Profil lesen, Varianz < 3 % prüfen und gegen `perf/baseline.json` vergleichen (> 5 % = Fehler, Exit-Code 2) (#3231, #3232). |
| `ShowcaseBenchmarkSuite` | `final class` | Benchmark-Harness über Showcase-Szenen (`ShowcaseScene`, `GpuProbe`, `SimulatedGpuProbe`, `FrameStats`), JSON-Report `kagayaki.benchmark/v1` mit Schema-Validierung; CLI `--benchmark-suite` (#3026). P1-Welle 57 (`#3048`): `GpuProbe.passNanos/passSamples/resetPasses` + Report-Feld `gpuPassMs` (Pass-Dauern getrennt je Pass, z. B. `light_culling`/`shadow_map`), `SimulatedGpuProbe(String source)`. |
| `QualityAssuranceAndReleaseServices` | `final class` | `RoadmapProgressReporter`, `RepositoryLinkChecker`, `ProjectVersionCompatibilityBadge`, `LiveSpriteInspectorModel`, `ArenaScenarioCollisionWarper`, `StudioNewProjectAutoLayoutState`, `ScreenshotFormatExporter`, `ChangelogReleaseValidator` und `PlaytestSuiteAggregator`. |
| `DialogScriptGitDiffService` | `final class` | Dialog- und Choice-Diff gegen Git `HEAD` inklusive Seitennavigation für Story-Reviews unter Ausblendung unveränderter Labels (`#0128`). |
| `StudioUndockedWindowManager` | `final class` | Multi-Monitor-Abdocken einzelner Studio-Panels (`FLOW_GRAPH`, `LIVE_VARIABLES`, `SCRIPT_LINTER`, `CONSOLE`) mit strikter OpenGL-Kontext-Isolation (`#0163`). |
| `DialogPacingLinter` | `final class` | Optionaler Autoren-Stimmungs- & Pacing-Linter mit `Severity.INFO`-Hinweis ab 15 Sätzen ohne Interaktion oder Szenenwechsel (`#0169`). |
| `DialogDraftPanel` | `final class` | Diff-Panel des Dialog-Entwurfsassistenten aus `ui`-Widgets; noch nicht ins Studio-Fenster eingehängt (`#6036`). |
| `VisualNodeGraphEditor` | `final class` | Visueller No-Code-Node-Graph-Editor mit Drag-&-Drop-Layout und verlustfreiem `.vjava`-Round-Trip unter Erhalt manueller Java-Blöcke (`#1019`). |
| `VpakVfsSource` | `final class` | Schreibgeschützte `VfsSource` auf einem `.vpak`-Archiv (`VpakArchiver.VpakArchive`, CRC32-verifiziert) (`#5424`). |
| `TargetTriple` | `record` | Cross-Build-Ziel `<os>-<arch>` (`macos-aarch64`, `linux-x86_64`, `windows-x86_64`, `web-wasm32`, `android-arm64`) mit abgeleiteten Natives, Render-Backend, Shader-Dialekt und Modulen (`#5426`). |
| `TargetTriple.Os` / `TargetTriple.Arch` | `enum` | Betriebssystem (`MACOS`, `LINUX`, `WINDOWS`, `WEB`, `ANDROID`) bzw. Architektur (`AARCH64`, `X86_64`, `WASM32`, `ARM64`). |
| `BuildModule` | `enum` | Distributionsbaustein mit unterstützten Betriebssystemen (z. B. `LWJGL_GLFW` nur Desktop, `RENDER_WEBGL2` nur Web) (`#5426`). |
| `TargetBuildPlanner` | `final class` | Leitet den Build-Plan eines Ziels ab und schreibt `build/targets/<triple>/build-plan.properties`; Einstieg des Gradle-Tasks `buildTarget -Ptarget=<triple>` (`#5426`). |
| `TargetBuildPlanner.Plan` | `record` | Build-Plan (`target`, `modules`, `natives`, `renderBackend`, `shaderDialect`, `toProperties()`). |
| `KagayakiIr` | `final class` | KIR — dokumentierte, typisierte Kompilier-Zwischendarstellung zwischen AST und Bytecode (SSA, Basisblöcke, explizite Kanten, Quellanker); `lower` (aus `VJavaSsaIr` über `VJavaBytecodeEmitter.emit`), `print`, `parse` (verlustfreier Round-Trip), `verify`; Textformat-Spezifikation (EBNF) im Klassen-Javadoc, `FORMAT_VERSION` (`#5227`). |
| `KagayakiIr.Module` / `KagayakiIr.Function` / `KagayakiIr.Block` / `KagayakiIr.Param` | `record` | Modul (Name, Quelldatei, Funktionen), Funktion (Parameter, Rückgabetyp, Anker, Blöcke in RPO), Block (Vorgänger, Instruktionen, Terminator), Parameter. |
| `KagayakiIr.Instruction` / `KagayakiIr.PhiInput` / `KagayakiIr.Anchor` | `record` | Instruktion `%n: type = opcode …` mit Anker; Phi-Eingang (Vorgängerblock, Wert); Quellanker (Datei, Zeile, Spalte). |
| `KagayakiIr.Operand` / `KagayakiIr.ValueRef` / `KagayakiIr.IntConst` / `KagayakiIr.FloatConst` / `KagayakiIr.BoolConst` | `sealed interface` / `record` | Operanden: Wertreferenz oder Inline-Konstante. |
| `KagayakiIr.Terminator` / `KagayakiIr.Jump` / `KagayakiIr.Branch` / `KagayakiIr.Return` | `sealed interface` / `record` | Terminatoren mit expliziten Kanten (`successors()`). |
| `KagayakiIr.Type` / `KagayakiIr.Opcode` | `enum` | Werttypen `int`/`float`/`bool`/`void`; Opcodes (`add` … `cmp.ge`, `neg`, `not`, `call`, `builtin`, `phi`). |
| `KagayakiIr.KirParseException` | `final class` | Syntaxfehler im KIR-Text mit Zeilennummer. |
| `IrLowering` | `final class` | P1-Welle 55 (`#5249`): AST-zu-KIR-Lowering nach Braun et al. (Phis erst beim Lesen, triviale Phis entfernt, RPO, dichte Neunummerierung): `lowerSource`, `lower` (Kernsprache: `if`/`while`/Kurzschluss/`if`-Ausdruck, `match` über Literal-/Bindungs-/Wildcard-Muster mit Guards, `async`/`await frame()`/`sleep`/Aufruf), `lowerScript` (VN-Skript → eine Funktion `main`: Labels = Blöcke, `jump`, `$`/`default`, `if`, `while`, `menu`, `say` als Host-Builtins). |
| `IrLowering.LoweredScript` / `IrLowering.UnsupportedConstructException` | `record` / `final class` | Skript-Ergebnis (KIR-Modul + Texttabelle für `say`/`menu`-Operanden); nicht senkbares Konstrukt (ADT-/Tupel-/Listenmuster, `call`, Menü-Timeout, Strings). |
| `IrVerifier` | `final class` | P1-Welle 55 (`#5250`): prüft Typkonsistenz, Dominanz (Cooper/Harvey/Kennedy), Terminatoren, Phi-Struktur, Definitionen und Positionsanker; `verify`, `verifyOrThrow`; jeder Verstoß ist ein `Diagnostic` mit Funktion, Block-ID und Wertnummer. |
| `IrVerifier.Diagnostic` / `IrVerifier.Code` / `IrVerifier.Options` / `IrVerifier.IrVerificationException` | `record` / `enum` / `record` / `final class` | Verstoß (`code`, `function`, `block`, `value`, `message`), Regelgruppe (`STRUCTURE`, `DEFINITION`, `TYPE`, `DOMINANCE`, `TERMINATOR`, `ANCHOR`), Optionen (`requireAnchors`), Ausnahme mit allen Verstößen. |
| `IrInterpreter` | `final class` | P1-Welle 55 (`#5251`): Referenzinterpreter für KIR mit explizitem Aufrufstapel; `call`, `evaluate` (Konstanten-Auswertung), `spawn`/`update` (Coroutinen mit `CoroutineScheduler`-Semantik), `trace`, Schritt-/Tiefenlimit, `Host` für `say`/`menu`. |
| `IrInterpreter.Task` / `IrInterpreter.Host` / `IrInterpreter.IrExecutionException` | `class` / `interface` / `final class` | Coroutinen-Handle (`isDone`, `result`); Host-Callback für unbekannte Builtins; Laufzeitfehler (Division durch null, Limits). |
| `AotSafeScriptVm` | `final class` | AOT-sichere Skript-VM (`#5548`): Quelltext → KIR → Verifikation → Interpreter ohne Klassenerzeugung; `fromSource`, `call`, `module`. Wegen der Paketmatrix in `tools` statt `core`. |
| `VjbcScriptImage` | `final class` | Plattformneutrales `.vjbc`-Abbild (`#5549`): PortableBinary-Datensatz (Schema `vjbc`, Version 1, CRC-32) mit KIR-Textnutzlast; `compile`, `load` ohne Compiler. Wegen der Paketmatrix in `tools` statt `core`. |
| `IrPassManager` (+ `Analyses`, `Step`, `Result`) | `final class` | K-11 (`#5304`): registriert KIR-Passes, Pipeline per `configure` oder `[ir] passes` aus `kagayaki.toml`; Analyse-Cache je Funktion, Invalidierung nur bei Änderung, `computationCount`; `IrVerifier` nach jedem Pass. |
| `IrPass` / `IrAnalysis` | `interface` / `record` | Pass (`name`, `run`, `preservedAnalyses`; nummeriert nie neu) und benannte Analyse. |
| `IrStandardPasses` | `final class` | Passes `constfold`, `simplifycfg`, `dce`; Analysen `REACHABLE_BLOCKS`, `USE_COUNTS`. Trap-fähiges `div`/`rem` und `call`/`builtin` bleiben. |
| `IrExplorerView` (+ `Kind`, `DiffLine`) | `final class` | K-11 (`#5305`): KIR vor/nach gewähltem Pass als Zeilen-Diff; im Studio über Palette „KIR-Explorer (Passes)“ (`StudioWindowController.openIrExplorer`). |
| `ServerRuntimeBundler` (+ `ServerRuntime`) | `final class` | K-11 / Kap. 22 (`#5296`): `jlink`-Laufzeit für den Language-Server mit minimalen Modulen (`java.base`, `java.management`, ohne ungenutztes `jdk.compiler` → unter 50 MiB auch auf Linux); fremde Plattformen über deren `jmods`. |
| `ScenePreviewPanel` (+ `Preview`) | `final class` | K-11 (`#5293`, teilweise): Cursorzeile → Label → PNG über `TemplateFrameRenderer.renderLabel`; keine VS-Code-Webview. |
| `CffSubsetter` | `final class` (intern) | `#1997`: leert unbenutzte CharStrings und Unterprogramme einer `CFF `-Tabelle und passt die DICT-Offsets an. |
| `FontSubsetterService` | `final class` | P0-Welle 10 (`#2626`, `#1997`): deterministisches Font-Subsetting für Release-Builds (Codepoints aus `.vjava`/`tl/`/JSON/Java + `DEFAULT_UI_CHARSET`), kompakte Glyph-Neunummerierung inkl. Composite-Komponenten, Neuschreiben von `cmap`/`glyf`/`loca`/`hmtx`/`hhea`/`maxp`/`head`/`post`; bei TrueType werden Layout-Tabellen (`GSUB`/`GPOS`/`GDEF`/`kern`) verworfen, `.ttc` wird auf die erste Schrift reduziert; CFF (auch CID-keyed) behält Glyph-IDs, `GPOS`/`kern`, siehe `CffSubsetter`; CFF2 unverändert; `SubsetResult`, `SubsetFont`. |
| `Xliff21Bridge` | `final class` | P0-Welle 10 (`#2627`): bidirektionale XLIFF-2.1-Brücke für Dialoge/Menüoptionen mit Kontext-Notes, Segment-Status (`SegmentState`) und Inline-Tag-Schutz (`<pc>` für gepaarte, `<ph>` für eigenständige VN-Tags, Originaltext in `<originalData>`); Import mit `ph`/`pc`/`sc`/`ec`, `validateTags`, `toTranslateStringsBlock`; `Unit`, `Note`. |
| `WorldEditorScene` | `final class` | P0-Welle 15 (`#3827`): Bearbeitungsdokument des World-Editors (Tilemap `TileLayerStack`, Höhenkarte `TerrainHeightmap`, Entities) mit `contentHash`. |
| `WorldEditorScene.EditorEntity` | `record` | Platzierte Entity (ID, Name, Position, Yaw). |
| `WorldEditDelta` | `sealed interface` | Umkehrbare Minimal-Änderung (`apply`, `revert`, `historyBytes`). |
| `WorldEditDelta.TileRegion` / `WorldEditDelta.HeightRect` / `WorldEditDelta.EntityChange` | `record` | Tile-Region einer Ebene, Heightmap-Rechteck, Entity-Vorher/Nachher. |
| `WorldEditCommandStack` | `final class` | Transaktionaler Undo/Redo-Stack (`begin`/`record`/`commit`/`rollback`) mit Byte-Obergrenze (Standard 64 MB). |
| `WorldEditorViewport` | `final class` | Headless Viewport-Logik: Draufsicht-Kamera (Pan, Zoom um Cursor), Tile-Pinsel/-Radierer, Terrain-Sculpt, Entity platzieren/verschieben/drehen/löschen, Pinselstriche als Transaktion. |
| `SkeletonImporter` (+ `SourceFormat`, `SkinWeights`, `Options`, `Result`) | `final class` | P0-Welle 19 (`#4827`): `assets.AssetImporter` für Skelett/Rig aus glTF 2.0 (`.gltf` mit `data:`-Puffern, `.glb`) und FBX binär; Bones = Skin-Gelenke + Vorfahren (topologisch), Normalisierung auf Y oben/Meter (`C = s·R` in Wurzeln, Translationen, IBMs), Clips mit fester Rate; Artefakte `skeleton.kskl`, `skin.kskw`, `clips/NNN-name.kclp`. |
| `ImportedRig` | `final class` (paketintern) | P0-Welle 19 (`#4827`): formatneutrales Zwischenmodell (Bones, lokale TRS, IBMs, Skin-Einflüsse, Animationen als `TrackSampler`, Quell-Einheit/-Hochachse). |
| `GltfSkeletonReader` | `final class` (paketintern) | P0-Welle 19 (`#4827`): glTF/GLB-Leser (Accessoren inkl. normalisierter Ganzzahlen, Knoten-TRS/`matrix`, Skins, `JOINTS_0`/`WEIGHTS_0`, Animationen `LINEAR`/Slerp, `STEP`, `CUBICSPLINE`). |
| `FbxSkeletonReader` | `final class` (paketintern) | P0-Welle 19 (`#4827`): FBX-Binärparser (32/64-Bit-Offsets, zlib-Arrays per `Inflater`), `GlobalSettings`, `LimbNode`-Modelle (Euler XYZ + `PreRotation`), Skin-Cluster, `AnimationStack`-Kurven (linear); lehnt FBX-ASCII, andere Rotationsreihenfolgen und Pivots ab. |
| `VpakFrameCodec` | `interface` | P0-Welle 21 (`#2824`): SPI für unabhängig dekodierbare Frames eines `.vpak`-v3-Eintrags (`id`, `encodeFrame`, `decodeFrame`); native Codecs ersetzen Referenz-Codecs gleicher ID. |
| `ZstdFrameCodec` | `final class` | P0-Welle 21 (`#2824`): spezifikationskonforme Zstd-Frames (RFC 8878, Single-Segment, FCS, XXH64-Content-Checksum) aus Raw-/RLE-Blöcken; Decoder für Raw/RLE, entropiekodierte Blöcke nur über native SPI; `xxh64`. |
| `DeflateFrameCodec` | `final class` | P0-Welle 21 (`#2824`): rohes Deflate je Frame (echte Kompression in reinem Java). |
| `VpakV3Writer` (+ `EntryInfo`) | `final class` / `record` | P0-Welle 21 (`#2824`): gestreamter Writer für `.vpak` v3 — Einträge als unabhängige Frames plus Seek-Table im Zstd-Seekable-Format (Skippable-Frame `0x184D2A5E`, Footer-Magic `0x8F92EAB1`), TOC am Dateiende. `#2828`: paketinternes `addEntry` mit eigenem Codec. |
| `VpakV3Archive` | `final class` | P0-Welle 21 (`#2824`): Leser für `.vpak` v3 (`implements VfsSource`), `openSeekable`, `isV3`; v1/v2 bleiben bei `VpakArchiver`. `#2829`/`#2828`: liest versiegelte Archive (Version 4) prüfend und lädt `*.zdict`-Codecs. |
| `VpakSeekableChannel` | `final class` | P0-Welle 21 (`#2824`): `SeekableByteChannel` über einen v3-Eintrag; Frame-Suche O(1) bei gleich großen Frames, dekodiert nur überdeckende Frames (`read(offset, len)`, `framesDecoded`, `compressedBytesRead`). |
| `SemVer` (+ `Version`, `Range`) | `final class` / `record` / `final class` | P0-Welle 21 (`#2825`): SemVer-2.0.0-Versionen (Präzedenz §11) und npm-kompatible Bereiche (`^`, `~`, Teilversionen, Vergleiche, Bindestrich, `||`). |
| `ModDependencyResolver` (+ `ModRelease`, `Result`, `Solved`, `Unsolvable`) | `final class` / `record` / `sealed interface` / `record` / `record` | P0-Welle 21 (`#2825`): PubGrub-Resolver (Inkompatibilitäten, Unit-Propagation, Konfliktlernen mit Backjumping) mit `depends`, `conflicts`, `provides`; deterministisch, zyklusfest, Erklärungskette bei Unlösbarkeit. |
| `FastCdcChunker` (+ `ChunkSink`) | `final class` / `@FunctionalInterface` | P0-Welle 21 (`#2827`): FastCDC mit Gear-Hash, Normalized Chunking (Stufe 2) und Cut-Point-Skipping; `forArchives()` = 16/64/256 KiB. |
| `BsDiff` | `final class` | P0-Welle 21 (`#2827`): bsdiff-4-Algorithmus (qsufsort-Suffix-Array, Ctrl/Diff/Extra), Container `KBSDIFF1` mit Deflate statt bzip2. |
| `VpakDeltaPatcher` (+ `PatchStats`) | `final class` / `record` | P0-Welle 21 (`#2827`): `.vpatch` (`VPATCH01`) aus FastCDC-`COPY`-Bereichen plus bsdiff-/Deflate-Literalen; Anwendung mit SHA-256-Prüfung von Quelle und Ziel und atomarem `ATOMIC_MOVE`-Rebuild. `#2830`: paketinternes `applyPatch` mit Fortschritt je 64 KiB. |
| `LqaAuditRunner` (+ `Category`, `Severity`, `Segment`, `Issue`, `Report`) | `final class` | `#2650`: MQM/DQF-Audit (Tags, Länge, Glossar, Fuzzy) mit gewichtetem Score, JSON-/HTML-Bericht und Release-Gate (`lqa.json`, von `StandaloneBuilder` bei `RELEASE` erzwungen). |
| `ZstdAssetDictionaries` (+ `AssetClass`) | `final class` | `#2828`: trainiert `vjava.zdict`/`json.zdict`, packt `.vpak` v3 mit Codec-IDs 3/4; `VpakV3Archive.open` lädt die Wörterbücher selbst. |
| `ZstdHuffmanLiterals` | `final class` | `#2828`: paketintern, Huffman-Literale (RFC 8878) als Nachbearbeitung der `ZstdBlockCodec`-Frames; mit `zstd -d -D` lesbar. |
| `VpakMerkle` (+ `VerifiedChannel`) | `final class` | `#2829`: versiegelt `.vpak` v3 als Version 4 mit SHA-256-Merkle-Tree über 64-KiB-Blöcke; Prüfung beim Lesen. |
| `VpakIntegrityException` | `final class` | `#2829`: manipulierter Block oder Merkle-Baum (`IOException`). |
| `VpatchTransaction` | `final class` | `#2830`: Mehrdatei-`.vpatch` mit Write-Ahead-Journal `.vpatch.journal`; `recover` beim Spielstart (`StandaloneMain`). |
| `MacNotarizationPipeline` (+ `CommandRunner`, `Result`) | `final class` | `#2831`: rekursives `codesign` (auch Dylibs in JARs), `notarytool`, `stapler`, `spctl`; Task `notarizeMac`. |
| `AuthenticodeSigner` (+ `Timestamper`, `Verification`) | `final class` | `#2832`: PE-Authenticode mit RFC-3161-Zeitstempel und Offline-Prüfung in reinem Java; MSI nur über `externalCommand`. |
| `Asn1Der` | `final class` | `#2832`: paketinterner DER-Schreiber/-Leser. |
| `DslFuzzer` (+ `FeatureSink`, `FuzzTarget`, `FindingKind`, `Finding`, `Report`, `Options`) | `final class` / Interfaces / `enum` / `record`s | P0-Welle 22 (`#3223`): coverage-gestütztes Fuzzing (LibFuzzer-artig, ohne Jazzer) von `VJavaLexer`, `VJavaParser` (inkl. Makro-Vorverarbeitung) und `ConditionEvaluator`; Abdeckung über Verhaltensmerkmale (Token-/AST-Bigramme, Ergebnistypen, Wurfstellen `Klasse:Zeile`), Mutatoren inkl. Wörterbuch/Splicing, Zeitlimit je Eingabe, Delta-Debugging-Minimierung von Funden, Korpus-Minimierung (`-merge`-Stil). CLI/CI: `./gradlew fuzzDsl -PfuzzSeconds=600`. |
| `CycloneDxSbomGenerator` (+ `Component`, `LicensePolicy`) | `final class` / `record`s | P0-Welle 22 (`#3224`): deterministische CycloneDX-1.5-`bom.json` aller JVM-Bibliotheken und LWJGL-Natives (Classifier, SHA-256, purl), Zeitstempel aus `SOURCE_DATE_EPOCH`, inhaltsbasierte Serien-UUID, optionale JSF-Ed25519-Signatur, Lizenzprüfung; `./gradlew sbom`. |
| `ReproducibleBuildVerifier` (+ `Report`) | `final class` / `record` | P0-Welle 22 (`#3224`): reproduzierbare JARs (fester DOS-Zeitstempel, sortierte Einträge) und SHA-256-Vergleich zweier Builds mit Ursachenanalyse. |
| `PngImageCodec` (+ `Image`) | `final class` / `record` | P0-Welle 22 (`#3226`): deterministischer PNG-Kodierer (RGBA8) und Dekodierer (Grau/GA/RGB/RGBA, alle Filter) ohne `javax.imageio`. |
| `ImageRegressionHarness` (+ `ReferenceScene`, `Comparison`) | `final class` / `record`s | P0-Welle 22 (`#3226`): Offscreen-Capture über `RenderDevice`, SSIM (Gauß 11×11, σ 1,5, Mittel über RGBA) gegen Golden-PNGs (`src/test/resources/golden/ssim`), Diff-Heatmap; `SSIM < 0.995` → Fehlschlag. Echte GPU-Capture über `core.NativeGlRenderDevice` mit GPU-Goldens `src/gpuTest/resources/golden/ssim-gpu` (`GpuImageRegressionTest`, Update per `KAGAYAKI_UPDATE_GOLDENS=true`). |
| `UiGoldenImageDiffRunner` (+ `Resolution`) | `final class` / `record` | `#1924`: Screens in mehreren Auflösungen gegen Golden-PNGs (`src/gpuTest/resources/golden/ui`), Gradle-Aufgabe `uiGoldenTest`. |
| `MutationTestingGate` (+ `Operator`, `Mutant`, `Status`, `Target`, `TargetResult`, `GateResult`) | `final class` / `enum`s / `record`s | P0-Welle 22 (`#3227`): Mutation-Testing-Light (ohne PITest): Quelltext-Mutanten (Grenzen, Negation, Arithmetik, logisch, boolesche Rückgaben), JDK-Compiler, Test-Ausführung im Minion-JVM (`src/test/.../MutationMinion`) mit Timeout/Neustart, Cache je SHA-256 (inkrementell), Budgets je Paket, `exitCode()`; `./gradlew mutationGate`. |
| `AssetCatalogIndex` (+ `AssetRecord`, `ScanReport`) | `final class` / `record`s | P0-Welle 23 (`#1227`): persistenter Asset-Katalog unter `.kagayaki/asset-catalog.db` (`assets.DurableKvStore`): Größe, mtime, SHA-256, Tags, PNG-Abmessungen, WAV-Dauer (`AssetMetadataInspector`) und Skript-Referenzen (`VJavaLexer`-Tokens); inkrementeller, paralleler Delta-Scan (nur geänderte Dateien gehasht, nur geänderte Skripte tokenisiert, eine Transaktion), `scanInBackground`. Beleg: `AssetCatalogIndexTest`. |
| `AssetSearchIndex` (+ `Query`, `Result`) | `final class` / `record`s | `#1243`: hierarchische Tag-Facetten, Medientyp-, Auflösungs-/Dauerfilter und tippfehlertolerante Pfadsuche über `AssetCatalogIndex.all()` (Tags per `setTags(Map)` gebündelt). Beleg: `AssetSearchIndexTest`. |
| `CrtCalibrationWidget` | `final class` | `#1542`: CRT-Kalibrierung mit Testbild; Export als `.vjava`-Preset mit exakten Uniform-Werten. Noch nicht im Studio-Layout. |
| `PostFxNodeEditor` (+ `Kind`) | `final class` | `#1552`: Knoteneditor für `PostFxComposer`; blockiert Zyklen, speichert gültige Graphen als `.vjava`. Noch nicht im Studio-Layout. |
| `AssetBrowserView` | `final class` | `#1243`: virtualisiertes Treffer-Grid (`UiNode`); noch nicht in das Studio-Fenster eingebaut. |
| `KagRecording` | `class` | `.kagrec`-Aufzeichnung, Replay, Scrubbing, `StateSnapshot`-Hash (`#1266`) |
| `SmartCollections` | `class` | gespeicherte Abfragen als virtuelle Ordner (`#1278`) |
| `AssetUsageIndex` | `class` | `Used By` / `Depends On` mit Sprung ins Skript (`#1279`) |
| `AssetUsageView` | `class` | `Used By` / `Depends On` mit Sprung ins Skript (`#1279`) |
| `AtlasSlicer` | `class` | Raster-/JSON-Atlas, Frame-Vorschau, `.vjava`-Export (`#1280`) |
| `FontCoverage` | `class` | Glyphen-Abdeckung je `tl/`-Sprache (`#1281`) |
| `FontPreviewView` | `class` | Glyphen-Abdeckung je `tl/`-Sprache (`#1281`) |
| `AssetBatchProcessor` | `class` | Alpha-Trim, Halbieren, PNG-Wandlung mit `.trash/`-Undo (`#1282`) |
| `PaletteExtractor` | `class` | Median-Cut-Palette, OKLab-Ähnlichkeit, Character-Export (`#1283`) |
| `VramTreemap` | `class` | Texturspeicher-Treemap mit Selektion und Downscale (`#1285`) |
| `TimelineScriptSync` | `final class` | `#1235`: `move`/`parallel`- und ATL-Schritte ⇄ `ui.SceneTimeline`; `writeBack()` patcht nur geänderte Literale. Beleg: `TimelineScriptSyncTest`. |
| `PseudoLocEngine` | `final class` | Multi-Profil-Pseudolokalisierung (`#2643`): `de-PSEUDO` (+35 %), `acc-PSEUDO` (+20 %, Diakritika), `ja-PSEUDO` (CJK-Vollbreite, +30 %), `ar-PSEUDO` (RTL mit Bidi-Umschluss, +30 %); `{tags}`/`[vars]` bleiben unversehrt, Füllzeichen deterministisch über `expectedPadCodePoints`. |
| `PseudoLocEngine.Profile` | `enum` | Pseudolokalisierungs-Profil mit `localeTag()`, `prefixCode()`, `expansionPercent()` und `padChar()`. |
| `VoiceSubtitleSyncService` | `final class` | Voice-over-zu-Untertitel-Synchronisation (`#2641`): parst SRT/WebVTT-Cues, quantisiert auf ganze Frames (`fps` teilt 1000), erzeugt je vertonter Szene eine WebVTT-Spur und meldet `SUBTITLE_DURATION_OVERRUN` über 15 %. |
| `DubTimingRiskChecker` | `final class` | Zielsprachabhängige Lip-Flap-/Voice-Budget-Prüfung (`#2642`): Duration-Ratio je Zeile aus Silben/s und Referenzdauer, `DUB_TIMING_RISK` über 1,25; CLI `run(args, out, err)` mit Exit-Codes 0/1/2. |
| `PoPotBridge` | `final class` | GNU-Gettext-PO/POT-Brücke (`#2645`) mit `msgctxt`, `msgid_plural`, `msgstr[n]`, gettext-`Plural-Forms` für de/en/pl/ru/ar, verlustfreiem Round-Trip und Escapes. |
| `PoPotBridge.PoEntry` | `record` | Ein PO-Eintrag mit `msgctxt`, `msgid`, `msgidPlural`, `msgstr` und Übersetzerkommentar. |
| `TabularLocalizationBridge` | `final class` | CSV/TSV- (UTF-8-BOM) und XLSX-Lokalisierungsbrücke mit Spaltenschutz (`#2646`): Import gegen Projektreferenz, `READONLY_COLUMN_CHANGED`, `FORMULA_CELL_IGNORED`, `CORRUPT_ROW_ID` mit Zeilennummer. |
| `TabularLocalizationBridge.LocRow` | `record` | Übersetzungszeile mit `id`, `context`, `original`, `comment` und Übersetzungen je Sprache. |
| `XlsxSheetCodec` | `final class` | Minimaler XLSX-Codec nur mit `java.util.zip` und JDK-XML (`#2646`): Blattschutz, entsperrte Übersetzungszellen, Zip-Slip-/DOCTYPE-/Größenschutz beim Lesen. |
| `PseudoLocLayoutAuditor` | `final class` | Headless-Clipping- und Overlap-Detektor (`#2644`) über den gelayouteten `UiNode`-Baum mit `TEXT_OVERFLOW`/`TEXT_OVERLAP` und exaktem Widget-Pfad; `run(root, out)` liefert Exit-Code 1 bei Befunden. |
| `MemoryMonitor` (+ `Sample`) | `final class` / `record` | `#1246`: Zeitreihe aus Heap-Pools, Allokationsrate, GC (JMX) und `core.VramTracker`; noch ohne Studio-Panel. |
| `AssetTagStore` (+ `Rule`) | `final class` / `record` | `#1251`: Key-Value-Tags, Batch-Zuweisung, Auto-Tag-Regeln beim Import, `.kagayaki/asset-tags.json`; noch ohne Studio-Editor. |
| `DesyncBisector` (+ `ChecksumLog`, `Result`) | `final class` / `record` | `#2246`: Binärsuche über verkettete Tick-Prüfsummen zweier Replays. |
| `TmxMemoryStore` (+ `Unit`, `Variant`, `Part`, `Text`, `Element`) | `final class` / `record`s | `#2638`: TMX-1.4b-Import/-Export, Validierung gegen `tmx14.dtd`. |
| `TranslationFuzzyIndex` (+ `Suggestion`, `Tier`) | `final class` | `#2639`: Trigramm-Index, Levenshtein, Match-Stufen 101/100/75–99, Inline-Diff. |
| `TbxGlossary` (+ `Entry`, `LangSet`, `Term`) | `record` | `#2640`: TBX-Basic-Parser (`termEntry`/`tig`/`descrip`). |
| `GlossaryStemmer` | `enum` | `#2640`: lemmagestützte deutsche/englische Flexionsformen. |
| `GlossaryVerifier` (+ `Finding`, `Kind`) | `final class` | `#2640`: meldet verbotene Synonyme und falsch gebeugte Fachbegriffe. |
| `PatchChainPlanner` (+ `Edge`, `Plan`) | `final class` / `record`s | P1-Welle 50 B (`#2843`): Dijkstra über `.vpatch`-Kanten nach minimaler Download-Größe, Direkt-Patch über Zwischenversionen. |
| `ModLockFile` (+ `Entry`, `HashMismatchException`) | `final class` / `record` / `IOException` | P1-Welle 50 B (`#2842`): `mods.lock.json` mit ID, SemVer, SHA-256 und Ladereihenfolge; Prüfung vor jeder Initialisierung. |
| `DeterministicJarWriter` | `final class` | P1-Welle 50 B (`#2834`): ZIP/JAR mit sortierten Einträgen, `SOURCE_DATE_EPOCH`-Zeitstempel, zeitzonenunabhängigem DOS-Feld. |
| `TurnTacticsStarter` | `final class` | Vorlage `TURN_TACTICS` (`#3030`): 12×12-Taktikkern (`Session` mit `fromState`/`playRound`/`syncToStage`, `HeroClass`, Höhenbänder, AP, Gegner-KI, `TacticalGridSolver`), `write(root, title)` für `ProjectTemplateGenerator` und `playTutorial()` → `Battle`. |
| `DetectiveBoardStarter` | `final class` | Vorlage `DETECTIVE_BOARD` (`#3032`): Fall mit Tatort-Hotspots, 10 Beweisstücken, 3 Verhören und Pinnwand über `EvidenceBoardGraph` (`createCaseBoard`, `openCaseBoard`, `write(root, title)` für `ProjectTemplateGenerator`, `solve()` → `Result`). |
| `ActionPlatformerStarter` | `final class` | Vorlage `ACTION_PLATFORMER_2D` (`#3034`): Side-Scrolling-Level mit 3 `EnemyType`s, Checkpoints, Sammelobjekten, beweglichen Plattformen und Endgegner-Raum (`write(root, title)` für `ProjectTemplateGenerator`, `PlatformerBody2D`-Replay). |
| `CoopGateStarter` | `final class` | P1-Welle 51 B (`#3036`): Koop-Torrätsel mit `CoopLobbySubsystem` und In-Prozess-Loopback (`Server`, `Client`, `Snapshot`); `run()` → `Result`. |
| `CardDeckbuilderStarter` | `final class` | P1-Welle 51 B (`#3038`): 18-Karten-Lauf mit 3 Begegnungen, Pfad-Auswahl und Boss über `CardCombatEngine`; `playRun(seed)` → `RunResult`. |
| `FarmLifeSimStarter` | `final class` | P1-Welle 51 B (`#3040`): 24 Felder über `FarmSimClock`, Gießkanne, Versandkiste und `Wallet`-Erlös. |
| `TopDownRpgStarter` | `final class` (paketintern) | P1-Welle 51 A (`#3028`): Vorlage `TOP_DOWN_RPG` (Mehr-Ebenen-`.tmj` und `@tilemap`, NPCs, Quest-Log, Inventar, Dungeon-Portal). |
| `VpakStreamManifest` (+ `Group`) | `record` | P1-Welle 51 A (`#2851`): `.vpak.stream.json` mit `bootstrap`/`episodic_N`, CDN-URL, SHA-256, Labels. |
| `VpakStreamPackager` | `final class` | P1-Welle 51 A (`#2851`): teilt ein Projekt je Episoden-Skript in `.vpak`-v3-Chunks. |
| `VpakStreamInstaller` | `final class` | P1-Welle 51 A (`#2851`): On-Demand-Download (https bzw. Loopback), Prüfsumme, Zip-Slip-Schutz, `ensureLabel`; noch nicht automatisch an Laufzeit/`StandaloneMain` angebunden. |
| `UniversalMacBundler` (+ `Spec`) | `final class` / `record` | P1-Welle 51 A (`#2845`): Universal-`.app` mit Runtime je Architektur, `lipo`-Natives und `lipo`-Launcher (macOS, `clang`). |
| `NativeImageMetadataGenerator` (+ `Metadata`) | `final class` / `record` | P1-Welle 51 A (`#2846`): `reflect-/resource-/jni-config.json` und `reachability-metadata.json` aus einem Smoke-Lauf. |
| `NativeImageSmoke` | `final class` | P1-Welle 51 A (`#2846`): begrenzter Headless-Lauf eines Projekts (Einstieg auch per `main`). |
| `DeviceProfileLibrary` / `TargetProfile` (+ `SafeInsets`) | `final class` / `record` | Welle K-12 (`#5486`): Zielgeräte aus `device-profiles.json`, beim Laden gegen `device-profiles.schema.json` geprüft. |
| `JsonSchemaValidator` | `final class` | Welle K-12: Teilmenge von JSON Schema; unbekannte Schlüsselwörter werden abgelehnt. |
| `PlatformSimulator` | `final class` | Welle K-12 (`#5485`): Safe-Area, Fenstergröße, Single-Thread- und Texturlimit-Warnungen; Auswahl über `StudioWindowController.selectTargetProfile`. |
| `AdbDeployTask` (+ `Result`) | `final class` / `record` | Welle K-12 (`#5487`): fertiges APK per ADB installieren und starten (`[android]` in `kagayaki.toml`); ohne echtes Gerät erprobt. |
| `ExperimentalSyntaxGate` | `final class` | P5-Welle K-32 (`#5419`): Schalter für experimentelle Syntax per `#![feature(...)]`. |
| `VoiceCodingCommands` | `final class` | P5-Welle K-32 (`#5420`): erkannte Sprachbefehle zur Label-Navigation. |
| `PortCli` | `final class` | Welle K-28 (`#5571`): Befehl `StudioCliRunner port <projectDir> --target android [--run]`; Linter, dann optional `AdbDeployTask`. APK-Build nicht enthalten; ohne Emulator nur mit Ersatz-ADB getestet. |
| `PlatformProfileResolver` | `final class` | Welle K-28 (`#5584`): vererbbare Profile aus `profiles/*.toml` per `extends`; Effektivwerte über `PlatformConfigMerger`, Zyklen und fehlende Basen werden abgewiesen. |
| `PlatformCodecHints` (+ `Hint`) | `final class` / `record` | Welle K-28 (`#5572`): textuelle Heuristik für `.mkv`/`.avi`/`.wmv`/`.flv`/`.mov` in String-Literalen von vJava-Quelltext; keine Editor-Anbindung. |
| `PlatformScreenshotGallery` (+ `Shot`) | `final class` / `record` | Welle K-28 (`#5570`): Plattformvergleich einer Szene, Umschalter, Differenzbild, Laden aus `<szene>/<plattform>.png`; ohne Oberfläche. |
| `WebManifestGenerator` | `final class` | Welle K-12 (`#5467`): `manifest.webmanifest` und Icons 192/512; ohne Lighthouse-Nachweis. |
| `AndroidWrapperGenerator` (+ `Result`) | `final class` / `record` | `#2883`: Android-Gradle-Projekt (`app/`) mit WebView-Activity, Manifest, `strings.xml`, Assets aus dem Web-Build und `mipmap-*`-Icons; `[android]`/`[platform.android]` in `kagayaki.toml`. Vorlage `android/MainActivity.java.txt` mit `KagayakiHost`-Brücke (`#5441`, `#5471`, `#5472`, `#5474`, `#5478`, `#5504`), Backup-Regeln aus `AndroidBackupRules`. Instrumentierungstest: `src/test/android/`. |
| `AndroidNativeGenerator` | `final class` | Manifest, Name, Icons, Backup-Regeln und `app.properties` der nativen Android-App (`experiments/android-native`) aus `kagayaki.toml`/`project.vjava.json`; Gradle-Task `buildAndroidNative`. |
| `TeaVmReflectionScanner` (+ `Report`) | `final class` / `record` | `#5469`: Keep-Liste für Gson/`Class.forName` aus Bytecode; `scanEngineJson` liefert nur die Projekt-JSON-Typen für die Keep-Regeln des Web-Builds (Beleg: `web.keep.JsonTypesBrowserTest`). |
| `WasmSizeProfiler` (+ `Report`, `Entry`) | `final class` / `record` | `#5546`: zerlegt ein WASM-Modul über Code- und Name-Sektion nach Klassen und Paketen; HTML-Treemap mit den zehn größten Klassen. |
| `SlsaProvenanceGenerator` (+ `Build`) | `final class` / `record` | P1-Welle 51 A (`#2847`): `build.slsa.json` (SLSA-Provenance v1), DSSE-Signatur (Ed25519), Schema unter `resources`. |
| `NarrativeLinter` (+ `Severity`, `Diagnostic`, `Context`, `Rule`, `Report`) | `final class` | P1-Welle 54 A (`#4250`): erweiterbarer Narrative-Linter; `lint(root[, rules])` → `Report` mit `hasErrors()`. Standardregeln NAR001–NAR004 (Schwere je Code), `NAR002_ORPHAN_FLAG`, `NAR005_EMPTY_CHOICE`, `NAR006_UNKNOWN_SPEAKER`; NAR007–NAR020 noch nicht belegt. |
| `NarrativeLintCli` | `final class` | P1-Welle 54 A (`#4250`): `run(args, out, err)` mit Exitcodes 0 (ohne Fehler), 1 (Fehler), 2 (Aufruf/Lesen); Gradle `checkNarrative` (`-PnarrativeProject`, Standard `demo/project`), nicht an `check` gekoppelt. |
| `StoryFlagDependencyAnalyzer` | `final class` | P1-Welle 54 A (`#4244`): Schreib-ohne-Lese-Analyse über alle `.vjava`-Skripte; `analyze(scripts)` meldet `NAR002_ORPHAN_FLAG` je Schreibstelle. Lesestellen sind überapproximierend (Bezeichner in Zeilen). |
| `StoryGraphStructuralDiff` (+ `ChangeKind`, `Change`, `Result`) | `final class` | P1-Welle 54 A (`#4249`): `compare(before, after)` über Knotenschlüssel und Kantenidentität `(Quelle, Art, Text)`; brechend nur bei entferntem oder umgeartetem `SceneNode`; `run(args, out, err)` mit Exitcodes 0/1/2 für `.kstg` (Limit 16 MiB). |
| `StoryPlaythroughFuzzer` (+ `Strategy`, `Options`, `Report`) | `final class` | P1-Welle 54 A (`#4251`): deterministischer grafikfreier Fuzzer für `StoryGraph`; `fuzz(graph, entryKey, Options)`; `MONTE_CARLO` oder `COVERAGE_GUIDED`; jeder Lauf ist abgefangen. |
| `ShaderGraphDocument` (+ `PortType`, `Node`, `Link`) | `final class` | P1-Welle 54 A (`#4636`): Shader-Graph-Datenmodell mit typisierten Ports (`FLOAT1`–`FLOAT4`, `TEXTURE2D`, `SAMPLER`), Zyklen- und Typprüfung, kanonisches `.kagshader` (`toBytes`/`fromBytes`); 50 Beispiele unter `src/test/resources/kagshader`. |
| `MaterialPreviewModel` (+ `Shape`, `Environment`, `Update`) | `final class` | P1-Welle 54 A (`#4639`): Headless-Kern der Material-Vorschau; Farbänderung = Uniform-Update, Strukturänderung = Neuübersetzung; GLSL-330-Erzeugung; Umgebung als prozedurale Tönung (keine HDRI-Dateien). |
| `MaterialPreviewViewport` | `final class` | P1-Welle 54 A (`#4639`): OpenGL-3.3-Vorschau (Kugel, Würfel, Sprite-Quad) mit `setDocument`, `render`, `centerPixel`; noch nicht in `StudioWindowController` verdrahtet. |
| `NarrativeFlowExtractor` (+ `EdgeKind`, `Edge`, `FlowGraph`) | `final class` / `enum` / `record`s | P2-Welle K-11 / Kap. 22 (`#5306`): Story-Flussgraph aus der KIR-Kontrollflusssenkung (`IrLowering.lowerScriptForFlow`); erfasst reale Projekte inkl. `scene`/`show`/`call`/`on_collide`/Menüs; `FlowGraph.toText()` deterministisch. Beleg: `NarrativeFlowExtractorTest` (inkl. `STARTER` und `FULL_DEMO`). |
| `DeterministicCompileOutput` (+ `Output`) | `final class` / `record` | P2-Welle K-11 (`#5307`): reproduzierbares Skript-Kompilat (KIR-Text plus Texttabelle) mit SHA-256; absolute Pfade als `<project>` normalisiert, keine Zeitstempel. Beleg: `DeterministicCompileOutputTest`. |
| `DiagnosticCatalog` (+ `Entry`) | `final class` / `record` | P2-Welle K-11 (`#5308`): stabile Diagnosecodes `VJ0001`–`VJ0050` für alle Lint-Codes mit Erklärung, Beispiel und Lösung; `runCli` für `--explain <Code>` und `--list`. Beleg: `DiagnosticCatalogTest`. |
| `VJavaDiagnostic` (+ `Span`) | `record` | P2-Welle K-11 (`#5309`): gemeinsamer positionsgenauer Diagnosetyp (Code, Regel, Schweregrad, Datei, Spanne, Hinweise) für Renderer, SARIF und Lint-Engine. |
| `DiagnosticRenderer` | `final class` | P2-Welle K-11 (`#5309`): Terminal-Ausgabe im rustc-Stil mit Unterstreichung, mehrzeiligen Randmarkierungen, `note`/`help` und optionalen ANSI-Farben. Beleg: `DiagnosticRendererTest`. |
| `SarifExporter` | `final class` | P2-Welle K-11 (`#5310`): SARIF 2.1.0 (`toSarif`) mit Regeln aus dem Katalog und relativen URIs sowie einfaches JSON (`toJson`). Kein Import in GitHub Code-Scanning geprüft. Beleg: `SarifExporterTest`. |
| `VJavaLintEngine` (+ `LintRule`, `Config`) | `final class` / `interface` / `record` | P2-Welle K-11 (`#5311`): Lint-Lauf mit Erweiterungspunkt `LintRule`, `.vjavalint.toml` (`[rules]`, Schweregrade `error`/`warning`/`info`/`off`) und Unterdrückung per `vjlint:allow(regel)` auf derselben oder der Kommentarzeile darüber. Beleg: `VJavaLintEngineTest`. |
| `WeightPaintTool` | `final class` | Kapitel 20 (`#4879`): Pinselbasiertes Skin-Gewichte-Malwerkzeug mit Normalisierung, Glätten, Spiegeln und Einflusslimit. |
| `HumanoidAvatarMapper` (+ `HumanoidBone`, `AvatarMapping`) | `final class` | Kapitel 20 (`#4881`): Automatische Bone-Zuordnung gängiger Benennungsschemata auf Standard-Humanoid-Pflicht-Bones. |
| `ClipEditOperations` | `final class` | Kapitel 20 (`#4884`): Nicht-destruktives Trim, Loop-Angleichung, Root-Nullung und Temposkalierung für `ClipAsset`. |
| `ControlRigBuilder` (+ `FootRollAngles`, `FootRollControl`, `FingerCurlControl`, `ControlRig`) | `final class` | Kapitel 20 (`#4883`): Animator-Control-Rig-Builder mit geordnetem Fußroll (Ferse, Ballen, Zehe) und Finger-Kurls. |
| `CompressionErrorView` (+ `Report`) | `final class` | Kapitel 20 (`#4887`): Fehlerkarten- und Größenvergleichs-Modell für `CompressedClipCodec` mit ARGB-Heatmap. |
| `VfxPreviewTransport` (+ `FrameSnapshot`) | `final class` | Kapitel 20 (`#4905`): Deterministische VFX-Vorschau-Zeitsteuerung (Play, Pause, Einzelschritt, Zeitlupe, Loop). |
| `CurvePresetShelf` | `final class` | Kapitel 20 (`#4908`): Persistente JSON-Ablage für benannte `BezierCurve`- und `ColorGradient`-Presets. |
| `RigPoseLibrary` (+ `BonePose`, `PartialPose`) | `final class` | Kapitel 20 (`#4935`): Teilposen-Bibliothek mit Gewichtung und YZ-Links-Rechts-Spiegelung. |
| `AnimGraphLinter` (+ `IssueKind`, `Issue`, `Report`) | `final class` | Kapitel 20 (`#4937`): Validiert `AnimGraphDocument` auf unerreichbare Knoten/Zustände, fehlende Übergänge, Zyklen ohne Ausgang und ungenutzte Parameter. |
| `VfxAssetDiff` (+ `ChangeKind`, `Change`, `DiffReport`) | `final class` | Kapitel 20 (`#4956`): Struktureller Diff zweier `EmitterAsset`-Versionen (Kopfdaten, Module, Parameter). |
| `LintAutofixer` (+ `FixResult`) | `final class` / `record` | Kap. 22 (`#5312`): automatische projektweite Lint-Fixes per `vjlint --fix` (auch über `StudioCliRunner vjlint --fix`); behebt sicher u. a. `UNDEFINED_SPEAKER`, `MISSING_*_TARGET`, `MISSING_ENTRY_LABEL` und `NEGATIVE_FADE_DURATION` idempotent. Beleg: `LintAutofixerTest`. |
| `PortabilityLinter` (+ `Target`, `Finding`) | `final class` / `enum` / `record` | P2-Welle K-12 (`#5508`, `#5509`): textueller Portabilitäts-Scan für Web, iOS und Android (`java.awt`, `javax.imageio`, `java.io.File` auf Web/iOS, `Class.forName`/`loadClass`, Windows-Pfadtrenner in Literalen); Kommentare und Literale werden vor dem Regelabgleich ausgeblendet. `requireCompatible` bricht mit Fundstellen ab (Gate, noch nicht in einen Web-/iOS-Build verdrahtet). Beleg: `PortabilityLinterTest`. |
| `DeviceLogBridge` (+ `Source`, `Level`, `Entry`) | `final class` / `enum` / `record` | P2-Welle K-12 (`#5488`): zerlegt logcat-, iOS-Syslog- und Browser-Konsolenzeilen, filtert nach Mindestpegel und leitet `[quelle] PEGEL tag: text` an eine Senke. `pump(Source, Reader)` liest einen übergebenen Stream; das Starten von `adb logcat` bzw. der Syslog-Quelle fehlt. Beleg: `DeviceLogBridgeTest`. |
| `WebPreviewServer` | `final class` | P2-Welle K-12 (`#5490`): lokaler GET-Server (`com.sun.net.httpserver`, nur `127.0.0.1`) mit `Cross-Origin-Opener-Policy: same-origin` und `Cross-Origin-Embedder-Policy: require-corp` auf jeder Antwort; Pfade außerhalb der Wurzel → 403; ein einzelner `Range: bytes=a-b` → `206` mit `Content-Range` (streamend, `#5439`). `crossOriginIsolated` im Browser ist nicht geprüft. Beleg: `WebPreviewServerTest`. |
| `HotReloadChangeSet` (+ `Kind`, `Change`) | `final class` / `enum` / `record` | P2-Welle K-12 (`#5489`): SHA-256-Snapshot eines Verzeichnisses und Diff (`ADDED`/`CHANGED`/`REMOVED`, sortiert); ohne WebSocket-Transport und ohne Geräteanbindung. Beleg: `HotReloadChangeSetTest`. |
| `ExternalEditorHotReload` | `final class` | P3-Welle K-20 (`#5360`, teilweise): pollt `HotReloadWatcher` in einem Daemon-Thread und ruft bei Änderung den Callback auf (z. B. `StudioBridge#onReload`). Belegt Erkennung und Latenz (Best-of-5 unter 500 ms) bis zum Callback; ohne laufendes Studio und Spiel, daher kein Nachweis des Hot-Swaps im Spiel. Beleg: `ExternalEditorHotReloadTest`. |
| `PortabilityDashboard` (+ `BuildStatus`, `SourceLink`, `Issue`, `Row`, `Snapshot`) | `final class` / `enum` / `record` | P3-Welle K-16 (`#5545`, teilweise): Datenmodell des Portabilitäts-Dashboards je Zielplattform (`onBuild` scannt den Quellbaum neu und speichert Build-Status, Testergebnisse und `PortabilityLinter`-Befunde als `SourceLink` mit Datei und Zeile; `render` als Text). Die Studio-Oberfläche ist nicht enthalten. |
| `PortingEffortEstimator` (+ `Blocker`, `PlatformEstimate`, `Report`) | `final class` / `record` | P4-Welle K-28 (`#5599`): scannt Java-Quelltext über `PortabilityLinter.scanTree` und Binärdateien (`.dll`/`.dylib`/`.exe` für alle Ziele, `.so` und Plugin-`.jar` für Web und iOS) je Zielplattform; Aufwand als Heuristik (2 h je Befund). Beleg: `PortingEffortEstimatorTest` mit Temp-Testprojekt. |
| `DeviceScreenshotService` (+ `CommandRunner`, `Capture`) | `final class` / `interface` / `record` | P4-Welle K-28 (`#5586`, teilweise): `adb -s <serial> exec-out screencap -p` über einen austauschbaren Runner, PNG-Prüfung, Ablage unter `screenshots/` mit Budgetmessung (3 s). Ohne Studio-Klick und ohne echtes Gerät. Beleg: `DeviceScreenshotServiceTest` mit simuliertem Runner. |
| `EnergyProbe` (+ `BatterySnapshot`, `PowerSample`, `SceneEnergy`) | `final class` / `record` | P4-Welle K-28 (`#5585`, teilweise): `dumpsys battery` parsen, Entladung und Trapezintegration einer Leistungsreihe in mWh je Szene. Ohne Geräteauslesung, Messgerät und Studio-Anzeige. Beleg: `EnergyProbeTest`. |
| `GpuInfoInspector` (+ `GpuInfo`) | `final class` / `record` | P4-Welle K-28 (`#5587`, teilweise): Renderer, Treiber, sortierte eindeutige Extensions und Limits aus Rohwerten, Textdarstellung. Ersatzbeleg auf dem lokalen Desktop-GL in `GpuInfoInspectorGpuTest` (`gpuTest`); die geforderte GLES-Liste des Emulators fehlt. Beleg: `GpuInfoInspectorTest`. |
| `RenderParityReport` (+ `Result`) | `final class` / `record` | P2-Welle K-12 (`#5510`): ARGB-Pixelvergleich mit Toleranz (`compare`) und HTML-Bericht (`toHtml`), abweichende Backends in Klasse `fail` (rot). Keine Screenshots aus CI oder GLES-Lauf; Beleg: `RenderParityReportTest` mit synthetischen Puffern. |
| `EditorConfigsBundle` | `final class` | P3-Welle K-20 (`#5351`, teilweise): erzeugt Helix-`languages.toml` und eine Zed-Extension mit Startbefehl des Sprachservers und Tree-sitter-Pfad. Belegt ist, dass der Befehl den Server startet und Diagnosen liefert; Zed/Helix selbst sind nicht geprüft. Beleg: `EditorConfigsBundleTest`. |
| `LegacyEditorPackages` | `final class` | P3-Welle K-20 (`#5352`, teilweise): erzeugt `vjava-mode.el` (`eglot`, `lsp-mode`) und das Sublime-LSP-Paket. Vervollständigung über den eingetragenen Befehl belegt, Emacs selbst nicht geprüft. Beleg: `EditorConfigsBundleTest`. |
| `AudioPreviewCli` | `final class` | P3-Welle K-20 (`#5354`): dekodiert Ogg/WAV mit `AudioDecoder` nach PCM-WAV für die Audio-Vorschau des IntelliJ-Plugins. Beleg: `AudioPreviewCliTest`. |
| `VJavaDocGenerator` | `final class` | P4-Welle K-25 (`#5363`): `generate(sourceRoot, outDir)` erzeugt HTML aus `///`-Kommentaren der `.vjava`-Dateien (Anker `d<Zeile>`, Querverweise `[[name]]` als interne Links, unbekannte Namen als Text, Codezäune als Beispiele, Startseite `index.html`). Beleg: `VJavaDocGeneratorTest` mit internem Linkcheck (keine toten Links); ein externer Linkchecker wurde nicht eingesetzt. |
| `DocTestRunner` (+ `Example`, `Failure`, `Report`) | `final class` / `record`s | P4-Welle K-25 (`#5364`): führt `vjava`-Blöcke in `///`-Kommentaren mit Kern-Parser, Typprüfer und Interpreter im Modul der Datei aus (`ausdruck // => wert` prüft Ergebnisse); Fehler mit Datei:Zeile, CLI-Exit 1. |
| `VJavaPackageClient` (+ `Registry`, `Manifest`, `Release`, `Locked`) | `final class` / `interface` / `record`s | P4-Welle K-25 (`#5365`): Suchen/Installieren/Veröffentlichen über Verzeichnis- oder HTTP-Registry, Ed25519-Signaturen, Schlüssel-Pinning, `vjava.lock`, reproduzierbare Archive. |
| `DependencyAuditor` (+ `Advisory`, `Finding`, `Kind`) | `final class` / `record`s / `enum` | P4-Welle K-25 (`#5366`): prüft `vjava.lock` gegen Advisory-JSON (mit Fix-Version), Lizenzliste und neueste Registry-Version; Exit 1 bei Schwachstelle. |
| `GrammarRailroadDocs` | `final class` | P4-Welle K-25 (`#5367`): erzeugt `docs/grammatik-diagramme.html` mit SVG-Railroad-Diagrammen aller Regeln aus `vjava.ungram` und `VJAVA_EBNF.md`; `./gradlew generateGrammarDiagrams`. |
| `LinguistDefinition` | `final class` | P4-Welle K-25 (`#5368`, teilweise): `languages.yml`-Eintrag und `.gitattributes`-Zeile (`editors/linguist`); die Erkennung auf GitHub braucht die Übernahme in Linguist. |
| `ShikiVJavaTheme` | `final class` | P4-Welle K-25 (`#5369`): Shiki-Sprache/-Themes und Prism-Definition (`editors/highlighting`), statisches Highlighting der `language-vjava`-Blöcke in `docs/*.html`; nach `md2html.py` erneut `./gradlew highlightDocs`. |
| `FormatterPlayground` | `final class` | `#5389`/`#5393`: lokaler Server (nur `127.0.0.1`, Host-Prüfung) mit Formatter-Playground (Live über `VJavaFormatter`, Export `.vjavafmt.toml`) und Tour unter `/tour`; Task `runPlayground`. Beleg: `FormatterPlaygroundTest`. |
| `CompilerShootout` | `final class` | `#5390`: äquivalente Skripte in vJava/Ren'Py/Ink, Bericht per Task `compilerShootout`; Ren'Py/inklecate nur mit `KAGAYAKI_RENPY`/`KAGAYAKI_INKLECATE`. Beleg: `CompilerShootoutTest`. |
| `TriviaPreservingEmitter` | `final class` | `#5391`: Bereiche durch generierten Code ersetzen (`emit`, `transform` auf dem CST), verdrängte Kommentare bleiben erhalten; `missingComments` prüft. Beleg: `TriviaPreservingEmitterTest`. |
| `LicenseHeaderLint` | `final class` | `#5392`: `LintRule` und CLI `[--fix] [--header <datei>] <projekt>`; Kopftext in `.vjava-license-header`. Beleg: `LicenseHeaderLintTest`. |
| `VJavaTour` | `final class` | `#5393`: 20 Lektionen mit AST-Prüfung (`TutorialExerciseChecker`). Beleg: `VJavaTourTest`. |
| `AdditionalIdeClients` | `final class` | `#5394`: erzeugt ein LSP4E-Plugin-Projekt für Eclipse (in Eclipse ungeprüft; Fleet fehlt). Beleg: `AdditionalIdeClientsTest`. |
| `KirReferenceSemantics` | `final class` | Welle K-31 (`#5405`, Akzeptanz belegt, K/Lean fehlt): Referenzauswertung ganzzahliger KIR-Funktionen (`add`, `sub`, `mul`, `neg`, `return`) als unabhängige Vergleichsinstanz zum `IrInterpreter`. |
| `VerifiedConstantFolder` (+ `Verdict`) | `final class` | Welle K-31 (`#5406`, teilweise): Translation Validation eines KIR-Passes: Original und Ergebnis laufen im `IrInterpreter` auf einem Eingabegitter, Abweichung wird mit Gegenbeispiel abgelehnt; ohne SMT-Solver. |
| `BlockScriptBridge` | `final class` | Blockmodell für einfache Skripte, `toScript`/`fromScript`/`run`, ohne Grafik-Oberfläche (`#5412`). |
| `BootstrappedCompiler` | `final class` | Dreistufiger Bootstrap der in vJava geschriebenen lexikalischen Stufe (`#5415`). |
| `ContextualMtPipeline` | `final class` | Dialogübersetzung mit Charakterkontext, Glossar und Unsicher-Markierungen (`#5413`). |
| `IrSuperoptimizer` | `final class` | Kürzeste äquivalente KIR-Folge für geradlinige `int`-Funktionen (`#5407`). |
| `StoryDecision` | `record` | Menüwahl, Eingabe oder Zeitablauf (`#5408`, `#5409`). |
| `StoryDriver` | `final class` | Paketintern: treibt die `ScriptRuntime` von Entscheidung zu Entscheidung. |
| `StoryPathSampler` | `final class` | Monte-Carlo-Schätzung von End-Häufigkeiten und Pfadlängen (`#5408`). |
| `SymbolicStoryExecutor` | `final class` | Entscheidungsfolge je erreichbarem Ende per Zustandsraumsuche (`#5409`). |
| `VdocTestCli` | `final class` | `#1164`: CLI `vdoc-test [Verzeichnis]` prüft die `///`-Beispiele aller `.vjava`-Dateien; `run(root, out)` liefert den Exit-Code. |
| `ProfilerTraceExporter` | `final class` | `#1398`: `Recorder.begin`/`end` sammelt CPU-, GPU-, Script- und Audio-Spannen; `toJson()` exportiert Chrome-Trace-Events (Phase `X`, `ts`/`dur` in µs) und lehnt ungeschlossene Spannen ab. |
| `SyntheticSpeechPlaceholderGenerator` | `final class` | `#1420`: `generateWav(text, Voice)` und `writeBatch(lines, voice, dir)` erzeugen 16-kHz-Mono-WAV-Platzhalter, Länge exakt 80 ms je Zeichen bei Tempo 1,0; ohne Lip-Sync-Spur. |
| `RoomImpulseResponseDesigner` | `final class` | `#1416`: `Room` (Grundriss, Höhe, Absorption) mit `sabineRt60()`; `impulseResponse(room, seed)` und `toWav(samples)` für 48-kHz-Mono-IR; ohne Studio-Grundrissansicht und OpenAL-Vorschau. |
| `NoveltyPlaytestBot` | `final class` | `#1412`: `noveltySearch` wählt die seltenst besuchte Folgeaktion, `randomWalk` als Vergleich; Modell über das Interface `Game`. |
| `ResourceLeakDetector` | `final class` | Referenzzähler für Texturen, OpenAL-Buffer und Listener mit Erzeugungs-Label; `leaksAfterSceneChange` meldet offene Handles der verlassenen Szene (`#1338`). |
| `ResourceLeakDetector.Handle` / `Leak` | `record` | Offenes Handle (Art, Label, Szene) und Leak-Meldung. |
| `LoreCrossReferenceIndex` | `final class` | Querverweise Lore-Dokument ↔ Skript als ganze Wörter; `renameInScripts` liefert veraltete Lore-Stellen (`#1340`). |
| `AssetLicenseRegister` | `final class` | Lizenz- und Provenienzregister mit `releaseViolations` und `creditsText` für `CREDITS.txt` (`#1346`). |
| `AssetVariantResolver` | `final class` | Override-Regeln je Profil (`mobile`, `4k`, `streamer`, `seasonal`), deterministische `resolve` (`#1351`). |
| `ContinuityChecker` | `final class` | Tageszeit-Kreis, meldet `TIME_JUMP` und `OUTFIT_CHANGE` ohne Übergangskante (`#1356`). |
| `ContinuityChecker.TimeOfDay` | `enum` | Tageszeiten in Kreisreihenfolge (`DAWN` bis `NIGHT`). |
| `TelemetryCorrelator` | `final class` | Ordnet Frame-Spikes dem nächsten Ereignis im Zeitfenster zu (`#1348`). |
| `DuckCurve` | `record` | dB-Hüllkurve Attack/Hold/Release mit `gainDbAt` (`#1343`). |
| `TimelineFrameSchedule` | `final class` | Deterministische Frame-Zeitpunkte und Dateinamen für den Batch-Export (`#1358`). |
| `ScrubInputMapper` | `final class` | MIDI-CC-Normalisierung, Totzone, `offer`/`drain` mit neuestem Wert ohne Queue (`#1365`). |
| `LabelEditHints` | `final class` | Weiche Label-Belegung mit synchronen Hinweisen an Beobachter (`#1353`). |
| `FountainExporter` | `final class` | Fountain-Export in topologischer Reihenfolge, wieder lesbar mit `FountainImporter` (`#1364`). |
| `InfiniteScriptLoopDetector` | `final class` | SCC-Analyse des Label-Sprunggraphen, meldet `INFINITE_SCRIPT_LOOP` (`#1360`, Linter-Anbindung offen). |
| `WavLoopPointFinder` | `final class` | `#1382`: Schleifenpunkt-Vorschlag für 16-Bit-PCM-WAV; kleinste Sprungdifferenz an steigenden Nulldurchgängen (`MAX_JUMP` 0,01). Beleg: `WavLoopPointFinderTest`. |
| `SpritePivotAligner` | `final class` | `#1384`: Alpha-Bounding-Box und Standlinie je Variante, Versätze auf gemeinsame Bodenlinie. Beleg: `SpritePivotAlignerTest`. |
| `StoreCapsuleComposer` | `final class` | `#1390` (teilweise): Ebenen in exakte Store-Zielmaße ohne Verzerrung komponieren; Projekttitel als Text fehlt. Beleg: `StoreCapsuleComposerTest`. |
| `KagdictChecker` | `final class` | `#1375` (Kern): `.kagdict`-Prüfung mit Schreibvarianten (Auto-Fix) und verbotenen Begriffen. Beleg: `KagdictCheckerTest`. |
| `DialogTreeMonteCarlo` | `final class` | `#1378` (Kern): seed-basierte Simulation gewichteter Dialogdurchläufe, Endings-Trefferkarte, Warnung bei 0 Treffern. Beleg: `DialogTreeMonteCarloTest`. |
| `ChurnHeatMap` | `final class` | `#1367` (Datenmodell): Parser für `git log --name-only --format=@%ct`, Heat-Stufen im Zeitfenster. Beleg: `ChurnHeatMapTest`. |
| `IosProjectGenerator` | `final class` | Erzeugt aus dem Web-Build das Xcode-Projekt der iOS-WKWebView-Hülle (`generate(web, projekt, out)`, Gradle `buildIos`, Vorlagen `ios/`); liest `[ios] application_id`, `orientation`, `audio_session` (`#5475`) aus `kagayaki.toml`. `--plist` fuellt damit die `Info.plist` des nativen Baus (`buildIosNative`). Beleg: `IosProjectGeneratorTest`. |
| `MotionDatabaseBuilder` (+ `TagRange`, `ExclusionRange`, `MotionDatabase`) | `final class` | `#4853`: Extrahiert 24D-Features (Zukunftstrajektorie, Fußposition/-geschwindigkeit) aus `ClipAsset`-Takes, normalisiert über Mittelwert/Standardabweichung, kodiert Tag-Bitmasken und Ausschlussbereiche und serialisiert `.kagmotion` (Magic `KAGM`). |
| `VJavaLocMergeDriver` | `final class` | `#2682`: Git-Merge-Treiber für `tl/`. |
| `ContextCardBuilder` | `final class` | `#2732`: Kontextbilder im XLIFF-Paket. |
| `TitleCardBatch` | `final class` | `#2761`: Titelkarten je Sprache aus SVG. |
| `SoftCanvas` | `final class` | CPU-Leinwand für Build-Bilder. |
| `FontPackBaker` | `final class` | `#2721`: Gradle-Task `bakeFontPack`. |
| `HotFontWatcher` | `final class` | `#2795`: Projektschriften im Studio neu laden. |
| `LocSnapshotSuite` | `final class` | `#2710`: Text-Schnappschüsse. |
| `VisualLocDiff` | `final class` | `#2697`: Screenshot-Vergleich. |
| `GlyphCoverageHeatmap` | `final class` | `#2694`: Codepoint-Matrix. |
| `QaFinding` | `record` | Befund der Übersetzungsprüfungen. |
| `NumericUnitQaCheck` | `final class` | `#2685`: Zahlen, Einheiten, Verneinungen. |
| `PunctuationQaCheck` | `final class` | `#2686`: Satzzeichenregeln je Sprache. |
| `RegisterQaCheck` | `final class` | `#2729`: meldet Du/Sie, das nicht zu `register_<sprecher>` passt (`LQA_REGISTER_MISMATCH`). |
| `VoiceImportCheck` | `final class` | `#2735`: Stille am Rand und Lautheit (-16 LUFS) neuer Sprachaufnahmen. |
| `ReadabilityReport` | `final class` | `#2792`: Flesch-Index je Label und die fünf schwersten Zeilen. |
| `LocDeltaPackager` | `final class` | `#2731`: Delta-Paket der seit einem Git-Stand neuen Zeilen mit Vorschlägen und Audio. |
| `LocCiNotifier` | `final class` | `#2768`: Webhook-Meldung neuer unübersetzter Wörter je Sprache. |
| `MtDraftAdapter` | `final class` | `#2733`: Vorübersetzung als ungeprüfter Entwurf, mit Glossar. |
| `StoreTextExporter` | `final class` | `#2740`: Store- und Achievement-Texte je Sprache als JSON. |
| `VisemeMapper` | `final class` | `#2790`: Mundstellungen aus Text und Wort-Zeitstempeln. |
| `LocReviewWorkspace` | `final class` | `#2747`: Übersetzungs-Ansicht im Studio (Shift+F4). |
| `IcuMigrationCli` | `final class` | `#2730`: alte Mehrzahl-Behelfe zu ICU-`plural` umschreiben. |
| `ParallelLocAudit` | `final class` | `#2739`: paralleler Übersetzungs-Check mit Hash-Cache. |
| `SpeakerGlossary` | `final class` | `#2788`: Sprecherliste mit Lesehinweis als CSV. |
| `LocaleCollation` | `final class` | `#2796`: Sortierung nach den Regeln der Sprache. |
| `LocaleSmokeRunner` | `final class` | `#2693`: alle Screens in allen Sprachen auf fehlende Glyphen prüfen. |
| `VJavaEditorScreen` | `final class` | `#2786`/`#2775`: Skript-Editor im Studio (Shift+F6) mit ICU-Vorschlägen. |
| `ModLocLayering` | `final class` | `#2762`: Ladereihenfolge der Übersetzungen aus Spiel, DLCs und Mods. |
| `PortableLqaPack` | `final class` | `#2763`: Lektoratspaket als einzelne HTML-Datei. |
| `LocalizationWorkspace` | `final class` | Zeilen, Vorschläge, Hinweise und Speichern der Übersetzungs-Ansicht. |
| `TokenDiff` | `final class` | `#2755`: Unterschied auf Wort- und Zeichenebene. |
| `RenameLocKey` | `final class` | `#2793`: UI-String-Schlüssel projektweit umbenennen. |
| `BackTranslationAudit` | `final class` | `#2684`: Prüfung über gelieferte Rückübersetzung. |
| `SubtitleExporter` | `final class` | `#2688`: SRT, VTT, ASS. |
| `SubtitleReadabilityCheck` | `final class` | `#2690`: Zeilen- und Tempogrenzen. |
| `TmConcordanceIndex` | `final class` | `#2683`: Teilstringsuche im TM. |
| `TranslationWordCounter` | `final class` | `#2696`: Wortzählung je Trefferklasse. |
| `TranslationStatusStore` | `final class` | `#2687`: Status je Zeile, `status.tsv`. |
| `SheetSyncBridge` | CSV-Blatt (Sheets/Airtable) in beide Richtungen mit `tl/<lang>/sheet.vjava` (`#2681`) |
| `RemoteLocSyncCli` | Quelltexte nach Weblate, geprüfte Übersetzungen zurück (`#2680`) |
| `HiddenCharSanitizer`, `ArbBridge`, `WidgetBudgetPolicy` | unsichtbare Zeichen/NFC, ARB-Brücke, Textbudget je Widget |
| `FontLicenseAuditor`, `VoiceSubtitleCoverage`, `SubtitleRetimer`, `TabularAligner` | Schriftlizenz, Aufnahmen ohne Übersetzung, Untertitel verschieben, Dezimalausrichtung |
| `PseudoLocScreenCheck` | `final class` | `#2644`: Gradle-Task `pseudoLocScreenCheck`, alle Screens mit Pseudotext gegen eine Basisliste. |
| `PoProjectExchange` | `final class` | `#2645`: `.vjava`-Projekt ↔ PO-Einträge mit `msgctxt` und Pluralformen. |
| `LocalizationTextChecks` | `final class` | `#2675`–`#2678`, `#2711`: Lokalisierungs-Lints, von `VJavaLinter` aufgerufen. |
| `JfrAllocationProfilerGate` (+ `Report`, `AllocGateBoundary`) | `final class` / `record` / `final class` | Kapitel 12 (`#3252`): JFR-Allocation-Profiler-Gate für den Render-Loop (`< 1 KB/Frame` über 1.000 Frames; Gradle-Task `jfrAllocGate`). |
| `DrawCallBatchBenchmark` (+ `Report`) | `final class` / `record` | Kapitel 12 (`#3254`): Draw-Call-Batching-Effizienz-Benchmark für `MultiDrawIndirectBatcher` und `DynamicTextureAtlas` (`<= 12` Draw-Calls; Gradle-Task `drawCallBenchmark`). |
| `FontAtlasBenchmark` (+ `Report`) | `final class` / `record` | Kapitel 12 (`#3255`): Font-Atlas-Glyph-Cache-Benchmark unter Multi-Script-Last (`> 98 %` Trefferrate; Gradle-Task `fontAtlasBenchmark`). |
| `ColdBootTimerGate` (+ `Report`) | `final class` / `record` | Kapitel 12 (`#3260`): Cold-Boot- und Time-to-First-Frame-Timer-Gate (`< 1.200 ms`; Gradle-Task `coldBootGate`). |
| `UiLayoutAuditGate` (+ `Resolution`, `FindingKind`, `Finding`, `Report`) | `final class` / `record`s / `enum` | Kapitel 12 (`#3261`): UI-Layout-Overlap- und Text-Truncation-Detektor über 720p/1080p/4K/Ultrawide und 5 Sprachen (Gradle-Task `uiLayoutAudit`). |
| `TimelineMemoryProfiler` | `final class` | Memory per save and variable in folded-stack format (`#2324`). |
| `TimelinePosterExporter` | `final class` | Save tree as SVG and PDF poster (`#2366`). |

## Öffentliche API-Signaturen

### `ProjectTemplateGenerator`
```java
public final class ProjectTemplateGenerator {
    public static Path generate(Path targetDir) throws IOException
    public static Path generate(Path targetDir, String title, String renderMode) throws IOException
}
```

### `VJavaLinter`
```java
public final class VJavaLinter {
    public enum Severity { ERROR, WARNING }
    public record LintIssue(Severity severity, String code, String message, String sourceFile, int lineNumber) {}
    public record LintReport(List<LintIssue> issues, int errorCount, int warningCount) {
        public boolean isClean()
        public boolean hasErrors()
    }

    public static LintReport lint(Path projectDir)                     // inkl. CASE_COLLISION-Prüfung der Projektdateien
    public static LintReport lint(VJavaAst.ProjectAst project)
    public static List<LintIssue> caseCollisionIssues(Collection<String> projectRelativePaths)   // #5433
    public static LintReport withCaseCollisionChecks(LintReport base, Path projectRoot)         // #5433, Studio-Refresh
}
```

### `VpakArchiver`
```java
public final class VpakArchiver {
    public static final String MAGIC = "VPAK";
    public static final int FORMAT_VERSION = 1;

    public record VpakEntryInfo(String path, long uncompressedSize, long compressedSize, long crc32) {}

    public static List<VpakEntryInfo> pack(Path projectDir, Path outputVpak) throws IOException
    public static VpakArchive open(Path vpakFile) throws IOException

    public static final class VpakArchive implements AutoCloseable {
        public List<VpakEntryInfo> listEntries()
        public boolean contains(String path)
        public byte[] readEntry(String path) throws IOException
        public void extractAll(Path targetDir) throws IOException
        @Override public void close() throws IOException
    }
}
```

### `VJavaToJava`, `ClassObfuscator`
```java
public final class VJavaToJava {
    public static Map<String, String> generate(Path projectDir, boolean encryptStrings, boolean stripJava);
    public static int write(Map<String, String> sources, Path output) throws IOException;
}
public final class ClassObfuscator {
    public static Result obfuscate(Map<String, byte[]> classes, Set<String> keep, ClassLoader external);
}
```

### `StandaloneBuilder`
```java
public final class StandaloneBuilder {
    public record BuildResult(
            Path outputDir,
            Path vpakFile,
            Path standaloneJar,
            Path launcherScript,
            Path packagingDescriptor,
            int packagedEntries
    ) {}

    public static BuildResult build(Path projectDir, Path outputDir, Path optionalStandaloneJar) throws IOException
}
```

### `LiveDirectorOverlay`
```java
public class LiveDirectorOverlay extends Screen {
    public static final String SCREEN_NAME = "live_director";

    public LiveDirectorOverlay(ScriptSession session)
    public LiveDirectorOverlay(ScriptSession session, ScreenManager screenManager)

    public boolean toggle()
    @Override public Screen setVisible(boolean visible)
    @Override public void onShow()
    @Override public boolean triggerKeyBindings(int key, int mods)
    public void refreshFromStage()
    public void selectSprite(String tag)
    public boolean commitCurrentSpriteEdit(String tag)
    public static boolean updateShowLineInScript(Path vjavaFile, int oneBasedLine, String tag, List<String> attributes, String positionExpr)

    public ScriptSession getSession() / public void setSession(ScriptSession session)
    public String getSelectedSpriteTag()
    public WindowBox getPanelBox()
    public Slider getXposSlider() / getYposSlider() / getZoomSlider() / getAlphaSlider()
    public TextInput getAttributesInput()
    public TextButton getApplyButton() / getRefreshButton()
    public TextWidget getStatusLabel()
    public List<TextButton> getSpriteButtons()
}
```

### `DeveloperInspectors`
```java
public class DeveloperInspectors extends Screen {
    public static final String SCREEN_NAME = "developer_inspectors";

    public record StyleInspectionResult(
            String screenName, String nodeClass, String nodeId, Rect2f bounds,
            String backgroundColorHex, String borderColorHex, float borderThickness, float cornerRadius,
            boolean visible, boolean enabled, boolean hovered, boolean focused
    ) {
        public String formatReport()
    }
    public record PickedCoordinate(float x, float y, float normalizedX, float normalizedY, String xposYposSnippet, String alignSnippet) {}
    public record ConsoleExecutionResult(boolean success, String code, String output, String errorMessage) {}

    public DeveloperInspectors(ScriptSession session)
    public DeveloperInspectors(ScriptSession session, ScreenManager screenManager)

    @Override public boolean triggerKeyBindings(int key, int mods)
    @Override public void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager, double elapsedSeconds)

    public ScriptSession triggerLiveReload()
    public ScriptSession triggerLiveReload(ScriptSession currentSession)

    public boolean toggleStyleInspector() / public void setStyleInspectorActive(boolean active) / public boolean isStyleInspectorActive()
    public StyleInspectionResult inspectAt(float lx, float ly) / public StyleInspectionResult getLastInspectedStyle()

    public boolean toggleCoordinatePicker() / public void setCoordinatePickerActive(boolean active) / public boolean isCoordinatePickerActive()
    public void updateCursorPosition(float lx, float ly)
    public PickedCoordinate pickCoordinate(float lx, float ly) / public PickedCoordinate pickCurrentCoordinate()
    public List<PickedCoordinate> getPickedHistory() / public void clearPickedHistory()
    public static String formatPosSnippet(float lx, float ly)
    public static String formatAlignSnippet(float nx, float ny)

    public boolean toggleConsole() / public void setConsoleActive(boolean active) / public boolean isConsoleActive()
    public ConsoleExecutionResult executeConsoleSnippet(String code)
    public ConsoleExecutionResult executeConsoleSnippet(ScriptSession targetSession, String code)
    public List<String> getConsoleLog() / public void clearConsoleLog()

    public void warpToLabel(String labelName) / public void warpToLabel(ScriptSession targetSession, String labelName)
    public List<String> getAvailableLabels()

    public ScriptSession getSession() / public void setSession(ScriptSession session)
    public void setLinkedDirector(LiveDirectorOverlay linkedDirector)
    public void setOnLiveReload(Consumer<ScriptSession> onLiveReload)
    public float getCursorX() / getCursorY() / getNormalizedX() / getNormalizedY()
    public WindowBox getStyleInspectorBox() / getCoordinatePickerBox() / getConsoleBox()
    public TextInput getConsoleInput() / getWarpLabelInput()
    public TextButton getConsoleExecuteButton() / getWarpButton() / getReloadButton()
}
```

### `StudioWindowController`
```java
public final class StudioWindowController implements StudioBridge {
    public StudioWindowController()
    @Override public void init(EngineAPI api, long studioWindowHandle, long gameWindowHandle)
    @Override public void update(double dt)
    @Override public void render(int windowWidth, int windowHeight)
    @Override public void onReload()
    @Override public void dispose()

    public Path generateStarterProject(Path targetDir, String title, String renderMode)
    public VJavaLinter.LintReport runLint()
    public RenderMode switchRenderMode(RenderMode targetMode)
    public StandaloneBuilder.BuildResult exportStandalone(Path outputDir, Path optionalStandaloneJar)
    public void refreshInspectors()

    public VJavaAst.ProjectAst getLastScannedAst()
    public VJavaLinter.LintReport getLastLintReport()
    public StandaloneBuilder.BuildResult getLastExportResult()
    public long getStudioWindowHandle() / public long getGameWindowHandle()
    public boolean isGlReady() / public boolean isDisposed()
    public ScreenManager getStudioScreenManager()
}
```


### Erweiterungen Studio Main Menu & Template-Vorlagen (`StudioWindowController`, `ProjectTemplateGenerator`, `VJavaLinter`)
- `ProjectTemplateGenerator.TemplateType { FULL_DEMO, STARTER, MINIMAL, ACTION_ADVENTURE_2D }`:
  - `FULL_DEMO`: Standard im Studio-Hub / „Neues Projekt“-Button; enthält `template_main_menu` (inkl. `EngineVersion`), `template_save_screen`, `template_load_screen`, `template_preferences_screen`, verzweigte Story, DE/EN-Übersetzung sowie spielbare `wasd_arena` (`player.png`, `goal_star.png`, `chime.wav`) mit `0 Errors, 0 Warnings`.
  - `STARTER`: Kompakte klassische Starter-Vorlage (Default für abwärtskompatible `generate(Path)`-Signaturen).
  - `MINIMAL`: Schlankes Grundgerüst.
  - `ACTION_ADVENTURE_2D`: Begehbare 2D-Räume mit Plattformen, NPCs, Dialogzonen (`on_collide`) und Schlüssel-Rätsel mit `0 Errors, 0 Warnings`.
- `StudioWindowController`:
  - `StudioView { MAIN_MENU, WORKSPACE }` (`MAIN_MENU_SCREEN_NAME = "studio_main_menu"`, `WORKSPACE_SCREEN_NAME = "studio_workspace"`).
  - Neue Methoden: `createNewProject(Path, String, TemplateType)`, `openProject(Path)`, `openRecentProject(int)`, `getRecentProjectButtons()`, `getLivePreviewReloadCount()`, `setWorkspaceStateFile(Path)`, `getWorkspaceStateFile()`, `saveWorkspaceState()`, `getWorkspaceState()`, `showMainMenu()`, `showWorkspace()`, `getActiveView()`, `getSelectedTemplateType()`, `setSelectedTemplateType(TemplateType)`, `getEngineVersionBanner()`, `getActiveProjectVersion()`, `getActiveProjectRoot()`, `getRecentProjects()`, `getStudioInput()`, `undockPanel(...)`, `redockPanel(...)`, `getUndockedWindowManager()`.
- `StudioWorkspaceState`:
  - Persistenz unter `~/.kagayaki/studio.json` (`defaultPersistencePath()`, `DEFAULT_TEMPLATE_TYPE = "FULL_DEMO"`, `getSelectedTemplateType()` / `setSelectedTemplateType(String)`).
- `VJavaLinter`: Prüft zusätzlich `OnCollideStatement` (`MISSING_COLLIDE_TARGET`), `MoveStatement` (`INVALID_MOVE_DURATION`, `UNKNOWN_EASING`), `WasdInitStatement` (`INVALID_WASD_SPEED`, `INVALID_WASD_BOUNDS`) und `PhysicsInitStatement` (`INVALID_PHYSICS_CONFIG`).

### Wave P2-4 3D-Studio-Werkzeuge & Template
- `Studio3DInspectorService`: Studio-exklusiver 3D-Inspektor (`GizmoAxis { X, Y, Z }`, `CameraSnapshot`, `PropDragResult`, `DebugLine3D`, `inspectCamera`, `applyCameraEdit`, `dragNodeAlongAxis`, `updateNodeMaterial`, `exportMaterialsJson`, `buildNavPathLines`).
- `ProjectTemplateGenerator.TemplateType.HYBRID_3D_EXPLORATION`: Generiert 3D-Erkundungs-Projekt (`renderMode = "3D"`, `hall.obj`/`hall.mtl`/`pillar.obj`, `bg_hall_2d.png`, `WASD3D`, Material & Nebel).
- `VJavaLinter`: Prüft `Scene3DStatement` und `Spawn3DStatement` auf `MISSING_ASSET` sowie `.obj`/`.glb`-Meshes > 100.000 Vertices auf `HIGH_POLY_MESH`-Warnung; prüft Audio-Referenzen zusätzlich auf `UNSUPPORTED_AUDIO_FORMAT` und `NEGATIVE_FADE_DURATION`.

### P0-Welle 5: `VpakVfsSource`, `TargetTriple`, `BuildModule`, `TargetBuildPlanner` (#5424, #5426)
```java
public final class VpakVfsSource implements VfsSource, AutoCloseable {
    public VpakVfsSource(Path archivePath) throws IOException
    public VpakVfsSource(Path archivePath, String decryptionKey) throws IOException
}
public record TargetTriple(Os os, Arch arch) {
    public enum Os { MACOS, LINUX, WINDOWS, WEB, ANDROID }
    public enum Arch { AARCH64, X86_64, WASM32, ARM64 }
    public static TargetTriple parse(String text)       // "<os>-<arch>", validiert die Kombination
    public String id()
    public boolean isWeb()
    public Optional<String> nativesClassifier()         // natives-macos-arm64 … / jniLibs/arm64-v8a / leer (Web)
    public Class<? extends RenderDevice> renderBackend()
    public ShaderDialect shaderDialect()
    public Set<BuildModule> modules()
}
public enum BuildModule { ENGINE_CORE, SCRIPT_RUNTIME, JAVA_BLOCK_COMPILER, RENDER_GL33, RENDER_GLES3, RENDER_WEBGL2,
    LWJGL_GLFW, LWJGL_OPENGL, LWJGL_OPENAL, LWJGL_STB, AUDIO_WEBAUDIO, AUDIO_AAUDIO, VFS_HTTP, VFS_VPAK,
    STUDIO_TOOLS, GIT_CLI;
    public Set<TargetTriple.Os> supportedOs(); public boolean supports(TargetTriple triple); public String id() }
public final class TargetBuildPlanner {
    public static final String PLAN_FILE = "build-plan.properties";
    public record Plan(TargetTriple target, List<BuildModule> modules, Optional<String> natives,
                       String renderBackend, ShaderDialect shaderDialect) { public String toProperties() }
    public static Plan plan(TargetTriple target)
    public static Path writePlan(TargetTriple target, Path outputRoot) throws IOException
    public static void main(String[] args) throws IOException   // <triple> <outputRoot>
}
```
Gradle: `./gradlew buildTarget -Ptarget=web-wasm32` → `build/targets/web-wasm32/build-plan.properties`
(nur Web-kompatible Module: `engine-core`, `script-runtime`, `render-webgl2`, `audio-webaudio`, `vfs-http`).

### P0-Welle 7: `KagayakiIr` (KIR, #5227)
```java
public final class KagayakiIr {
    public static final String FORMAT_VERSION = "1";
    public enum Type { INT, FLOAT, BOOL, VOID }
    public enum Opcode { ADD, SUB, MUL, DIV, REM, CMP_EQ, CMP_NE, CMP_LT, CMP_LE, CMP_GT, CMP_GE, NEG, NOT, CALL, BUILTIN, PHI }
    public record Anchor(String file, int line, int column)
    public sealed interface Operand permits ValueRef, IntConst, FloatConst, BoolConst
    public record Instruction(int result, Type type, Opcode opcode, String callee, List<Operand> operands, List<PhiInput> incoming, Anchor anchor)
    public sealed interface Terminator permits Jump, Branch, Return { Anchor anchor(); List<Integer> successors(); }
    public record Block(int id, List<Integer> predecessors, List<Instruction> instructions, Terminator terminator)
    public record Function(String name, List<Param> params, Type returnType, Anchor anchor, List<Block> blocks)
    public record Module(String name, String sourceFile, List<Function> functions) { public Function function(String name) }
    public static Module lower(VJavaTypeChecker.Result checked, String module)
    public static Function lower(VJavaSsaIr.Function fn, String sourceFile, VJavaCoreAst.Pos declPos)
    public static String print(Module module)
    public static Module parse(String text)          // KirParseException mit Zeile
    public static List<String> verify(Module module) // Invarianten: SSA, Kanten = Vorgänger, Phi-Eingänge, Typen
}
```
Beispiel:
```
kir 1
module bench "bench.vjava"

fn fib(%0: int) -> int @2:1 {
b0:
  %1: bool = cmp.lt %0, int 2 @3:10
  br %1, b1, b2 @3:5
b1: preds(b0)
  ret %0 @4:9
...
}
```
Garantie: `parse(print(m)).equals(m)` und `print(parse(t)).equals(t)`; Anker ohne Datei beziehen sich auf die Modul-Quelldatei.

### P0-Welle 10: `FontSubsetterService` (#2626), `Xliff21Bridge` (#2627)
```java
public final class FontSubsetterService {
    public static final String DEFAULT_UI_CHARSET;
    public record SubsetResult(Path source, Path target, long originalBytes, long subsetBytes, int originalGlyphs, int subsetGlyphs,
                               SortedSet<Integer> covered, SortedSet<Integer> missing, boolean subsetApplied) { public double reduction() }
    public record SubsetFont(byte[] fontBytes, SubsetResult result)
    public SortedSet<Integer> collectProjectCodepoints(Path projectRoot) throws IOException
    public List<SubsetResult> subsetProjectFonts(Path projectRoot, Path outputRoot, String extraCharacters) throws IOException
    public SubsetFont subset(byte[] fontBytes, Set<Integer> codepoints)
}

public final class Xliff21Bridge {
    public static final String NAMESPACE = "urn:oasis:names:tc:xliff:document:2.0", VERSION = "2.1";
    public enum SegmentState { INITIAL, TRANSLATED, REVIEWED, FINAL; String xmlName(); static SegmentState fromXml(String) }
    public record Note(String category, String text)
    public record Unit(String id, String file, List<Note> notes, String source, String target, SegmentState state) { Unit withTarget(String, SegmentState) }
    public List<Unit> collectUnits(VJavaAst.ProjectAst project)
    public String export(List<Unit> units, String sourceLanguage, String targetLanguage)
    public List<Unit> importXliff(String xml) throws IOException     // unbekannte dataRef/DOCTYPE → IOException
    public static List<String> extractTags(String text)
    public static List<String> validateTags(Unit unit)
    public String toTranslateStringsBlock(List<Unit> units, String language)
}
```

### P0-Welle 15: World-Editor (`WorldEditorScene`, `WorldEditDelta`, `WorldEditCommandStack`, `WorldEditorViewport`, #3827)
```java
public final class WorldEditorScene {
    public record EditorEntity(long id, String name, double x, double y, double z, float yaw)
    public WorldEditorScene(TileLayerStack tiles, TerrainHeightmap heightmap)
    public TileLayerStack tiles(); public TerrainHeightmap heightmap()
    public EditorEntity entity(long id); public Collection<EditorEntity> entities(); public long allocateEntityId()
    public void putEntity(EditorEntity e); public EditorEntity removeEntity(long id)   // ohne History
    public long contentHash()
}

public sealed interface WorldEditDelta {
    void apply(WorldEditorScene scene); void revert(WorldEditorScene scene); long historyBytes();
    record TileRegion(int layer, int x, int y, int w, int h, short[] beforeIds, byte[] beforeFlags, short[] afterIds, byte[] afterFlags)
    record HeightRect(int x, int z, int w, int h, float[] before, float[] after)
    record EntityChange(long id, WorldEditorScene.EditorEntity before, WorldEditorScene.EditorEntity after)   // null = nicht vorhanden
}

public final class WorldEditCommandStack {
    public static final long DEFAULT_MAX_HISTORY_BYTES = 64 MB;
    public WorldEditCommandStack(WorldEditorScene scene[, long maxHistoryBytes])
    public WorldEditorScene scene()
    public void begin(String label); public boolean isOpen(); public void record(WorldEditDelta delta)
    public boolean commit(); public void rollback(); public boolean undo(); public boolean redo()
    public int undoSize(); public int redoSize(); public Optional<String> nextUndoLabel()
    public long historyBytes(); public long maxHistoryBytes()
}

public final class WorldEditorViewport {
    public WorldEditorViewport(WorldEditCommandStack history, int widthPx, int heightPx)
    public void setCamera(double worldCenterX, double worldCenterZ, double pixelsPerUnit)
    public void pan(double dxPx, double dyPx); public void zoomAt(double sx, double sy, double factor)
    public double worldX(double sx); public double worldZ(double sy); public double screenX(double wx); public double screenY(double wz)
    public double pixelsPerUnit()
    public void beginStroke(String label); public boolean endStroke(); public void cancelStroke()
    public int paintTiles(int layerIndex, double sx, double sy, int radiusTiles, int tileId, int tileFlags)
    public int sculpt(double sx, double sy, double radiusUnits, float amount)
    public long placeEntity(double sx, double sy, String name)
    public boolean moveEntity(long id, double sx, double sy); public boolean rotateEntity(long id, float yawDegrees)
    public boolean deleteEntity(long id)
}
```
Hinweis: Der Viewport ist reine, headless testbare Editor-Logik; die Anbindung an Fenster A (`StudioWindowController`,
Eingabe-Events, Zeichnen der Tilemap/Heightmap) steht noch aus.

### P0-Welle 19: Skelett-/Rig-Import (`SkeletonImporter`, #4827)
```java
public final class SkeletonImporter implements AssetImporter {
    public static final String ID = "kagayaki.skeleton.gltf-fbx", SKELETON_ARTIFACT = "skeleton.kskl", SKIN_ARTIFACT = "skin.kskw"
    public enum SourceFormat { GLTF, GLB, FBX_BINARY }
    public record SkinWeights(int vertexCount, int[] bones, float[] weights) { byte[] toBytes(); static SkinWeights fromBytes(byte[] d) }
    public record Options(float sampleRate, double unitScale /* 0 = automatisch */, int skin) { static Options defaults() }
    public record Result(SourceFormat format, SkeletonAsset skeleton, List<ClipAsset> clips, SkinWeights skin, float[] axisConversion)
    public static SourceFormat detect(byte[] source); public static Result importRig(byte[] source, Options options)
    public String id(); public int version(); public void importAsset(byte[] source, ImportSettings settings, ImportContext context)
}
```

### P0-Welle 21: vpak v3 (`VpakFrameCodec`, `ZstdFrameCodec`, `DeflateFrameCodec`, `VpakV3Writer`, `VpakV3Archive`, `VpakSeekableChannel`, #2824)
```java
public interface VpakFrameCodec {
    int id(); String name(); byte[] encodeFrame(byte[] src, int off, int len)
    int decodeFrame(byte[] frame, int off, int len, byte[] dst, int dstOff, int expected) throws IOException
}
public final class ZstdFrameCodec implements VpakFrameCodec {      // ID = 1, FRAME_MAGIC = 0xFD2FB528, MAX_BLOCK_SIZE = 128 KiB
    public static long xxh64(byte[] data, int off, int len, long seed)
}
public final class DeflateFrameCodec implements VpakFrameCodec {   // ID = 2
    public DeflateFrameCodec(); public DeflateFrameCodec(int level)
}
public final class VpakV3Writer implements AutoCloseable {          // FORMAT_VERSION = 3, DEFAULT_FRAME_SIZE = 128 KiB
    public record EntryInfo(String path, int codecId, int frameSize, long uncompressedSize, long dataOffset, long storedSize)
    public VpakV3Writer(Path output, VpakFrameCodec codec, int frameSize)
    public EntryInfo addEntry(String path, byte[] data); public EntryInfo addEntry(String path, InputStream source)
    public List<EntryInfo> entries(); public void close()
}
public final class VpakV3Archive implements VfsSource, AutoCloseable {
    public static VpakV3Archive open(Path file); public static VpakV3Archive open(Path file, List<VpakFrameCodec> extraCodecs)
    public static boolean isV3(Path file); public List<VpakV3Writer.EntryInfo> entries()
    public VpakSeekableChannel openSeekable(String path)   // + VfsSource: describe, exists, read, list
}
public final class VpakSeekableChannel implements SeekableByteChannel {
    public byte[] read(long offset, int length); public int read(long offset, byte[] dst, int dstOff, int length)
    public int frameIndex(long plainPosition); public int frameCount(); public long framesDecoded(); public long compressedBytesRead()
}
```
- Mit `ZstdFrameCodec` ist jeder Eintrag ein gültiger Zstd-Seekable-Stream (mit `zstd -d` geprüft). Zstd-Kompression
  (FSE/Huffman) ist nicht in reinem Java implementiert: der Encoder schreibt Raw-/RLE-Blöcke, entropiekodierte Blöcke
  brauchen einen nativen Codec unter ID 1. `VpakArchiver`/`VpakVfsSource`/`StandaloneBuilder` bleiben bei v1/v2.

### P0-Welle 21: `SemVer`, `ModDependencyResolver` (#2825)
```java
public final class SemVer {
    public record Version(int major, int minor, int patch, List<String> prerelease, String build) implements Comparable<Version> {
        static Version parse(String text); boolean isPrerelease(); int comparePrecedence(Version o) }
    public static final class Range { static Range parse(String text); boolean contains(Version v); String source() }
}
public final class ModDependencyResolver {
    public record ModRelease(String id, SemVer.Version version, Map<String, String> depends, Map<String, String> conflicts,
                             Map<String, String> provides) { static ModRelease of(String id, String version, Map<String, String> depends) }
    public sealed interface Result permits Solved, Unsolvable
    public record Solved(Map<String, SemVer.Version> selection, int decisions, int conflicts) implements Result
    public record Unsolvable(List<String> explanation) implements Result { String message() }
    public ModDependencyResolver(Collection<ModRelease> available)
    public Result resolve(Map<String, String> requirements)
}
```

### P0-Welle 21: `FastCdcChunker`, `BsDiff`, `VpakDeltaPatcher` (#2827)
```java
public final class FastCdcChunker {
    @FunctionalInterface public interface ChunkSink { void accept(long streamOffset, byte[] data, int off, int len) }
    public FastCdcChunker(int minSize, int avgSize, int maxSize); public static FastCdcChunker forArchives()
    public int maxSize(); public int cut(byte[] data, int off, int len); public long chunk(ReadableByteChannel source, ChunkSink sink)
}
public final class BsDiff {
    public static byte[] diff(byte[] oldData, byte[] newData); public static byte[] patch(byte[] oldData, byte[] patch)
}
public final class VpakDeltaPatcher {                               // MAGIC = "VPATCH01"
    public record PatchStats(long patchSize, int oldChunks, int newChunks, long copiedBytes, long literalBytes,
                             int copyOps, int bsdiffOps, int insertOps)
    public static PatchStats createPatch(Path oldFile, Path newFile, Path patchFile, FastCdcChunker chunker)
    public static byte[] applyPatch(Path oldFile, Path patchFile, Path target)   // SHA-256-verifiziert, ATOMIC_MOVE
    public static byte[] sha256(Path file)
}
```
- `applyPatch` erlaubt `target == oldFile` (In-place-Update); bei jedem Fehler bleibt das Ziel unverändert.

### P0-Welle 22: Fuzzing, SBOM/Reproducible Build, Bildregression, Mutation-Gate, signierte VPAKs (#3223–#3227)
```java
public final class DslFuzzer {                                     // MAX_INPUT_LENGTH = 4096
    public interface FeatureSink { void hit(String feature) }
    public interface FuzzTarget { String name(); void execute(String input, FeatureSink sink) throws Exception;
                                  boolean expected(Throwable failure); List<String> seeds() }
    public enum FindingKind { CRASH, TIMEOUT, OOM }
    public record Finding(String target, FindingKind kind, String signature, String minimizedInput)
    public record Report(String target, long executions, int features, int corpusSize, List<String> minimizedCorpus,
                         List<Finding> findings)
    public record Options(long seed, Duration budget, long maxExecutions, Duration inputTimeout)
    public static List<FuzzTarget> defaultTargets(); Report fuzz(FuzzTarget target, Options options)
    public static List<String> minimizeCorpus(Map<String, Set<String>> featuresByInput)
    public static void main(String[] args)                          // [Gesamtsekunden] [Saat]; Exit 1 bei Funden
}
public final class CycloneDxSbomGenerator {                        // SPEC_VERSION = "1.5"
    public record Component(String group, String name, String version, String classifier, String sha256, String license) {
        String purl(); boolean nativeLibrary() }
    public record LicensePolicy(Set<String> allowed) { static LicensePolicy permissive(); List<String> violations(List<Component>) }
    public static Component fromCacheJar(Path jar)
    public static String generate(String rootName, String rootVersion, List<Component> components, Instant timestamp)
    public static String generateSigned(..., Instant timestamp, PrivateKey privateKey, PublicKey publicKey)
    public static boolean verifySignature(String bomJson, PublicKey publicKey)
    public static Instant buildTimestamp(String sourceDateEpoch, Instant fallback); static String sha256(Path file)
    public static void main(String[] args)                          // <bom.json> <name> <version> [--key k --pub p] <jar>...
}
public final class ReproducibleBuildVerifier {                     // CONSTANT_ENTRY_TIME = 1980-02-01T00:00
    public record Report(String sha256A, String sha256B, List<String> differences) { boolean identical() }
    public static void writeReproducibleJar(Path classesDir, Path jar, String mainClass)
    public static Report compare(Path a, Path b)
}
public final class PngImageCodec {
    public record Image(int width, int height, byte[] rgba) { int channel(int x, int y, int channel) }
    public static byte[] encode(Image image); public static Image decode(byte[] png) throws IOException
}
public final class ImageRegressionHarness {                        // DEFAULT_SSIM_THRESHOLD = 0.995
    public record ReferenceScene(String name, int width, int height, RenderCommandBuffer commands)
    public record Comparison(String scene, double ssim, double threshold, boolean passed, PngImageCodec.Image heatmap,
                             Path actualFile, Path heatmapFile)
    public ImageRegressionHarness(RenderDevice device, Path goldenDir, Path outputDir, boolean updateGoldens, double threshold)
    public PngImageCodec.Image capture(ReferenceScene scene); Comparison check(ReferenceScene scene)
    public Comparison compare(String name, PngImageCodec.Image actual); Comparison verify(ReferenceScene scene) // AssertionError
    public static double ssim(Image a, Image b); static float[] ssimMap(Image a, Image b)
    public static Image heatmap(float[] ssimMap, int width, int height)
    public static List<ReferenceScene> referenceScenes(); static ReferenceScene sceneOpaque(float shiftNdc)
}
public final class MutationTestingGate {                           // OPERATOR_VERSION = "kagayaki-mutation-1"
    public enum Operator { CONDITIONALS_BOUNDARY, NEGATE_CONDITIONALS, MATH, LOGICAL, BOOLEAN_RETURN }
    public enum Status { KILLED, TIMED_OUT, SURVIVED, NON_VIABLE }
    public record Mutant(String id, Operator operator, int line, int offset, String original, String replacement) { String apply(String) }
    public record Target(String packageName, Path sourceFile, List<String> testClasses)
    public record TargetResult(Target target, Map<String, Status> statuses, List<Mutant> mutants, boolean cached) { long count(Status) }
    public record GateResult(Map<String, Double> killRatios, Map<String, Double> budgets, List<TargetResult> targets) {
        List<String> failingPackages(); int exitCode(); String describe() }
    public MutationTestingGate(Path mainClasses, String testRuntimeClasspath, String minionMainClass,
                               Duration timeoutPerMutant, Path workDir, Path cacheFile)
    public static List<Mutant> generateMutants(String source)
    public static List<Target> selectChanged(List<Target> targets, List<String> changedFiles)
    public static List<String> testsReferencing(Path testRoot, String simpleName)
    public GateResult run(List<Target> targets, Map<String, Double> budgets, int maxMutantsPerTarget)
}
// VpakV3Archive.openVerified(Path, PackageSignatureVerifier); VpakVfsSource.openVerified(Path, String, PackageSignatureVerifier)
```
- Gradle-Tasks: `fuzzDsl` (`-PfuzzSeconds`, `-PfuzzSeed`), `sbom` (`-PsbomSigningKey`/`-PsbomSigningPub`, DER),
  `mutationGate` (`-PmutationChanged=a,b`); `test` mit `-PskipMutationGate` und `-PfuzzTestSeconds`.
- Archive aller Gradle-Archiv-Tasks sind reproduzierbar (`preserveFileTimestamps = false`, `reproducibleFileOrder`,
  feste Rechte). Zielkonfiguration und Minion des Mutation-Gates liegen in `src/test/java/de/swfdtf/tools`
  (`MutationGateMain`, `MutationMinion`), da sie den JUnit-Launcher brauchen.
- Bildregression läuft headless über die Software-`RenderDevice`s; ein natives GPU-Backend wird über dieselbe
  Schnittstelle angebunden. Goldens neu schreiben: `-Dkagayaki.updateGoldens=true` im Test-JVM.

### P0-Welle 23: `AssetCatalogIndex` (#1227)
```java
public final class AssetCatalogIndex implements AutoCloseable {   // DATABASE_PATH = ".kagayaki/asset-catalog.db"
    public record AssetRecord(String path, long size, long modifiedNanos, String sha256,
                              AssetMetadataInspector.MediaType mediaType, Set<String> tags, int width, int height,
                              double durationSeconds, Set<String> references)
    public record ScanReport(int assetsScanned, int added, int modified, int removed, int hashed, int scriptsReparsed,
                             List<String> changedPaths, long elapsedNanos)
    public static AssetCatalogIndex open(Path projectRoot)
    public ScanReport scan(); CompletableFuture<ScanReport> scanInBackground(Executor executor)
    public Optional<AssetRecord> get(String path); List<AssetRecord> all(); int size()
    public void setTags(String path, Set<String> tags); List<AssetRecord> findByTag(String tag)
    public List<AssetRecord> unreferenced(); void close()
}
```
- Referenzen = String-Literale in `LINE`-/`JAVA_BLOCK`-Tokens, die wie ein Dateipfad aussehen (relativ zum Projekt
  oder zu `assets/`), Format `datei.vjava:zeile`; keine vollständige AST-Auflösung (z. B. `show eileen happy`).
- Binäre DB statt SQLite (keine neue Abhängigkeit).

### P0-Welle 24: Template-Manifest v2, Bots, Gate, Benchmarks (#3022, #3023, #3026, #3027)
```java
public record TemplateManifest(String schema, String id, String name, String engineMinVersion, String genre,
        List<String> modules, SortedMap<String, List<String>> inputMaps, AssetBudget assetBudgets, BotProfile bot) {
    public static final String FILE_NAME = "template.vjava.json", SCHEMA_ID = "kagayaki.template/v2";
    public record AssetBudget(long totalBytes, long textureBytes, long audioBytes, int maxFiles)
    public record BotProfile(long seed, int ticks)
    public String toJson() / Path writeTo(Path templateDir) / List<String> actionsWithPrefix(String prefix)
}
public final class TemplateManifestValidator {   // TMPL_SCHEMA_001 Pflichtfeld … 007 kein Objekt/falsches Schema
    public record Diagnostic(String code, String field, String message)
    public record Result(List<Diagnostic> diagnostics, Optional<TemplateManifest> manifest) { boolean valid(); boolean has(String code) }
    public static Result validate(String json) / Result validate(Path manifestFile) / Set<String> knownModules()
}
public final class OfficialTemplateCatalog {
    public static List<TemplateManifest> all() / TemplateManifest manifestFor(TemplateType type)
    public static Path materialize(TemplateType type, Path targetDir) throws IOException
}
public final class TemplateBotRunner {           // TICK_SECONDS = 1/60, CHECKPOINT_INTERVAL = 500
    public enum BotAction { MOVE, COMBAT, CARDS, DIALOGUE, GENRE }
    public record BotRun(String templateId, long seed, int ticks, String finalChecksum, List<String> checkpoints,
            SortedMap<String, Integer> actionCounts, int dialogueSteps, int choicesTaken, int scriptRestarts,
            List<String> errors, SortedMap<String, String> finalState, SortedMap<String, Object> variables,
            SaveSlotData.SavedScriptPosition scriptPosition)
    public BotRun run(Path templateDir, TemplateManifest manifest) / run(Path, TemplateManifest, long seed, int ticks)
}
public final class TemplateValidationGate {      // EXIT_TEMPLATE_DEFECT = 2, EXIT_USAGE = 1, GATE_TICKS = 1200
    public enum Stage { MANIFEST, LINT, ASSET_BUDGET, PLAYTHROUGH, VPAK_ROUNDTRIP, SAVE_LOAD }
    public record StageOutcome(Stage stage, boolean passed, String message)
    public record GateResult(Path template, List<StageOutcome> outcomes, Optional<Stage> failedStage) { boolean passed() }
    public GateResult validate(Path templateDir)
    public static List<Path> materializeOfficialTemplates(Path workDir) throws IOException
    public static int runCli(String[] args, PrintStream out) / static void main(String[] args)
}
public final class ShowcaseBenchmarkSuite {      // SCHEMA_ID = "kagayaki.benchmark/v1", DEFAULT_OUTPUT = build/reports/benchmark.json
    public interface GpuProbe { String source(); void drawCalls(int n); void allocate(long bytes);
                                long totalDrawCalls(); long vramDelta(); void reset(); }
    public static final class SimulatedGpuProbe implements GpuProbe   // source() = "headless-simulated"
    public interface ShowcaseScene { String id(); void setUp(GpuProbe g); void frame(int f, GpuProbe g); void tearDown(GpuProbe g); }
    public record FrameStats(double min, double avg, double p95, double p99, double max) { static FrameStats of(long[] nanos) }
    public ShowcaseBenchmarkSuite(List<ShowcaseScene> scenes, GpuProbe gpu)
    public static List<ShowcaseScene> defaultScenes()   // vn_dialogue, sprite_batch_2d, particles_cpu, genre_kernels
    public JsonObject run(int frames, int warmup) throws IOException
    public static List<String> validateReport(JsonObject report)
    public static boolean isRequested(String[] args) / static int runCli(String[] args, Path workingDir, PrintStream out)
}
```
- Gradle-Task `validateAllTemplates` (`-PtemplateDirs=a,b` für zusätzliche Vorlagen) prüft alle offiziellen Vorlagen
  in `build/template-validation/`; die Defekt-Fixture liegt unter `src/test/resources/templates/defekte_vorlage`.
- `Main --benchmark-suite [--frames N] [--warmup N] [--output pfad]` läuft headless ohne Fenster; Draw-Calls/VRAM
  sind headless simuliert (`gpuMetricsSource = "headless-simulated"`), Frame-Zeiten messen nur CPU-Arbeit.
- `template.vjava.json` wird nicht in `.vpak` gepackt (Packfilter: Deskriptor, `.vjava`, `assets/`, `tl/`).

### P1-Welle 49 (Teil A): Monitor, Asset-Tags, Desync-Bisector, TMX, Fuzzy, Glossar (#1246, #1251, #2246, #2638–#2640)
```java
public final class MemoryMonitor implements AutoCloseable {
    public record Sample(long nanos, SortedMap<String, Long> heapUsedByPool, long heapUsed, double allocationMbPerSecond,
            long gcCount, long gcPauseMillis, long textureBytes, long bufferBytes)
    public MemoryMonitor(VramTracker tracker, int capacity); public void start(long periodMillis); public Sample sample()
    public void addListener(Consumer<Sample> listener); public List<Sample> series(); public void close()
}
public final class AssetTagStore {
    public record Rule(String glob, String key, String value) { static Rule parse(String text) }
    public static AssetTagStore open(Path projectRoot); public void addRule(Rule rule); public List<Rule> rules()
    public void attach(AssetImportPipeline pipeline); public int onImport(Collection<String> paths)
    public void assign(Collection<String> paths, String key, String value); public void remove(Collection<String> paths, String key)
    public SortedMap<String, String> tags(String path); public List<String> find(String key, String value)
}
public final class DesyncBisector {
    public static final class ChecksumLog { void append(long stateHash); int size(); long checksum(int tick);
        void writeTo(OutputStream out); static ChecksumLog readFrom(InputStream in) }
    public record Result(OptionalLong firstDivergentTick, int steps)
    public static Result bisect(ChecksumLog left, ChecksumLog right)
}
public final class TmxMemoryStore {
    public sealed interface Part permits Text, Element
    public record Text(String value); public record Element(String name, Map<String, String> attributes, List<Part> content)
    public record Variant(Map<String, String> attributes, List<Element> metadata, List<Part> segment)
    public record Unit(Map<String, String> attributes, List<Element> metadata, List<Variant> variants)
    public TmxMemoryStore(String sourceLanguage); public void add(Unit unit); public List<Unit> units()
    public static TmxMemoryStore load(Path file); public void save(Path file); public static List<String> validate(Path file)
}
public final class TranslationFuzzyIndex {
    public enum Tier { IN_CONTEXT, EXACT, FUZZY, NO_MATCH }
    public record Suggestion(String source, String translation, String context, int score, Tier tier, String diff)
    public void add(String source, String translation, String context); public List<Suggestion> suggest(String query, String context, int limit)
}
public record TbxGlossary(List<Entry> entries) {   // records Term, LangSet, Entry
    public static TbxGlossary load(Path file); public static TbxGlossary parse(InputStream in)
}
public enum GlossaryStemmer {                     // GERMAN, ENGLISH
    public Set<String> validForms(String lemma, String plural, String gender); public Boolean attributeForm(String token, String lemma)
}
public final class GlossaryVerifier {
    public enum Kind { FORBIDDEN_SYNONYM, WRONG_INFLECTION }
    public record Finding(Kind kind, String found, int start, String entryId, String suggestion)
    public GlossaryVerifier(TbxGlossary glossary, String language); public List<Finding> verify(String text)
}
```

### P1-Welle 51 Agent B / Ausbau Starter-Templates (#3030, #3032, #3034, #3036, #3038, #3040)

`TURN_TACTICS` (`#3030`), `DETECTIVE_BOARD` (`#3032`), `ACTION_PLATFORMER_2D` (`#3034`), `COOP_LOCAL_ONLINE` (`#3036`), `CARD_DECKBUILDER` (`#3038`) und `FARMING_LIFE_SIM` (`#3040`) sind als vollwertige `TemplateType`-Einträge im `ProjectTemplateGenerator`, `OfficialTemplateCatalog`, `StudioWindowController` und `UserTemplateRepository` verdrahtet.

- `TopDownRpgStarter` (`#3028`, `#3052`, `#3053`, `#3054`): begehbares Dorf + Gewölbe mit Mehr-Ebenen-Tilemaps, `createWorldMap(StateStore)` (`WorldInteractableMap` für Gewölbe-Truhe, Hebel, Miniboss), `createDungeonBattle` / `stepDungeonBattle` (`RpgTurnBattleSystem` mit Elementar-Schwächen im `main.vjava`-Menü) sowie `defaultHeroBaseline` / `defaultBalanceFloors` für `RpgBalancePreview` im Studio.
- `TurnTacticsStarter` (`#3030`, `#3055`, `#3056`, `#3057`): 12×12-Feld, Höhenbänder (Aufstieg max. 1), 3 `HeroClass` (KNIGHT/ARCHER/MAGE), Aktionspunkte, `TacticalMoveHistory`-Bewegungs-Undo (`moveHero`/`undoLastHeroMove`/`attackWithHero`), `TacticalLineOfSight`-Deckung & Flankenbonus (`createLineOfSight`), Gegner-KI über `TacticalUtilityAi`, `Session` (`playRound`, `syncToStage`, `solver`), `createGridSolver()`, `write(root, title)` und `playTutorial()` → `Battle(rounds, winner, heroesAlive, enemiesAlive, deadlock)`.
- `DetectiveBoardStarter` (`#3032`, `#3058`, `#3059`, `#3060`): 10 Beweisstücke, Tatort-Hotspots, 3 Verhörszenen mit Alibi und Pinnwand über `EvidenceBoardGraph`; `createCaseBoard(state, labelHook)`, `openCaseBoard`, `createBoardLinkController()` (`BoardLinkController`), `createAlibiValidator()` (`AlibiTimelineValidator`), `verifyGeneratedCase(Path)` (`DetectiveCaseVerifier`), `write(root, title)` und `solve()` → `Result(accused, solved, ending, presented, credibility, labels)`.
- `ActionPlatformerStarter` (`#3034`, `#3061`, `#3062`, `#3063`): Side-Scrolling-Level mit 3 `EnemyType`s (`PATROL_SLIME`, `FLYING_BAT`, `GUARD_KNIGHT`), Checkpoints, Sammelobjekten, beweglichen Plattformen, Endgegner-Raum (`write(root, title)`), `LevelSimulation` (`createLevelSimulation()` mit `PlatformerAbilities`, `OneWayTileCollider` und `CombatJuiceController`), `applyHazardContact(StateStore, double, double)` im Skript, Bot-Lauf und reproduzierbares `replay(List<Boolean>)` → `Run(x, y, frames, fell, passagesCleared, jumps)`.
- `CoopGateStarter` (`#3036`, `#3064`, `#3065`, `#3066`): Zwei-Spieler-Koop-Schalterlevel mit `Mode` (`LOCAL_SPLITSCREEN` über `CoopSplitScreenDirector`, `LOOPBACK_ONLINE` über `CoopLobbySubsystem` + `Server`/`Client`/`Snapshot`), `Session` (`fromState`, `advanceTicks`, `syncToStage`, `adaptiveCamera()` über `AdaptiveCoopCamera`, `lobbyScreen()` über `CoopLobbyScreen`, `netSync()` über `CoopNetSync`), `write(root, title)` und `run()` → `Result(gateOpenTick, lobbyState, clientsAgree)`.
- `CardDeckbuilderStarter` (`#3038`, `#3067`, `#3068`, `#3069`): 18-Karten-Startdeck, Lauf mit 3 Begegnungen, prozeduraler Pfadkarte (`generateRunMap` / `DeckMapGenerator`), Kartenshop/Rast mit Relikten & Karten-Upgrades (`createStarterRelicBus` / `RelicEventBus`), Gegner-Intent-Vorschau (`createEncounterIntentPredictor` / `EnemyIntentPredictor`) und Boss über `CardCombatEngine`, `RunSession` (`fromState`, `buyShopCard`, `leaveShop`, `restAtCamp`, `upgradeCardInDeck`, `previewNextEnemyIntent`, `fightCurrentEncounter`, `syncToStage`), `write(root, title)` und `playRun(seed)` → `RunResult(outcome, combatsWon, turns, heroHp, deckSize)`.
- `FarmLifeSimStarter` (`#3040`): 24 Felder über `FarmSimClock`, 3 Saatgutsorten, Gießkanne (Ausdauer), Versandkiste, `Wallet`-Erlös und 2 NPC-Tagespläne (`NpcScheduleEntry`, `npcIds`, `npcSchedule`, `currentNpcSchedule`, `npcLocation`), `Session` (`fromState`, `plantStarterPlotLayout`, `waterManagedPlots`, `advanceDayPart`, `endDay`, `harvestAndShip`, `syncToStage`), `write(root, title)`; `harvestRipe()`, `shipBox()`, `balance()`.
- Tests: `TurnTacticsStarterTest`, `DetectiveBoardStarterTest`, `ActionPlatformerStarterTest`, `CoopGateStarterTest`, `CardDeckbuilderStarterTest`, `FarmLifeSimStarterTest`.

### P1-Welle 50 Agent B: `PatchChainPlanner`, `ModLockFile`, `DeterministicJarWriter` (#2834, #2842, #2843)

- `PatchChainPlanner.plan(Collection<Edge>, String from, String to)` → `Optional<Plan>` (`Plan(versions, totalBytes)`, `hops()`).
- `ModLockFile.lock(versions, dependencies, jars)`, `toJson`/`fromJson`, `verify(lock, jars)`, `loadVerified(lock, jars, initializer)`.
- `DeterministicJarWriter.write(Path, Map<String, byte[]>, epochSeconds)`, `sourceDateEpoch(String, long)`.

### P1-Welle 52 Agent B: `SecretScanner`, `DocSnippetVerifier` (#3238, #3240)

- `SecretScanner` (`final class`, Single-File-lauffähig): `scan(source, text)` → `List<Finding>`, `run(args, stdin, out)` → Exit-Code `0`/`1`; Hook `scripts/hooks/pre-push` (nicht automatisch installiert).
- `DocSnippetVerifier` (`final class`): `verifyAll(docsDir)` → `Result(checked, skipped, failures)`, `extract(markdown)`; Gradle-Task `verifyDocSnippets` (Teil von `check`). Fragmente werden per `<!-- verify: skip ... -->` übersprungen.

### P1-Welle 52 Agent A: Onboarding, Vorlagen-Goldens, Template-Migration, Performance-Gate (#3045, #3046, #3050, #3051, #3231, #3232)

- `StudioTutorialOverlay` (`#3045`, `extends UiNode`): Onboarding-Coach. `Panel { EDITOR, SCENE_CANVAS, INSPECTOR }`, `StudioEventType`,
  `StudioEvent(type, target)`, `Step`, `Lesson`; `bindPanel`, `layout(Rect2f)` (Markierung = Panel ± 4 px, auf die Overlay-Fläche begrenzt),
  `start`/`resume(Lesson)`, `onStudioEvent` (nur das erwartete Ereignis schaltet weiter), `isCompleted`, `markerBounds`,
  `firstSceneLesson()`. Fortschritt atomar als `kagayaki.tutorial-progress/v1`-JSON. Noch **nicht** an den `StudioWindowController`
  angeschlossen (das Studio muss `onStudioEvent`/`bindPanel` aufrufen).
- `TutorialExerciseChecker` (`#3046`): `.vjava` → `VJavaParser` → AST-Prädikate (`menuWithAtLeast(n)`, `jumpToExistingLabel()`,
  `everyMenuOptionJumps()`); `Exercise`/`Check`/`Report`/`CheckResult`; `menuAndJumpExercise()`; Syntaxfehler → `Report(parsed=false)`.
- `TemplateFrameRenderer` (`#3050`): deterministischer CPU-Renderer (640×360, Ganzzahlmathe, Pseudo-Glyphen statt Schrift) für
  Startscreen (`template_main_menu` oder eingebautes `MainMenuScreen`) und erste Gameplay-Szene (`SceneGraph`, Dialogbox/Menü,
  `*hud*`-Screens); `render(Path)` → `Frames`. Goldens: `src/test/resources/golden/templates`, aktualisieren mit
  `KAGAYAKI_UPDATE_GOLDENS=1` (Test `TemplateVisualGoldenTest`).
- `TemplateProjectMigrator` (`#3051`, Gradle `migrateTemplateProject -PtemplateProject=<dir>`): v1-Manifest
  (`kagayaki.template/v1`) → v2, eingebaute Skriptregeln (`goto`→`jump`, `choice:`→`menu:`) plus `migrationRules` des Manifests
  (Regex, `files` muss auf `.vjava` enden, Muster ≤ 200 Zeichen, 2 s Zeitbudget), Backup `<projekt>.backup-v1[-N]`, nichts wird
  vor Validierung geschrieben (`Rule`, `Report`, `migrate`, `runCli`).
- `PerformanceBudgetGate` (`#3231`, `#3232`): liest das JMH-JSON (`./gradlew jmh` → `build/reports/jmh/profile.json`, `-prof gc`),
  `varianceViolations` (relative Standardabweichung der Iterationswerte < 3 %), `compare` gegen `perf/baseline.json`
  (> 5 % Zeit/Durchsatz oder Allokation = Fehler, Exit-Code 2; fremde Umgebung wird übersprungen, `--strict` erzwingt);
  Gradle `jmh`, `jmhVariance`, `perfGate`, `perfBaseline`. Benchmarks: `src/jmh/java/de/swfdtf/tools/EngineHotPathBenchmark`.
- Tests: `StudioTutorialOverlayTest`, `TutorialExerciseCheckerTest`, `TemplateVisualGoldenTest`, `TemplateProjectMigratorTest`,
  `PerformanceBudgetGateTest`.

### P1-Welle 53 Agent B: Story-Analysen, Routen-Wortzahl, Trace-Coverage, Socket-Snap (#3848, #4228, #4229, #4236, #4237)
```java
public final class StoryReachabilityAnalyzer {
    public static List<Diagnostic> analyze(StoryGraph graph, String entryKey)   // NAR001, NAR002, NAR003
    public record Diagnostic(String code, String nodeKey, String message)
}
public final class StoryGuardSatisfiability {
    public static List<StoryReachabilityAnalyzer.Diagnostic> analyze(StoryGraph graph, String entryKey)  // NAR004_UNSAT_GUARD
    public static boolean isUnsatisfiable(ConditionGuard guard)
}
public final class StoryRouteWordCounter {
    public Report analyze(StoryGraph graph, String entryKey, Map<String, Integer> wordsByNodeKey, Set<String> endingKeys)
    public String toJson(Report report)
    public record Report(String entryKey, List<EndingStats> endings)
    public record EndingStats(String endingKey, int routeCount, int minWords, int maxWords, int medianWords)
}
public final class KgyTraceCoverageAnalyzer {
    public static Report analyze(StoryGraph graph, Collection<String> traces)   // Format: "N <id>", "E <id>", "#"-Kommentare
    public record Report(int nodeCount, int coveredNodes, double nodePercent, int edgeCount, int coveredEdges,
            double edgePercent, int choiceCount, int coveredChoices, double choicePercent, List<Integer> uncoveredChoiceIds)
}
public final class ModularSocketSnapper {
    public static Prefab snapSocket(Prefab moving, Socket movingSocket, Prefab fixed, Socket fixedSocket)
    public static float socketDeviation(Prefab a, Socket sa, Prefab b, Socket sb)
    public static Point rotateY(Point p, int quarterTurns)
    public static float snapToGrid(float value, float step)
    public static float snapAngle(float degrees, int increment)
    public static Point snapToVertex(Point point, float[] vertices, float radius)
    public static Optional<Point> raySurfaceHit(Point origin, Point dir, float surfaceY)
    public record Point(float x, float y, float z)  public record Socket(String id, Point local)
    public record Prefab(Point position, int quarterTurnsY)
}
```
- CLI: `StudioCliRunner story-lint <projectDir>` (Startlabel `start`, Exit 1 bei Diagnosen).
- Tests: `StoryReachabilityAnalyzerTest`, `StoryGuardSatisfiabilityTest`, `StoryRouteWordCounterTest`, `KgyTraceCoverageAnalyzerTest`, `ModularSocketSnapperTest`.

### P1-Welle 53 Agent A: Audio-Regression, CVE-Audit, Terrain-Editor (#3246, #3250, #3845, #3846, #3847)

- `AudioMixdownRegression` (`#3246`, `final class`): `check(rendered, reference, channels)` → `Result(spectralDifferenceDb, peak, clippedSamples)`,
  Hann-/FFT-Betragsspektrum (2048/1024) über alle Kanäle, `passed()` = Differenz `< -60 dB` und Peak `<= 0.99f`; `peak`, `clippedSamples`.
  Referenz-WAVs: `src/test/resources/golden/audio` (neu erzeugen mit `KAGAYAKI_UPDATE_GOLDENS=1`).
- `OpenAlLoopbackMixdown` (`#3246`): echtes OpenAL über `ALC_SOFT_loopback` (HRTF und Limiter aus): `isSupported(rate)`, `render(List<Voice>, rate, frames)`
  → interleaved Stereo-Float; `Voice(audio, gain, pan)`.
- `TerrainSculptor` (`#3845`): 16-Bit-Heightmap-Pinsel `Mode { RAISE, LOWER, SMOOTH, FLATTEN, RAMP, NOISE }`, `Falloff`, `Brush`; `stroke(brush, cx, cz)` →
  `StrokeResult` aktualisiert Heightmap, Normalmap (`normals()`, Sobel wie `HeightmapNormals`) und per `attachCollider(TerrainColliderGenerator)` die
  Physik-Collider; `editedRect` für externe Schreibzugriffe, `heightSource()`, `height16`, `heightMeters`. Noch nicht im Studio-UI verdrahtet.
- `PrefabStampTool` (`#3846`): `stamp(Prefab, Surface, x, z)` → `Placement` (Position, Drehung, Maßstab, Teile) mit Normalen-Ausrichtung,
  optionaler Zufallsdrehung und Maßstab-Jitter; `Surface` über `terrain(TerrainSculptor, …)` oder `mesh(vertices, triangles)`.
  `WorldEditorScene.EditorEntity` speichert nur Position und Gier, die volle Ausrichtung steckt nur im `Placement`.
- `RoadSplineEditor` (`#3847`): Stützpunkte hinzufügen/einfügen/verschieben/entfernen, `Mode { CATMULL_ROM, HERMITE }`, `setTangent`, `build()`, `length()`.
- `SplineRoadTool` (`#3847`): `carve(editor, terrain, originX, originY, originZ, Config, splat)` → `Road` (Stationen, `Mesh`, `Report`): ebnet das Terrain mit
  Böschung, malt Straße und Spurrillen in eine RGBA8-Splatmap und extrudiert ein UV-korrektes Mesh (`v` = 3D-Bogenlänge / Kachellänge).
- `DependencyCveAudit` (`#3250`): `audit(components, mirror, suppressions, threshold, today)`, `parseMirror`, `parseSuppressions`, `run(args, out, today)`
  (Exit 2 bei ungedeckter CVE ab CVSS 7.0); Gradle `cveAudit` (an `check`, sobald `security/cve-mirror.json` existiert). Kein NVD-Spiegel im Repository.
- Tests: `AudioMixdownRegressionTest`, `TerrainSculptorTest`, `PrefabStampToolTest`, `SplineRoadToolTest`, `DependencyCveAuditTest`.

### P1-Welle 54 Agent A: Narrative-Linter, Flag-Analyse, Story-Diff, Fuzzer, Shader-Graph, Material-Vorschau (#4244, #4249, #4250, #4251, #4636, #4639)
```java
public final class NarrativeLinter {
    public static Report lint(Path projectRoot)
    public static Report lint(Path projectRoot, List<Rule> rules)
    public static List<Rule> defaultRules()
    public record Report(List<Diagnostic> diagnostics)
    public record Diagnostic(String code, Severity severity, String sourceFile, int lineNumber, String message)
    public enum Severity { ERROR, WARNING, INFO }
}
public final class NarrativeLintCli {
    public static int run(String[] args, PrintStream out, PrintStream err)
}
public final class StoryFlagDependencyAnalyzer {
    public static List<NarrativeLinter.Diagnostic> analyze(List<VJavaAst.ScriptFileAst> scripts)  // NAR002_ORPHAN_FLAG
}
public final class StoryGraphStructuralDiff {
    public static Result compare(StoryGraph before, StoryGraph after)
    public static int run(String[] args, PrintStream out, PrintStream err)
    public record Change(ChangeKind kind, boolean breaking, String subject, String detail)
    public record Result(List<Change> changes)
    public enum ChangeKind { NODE_ADDED, NODE_REMOVED, NODE_KIND_CHANGED, EDGE_ADDED, EDGE_REMOVED, EDGE_REROUTED }
}
public final class StoryPlaythroughFuzzer {
    public static Report fuzz(StoryGraph graph, String entryKey, Options options)
    public record Options(long seed, int playthroughs, int maxSteps, Strategy strategy)
    public record Report(int playthroughs, int completed, int capped, int failures, String firstFailure,
            long steps, int nodesVisited, int nodeCount, int edgesVisited, int edgeCount)
    public enum Strategy { MONTE_CARLO, COVERAGE_GUIDED }
}
public final class ShaderGraphDocument {
    public int addNode(String kind, PortType output, List<PortType> inputs, List<Float> values)
    public void setValues(int id, List<Float> values)
    public void connect(int from, int to, int input)
    public byte[] toBytes()
    public static ShaderGraphDocument fromBytes(byte[] data)
    public record Node(int id, String kind, PortType output, List<PortType> inputs, List<Float> values)
    public record Link(int from, int to, int input)
    public enum PortType { FLOAT1, FLOAT2, FLOAT3, FLOAT4, TEXTURE2D, SAMPLER }
}
public final class MaterialPreviewModel {
    public Update update(ShaderGraphDocument doc)
    public static String fragmentSource(ShaderGraphDocument doc)
    public Map<String, float[]> uniformValues(ShaderGraphDocument doc)
    public enum Shape { SPHERE, CUBE, SPRITE_QUAD }
    public enum Environment { STUDIO, DUSK, NIGHT }
    public enum Update { RECOMPILED, UNIFORMS_ONLY }
}
public final class MaterialPreviewViewport implements AutoCloseable {
    public MaterialPreviewViewport(Shape shape)
    public Update setDocument(ShaderGraphDocument doc)
    public void render(int width, int height)
    public float[] centerPixel(int width, int height)
}
```
- Tests: `NarrativeLinterTest`, `StoryGraphStructuralDiffTest`, `StoryPlaythroughFuzzerTest`, `ShaderGraphDocumentTest`, `MaterialPreviewModelTest`; GPU: `MaterialPreviewViewportGpuTest` (`src/gpuTest`).

### P1-Welle 55 Agent B: `IrLowering`, `IrVerifier`, `IrInterpreter` (#5249, #5250, #5251)
```java
public final class IrLowering {
    public static KagayakiIr.Module lowerSource(String sourceFile, String source)           // prüft + senkt
    public static KagayakiIr.Module lower(VJavaTypeChecker.Result checked, String module)   // skalare Funktionen
    public static LoweredScript lowerScript(VJavaAst.ProjectAst project, String entryLabel) // VN: eine Funktion main
    public record LoweredScript(KagayakiIr.Module module, List<String> texts)
    public static final class UnsupportedConstructException extends RuntimeException
}
public final class IrVerifier {
    public static List<Diagnostic> verify(KagayakiIr.Module module)
    public static List<Diagnostic> verify(KagayakiIr.Module module, Options options)
    public static void verifyOrThrow(KagayakiIr.Module module)
    public record Diagnostic(Code code, String function, int block, int value, String message)
    public enum Code { STRUCTURE, DEFINITION, TYPE, DOMINANCE, TERMINATOR, ANCHOR }
    public record Options(boolean requireAnchors)
}
public final class IrInterpreter {
    public IrInterpreter(KagayakiIr.Module module)
    public IrInterpreter(KagayakiIr.Module module, Host host)
    public static Object evaluate(KagayakiIr.Module module, String function, Object... args)
    public Object call(String function, Object... args)
    public Task spawn(String function, Object... args)
    public void update(double dt)
    public List<Long> trace()
    public interface Host { Object call(String name, Object[] args); }
}
```
- Host-Builtins der Skript-Senkung: `say(speakerId, textId, werte..)` (Ids = Index in `LoweredScript.texts()`, `-1` = kein Sprecher) und `menu(captionId, {textId, aktiv, ausgeblendetWennInaktiv}..)` → gewählter Index.
- Grenzen: KIR kennt nur `int`/`float`/`bool`; ADT-/Tupel-/Listenmuster, Strings, `call`/`return` mit Wert in VN-Skripten und `menu`-Timeouts sind nicht senkbar (`UnsupportedConstructException`).
- Tests: `IrLoweringTest`, `IrVerifierTest`, `IrInterpreterDifferentialTest` (Hilfsklasse `KirProgramGenerator`, alle in `src/test`).

### Welle K-19 Agent B: Compiler-API, Pre-Commit-Hook, GitHub-Annotationen (#5345, #5348, #5349)
- `VJavaCompilerApi` (`final class`, #5345): stabile Fassade mit `API_VERSION` (SemVer `1.0.0`), `format(String[, FormatterConfig])`, `parse(Path, String)` und `syntaxErrors(Path, String)`. Kompatibilität prüft `VJavaCompilerApiTest` gegen die Basislinie `src/test/resources/api/vjava-compiler-api-1.0.0.txt` (Reflection statt japicmp).
- `VJavaPreCommitHooks` (`final class`, #5348): Git-`pre-commit`-Hook. Prüft gestagte `.vjava`-Dateien (ACMR), blockiert Syntaxfehler ohne Änderung und korrigiert unformatierte Dateien im Arbeitsbaum (Exit 1, erneut stagen). `install(repo, javaExe, classpath)` schreibt `.git/hooks/pre-commit` und überschreibt keine fremden Hooks.
- `VJavaGithubAnnotations` (`final class`, #5349): formatiert `VJavaDiagnostic` als `::error|warning|notice file=…,line=…,col=…,title=…::Nachricht` mit GitHub-Escaping.
- Tests: `VJavaCompilerApiTest`, `VJavaPreCommitHooksTest` (echtes Git-Repository in `@TempDir`, übersprungen ohne `git`), `VJavaGithubAnnotationsTest`.

### Welle K-19 Agent A: Effekte, Backends, Binärformat, Plugins (#5339–#5344)
```java
public final class EffectAnalyzer {        // State = Modul-var; meldet unreine @pure-Funktionen (AST), I/O auch in KIR
    public static Report analyzeSource(String sourceFile, String source)
    public static Report analyze(VJavaCoreAst.ModuleUnit unit)
    public static Map<String, Set<Effect>> analyze(KagayakiIr.Module module)
}
public final class IrToJsEmitter   { public static String emit(KagayakiIr.Module module) }   // Fabrik createModule(host)
public final class IrToWasmEmitter { public static byte[] emit(KagayakiIr.Module module) }   // Trace im WasmGC-Array
public final class IrBinaryFormat  { public static byte[] encode(KagayakiIr.Module m); public static KagayakiIr.Module decode(byte[] d) }
public final class DebugLocationTracker {  // IrPassManager ruft repair nach jedem Pass
    public static KagayakiIr.Function repair(KagayakiIr.Function before, KagayakiIr.Function after)
    public static Optional<KagayakiIr.Anchor> resolveBreakpoint(Function original, Function optimized, int line)
    public static List<String> missing(KagayakiIr.Module module)
}
public final class CompilerPluginHost {    // Plugin, Registry, Check, CodegenHook, Diagnostic, Target
    public static CompilerPluginHost discover(ClassLoader loader)
    public void register(Plugin plugin); public IrPassManager passManager()
    public List<Diagnostic> diagnose(KagayakiIr.Module m); public byte[] generate(KagayakiIr.Module m, Target t)
}
public final class StrengthReductionPlugin implements CompilerPluginHost.Plugin  // Beispiel: x * 2 -> x + x
```
- `StudioWindowController.getCompilerPlugins()` speist den KIR-Explorer. `IrLowering` gibt Phis die Blockposition.
- `frame`/`sleep` sind in beiden Backends nicht unterstützt. Backend-Tests brauchen `node` (sonst übersprungen).

### Welle K-32 Agent A: Feature-Gate und Sprachbefehle (#5419, #5420)
```
public final class ExperimentalSyntaxGate  // #![feature(...)]-Kopf, Diagnose EXPERIMENTAL_NOT_ENABLED mit Aktivierungshinweis, Nutzungszählung
    public Result check(String source); public synchronized Map<String, Long> usageCounts()
    public record Result(Set<String> enabled, List<Diagnostic> diagnostics, Map<String, Integer> usage)
    public record Diagnostic(String code, String feature, int line, String message)
    public enum Feature { PIPE }  // "pipe", Muster |>
public final class VoiceCodingCommands  // erkannter Text "gehe zu Label <Name>" -> Zeile der Label-Definition (echter Parser)
    public static Optional<String> parseGoToLabel(String utterance)
    public static Result execute(String utterance, Path filePath, String source)
    public record Result(Status status, String label, int line, String message)  // Status: JUMPED, LABEL_NOT_FOUND, PARSE_FAILED, NOT_RECOGNIZED
```
- Die Spracherkennung selbst ist nicht enthalten; `execute` nimmt bereits erkannten Text entgegen.

## Welle K-31 B (#5407–#5409, #5412, #5413, #5415)
- `IrSuperoptimizer` (#5407): `optimize(KagayakiIr.Function|Module)`; kürzeste Folge für geradlinige `int`-Funktionen, Beweis über Polynom-Normalform (kein SMT).
- `StoryDecision`, `StoryDriver` (paketintern): Entscheidungen und Antrieb der echten `ScriptRuntime`.
- `StoryPathSampler` (#5408): `sample(samples, seed)` → End-Häufigkeiten und Pfadlängen (randomisiertes Quasi-Monte-Carlo).
- `SymbolicStoryExecutor` (#5409): `explore()` → je erreichbarem Ende Entscheidungsfolge und Flags (Breitensuche, kein SMT).
- `BlockScriptBridge` (#5412): Blockmodell, `toScript`/`fromScript`/`run`; keine grafische Oberfläche.
- `ContextualMtPipeline` (#5413): `translate(project, language)` über `AiProviderRegistry`, Glossar/Markup per Platzhalter, Unsicher-Markierungen.
- `BootstrappedCompiler` (#5415): lexikalische Stufe in vJava (Ressource `bootstrap_scanner.vjava`), dreistufiger Bootstrap.

### Kapitel 5, A12 (Restliche P4)

- vpak-Export kürzt TrueType-Schriften über 2 MiB auf die benutzten Zeichen (`VpakArchiver.packReplacing`).
- Das Studio liefert dem Verzweigungs-Graphen Daten und Zeilensprung.

### Kapitel 12 (#3239, #3252, #3254, #3255, #3260–#3265)
- `DocSandboxRunner` (#3239): interaktive HTML-Seite (`GET /`), Snippet-Liste (`GET /snippets`), Digest (`POST /run`), deterministische PNG-Szenenvorschau (`POST /preview`, `previewPng`) über `PngImageCodec` und CLI `main([--docs <dir>] [--port <port>])`.
- `JfrAllocationProfilerGate` (#3252): zeichnet Render-Loop-Allokationen per Java Flight Recorder (`jdk.ObjectAllocationSample`, `jdk.ObjectAllocationInNewTLAB`, `jdk.ObjectAllocationOutsideTLAB`) und `ThreadMXBean` auf und erzwingt `< 1.024 B/Frame` über `1.000` Frames (Gradle-Task `jfrAllocGate`).
- `DrawCallBatchBenchmark` (#3254): misst Draw-Calls und Material-State-Changes von `MultiDrawIndirectBatcher` sowie Bind-Reduktion von `DynamicTextureAtlas` für `1.000` gemischte Sprites, Partikel und Glyphen (`<= 12` Draw-Calls; Gradle-Task `drawCallBenchmark`).
- `FontAtlasBenchmark` (#3255): misst Initial-Packzeit, Cache-Trefferrate und Atlas-Wachstum von `FontAtlas` unter Multi-Script-Last (Latein, Japanisch, Kyrillisch, Emoji; `> 98 %` ohne Atlas-Thrashing; Gradle-Task `fontAtlasBenchmark`).
- `ColdBootTimerGate` (#3260): misst die reale Startzeit einer frischen Kind-JVM bis zum ersten Titelbild-Frame (`< 1.200 ms`; Gradle-Task `coldBootGate`).
- `UiLayoutAuditGate` (#3261): prüft alle 15 eingebauten UI-Screens über 720p, 1080p, 4K sowie Ultrawide und alle 5 Sprachen auf `WIDGET_OVERLAP` und `LABEL_TRUNCATION` (Gradle-Task `uiLayoutAudit`).
- `LocalizationAudit` (#3262): prüft alle Zielsprachen gegen die Basis-Locale auf `MISSING_KEY`, `ORPHAN_KEY`, `PLACEHOLDER_MISSING`, `PLACEHOLDER_EXTRA`, `PLACEHOLDER_TYPE_MISMATCH` und `ICU_ERROR` (Gradle-Task `auditLocalization`, CLI `StudioCliRunner l10n-audit`).
- `SaveLoader` (#3263): gehärteter Lader für `.ksav` und `KST2` mit Größen-, Tiefen-, Striktheits- und Zahlenbereichsprüfungen; wirft `de.swfdtf.core.SaveCorruptionException` bei jedem Defekt.
- `SavegameFuzzCorpus` (#3263): deterministischer Fuzzing-Corpus (Bit-Flips, Truncations, extreme Zahlen, tiefe Verschachtelung, Zufallsmutationen) gegen `SaveLoader`.
- `AssetBudgetLinter` (#3264): prüft Texturgrößen (mit Hinweis bei Nicht-Potenz-von-Zwei), UI-Icons, unkomprimierte WAV-Musik und geschätzte OGG-Bitraten mit Diagnosecode `ASSET_BUDGET_EXCEEDED` (in `VJavaLinter` integriert, `VJ0055`).
- `CliReportSchema` (#3265): lädt `/schemas/cli-report.schema.json` und validiert `--json`-Berichte der `StudioCliRunner`-Unterkommandos `lint`, `build`, `pack`, `test` und `bench` über `JsonSchemaValidator`.
