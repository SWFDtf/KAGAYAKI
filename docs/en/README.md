# KAGAYAKI in English

KAGAYAKI is a Java 21 engine for visual novels and games with 2D and 3D scenes. You write stories in **vJava** (`.vjava`) and embed Java where you need it. The full documentation is in German; this page gives you the essentials for version 1.5.0 and points to the detailed pages. Code, option names and commands are the same in every language.

## Quick start

You need JDK 21 or newer and Gradle, not this repository.

`settings.gradle`:

```groovy
pluginManagement {
    repositories {
        mavenCentral()
        maven { url = 'https://central.sonatype.com/repository/maven-snapshots/' }
        gradlePluginPortal()
    }
}
rootProject.name = 'my-game'
```

`build.gradle`:

```groovy
plugins {
    id 'io.github.swfdtf' version '1.5.0-SNAPSHOT'
}
```

```bash
gradle wrapper
./gradlew createProject   # writes a vJava project to project/
./gradlew run             # plays the game
./gradlew runStudio       # opens the Studio
```

Your story starts in `project/main.vjava`:

```vjava
define mira = Character("Mira", color="#7aa2ff")

default courage = 0

label start:
    mira "You came after all."
    menu:
        "Step inside":
            $ courage += 1
            jump hall
        "Leave":
            "The light goes out behind you."
            return

label hall:
    "Courage: [courage]"
    return
```

Details: [tutorial](../tutorials/01-getting-started.md), [use as a library](../how-to/use-as-library.md) (Gradle, Maven, plain JAR).

## What lives where

| Topic | Page |
| :--- | :--- |
| All statements with arguments | [Statements](../reference/statements/index.md), [cheat sheet](../reference/vjava-cheatsheet.md) |
| Built-in functions and objects | [Functions](../reference/functions/index.md) |
| Screens, widgets, styling | [UI elements](../reference/ui/index.md) |
| Java blocks and your own `.java` files | [Embed Java](../how-to/embed-java.md), [Java rules](../reference/api/embedded-java-scope.md), [game API](../reference/api/engine-api.md) |
| Commands, Gradle tasks, flags | [CLI and build tasks](../reference/cli-and-build-tasks.md) |
| Error and lint codes | [Diagnostics](../reference/diagnostics-and-lints.md) |
| Export for desktop, web, Android and iOS | [Build and distribute](../how-to/build-and-distribute.md) |
| Architecture and platform limits | [Architecture](../explanation/architecture.md), [platforms](../explanation/platform-constraints.md) |

## Good to know

- Without `--studio` the engine opens only the game window. The Studio is a separate debugging mode.
- Embedded Java runs with full rights. Only run projects, mods and plugins you trust: [security model](../explanation/persistence-and-security.md).
- The engine JAR also contains building blocks (physics, networking, AI, LiveOps) that are not connected to the game loop. You can call them from Java: [Java API by package](../reference/api/pakete/index.md).

## Working on the engine

```bash
./gradlew check javadoc test e2eTest
```

See [CONTRIBUTING.md](../../CONTRIBUTING.md) and [SECURITY.md](../../SECURITY.md).
