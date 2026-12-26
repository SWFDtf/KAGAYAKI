# `de.swfdtf`

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `Main`

```text
final class Main
```

Primary entry point for KAGAYAKI. Defaults to `EngineMode#STANDALONE_GAME` (game window only); the Studio (Studio Window A + Live Preview Window B, used for debugging) starts only when `--studio` is passed. Also supports `--create-template <dir>` to generate a complete playable starter project.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Application entry point. | `args`: CLI flags such as `--studio`, `--standalone <dir>`, `--project <dir>`, `--mode 2D\|3D`, `--create-template <dir>`, `--smoke-test`, `--headless`, `--benchmark-suite [--frames N] [--warmup N] [--output pfad]` (headless, ohne Fenster) | – | – |

## `StandaloneMain`

```text
final class StandaloneMain
```

Dedicated entry point for exported standalone builds (Window B only, without Studio tools).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Standalone runtime entry point forcing `EngineMode#STANDALONE_GAME`. | `args`: optional CLI flags such as `--project <dir>`, `--mode 2D\|3D`, `--smoke-test` | – | – |
| `static void recoverInterruptedPatch(Path projectDir)` | Rollt vor dem Start ein abgebrochenes `.vpatch`-Update zurück (`#2830`). | `projectDir`: Installationsverzeichnis oder `null` | – | – |
