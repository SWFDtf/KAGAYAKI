# Package `de.swfdtf` — AGENT_CONTEXT

## Zweck des Pakets
Wurzelpaket mit den Anwendungs-Einstiegspunkten von KAGAYAKI: `Main` für den standardmäßigen Standalone-Start (Studio nur mit `--studio`; `--create-template <dir>` zur Starterprojekt-Generierung) und `StandaloneMain` als dedizierter Einstiegspunkt für exportierte Standalone-Builds (`packageStandalone`).

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.core` (`EngineApplication`, `EngineConfig`, `EngineMode`, `ProjectDescriptor`)
- `de.swfdtf.platform` (`MacOsMainThreadRelauncher`: Selbstneustart mit `-XstartOnFirstThread` auf macOS, P1-Welle 15b/16, `#5429`)
- `de.swfdtf.tools` (`ProjectTemplateGenerator` in `Main` für `--create-template`; `ShowcaseBenchmarkSuite` für `--benchmark-suite`, P0-Welle 24)

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `Main` | `final class` | Primärer Anwendungs-Einstiegspunkt; verarbeitet optional `--create-template <dir>` / `--create-template=<dir>` über `ProjectTemplateGenerator`, führt bei `--benchmark-suite` headless die `ShowcaseBenchmarkSuite` aus (Exit-Code 0, Report `build/reports/benchmark.json`) und startet `EngineApplication` standardmäßig im `STANDALONE_GAME`-Modus, sofern `--studio` nicht explizit übergeben wurde. Ohne `--project` sucht sie ein Projekt in `.`, `./project` und `./demo/project`. |
| `StandaloneMain` | `final class` | Dedizierter Einstiegspunkt für exportierte Standalone-JARs; erzwingt `EngineMode.STANDALONE_GAME` (nur Live-Game-Fenster B ohne Studio-Werkzeuge). |

## Öffentliche API-Signaturen

### `Main`
```java
public final class Main {
    public static void main(String[] args)
    static boolean containsExplicitModeFlag(String[] args)
}
```

### `StandaloneMain`
```java
public final class StandaloneMain {
    public static void main(String[] args)
}
```
