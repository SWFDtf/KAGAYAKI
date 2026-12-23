# KAGAYAKI Developer Guide (English)

> **Engine:** KAGAYAKI (`de.swfdtf`) · Java 21 LTS · LWJGL 3 (OpenGL 3.3 Core, GLFW, OpenAL, STB) · `.vjava` 1.1 Hybrid DSL

## 1. Architecture Overview

KAGAYAKI separates deterministic state, OpenGL 3.3 Core 2D/3D rendering, OpenAL audio DSP, the `.vjava` parser/runtime, the 16-screen UI framework, and Dual-Window Studio tooling into isolated packages under `src/main/java/de/swfdtf/`:

- `core`, `math` — Clock, input remapping, EventBus, config, runtime diagnostics, and `KagayakiException` hierarchy
- `state` — 4-tier state/rollback (`RevertableStateStore`, `SaveManager`, `SaveMigrationService`, `LocalizationManager`)
- `graphics`, `audio` — OpenGL 3.3 pipelines, animations, transitions, WASD/physics (`ObjectMotionController`), WAV/OGG DSP
- `parser` — Lexer, parser, `ConditionEvaluator` (incl. `in a..b` / `between a and b`), `ScriptRuntime` (recursion depth guard `MAX_CALL_STACK_DEPTH = 128`)
- `ui`, `tools` — Studio Window A (`StudioWindowController`), `VJavaLinter`, 10 templates, `.vpak` packager, and QA release tooling

See [ARCHITEKTUR.md](ARCHITEKTUR.md), [SAVE_SCHEMA.md](SAVE_SCHEMA.md), and [PACKAGING_AND_MODDING.md](PACKAGING_AND_MODDING.md) for full details.

## 2. Quickstart & vJava 1.1 Commands

- Own game without cloning the repository (Gradle plugin `io.github.swfdtf.kagayaki`, setup in [BIBLIOTHEK.md](BIBLIOTHEK.md), German): `./gradlew createProject`, `./gradlew run` (standalone game), `./gradlew runStudio` (debugging)
- In this repository, launch Studio (`Window A + Window B`): `./gradlew runStudio` (`./gradlew run` starts the game only)
- Build standalone package: `./gradlew packageStandalone`
- Run Snow White showcase & linter: `./gradlew -p demo check lintDemo packageDemo`
- Beginner tutorial: [TUTORIAL_ERSTES_PROJEKT.md](TUTORIAL_ERSTES_PROJEKT.md) · German handbook: [HANDBUCH_DE.md](HANDBUCH_DE.md)

- **Also available:**
  - 2D A* pathfinding (`GridPathfinder2D`), 2D skeletal adapter (`Skeletal2DAdapter`), live label hot-swap, `.vpak`-embedded `CompiledScriptBundle`, cross-device `CloudSyncManifest`, and [WEBASSEMBLY_FEASIBILITY.md](WEBASSEMBLY_FEASIBILITY.md).
  - Advanced 3D rendering (`IblEnvironment3D`, `SsaoPass`, `DepthOfField3D`, `VolumetricGodRaysPass`, `AmbientLightProbeGrid`, `SubsurfaceScatteringModel`, `Scene3DPanoramaBaker`, `RenderDocMarkerScope`), 64-bone `Skeletal3DAnimator`, `InstancedMeshNode`, OpenAL 3D listener sync, vertex wind & rigid-body drop physics.
  - Studio persistence (`~/.kagayaki/studio.json`), clickable Recent Projects with Window B live reload, multi-monitor undocking (`StudioUndockedWindowManager`), Git `HEAD` dialog diff, `DialogPacingLinter`, lossless `VisualNodeGraphEditor`, non-overlapping `useCustomMainMenuScreen` (`template_main_menu` vs. Dark Slate built-in), and `ArchitectureGuardTest` (no cyclic `state` imports, zero `java.awt.*`/`javax.imageio.*`).

### Newer script and UI features

- **Start screen:** `startup:` block in `main.vjava` (`title`, `subtitle`, `logo`, `background`, `min_duration`, `progress_bar`, `skip_key`, `reduced_motion`, `enabled`). Not shown in 3D mode.
- **Themes:** `theme <name> [extends <parent>]:` defines tokens read with `var(--token)`; switch with the screen action `SetTheme("name")`, pick the initial one with `theme = "name"` in `config:`.
- **Data binding:** `bind(...)`, `expr(...)` and `twoWay($var)`; the linter reports mistakes as `VJ-UI-101`.
- **Responsive screens:** `@media (orientation: …)`, `@media (aspect: …)`, `@container (max-width: …)`, evaluated against the startup resolution. Choice lists with four or more options use two columns at 16:9.
- **Gamepad:** spatial focus navigation in menus.

### Command-line tools

| Main class and arguments | Purpose |
| :--- | :--- |
| `de.swfdtf.tools.StudioCliRunner lint <project>` | Check scripts and assets |
| `de.swfdtf.tools.StudioCliRunner story-lint <project>` | Unreachable scenes, dead ends, unsatisfiable guards |
| `de.swfdtf.tools.NarrativeLintCli <project>` | Story rules `NAR001`–`NAR006` |
| `de.swfdtf.tools.FormatterCli --check <path>` | Check `.vjava` formatting (without `--check`: format) |
| `de.swfdtf.lsp.VJavaLanguageServer --stdio` | Language server for editors |

With Maven use `-Dexec.mainClass=…`, with Gradle register a `JavaExec` task. VS Code language configuration and snippets live in the repository under `editors/vscode`, the IntelliJ plugin under `plugin/`.

### Present but not wired yet

The engine JAR ships many Java building blocks (physics, audio DSP, networking, gameplay, AI, LiveOps, extra Studio widgets) that are not connected to the game loop or the Studio; call them from your own Java code. Some script declarations (`behavior`, `@tilemap`, `def`/`record`/`enum`) are parsed but not executed by the game. The browser build (`./gradlew webBuild`) is a prototype.

## 3. Quality, Testing & Security

- Style checks & tests: `./gradlew check javadoc test e2eTest`
- Security & mod trust boundary: [SECURITY.md](../SECURITY.md)
- Contributing guidelines: [CONTRIBUTING.md](../CONTRIBUTING.md)
