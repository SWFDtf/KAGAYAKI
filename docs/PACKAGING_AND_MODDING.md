# KAGAYAKI Packaging, Distribution, Code-Signing & Modding

## 1. `.vpak` Binary Format (`v1` & `v2`)
- Magic header: ASCII `"VPAK"`, version `1` (plaintext TOC) or `2` (AES-256-CTR encrypted TOC + payloads). Export writes, and the engine loads, only these two versions.
- Deterministic packed entries sort alphabetically by relative Unix path (`UTF-8`), resetting archive timestamps so repeated exports of identical content produce identical SHA-256 checksums.
- Pre-compressed media (`.png`, `.ogg`, `.jpg`, `.jpeg`, `.webp`) skips redundant CPU deflation via Store mode.

## 2. Virtual File System (`GameVfs`) & Mod Loading
> **Status:** `GameVfs` and `ModManager` (`GameVfsAndModServices`) are library building blocks. The engine does not use them yet: `mods.json`, mod priority, quarantine and DLC packs have no effect on a running game. What the engine does load is `game.vpak` and `plugins/*.jar` (section 3).

Resolution precedence from highest to lowest:
1. Enabled non-quarantined mods in `mods.json` priority order
2. Mounted DLC `.vpak` packs (`mountAdditionalVpak`)
3. Base `game.vpak` / base project directory
4. Embedded engine classpath defaults

All virtual paths pass strict `normalizeSafeRelativePath(...)` traversal sanitization (`SecurityException` on `..` or absolute paths).

## 3. Standalone Distribution & Plugins

### Export
Export from the Studio (toolbar **Export**, output in `<project>/dist`) or headless with `StudioCliRunner standalone-build <project> <outDir>` (see [WERKZEUGE.md](WERKZEUGE.md), German). Export lints the project first and fails on lint errors. Export uses the `RELEASE` profile by default; if the project has an `lqa.json`, it also fails when the localisation quality is below the threshold set there. It writes:
- `game.vpak`
- `run_game.sh` / `run_game.bat`
- a packaging descriptor and SHA-256 checksums
- the runtime JAR if one was supplied (`exportStandalone` API); otherwise a reference file that explains how to add it. The Studio button and the CLI command supply none.

The launchers expect `kagayaki-standalone.jar` next to them. In the engine repository, build it with `./gradlew packageStandalone` (result: `build/dist/kagayaki-standalone-<version>.jar`) and copy it there under that name. This task is not available to projects that only use the library.

`packageStandalone` leaves out the Studio window controller; other classes from `de.swfdtf.tools` are part of the JAR because the runtime uses some of them.

### Plugins
At startup the engine loads every `<project>/plugins/*.jar` that provides a `de.swfdtf.core.EnginePlugin` through `ServiceLoader` (`id`, `displayName`, `version`, `onEnable`, `onDisable`). A broken plugin is logged and does not stop the engine. Plugins run with full Java permissions, so only install plugins you trust.

Not wired into the engine yet: `plugin.json` permissions and API version checks, isolated `ModuleLayer` plugins with a bytecode verifier and signature trust levels.

### Mod SDK
`StudioCliRunner mod-sdk <project> <outDir>` exports API stubs, a JSON schema for `mod.json`, an example mod and a README for your game, without your source code. The engine has no loader for these `mod.json` mods yet.

### Patches
`VpakDeltaPatcher` builds and applies `.vpatch` files between two `.vpak` versions (API only, no command line). `StandaloneMain` rolls back a `VpatchTransaction` that was interrupted, before the game starts.

## 4. Native Bundles & Code Signing
These Gradle tasks exist in the engine repository:

```bash
# app-image by default; -PkagayakiBundleType=<type> selects another jpackage type
./gradlew jpackageBundle

# macOS only: codesign, notarize and staple build/jpackage/KAGAYAKI.app
export KAGAYAKI_SIGN_IDENTITY="Developer ID Application: ..."
export KAGAYAKI_NOTARY_PROFILE="<notarytool keychain profile>"
./gradlew notarizeMac
```

The bundle contains the engine runtime only; your `game.vpak` is not added automatically.

For Windows, sign the executable with your own certificate, for example:

```bash
signtool sign /fd SHA256 /tr http://timestamp.digicert.com /td SHA256 dist\KagayakiGame.exe
```

## 5. Docker Headless CI Verification
```dockerfile
FROM eclipse-temurin:21-jdk
WORKDIR /workspace
COPY . .
RUN ./gradlew --no-daemon check test
```
