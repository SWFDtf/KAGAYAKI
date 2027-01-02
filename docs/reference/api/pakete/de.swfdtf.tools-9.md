# `de.swfdtf.tools`: StudioTutorialOverlay.StudioEventType bis TmxMemoryStore.Variant

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `StudioTutorialOverlay.StudioEventType`

```text
static final enum StudioTutorialOverlay.StudioEventType
```

Ereignisarten, die das Studio meldet.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FILE_OPENED` | Eine Datei wurde im Editor geöffnet. |
| `TEXT_EDITED` | Text im Editor wurde geändert. |
| `SCENE_NODE_SELECTED` | Ein Knoten im Szene-Canvas wurde ausgewählt. |
| `SCENE_NODE_MOVED` | Ein Knoten wurde verschoben. |
| `INSPECTOR_FIELD_EDITED` | Ein Inspector-Feld wurde geändert. |
| `PROJECT_RUN` | Das Projekt wurde im Live-Fenster gestartet. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StudioTutorialOverlay.StudioEventType[] values()` | – | – | – | – |
| `static StudioTutorialOverlay.StudioEventType valueOf(String name)` | – | `name` | – | – |

## `StudioUiStylePanel`

```text
final class StudioUiStylePanel
```

Inspector-Abschnitt „Live UI Style“ (`#1937`): Regler und Zahlenfeld ändern Abstände, Größen und Flex-Eigenschaften eines Knotens (ID) oder ein Theme-Token (`--name`) im laufenden Spiel über die `UiStyleHotPatchBridge`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioUiStylePanel(Supplier<UiStyleHotPatchBridge> bridge)` | Erzeugt den Abschnitt. | `bridge`: Brücke des laufenden Spiels, `null` solange keines läuft | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `UiNode node()` | Widget des Abschnitts. | – | Wurzel | – |
| `TextInput targetInput()` | Knoten-ID- bzw. Token-Feld. | – | Eingabe | – |
| `Slider slider()` | Wertregler (Anteil am Höchstwert der Eigenschaft). | – | Regler | – |
| `void bindPipette(Supplier<StudioThemePipetteTool> tool)` | Hängt die Pipette mit Kontrastprüfung an (`#1973`): Textfarbe eingeben, „Pipette“, dann in der Vorschau auf den Hintergrund klicken. | `tool`: Werkzeug des laufenden Spiels, sonst `null` | – | – |
| `void close()` | Trennt die Verbindung. | – | – | – |

## `StudioUndockedWindowManager`

```text
final class StudioUndockedWindowManager
```

