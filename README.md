# KAGAYAKI

**An engine for visual novels and 2D/3D games, with its own script language vJava and embedded Java 21.**

Write dialogue, choices and scenes in readable `.vjava` files. Drop into Java where you need real game logic. Run the same project on the desktop, in the browser, on Android and on iOS.

[Website](https://swfdtf.github.io/KAGAYAKI/) · [Documentation](docs/README.md) (German) · [English overview](docs/en/README.md) · [Changelog](docs/CHANGELOG_DEV.md)

```vjava
define mira = Character("Mira", color="#7aa2ff")

default mut = 0

label start:
    mira "Du bist also doch gekommen."
    menu:
        "Hineingehen":
            @->{
                state.set("mut", state.getInt("mut", 0) + 1);
            }<<
            jump halle
        "Umkehren":
            "Hinter dir geht das Licht aus."
            return

label halle:
    "Mut: [mut]"
    return
```

## What you get

- **vJava script language:** dialogue (ADV, NVL, speech bubbles), choices, variables, loops, animation, movement, simple 2D physics, sound, localization, save games and rollback.
- **Java in the same project:** inline blocks `@->{ ... }<<` or your own `.java` files with `@Java import`, `await`, events and drawing.
- **2D and 3D:** layered sprites and ATL animation, plus a walkable 3D stage (`object3d`, `room3d`, `explore3d`) with glTF and OBJ models.
- **UI from script:** `screen`, `startup:` and `theme` blocks, data binding, `@media` and `@container` rules, gamepad focus.
- **Studio:** a second window with editor, live reload, linter, story graph and debugger controls.
- **Tooling:** formatter, linters, language server, debug adapter, and plugins for IntelliJ, VS Code, Neovim and TextMate editors.
- **Export:** `.vpak` bundle, JAR with optional obfuscation, native app image, web build, Android and iOS projects.

What is limited or only parsed so far is stated on each reference page; platform limits are listed in [platform constraints](docs/explanation/platform-constraints.md).

## Versions

| Part | Version |
| :--- | :--- |
| Engine and Gradle plugin `io.github.swfdtf` | 1.5.0 (preview builds: `1.5.0-SNAPSHOT`) |
| Script language | vJava 1.1 |
| Java | JDK 21 or newer |
| LWJGL / JOML / Gson | 3.3.6 / 1.10.8 / 2.11.0 |
| Desktop | Windows, macOS, Linux (x64 and arm64) |

Tagged versions are listed under [Releases](https://github.com/SWFDtf/KAGAYAKI/releases).

## Quick start: your own game

You need JDK 21 and Gradle, not this repository.

`settings.gradle`:

```groovy
pluginManagement {
    repositories {
        mavenCentral()
        maven { url = 'https://central.sonatype.com/repository/maven-snapshots/' }
        gradlePluginPortal()
    }
}
rootProject.name = 'mein-spiel'
```

`build.gradle`:

```groovy
plugins {
    id 'io.github.swfdtf' version '1.5.0-SNAPSHOT'
}
```

```bash
gradle wrapper            # once
./gradlew createProject   # writes a vJava project to project/ (template STARTER)
./gradlew run             # plays the game
./gradlew runStudio       # opens the Studio
```

Choose another [template](docs/reference/templates.md) with `-Ptemplate=<NAME>` and another folder with `-Pdir=<folder>`. Maven and plain JAR: [use as a library](docs/how-to/use-as-library.md).

## Documentation

| Learn | Do | Look up | Understand |
| :--- | :--- | :--- | :--- |
| [First steps](docs/tutorials/01-getting-started.md) | [Use as a library](docs/how-to/use-as-library.md) | [Reference index](docs/reference/index.md) | [Architecture](docs/explanation/architecture.md) |
| [First hybrid scene](docs/tutorials/02-first-hybrid-scene.md) | [Build and distribute](docs/how-to/build-and-distribute.md) | [Cheat sheet](docs/reference/vjava-cheatsheet.md) | [Language design](docs/explanation/hybrid-dsl-design.md) |
| [2D and 3D basics](docs/tutorials/03-2d-and-3d-basics.md) | [Embed Java](docs/how-to/embed-java.md) | [Statements](docs/reference/statements/index.md) | [Platform limits](docs/explanation/platform-constraints.md) |
| | [UI and themes](docs/how-to/build-ui-and-themes.md) | [UI elements](docs/reference/ui/index.md) | [Saving and security](docs/explanation/persistence-and-security.md) |
| | [Studio](docs/how-to/work-with-studio.md) | [Java API](docs/reference/api/engine-api.md) | [Performance](docs/explanation/performance-guide.md) |
| | [Gameplay recipes](docs/how-to/gameplay-recipes.md) | [Commands and tasks](docs/reference/cli-and-build-tasks.md) | [Studies, ADRs, RFCs](docs/explanation/studies-and-rfcs.md) |
| | [Packaging and mods](docs/how-to/packaging-and-modding.md) | [Diagnostics](docs/reference/diagnostics-and-lints.md) | |
| | [Editors and linters](docs/how-to/setup-tooling-and-linting.md) | [Save format](docs/reference/save-schema.md) | |

## Working on the engine

```bash
git clone https://github.com/SWFDtf/KAGAYAKI.git
cd KAGAYAKI
./gradlew runStudio                      # Studio; add -PkagayakiProject=<folder> for your project
./gradlew runStandalone                  # game window only
./gradlew check javadoc test e2eTest     # full verification
./gradlew packageStandalone              # build/dist/kagayaki-standalone-*.jar
```

| Folder | Content |
| :--- | :--- |
| `src/` | engine, Studio, runtime and tests (`de.swfdtf.*`), web code in `src/web/` |
| `gradle-plugin/` | Gradle plugin `io.github.swfdtf` |
| `demo/`, `2d-dem/`, `3d-dem/` | example games |
| `plugin/`, `editors/` | editor support |
| `docs/` | documentation, source of the website |
| `website/` | landing page and documentation portal (Astro Starlight) |

[Contributing](CONTRIBUTING.md) · [Security](SECURITY.md) · [Library licenses](docs/rechtliches/lizenz.md)

## License

[MIT](LICENSE)