Manages optional undocked secondary/tertiary Studio windows (Flow Graph, Live Variables, Script Linter, Console) with strict OpenGL context isolation from Window B (`#0163`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioUndockedWindowManager()` | Creates a `StudioUndockedWindowManager`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StudioUndockedWindowManager.UndockedPanelWindow undock(StudioUndockedWindowManager.DockablePanel panel, List<WindowManager.MonitorInfo> monitors, int targetMonitorIndex, long gameWindowHandle)` | Undocks `panel` onto the target monitor index while preserving strict OpenGL context isolation from `gameWindowHandle`. | `panel`: panel to detach into a dedicated window<br>`monitors`: available OS display monitors (may be empty in headless mode)<br>`targetMonitorIndex`: preferred zero-based monitor index (clamped safely)<br>`gameWindowHandle`: Window B GLFW handle used only as shared texture owner reference | descriptor of the opened `UndockedPanelWindow` | – |
| `boolean redock(StudioUndockedWindowManager.DockablePanel panel)` | Re-docks `panel` back into the main Studio window and closes its detached descriptor. | `panel`: panel to re-dock | `true` if the panel was previously undocked | – |
| `boolean isUndocked(StudioUndockedWindowManager.DockablePanel panel)` | Checks whether `panel` is currently undocked. | `panel`: panel identifier | `true` if undocked | – |
| `List<StudioUndockedWindowManager.UndockedPanelWindow> getUndockedWindows()` | Returns an immutable list of all currently open undocked panel windows. | – | immutable list of `UndockedPanelWindow` | – |
| `void closeAll()` | Closes and clears all undocked Studio windows. | – | – | – |

## `StudioUndockedWindowManager.DockablePanel`

```text
static final enum StudioUndockedWindowManager.DockablePanel
```

Studio tool panels eligible for multi-monitor undocking.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOW_GRAPH` | Interactive Story Flow Graph panel. |
| `LIVE_VARIABLES` | Live StateStore / Persistent variable inspector panel. |
| `SCRIPT_LINTER` | Project lint diagnostics panel. |
| `CONSOLE` | Engine log and live Java evaluation console panel. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StudioUndockedWindowManager.DockablePanel[] values()` | – | – | – | – |
| `static StudioUndockedWindowManager.DockablePanel valueOf(String name)` | – | `name` | – | – |
| `String getDefaultTitle()` | Returns the window title for this undocked panel. | – | panel window title | – |
| `int getDefaultWidth()` | Returns the default window width in screen coordinates. | – | width | – |
| `int getDefaultHeight()` | Returns the default window height in screen coordinates. | – | height | – |

## `StudioUndockedWindowManager.GlContextIsolationToken`

```text
static final record StudioUndockedWindowManager.GlContextIsolationToken
```

Explicit OpenGL 3.3 context isolation descriptor enforcing context-current switching and separate VAO/FBO namespaces between Window B (Live Game) and each undocked panel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `contextId` | `String` | unique logical OpenGL context identifier |
| `shareGroupOwnerHandle` | `long` | optional shared texture-namespace owner handle (Window B) |
| `isolatedFromGameContext` | `boolean` | always `true` to enforce context isolation |
| `requiresContextSwitchOnDraw` | `boolean` | always `true` so callers bind this window context before draw |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlContextIsolationToken(String contextId, long shareGroupOwnerHandle, boolean isolatedFromGameContext, boolean requiresContextSwitchOnDraw)` | Enforces strict context isolation invariants. | `contextId`<br>`shareGroupOwnerHandle`<br>`isolatedFromGameContext`<br>`requiresContextSwitchOnDraw` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String contextId()` | – | – | – | – |
| `long shareGroupOwnerHandle()` | – | – | – | – |
| `boolean isolatedFromGameContext()` | – | – | – | – |
| `boolean requiresContextSwitchOnDraw()` | – | – | – | – |

## `StudioUndockedWindowManager.UndockedPanelWindow`

```text
static final record StudioUndockedWindowManager.UndockedPanelWindow
```

State descriptor for an active undocked Studio panel window.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `panel` | `StudioUndockedWindowManager.DockablePanel` | dockable panel type |
| `title` | `String` | native window title |
| `monitorIndex` | `int` | clamped target display monitor index |
| `x` | `int` | logical screen X offset on target monitor |
| `y` | `int` | logical screen Y offset on target monitor |
| `width` | `int` | window width in logical screen coordinates |
| `height` | `int` | window height in logical screen coordinates |
| `glContext` | `StudioUndockedWindowManager.GlContextIsolationToken` | isolated OpenGL context token |
| `open` | `boolean` | whether this undocked window is currently open |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UndockedPanelWindow(StudioUndockedWindowManager.DockablePanel panel, String title, int monitorIndex, int x, int y, int width, int height, StudioUndockedWindowManager.GlContextIsolationToken glContext, boolean open)` | – | `panel`<br>`title`<br>`monitorIndex`<br>`x`<br>`y`<br>`width`<br>`height`<br>`glContext`<br>`open` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `StudioUndockedWindowManager.DockablePanel panel()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `int monitorIndex()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `StudioUndockedWindowManager.GlContextIsolationToken glContext()` | – | – | – | – |
| `boolean open()` | – | – | – | – |

## `StudioWindowController`

```text
final class StudioWindowController implements StudioBridge
```

Dual-Window Studio controller rendering Window A ("KAGAYAKI Studio") side-by-side with Window B (Live Game Preview). Provides Project Explorer, Starter Template Generator, Asset Scanner, Live Lint Checker, Variable/State Inspector, Live Console, RenderMode (2D / 3D) switcher, Live Reload, and Standalone Distribution Exporter.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAIN_MENU_SCREEN_NAME` | `String` | `"studio_main_menu"` | Screen name of the Studio Main Menu / Project Hub. |
| `WORKSPACE_SCREEN_NAME` | `String` | `"studio_workspace"` | Screen name of the 3-column Studio Workspace. |
| `NEW_PROJECT_DIALOG_NAME` | `String` | `"studio_new_project_dialog"` | Modal screen name for the interactive New Project creation dialog. |
| `QUIT_DIALOG_NAME` | `String` | `"studio_quit_dialog"` | Modal screen name for the save prompt shown when quitting with unsaved changes (`#5455`). |
| `IR_EXPLORER_SCREEN_NAME` | `String` | `"studio_ir_explorer"` | Modal screen name of the KIR explorer overlay (`#5305`). |
| `COMMAND_PALETTE_SCREEN_NAME` | `String` | `"studio_command_palette"` | Modal screen name for the `Ctrl+Shift+P` interactive Command Palette. |
| `SHORTCUT_OVERLAY_SCREEN_NAME` | `String` | `"studio_shortcut_overlay"` | Modal screen name for the `F1` keyboard shortcut cheat-sheet overlay (`#0120`). |
| `LATENCY_OVERLAY_SCREEN_NAME` | `String` | `"studio_input_latency_overlay"` | Non-modal HUD overlay screen name displaying live `P50`/`P95`/`P99` input latency (`#2446`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioWindowController()` | Creates a new `StudioWindowController` instance. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void init(EngineAPI api, long studioWindowHandle, long gameWindowHandle)` | – | `api`<br>`studioWindowHandle`<br>`gameWindowHandle` | – | – |
| `CompilerPluginHost getCompilerPlugins()` | Liefert den Host der Compiler-Plugins (`#5344`); ihre Passes erscheinen im KIR-Explorer. | – | Plugin-Host | – |
| `Optional<IrExplorerView> openIrExplorer()` | Öffnet den KIR-Explorer für das Skript im Editor (`#5305`); die Pipeline stammt aus `[ir] passes` der `kagayaki.toml` des Projekts, sonst aus den Standard-Passes. | – | die angezeigte Ansicht oder leer, wenn keine Datei offen ist oder sie nicht gesenkt werden kann | – |
| `void setSystemThemeProbe(SystemThemeProbe probe)` | Setzt die Quelle für Wechsel des Betriebssystem-Themas; die bisherige wird geschlossen. | `probe`: Probe oder `null` | – | – |
| `StudioUiStylePanel uiStylePanel()` | Abschnitt „Live UI Style“ im Inspektor (`#1937`). | – | Abschnitt | – |
| `RpgBalancePreview rpgBalancePreview()` | Abschnitt „RPG Loot- &amp; Gegner-Balancer“ im Studio-Inspector (`#3054`). | – | RPG-Balancer-Inspector | – |
| `DetachedWindowManager detachedPanels()` | Ausdocken von Inspektor (`"inspector"`) und Konsole (`"log"`) in eigene Fenster (`#1920`), auch durch Ziehen der Titelleiste aus dem Studio-Fenster. | – | Verwalter oder `null` ohne Fenster-Backend | – |
| `void setWindowBackend(NativeWindowBackend backend, long primaryWindow)` | Legt das Fenster-Backend fest (Tests verwenden das simulierte). | `backend`: Backend<br>`primaryWindow`: Handle des Studio-Fensters | – | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void attachStartupOverlay(StartupOverlay overlay)` | – | `overlay` | – | – |
| `void render(int windowWidth, int windowHeight)` | – | `windowWidth`<br>`windowHeight` | – | – |
| `void onReload()` | – | – | – | – |
| `Path generateStarterProject(Path targetDir, String title, String renderMode)` | Generates a playable starter template in `targetDir` using `ProjectTemplateGenerator.TemplateType#FULL_DEMO` and refreshes diagnostics. | `targetDir`: destination directory for the new project<br>`title`: project display title<br>`renderMode`: render backend mode (`"2D"` or `"3D"`) | normalized path to the generated project root | – |
| `Path createNewProject(Path targetDir, String title, ProjectTemplateGenerator.TemplateType templateType)` | Creates a new project from the specified `ProjectTemplateGenerator.TemplateType`, switches the active Studio project root, updates Recent Projects, runs `VJavaLinter`, and navigates into `StudioView#WORKSPACE`. | `targetDir`: destination directory for the new project<br>`title`: project title<br>`templateType`: template preset (`FULL_DEMO` or `MINIMAL`) | normalized path to the created project directory | – |
| `boolean openProject(Path projectDir)` | Switches `getActiveProjectRoot()` to `projectDir`, reloads Window B Live Preview, and updates Recent Projects buttons in the Studio Main Menu (`#0087`). | `projectDir`: target project directory containing `project.vjava.json` | `true` if the directory exists and was opened | – |
| `boolean openRecentProject(int index)` | Clicks the `index`-th clickable Recent Project button in the Studio Main Menu (`#0087`). | `index`: zero-based index in the recent project button list | `true` if a valid button existed and was clicked | – |
| `List<TextButton> getRecentProjectButtons()` | Returns the interactive Recent Project buttons rendered in the Studio Main Menu (`#0087`). | – | unmodifiable list of clickable `TextButton`s | – |
| `int getLivePreviewReloadCount()` | Returns the number of live-preview reloads triggered when switching projects (`#0087`). | – | live preview reload count | – |
| `void showMainMenu()` | Switches Studio Window A to the `StudioView#MAIN_MENU` Project Hub screen. | – | – | – |
| `void showWorkspace()` | Switches Studio Window A to the `StudioView#WORKSPACE` IDE view. | – | – | – |
| `VJavaLinter.LintReport runLint()` | Scans the active project directory and executes `VJavaLinter`. | – | latest lint report | – |
| `RenderMode switchRenderMode(RenderMode targetMode)` | Switches the owning `EngineApplication` between `RenderMode#MODE_2D` and `RenderMode#MODE_3D` (the 3D stage is drawn in both modes). | `targetMode`: desired render mode | active render mode after switching | – |
| `StandaloneBuilder.BuildResult exportStandalone(Path outputDir, Path optionalStandaloneJar)` | Exports the active project into a standalone Game-only bundle in `outputDir`. | `outputDir`: target standalone distribution directory<br>`optionalStandaloneJar`: optional prebuilt standalone JAR to bundle (nullable) | standalone build result metadata | – |
| `void selectTargetProfile(String id)` | Schaltet den Plattform-Simulator (`#5485`, `#5486`): Safe-Area und Fenstergröße des Spielfensters sowie die Warnungen im Studio ändern sich sofort. | `id`: Profil-ID der `DeviceProfileLibrary` oder `null` für keine Simulation | – | `IllegalArgumentException`: bei unbekannter ID |
| `List<String> getPlatformWarnings()` | Warnungen des aktiven Zielprofils. | – | Warnungen; leer ohne Simulation | – |
| `String getPlatformStatusText()` | Text, den der Simulator im Studio anzeigt. | – | Anzeigetext | – |
| `CompletableFuture<AdbDeployTask.Result> runOnDevice()` | „Auf Gerät ausführen“ (`#5487`): installiert und startet das Debug-APK im Hintergrund. | – | Ergebnis, sobald ADB fertig ist | – |
| `void refreshInspectors()` | Refreshes the inspector text widgets from current AST, lint, and runtime state. | – | – | – |
| `TestRunMatrixPanel createTestRunMatrix()` | Erzeugt die Test-Run-Matrix, deren Fehlschläge im eingebetteten Editor geöffnet werden (`#1309`). | – | neues Panel | – |
| `boolean confirmQuit()` | Behandelt eine Beenden-Anfrage (Cmd+Q, Fenster schließen): bei ungespeicherten Änderungen erscheint der Speichern-Dialog statt eines sofortigen Beendens (`#5455`). | – | `true`, wenn die Engine sofort beenden darf | – |
| `boolean playFromLabel(String label)` | Springt in der laufenden Spielvorschau über die Studio-Bridge direkt zum angegebenen Label (`#5253`). | `label`: Ziel-Label im Projekt | `true`, wenn das Label existiert und die Laufzeit dorthin gesprungen ist | – |
| `void dispose()` | – | – | – | – |
| `StudioWindowController.StudioView getActiveView()` | Returns the currently active top-level Studio view. | – | currently active top-level Studio view (`StudioView#MAIN_MENU` or `StudioView#WORKSPACE`) | – |
| `ProjectTemplateGenerator.TemplateType getSelectedTemplateType()` | Returns the currently selected scaffolding template preset. | – | currently selected scaffolding template preset | – |
| `void setSelectedTemplateType(ProjectTemplateGenerator.TemplateType templateType)` | Updates the selected template preset for the "Neues Projekt" action. | `templateType`: template preset (non-null) | – | – |
| `void setWorkspaceStateFile(Path workspaceStateFile)` | Overrides the JSON file path used to persist `StudioWorkspaceState` on Studio exit and reload (`#0086`). Primarily intended for isolated automated testing. | `workspaceStateFile`: custom path to `studio.json` (or `null` to restore default) | – | – |
| `Path getWorkspaceStateFile()` | Returns the configured override persistence path for `StudioWorkspaceState`, or the standard `~/.kagayaki/studio.json` location when none is set (`#0086`). | – | persistence file path | – |
| `boolean saveWorkspaceState()` | Persists recent projects, active project, and selected template preset to disk (`#0086`). | – | `true` if written to disk cleanly | – |
| `String getEngineVersionBanner()` | Returns the formatted engine and DSL version banner. | – | formatted engine and `.vjava` specification version banner | – |
| `String getActiveProjectVersion()` | Returns the active project semantic version string. | – | active project semantic version string | – |
| `Path getActiveProjectRoot()` | Returns the active Studio project root directory. | – | active Studio project root directory | – |
| `List<String> getRecentProjects()` | Returns an unmodifiable list of recently opened or created project paths. | – | unmodifiable list of recently opened or created project paths | – |
| `VJavaAst.ProjectAst getLastScannedAst()` | Returns the most recently scanned project AST. | – | latest `VJavaAst.ProjectAst`, or `null` if not yet scanned | – |
| `VJavaLinter.LintReport getLastLintReport()` | Returns the most recent project lint report. | – | latest `VJavaLinter.LintReport`, or `null` if not yet linted | – |
| `StandaloneBuilder.BuildResult getLastExportResult()` | Returns the most recent standalone export build result. | – | latest `StandaloneBuilder.BuildResult`, or `null` if not yet exported | – |
| `long getStudioWindowHandle()` | Returns the native GLFW handle of Studio Window A. | – | native Studio window handle, or `0L` when headless | – |
| `long getGameWindowHandle()` | Returns the native GLFW handle of Game Window B. | – | native Game window handle, or `0L` when headless | – |
| `boolean isGlReady()` | Returns whether an OpenGL context is ready for Studio rendering. | – | `true` if OpenGL rendering is enabled for the Studio window | – |
| `boolean isDisposed()` | Returns whether this controller has been disposed. | – | `true` if `dispose()` has been called | – |
| `ScreenManager getStudioScreenManager()` | Returns the Studio Window A screen manager. | – | Studio `ScreenManager`, or `null` before `init` | – |
| `InputManager getStudioInput()` | Returns the Studio Window A input manager used to route mouse and keyboard events. | – | the Studio `InputManager`, or `null` before `init` or after `dispose` | – |
| `List<ProjectSearchService.SearchMatch> searchProject(String query, boolean caseSensitive)` | Searches project script/text files for `query` and returns deterministic matches (`#0101`). | `query`: literal search query<br>`caseSensitive`: whether matching is case-sensitive | immutable list of `ProjectSearchService.SearchMatch` | – |
| `ProjectSearchService.ReplaceResult replaceProjectText(String query, String replacement, boolean caseSensitive, boolean dryRun)` | Executes plain-text search-and-replace across the active project (`#0101`). | `query`: search query<br>`replacement`: replacement string<br>`caseSensitive`: whether matching is case-sensitive<br>`dryRun`: when `true`, returns preview without writing files | `ProjectSearchService.ReplaceResult` | – |
| `void openSearchMatch(ProjectSearchService.SearchMatch match)` | Opens a matched search result directly in the embedded editor at its 1-based line (`#0101`). | `match`: search match entry | – | – |
| `LabelBookmarkManager getBookmarkManager()` | Returns the Studio label bookmark manager (`#0102`). | – | active `LabelBookmarkManager` | – |
| `LabelBookmarkManager.LabelBookmark addBookmark(String labelName, String category, String note)` | Saves a label bookmark and optionally jumps directly to it in editor and preview (`#0102`). | `labelName`: target script label<br>`category`: bookmark category<br>`note`: authoring note | created/updated bookmark | – |
| `void jumpToBookmark(String labelName)` | Jumps to a bookmarked label in both the embedded script editor and active preview session (`#0102`). | `labelName`: target label name | – | – |
| `ExportPreFlightChecker.PreFlightReport runPreFlightCheck()` | Runs `ExportPreFlightChecker` checklist validation on the active project (`#0103`). | – | preflight validation report | – |
| `VpakManifestInspector.VpakInspectionReport inspectVpakArchive(Path vpakFile)` | Inspects a packed `.vpak` archive via `VpakManifestInspector` (`#0104`). | `vpakFile`: archive path | inspection report | `IOException`: if reading archive fails |
| `List<StudioReportAndQaService.TranslationMatrixRow> buildTranslationMatrix(String targetLanguage)` | Builds editable Translation Matrix rows for `targetLanguage` (`#0105`). | `targetLanguage`: target language identifier | translation matrix rows | – |
| `List<StudioReportAndQaService.ProfilerHotspot> getProfilerHotspots(ScriptProfiler profiler, int limit)` | Ranks label profiling hotspots from an active `ScriptProfiler` (`#0106`). | `profiler`: script profiler<br>`limit`: max entries | sorted list of `StudioReportAndQaService.ProfilerHotspot` | – |
| `Path exportDiagnosticZipBundle(Path outputZip)` | Exports a full ZIP diagnostic bundle containing logs, lint report, AST summary, and system info (`#0107`). | `outputZip`: destination ZIP file path | path to exported ZIP archive | `IOException`: if ZIP assembly fails |
| `void setConsoleMinLevel(EngineLogger.Level minLevel)` | Sets the minimum severity level shown in the Studio live console (`#0108`). | `minLevel`: minimum log severity | – | – |
| `void setConsoleCategoryFilter(String category)` | Filters the Studio live console by subsystem category (empty string disables filter) (`#0108`). | `category`: subsystem filter text | – | – |
| `List<EngineLogger.LogEntry> getFilteredConsoleEntries(int limit)` | Returns filtered recent log entries matching active level and category filters (`#0108`). | `limit`: maximum entries to return | filtered log entry list | – |
| `void applyLayoutPreset(String preset)` | Applies a Studio workspace layout preset (`DOCKING`, `COMPACT`, `DEBUG`) and persists it in `StudioWorkspaceState` (`#0109`). | `preset`: layout preset name | – | – |
| `StudioWorkspaceState getWorkspaceState()` | Returns the persistent Studio workspace preferences object (`#0109`, `#0164`). | – | workspace state instance | – |
| `CompletableFuture<AutomatedPlaythroughRunner.PlaythroughReport> runPlaythroughAsync(AutomatedPlaythroughRunner.ChoiceStrategy strategy, int maxSteps)` | Runs `AutomatedPlaythroughRunner` asynchronously without blocking Window A (`#0110`). | `strategy`: choice selection strategy<br>`maxSteps`: maximum interaction steps | future yielding `AutomatedPlaythroughRunner.PlaythroughReport` | – |
| `StateSnapshotDiffService.StateDiff diffSaveStates(SaveSlotData before, SaveSlotData after)` | Computes structural differences between two `SaveSlotData` snapshots (`#0111`). | `before`: baseline save slot<br>`after`: target save slot | structured state diff | – |
| `List<VJavaAutocompleteEngine.Suggestion> autocompleteAtCursor(String linePrefix)` | Returns context-aware \`.vjava\` autocomplete suggestions for `linePrefix` (`#0112`). | `linePrefix`: line text before cursor | completion suggestion list | – |
| `ScriptWordCountAnalyzer.ScriptStatsReport getWordCountReport()` | Returns real-time script word counts and reading-time statistics (`#0115`). | – | word count report | – |
| `void refreshAssetManifestBaseline()` | Captures an updated SHA-256 baseline manifest for project assets (`#0116`). | – | – | – |
| `AssetChecksumVerifier.VerificationReport checkAssetIntegrity()` | Verifies project assets against the recorded SHA-256 baseline (`#0116`). | – | verification report showing valid, missing, modified, or unexpected assets | `IOException`: if verification fails |
| `void refreshGitStatusBadge()` | Refreshes the header Git status badge (`#0118`). | – | – | – |
| `String getGitStatusBadge()` | Returns the formatted Studio header Git status badge text (`#0118`). | – | formatted Git badge string | – |
| `boolean safeReloadScripts()` | Safely reloads project scripts while retaining `lastGoodSession` active if parsing or compilation fails, surfacing a clear diagnostic toast instead of crashing Window B (`#0119`). | – | `true` if reload succeeded cleanly, `false` if rolled back to previous session | – |
| `String getLastToastMessage()` | Returns the latest Studio status/rollback toast message (`#0119`). | – | latest toast message | – |
| `void toggleShortcutOverlay()` | Toggles the `F1` keyboard shortcut cheat-sheet overlay (`#0120`). | – | – | – |
| `boolean isShortcutOverlayVisible()` | Returns whether the `F1` keyboard shortcut overlay is currently open (`#0120`). | – | `true` if shortcut overlay is visible | – |
| `void dismissOverlays()` | Closes open modal Studio overlays (`Escape`) (`#0120`). | – | – | – |
| `void setUiScale(float scale)` | Updates the Studio High-DPI UI scaling factor clamped to `[0.80, 1.50]` (`#0121`). | `scale`: scaling multiplier (e.g., `1.25f`) | – | – |
| `float getUiScale()` | Returns the current Studio High-DPI UI scale factor (`#0121`). | – | UI scale factor in `[0.80, 1.50]` | – |
| `void switchActiveProject(Path targetProjectRoot)` | Switches the active Studio project directory without restarting Studio (`#0122`). | `targetProjectRoot`: existing project root directory | – | – |
| `void applyThemeVariant(ThemePalette.ThemeVariant variant)` | Applies one of the curated Studio `ThemePalette.ThemeVariant` themes immediately across registered `WindowBox` and `TextButton` controls (`#0129`). | `variant`: target theme variant | – | – |
| `ThemePalette.ThemeVariant getThemeVariant()` | Returns the currently active Studio `ThemePalette.ThemeVariant` (`#0129`). | – | active theme variant | – |
| `String getInputLatencyOverlayText()` | Liefert den aktuellen Text des Live-Input-Latenz-Overlays (`P50`, `P95`, `P99` in ms) (`#2446`). | – | formatierter Latenz-Overlay-Text | – |
| `InputLatencyTracker.LatencySnapshot getLastInputLatencySnapshot()` | Liefert den zuletzt ausgelesenen Latenz-Schnappschuss des Overlays (`#2446`). | – | `InputLatencyTracker.LatencySnapshot` | – |
| `boolean isInputLatencyOverlayVisible()` | Prüft, ob das Studio-Input-Latenz-Overlay sichtbar ist (`#2446`). | – | `true`, wenn sichtbar | – |
| `void setInputLatencyOverlayVisible(boolean visible)` | Schaltet die Sichtbarkeit des Input-Latenz-Overlays um (`#2446`). | `visible`: `true` zum Anzeigen | – | – |
| `boolean toggleInputLatencyOverlay()` | Wechselt die Sichtbarkeit des Input-Latenz-Overlays (`#2446`). | – | neuer Sichtbarkeitszustand | – |
| `String getLiveTelemetryText()` | Returns formatted FPS, texture cache, and heap telemetry refreshed on a 0.5s cadence (`#0130`). | – | formatted telemetry string | – |
| `boolean jumpToLabelInPreview(String labelName)` | Warps the active preview `ScriptSession` directly to the label surrounding the active editor line while keeping state defaults intact (`#0133`). | `labelName`: target label name | `true` if jump succeeded | – |
| `void switchPreviewLanguage(String language)` | Switches the active preview language immediately via `LocalizationManager` (`#0135`). | `language`: target language code (e.g., `"english"`, `"deutsch"`) | – | – |
| `void setAutoReloadEnabled(boolean enabled)` | Enables or disables automatic polling of external `.vjava` edits via `HotReloadWatcher` (`#0136`). | `enabled`: auto-reload mode flag | – | – |
| `boolean isAutoReloadEnabled()` | Returns whether automatic `HotReloadWatcher` polling is active (`#0136`). | – | `true` if enabled | – |
| `Path exportFlowGraphFile(Path outputFile, boolean asDot)` | Exports the active Story Flow Graph as Mermaid (`.mmd`) or Graphviz DOT (`.dot`) (`#0138`). | `outputFile`: target output file path<br>`asDot`: `true` for DOT, `false` for Mermaid | written file path | `IOException`: if writing fails |
| `void setAudioChannelMuted(String channelName, boolean muted)` | Mutes or unmutes a live OpenAL channel in real time (`#0141`). | `channelName`: channel identifier (`music`, `sound`, `voice`, `ambient`)<br>`muted`: mute state | – | – |
| `void setAccessibilityPreview(ColorBlindnessFilter.AccessibilityMode mode, boolean dyslexiaFont)` | Configures live Studio accessibility preview (colorblindness simulation matrix and dyslexia-font preference flag) without mutating saved game files on disk (`#0144`). | `mode`: accessibility matrix mode<br>`dyslexiaFont`: whether high-contrast dyslexia font toggle is previewed | – | – |
| `ColorBlindnessFilter.AccessibilityMode getAccessibilityPreviewMode()` | Returns the active colorblindness preview mode. | – | active colorblindness preview mode | – |
| `boolean isDyslexiaFontPreview()` | Returns whether dyslexia-friendly font preview is active. | – | `true` if dyslexia font preview is active | – |
| `boolean jumpToRollbackHistoryEntry(HistoryLog.HistoryEntry entry)` | Jumps directly back to a historical rollback entry from `HistoryLog` (`#0145`). | `entry`: history log entry clicked in the rollback timeline | `true` if rollback restored cleanly | – |
| `void setExplorerFilterQuery(String query)` | Sets the live Project Explorer search filter query (`#0154`). | `query`: substring filter (nullable clears filter) | – | – |
| `List<String> filterExplorerEntries(List<String> items, String query)` | Fast case-insensitive substring filter over arbitrarily large asset/script lists (`#0154`). | `items`: source entries<br>`query`: filter substring | matching entries preserving order | – |
| `void setPreviewSpeedMultiplier(float multiplier)` | Configures preview dialogue speed multiplier (`0.5x`..`4.0x`) inside Studio without overwriting persisted player save preferences (`#0156`). | `multiplier`: speed multiplier (clamped `[0.5f, 4.0f]`) | – | – |
| `float getPreviewSpeedMultiplier()` | Returns the active Studio preview dialogue speed multiplier. | – | active Studio preview dialogue speed multiplier | – |
| `List<String> listRegisteredPluginsSummary()` | Lists all plugins registered in `PluginRegistry` with ID, version, and enabled state (`#0157`). | – | immutable list of plugin metadata lines | – |
| `void setKeybindingTestOverlayVisible(boolean visible)` | Enables or disables the live keybinding input tester overlay (`#0158`). | `visible`: overlay toggle | – | – |
| `boolean isKeybindingTestOverlayVisible()` | Returns whether the keybinding test overlay is enabled. | – | `true` when keybinding test overlay is enabled | – |
| `void recordKeybindingTestKey(String keyLabel)` | Records a key press sample into the bounded keybinding test buffer (`#0158`). | `keyLabel`: human-readable key name | – | – |
| `List<String> getRecordedTestKeys()` | Returns an unmodifiable list of recently captured test keys. | – | unmodifiable list of recently captured test keys | – |
| `void subscribeEventBusSniffer()` | Subscribes the Studio EventBus Live Sniffer if an `EngineEventBus` service is registered (`#0162`). | – | – | – |
| `List<String> getCapturedBusEvents()` | Returns an immutable list of captured `EngineEventBus` events. | – | immutable list of sniffed `EngineEventBus` events | – |
| `boolean isOnboardingTourVisible()` | Returns whether the Studio onboarding tour is visible. | – | `true` when the Studio onboarding tour is visible | – |
| `void completeOnboardingTour()` | Marks the Studio onboarding tour completed/dismissed and stores preference (`#0164`). | – | – | – |
| `String bumpActiveProjectVersion(ProjectRefactorService.VersionBump bump)` | Increments the active project's semantic version and updates descriptor &amp; UI views (`#0166`). | `bump`: semantic bump component | updated version string | `IOException`: if persistence fails |
| `void focusNextButton()` | Moves keyboard focus forward across active Studio Main Menu or Toolbar buttons (`Tab`) (`#0168`). | – | – | – |
| `void focusPrevButton()` | Moves keyboard focus backward across active Studio Main Menu or Toolbar buttons (`Shift+Tab`) (`#0168`). | – | – | – |
| `void activateFocusedButton()` | Activates the currently focused Studio button (`Enter`) (`#0168`). | – | – | – |
| `TextButton getFocusedButton()` | Returns the currently keyboard-focused `TextButton`, or `null` if none (`#0168`). | – | focused button or `null` | – |
| `StudioUndockedWindowManager.UndockedPanelWindow undockPanel(StudioUndockedWindowManager.DockablePanel panel, List<WindowManager.MonitorInfo> monitors, int targetMonitorIndex)` | Undocks a Studio workspace box onto an optional secondary/tertiary display monitor while maintaining strict OpenGL context isolation from Window B (`#0163`). | `panel`: Studio panel to detach<br>`monitors`: available display monitors<br>`targetMonitorIndex`: zero-based target monitor index | opened `StudioUndockedWindowManager.UndockedPanelWindow` | – |
| `boolean redockPanel(StudioUndockedWindowManager.DockablePanel panel)` | Re-docks a previously detached Studio panel window (`#0163`). | `panel`: Studio panel to reattach | `true` if the panel was previously undocked | – |
| `StudioUndockedWindowManager getUndockedWindowManager()` | Returns the multi-monitor undocking manager for Window A panels (`#0163`). | – | `StudioUndockedWindowManager` | – |

## `StudioWindowController.StudioView`

```text
static final enum StudioWindowController.StudioView
```

Active top-level Studio view in Window A.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MAIN_MENU` | Project Hub / Main Menu showing engine &amp; project versions, New Project, and Recent Projects. |
| `WORKSPACE` | Full 3-column Studio IDE workspace with Explorer, Linter, Live Variables, and Console. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StudioWindowController.StudioView[] values()` | – | – | – | – |
| `static StudioWindowController.StudioView valueOf(String name)` | – | `name` | – | – |

## `StudioWorkspaceAutoRecovery`

```text
final class StudioWorkspaceAutoRecovery
```

Crash-safe auto-recovery service periodically checkpointing dirty Studio editor buffers at a 30-second interval and restoring unsaved changes after abrupt termination (`#0150`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_BACKUP_INTERVAL_SECONDS` | `double` | `30.0` | Default auto-save backup cadence in seconds. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioWorkspaceAutoRecovery(Path projectRoot)` | Creates an auto-recovery manager storing temporary backups under `projectRoot/.studio_autosave` using `DEFAULT_BACKUP_INTERVAL_SECONDS`. | `projectRoot`: project root directory | – |
| `StudioWorkspaceAutoRecovery(Path projectRoot, double backupIntervalSeconds)` | Creates an auto-recovery manager with custom backup interval. | `projectRoot`: project root directory<br>`backupIntervalSeconds`: interval between periodic backups (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int tick(double dt, Map<Path, String> dirtyBuffers)` | Advances the backup timer and flushes all provided dirty buffers whenever the 30s interval elapses. | `dt`: elapsed frame delta in seconds<br>`dirtyBuffers`: map of target script path to unsaved editor text | number of backup files written on this tick (`0` if interval not yet reached) | `IOException`: if writing backup snapshots fails |
| `Path writeBackup(Path scriptFile, String content)` | Immediately writes an auto-recovery snapshot for `scriptFile`. | `scriptFile`: target script file<br>`content`: unsaved buffer contents | path to written recovery file | `IOException`: if writing fails |
| `boolean hasBackup(Path scriptFile)` | Checks whether a recovery snapshot exists for `scriptFile`. | `scriptFile`: target script file | `true` if an unsaved backup snapshot exists | – |
| `Optional<String> restoreBackup(Path scriptFile)` | Reads a pending recovery snapshot for `scriptFile`, if one exists. | `scriptFile`: target script file | optional recovered buffer text | `IOException`: if reading fails |
| `void clearBackup(Path scriptFile)` | Deletes the recovery snapshot for `scriptFile` (typically after an explicit `Ctrl+S` save). | `scriptFile`: saved script file | – | `IOException`: if deletion fails |
| `Map<String, String> listPendingBackups()` | Discovers all existing recovery snapshot files mapped by filename. | – | map of backup filename to snapshot contents | `IOException`: if scanning fails |

## `StudioWorkspaceState`

```text
final class StudioWorkspaceState
```

Persistent Studio workspace preferences model storing the last opened project, bounded recent-project history, auto-lint behavior, active Studio panel, layout preset, theme variant, UI scaling, onboarding state, user templates, and window dimensions. Persists atomically to JSON via Gson and provides fluent configuration builders, unmodifiable history views, and defensive normalization on load.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_RECENT_PROJECTS` | `int` | `10` | Maximum number of recent project paths retained in workspace preferences. |
| `DEFAULT_WINDOW_WIDTH` | `int` | `1600` | Default Studio window width in pixels. |
| `DEFAULT_WINDOW_HEIGHT` | `int` | `900` | Default Studio window height in pixels. |
| `DEFAULT_SELECTED_PANEL` | `String` | `"explorer"` | Default selected Studio panel identifier. |
| `DEFAULT_LAYOUT_PRESET` | `String` | `"DOCKING"` | Default Studio workspace layout preset. |
| `DEFAULT_THEME_VARIANT` | `String` | `"DARK_SLATE"` | Default Studio color theme identifier. |
| `MIN_UI_SCALE` | `float` | `0.8` | Minimum allowed Studio UI scale factor (`80%`). |
| `MAX_UI_SCALE` | `float` | `1.5` | Maximum allowed Studio UI scale factor (`150%`). |
| `DEFAULT_UI_SCALE` | `float` | `1.0` | Default Studio UI scale factor (`100%`). |
| `DEFAULT_TEMPLATE_TYPE` | `String` | `"FULL_DEMO"` | Default scaffolding template preset name (`#0086`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioWorkspaceState()` | Creates a `StudioWorkspaceState` initialized with default preferences. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path defaultPersistencePath()` | Returns the canonical user-home persistence path (`~/.kagayaki/studio.json`) used when Studio Window A exits (`#0086`). | – | normalized path to `~/.kagayaki/studio.json` | – |
| `static StudioWorkspaceState defaults()` | Creates a new `StudioWorkspaceState` with default Studio preferences. | – | default workspace state instance | – |
| `static StudioWorkspaceState.Builder builder()` | Returns a new fluent `Builder` initialized with default Studio preferences. | – | new builder instance | – |
| `StudioWorkspaceState.Builder toBuilder()` | Returns a `Builder` pre-populated with this state's current values. | – | copied builder instance | – |
| `static StudioWorkspaceState load(Path file)` | Loads and normalizes a `StudioWorkspaceState` from a JSON file. | `file`: source JSON file path (must not be `null`) | deserialized and normalized `StudioWorkspaceState` | `IOException`: if the file does not exist, cannot be read, or contains invalid JSON |
| `void save(Path file)` | Atomically serializes this workspace state as pretty-printed JSON to `file`, creating parent directories if needed. | `file`: destination JSON file path (must not be `null`) | – | `IOException`: if directory creation, temp-file write, or atomic move fails |
| `void recordOpenedProject(Path projectDir)` | Records `projectDir` as the most recently opened project, moving it to the front of `getRecentProjectPaths()` and bounding history to `MAX_RECENT_PROJECTS`. | `projectDir`: opened project directory (must not be `null`) | – | – |
| `Optional<String> getLastProjectPath()` | Returns the last opened project path if present. | – | optional last opened project path | – |
| `StudioWorkspaceState setLastProjectPath(String lastProjectPath)` | Sets the last opened project path (nullable or blank clears it). | `lastProjectPath`: last opened project path | `this` for fluent chaining | – |
| `List<String> getRecentProjectPaths()` | Returns an unmodifiable snapshot of recent project paths ordered from most recent to oldest. | – | unmodifiable list of recent project paths | – |
| `StudioWorkspaceState setRecentProjectPaths(List<String> recentProjectPaths)` | Replaces the recent project list, deduplicating blank entries and bounding to `MAX_RECENT_PROJECTS`. | `recentProjectPaths`: recent project paths (must not be `null`) | `this` for fluent chaining | – |
| `boolean isAutoLintOnReload()` | Returns whether automatic linting is enabled on live script reload. | – | `true` if auto-lint on reload is enabled | – |
| `StudioWorkspaceState setAutoLintOnReload(boolean autoLintOnReload)` | Sets whether automatic linting runs on live script reload. | `autoLintOnReload`: auto-lint toggle | `this` for fluent chaining | – |
| `String getSelectedPanel()` | Returns the currently selected Studio panel identifier. | – | non-blank selected panel identifier | – |
| `StudioWorkspaceState setSelectedPanel(String selectedPanel)` | Sets the active Studio panel identifier (falls back to `DEFAULT_SELECTED_PANEL` if null or blank). | `selectedPanel`: panel identifier | `this` for fluent chaining | – |
| `int getWindowWidth()` | Returns the preferred Studio window width in pixels. | – | positive window width | – |
| `StudioWorkspaceState setWindowWidth(int windowWidth)` | Sets the preferred Studio window width in pixels. | `windowWidth`: positive window width (`> 0`) | `this` for fluent chaining | – |
| `int getWindowHeight()` | Returns the preferred Studio window height in pixels. | – | positive window height | – |
| `StudioWorkspaceState setWindowHeight(int windowHeight)` | Sets the preferred Studio window height in pixels. | `windowHeight`: positive window height (`> 0`) | `this` for fluent chaining | – |
| `String getLayoutPreset()` | Returns the active Studio layout preset name (`DOCKING`, `COMPACT`, or `DEBUG`). | – | non-blank layout preset name | – |
| `StudioWorkspaceState setLayoutPreset(String layoutPreset)` | Sets the active Studio layout preset and updates default panel visibility weights. | `layoutPreset`: preset identifier (falls back to `DEFAULT_LAYOUT_PRESET` if null/blank) | `this` for fluent chaining | – |
| `Map<String, Boolean> getPanelVisibility()` | Returns an unmodifiable snapshot of panel visibility flags keyed by panel identifier. | – | unmodifiable panel visibility map | – |
| `StudioWorkspaceState setPanelVisible(String panelId, boolean visible)` | Updates visibility of an individual Studio panel. | `panelId`: panel key (`explorer`, `linter`, `variables`, `flowGraph`)<br>`visible`: visibility flag | `this` for fluent chaining | – |
| `String getThemeVariant()` | Returns the configured Studio theme variant name. | – | theme variant identifier | – |
| `StudioWorkspaceState setThemeVariant(String themeVariant)` | Sets the Studio theme variant name. | `themeVariant`: variant name (e.g., `DARK_SLATE`, `MIDNIGHT_HIGH_CONTRAST`, `DAYLIGHT`) | `this` for fluent chaining | – |
| `float getUiScale()` | Returns the Studio High-DPI UI scaling factor in `[0.80, 1.50]`. | – | clamped UI scale factor | – |
| `StudioWorkspaceState setUiScale(float uiScale)` | Sets the Studio UI scaling factor, clamped to `[0.80, 1.50]`. | `uiScale`: scale multiplier | `this` for fluent chaining | – |
| `boolean isOnboardingTourCompleted()` | Returns whether the Studio onboarding tour has been completed or skipped. | – | `true` if completed or dismissed | – |
| `StudioWorkspaceState setOnboardingTourCompleted(boolean onboardingTourCompleted)` | Marks whether the Studio onboarding tour has been completed or dismissed. | `onboardingTourCompleted`: completion state | `this` for fluent chaining | – |
| `List<String> getUserTemplatePaths()` | Returns an unmodifiable list of user-saved custom project template directories. | – | unmodifiable list of custom template directories | – |
| `StudioWorkspaceState recordUserTemplate(Path templateDir)` | Registers a custom user template directory path without duplicates. | `templateDir`: custom template directory path | `this` for fluent chaining | – |
| `String getSelectedTemplateType()` | Returns the persisted New-Project template preset name (`#0086`). | – | template preset name (never `null` or blank) | – |
| `StudioWorkspaceState setSelectedTemplateType(String templateType)` | Sets the persisted New-Project template preset name (`#0086`). | `templateType`: template preset identifier (blank resets to default) | `this` for fluent chaining | – |
| `boolean equals(Object obj)` | – | `obj` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `StudioWorkspaceState.Builder`

```text
static final class StudioWorkspaceState.Builder
```

Fluent builder for constructing `StudioWorkspaceState` instances.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StudioWorkspaceState.Builder lastProjectPath(String lastProjectPath)` | Sets the last opened project path. | `lastProjectPath`: last opened project path (nullable) | `this` | – |
| `StudioWorkspaceState.Builder recentProjectPaths(List<String> recentProjectPaths)` | Sets the recent project path list. | `recentProjectPaths`: recent project paths (must not be `null`) | `this` | – |
| `StudioWorkspaceState.Builder autoLintOnReload(boolean autoLintOnReload)` | Sets whether auto-lint on reload is enabled. | `autoLintOnReload`: auto-lint toggle | `this` | – |
| `StudioWorkspaceState.Builder selectedPanel(String selectedPanel)` | Sets the selected Studio panel identifier. | `selectedPanel`: panel identifier | `this` | – |
| `StudioWorkspaceState.Builder layoutPreset(String layoutPreset)` | Sets the Studio layout preset name. | `layoutPreset`: preset identifier | `this` | – |
| `StudioWorkspaceState.Builder panelVisibility(Map<String, Boolean> panelVisibility)` | Sets the panel visibility map. | `panelVisibility`: visibility map | `this` | – |
| `StudioWorkspaceState.Builder themeVariant(String themeVariant)` | Sets the Studio theme variant name. | `themeVariant`: theme variant identifier | `this` | – |
| `StudioWorkspaceState.Builder uiScale(float uiScale)` | Sets the Studio UI scale factor. | `uiScale`: scale multiplier clamped to `[0.80, 1.50]` | `this` | – |
| `StudioWorkspaceState.Builder onboardingTourCompleted(boolean onboardingTourCompleted)` | Sets whether the Studio onboarding tour has been completed. | `onboardingTourCompleted`: tour completion flag | `this` | – |
| `StudioWorkspaceState.Builder userTemplatePaths(List<String> userTemplatePaths)` | Sets custom user template directory paths. | `userTemplatePaths`: user template paths | `this` | – |
| `StudioWorkspaceState.Builder windowWidth(int windowWidth)` | Sets the preferred Studio window width in pixels. | `windowWidth`: positive window width (`> 0`) | `this` | – |
| `StudioWorkspaceState.Builder windowHeight(int windowHeight)` | Sets the preferred Studio window height in pixels. | `windowHeight`: positive window height (`> 0`) | `this` | – |
| `StudioWorkspaceState.Builder selectedTemplateType(String selectedTemplateType)` | Sets the preferred New-Project template preset name. | `selectedTemplateType`: template preset name | `this` | – |
| `StudioWorkspaceState build()` | Builds a normalized `StudioWorkspaceState`. | – | configured `StudioWorkspaceState` | – |

## `SubtitleExporter`

```text
final class SubtitleExporter
```

Untertitel als SRT, WebVTT und ASS (`#2688`); `{color=#rrggbb}` bleibt als Farbe erhalten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String srt(List<VoiceSubtitleSyncService.SubtitleCue> cues)` | Schreibt SubRip. | `cues`: Untertitel | SubRip-Text | – |
| `static String vtt(List<VoiceSubtitleSyncService.SubtitleCue> cues)` | Schreibt WebVTT. | `cues`: Untertitel | WebVTT-Text | – |
| `static String ass(List<VoiceSubtitleSyncService.SubtitleCue> cues)` | Schreibt ASS. | `cues`: Untertitel | Advanced-SubStation-Alpha-Text | – |

## `SubtitleReadabilityCheck`

```text
final class SubtitleReadabilityCheck
```

Zwei-Zeilen-Grenze und Lesetempo von Untertiteln (`#2690`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_LINES` | `int` | `2` | Höchstzahl der Zeilen je Untertitel. |
| `MAX_CHARS_PER_LINE` | `int` | `42` | Höchstzahl der Zeichen je Zeile. |
| `MAX_CPS` | `double` | `20.0` | Höchstes Lesetempo in Zeichen je Sekunde. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<QaFinding> check(List<VoiceSubtitleSyncService.SubtitleCue> cues)` | Prüft die Lesbarkeit der Untertitel. | `cues`: Untertitel | `SUBTITLE_LINE_LIMIT` und `SUBTITLE_CPS` mit Timecode und Überschuss | – |

## `SubtitleRetimer`

```text
final class SubtitleRetimer
```

Verschiebt Untertitel, wenn eine Aufnahme am Anfang gekürzt oder verlängert wurde (`#2745`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<VoiceSubtitleSyncService.SubtitleCue> retime(List<VoiceSubtitleSyncService.SubtitleCue> cues, Path oldTake, Path newTake)` | Passt Untertitel an eine neue Aufnahme an. | `cues`: Untertitel zur alten Aufnahme<br>`oldTake`: alte Aufnahme<br>`newTake`: neu gemasterte Aufnahme | verschobene Untertitel | `IOException`: wenn eine Aufnahme nicht lesbar ist |

## `SymbolicStoryExecutor`

```text
final class SymbolicStoryExecutor
```

Ermittelt für jedes erreichbare Ende eine Entscheidungsfolge samt Flag-Belegung (`#5409`). Die Suche läuft als Breitensuche über den Zustandsraum der echten `ScriptRuntime` (Position, Aufrufstapel, Variablen) und liefert damit je Ende eine kürzeste Folge. Es wird kein SMT-Solver eingesetzt. Texteingaben werden mit den Zeichenkettenliteralen der Skriptbedingungen, dem Vorgabewert und einem Fremdwert belegt. Nicht erfasst sind Bedingungen auf `persistent`-Daten aus früheren Spielständen; bei Zufallsanweisungen gilt die Folge nur für den Zufallsstartwert `{@value #SEED}`. `Exploration#complete()` ist nur dann wahr, wenn das Zustandslimit nicht erreicht wurde und kein Zufall im Spiel ist.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SEED` | `long` | `5409` | Zufallsstartwert aller Durchläufe. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SymbolicStoryExecutor(VJavaAst.ProjectAst project, String entryLabel)` | Erzeugt den Ausführer mit höchstens 20 000 Zuständen. | `project`: geladenes Projekt<br>`entryLabel`: Startlabel | – |
| `SymbolicStoryExecutor(VJavaAst.ProjectAst project, String entryLabel, int maxStates)` | Erzeugt den Ausführer. | `project`: geladenes Projekt<br>`entryLabel`: Startlabel<br>`maxStates`: maximale Zahl untersuchter Zustände | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SymbolicStoryExecutor.Exploration explore()` | Untersucht den Zustandsraum. | – | Nachweise je erreichbarem Ende | – |
| `String endingOf(List<StoryDecision> decisions)` | Spielt eine Entscheidungsfolge ab. | `decisions`: Folge | End-Label oder `null`, wenn die Story danach noch nicht beendet ist | – |

## `SymbolicStoryExecutor.Exploration`

```text
static final record SymbolicStoryExecutor.Exploration
```

Ergebnis der Suche.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `endings` | `Map<String, SymbolicStoryExecutor.Witness>` | End-Label auf Nachweis |
| `states` | `int` | Zahl untersuchter Zustände |
| `complete` | `boolean` | ob der Zustandsraum vollständig untersucht wurde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Exploration(Map<String, SymbolicStoryExecutor.Witness> endings, int states, boolean complete)` | – | `endings`<br>`states`<br>`complete` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, SymbolicStoryExecutor.Witness> endings()` | – | – | – | – |
| `int states()` | – | – | – | – |
| `boolean complete()` | – | – | – | – |

## `SymbolicStoryExecutor.Witness`

```text
static final record SymbolicStoryExecutor.Witness
```

Nachweis für ein Ende.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ending` | `String` | Label, in dem die Story endet |
| `decisions` | `List<StoryDecision>` | Entscheidungsfolge ab dem Startlabel |
| `flags` | `Map<String, Object>` | Variablenbelegung am Ende |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Witness(String ending, List<StoryDecision> decisions, Map<String, Object> flags)` | – | `ending`<br>`decisions`<br>`flags` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String ending()` | – | – | – | – |
| `List<StoryDecision> decisions()` | – | – | – | – |
| `Map<String, Object> flags()` | – | – | – | – |

## `SyntheticSpeechPlaceholderGenerator`

```text
final class SyntheticSpeechPlaceholderGenerator
```

Erzeugt lokal und ohne Netzverbindung Platzhalter-Sprachclips für das Prototyping (`#1420`). Jedes Zeichen belegt einen festen Zeitabschnitt von 80 ms bei Sprechtempo 1,0; Vokale werden als gedämpfte Sinustöne in der gewählten Tonhöhe gesprochen, Konsonanten als kurzes leises Rauschen und Leerzeichen als Pause. Die Länge der WAV-Datei ist damit exakt proportional zur Textlänge. Ausgabe ist 16-Bit-Mono-PCM mit 16 kHz, ohne `java.awt`. Lip-Sync-Spuren erzeugt diese Klasse nicht.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SAMPLE_RATE` | `int` | `16000` | Abtastrate der Platzhalter-Clips in Hertz. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int frameCount(String text, SyntheticSpeechPlaceholderGenerator.Voice voice)` | Anzahl der Sample-Frames für einen Text. | `text`: Text, dessen Zeichen je einen Zeitabschnitt belegen<br>`voice`: Sprechparameter | Anzahl der Frames (Länge in Samples bei Mono) | – |
| `static byte[] generateWav(String text, SyntheticSpeechPlaceholderGenerator.Voice voice)` | Erzeugt einen Platzhalter-Clip als WAV-Datei. | `text`: Text des Clips<br>`voice`: Sprechparameter | vollständige RIFF/WAVE-Datei | – |
| `static List<Path> writeBatch(List<String> lines, SyntheticSpeechPlaceholderGenerator.Voice voice, Path outDir)` | Schreibt je Zeile einen Platzhalter-Clip als `line-NNN.wav` in ein Verzeichnis. | `lines`: Textzeilen, eine Datei je Zeile<br>`voice`: Sprechparameter für alle Zeilen<br>`outDir`: Zielverzeichnis, wird angelegt falls nötig | Pfade der geschriebenen Dateien in Zeilenreihenfolge | `IOException`: wenn eine Datei nicht geschrieben werden kann |

## `SyntheticSpeechPlaceholderGenerator.Voice`

```text
static final record SyntheticSpeechPlaceholderGenerator.Voice
```

Sprechparameter eines Platzhalter-Clips.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rate` | `double` | Sprechtempo, 0,5 bis 2,0 (größer ist schneller) |
| `pitchHz` | `double` | Grundfrequenz der Vokale in Hertz, 60 bis 400 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Voice(double rate, double pitchHz)` | Prüft die Sprechparameter. | `rate`<br>`pitchHz` | `IllegalArgumentException`: wenn ein Wert außerhalb des zulässigen Bereichs liegt |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double rate()` | – | – | – | – |
| `double pitchHz()` | – | – | – | – |

## `TabularAligner`

```text
final class TabularAligner
```

Richtet eine Zahlenspalte am Dezimaltrennzeichen der Sprache aus (`#2723`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] offsets(List<String> cells, Locale locale, ToDoubleFunction<String> width)` | Berechnet die Einzüge einer Zahlenspalte. | `cells`: Zellen der Spalte<br>`locale`: Sprache, bestimmt das Dezimaltrennzeichen<br>`width`: gemessene Textbreite | Einzug je Zelle, sodass alle Trennzeichen (bzw. Zahlenenden) übereinanderstehen | – |

## `TabularLocalizationBridge`

```text
final class TabularLocalizationBridge
```

CSV/TSV- und XLSX-Lokalisierungsbrücke mit Spaltenschutz (`#2646`). Tabellenaufbau: `id`, `context`, `original`, `comment`, danach eine Spalte je Sprache. `id`, `context` und `original` sind schreibgeschützt. Beim Import gelten die Werte aus der Referenz (dem Projektstand), nicht die Datei. Geänderte Kontext- oder Originalspalten werden ignoriert und mit `CODE_READONLY_CHANGED` gemeldet. Zellen mit Formel (Text beginnt mit `=` oder XLSX-Formelzelle) werden ignoriert (`CODE_FORMULA_IGNORED`). Eine ungültige oder unbekannte ID verwirft die Zeile und meldet `CODE_CORRUPT_ROW_ID` mit der Zeilennummer (bei CSV/TSV die physische Zeile des Datensatzes, bei XLSX die Excel-Zeile). CSV und TSV werden als UTF-8 mit BOM geschrieben; das BOM zählt nicht als Zeile. Kommentare sind eine eigene Spalte (`comment`) und keine Excel-Notizen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CODE_CORRUPT_ROW_ID` | `String` | `"CORRUPT_ROW_ID"` | Diagnosecode für ungültige oder unbekannte Zeilen-IDs. |
| `CODE_READONLY_CHANGED` | `String` | `"READONLY_COLUMN_CHANGED"` | Diagnosecode für geänderte, ignorierte schreibgeschützte Spalten. |
| `CODE_FORMULA_IGNORED` | `String` | `"FORMULA_CELL_IGNORED"` | Diagnosecode für ignorierte Formelzellen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TabularLocalizationBridge()` | Erstellt eine `TabularLocalizationBridge`; die Klasse besitzt nur statische Methoden. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] export(List<TabularLocalizationBridge.LocRow> rows, List<String> languages, TabularLocalizationBridge.Format format)` | Exportiert Zeilen als Tabelle im gewünschten Format. | `rows`: Übersetzungszeilen<br>`languages`: Sprachkürzel in Spaltenreihenfolge<br>`format`: Zielformat | Dateiinhalt als Bytes | `IOException`: bei Fehlern beim XLSX-Schreiben<br>`NullPointerException`: wenn ein Argument `null` ist |
| `static TabularLocalizationBridge.ImportResult importTable(byte[] data, TabularLocalizationBridge.Format format, List<TabularLocalizationBridge.LocRow> reference)` | Importiert eine exportierte Tabelle gegen den Projektstand. | `data`: Dateiinhalt<br>`format`: Format der Datei<br>`reference`: Referenzzeilen (Projektstand) je ID; bestimmen Kontext und Original | übernommene Zeilen und Befunde | `IOException`: bei ungültiger Kopfzeile, ungültigem XLSX oder unlesbarer Datei<br>`NullPointerException`: wenn ein Argument `null` ist |

## `TabularLocalizationBridge.Format`

```text
static final enum TabularLocalizationBridge.Format
```

Unterstützte Dateiformate.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CSV` | Komma-getrennt, UTF-8 mit BOM. |
| `TSV` | Tab-getrennt, UTF-8 mit BOM. |
| `XLSX` | Office Open XML, erstes Arbeitsblatt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TabularLocalizationBridge.Format[] values()` | – | – | – | – |
| `static TabularLocalizationBridge.Format valueOf(String name)` | – | `name` | – | – |

## `TabularLocalizationBridge.ImportResult`

```text
static final record TabularLocalizationBridge.ImportResult
```

Ergebnis eines Imports.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rows` | `List<TabularLocalizationBridge.LocRow>` | übernommene Zeilen mit Referenzwerten für geschützte Spalten |
| `issues` | `List<TabularLocalizationBridge.Issue>` | Befunde in Dateireihenfolge |
| `languages` | `List<String>` | Sprachkürzel aus der Kopfzeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImportResult(List<TabularLocalizationBridge.LocRow> rows, List<TabularLocalizationBridge.Issue> issues, List<String> languages)` | Erzeugt ein unveränderliches Ergebnis. | `rows`: übernommene Zeilen<br>`issues`: Befunde<br>`languages`: Sprachkürzel | `NullPointerException`: wenn ein Argument `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<TabularLocalizationBridge.LocRow> rows()` | – | – | – | – |
| `List<TabularLocalizationBridge.Issue> issues()` | – | – | – | – |
| `List<String> languages()` | – | – | – | – |

## `TabularLocalizationBridge.Issue`

```text
static final record TabularLocalizationBridge.Issue
```

Ein Befund beim Import.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rowNumber` | `int` | Zeilennummer (CSV/TSV: physische Zeile, XLSX: Excel-Zeile) |
| `code` | `String` | Diagnosecode |
| `message` | `String` | Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Issue(int rowNumber, String code, String message)` | Prüft die Felder. | `rowNumber`: Zeilennummer<br>`code`: Diagnosecode<br>`message`: Beschreibung | `NullPointerException`: wenn `code` oder `message` `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int rowNumber()` | – | – | – | – |
| `String code()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `TabularLocalizationBridge.LocRow`

```text
static final record TabularLocalizationBridge.LocRow
```

Eine Übersetzungszeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Zeilen-ID |
| `context` | `String` | Kontext (schreibgeschützt) |
| `original` | `String` | Originaltext (schreibgeschützt) |
| `comment` | `String` | Kommentar des Übersetzers |
| `translations` | `Map<String, String>` | Übersetzungen je Sprachkürzel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LocRow(String id, String context, String original, String comment, Map<String, String> translations)` | Prüft Pflichtfelder und kopiert die Übersetzungen. | `id`: ID<br>`context`: Kontext<br>`original`: Originaltext<br>`comment`: Kommentar<br>`translations`: Übersetzungen | `NullPointerException`: wenn ein Feld `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String context()` | – | – | – | – |
| `String original()` | – | – | – | – |
| `String comment()` | – | – | – | – |
| `Map<String, String> translations()` | – | – | – | – |

## `TargetBuildPlanner`

```text
final class TargetBuildPlanner
```

Erstellt den Build-Plan eines `TargetTriple` (`#5426`); Einstiegspunkt des Gradle-Tasks `buildTarget -Ptarget=<triple>`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PLAN_FILE` | `String` | `"build-plan.properties"` | Dateiname des geschriebenen Plans. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TargetBuildPlanner.Plan plan(TargetTriple target)` | Leitet den Plan für ein Ziel ab. | `target`: Ziel | Plan | – |
| `static Path writePlan(TargetTriple target, Path outputRoot)` | Schreibt den Plan nach `<outputRoot>/<triple>/build-plan.properties`. | `target`: Ziel<br>`outputRoot`: Ausgabewurzel | Pfad der Plandatei | `IOException`: bei Schreibfehlern |
| `static void main(String[] args)` | CLI: `TargetBuildPlanner <triple> <outputRoot>`. | `args`: Ziel-Tripel und Ausgabewurzel | – | `IOException`: bei Schreibfehlern |

## `TargetBuildPlanner.Plan`

```text
static final record TargetBuildPlanner.Plan
```

Build-Plan eines Ziels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `TargetTriple` | Ziel |
| `modules` | `List<BuildModule>` | ausgewählte Module |
| `natives` | `Optional<String>` | Native-Classifier bzw. ABI-Verzeichnis |
| `renderBackend` | `String` | einfacher Klassenname des Render-Backends |
| `shaderDialect` | `ShaderDialect` | Shader-Dialekt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Plan(TargetTriple target, List<BuildModule> modules, Optional<String> natives, String renderBackend, ShaderDialect shaderDialect)` | Kopiert die Modulliste. | `target`: Ziel<br>`modules`: ausgewählte Module<br>`natives`: Native-Classifier<br>`renderBackend`: Render-Backend<br>`shaderDialect`: Shader-Dialekt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toProperties()` | Deterministische Properties-Darstellung. | – | Text mit `target`, `modules`, `natives`, `renderBackend`, `shaderDialect` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TargetTriple target()` | – | – | – | – |
| `List<BuildModule> modules()` | – | – | – | – |
| `Optional<String> natives()` | – | – | – | – |
| `String renderBackend()` | – | – | – | – |
| `ShaderDialect shaderDialect()` | – | – | – | – |

## `TargetProfile`

```text
final record TargetProfile
```

Zielgerät der Geräteprofil-Bibliothek (`#5486`), Maße im Querformat in physischen Pixeln. Die Werte sind gerundete Herstellerangaben bzw. Näherungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Profil-ID |
| `name` | `String` | Anzeigename |
| `category` | `String` | `web`, `desktop`, `phone`, `tablet` oder `handheld` |
| `platform` | `String` | Plattformfamilie |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |
| `dpi` | `int` | Pixeldichte |
| `safeArea` | `TargetProfile.SafeInsets` | Abstände des sicheren Bereichs vom Rand |
| `gpuClass` | `String` | `low`, `mid` oder `high` |
| `textureLimit` | `int` | größte Texturkante in Pixeln |
| `singleThread` | `boolean` | ob das Ziel nur einen Thread bietet |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TargetProfile(String id, String name, String category, String platform, int width, int height, int dpi, TargetProfile.SafeInsets safeArea, String gpuClass, int textureLimit, boolean singleThread)` | – | `id`<br>`name`<br>`category`<br>`platform`<br>`width`<br>`height`<br>`dpi`<br>`safeArea`<br>`gpuClass`<br>`textureLimit`<br>`singleThread` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `String category()` | – | – | – | – |
| `String platform()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int dpi()` | – | – | – | – |
| `TargetProfile.SafeInsets safeArea()` | – | – | – | – |
| `String gpuClass()` | – | – | – | – |
| `int textureLimit()` | – | – | – | – |
| `boolean singleThread()` | – | – | – | – |

## `TargetProfile.SafeInsets`

```text
static final record TargetProfile.SafeInsets
```

Abstände vom Bildschirmrand in Pixeln.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `left` | `int` | links |
| `top` | `int` | oben |
| `right` | `int` | rechts |
| `bottom` | `int` | unten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SafeInsets(int left, int top, int right, int bottom)` | – | `left`<br>`top`<br>`right`<br>`bottom` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int left()` | – | – | – | – |
| `int top()` | – | – | – | – |
| `int right()` | – | – | – | – |
| `int bottom()` | – | – | – | – |

## `TargetTriple`

```text
final record TargetTriple
```

Ziel-Deskriptor `<os>-<arch>` für Cross-Builds (`#5426`), z. B. `macos-aarch64`, `linux-x86_64`, `windows-x86_64`, `web-wasm32`, `android-arm64`. Aus dem Tripel leitet die Build-Pipeline LWJGL-Natives, Render-Backend, Shader-Dialekt und die Menge der lauffähigen `BuildModule`s ab.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `os` | `TargetTriple.Os` | Betriebssystem |
| `arch` | `TargetTriple.Arch` | Architektur |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TargetTriple(TargetTriple.Os os, TargetTriple.Arch arch)` | Validiert die Kombination. | `os`: Betriebssystem<br>`arch`: Architektur | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TargetTriple parse(String text)` | Parst `<os>-<arch>` (Groß-/Kleinschreibung egal). | `text`: Tripel, z. B. `web-wasm32` | Ziel | `IllegalArgumentException`: bei unbekanntem Format, Betriebssystem, Architektur oder Kombination |
| `String id()` | Kanonische ID, z. B. `macos-aarch64`. | – | ID | – |
| `String toString()` | – | – | – | – |
| `boolean isWeb()` | Gibt an, ob das Ziel ein Browser ist. | – | `true` für `web-*` | – |
| `Optional<String> nativesClassifier()` | Native Bibliotheken des Ziels: LWJGL-Classifier auf Desktop, JNI-ABI-Verzeichnis auf Android, leer im Web. | – | Classifier bzw. ABI-Verzeichnis | – |
| `Class<? extends RenderDevice> renderBackend()` | Render-Backend des Ziels. | – | Backend-Klasse | – |
| `ShaderDialect shaderDialect()` | Shader-Dialekt des Ziels. | – | Dialekt | – |
| `Set<BuildModule> modules()` | Alle auf dem Ziel lauffähigen Module. | – | Module in Deklarationsreihenfolge | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TargetTriple.Os os()` | – | – | – | – |
| `TargetTriple.Arch arch()` | – | – | – | – |

## `TargetTriple.Arch`

```text
static final enum TargetTriple.Arch
```

Zielarchitektur.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AARCH64` | 64-Bit-ARM (Desktop-Bezeichnung). |
| `X86_64` | 64-Bit-x86. |
| `WASM32` | 32-Bit-WebAssembly. |
| `ARM64` | 64-Bit-ARM (Android-Bezeichnung). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TargetTriple.Arch[] values()` | – | – | – | – |
| `static TargetTriple.Arch valueOf(String name)` | – | `name` | – | – |

## `TargetTriple.Os`

```text
static final enum TargetTriple.Os
```

Zielbetriebssystem.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MACOS` | macOS. |
| `LINUX` | Linux. |
| `WINDOWS` | Windows. |
| `WEB` | Browser (WebAssembly). |
| `ANDROID` | Android. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TargetTriple.Os[] values()` | – | – | – | – |
| `static TargetTriple.Os valueOf(String name)` | – | `name` | – | – |

## `TbxGlossary`

```text
final record TbxGlossary
```

Terminologiedatenbank im TBX-Basic-Format (ISO 30042, `termEntry`/`langSet`/`tig`) für den `GlossaryVerifier` (`#2640`). Gelesen werden `term`, `descrip` und die `termNote`-Typen `administrativeStatus`/`normativeAuthorization`, `grammaticalGender`, `grammaticalNumber` und `partOfSpeech`. DTD und externe Entities werden nicht aufgelöst. Ein `tig` mit `grammaticalNumber=plural` nennt die Pluralform des unmittelbar vorangehenden Singular-`tig` desselben `langSet`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entries` | `List<TbxGlossary.Entry>` | Begriffseinträge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TbxGlossary(List<TbxGlossary.Entry> entries)` | – | `entries` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TbxGlossary load(Path file)` | Lädt eine TBX-Datei. | `file`: Datei | Glossar | `IOException`: bei Lesefehlern oder ungültigem XML |
| `static TbxGlossary parse(InputStream in)` | Liest TBX aus einem Stream. | `in`: Quelle | Glossar | `IOException`: bei ungültigem XML oder ohne `termEntry`-fähige Wurzel |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<TbxGlossary.Entry> entries()` | – | – | – | – |

## `TbxGlossary.Entry`

```text
static final record TbxGlossary.Entry
```

Ein `termEntry`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Kennung oder leerer Text |
| `description` | `String` | erster `descrip`-Text oder leerer Text |
| `languages` | `List<TbxGlossary.LangSet>` | Sprachblöcke |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String id, String description, List<TbxGlossary.LangSet> languages)` | – | `id`<br>`description`<br>`languages` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String description()` | – | – | – | – |
| `List<TbxGlossary.LangSet> languages()` | – | – | – | – |

## `TbxGlossary.LangSet`

```text
static final record TbxGlossary.LangSet
```

Benennungen einer Sprache.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `language` | `String` | Sprachcode |
| `terms` | `List<TbxGlossary.Term>` | Benennungen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LangSet(String language, List<TbxGlossary.Term> terms)` | – | `language`<br>`terms` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String language()` | – | – | – | – |
| `List<TbxGlossary.Term> terms()` | – | – | – | – |

## `TbxGlossary.Term`

```text
static final record TbxGlossary.Term
```

Eine Benennung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Benennung in Grundform |
| `plural` | `String` | Pluralform oder `null` |
| `gender` | `String` | `masculine`, `feminine`, `neuter` oder `null` |
| `partOfSpeech` | `String` | Wortart oder `null` |
| `forbidden` | `boolean` | `true` bei Status „deprecated“, „superseded“, „notRecommended“ oder „forbidden“ |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Term(String text, String plural, String gender, String partOfSpeech, boolean forbidden)` | – | `text`<br>`plural`<br>`gender`<br>`partOfSpeech`<br>`forbidden` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `String plural()` | – | – | – | – |
| `String gender()` | – | – | – | – |
| `String partOfSpeech()` | – | – | – | – |
| `boolean forbidden()` | – | – | – | – |

## `TeaVmReflectionScanner`

```text
final class TeaVmReflectionScanner
```

Ermittelt per Bytecode-Analyse die von Gson und `Class.forName` benötigten Klassen (`#5469`). Erfasst werden Klassenkonstanten vor `Gson.fromJson`, Typargumente von `TypeToken`-Unterklassen, eine Ebene von Hilfsmethoden mit `Class`-Parameter und String-Konstanten vor `Class.forName`; danach transitiv alle Feldtypen. Nicht auflösbare Aufrufstellen werden gemeldet. `scanEngineJson` liefert die im Web-Build erprobte Liste.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TeaVmReflectionScanner.Report scanEngine(Map<String, byte[]> extra)` | Analysiert den Produktionscode der Engine und zusätzliche Klassen. | `extra`: zusätzlicher Bytecode je binärem Namen, z. B. aus Java-Blöcken | Bericht | `IOException`: bei Lesefehlern |
| `static TeaVmReflectionScanner.Report scanEngineJson(Map<String, byte[]> extra)` | Wie `scanEngine(Map)`, aber nur mit den per Gson deserialisierten Typen samt Feldtypen (ohne `Class.forName`-Wurzeln): die Keep-Liste für die Projekt-JSON-Typen des Web-Builds. | `extra`: zusätzlicher Bytecode je binärem Namen | Bericht | `IOException`: bei Lesefehlern |
| `static TeaVmReflectionScanner.Report scan(Map<String, byte[]> bytecode, ClassLoader loader)` | Analysiert die übergebenen Klassen. | `bytecode`: Bytecode je binärem Namen<br>`loader`: Loader, der die gefundenen Typen für die Feldanalyse auflöst | Bericht | `IOException`: bei ungültigem Bytecode |
| `static void write(TeaVmReflectionScanner.Report report, Path file)` | Schreibt die Keep-Konfiguration. | `report`: Ergebnis<br>`file`: Zieldatei | – | `IOException`: bei Schreibfehlern |

## `TeaVmReflectionScanner.Report`

```text
static final record TeaVmReflectionScanner.Report
```

Ergebnis einer Analyse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `classes` | `SortedSet<String>` | zu erhaltende Klassen (binäre Namen) |
| `unresolved` | `SortedSet<String>` | Methoden mit `fromJson`, deren Zieltyp nicht bestimmt werden konnte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(SortedSet<String> classes, SortedSet<String> unresolved)` | – | `classes`<br>`unresolved` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toKeepConfig()` | Keep-Konfiguration als JSON. | – | JSON mit `preservedClasses` und `unresolved` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SortedSet<String> classes()` | – | – | – | – |
| `SortedSet<String> unresolved()` | – | – | – | – |

## `TelemetryCorrelator`

```text
final class TelemetryCorrelator
```

Korreliert Frame-Spikes mit Ereignissen auf gemeinsamer Mikrosekunden-Zeitachse (`#1348`). Ein Frame über dem Schwellwert wird dem zeitlich nächsten Ereignis (Szenenwechsel, Asset-Upload, GC-Pause, Label-Wechsel) im Toleranzfenster zugeordnet; ohne Treffer bleibt die Zuordnung leer.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<TelemetryCorrelator.Correlation> correlate(List<TelemetryCorrelator.FrameSample> frames, List<TelemetryCorrelator.Event> events, double spikeMillis, long windowMicros)` | Ordnet jeden Frame über dem Schwellwert dem nächsten Ereignis innerhalb des Fensters zu. | `frames`: Frame-Messungen, aufsteigend nach Zeit<br>`events`: Ereignisse, beliebige Reihenfolge<br>`spikeMillis`: Schwellwert in Millisekunden<br>`windowMicros`: maximale Entfernung zwischen Frame und Ereignis in Mikrosekunden | Zuordnungen je Spike in Frame-Reihenfolge | – |

## `TelemetryCorrelator.Correlation`

```text
static final record TelemetryCorrelator.Correlation
```

Zuordnung eines Spikes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `frame` | `TelemetryCorrelator.FrameSample` | der Spike-Frame |
| `cause` | `TelemetryCorrelator.Event` | nächstes Ereignis im Fenster, `null` wenn keines zugeordnet werden konnte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Correlation(TelemetryCorrelator.FrameSample frame, TelemetryCorrelator.Event cause)` | – | `frame`<br>`cause` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TelemetryCorrelator.FrameSample frame()` | – | – | – | – |
| `TelemetryCorrelator.Event cause()` | – | – | – | – |

## `TelemetryCorrelator.Event`

```text
static final record TelemetryCorrelator.Event
```

Ereignis auf der Zeitachse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `timeMicros` | `long` | Zeitpunkt in Mikrosekunden |
| `kind` | `String` | Art, z. B. `scene`, `asset-upload`, `gc`, `label` |
| `detail` | `String` | Detail, z. B. Szenen- oder Assetname |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Event(long timeMicros, String kind, String detail)` | Prüft die Pflichtfelder. | `timeMicros`<br>`kind`<br>`detail` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long timeMicros()` | – | – | – | – |
| `String kind()` | – | – | – | – |
| `String detail()` | – | – | – | – |

## `TelemetryCorrelator.FrameSample`

```text
static final record TelemetryCorrelator.FrameSample
```

Frame-Messung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `timeMicros` | `long` | Zeitpunkt des Frame-Endes in Mikrosekunden |
| `frameMillis` | `double` | Frame-Zeit in Millisekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameSample(long timeMicros, double frameMillis)` | – | `timeMicros`<br>`frameMillis` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long timeMicros()` | – | – | – | – |
| `double frameMillis()` | – | – | – | – |

## `TemplateBotRunner`

```text
final class TemplateBotRunner
```

Deterministische Headless-Playthrough-Engine für Vorlagen (`#3023`). Ein skriptgesteuerter Bot wählt mit festem `SeededRandom`-Seed in jedem 60-Hz-Tick eine Aktion – Bewegung (über die Input-Map des Manifests), Kampf, Kartenwahl, Dialog/Menüwahl im `ScriptRuntime` oder einen Genre-Modul-Befehl – und führt anschließend alle aktiven Genre-Module (`GenreSubsystemRegistry`) sowie die Skriptzeit um einen festen Schritt weiter. Nach jedem Tick fließt ein kanonischer Zustandsdatensatz in eine fortlaufende SHA-256-Prüfsumme; gleicher Seed ergibt bitidentische Prüfsummen. Nicht-primitive Skriptvariablen (Java-Objekte aus `@->{ }<<`-Blöcken) gehen nur mit ihrem Klassennamen in die Prüfsumme ein, da ihre `toString()`-Darstellung Identitäts-Hashes enthalten kann.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TICK_SECONDS` | `double` | `0.016666666666666666` | Fester Simulationsschritt in Sekunden (60 Hz). |
| `CHECKPOINT_INTERVAL` | `int` | `500` | Abstand der Zwischen-Prüfsummen in Ticks. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TemplateBotRunner()` | Erzeugt einen Runner. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TemplateBotRunner.BotRun run(Path templateDir, TemplateManifest manifest)` | Führt einen Lauf mit dem Bot-Profil des Manifests aus. | `templateDir`: Vorlagen-Wurzel<br>`manifest`: validiertes Manifest | Ergebnis | – |
| `TemplateBotRunner.BotRun run(Path templateDir, TemplateManifest manifest, long seed, int ticks)` | Führt einen deterministischen Bot-Lauf aus. | `templateDir`: Vorlagen-Wurzel (mit `project.vjava.json`)<br>`manifest`: validiertes Manifest<br>`seed`: PRNG-Seed<br>`ticks`: Anzahl Ticks (`> 0`) | Ergebnis mit Prüfsummen | – |

## `TemplateBotRunner.BotAction`

```text
static final enum TemplateBotRunner.BotAction
```

Aktionskategorie des Bots.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MOVE` | Bewegungseingabe über `move_*`-Aktionen der Input-Map. |
| `COMBAT` | Kampfaktion (Grid-/Party-Modul oder eingebautes Duell). |
| `CARDS` | Kartenwahl im Deckbuilding-Modul. |
| `DIALOGUE` | Dialog fortsetzen bzw. Menüoption wählen. |
| `GENRE` | Sonstiger Befehl eines aktiven Genre-Moduls. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TemplateBotRunner.BotAction[] values()` | – | – | – | – |
| `static TemplateBotRunner.BotAction valueOf(String name)` | – | `name` | – | – |

## `TemplateBotRunner.BotRun`

```text
static final record TemplateBotRunner.BotRun
```

Ergebnis eines Bot-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `templateId` | `String` | Vorlagen-ID |
| `seed` | `long` | verwendeter Seed |
| `ticks` | `int` | simulierte Ticks |
| `finalChecksum` | `String` | SHA-256 über alle Tick-Zustände (hexadezimal) |
| `checkpoints` | `List<String>` | Zwischen-Prüfsummen alle `CHECKPOINT_INTERVAL` Ticks |
| `actionCounts` | `SortedMap<String, Integer>` | Anzahl ausgeführter Aktionen je Kategorie |
| `dialogueSteps` | `int` | fortgesetzte Dialogzeilen |
| `choicesTaken` | `int` | gewählte Menüoptionen |
| `scriptRestarts` | `int` | Neustarts nach Skriptende |
| `errors` | `List<String>` | aufgetretene Laufzeitfehler (leer = sauber) |
| `finalState` | `SortedMap<String, String>` | kanonischer Endzustand |
| `variables` | `SortedMap<String, Object>` | primitive Skriptvariablen am Ende (Zahlen, Strings, Booleans; ohne `null`) |
| `scriptPosition` | `SaveSlotData.SavedScriptPosition` | gespeicherte Skriptposition am Ende (`null`, falls kein Skript lief) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BotRun(String templateId, long seed, int ticks, String finalChecksum, List<String> checkpoints, SortedMap<String, Integer> actionCounts, int dialogueSteps, int choicesTaken, int scriptRestarts, List<String> errors, SortedMap<String, String> finalState, SortedMap<String, Object> variables, SaveSlotData.SavedScriptPosition scriptPosition)` | Kopiert alle Sammlungen unveränderlich. | `templateId`<br>`seed`<br>`ticks`<br>`finalChecksum`<br>`checkpoints`<br>`actionCounts`<br>`dialogueSteps`<br>`choicesTaken`<br>`scriptRestarts`<br>`errors`<br>`finalState`<br>`variables`<br>`scriptPosition` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String templateId()` | – | – | – | – |
| `long seed()` | – | – | – | – |
| `int ticks()` | – | – | – | – |
| `String finalChecksum()` | – | – | – | – |
| `List<String> checkpoints()` | – | – | – | – |
| `SortedMap<String, Integer> actionCounts()` | – | – | – | – |
| `int dialogueSteps()` | – | – | – | – |
| `int choicesTaken()` | – | – | – | – |
| `int scriptRestarts()` | – | – | – | – |
| `List<String> errors()` | – | – | – | – |
| `SortedMap<String, String> finalState()` | – | – | – | – |
| `SortedMap<String, Object> variables()` | – | – | – | – |
| `SaveSlotData.SavedScriptPosition scriptPosition()` | – | – | – | – |

## `TemplateEcosystemServices`

```text
final class TemplateEcosystemServices
```

Community template validator CLI report, HTML team showcase dashboard exporter, Studio Hub static changelog/explorer helpers, and procedural demo WAV sound kit (`#0881`, `#0896`, `#0907`, `#0911`, `#0916`, `#0931`, `#0933`).

## `TemplateEcosystemServices.CommunityTemplateValidator`

```text
static final class TemplateEcosystemServices.CommunityTemplateValidator
```

Validates starter and community templates strictly for zero lint issues, valid descriptor, and 100% asset completeness (`#0881`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CommunityTemplateValidator()` | Creates a `CommunityTemplateValidator`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TemplateEcosystemServices.TemplateValidationReport validateTemplate(Path templateDir)` | Validates `templateDir` and returns structured JSON/plaintext report (`#0881`). | `templateDir`: template project directory | immutable `TemplateValidationReport` | `IOException`: if scanning or reading files fails |

## `TemplateEcosystemServices.EngineShowcaseReportExporter`

```text
static final class TemplateEcosystemServices.EngineShowcaseReportExporter
```

Generates a single-file HTML showcase dashboard combining metrics, linter health, and word counts for teams (`#0907`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EngineShowcaseReportExporter()` | Creates an `EngineShowcaseReportExporter`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path exportHtmlDashboard(Path outputHtml, String projectTitle, int lintErrors, int totalWords, double avgFrameMs)` | Renders standalone HTML dashboard and writes it to `outputHtml` (`#0907`). | `outputHtml`: target HTML file under `build/reports/`<br>`projectTitle`: project display name<br>`lintErrors`: linter error count<br>`totalWords`: dialogue word count<br>`avgFrameMs`: measured average frame time in ms | normalized written HTML path | `IOException`: if writing fails |

## `TemplateEcosystemServices.ProceduralDemoSoundKit`

```text
static final class TemplateEcosystemServices.ProceduralDemoSoundKit
```

Synthesizes crisp 16-bit PCM WAV UI click, save chime, and victory fanfare samples via `AudioDecoder` (`#0896`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProceduralDemoSoundKit()` | Creates a `ProceduralDemoSoundKit`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<Path> generateSoundKit(Path assetsAudioDir)` | Generates harmonic click, save-chime, and goal-fanfare WAV files under `assetsDir` (`#0896`). | `assetsAudioDir`: target directory | list of generated WAV file paths | `IOException`: if WAV encoding/writing fails |

## `TemplateEcosystemServices.StudioHubExtras`

```text
static final class TemplateEcosystemServices.StudioHubExtras
```

Offline Studio Hub changelog news, OS explorer launcher without shell injection, and smart demo fallback resolver (`#0911`, `#0916`, `#0931`, `#0933`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioHubExtras()` | Creates a `StudioHubExtras`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> getOfflineChangelogHighlights()` | Returns static offline release highlights for installed `EngineVersion` (`#0916`). | – | immutable list of release highlight strings | – |
| `static List<String> buildSafeOpenExplorerCommand(Path projectDir, String osName, boolean headless)` | Builds safe argument list for opening a project folder in OS file explorer without shell invocation (returns empty when running headless) (`#0933`). | `projectDir`: validated directory<br>`osName`: OS name<br>`headless`: true when headless tests run | safe command token list or empty when headless | – |
| `static Path resolveInitialOrFallbackProject(Path explicitDir, Path defaultDemo)` | Resolves effective startup project directory falling back from explicit CLI path to `demo/project`, or signalling Studio Hub New-Project creation when absent (`#0931`). | `explicitDir`: optional explicit path<br>`defaultDemo`: default demo path | resolved existing project path, or `null` to open Hub wizard | – |

## `TemplateEcosystemServices.TemplateValidationReport`

```text
static final record TemplateEcosystemServices.TemplateValidationReport
```

Report produced by `CommunityTemplateValidator#validateTemplate(Path)` (`#0881`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `templateDir` | `String` | validated template root directory |
| `passed` | `boolean` | `true` when zero lint errors, zero warnings, and clean assets |
| `lintErrors` | `int` | linter error count |
| `lintWarnings` | `int` | linter warning count |
| `missingAssets` | `int` | missing asset paths count |
| `summaryLines` | `List<String>` | diagnostic detail lines |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TemplateValidationReport(String templateDir, boolean passed, int lintErrors, int lintWarnings, int missingAssets, List<String> summaryLines)` | – | `templateDir`<br>`passed`<br>`lintErrors`<br>`lintWarnings`<br>`missingAssets`<br>`summaryLines` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toJson()` | Formats validation report as machine-readable JSON (`#0881`). | – | JSON report string | – |
| `String toPlainText()` | Formats validation report as concise plaintext summary (`#0881`). | – | plaintext report string | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String templateDir()` | – | – | – | – |
| `boolean passed()` | – | – | – | – |
| `int lintErrors()` | – | – | – | – |
| `int lintWarnings()` | – | – | – | – |
| `int missingAssets()` | – | – | – | – |
| `List<String> summaryLines()` | – | – | – | – |

## `TemplateFrameRenderer`

```text
final class TemplateFrameRenderer
```

Deterministischer Software-Renderer für die goldenen Vorlagen-Screenshots (`#3050`, `TemplateVisualGoldenTest`). Rendert den Startscreen (Vorlagen-Screen `template_main_menu`, sonst das eingebaute `MainMenuScreen`) und die erste Gameplay-Szene (Hintergrund und Sprites des `SceneGraph` nach dem ersten Dialog, Dialogbox bzw. Menü und HUD-Screens) in einen CPU-Framebuffer von `{@value #WIDTH}`×`{@value #HEIGHT}` Pixeln (Faktor 1/3 der logischen 1920×1080). Der Renderer arbeitet ausschließlich mit Ganzzahlarithmetik und Nearest-Neighbor-Sampling und braucht weder OpenGL noch Schriftdateien: Text wird als deterministisches Pseudo-Glyphenraster aus dem Zeichencode gezeichnet (Layout und Textänderungen bleiben sichtbar, die Glyphenform ist nicht die der echten Schrift). Echte GPU-Screenshots decken die `gpuTest`-Goldens ab. 3D-Szenen erscheinen über ihren 2D-Hintergrund, nicht als 3D-Geometrie.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WIDTH` | `int` | `640` | Framebuffer-Breite in Pixeln. |
| `HEIGHT` | `int` | `360` | Framebuffer-Höhe in Pixeln. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TemplateFrameRenderer.Frames render(Path templateDir)` | Rendert Startscreen und erste Gameplay-Szene einer Vorlage. | `templateDir`: Projektwurzel einer erzeugten Vorlage | beide Bilder | `IOException`: bei Lesefehlern |

## `TemplateFrameRenderer.Frames`

```text
static final record TemplateFrameRenderer.Frames
```

Beide Screenshots einer Vorlage.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startScreen` | `PngImageCodec.Image` | Startscreen |
| `startSource` | `String` | Herkunft (`template_main_menu` oder `builtin_main_menu`) |
| `gameplayScene` | `PngImageCodec.Image` | erste Gameplay-Szene |
| `gameplayStatus` | `String` | Laufzeitstatus beim Einfrieren der Szene |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Frames(PngImageCodec.Image startScreen, String startSource, PngImageCodec.Image gameplayScene, String gameplayStatus)` | – | `startScreen`<br>`startSource`<br>`gameplayScene`<br>`gameplayStatus` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PngImageCodec.Image startScreen()` | – | – | – | – |
| `String startSource()` | – | – | – | – |
| `PngImageCodec.Image gameplayScene()` | – | – | – | – |
| `String gameplayStatus()` | – | – | – | – |

## `TemplateManifest`

```text
final record TemplateManifest
```

Template-Manifest v2 (`template.vjava.json`, `#3022`): beschreibt eine Genre-Vorlage mit Mindest-Engine-Version, benötigten DSL-Modulen, Input-Maps, Asset-Budgets und Bot-Profil. Instanzen entstehen über `TemplateManifestValidator` (geprüft) oder direkt (z. B. für offizielle Vorlagen).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `schema` | `String` | Schema-Kennung, immer `SCHEMA_ID` |
| `id` | `String` | stabile Vorlagen-ID (`[a-z0-9_]+`) |
| `name` | `String` | Anzeigename |
| `engineMinVersion` | `String` | minimale Engine-Version (SemVer) |
| `genre` | `String` | Genre-Kennung (z. B. `"visual_novel"`) |
| `modules` | `List<String>` | benötigte DSL-Module (sortiert, z. B. `dialogue`, `grid`) |
| `inputMaps` | `SortedMap<String, List<String>>` | Aktion → Tastenliste (sortiert) |
| `assetBudgets` | `TemplateManifest.AssetBudget` | Asset-Budgets |
| `bot` | `TemplateManifest.BotProfile` | Bot-Profil für den Headless-Playthrough |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FILE_NAME` | `String` | `"template.vjava.json"` | Dateiname des Manifests im Vorlagen-Wurzelverzeichnis. |
| `SCHEMA_ID` | `String` | `"kagayaki.template/v2"` | Schema-Kennung von Manifest v2. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TemplateManifest(String schema, String id, String name, String engineMinVersion, String genre, List<String> modules, SortedMap<String, List<String>> inputMaps, TemplateManifest.AssetBudget assetBudgets, TemplateManifest.BotProfile bot)` | Normalisiert Listen und Maps (sortiert, unveränderlich). | `schema`<br>`id`<br>`name`<br>`engineMinVersion`<br>`genre`<br>`modules`<br>`inputMaps`<br>`assetBudgets`<br>`bot` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toJson()` | Serialisiert das Manifest deterministisch als JSON. | – | JSON-Text | – |
| `Path writeTo(Path templateDir)` | Schreibt das Manifest als `FILE_NAME` in ein Vorlagenverzeichnis. | `templateDir`: Vorlagen-Wurzel | geschriebene Datei | `IOException`: bei Schreibfehlern |
| `List<String> actionsWithPrefix(String prefix)` | Liefert die Aktionen, deren Name mit `prefix` beginnt (z. B. `"move_"`). | `prefix`: Präfix | passende Aktionen (sortiert) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String schema()` | – | – | – | – |
| `String id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `String engineMinVersion()` | – | – | – | – |
| `String genre()` | – | – | – | – |
| `List<String> modules()` | – | – | – | – |
| `SortedMap<String, List<String>> inputMaps()` | – | – | – | – |
| `TemplateManifest.AssetBudget assetBudgets()` | – | – | – | – |
| `TemplateManifest.BotProfile bot()` | – | – | – | – |

## `TemplateManifest.AssetBudget`

```text
static final record TemplateManifest.AssetBudget
```

Asset-Budgets einer Vorlage (Bytes bzw. Dateianzahl).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `totalBytes` | `long` | Obergrenze aller Assets |
| `textureBytes` | `long` | Obergrenze für Bilddateien (`.png`, `.jpg`) |
| `audioBytes` | `long` | Obergrenze für Audiodateien (`.wav`, `.ogg`) |
| `maxFiles` | `int` | maximale Anzahl Asset-Dateien |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetBudget(long totalBytes, long textureBytes, long audioBytes, int maxFiles)` | – | `totalBytes`<br>`textureBytes`<br>`audioBytes`<br>`maxFiles` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long totalBytes()` | – | – | – | – |
| `long textureBytes()` | – | – | – | – |
| `long audioBytes()` | – | – | – | – |
| `int maxFiles()` | – | – | – | – |

## `TemplateManifest.BotProfile`

```text
static final record TemplateManifest.BotProfile
```

Bot-Profil für `TemplateBotRunner`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `seed` | `long` | PRNG-Seed |
| `ticks` | `int` | Anzahl simulierter Ticks |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BotProfile(long seed, int ticks)` | – | `seed`<br>`ticks` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long seed()` | – | – | – | – |
| `int ticks()` | – | – | – | – |

## `TemplateManifestValidator`

```text
final class TemplateManifestValidator
```

Schema-Validator für Template-Manifest v2 (`template.vjava.json`, `#3022`). Prüft Pflichtfelder, Typen, Engine-Mindestversion, DSL-Module (Genre-Kernel aus `GenreSubsystemRegistry` plus `dialogue`/`render3d`), Input-Maps und Asset-Budgets und liefert stabile Diagnosecodes: • `TMPL_SCHEMA_001` – Pflichtfeld fehlt • `TMPL_SCHEMA_002` – falscher JSON-Typ oder ungültiges Format • `TMPL_SCHEMA_003` – unbekanntes DSL-Modul • `TMPL_SCHEMA_004` – `engineMinVersion` ungültig oder höher als die laufende Engine • `TMPL_SCHEMA_005` – ungültige Input-Map • `TMPL_SCHEMA_006` – ungültiges Asset-Budget • `TMPL_SCHEMA_007` – kein JSON-Objekt bzw. falsche Schema-Kennung

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MISSING_FIELD` | `String` | `"TMPL_SCHEMA_001"` | Pflichtfeld fehlt. |
| `WRONG_TYPE` | `String` | `"TMPL_SCHEMA_002"` | Falscher Typ/Format. |
| `UNKNOWN_MODULE` | `String` | `"TMPL_SCHEMA_003"` | Unbekanntes DSL-Modul. |
| `ENGINE_VERSION` | `String` | `"TMPL_SCHEMA_004"` | Engine-Version ungültig/zu hoch. |
| `INPUT_MAP` | `String` | `"TMPL_SCHEMA_005"` | Ungültige Input-Map. |
| `ASSET_BUDGET` | `String` | `"TMPL_SCHEMA_006"` | Ungültiges Asset-Budget. |
| `BAD_SCHEMA` | `String` | `"TMPL_SCHEMA_007"` | Kein Objekt bzw. falsches Schema. |
| `REQUIRED_FIELDS` | `List<String>` | – | Pflichtfelder in Prüfreihenfolge. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Set<String> knownModules()` | Liefert alle bekannten DSL-Module (Genre-Kernel-Module plus `dialogue` und `render3d`). | – | sortierte Modulnamen | – |
| `static TemplateManifestValidator.Result validate(Path manifestFile)` | Validiert eine Manifest-Datei. | `manifestFile`: Pfad zu `template.vjava.json` | Ergebnis; eine fehlende Datei ergibt `TMPL_SCHEMA_001` | – |
| `static TemplateManifestValidator.Result validate(String json)` | Validiert Manifest-JSON. | `json`: JSON-Text | Ergebnis mit Diagnosen und – falls gültig – dem Manifest | – |

## `TemplateManifestValidator.Diagnostic`

```text
static final record TemplateManifestValidator.Diagnostic
```

Eine Diagnose.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `String` | Diagnosecode (`TMPL_SCHEMA_xxx`) |
| `field` | `String` | betroffenes Feld (JSON-Pfad) |
| `message` | `String` | Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Diagnostic(String code, String field, String message)` | – | `code`<br>`field`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String code()` | – | – | – | – |
| `String field()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `TemplateManifestValidator.Result`

```text
static final record TemplateManifestValidator.Result
```

Ergebnis einer Validierung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `diagnostics` | `List<TemplateManifestValidator.Diagnostic>` | alle Diagnosen (leer = gültig) |
| `manifest` | `Optional<TemplateManifest>` | geparstes Manifest, falls gültig |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(List<TemplateManifestValidator.Diagnostic> diagnostics, Optional<TemplateManifest> manifest)` | Kopiert die Diagnosen. | `diagnostics`<br>`manifest` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean valid()` | Gibt an, ob das Manifest gültig ist. | – | `true` ohne Diagnosen | – |
| `boolean has(String code)` | Prüft, ob ein Diagnosecode vorkommt. | `code`: Diagnosecode | `true`, wenn vorhanden | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<TemplateManifestValidator.Diagnostic> diagnostics()` | – | – | – | – |
| `Optional<TemplateManifest> manifest()` | – | – | – | – |

## `TemplateProjectMigrator`

```text
final class TemplateProjectMigrator
```

Automatischer Template-Upgrader (`#3051`, Gradle-Task `migrateTemplateProject`): hebt ein älteres v1-Vorlageprojekt anhand von Migrationsregeln auf Manifest v2 und die aktuelle vJava-Syntax an und legt vorher ein vollständiges Backup an. v1-Format. `template.vjava.json` mit `schema = kagayaki.template/v1` und den Feldern `id`, `name`, `engine` (statt `engineMinVersion`), `genre`, `dsl` (statt `modules`), `inputs` (statt `inputMaps`) und `budget` (`maxBytes`, `maxFiles` sowie optional `textureBytes`/`audioBytes`, statt `assetBudgets`). Fehlen Teilbudgets, gelten sie als gleich dem Gesamtbudget (keine Verschärfung). Das Manifest darf eigene `migrationRules` mitführen: `[{"id","files","pattern","replacement"}]` mit Regex-Ersetzung auf `.vjava`-Dateien. Eingebaute Skriptregeln v1 → v2/v3. `goto <label>` → `jump <label>` und `choice:` → `menu:`. Danach folgen die Regeln des Manifests. Sicherheit. Regeln stammen aus einer nicht vertrauenswürdigen Datei: Muster sind auf `MAX_PATTERN_LENGTH` Zeichen begrenzt, `files` muss auf `.vjava` enden, jede Ersetzung hat ein Zeitbudget (`RULE_TIMEOUT_MILLIS`; gegen katastrophales Backtracking), Dateien über `MAX_FILE_BYTES` und Symlinks werden nicht verändert. Alles wird im Speicher berechnet und das Manifest validiert, bevor Backup und Schreibzugriffe stattfinden; ein Fehler lässt das Projekt unberührt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `V1_SCHEMA` | `String` | `"kagayaki.template/v1"` | Schema-Kennung von Manifest v1. |
| `MAX_PATTERN_LENGTH` | `int` | `200` | Höchste Länge eines Regex-Musters aus dem Manifest. |
| `MAX_FILE_BYTES` | `long` | `5242880` | Größte Skriptdatei, die migriert wird. |
| `RULE_TIMEOUT_MILLIS` | `long` | `2000` | Zeitbudget je Regel und Datei in Millisekunden. |
| `BUILTIN_RULES` | `List<TemplateProjectMigrator.Rule>` | – | Eingebaute Skriptregeln des Übergangs von v1 auf die aktuelle Syntax. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TemplateProjectMigrator.Report migrate(Path projectDir)` | Migriert ein v1-Vorlageprojekt. | `projectDir`: Projektwurzel mit `template.vjava.json` | Bericht; bei bereits aktuellem Manifest `migrated == false` ohne Änderung | `IOException`: bei Dateifehlern<br>`IllegalArgumentException`: bei unbekanntem Schema, ungültigem v1-Manifest oder unsicheren Regeln |
| `static int runCli(String[] args, PrintStream out)` | Kommandozeile für Gradle (`migrateTemplateProject -PtemplateProject=<dir>`). | `args`: `<projektverzeichnis>`<br>`out`: Ausgabe | Exit-Code (`0`, `1` bei Aufruf-/Dateifehlern, `2` bei ungültigem v1-Projekt) | – |
| `static void main(String[] args)` | Einstiegspunkt. | `args`: siehe `runCli(String[], PrintStream)` | – | – |

## `TemplateProjectMigrator.Report`

```text
static final record TemplateProjectMigrator.Report
```

Ergebnis einer Migration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `migrated` | `boolean` | `false`, wenn das Projekt bereits aktuell war |
| `backupDir` | `Path` | Backup-Verzeichnis (leer bei `migrated == false`) |
| `changedFiles` | `List<String>` | geänderte Dateien (relativ, sortiert) |
| `appliedRules` | `Map<String, Integer>` | Treffer je Regel-ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(boolean migrated, Path backupDir, List<String> changedFiles, Map<String, Integer> appliedRules)` | Kopiert Listen und Maps unveränderlich. | `migrated`<br>`backupDir`<br>`changedFiles`<br>`appliedRules` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean migrated()` | – | – | – | – |
| `Path backupDir()` | – | – | – | – |
| `List<String> changedFiles()` | – | – | – | – |
| `Map<String, Integer> appliedRules()` | – | – | – | – |

## `TemplateProjectMigrator.Rule`

```text
static final record TemplateProjectMigrator.Rule
```

Eine Skript-Migrationsregel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Regelname |
| `fileGlob` | `String` | Glob auf den relativen Pfad (muss auf `.vjava` enden) |
| `pattern` | `String` | Regex (Mehrzeilenmodus) |
| `replacement` | `String` | Ersetzung (mit `$1`-Gruppen) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rule(String id, String fileGlob, String pattern, String replacement)` | Prüft Pflichtfelder und Sicherheitsgrenzen. | `id`<br>`fileGlob`<br>`pattern`<br>`replacement` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String fileGlob()` | – | – | – | – |
| `String pattern()` | – | – | – | – |
| `String replacement()` | – | – | – | – |

## `TemplateValidationGate`

```text
final class TemplateValidationGate
```

Strikte, mehrstufige Vorlagen-Validierung (`#3027`). Jede Vorlage durchläuft in fester Reihenfolge `Stage#MANIFEST` (Manifest v2), `Stage#LINT` (`VJavaLinter`, 0 Fehler und 0 Warnungen), `Stage#ASSET_BUDGET`, `Stage#PLAYTHROUGH` (zwei `TemplateBotRunner`-Läufe mit identischer Prüfsumme, ohne Laufzeitfehler), `Stage#VPAK_ROUNDTRIP` (Projektdeskriptor und alle `.vjava`-Skripte bytegleich) und `Stage#SAVE_LOAD`. Die erste fehlschlagende Stufe beendet die Prüfung der Vorlage und wird exakt gemeldet. CLI (`./gradlew validateAllTemplates`): `[--official] [vorlagen-verzeichnis ...]`; Exit-Code `0` = alle bestanden, `2` = mindestens eine Vorlage fehlerhaft, `1` = Bedienfehler.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EXIT_TEMPLATE_DEFECT` | `int` | `2` | Exit-Code bei fehlerhafter Vorlage. |
| `EXIT_USAGE` | `int` | `1` | Exit-Code bei Bedien- oder I/O-Fehler. |
| `GATE_TICKS` | `int` | `1200` | Bot-Ticks im Gate (überschreibt größere Profile, damit der CI-Lauf kurz bleibt). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TemplateValidationGate()` | Erzeugt ein Gate. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TemplateValidationGate.GateResult validate(Path templateDir)` | Prüft eine Vorlage über alle Stufen. | `templateDir`: Vorlagen-Wurzel (mit `template.vjava.json`) | Ergebnis | – |
| `static List<Path> materializeOfficialTemplates(Path workDir)` | Erzeugt alle offiziellen Vorlagen samt Manifest in `workDir`. | `workDir`: Arbeitsverzeichnis | erzeugte Vorlagen-Wurzeln | `IOException`: bei Schreibfehlern |
| `static int runCli(String[] args, PrintStream out)` | CLI-Einstieg ohne `System#exit(int)`. | `args`: `[--official] [--work <dir>] [vorlagen-verzeichnis ...]`<br>`out`: Ausgabestrom | Exit-Code (`0`, `EXIT_USAGE` oder `EXIT_TEMPLATE_DEFECT`) | – |
| `static void main(String[] args)` | CLI-Einstieg für den Gradle-Task `validateAllTemplates`. | `args`: siehe `runCli(String[], PrintStream)` | – | – |

## `TemplateValidationGate.GateResult`

```text
static final record TemplateValidationGate.GateResult
```

Gesamtergebnis einer Vorlage.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `template` | `Path` | Vorlagen-Verzeichnis |
| `outcomes` | `List<TemplateValidationGate.StageOutcome>` | ausgeführte Stufen (bis einschließlich der ersten fehlgeschlagenen) |
| `failedStage` | `Optional<TemplateValidationGate.Stage>` | erste fehlgeschlagene Stufe oder leer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GateResult(Path template, List<TemplateValidationGate.StageOutcome> outcomes, Optional<TemplateValidationGate.Stage> failedStage)` | Kopiert die Stufenliste. | `template`<br>`outcomes`<br>`failedStage` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean passed()` | Gibt an, ob alle Stufen bestanden wurden. | – | `true` ohne Fehlschlag | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path template()` | – | – | – | – |
| `List<TemplateValidationGate.StageOutcome> outcomes()` | – | – | – | – |
| `Optional<TemplateValidationGate.Stage> failedStage()` | – | – | – | – |

## `TemplateValidationGate.Stage`

```text
static final enum TemplateValidationGate.Stage
```

Prüfstufen in Ausführungsreihenfolge.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MANIFEST` | Manifest-v2-Schema. |
| `LINT` | Statische Skriptprüfung. |
| `ASSET_BUDGET` | Asset-Budgets laut Manifest. |
| `PLAYTHROUGH` | Deterministischer Headless-Playthrough. |
| `VPAK_ROUNDTRIP` | `.vpak`-Pack/Entpack-Roundtrip. |
| `SAVE_LOAD` | Save/Load-Invariante des Playthrough-Endzustands. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TemplateValidationGate.Stage[] values()` | – | – | – | – |
| `static TemplateValidationGate.Stage valueOf(String name)` | – | `name` | – | – |

## `TemplateValidationGate.StageOutcome`

```text
static final record TemplateValidationGate.StageOutcome
```

Ergebnis einer Stufe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `stage` | `TemplateValidationGate.Stage` | Stufe |
| `passed` | `boolean` | bestanden |
| `message` | `String` | Detailmeldung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StageOutcome(TemplateValidationGate.Stage stage, boolean passed, String message)` | – | `stage`<br>`passed`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TemplateValidationGate.Stage stage()` | – | – | – | – |
| `boolean passed()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `TerrainSculptor`

```text
final class TerrainSculptor
```

Pinsel-Engine des Level-Editors für 16-Bit-Heightmaps (`#3845`): Raise, Lower, Smooth, Flatten, Ramp und Noise mit einstellbarem Radius, einstellbarer Stärke und Falloff-Kurve. Die Höhen liegen als vorzeichenlose 16-Bit-Werte (`0..65535`) vor und entsprechen `0 .. heightRange` Metern. Ein Strich (`stroke`) verändert nur das Pinselrechteck und aktualisiert im selben Aufruf (1) die Heightmap, (2) die Normalmap (`(nx, nz)` je Texel, dieselbe Sobel-Formel wie `de.swfdtf.graphics.HeightmapNormals`, nur im Pinselrechteck plus 1 Texel Rand) und (3) die Physik-Collider eines angeschlossenen `TerrainColliderGenerator`, dessen Chunks synchron neu gebaut und integriert werden. Zeilen werden parallel bearbeitet. Nicht thread-sicher: ein Editor-Thread ruft `stroke` auf.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_STEP` | `float` | `4096.0` | Größte Höhenänderung je Strich bei Stärke 1 für Raise, Lower und Noise (16-Bit-Einheiten). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TerrainSculptor(int width, int height, double spacing, double heightRange)` | Erzeugt eine flache Höhenkarte auf Höhe `0` samt passender Normalmap. | `width`: Texel in X (mindestens 2)<br>`height`: Texel in Z (mindestens 2)<br>`spacing`: Texelabstand in Metern<br>`heightRange`: Höhe in Metern, die dem Wert 65535 entspricht | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int width()` | Breite in Texeln. | – | Texel in X | – |
| `int height()` | Höhe in Texeln. | – | Texel in Z | – |
| `int height16(int x, int z)` | Höhe eines Texels als 16-Bit-Wert. | `x`: Spalte<br>`z`: Zeile | Wert `0..65535` | – |
| `double heightMeters(int x, int z)` | Höhe eines Texels in Metern. | `x`: Spalte<br>`z`: Zeile | `height16 · heightRange / 65535` | – |
| `double heightRange()` | Höhe in Metern, die dem Wert 65535 entspricht. | – | Höhenumfang | – |
| `double spacing()` | Texelabstand. | – | Abstand in Metern | – |
| `void setHeight16(int x, int z, int value)` | Setzt einen Texel (nur für den Aufbau; die Normalmap wird danach über `rebuildNormals` erneuert). | `x`: Spalte<br>`z`: Zeile<br>`value`: Wert `0..65535` | – | – |
| `void rebuildNormals()` | Berechnet die komplette Normalmap neu. | – | – | – |
| `float[] normals()` | Normalmap: `(nx, nz)` je Texel, zeilenweise (Länge `2 · width · height`), Live-Ansicht. | – | Normalen | – |
| `TerrainColliderGenerator.HeightSource heightSource()` | Die Höhen als Float-Quelle in Metern für den `TerrainColliderGenerator`. | – | Höhenquelle (Live-Ansicht dieser Heightmap) | – |
| `void attachCollider(TerrainColliderGenerator generator)` | Schließt einen Collider-Generator an; jeder Strich baut danach die betroffenen Chunks neu. | `generator`: Generator über `heightSource()` oder `null` zum Lösen | – | – |
| `TerrainSculptor.StrokeResult stroke(TerrainSculptor.Brush brush, double cx, double cz)` | Führt einen Pinselstrich aus. | `brush`: Pinsel<br>`cx`: Mitte in Texelkoordinaten (X)<br>`cz`: Mitte in Texelkoordinaten (Z) | betroffenes Rechteck und Zeiten | `IllegalStateException`: wenn der Collider nicht innerhalb von 5 s fertig wird |
| `TerrainSculptor.StrokeResult editedRect(int x0, int z0, int w, int h)` | Meldet eine von außen geschriebene Heightmap-Änderung (z. B. Straßen-Carving über `setHeight16`): aktualisiert Normalmap und Collider im Rechteck wie nach einem Pinselstrich. | `x0`: erste geänderte Spalte<br>`z0`: erste geänderte Zeile<br>`w`: Breite in Texeln<br>`h`: Höhe in Texeln | Zeiten (die Heightmap-Zeit ist 0) | `IllegalStateException`: wenn der Collider nicht innerhalb von 5 s fertig wird |
| `void fill(int value)` | Setzt alle Texel auf einen Wert (für Tests und Neuanlage); die Normalmap wird mit aktualisiert. | `value`: Wert `0..65535` | – | – |

## `TerrainSculptor.Brush`

```text
static final record TerrainSculptor.Brush
```

Pinseleinstellung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mode` | `TerrainSculptor.Mode` | Pinselart |
| `radius` | `double` | Radius in Texeln (`> 0`) |
| `strength` | `double` | Stärke `0..1` |
| `falloff` | `TerrainSculptor.Falloff` | Falloff-Kurve |
| `target` | `double` | Zielhöhe (16-Bit-Einheiten) für `Mode#FLATTEN`, `NaN` = Höhe der Pinselmitte |
| `rampSlope` | `double` | Steigung für `Mode#RAMP` in 16-Bit-Einheiten je Texel |
| `rampAngle` | `double` | Steigrichtung für `Mode#RAMP` in Radiant (0 = `+x`) |
| `noiseScale` | `double` | Merkmalsgröße für `Mode#NOISE` in Texeln (`> 0`) |
| `noiseSeed` | `long` | Startwert für `Mode#NOISE` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Brush(TerrainSculptor.Mode mode, double radius, double strength, TerrainSculptor.Falloff falloff, double target, double rampSlope, double rampAngle, double noiseScale, long noiseSeed)` | Prüft Radius, Stärke und Rauschgröße. | `mode`: Pinselart<br>`radius`: Radius<br>`strength`: Stärke<br>`falloff`: Falloff-Kurve<br>`target`: Zielhöhe<br>`rampSlope`: Steigung<br>`rampAngle`: Richtung<br>`noiseScale`: Rauschgröße<br>`noiseSeed`: Startwert | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TerrainSculptor.Brush of(TerrainSculptor.Mode mode, double radius, double strength, TerrainSculptor.Falloff falloff)` | Pinsel mit Standardwerten für die modusspezifischen Parameter. | `mode`: Pinselart<br>`radius`: Radius in Texeln<br>`strength`: Stärke `0..1`<br>`falloff`: Falloff-Kurve | Pinsel | – |
| `TerrainSculptor.Brush withTarget(double target)` | Kopie mit fester Zielhöhe. | `target`: Zielhöhe in 16-Bit-Einheiten | Pinsel | – |
| `TerrainSculptor.Brush withRamp(double slope, double angle)` | Kopie mit Rampenparametern. | `slope`: Steigung (16-Bit-Einheiten je Texel)<br>`angle`: Richtung in Radiant | Pinsel | – |
| `TerrainSculptor.Brush withNoise(double scale, long seed)` | Kopie mit Rauschparametern. | `scale`: Merkmalsgröße in Texeln<br>`seed`: Startwert | Pinsel | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TerrainSculptor.Mode mode()` | – | – | – | – |
| `double radius()` | – | – | – | – |
| `double strength()` | – | – | – | – |
| `TerrainSculptor.Falloff falloff()` | – | – | – | – |
| `double target()` | – | – | – | – |
| `double rampSlope()` | – | – | – | – |
| `double rampAngle()` | – | – | – | – |
| `double noiseScale()` | – | – | – | – |
| `long noiseSeed()` | – | – | – | – |

## `TerrainSculptor.Falloff`

```text
static final enum TerrainSculptor.Falloff
```

Gewichtskurve von der Pinselmitte (`t = 0`) zum Rand (`t = 1`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONSTANT` | Konstant 1 im ganzen Radius. |
| `LINEAR` | Linear fallend. |
| `SMOOTH` | Glatt (`smoothstep`). |
| `SPHERICAL` | Kuppelförmig (`sqrt(1 − t²)`). |
| `SHARP` | Spitz (`(1 − t)²`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TerrainSculptor.Falloff[] values()` | – | – | – | – |
| `static TerrainSculptor.Falloff valueOf(String name)` | – | `name` | – | – |
| `double weight(double t)` | Gewicht an einer Stelle des Pinsels. | `t`: Abstand zur Mitte geteilt durch den Radius (`0..1`) | Gewicht `0..1` | – |

## `TerrainSculptor.Mode`

```text
static final enum TerrainSculptor.Mode
```

Pinselart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RAISE` | Hebt das Gelände an. |
| `LOWER` | Senkt das Gelände ab. |
| `SMOOTH` | Mischt gegen den 3×3-Mittelwert. |
| `FLATTEN` | Mischt gegen eine feste Zielhöhe. |
| `RAMP` | Mischt gegen eine geneigte Ebene durch die Pinselmitte. |
| `NOISE` | Addiert deterministisches Wertrauschen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TerrainSculptor.Mode[] values()` | – | – | – | – |
| `static TerrainSculptor.Mode valueOf(String name)` | – | `name` | – | – |

## `TerrainSculptor.StrokeResult`

```text
static final record TerrainSculptor.StrokeResult
```

Ergebnis eines Strichs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x0` | `int` | erste veränderte Spalte |
| `z0` | `int` | erste veränderte Zeile |
| `w` | `int` | Breite des Pinselrechtecks in Texeln |
| `h` | `int` | Höhe des Pinselrechtecks in Texeln |
| `heightNanos` | `long` | Zeit für die Heightmap |
| `normalNanos` | `long` | Zeit für die Normalmap (läuft nebenläufig zum Collider) |
| `colliderNanos` | `long` | Zeit für die Physik-Collider ab Ende der Heightmap (`0` ohne Generator) |
| `totalNanos` | `long` | Wanduhrzeit des ganzen Strichs (Heightmap, danach Normalmap und Collider nebeneinander) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StrokeResult(int x0, int z0, int w, int h, long heightNanos, long normalNanos, long colliderNanos, long totalNanos)` | – | `x0`<br>`z0`<br>`w`<br>`h`<br>`heightNanos`<br>`normalNanos`<br>`colliderNanos`<br>`totalNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x0()` | – | – | – | – |
| `int z0()` | – | – | – | – |
| `int w()` | – | – | – | – |
| `int h()` | – | – | – | – |
| `long heightNanos()` | – | – | – | – |
| `long normalNanos()` | – | – | – | – |
| `long colliderNanos()` | – | – | – | – |
| `long totalNanos()` | – | – | – | – |

## `TestRunMatrixPanel`

```text
final class TestRunMatrixPanel
```

Test-Run-Matrix für Playthrough-Fixtures und JUnit-Suites mit Ergebnisbaum und Sprung zum Fehlschlag (`#1309`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TestRunMatrixPanel(BiConsumer<Path, Integer> editor)` | Erzeugt das Panel. | `editor`: öffnet eine Datei an einer Zeile | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CompletableFuture<List<TestRunMatrixPanel.TestNode>> runPlaythroughs(Path projectRoot, List<TestRunMatrixPanel.Fixture> fixtures, Executor executor)` | Führt Fixtures asynchron aus. | `projectRoot`: Projektwurzel<br>`fixtures`: Fixtures<br>`executor`: Hintergrund-Executor | Ergebnisknoten | – |
| `CompletableFuture<List<TestRunMatrixPanel.TestNode>> runJUnit(Path projectRoot, List<String> command, Path reports, long timeoutSecs, Executor executor)` | Startet einen Testbefehl (z. B. `./gradlew test`) und liest die JUnit-XML-Berichte. | `projectRoot`: Arbeitsverzeichnis<br>`command`: Befehl<br>`reports`: Verzeichnis der XML-Berichte<br>`timeoutSecs`: Zeitlimit<br>`executor`: Hintergrund-Executor | Ergebnisknoten | – |
| `static List<TestRunMatrixPanel.TestNode> readReports(Path reports)` | Liest JUnit-XML-Berichte. | `reports`: Berichtsverzeichnis | ein Knoten je Testfall | `IOException`: bei Lese- oder Formatfehlern |
| `String render()` | Ergebnisbaum als Text, gruppiert nach Suite. | – | Baum | – |
| `boolean open(TestRunMatrixPanel.TestNode node)` | Springt zum zugehörigen Label eines Knotens. | `node`: Testknoten | `true`, wenn ein Sprungziel existierte | – |

## `TestRunMatrixPanel.Fixture`

```text
static final record TestRunMatrixPanel.Fixture
```

Playthrough-Fixture: an jedem Menü wird der nächste erwartete Choice-Text gewählt (Choice-Assert).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Testname |
| `label` | `String` | Startlabel |
| `choices` | `List<String>` | erwartete Optionstexte in Reihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Fixture(String name, String label, List<String> choices)` | – | `name`<br>`label`<br>`choices` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `List<String> choices()` | – | – | – | – |

## `TestRunMatrixPanel.TestNode`

```text
static final record TestRunMatrixPanel.TestNode
```

Ein Testknoten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `suite` | `String` | Suite |
| `name` | `String` | Testname |
| `passed` | `boolean` | Ergebnis |
| `message` | `String` | Fehlermeldung oder `""` |
| `label` | `String` | zugehöriges Label oder `""` |
| `file` | `Path` | Sprungziel oder `null` |
| `line` | `int` | Sprungzeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TestNode(String suite, String name, boolean passed, String message, String label, Path file, int line)` | – | `suite`<br>`name`<br>`passed`<br>`message`<br>`label`<br>`file`<br>`line` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String color()` | Knotenfarbe. | – | `green` oder `red` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String suite()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `boolean passed()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `Path file()` | – | – | – | – |
| `int line()` | – | – | – | – |

## `TimelineDeadEndDetector`

```text
final class TimelineDeadEndDetector
```

Finds checkpoints that point to a label the script no longer has (`#2350`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> orphaned(Map<String, String> checkpoints, Set<String> labels, Map<String, String> fallbacks)` | Lists unresolvable checkpoints. | `checkpoints`: label by checkpoint name<br>`labels`: labels of the compiled script<br>`fallbacks`: new label by old label | `"name -> label"` for every dead end, sorted by name | – |

## `TimelineFrameSchedule`

```text
final class TimelineFrameSchedule
```

Deterministischer Bildplan für den Timeline-Batch-Export (`#1358`): ein Intervall wird bei fester Bildrate in Frame-Zeitpunkte zerlegt, unabhängig von der Renderlaufzeit. Das Rendern selbst (offscreen, ohne UI-Chrome) liegt außerhalb dieser Klasse.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long frameCount(long startMicros, long endMicros, int fps)` | Anzahl der Frames im Intervall `[startMicros, endMicros)`. | `startMicros`: Intervallbeginn in Mikrosekunden<br>`endMicros`: Intervallende in Mikrosekunden, exklusiv<br>`fps`: feste Bildrate | Zahl der Frames | – |
| `static long frameTimeMicros(long startMicros, long index, int fps)` | Zeitpunkt des Frames mit dem Index innerhalb des Intervalls. | `startMicros`: Intervallbeginn in Mikrosekunden<br>`index`: Frame-Index ab 0<br>`fps`: feste Bildrate | Zeitpunkt in Mikrosekunden | – |
| `static String frameFileName(String prefix, long index, String ext)` | Dateiname eines Frames, fünfstellig nullgefüllt. | `prefix`: Präfix, z. B. `cutscene`<br>`index`: Frame-Index ab 0<br>`ext`: Dateiendung ohne Punkt, z. B. `png` | Dateiname | – |

## `TimelineMemoryProfiler`

```text
final class TimelineMemoryProfiler
```

Shows which variable takes how much room in which save (`#2324`). The output is in the folded-stack format that flame graph viewers read: `slot;namespace;key bytes`. The namespace is the part of the name before the first dot.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<TimelineMemoryProfiler.Entry> profile(Path savesDir)` | Measures all variables of all saves. | `savesDir`: save directory | entries, largest first | `IOException`: if a save cannot be read |
| `static void main(String[] args)` | Command line: `<saves directory>` prints the folded stacks. | `args`: save directory | – | `IOException`: if a save cannot be read |

## `TimelineMemoryProfiler.Entry`

```text
static final record TimelineMemoryProfiler.Entry
```

One variable of one save.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `slot` | `String` | save slot |
| `namespace` | `String` | namespace, `core` without a dot |
| `key` | `String` | variable name |
| `bytes` | `long` | encoded size |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String slot, String namespace, String key, long bytes)` | – | `slot`<br>`namespace`<br>`key`<br>`bytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String slot()` | – | – | – | – |
| `String namespace()` | – | – | – | – |
| `String key()` | – | – | – | – |
| `long bytes()` | – | – | – | – |

## `TimelinePosterExporter`

```text
final class TimelinePosterExporter
```

Draws a finished save tree as a vector poster in SVG and PDF, with CG thumbnails where given (`#2366`). The PDF uses the built-in Helvetica, so characters outside Windows-1252 appear as `?` there.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String svg(MerkleTimelineDag dag, Map<ContentHash, byte[]> thumbnails)` | SVG poster. | `dag`: save tree<br>`thumbnails`: PNG per node, may be empty | SVG document | – |
| `static byte[] pdf(MerkleTimelineDag dag, Map<ContentHash, byte[]> thumbnails)` | One-page PDF poster. | `dag`: save tree<br>`thumbnails`: PNG per node, may be empty | PDF file | `IllegalArgumentException`: if a thumbnail is not a readable image |

## `TimelineScriptSync`

```text
final class TimelineScriptSync
```

Bidirektionale Synchronisation zwischen Dope-Sheet/Kurven-Editor und `.vjava`-Text (`#1235`). `load` liest die `move`-Anweisungen (inkl. `ease` und `parallel:`-Blöcken) eines Labels bzw. die einzeiligen Interpolationsschritte eines ATL-`transform`-Blocks in eine `SceneTimeline`. `writeBack()` ersetzt ausschließlich die Textstellen geänderter Werte; alle übrigen Zeichen (Kommentare, Abstände, Zeilenenden) bleiben byteidentisch. Nicht darstellbare Änderungen werden in `diagnostics()` gemeldet und nicht geschrieben.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TimelineScriptSync load(String source, String block)` | Liest die Animationen eines Blocks. | `source`: Skripttext<br>`block`: Name eines `label` oder `transform` | Synchronisationssitzung | – |
| `SceneTimeline timeline()` | Zeitleiste für Dope-Sheet und Kurven-Editor. | – | veränderbare Zeitleiste | – |
| `List<String> diagnostics()` | Meldungen des letzten `writeBack()`. | – | nicht übernommene oder angenäherte Änderungen | – |
| `String writeBack()` | Schreibt geänderte Keyframes und Kurven minimal-invasiv in den Skripttext. | – | neuer Text; ohne Änderungen identisch mit der Eingabe | – |

## `TitleCardBatch`

```text
final class TitleCardBatch
```

Titelkarten je Sprache aus einer SVG-Vorlage (`#2761`). Gelesen werden `viewBox`, `rect` und `text`; Texte kommen aus den `translate`-Blöcken und werden auf `textLength` eingepasst. `font-family` nennt eine Datei unter `assets/fonts`, `{lang}` darin steht für die Sprache.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Einstieg: `<Projekt> <Vorlage.svg> <Zielordner> <Sprache>...`. | `args`: Argumente | – | `IOException`: wie `build` |
| `static List<Path> build(Path projectRoot, Path template, Path target, List<String> languages)` | Baut `<vorlage>_<sprache>.jpg` für jede Sprache. | `projectRoot`: Projektverzeichnis<br>`template`: SVG-Vorlage<br>`target`: Zielordner<br>`languages`: Sprachen | geschriebene Dateien | `IOException`: wenn Lesen, Schreiben oder die Vorlage scheitert oder einer Schrift Zeichen fehlen |

## `TmConcordanceIndex`

```text
final class TmConcordanceIndex
```

Teilstring-Suche über alle TM-Einträge mit Trigramm-Index (`#2683`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TmConcordanceIndex()` | Leerer Bestand. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void add(String source, String translation)` | Nimmt ein Übersetzungspaar auf. | `source`: Quelltext<br>`translation`: Übersetzung | – | – |
| `List<TmConcordanceIndex.Entry> search(String query)` | Findet Paare, die den Suchtext enthalten. | `query`: Suchtext, Groß-/Kleinschreibung egal | alle Einträge, deren Quelle oder Übersetzung den Text enthält | – |

## `TmConcordanceIndex.Entry`

```text
static final record TmConcordanceIndex.Entry
```

Ein TM-Eintrag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `String` | Quelltext |
| `translation` | `String` | Übersetzung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String source, String translation)` | – | `source`<br>`translation` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String source()` | – | – | – | – |
| `String translation()` | – | – | – | – |

## `TmxMemoryStore`

```text
final class TmxMemoryStore
```

Translation Memory im TMX-1.4b-Format: verlustfreies Laden und Speichern von Translation Units samt Sprachcodes, Zeitstempeln, Kontext-Properties, Notizen und Inline-Codes (`#2638`). Der Import liest streamend (StAX) ohne DTD- und Entity-Auflösung und prüft die tragende Struktur; die volle Prüfung gegen die mitgelieferte `tmx14.dtd` leistet `validate(Path)`. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_BYTES` | `long` | `268435456` | Obergrenze der Dateigröße beim Laden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TmxMemoryStore(String sourceLanguage)` | Erzeugt einen leeren Speicher. | `sourceLanguage`: Quellsprache (`srclang`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void add(TmxMemoryStore.Unit unit)` | Fügt eine Unit hinzu. | `unit`: Unit mit mindestens einer Variante | – | – |
| `List<TmxMemoryStore.Unit> units()` | Liefert alle Units. | – | unveränderliche Sicht | – |
| `Map<String, String> header()` | Liefert die Header-Attribute. | – | veränderbare Attribute | – |
| `static TmxMemoryStore load(Path file)` | Lädt eine TMX-Datei. | `file`: Datei | Speicher | `IOException`: bei Lesefehlern, Überschreitung der Grenzen oder ungültiger Struktur |
| `void save(Path file)` | Speichert als UTF-8-TMX 1.4b mit DOCTYPE. | `file`: Zieldatei | – | `IOException`: bei Schreibfehlern |
| `static List<String> validate(Path file)` | Prüft eine Datei validierend gegen die mitgelieferte TMX-1.4b-DTD. Fremde externe Entities und eigene Deklarationen im internen DTD-Teil werden abgelehnt. | `file`: TMX-Datei | Fehlermeldungen; leer, wenn die Datei gültig ist | `IOException`: bei Lesefehlern |

## `TmxMemoryStore.Element`

```text
static final record TmxMemoryStore.Element implements TmxMemoryStore.Part
```

Element (Inline-Code wie `bpt`/`ph` oder Metadatum wie `prop`/`note`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Elementname |
| `attributes` | `Map<String, String>` | Attribute in Dateireihenfolge |
| `content` | `List<TmxMemoryStore.Part>` | Kinder |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Element(String name, Map<String, String> attributes, List<TmxMemoryStore.Part> content)` | – | `name`<br>`attributes`<br>`content` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String text()` | Liefert den gesamten Textinhalt. | – | Text aller Nachfahren | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `Map<String, String> attributes()` | – | – | – | – |
| `List<TmxMemoryStore.Part> content()` | – | – | – | – |

## `TmxMemoryStore.Part`

```text
static sealed interface TmxMemoryStore.Part
```

Inhalt eines Segments oder Metadaten-Elements: Text oder verschachteltes Element.

## `TmxMemoryStore.Text`

```text
static final record TmxMemoryStore.Text implements TmxMemoryStore.Part
```

Reiner Text.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `String` | Text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Text(String value)` | – | `value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String value()` | – | – | – | – |

## `TmxMemoryStore.Unit`

```text
static final record TmxMemoryStore.Unit
```

Translation Unit (`tu`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `attributes` | `Map<String, String>` | Attribute (z. B. `tuid`, `creationdate`, `segtype`, `usagecount`) |
| `metadata` | `List<TmxMemoryStore.Element>` | `prop`/`note`-Elemente, z. B. Kontext-Properties |
| `variants` | `List<TmxMemoryStore.Variant>` | Sprachvarianten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Unit(Map<String, String> attributes, List<TmxMemoryStore.Element> metadata, List<TmxMemoryStore.Variant> variants)` | – | `attributes`<br>`metadata`<br>`variants` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TmxMemoryStore.Unit of(String tuid, Instant created, Map<String, String> properties, Map<String, String> texts)` | Erzeugt eine einfache Unit. | `tuid`: Kennung<br>`created`: Erstellungszeit<br>`properties`: Kontext-Properties (Typ → Wert)<br>`texts`: Segmenttexte je Sprachcode | Unit | – |
| `Optional<Instant> created()` | Liefert die Erstellungszeit. | – | Zeitpunkt, leer ohne oder mit unlesbarem `creationdate` | – |
| `Optional<String> property(String type)` | Liefert den Wert einer Kontext-Property. | `type`: Property-Typ | Wert | – |
| `Optional<String> text(String language)` | Liefert den Text einer Sprache. | `language`: Sprachcode (Groß-/Kleinschreibung egal) | Segmenttext | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, String> attributes()` | – | – | – | – |
| `List<TmxMemoryStore.Element> metadata()` | – | – | – | – |
| `List<TmxMemoryStore.Variant> variants()` | – | – | – | – |

## `TmxMemoryStore.Variant`

```text
static final record TmxMemoryStore.Variant
```

Sprachvariante (`tuv`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `attributes` | `Map<String, String>` | Attribute inklusive `xml:lang` |
| `metadata` | `List<TmxMemoryStore.Element>` | `prop`/`note`-Elemente |
| `segment` | `List<TmxMemoryStore.Part>` | Inhalt von `seg` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Variant(Map<String, String> attributes, List<TmxMemoryStore.Element> metadata, List<TmxMemoryStore.Part> segment)` | – | `attributes`<br>`metadata`<br>`segment` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String language()` | Liefert den Sprachcode. | – | Wert von `xml:lang` | – |
| `String text()` | Liefert den Segmenttext ohne Markup. | – | Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, String> attributes()` | – | – | – | – |
| `List<TmxMemoryStore.Element> metadata()` | – | – | – | – |
| `List<TmxMemoryStore.Part> segment()` | – | – | – | – |
