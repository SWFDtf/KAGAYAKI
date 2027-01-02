# `de.swfdtf.tools`: QualityAssuranceAndReleaseServices.ChangelogReleaseValidator bis StandaloneBuilder.BuildResult

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `QualityAssuranceAndReleaseServices.ChangelogReleaseValidator`

```text
static final class QualityAssuranceAndReleaseServices.ChangelogReleaseValidator
```

Validates that `docs/CHANGELOG_DEV.md` contains properly formatted versioned entries before cutting releases (`#1016`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChangelogReleaseValidator()` | Creates a `ChangelogReleaseValidator`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean validate(Path changelogPath)` | Checks that `changelogPath` exists and defines at least one structured version heading (`#1016`). | `changelogPath`: path to `docs/CHANGELOG_DEV.md` | `true` if valid structured changelog entries are present | `IOException`: if file reading fails |

## `QualityAssuranceAndReleaseServices.LiveSpriteInspectorModel`

```text
static final class QualityAssuranceAndReleaseServices.LiveSpriteInspectorModel
```

Real-time Studio sprite inspector snapshot table capturing every stage sprite's live position, resolved hitbox, and active WASD control status (`#1005`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LiveSpriteInspectorModel()` | Creates a `LiveSpriteInspectorModel`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<QualityAssuranceAndReleaseServices.LiveSpriteInspectorModel.SpriteRow> captureRows(SceneController controller)` | Captures immutable live sprite rows from `controller` (`#1005`). | `controller`: stage controller from Window B (must not be `null`) | immutable list of `SpriteRow` | – |

## `QualityAssuranceAndReleaseServices.LiveSpriteInspectorModel.SpriteRow`

```text
static final record QualityAssuranceAndReleaseServices.LiveSpriteInspectorModel.SpriteRow
```

Immutable row describing one active stage sprite (`#1005`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tag` | `String` | sprite semantic tag |
| `x` | `float` | logical X position |
| `y` | `float` | logical Y position |
| `hitbox` | `Rect2f` | resolved stage hitbox rectangle |
| `wasdActive` | `boolean` | `true` if WASD movement is currently attached |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpriteRow(String tag, float x, float y, Rect2f hitbox, boolean wasdActive)` | – | `tag`<br>`x`<br>`y`<br>`hitbox`<br>`wasdActive` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tag()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `Rect2f hitbox()` | – | – | – | – |
| `boolean wasdActive()` | – | – | – | – |

## `QualityAssuranceAndReleaseServices.PlaytestSuiteAggregator`

```text
static final class QualityAssuranceAndReleaseServices.PlaytestSuiteAggregator
```

Runs unified automated verification across `FULL_DEMO`, `MINIMAL`, and the Snow White demo directory, summarizing results cleanly (`#1017`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlaytestSuiteAggregator()` | Creates a `PlaytestSuiteAggregator`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<QualityAssuranceAndReleaseServices.PlaytestSuiteAggregator.ProjectPlaytestResult> runReferencePlaytests(Path tempDir, Path demoProjectDir)` | Verifies `FULL_DEMO`, `MINIMAL`, and optionally `demoProjectDir` in one consolidated playtest suite (`#1017`). | `tempDir`: temporary workspace root for generated templates<br>`demoProjectDir`: optional Snow White demo directory (nullable) | immutable list of `ProjectPlaytestResult` | `IOException`: if template generation fails |

## `QualityAssuranceAndReleaseServices.PlaytestSuiteAggregator.ProjectPlaytestResult`

```text
static final record QualityAssuranceAndReleaseServices.PlaytestSuiteAggregator.ProjectPlaytestResult
```

Aggregated single-template playtest verification record (`#1017`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | project/template label |
| `lintErrors` | `int` | fatal lint error count |
| `lintWarns` | `int` | lint warning count |
| `endedClean` | `boolean` | `true` when automated playthrough completed cleanly |
| `steps` | `int` | executed steps count |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProjectPlaytestResult(String name, int lintErrors, int lintWarns, boolean endedClean, int steps)` | – | `name`<br>`lintErrors`<br>`lintWarns`<br>`endedClean`<br>`steps` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean passed()` | Returns whether the reference project passed lint cleanly and ended cleanly. | – | `true` when 0 errors and clean completion | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int lintErrors()` | – | – | – | – |
| `int lintWarns()` | – | – | – | – |
| `boolean endedClean()` | – | – | – | – |
| `int steps()` | – | – | – | – |

## `QualityAssuranceAndReleaseServices.ProjectVersionCompatibilityBadge`

```text
static final class QualityAssuranceAndReleaseServices.ProjectVersionCompatibilityBadge
```

Formats non-intrusive Studio Hub compatibility notices comparing a project's authored engine version with the running Studio version (`#0989`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProjectVersionCompatibilityBadge()` | Creates a `ProjectVersionCompatibilityBadge`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String formatNotice(String projectVersion, String studioVersion)` | Formats compatibility comparison status label (`#0989`). | `projectVersion`: project authored engine version (nullable)<br>`studioVersion`: running Studio version (defaults to `EngineVersion#VERSION` if null) | readable compatibility string | – |

## `QualityAssuranceAndReleaseServices.RepositoryLinkChecker`

```text
static final class QualityAssuranceAndReleaseServices.RepositoryLinkChecker
```

Validates local relative hyperlinks inside Markdown and HTML documentation files (`#0986`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RepositoryLinkChecker()` | Creates a `RepositoryLinkChecker`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<QualityAssuranceAndReleaseServices.RepositoryLinkChecker.BrokenLink> checkRelativeLinks(Path repoRoot, List<Path> docFiles)` | Verifies all local relative links across `docFiles` exist on disk (`#0986`). | `repoRoot`: repository root path (must not be `null`)<br>`docFiles`: list of Markdown/HTML files to audit | immutable list of unresolved local relative links (empty when healthy) | `IOException`: if reading a doc file fails |

## `QualityAssuranceAndReleaseServices.RepositoryLinkChecker.BrokenLink`

```text
static final record QualityAssuranceAndReleaseServices.RepositoryLinkChecker.BrokenLink
```

Broken link entry reported by `RepositoryLinkChecker` (`#0986`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sourceFile` | `String` | document containing the link |
| `target` | `String` | unresolved relative link target |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BrokenLink(String sourceFile, String target)` | – | `sourceFile`<br>`target` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String sourceFile()` | – | – | – | – |
| `String target()` | – | – | – | – |

## `QualityAssuranceAndReleaseServices.RoadmapProgressReporter`

```text
static final class QualityAssuranceAndReleaseServices.RoadmapProgressReporter
```

Parses `ZIELE.md` checklist counts by priority and formats Markdown progress tables for `CHANGELOG_DEV.md` (`#0982`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RoadmapProgressReporter()` | Creates a `RoadmapProgressReporter`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QualityAssuranceAndReleaseServices.RoadmapProgressReporter.RoadmapSummary summarizeZieleMarkdown(Path zielePath)` | Summarizes completed vs. open checklist goals in `zielePath` (`#0982`). | `zielePath`: path to `ZIELE.md` | immutable `RoadmapSummary` | `IOException`: if file reading fails |

## `QualityAssuranceAndReleaseServices.RoadmapProgressReporter.RoadmapSummary`

```text
static final record QualityAssuranceAndReleaseServices.RoadmapProgressReporter.RoadmapSummary
```

Aggregated priority progress statistics (`#0982`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `completedByPriority` | `Map<String, Integer>` | completed count keyed by priority (`P0..P5`) |
| `openByPriority` | `Map<String, Integer>` | open count keyed by priority (`P0..P5`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RoadmapSummary(Map<String, Integer> completedByPriority, Map<String, Integer> openByPriority)` | Defensively copies summary maps into immutable maps. | `completedByPriority`<br>`openByPriority` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String formatMarkdownTable()` | Formats summary counts as a Markdown table (`#0982`). | – | Markdown progress table | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, Integer> completedByPriority()` | – | – | – | – |
| `Map<String, Integer> openByPriority()` | – | – | – | – |

## `QualityAssuranceAndReleaseServices.ScreenshotFormatExporter`

```text
static final class QualityAssuranceAndReleaseServices.ScreenshotFormatExporter
```

Exports Window B framebuffers cleanly as either lossless PNG or compact JPEG web preview without `java.awt` (`#1011`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScreenshotFormatExporter()` | Creates a `ScreenshotFormatExporter`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] exportLosslessPng(int width, int height, byte[] rgba)` | Encodes RGBA8 pixels losslessly as PNG via STB (`#1011`). | `width`: image width (`> 0`)<br>`height`: image height (`> 0`)<br>`rgba`: RGBA8 pixel array | PNG bytes | – |
| `static byte[] exportCompactJpegPreview(int width, int height, byte[] rgba, int quality)` | Encodes RGBA8 pixels compactly as JPEG via LWJGL `STBImageWrite` (`#1011`). | `width`: image width (`> 0`)<br>`height`: image height (`> 0`)<br>`rgba`: RGBA8 pixel array<br>`quality`: JPEG quality in `1..100` | compact JPEG bytes | – |

## `QualityAssuranceAndReleaseServices.StudioNewProjectAutoLayoutState`

```text
static final class QualityAssuranceAndReleaseServices.StudioNewProjectAutoLayoutState
```

Captures ready Studio layout state automatically saved right after creating a new project (`#1010`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioNewProjectAutoLayoutState()` | Creates a `StudioNewProjectAutoLayoutState`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QualityAssuranceAndReleaseServices.StudioNewProjectAutoLayoutState.ReadyLayout prepareNewProjectLayout(Path projectDir)` | Scans and validates `projectDir` immediately after project creation so Studio stays immediately playable in Window B without manual restart (`#1010`). | `projectDir`: newly generated project root | `ReadyLayout` status | – |

## `QualityAssuranceAndReleaseServices.StudioNewProjectAutoLayoutState.ReadyLayout`

```text
static final record QualityAssuranceAndReleaseServices.StudioNewProjectAutoLayoutState.ReadyLayout
```

Post-creation Studio readiness summary (`#1010`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `projectDir` | `Path` | created project root |
| `lintClean` | `boolean` | `true` when initial scan/lint has 0 errors |
| `explorerExpanded` | `boolean` | whether left explorer panel opened on project files |
| `activeTab` | `String` | selected Studio tab identifier |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReadyLayout(Path projectDir, boolean lintClean, boolean explorerExpanded, String activeTab)` | – | `projectDir`<br>`lintClean`<br>`explorerExpanded`<br>`activeTab` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path projectDir()` | – | – | – | – |
| `boolean lintClean()` | – | – | – | – |
| `boolean explorerExpanded()` | – | – | – | – |
| `String activeTab()` | – | – | – | – |

## `ReachableReleasePacker`

```text
final class ReachableReleasePacker
```

Release-Packer mit erreichbarkeitsbasiertem Asset-Ausschluss (`#5651`). Ermittelt mit `AssetReachability` ausgehend von den Skripten, die das Einstiegslabel des Projekts (`entryLabel` in `project.vjava.json`, Standard `start`) definieren, alle erreichbaren Assets und packt per `VpakArchiver#packExcluding` alle übrigen Assets nicht in das `.vpak`. Der Bericht listet jede ausgeschlossene Datei.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ReachableReleasePacker.Result pack(Path projectDir, Path outputVpak, String encryptionKey)` | Packt ein Projekt ohne unreferenzierte Assets; Einstiegsskripte folgen dem Einstiegslabel. | `projectDir`: Projektordner<br>`outputVpak`: Zielarchiv<br>`encryptionKey`: optionale Passphrase (leer/`null` = unverschlüsselt) | Archiveinträge und Bericht | `IOException`: bei Lese-/Schreibfehlern oder wenn kein Skript das Einstiegslabel definiert |
| `static ReachableReleasePacker.Result pack(Path projectDir, Path outputVpak, String encryptionKey, Collection<String> entryScripts)` | Packt ein Projekt ohne unreferenzierte Assets, ausgehend von expliziten Einstiegsskripten. | `projectDir`: Projektordner<br>`outputVpak`: Zielarchiv<br>`encryptionKey`: optionale Passphrase (leer/`null` = unverschlüsselt)<br>`entryScripts`: projektrelative Einstiegsskripte | Archiveinträge und Bericht | `IOException`: bei Lese-/Schreibfehlern |

## `ReachableReleasePacker.Result`

```text
static final record ReachableReleasePacker.Result
```

Ergebnis eines Release-Packlaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entries` | `List<VpakArchiver.VpakEntryInfo>` | gepackte Einträge des Archivs |
| `report` | `AssetReachability.Report` | Erreichbarkeitsbericht mit den ausgeschlossenen Assets |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(List<VpakArchiver.VpakEntryInfo> entries, AssetReachability.Report report)` | – | `entries`<br>`report` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VpakArchiver.VpakEntryInfo> entries()` | – | – | – | – |
| `AssetReachability.Report report()` | – | – | – | – |

## `RenderParityReport`

```text
final class RenderParityReport
```

Render-Paritätsbericht (`#5510`): vergleicht Pixelpuffer eines Backends mit einem Referenzbild und erzeugt einen HTML-Bericht, in dem abweichende Backends rot markiert sind. Pixel werden als ARGB-`int`-Arrays verglichen, also ohne `javax.imageio`. Eine Abweichung liegt vor, wenn ein Pixel in einem Kanal um mehr als die Toleranz vom Referenzwert abweicht. Die Klasse liefert nur den Vergleich und den Bericht. Die Screenshots aller Backends in CI und ein echter GLES-Lauf sind hier nicht enthalten; das Akzeptanzkriterium braucht diese Eingaben.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RenderParityReport.Result compare(String backend, int[] reference, int[] actual, int tolerance)` | Vergleicht den Pixelpuffer eines Backends mit der Referenz. | `backend`: Name des Backends<br>`reference`: Referenz-Pixel im ARGB-Format<br>`actual`: Pixel des Backends, gleiche Länge wie die Referenz<br>`tolerance`: größte erlaubte Kanalabweichung je Pixel (0 bis 255) | Vergleichsergebnis | `IllegalArgumentException`: wenn die Längen nicht übereinstimmen oder die Toleranz außerhalb liegt |
| `static String toHtml(List<RenderParityReport.Result> results)` | Erzeugt den HTML-Bericht. | `results`: Vergleichsergebnisse aller Backends | vollständiges HTML-Dokument; abweichende Zeilen tragen die Klasse `fail` (rot) | – |

## `RenderParityReport.Result`

```text
static final record RenderParityReport.Result
```

Vergleichsergebnis eines Backends.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `backend` | `String` | Name des Backends, z. B. `gl33` |
| `differingPixels` | `long` | Anzahl Pixel über der Toleranz |
| `maxChannelDelta` | `int` | größte Kanalabweichung über alle Pixel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String backend, long differingPixels, int maxChannelDelta)` | – | `backend`<br>`differingPixels`<br>`maxChannelDelta` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean deviating()` | Gibt an, ob das Backend vom Referenzbild abweicht. | – | `true`, wenn mindestens ein Pixel über der Toleranz liegt | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String backend()` | – | – | – | – |
| `long differingPixels()` | – | – | – | – |
| `int maxChannelDelta()` | – | – | – | – |

## `RenPyImporter`

```text
final class RenPyImporter
```

Ren'Py-Konverter (`#5372`): übersetzt `.rpy`-Skripte in ein vJava-Projekt. Übernommen werden `define`/`Character`, `default`, `image`, Labels (inklusive Durchfallen ins nächste Label), Dialog, Menüs, `jump`/`call`/`return`, Bedingungen, `while`, `scene`/`show`/`hide`/`with`, Audio und einfache `$`-Zuweisungen. Python-Blöcke und nicht einfache Python-Zeilen werden Java-Blöcke, die den Quelltext als Hinweis-Kommentar tragen. Alles Übrige steht als Kommentar im Skript und in den Warnungen. Die GUI-Dateien `gui.rpy`, `screens.rpy`, `options.rpy` und `testcases.rpy` werden nicht konvertiert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RenPyImporter.Result convertProject(Path gameDir, Path target)` | Konvertiert ein `game`-Verzeichnis und schreibt das Projekt samt Bildern und Audio. | `gameDir`: Ren'Py-`game`-Verzeichnis<br>`target`: neues Projektverzeichnis | Ergebnis | – |

## `RenPyImporter.Result`

```text
static final record RenPyImporter.Result
```

Ergebnis einer Konvertierung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `title` | `String` | Projekttitel |
| `scripts` | `Map<String, String>` | Dateiname auf vJava-Quelltext |
| `assets` | `Map<String, Path>` | Projektpfad auf Quelldatei |
| `warnings` | `List<String>` | nicht oder nur eingeschränkt übernommene Konstrukte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String title, Map<String, String> scripts, Map<String, Path> assets, List<String> warnings)` | Kopiert die Sammlungen. | `title`<br>`scripts`<br>`assets`<br>`warnings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String title()` | – | – | – | – |
| `Map<String, String> scripts()` | – | – | – | – |
| `Map<String, Path> assets()` | – | – | – | – |
| `List<String> warnings()` | – | – | – | – |

## `ReproducibleBuildVerifier`

```text
final class ReproducibleBuildVerifier
```

Reproducible-Build-Prüfung für JAR-Artefakte (`#3224`). Schreibt JARs nach denselben Regeln wie die Gradle-Konfiguration (`preserveFileTimestamps = false`, `reproducibleFileOrder = true`, feste Rechte): Manifest zuerst, danach Einträge lexikographisch sortiert, alle Zeitstempel fest auf `1980-02-01T00:00` (DOS-Zeit, zeitzonenunabhängig), keine Extra-Felder, keine Kommentare, kein Build-Datum im Manifest. Zwei unabhängige Builds lassen sich per SHA-256 vergleichen; weichen sie ab, benennt `compare(Path, Path)` die Ursache (Reihenfolge, Zeitstempel oder Inhalt je Eintrag).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CONSTANT_ENTRY_TIME` | `LocalDateTime` | – | Fester Zeitstempel aller Einträge (wie Gradles `CONSTANT_TIME_FOR_ZIP_ENTRIES`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void writeReproducibleJar(Path classesDir, Path jar, String mainClass)` | Packt ein Klassenverzeichnis reproduzierbar in ein JAR. | `classesDir`: Verzeichnis mit Klassen und Ressourcen<br>`jar`: Ziel-JAR<br>`mainClass`: `Main-Class` oder `null` | – | `IOException`: bei Dateifehlern |
| `static ReproducibleBuildVerifier.Report compare(Path a, Path b)` | Vergleicht zwei Archive bitgenau und benennt bei Abweichung die Ursache. | `a`: Archiv A<br>`b`: Archiv B | Vergleichsbericht | `IOException`: bei Lesefehlern |

## `ReproducibleBuildVerifier.Report`

```text
static final record ReproducibleBuildVerifier.Report
```

Vergleichsergebnis zweier Artefakte.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sha256A` | `String` | SHA-256 von A |
| `sha256B` | `String` | SHA-256 von B |
| `differences` | `List<String>` | gefundene Unterschiede (leer, wenn bit-identisch) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(String sha256A, String sha256B, List<String> differences)` | Kopiert die Liste. | `sha256A`: Hash A<br>`sha256B`: Hash B<br>`differences`: Unterschiede | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean identical()` | Ob beide Artefakte bit-identisch sind. | – | `true` bei gleichen SHA-256-Hashes | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String sha256A()` | – | – | – | – |
| `String sha256B()` | – | – | – | – |
| `List<String> differences()` | – | – | – | – |

## `ResourceLeakDetector`

```text
final class ResourceLeakDetector
```

Leak-Detektor für native Ressourcen (`#1338`): Texturen, OpenAL-Buffer und Listener werden beim Anlegen mit Art, Erzeugungs-Label und Szene erfasst und beim Freigeben abgemeldet. Nach einem Szenenwechsel meldet `leaksAfterSceneChange(String)` alle Handles der geschlossenen Szene, die nie freigegeben wurden. Die Erfassung ist ein expliziter Referenzzähler je Handle und kein GC-basiertes Verfahren; deshalb ist die Meldung deterministisch. Der Detektor ist nicht thread-sicher und gehört dem Studio-/Renderthread.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ResourceLeakDetector()` | Erzeugt einen Detektor ohne offene Handles. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ResourceLeakDetector.Handle acquire(String kind, String label, String scene)` | Legt ein Handle an und merkt sich seine Erzeugung. | `kind`: Art der Ressource<br>`label`: Erzeugungs-Label<br>`scene`: aktuelle Szene | das neue Handle, das beim Freigeben zu übergeben ist | – |
| `void release(ResourceLeakDetector.Handle handle)` | Gibt ein Handle frei. Mehrfaches Freigeben ist ein No-Op. | `handle`: zuvor angelegtes Handle | – | – |
| `int openCount()` | Liefert die Zahl der noch offenen Handles. | – | offene Handles über alle Szenen | – |
| `List<ResourceLeakDetector.Leak> leaksAfterSceneChange(String closedScene)` | Meldet alle offenen Handles der Szene, die gerade verlassen wurde. Die Handles bleiben erfasst, damit ein späterer Bericht sie erneut findet, bis sie freigegeben werden. | `closedScene`: verlassene Szene | Leaks in Anlagereihenfolge, leer wenn alles freigegeben ist | – |

## `ResourceLeakDetector.Handle`

```text
static final record ResourceLeakDetector.Handle
```

Ein offenes Ressourcen-Handle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `long` | fortlaufende Kennung |
| `kind` | `String` | Art der Ressource (z. B. `texture`, `al-buffer`, `listener`) |
| `label` | `String` | Erzeugungs-Label (Ort der Anlage, z. B. `epilog_1`) |
| `scene` | `String` | Szene, in der das Handle angelegt wurde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Handle(long id, String kind, String label, String scene)` | Prüft die Pflichtfelder. | `id`<br>`kind`<br>`label`<br>`scene` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long id()` | – | – | – | – |
| `String kind()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `String scene()` | – | – | – | – |

## `ResourceLeakDetector.Leak`

```text
static final record ResourceLeakDetector.Leak
```

Eine Leak-Meldung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `String` | Art der Ressource |
| `label` | `String` | Erzeugungs-Label |
| `scene` | `String` | Szene, deren Wechsel den Leak sichtbar machte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Leak(String kind, String label, String scene)` | – | `kind`<br>`label`<br>`scene` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String kind()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `String scene()` | – | – | – | – |

## `ReviewTaskIndex`

```text
final class ReviewTaskIndex
```

Inkrementeller Index der Kommentar-Tags `TODO`, `FIXME` und `REVIEW` für das Task-Panel (`#1292`). Format: `# TAG(@name, P1): Text`; Bearbeiter und Priorität sind optional. Ändert sich eine Datei, wird nur diese neu eingelesen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReviewTaskIndex()` | Erzeugt einen leeren Index. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void indexProject(Path root)` | Indiziert alle `.vjava`-Dateien unterhalb von `root` neu. | `root`: Projektwurzel | – | `IOException`: bei Lesefehlern |
| `void refresh(Path file)` | Liest eine geänderte, neue oder gelöschte Datei neu ein. | `file`: Datei | – | `IOException`: bei Lesefehlern |
| `void update(Path file, String content)` | Übernimmt den (ggf. ungespeicherten) Inhalt einer Datei. | `file`: Datei<br>`content`: Quelltext | – | – |
| `int count()` | Anzahl aller Aufgaben. | – | Aufgabenzahl | – |
| `List<ReviewTaskIndex.Task> filter(String assignee, String priority, String file)` | Gefilterte Aufgaben, sortiert nach Priorität, Datei und Zeile. `null` oder `""` filtert nicht. | `assignee`: Bearbeiter<br>`priority`: Priorität<br>`file`: Teil des Dateipfads | Aufgabenliste | – |

## `ReviewTaskIndex.Task`

```text
static final record ReviewTaskIndex.Task
```

Eine offene Aufgabe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | Datei |
| `line` | `int` | 1-basierte Zeile |
| `tag` | `String` | `TODO`, `FIXME` oder `REVIEW` |
| `assignee` | `String` | Bearbeiter ohne `@` oder `""` |
| `priority` | `String` | `P0`..`P5` oder `""` |
| `text` | `String` | Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Task(Path file, int line, String tag, String assignee, String priority, String text)` | – | `file`<br>`line`<br>`tag`<br>`assignee`<br>`priority`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String tag()` | – | – | – | – |
| `String assignee()` | – | – | – | – |
| `String priority()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `RoadSplineEditor`

```text
final class RoadSplineEditor
```

Spline-Editor für Straßen und Pfade (`#3847`): Stützpunkte in der XZ-Ebene hinzufügen, einfügen, verschieben und entfernen. Im Catmull-Rom-Modus (zentripetal, `CentripetalSpline2D#catmullRom`) ergeben sich die Tangenten aus den Nachbarpunkten; im Hermite-Modus (`CentripetalSpline2D#hermite`) kann jeder Stützpunkt eine eigene Tangente erhalten, sonst gilt `(P(i+1) − P(i−1)) / 2` (an den Enden die einseitige Differenz). Die Kurve ist in beiden Modi stetig differenzierbar, die Länge kommt aus einer Gauss-Legendre-Bogenlängentabelle. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RoadSplineEditor(RoadSplineEditor.Mode mode)` | Erzeugt einen leeren Editor. | `mode`: Interpolationsart | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RoadSplineEditor.Mode mode()` | Interpolationsart. | – | Modus | – |
| `int pointCount()` | Anzahl Stützpunkte. | – | Punktzahl | – |
| `double x(int index)` | X eines Stützpunkts. | `index`: Punktindex | Welt X | – |
| `double z(int index)` | Z eines Stützpunkts. | `index`: Punktindex | Welt Z | – |
| `int addPoint(double x, double z)` | Hängt einen Stützpunkt an. | `x`: Welt X<br>`z`: Welt Z | Index des neuen Punkts | – |
| `void insertPoint(int index, double x, double z)` | Fügt einen Stützpunkt vor `index` ein. | `index`: Position (`0 .. pointCount`)<br>`x`: Welt X<br>`z`: Welt Z | – | – |
| `void movePoint(int index, double x, double z)` | Verschiebt einen Stützpunkt. | `index`: Punktindex<br>`x`: neues Welt X<br>`z`: neues Welt Z | – | – |
| `void removePoint(int index)` | Entfernt einen Stützpunkt samt Tangente. | `index`: Punktindex | – | – |
| `void setTangent(int index, double tx, double tz)` | Setzt die Tangente eines Stützpunkts (nur im Hermite-Modus wirksam; Ableitung nach dem Kurvenparameter, ein Parameterschritt entspricht einem Punktabstand). | `index`: Punktindex<br>`tx`: Tangente X<br>`tz`: Tangente Z | – | `IllegalStateException`: im Catmull-Rom-Modus |
| `CentripetalSpline2D build()` | Baut den Spline. | – | Kurve über alle Stützpunkte | `IllegalArgumentException`: bei weniger als zwei oder zusammenfallenden Punkten |
| `static ArcLengthTable arcLengths(CentripetalSpline2D spline)` | Bogenlängentabelle der aktuellen Kurve. | `spline`: Kurve aus `build()` | Tabelle über alle Spannen | – |
| `double length()` | Länge der Kurve in Metern. | – | Bogenlänge | – |

## `RoadSplineEditor.Mode`

```text
static final enum RoadSplineEditor.Mode
```

Interpolationsart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CATMULL_ROM` | Zentripetaler Catmull-Rom-Spline. |
| `HERMITE` | Kubischer Hermite-Spline mit (optional) eigenen Tangenten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RoadSplineEditor.Mode[] values()` | – | – | – | – |
| `static RoadSplineEditor.Mode valueOf(String name)` | – | `name` | – | – |

## `RoomImpulseResponseDesigner`

```text
final class RoomImpulseResponseDesigner
```

Berechnet aus einem 2D-Raumgrundriss die Nachhallzeit nach Sabine und synthetisiert daraus eine mono Impulsantwort als WAV-Datei (`#1416`). RT60 = 0,161 · V / A mit Raumvolumen V = Grundfläche · Höhe und Absorptionsfläche A = α · (2 · Grundfläche + Umfang · Höhe). Die Impulsantwort ist weißes Rauschen mit exponentieller Abklingkurve (60 dB in RT60 Sekunden) nach einem Direktschallimpuls. Die Ausgabe ist 16-Bit-Mono-PCM mit 48 kHz. Eine interaktive Grundrisseingabe im Studio und die Live-Vorschau über OpenAL gehören nicht zu dieser Klasse.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SAMPLE_RATE` | `int` | `48000` | Abtastrate der exportierten Impulsantwort in Hertz. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static short[] impulseResponse(RoomImpulseResponseDesigner.Room room, long seed)` | Synthetisiert die Impulsantwort des Raums als 16-Bit-Mono-Samples. | `room`: Raumbeschreibung<br>`seed`: Startwert des Rauschgenerators, gleicher Wert liefert identische Samples | Samples der Impulsantwort, Länge entspricht RT60 bei `SAMPLE_RATE` | – |
| `static byte[] toWav(short[] samples)` | Kodiert eine Impulsantwort als RIFF/WAVE-Datei. | `samples`: 16-Bit-Mono-Samples bei `SAMPLE_RATE` | vollständige WAV-Datei | – |

## `RoomImpulseResponseDesigner.Room`

```text
static final record RoomImpulseResponseDesigner.Room
```

Raum mit Grundriss, Deckenhöhe und mittlerem Absorptionsgrad.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `floor` | `List<RoomImpulseResponseDesigner.Room.Point>` | Eckpunkte des Grundrisses in Metern, mindestens drei, Reihenfolge entlang des Umrisses |
| `ceilingHeight` | `double` | Deckenhöhe in Metern, größer als 0 |
| `absorption` | `double` | mittlerer Absorptionsgrad der Oberflächen, größer als 0 und höchstens 1 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Room(List<RoomImpulseResponseDesigner.Room.Point> floor, double ceilingHeight, double absorption)` | Prüft die Raumdaten. | `floor`<br>`ceilingHeight`<br>`absorption` | `IllegalArgumentException`: bei zu wenigen Punkten, nicht positiver Höhe oder ungültigem Absorptionsgrad |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double floorArea()` | Grundfläche nach der Schuhbandformel. | – | Fläche in Quadratmetern | – |
| `double perimeter()` | Umfang des Grundrisses. | – | Umfang in Metern | – |
| `double sabineRt60()` | Nachhallzeit nach Sabine. | – | RT60 in Sekunden | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<RoomImpulseResponseDesigner.Room.Point> floor()` | – | – | – | – |
| `double ceilingHeight()` | – | – | – | – |
| `double absorption()` | – | – | – | – |

## `RoomImpulseResponseDesigner.Room.Point`

```text
static final record RoomImpulseResponseDesigner.Room.Point
```

Eckpunkt des Grundrisses in Metern.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | horizontale Koordinate |
| `y` | `double` | vertikale Koordinate des Grundrisses |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Point(double x, double y)` | – | `x`<br>`y` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |

## `SarifExporter`

```text
final class SarifExporter
```

Exportiert VJava-Diagnosen als SARIF 2.1.0 (für GitHub Code-Scanning und andere CI-Werkzeuge) oder als einfaches JSON-Array. Jede Diagnose wird zu einem SARIF-`result` mit physischem Ort (projektrelativer URI, 1-basierte Zeile und Spalte). Die Regeldefinitionen stammen aus dem `DiagnosticCatalog`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCHEMA` | `String` | `"https://json.schemastore.org/sarif-2.1.0.json"` | Schema-URI des SARIF-2.1.0-Formats. |
| `VERSION` | `String` | `"2.1.0"` | Versionsnummer des SARIF-Formats. |
| `TOOL_NAME` | `String` | `"vjavalint"` | Name des Werkzeugs im SARIF-Bericht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String toSarif(List<VJavaDiagnostic> diagnostics, String toolVersion)` | Erzeugt einen SARIF-2.1.0-Bericht. | `diagnostics`: Diagnosen in Ausgabereihenfolge<br>`toolVersion`: Version des Werkzeugs für `tool.driver.version` | formatiertes JSON-Dokument | – |
| `static String toJson(List<VJavaDiagnostic> diagnostics)` | Erzeugt ein einfaches JSON-Array der Diagnosen für Skripte und Editoren. | `diagnostics`: Diagnosen in Ausgabereihenfolge | kompaktes JSON-Array | – |

## `SceneHierarchyInspector`

```text
final class SceneHierarchyInspector extends UiNode
```

Laufzeit-Inspektor des Szenengraphen (`#1334`): Ebenen und Knoten mit Sichtbarkeits-Umschalter. Die Schalter wirken direkt auf den lebenden `SceneGraph`, also ab dem nächsten gerenderten Frame.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SceneHierarchyInspector(SceneGraph graph)` | Erzeugt den Inspektor. | `graph`: lebender Szenengraph | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> rows()` | Liefert die angezeigten Zeilen. | – | Texte in Zeichenreihenfolge | – |
| `void toggle(int row)` | Schaltet die Sichtbarkeit einer Zeile um (wie ein Klick). | `row`: Zeilenindex | – | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `ScenePacingDashboard`

```text
final class ScenePacingDashboard
```

Szenen-Pacing- und Wortbudget-Dashboard je `.vjava`-Skript (`#1293`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WORDS_PER_MINUTE` | `int` | `200` | Angenommenes Lesetempo in Wörtern je Minute. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScenePacingDashboard()` | Erzeugt das Dashboard. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<ScenePacingDashboard.Row> analyze(Path root)` | Analysiert alle Skripte eines Projekts. | `root`: Projektwurzel | eine Zeile je Skript in Dateinamenreihenfolge | `IOException`: bei Lesefehlern |
| `static List<ScenePacingDashboard.Row> sort(List<ScenePacingDashboard.Row> rows, ScenePacingDashboard.Column column)` | Sortiert die Tabelle so, dass Problemfälle oben stehen. | `rows`: Zeilen<br>`column`: Sortierspalte | sortierte Kopie | – |
| `static String render(List<ScenePacingDashboard.Row> rows)` | Formatiert die Tabelle. | `rows`: Zeilen | Texttabelle | – |

## `ScenePacingDashboard.Column`

```text
static final enum ScenePacingDashboard.Column
```

Sortierspalte.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SCRIPT` | Dateiname aufsteigend. |
| `WORDS` | Wortzahl absteigend. |
| `CHOICE_DENSITY` | Choice-Dichte aufsteigend. |
| `MINUTES` | Spieldauer absteigend. |
| `VOICE` | Voice-Abdeckung aufsteigend. |
| `ASSET_BYTES` | Asset-Größe absteigend. |
| `CHOICE_DISTANCE` | Längste Strecke ohne Menü absteigend. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ScenePacingDashboard.Column[] values()` | – | – | – | – |
| `static ScenePacingDashboard.Column valueOf(String name)` | – | `name` | – | – |

## `ScenePacingDashboard.Row`

```text
static final record ScenePacingDashboard.Row
```

Kennzahlen eines Skripts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `script` | `String` | Skriptpfad relativ zur Wurzel |
| `words` | `int` | Dialogwörter |
| `choices` | `int` | Anzahl Menüs |
| `choiceDensity` | `double` | Menüs je 1000 Wörter |
| `minutes` | `double` | geschätzte Lesedauer |
| `voiceCoverage` | `double` | Anteil vertonter Dialogzeilen in `[0, 1]` |
| `assetBytes` | `long` | Größe der referenzierten Asset-Dateien |
| `choiceDistance` | `int` | längste Wortstrecke ohne Menü |
| `distanceLine` | `int` | erste Zeile dieser Strecke |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Row(String script, int words, int choices, double choiceDensity, double minutes, double voiceCoverage, long assetBytes, int choiceDistance, int distanceLine)` | – | `script`<br>`words`<br>`choices`<br>`choiceDensity`<br>`minutes`<br>`voiceCoverage`<br>`assetBytes`<br>`choiceDistance`<br>`distanceLine` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String script()` | – | – | – | – |
| `int words()` | – | – | – | – |
| `int choices()` | – | – | – | – |
| `double choiceDensity()` | – | – | – | – |
| `double minutes()` | – | – | – | – |
| `double voiceCoverage()` | – | – | – | – |
| `long assetBytes()` | – | – | – | – |
| `int choiceDistance()` | – | – | – | – |
| `int distanceLine()` | – | – | – | – |

## `ScenePreviewPanel`

```text
final class ScenePreviewPanel
```

Engine-seitiger Teil der Szenen-Vorschau neben dem Skript (`#5293`): ordnet die Cursorzeile einem Label zu und rendert dessen erste Szene als PNG (`TemplateFrameRenderer`: echte Bilder, Pseudo-Glyphen für Text). Die VS-Code-Webview, die dieses PNG anzeigen soll, gibt es noch nicht. Nicht threadsicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScenePreviewPanel(Path projectRoot)` | Erzeugt die Vorschau für ein Projekt. | `projectRoot`: Projektwurzel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<ScenePreviewPanel.Preview> onCursorMoved(Path script, int line)` | Meldet eine Cursorbewegung. Gerendert wird nur, wenn der Cursor in ein anderes Label wechselt. | `script`: Skriptdatei<br>`line`: 1-basierte Cursorzeile | neues Bild oder leer, wenn sich das Label nicht geändert hat oder über der Zeile keines beginnt | `IOException`: bei Lesefehlern |
| `void invalidate()` | Verwirft das gemerkte Label, damit die nächste Cursorbewegung neu rendert (z. B. nach dem Speichern). | – | – | – |

## `ScenePreviewPanel.Preview`

```text
static final record ScenePreviewPanel.Preview
```

Neues Vorschaubild.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Label unter dem Cursor |
| `png` | `byte[]` | gerenderte Szene als PNG |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Preview(String label, byte[] png)` | – | `label`<br>`png` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `byte[] png()` | – | – | – | – |

## `ScopedSearchReplace`

```text
final class ScopedSearchReplace
```

Projektweites Suchen-und-Ersetzen mit AST-Scope-Filter und abwählbarem Vorschau-Baum (`#1307`). Im Modus `Mode#DIALOGUE_ONLY` werden ausschließlich die Texte von Dialogzeilen und Menüoptionen verändert; Interpolationen (`[name]`) und Text-Tags (`{b}`) bleiben unberührt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScopedSearchReplace()` | Erzeugt den Dienst. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ScopedSearchReplace.Preview preview(Path root, String query, String replacement, ScopedSearchReplace.Mode mode, String label)` | Sammelt alle Treffer unterhalb von `root` ohne etwas zu ändern. | `root`: Projektwurzel<br>`query`: nicht leerer Suchtext<br>`replacement`: Ersatztext<br>`mode`: Suchbereich<br>`label`: Labelname, nur für `Mode#LABEL` | Vorschau | `IOException`: bei Lesefehlern |
| `int apply(ScopedSearchReplace.Preview preview)` | Schreibt alle angewählten Treffer. | `preview`: Vorschau aus `preview` | Anzahl der Ersetzungen | `IOException`: bei Lese-/Schreibfehlern oder wenn sich eine Datei seit der Vorschau geändert hat |

## `ScopedSearchReplace.Hit`

```text
static final record ScopedSearchReplace.Hit
```

Ein Treffer im Vorschau-Baum.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | Skriptdatei |
| `line` | `int` | 1-basierte Zeile |
| `offset` | `int` | Zeichenposition in der Datei |
| `before` | `String` | Zeile vorher |
| `after` | `String` | Zeile nach Ersetzen nur dieses Treffers |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hit(Path file, int line, int offset, String before, String after)` | – | `file`<br>`line`<br>`offset`<br>`before`<br>`after` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `int offset()` | – | – | – | – |
| `String before()` | – | – | – | – |
| `String after()` | – | – | – | – |

## `ScopedSearchReplace.Mode`

```text
static final enum ScopedSearchReplace.Mode
```

Suchbereich.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DIALOGUE_ONLY` | Nur angezeigter Dialogtext. |
| `CODE_ONLY` | Nur Code außerhalb von Zeichenketten und Kommentaren. |
| `COMMENTS` | Nur Kommentare. |
| `LABEL` | Alles innerhalb eines bestimmten Labels. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ScopedSearchReplace.Mode[] values()` | – | – | – | – |
| `static ScopedSearchReplace.Mode valueOf(String name)` | – | `name` | – | – |

## `ScopedSearchReplace.Preview`

```text
static final record ScopedSearchReplace.Preview
```

Vorschau mit abwählbaren Treffern.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `query` | `String` | Suchtext |
| `replacement` | `String` | Ersatztext |
| `tree` | `Map<Path, List<ScopedSearchReplace.Hit>>` | Treffer je Datei |
| `excluded` | `Set<ScopedSearchReplace.Hit>` | abgewählte Treffer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Preview(String query, String replacement, Map<Path, List<ScopedSearchReplace.Hit>> tree, Set<ScopedSearchReplace.Hit> excluded)` | – | `query`<br>`replacement`<br>`tree`<br>`excluded` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setSelected(ScopedSearchReplace.Hit hit, boolean selected)` | Wählt einen Treffer ab oder wieder an. | `hit`: Treffer<br>`selected`: `true` = ersetzen | – | – |
| `String render()` | Rendert den Baum als Text. | – | Datei-Knoten mit eingerückten Diff-Zeilen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String query()` | – | – | – | – |
| `String replacement()` | – | – | – | – |
| `Map<Path, List<ScopedSearchReplace.Hit>> tree()` | – | – | – | – |
| `Set<ScopedSearchReplace.Hit> excluded()` | – | – | – | – |

## `ScriptFlowGraphExporter`

```text
final class ScriptFlowGraphExporter
```

Builds and exports directed control-flow graphs across labels, conditionals, menus, and UI screen actions in a `VJavaAst.ProjectAst`. Supports reachability analysis from the project's configured entry label (plus `Jump` and `Call` actions declared inside `screen` definitions) and exports graphs in Mermaid (`flowchart TD`) and Graphviz DOT formats.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScriptFlowGraphExporter()` | Creates a new `ScriptFlowGraphExporter`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ScriptFlowGraphExporter.FlowGraph buildGraph(VJavaAst.ProjectAst project)` | Builds a `FlowGraph` from `project` by traversing all label statements (including nested `VJavaAst.IfStatement` and `VJavaAst.MenuStatement` blocks) as well as `Jump`/`Call` actions in `VJavaAst.ScreenDef` widgets. | `project`: unified project AST (must not be `null`) | immutable `FlowGraph` | – |
| `String toMermaid(ScriptFlowGraphExporter.FlowGraph graph)` | Renders `graph` as a Mermaid `flowchart TD` diagram. | `graph`: control-flow graph to render (must not be `null`) | Mermaid flowchart text | – |
| `String toDot(ScriptFlowGraphExporter.FlowGraph graph)` | Renders `graph` as a Graphviz `digraph` document. | `graph`: control-flow graph to render (must not be `null`) | Graphviz DOT text | – |
| `String exportMermaid(VJavaAst.ProjectAst project)` | Convenience method that builds a `FlowGraph` from `project` and exports it as Mermaid text. | `project`: unified project AST (must not be `null`) | Mermaid `flowchart TD` text | – |

## `ScriptFlowGraphExporter.EdgeKind`

```text
static final enum ScriptFlowGraphExporter.EdgeKind
```

Kind of directed control-flow transition in a `FlowGraph`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JUMP` | Direct `jump` statement or screen `Jump(...)` action. |
| `CALL` | Subroutine `call` statement or screen `Call(...)` action. |
| `MENU` | Choice branch inside a `menu` block. |
| `MENU_TIMEOUT` | Automatic timeout branch on a `menu` block. |
| `ENTRY` | Synthetic entry edge targeting the project's entry label. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ScriptFlowGraphExporter.EdgeKind[] values()` | – | – | – | – |
| `static ScriptFlowGraphExporter.EdgeKind valueOf(String name)` | – | `name` | – | – |

## `ScriptFlowGraphExporter.FlowEdge`

```text
static final record ScriptFlowGraphExporter.FlowEdge
```

Immutable directed edge in a script control-flow graph.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `fromLabel` | `String` | source label or synthetic origin (e.g. `"__entry__"` or `"screen:<name>"`) |
| `toLabel` | `String` | target label name |
| `kind` | `ScriptFlowGraphExporter.EdgeKind` | transition kind |
| `conditionLabel` | `String` | optional branch/choice condition description (never `null`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FlowEdge(String fromLabel, String toLabel, ScriptFlowGraphExporter.EdgeKind kind, String conditionLabel)` | Validates edge endpoints and normalizes optional condition text. | `fromLabel`<br>`toLabel`<br>`kind`<br>`conditionLabel` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String fromLabel()` | – | – | – | – |
| `String toLabel()` | – | – | – | – |
| `ScriptFlowGraphExporter.EdgeKind kind()` | – | – | – | – |
| `String conditionLabel()` | – | – | – | – |

## `ScriptFlowGraphExporter.FlowGraph`

```text
static final record ScriptFlowGraphExporter.FlowGraph
```

Immutable control-flow graph for a KAGAYAKI project.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entryLabel` | `String` | configured project entry label name |
| `labels` | `Set<String>` | unmodifiable set of all defined script labels |
| `edges` | `List<ScriptFlowGraphExporter.FlowEdge>` | unmodifiable list of directed flow edges in discovery order |
| `unreachableLabels` | `Set<String>` | unmodifiable set of defined labels unreachable from `entryLabel` or screens |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FlowGraph(String entryLabel, Set<String> labels, List<ScriptFlowGraphExporter.FlowEdge> edges, Set<String> unreachableLabels)` | Enforces non-null fields and defensive unmodifiable collections. | `entryLabel`<br>`labels`<br>`edges`<br>`unreachableLabels` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String entryLabel()` | – | – | – | – |
| `Set<String> labels()` | – | – | – | – |
| `List<ScriptFlowGraphExporter.FlowEdge> edges()` | – | – | – | – |
| `Set<String> unreachableLabels()` | – | – | – | – |

## `ScriptMetricsReport`

```text
final record ScriptMetricsReport
```

Code-Metriken eines Skriptprojekts (`#5370`): Wörter je Charakter, zyklomatische Komplexität, Label-Größe und Verzweigungsgrad, ausgebbar als HTML. Zählregeln: Ein Wort ist eine durch Leerraum getrennte Zeichenfolge mit mindestens einem Buchstaben oder einer Ziffer, nach Entfernen der \{…\} -Tags. Gezählt werden Dialog- und Erzählzeilen, nicht Menütexte. Komplexität: `1` plus je `if`/`elif`, `while`, `repeat`, bedingte Menüauswahl und jede zusätzliche Alternative eines `menu`, `match` oder `random`. Label-Größe: Zahl aller (auch verschachtelter) Anweisungen. Verzweigungsgrad: Zahl verschiedener `jump`-/`call`-Ziele.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `wordsPerSpeaker` | `Map<String, Integer>` | Sprecher-ID (Erzähler: `narrator`) auf Wortzahl |
| `labels` | `List<ScriptMetricsReport.LabelMetrics>` | Metriken je Label, nach Name sortiert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScriptMetricsReport(Map<String, Integer> wordsPerSpeaker, List<ScriptMetricsReport.LabelMetrics> labels)` | Macht die Sammlungen unveränderlich (Sortierung bleibt erhalten). | `wordsPerSpeaker`<br>`labels` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ScriptMetricsReport analyze(VJavaAst.ProjectAst project)` | Analysiert ein Projekt. | `project`: Projekt-AST | Bericht | – |
| `String toHtml()` | Rendert den Bericht als eigenständige HTML-Seite. | – | HTML | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, Integer> wordsPerSpeaker()` | – | – | – | – |
| `List<ScriptMetricsReport.LabelMetrics> labels()` | – | – | – | – |

## `ScriptMetricsReport.LabelMetrics`

```text
static final record ScriptMetricsReport.LabelMetrics
```

Metriken eines Labels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Labelname |
| `statements` | `int` | Label-Größe in Anweisungen |
| `words` | `int` | Dialogwörter im Label |
| `complexity` | `int` | zyklomatische Komplexität |
| `outDegree` | `int` | verschiedene Sprung- und Aufrufziele |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LabelMetrics(String name, int statements, int words, int complexity, int outDegree)` | – | `name`<br>`statements`<br>`words`<br>`complexity`<br>`outDegree` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int statements()` | – | – | – | – |
| `int words()` | – | – | – | – |
| `int complexity()` | – | – | – | – |
| `int outDegree()` | – | – | – | – |

## `ScriptWordCountAnalyzer`

```text
final class ScriptWordCountAnalyzer
```

Computes dialogue line, word, character, and estimated reading-time statistics for a `VJavaAst.ProjectAst`. Recursively traverses `VJavaAst.SayStatement`s across all script labels, including nested `VJavaAst.IfStatement` and `VJavaAst.MenuStatement` branches, and strips inline `{...}` rich-text tags prior to counting words and characters.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `WORDS_PER_MINUTE` | `double` | `200.0` | Assumed reading speed in words per minute used to estimate reading time. |
| `NARRATOR_SPEAKER_ID` | `String` | `"narrator"` | Canonical speaker ID assigned to narrator dialogue lines without an explicit speaker. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScriptWordCountAnalyzer()` | Creates a new `ScriptWordCountAnalyzer`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ScriptWordCountAnalyzer.ScriptStatsReport analyze(VJavaAst.ProjectAst project)` | Analyzes all `VJavaAst.SayStatement`s across `project`. | `project`: unified project AST (must not be `null`) | immutable `ScriptStatsReport` | – |
| `static String stripRichTextTags(String text)` | Strips KAGAYAKI inline `{...}` rich-text tags while preserving escaped `{{} / {@code }}` braces as single literal brace characters. | `text`: raw dialogue string (must not be `null`) | plain dialogue text with inline tags removed | – |

## `ScriptWordCountAnalyzer.ScriptStatsReport`

```text
static final record ScriptWordCountAnalyzer.ScriptStatsReport
```

Immutable script word-count report across an entire project.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `totalLines` | `int` | total number of `VJavaAst.SayStatement` lines |
| `totalWords` | `int` | total word count across all dialogue lines |
| `totalCharacters` | `int` | total character count across all tag-stripped dialogue lines |
| `estimatedReadingMinutes` | `double` | estimated reading duration in minutes (`totalWords / 200.0`) |
| `perSpeaker` | `Map<String, ScriptWordCountAnalyzer.SpeakerStats>` | unmodifiable sorted map of speaker ID to `SpeakerStats` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScriptStatsReport(int totalLines, int totalWords, int totalCharacters, double estimatedReadingMinutes, Map<String, ScriptWordCountAnalyzer.SpeakerStats> perSpeaker)` | Validates report totals and wraps `perSpeaker` in an unmodifiable sorted map. | `totalLines`<br>`totalWords`<br>`totalCharacters`<br>`estimatedReadingMinutes`<br>`perSpeaker` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<ScriptWordCountAnalyzer.SpeakerStats> findSpeaker(String speakerId)` | Looks up statistics for a specific speaker identifier. | `speakerId`: speaker identifier to look up (must not be `null`) | matching `SpeakerStats`, if present | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int totalLines()` | – | – | – | – |
| `int totalWords()` | – | – | – | – |
| `int totalCharacters()` | – | – | – | – |
| `double estimatedReadingMinutes()` | – | – | – | – |
| `Map<String, ScriptWordCountAnalyzer.SpeakerStats> perSpeaker()` | – | – | – | – |

## `ScriptWordCountAnalyzer.SpeakerStats`

```text
static final record ScriptWordCountAnalyzer.SpeakerStats
```

Aggregated dialogue statistics for a single speaker.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `speakerId` | `String` | speaker identifier (or `{@value #NARRATOR_SPEAKER_ID}` for narration) |
| `lineCount` | `int` | number of spoken dialogue lines |
| `wordCount` | `int` | total number of words across all lines |
| `charCount` | `int` | total number of characters across all tag-stripped lines |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpeakerStats(String speakerId, int lineCount, int wordCount, int charCount)` | Validates speaker identifier and non-negative counters. | `speakerId`<br>`lineCount`<br>`wordCount`<br>`charCount` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String speakerId()` | – | – | – | – |
| `int lineCount()` | – | – | – | – |
| `int wordCount()` | – | – | – | – |
| `int charCount()` | – | – | – | – |

## `ScrubInputMapper`

```text
final class ScrubInputMapper
```

Abbildung von MIDI-CC- und Gamepad-Achsenwerten auf Timeline-Scrubbing (`#1365`). Eingehende Werte überschreiben einen einzigen Zielwert (`offer(double)`), damit sich bei schnellen Drehgebern keine Ereignisschlange staut; der Renderthread holt den jeweils neuesten Wert über `drain()` ab. Die Geräteanbindung (javax.sound.midi, SDL-Gamepad) liegt außerhalb dieser Klasse.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScrubInputMapper()` | Erzeugt einen Mapper ohne ausstehenden Zielwert. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double normalizeCc(int cc)` | Normalisiert einen MIDI-Controller-Wert. | `cc`: Controller-Wert 0–127 | Wert im Bereich 0 bis 1 | `IllegalArgumentException`: wenn `cc` außerhalb von 0–127 liegt |
| `static double applyDeadZone(double axis, double dead)` | Wendet eine Totzone auf eine Achse im Bereich −1 bis 1 an. Innerhalb der Totzone ist das Ergebnis 0, außerhalb wird der Ausschlag auf −1 bis 1 gestreckt. | `axis`: Achsenwert −1 bis 1<br>`dead`: Totzone 0 bis 1 (exklusiv) | bereinigter Achsenwert | – |
| `static long playheadMicros(double normalized, long durationMicros)` | Playhead-Position zu einem normalisierten Wert. | `normalized`: Wert 0 bis 1<br>`durationMicros`: Länge der Timeline in Mikrosekunden | Position in Mikrosekunden | – |
| `void offer(double normalized)` | Übernimmt den neuesten Zielwert; ältere, noch nicht abgeholte Werte werden verworfen. | `normalized`: Wert 0 bis 1, wird auf den Bereich geklemmt | – | – |
| `Optional<Double> drain()` | Holt den neuesten Zielwert seit dem letzten Abholen. | – | Zielwert, oder leer wenn seit dem letzten Abholen keiner eingegangen ist | – |

## `SecretScanner`

```text
final class SecretScanner
```

Durchsucht Text (Repository-Diffs, Ressourcen-Dateien) nach privaten Schlüsseln, Cloud- und Plattform-Tokens sowie offensichtlich hartcodierten Zugangsdaten (#3238). Aufruf: `SecretScanner [--stdin] [Datei ...]`. Der Prozess endet mit Exit-Code 1, sobald mindestens ein Fund existiert, sonst mit 0. Die Klasse hat keine Abhängigkeiten und läuft auch als Single-File-Programm (`java SecretScanner.java`), damit der Pre-Push-Hook keinen Gradle-Lauf benötigt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EXIT_FINDINGS` | `int` | `1` | Exit-Code, wenn mindestens ein Fund gemeldet wurde. |
| `EXIT_CLEAN` | `int` | `0` | Exit-Code, wenn kein Fund vorliegt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<SecretScanner.Finding> scan(String source, String text)` | Sucht alle Funde in einem Text. | `source`: Quelle für die Ausgabe<br>`text`: zu durchsuchender Text | Funde in Zeilenreihenfolge, nie `null` | – |
| `static int run(String[] args, InputStream stdin, PrintStream out)` | Führt den Scan für Dateien oder stdin aus und schreibt Funde nach `out`. | `args`: Kommandozeilenargumente: `--stdin` und/oder Dateipfade<br>`stdin`: Eingabestrom für `--stdin`<br>`out`: Ausgabe für Funde | `EXIT_FINDINGS` bei Funden, sonst `EXIT_CLEAN` | `IOException`: wenn eine Datei nicht gelesen werden kann |
| `static void main(String[] args)` | Einstiegspunkt für Hook und CLI. | `args`: Argumente, siehe `run(String[], InputStream, PrintStream)` | – | `IOException`: bei Lesefehlern |

## `SecretScanner.Finding`

```text
static final record SecretScanner.Finding
```

Ein einzelner Fund.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `String` | Quelle (Dateiname oder `stdin`) |
| `line` | `int` | Zeilennummer, beginnend bei 1 |
| `rule` | `String` | menschenlesbare Regel, die angeschlagen hat |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(String source, int line, String rule)` | – | `source`<br>`line`<br>`rule` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String source()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String rule()` | – | – | – | – |

## `SemVer`

```text
final class SemVer
```

SemVer-2.0.0-Versionen und -Bereiche für den Mod-/Plugin-Resolver (`#2825`). Bereichssyntax (npm-kompatible Teilmenge): `*`/`x`, exakte Versionen (`1.2.3`, `=1.2.3`), Vergleiche (`>`, `>=`, `<`, `<=`), `^1.2.3`, `~1.2.3`, Teilversionen (`1`, `1.2`, `1.x`), Bindestrich-Bereiche (`1.0.0 - 2.0.0`), Leerzeichen = UND, `||` = ODER. Vorabversionen (`1.0.0-beta`) erfüllen einen Bereich nur, wenn ein Vergleich desselben UND-Blocks eine Vorabversion mit gleichem `major.minor.patch` nennt (npm-Regel).

## `SemVer.Range`

```text
static final class SemVer.Range
```

Ein SemVer-Bereich (ODER über UND-Blöcke von Vergleichen); unveränderlich, Gleichheit über den Quelltext.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SemVer.Range parse(String text)` | Parst einen Bereich. | `text`: Bereichstext, z. B. `^1.2.0 \|\| >=2.1.0 <3.0.0` | Bereich | `IllegalArgumentException`: bei ungültiger Syntax |
| `boolean contains(SemVer.Version version)` | Prüft, ob eine Version im Bereich liegt. | `version`: Version | `true`, wenn mindestens ein UND-Block erfüllt ist | – |
| `String source()` | Liefert den Originaltext. | – | Bereichstext | – |
| `String toString()` | – | – | – | – |
| `boolean equals(Object other)` | – | `other` | – | – |
| `int hashCode()` | – | – | – | – |

## `SemVer.Version`

```text
static final record SemVer.Version implements Comparable<SemVer.Version>
```

Eine SemVer-2.0.0-Version. Die Ordnung folgt der SemVer-Präzedenz (§11); Build-Metadaten haben dort keine Präzedenz und dienen hier nur als letzter, deterministischer Gleichstandsbrecher.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `major` | `int` | Hauptversion |
| `minor` | `int` | Nebenversion |
| `patch` | `int` | Patch-Version |
| `prerelease` | `List<String>` | Vorabkennungen (leer = Release) |
| `build` | `String` | Build-Metadaten (leer = keine) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Version(int major, int minor, int patch, List<String> prerelease, String build)` | Validiert und kopiert die Felder. | `major`: Hauptversion<br>`minor`: Nebenversion<br>`patch`: Patch-Version<br>`prerelease`: Vorabkennungen<br>`build`: Build-Metadaten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SemVer.Version parse(String text)` | Parst eine vollständige SemVer-Version (optional mit führendem `v`). | `text`: Versionstext, z. B. `1.4.0-rc.1+build.7` | Version | `IllegalArgumentException`: wenn der Text keine gültige SemVer-Version ist |
| `boolean isPrerelease()` | Liefert, ob es sich um eine Vorabversion handelt. | – | `true` bei Vorabkennungen | – |
| `int compareTo(SemVer.Version o)` | – | `o` | – | – |
| `int comparePrecedence(SemVer.Version o)` | Vergleicht nach SemVer-Präzedenz ohne Build-Metadaten. | `o`: andere Version | Vergleichsergebnis | – |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int major()` | – | – | – | – |
| `int minor()` | – | – | – | – |
| `int patch()` | – | – | – | – |
| `List<String> prerelease()` | – | – | – | – |
| `String build()` | – | – | – | – |

## `ServerRuntimeBundler`

```text
final class ServerRuntimeBundler
```

Erzeugt per `jlink` eine minimale Java-Laufzeit für den Language-Server (`#5296`). Für fremde Plattformen wird das `jmods`-Verzeichnis eines JDK der Zielplattform (gleiche Java-Version) übergeben; ohne Angabe wird die Laufzeit für die Host-Plattform gebaut. Die Engine-Jars liegen nicht in der Laufzeit, sondern werden beim Start per Klassenpfad angegeben.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SERVER_MODULES` | `List<String>` | – | Module des Language-Servers: `java.base`, der Java-Compiler für eingebettete Java-Blöcke und das Zip-Dateisystem, das der Compiler zum Lesen von Jars braucht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ServerRuntimeBundler.ServerRuntime bundle(Path output)` | Baut die Laufzeit mit `SERVER_MODULES` für die Host-Plattform. | `output`: noch nicht vorhandenes Zielverzeichnis | Laufzeit | `IOException`: wenn `jlink` fehlt oder fehlschlägt |
| `static ServerRuntimeBundler.ServerRuntime bundle(Path output, Path targetJmods)` | Baut die Laufzeit mit `SERVER_MODULES`. | `output`: noch nicht vorhandenes Zielverzeichnis<br>`targetJmods`: `jmods` der Zielplattform oder `null` für den Host | Laufzeit | `IOException`: wenn `jlink` fehlt oder fehlschlägt |

## `ServerRuntimeBundler.ServerRuntime`

```text
static final record ServerRuntimeBundler.ServerRuntime
```

Fertige Laufzeit.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `home` | `Path` | Wurzel der Laufzeit |
| `java` | `Path` | Startprogramm |
| `sizeBytes` | `long` | Größe aller Dateien |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ServerRuntime(Path home, Path java, long sizeBytes)` | – | `home`<br>`java`<br>`sizeBytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path home()` | – | – | – | – |
| `Path java()` | – | – | – | – |
| `long sizeBytes()` | – | – | – | – |

## `ShaderGraphDocument`

```text
final class ShaderGraphDocument
```

Datenmodell des Shader-Graph-Editors (`#4636`): Knoten mit typisierten Ports, Verbindungen, Zyklen- und Typprüfung sowie kanonische JSON-Serialisierung als `.kagshader`. Ports sind typisiert (`PortType`): `float1`–`float4`, `Texture2D` und `Sampler`. Eine Verbindung `(from, to, input)` führt den Ausgang von `from` an den Eingang `input` von `to`. Typ-Unverträglichkeiten, doppelte Eingänge, unbekannte Knoten und Zyklen werden beim Verbinden und beim Laden abgewiesen. Die Serialisierung ist kanonisch: feste Schlüsselreihenfolge, Knoten nach ID, Verbindungen nach `(to, input)`, Floats über `Float#toString(float)`, LF-Zeilenenden und abschließender Zeilenumbruch. Dadurch ist `toBytes(fromBytes(x)) == x` für jede kanonische Datei. Das Laden akzeptiert nur Dateien bis `MAX_BYTES` mit höchstens `MAX_NODES` Knoten und `MAX_LINKS` Verbindungen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FORMAT` | `String` | `"kagshader"` | Formatkennung im Dateikopf. |
| `VERSION` | `int` | `1` | Formatversion. |
| `MAX_BYTES` | `int` | `1048576` | Größenlimit beim Laden in Byte. |
| `MAX_NODES` | `int` | `4096` | Höchstzahl der Knoten je Graph. |
| `MAX_LINKS` | `int` | `16384` | Höchstzahl der Verbindungen je Graph. |
| `MAX_VALUES` | `int` | `16` | Höchstzahl der Werte je Knoten. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShaderGraphDocument()` | Leerer Graph. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int addNode(String kind, ShaderGraphDocument.PortType output, List<ShaderGraphDocument.PortType> inputs, List<Float> values)` | Fügt einen Knoten hinzu und vergibt die nächste freie ID. | `kind`: Knotentyp<br>`output`: Ausgangstyp<br>`inputs`: Eingangstypen<br>`values`: Konstantenwerte | die vergebene ID | `IllegalStateException`: wenn `MAX_NODES` erreicht ist |
| `void setValues(int id, List<Float> values)` | Ersetzt die Konstantenwerte eines Knotens; Struktur, Typen und Verbindungen bleiben unverändert. | `id`: Knoten-ID<br>`values`: neue Werte (endlich, höchstens `MAX_VALUES`) | – | `IllegalArgumentException`: bei unbekanntem Knoten oder ungültigen Werten |
| `void connect(int from, int to, int input)` | Verbindet einen Ausgang mit einem freien Eingang. | `from`: erzeugender Knoten<br>`to`: verbrauchender Knoten<br>`input`: Eingangsindex | – | `IllegalArgumentException`: bei unbekannten Knoten, ungültigem Index, Typkonflikt, belegtem Eingang oder Zyklus<br>`IllegalStateException`: wenn `MAX_LINKS` erreicht ist |
| `List<ShaderGraphDocument.Node> nodes()` | Liefert die Knoten nach ID. | – | unveränderliche Liste | – |
| `List<ShaderGraphDocument.Link> links()` | Liefert die Verbindungen nach `(to, input)`. | – | unveränderliche Liste | – |
| `byte[] toBytes()` | Serialisiert den Graphen kanonisch als `.kagshader`. | – | UTF-8-Bytes | – |
| `static ShaderGraphDocument fromBytes(byte[] data)` | Lädt einen Graphen aus `.kagshader`-Bytes und prüft Format, Limits, Typen, Zyklen und Verbindungen. | `data`: UTF-8-Bytes der Datei | geladener Graph | `IllegalArgumentException`: bei Formatfehlern, Limitverletzungen oder ungültigen Verbindungen |

## `ShaderGraphDocument.Link`

```text
static final record ShaderGraphDocument.Link
```

Eine Verbindung vom Ausgang eines Knotens an einen Eingang eines anderen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `from` | `int` | ID des erzeugenden Knotens |
| `to` | `int` | ID des verbrauchenden Knotens |
| `input` | `int` | Eingangsindex am verbrauchenden Knoten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Link(int from, int to, int input)` | – | `from`<br>`to`<br>`input` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int from()` | – | – | – | – |
| `int to()` | – | – | – | – |
| `int input()` | – | – | – | – |

## `ShaderGraphDocument.Node`

```text
static final record ShaderGraphDocument.Node
```

Ein Knoten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | eindeutige ID, vergeben in Einfügereihenfolge und nie wiederverwendet |
| `kind` | `String` | Art des Knotens, z. B. `constant`, `mix` |
| `output` | `ShaderGraphDocument.PortType` | Ausgangstyp |
| `inputs` | `List<ShaderGraphDocument.PortType>` | Eingangstypen in Portreihenfolge |
| `values` | `List<Float>` | Konstantenwerte (endlich, höchstens `MAX_VALUES`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Node(int id, String kind, ShaderGraphDocument.PortType output, List<ShaderGraphDocument.PortType> inputs, List<Float> values)` | Prüft die Komponenten und kopiert Listen defensiv. | `id`<br>`kind`<br>`output`<br>`inputs`<br>`values` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `String kind()` | – | – | – | – |
| `ShaderGraphDocument.PortType output()` | – | – | – | – |
| `List<ShaderGraphDocument.PortType> inputs()` | – | – | – | – |
| `List<Float> values()` | – | – | – | – |

## `ShaderGraphDocument.PortType`

```text
static final enum ShaderGraphDocument.PortType
```

Typ eines Ports.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLOAT1` | Skalar. |
| `FLOAT2` | Zweikomponentiger Vektor. |
| `FLOAT3` | Dreikomponentiger Vektor. |
| `FLOAT4` | Vierkomponentiger Vektor. |
| `TEXTURE2D` | 2D-Textur. |
| `SAMPLER` | Texturabtaster. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ShaderGraphDocument.PortType[] values()` | – | – | – | – |
| `static ShaderGraphDocument.PortType valueOf(String name)` | – | `name` | – | – |

## `ShaderHotReloader`

```text
final class ShaderHotReloader<P> implements AutoCloseable
```

Shader-Hot-Reload (`#4650`): beobachtet GLSL-Dateien (`.vert`, `.frag`, `.comp`) und Abschnittsdateien (`.kagshader`, `.glsl`) in einem Verzeichnis, kompiliert geänderte Programme im Hintergrund über eine `PipelineFactory` und tauscht die Pipeline erst aus, wenn ein Frame des Render-Threads abgeschlossen ist. Dateiformate. `name.vert`/`name.frag`/`name.comp` bilden zusammen das Programm `name`. Eine `.kagshader`- bzw. `.glsl`-Datei enthält ein ganzes Programm; Abschnitte beginnen mit `#stage vertex`, `#stage fragment` oder `#stage compute`. Beobachtung. Ein eigener Daemon-Thread fragt alle `pollMillis` Millisekunden Änderungszeit und Größe ab (der `WatchService` des JDK ist auf macOS ein Polling mit Sekundenlatenz). Eine Änderung wird erst übernommen, wenn sie einen weiteren Durchlauf unverändert blieb (halb geschriebene Dateien); kürzlich geänderte Dateien werden zusätzlich per Inhalts-Hash verglichen. Austausch. `current(String)` liefert die Pipeline für den Frame, der gerade aufgezeichnet wird. Das Fertigstellen eines Frames meldet der Render-Thread mit `frameRetired(long)`; erst dort wird eine neue Pipeline sichtbar, die alte zerstört `PipelineFactory#destroy(Object)` nach dem Abschluss des letzten Frames, der sie noch verwenden konnte. Schlägt eine Kompilierung fehl, bleibt die alte Pipeline aktiv, der Fehler steht in `problems()` und wird an die `VkDebugMessenger.ProblemsSink` gemeldet; ein späterer erfolgreicher Build entfernt ihn. Die Vulkan-Anbindung läuft über `VulkanBackendPipelineFactory` und den `PipelineBackend`-SPI (kein echtes Vulkan im Build). Nicht in das Studio-Fenster verdrahtet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShaderHotReloader(Path root, ShaderHotReloader.PipelineFactory<P> factory, VkDebugMessenger.ProblemsSink sink, long pollMillis)` | Erzeugt den Reloader (noch ohne Thread; zuerst `loadAll()`, dann `start()`). | `root`: Verzeichnis mit den Shaderdateien (rekursiv)<br>`factory`: erzeugt die Pipelines<br>`sink`: Problems-Panel (darf `null` sein)<br>`pollMillis`: Abfrageintervall in Millisekunden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void loadAll()` | Kompiliert alle Programme des Verzeichnisses synchron auf dem aufrufenden Thread und macht sie sofort aktuell; Fehler landen in `problems()`. | – | – | `IOException`: wenn das Verzeichnis nicht gelesen werden kann |
| `void adopt(String program, P pipeline)` | Übernimmt eine bereits auf dem Render-Thread erzeugte Pipeline als aktuelle (für OpenGL, wo die Fabrik nur im geteilten Hintergrund-Kontext arbeiten darf). Danach `snapshot()` aufrufen. | `program`: Programmname<br>`pipeline`: aktuelle Pipeline | – | – |
| `void snapshot()` | Merkt den Stand aller Dateien als Ausgangszustand; nur spätere Änderungen lösen eine Neukompilierung aus. | – | – | `IOException`: wenn das Verzeichnis nicht gelesen werden kann |
| `void start()` | Startet den Beobachtungs-Thread. | – | – | – |
| `P current(String program)` | Liefert die Pipeline für den Frame, der gerade aufgezeichnet wird. | `program`: Programmname | Pipeline oder `null`, wenn es noch nie erfolgreich kompiliert wurde | – |
| `void beginFrame(long frame)` | Meldet den Beginn der Aufzeichnung eines Frames (Render-Thread). | `frame`: laufende Frame-Nummer | – | – |
| `void frameRetired(long frame)` | Meldet, dass der Frame `frame` abgeschlossen ist (Render-Thread): neue Pipelines werden aktuell, alte zerstört, sobald kein Frame sie mehr verwenden kann. | `frame`: abgeschlossene Frame-Nummer | – | – |
| `int swapCount(String program)` | Zählt die Austausche eines Programms. | `program`: Programmname | Anzahl | – |
| `long lastSwapNanos(String program)` | Liefert den Zeitpunkt (`System#nanoTime()`) des letzten Austauschs. | `program`: Programmname | Nanosekunden oder `0` | – |
| `long lastDetectNanos()` | Liefert den Zeitpunkt, an dem die letzte Änderung erkannt wurde. | – | `System#nanoTime()` oder `0` | – |
| `long lastStagedNanos()` | Liefert den Zeitpunkt, an dem die letzte neue Pipeline fertig bereitstand. | – | `System#nanoTime()` oder `0` | – |
| `List<ShaderHotReloader.Problem> problems()` | Liefert die aktuell sichtbaren Fehler (alle Programme). | – | Fehler | – |
| `static VkDebugMessenger.ProblemEntry toEntry(ShaderHotReloader.Problem problem)` | Wandelt einen Fehler in einen Eintrag des Problems-Panels. | `problem`: Fehler | Eintrag mit Dateiname und Zeile im Text | – |
| `void close()` | – | – | – | – |
| `static int lineFromLog(String log)` | Liest die Zeilennummer aus einem GLSL-Compilerlog (`ERROR: 0:12: ...`). | `log`: Log des Treibers | Zeile oder `0` | – |

## `ShaderHotReloader.PipelineFactory`

```text
static interface ShaderHotReloader.PipelineFactory<P>
```

Erzeugt und zerstört Pipelines.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `P create(ShaderHotReloader.Program program)` | Kompiliert ein Programm (läuft auf dem Hintergrund-Thread). | `program`: Programm | neue Pipeline | `ShaderHotReloader.ShaderCompileException`<br>`ShaderCompileException`: bei Fehlern im Shadertext |
| `void destroy(P pipeline)` | Zerstört eine nicht mehr benutzte Pipeline (läuft auf dem Render-Thread, aus `frameRetired`). | `pipeline`: Pipeline | – | – |

## `ShaderHotReloader.Problem`

```text
static final record ShaderHotReloader.Problem
```

Ein sichtbarer Fehler für das Problems-Panel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `program` | `String` | Programmname |
| `file` | `String` | Datei |
| `line` | `int` | Zeile (1-basiert) oder `0` |
| `message` | `String` | Meldung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Problem(String program, String file, int line, String message)` | – | `program`<br>`file`<br>`line`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String program()` | – | – | – | – |
| `String file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `ShaderHotReloader.Program`

```text
static final record ShaderHotReloader.Program
```

Ein Shader-Programm aus Dateien.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Programmname |
| `stages` | `Map<ShaderTranspiler.Stage, ShaderHotReloader.SourceStage>` | Stufen in Reihenfolge Vertex, Fragment, Compute |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Program(String name, Map<ShaderTranspiler.Stage, ShaderHotReloader.SourceStage> stages)` | Kopiert die Stufen. | `name`<br>`stages` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String glsl(ShaderTranspiler.Stage stage)` | Liefert den GLSL-Text einer Stufe. | `stage`: Stufe | Quelltext oder `null` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `Map<ShaderTranspiler.Stage, ShaderHotReloader.SourceStage> stages()` | – | – | – | – |

## `ShaderHotReloader.ShaderCompileException`

```text
static final class ShaderHotReloader.ShaderCompileException extends Exception
```

Fehler beim Kompilieren oder Linken einer Pipeline.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShaderCompileException(String message, ShaderTranspiler.Stage stage, int line)` | Erzeugt den Fehler. | `message`: Meldung des Compilers<br>`stage`: betroffene Stufe oder `null`<br>`line`: Zeile innerhalb der Stufe (1-basiert) oder `0`, wenn unbekannt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ShaderTranspiler.Stage stage()` | Liefert die betroffene Stufe. | – | Stufe oder `null` | – |
| `int line()` | Liefert die Zeile innerhalb der Stufe. | – | Zeile oder `0` | – |

## `ShaderHotReloader.SourceStage`

```text
static final record ShaderHotReloader.SourceStage
```

Eine Stufe eines Programms mit Herkunft.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | Quelldatei |
| `lineOffset` | `int` | Zeilen der Datei vor dem ersten GLSL-Zeichen der Stufe |
| `glsl` | `String` | GLSL-Text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SourceStage(Path file, int lineOffset, String glsl)` | – | `file`<br>`lineOffset`<br>`glsl` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `int lineOffset()` | – | – | – | – |
| `String glsl()` | – | – | – | – |

## `ShaderSpirvValidator`

```text
final class ShaderSpirvValidator
```

Validiert alle Engine-Shader über statische Uniform-Binding-Prüfungen sowie optional über die externen Werkzeuge `glslangValidator` und `spirv-val` (`#3244`). Ablauf pro Shader-Programm: • Übersetzung nach `ShaderTranspiler.Target#OPENGL_CORE` und `ShaderTranspiler.Target#VULKAN` samt `ShaderTranspiler#validate(List)`. • Strenge Prüfung aller Uniform-/Buffer-Bindings und `set`/`binding`-Eindeutigkeit über alle Render-Backends (keine undefinierten oder kollidierenden Bindings). • Falls `glslangValidator` und `spirv-val` im `PATH` liegen: GLSL-Lint für OpenGL Core (`glslangValidator -S <stufe>`), SPIR-V-Kompilierung für Vulkan 1.2 (`glslangValidator -V --target-env vulkan1.2`) und abschließende Prüfung mit `spirv-val --target-env vulkan1.2`. Auf Rechnern ohne `glslang-tools`/`spirv-tools` laufen die internen Prüfungen ohne Fehler weiter, sofern nicht `--require-tools` gesetzt ist.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EXIT_OK` | `int` | `0` | Exit-Code bei bestandener Validierung. |
| `EXIT_INVALID` | `int` | `1` | Exit-Code bei Shader-Kompilier- oder Binding-Fehlern. |
| `EXIT_USAGE_OR_TOOLS_MISSING` | `int` | `2` | Exit-Code bei ungültigen Argumenten oder fehlenden Pflicht-Werkzeugen (`--require-tools`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> checkUniformBindings(List<ShaderTranspiler.CompiledStage> stages)` | Prüft ausschließlich Uniform- und Buffer-Bindings einer Liste übersetzter Stufen eines Programms. | `stages`: übersetzte Stufen desselben Ziels | Fehlermeldungen (leer = alle Bindings eindeutig und vollständig) | – |
| `static ShaderSpirvValidator.Report validatePrograms(List<ShaderTranspiler.ProgramSource> programs, boolean useExternal)` | Validiert alle übergebenen Programme über OpenGL Core und Vulkan sowie optional extern mit `glslangValidator` und `spirv-val`. | `programs`: zu prüfende Shader-Programme<br>`useExternal`: `true`, um verfügbare externe Werkzeuge aufzurufen | vollständiger Prüfbericht | – |
| `static ShaderSpirvValidator.Report validatePrograms(List<ShaderTranspiler.ProgramSource> programs, ShaderSpirvValidator.ToolSet tools)` | Validiert alle übergebenen Programme mit einem explizit vorgegebenen `ToolSet` (oder `null` für rein statische Prüfung). | `programs`: zu prüfende Shader-Programme<br>`tools`: optionale externe Werkzeuge (kann `null` sein) | vollständiger Prüfbericht | – |
| `static List<String> runExternalTools(ShaderSpirvValidator.ToolSet tools, ShaderTranspiler.CompiledStage stage)` | Validiert eine einzelne übersetzte Stufe mit `glslangValidator` und (für Vulkan) `spirv-val`. | `tools`: externe Werkzeuge<br>`stage`: übersetzte Shader-Stufe | Fehlermeldungen (leer = bestanden) | – |
| `static void main(String[] args)` | CLI-Einstieg; beendet die JVM mit dem Rückgabe-Code von `run(String[], PrintStream, PrintStream)`. | `args`: Argumente (`[--require-tools]`) | – | – |
| `static int run(String[] args, PrintStream out, PrintStream err)` | Führt die Validierung aller Engine-Core-Shader programmatisch aus. | `args`: `[--require-tools]`<br>`out`: Standardausgabe<br>`err`: Fehlerausgabe | Exit-Code | – |

## `ShaderSpirvValidator.Report`

```text
static final record ShaderSpirvValidator.Report
```

Zusammenfassung eines Validierungslaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `programs` | `int` | Anzahl geprüfter Programme |
| `stagesValidated` | `int` | Anzahl geprüfter Backend-Stufen |
| `externalValidated` | `int` | Anzahl extern durch `glslangValidator`/`spirv-val` geprüfter Stufen |
| `toolsAvailable` | `boolean` | `true`, wenn beide externen Werkzeuge gefunden wurden |
| `errors` | `List<String>` | gefundene Fehler (leer = bestanden) |
| `warnings` | `List<String>` | Hinweise (z. B. fehlende optionale Werkzeuge) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(int programs, int stagesValidated, int externalValidated, boolean toolsAvailable, List<String> errors, List<String> warnings)` | Kopiert die Listen unveränderlich. | `programs`: Anzahl Programme<br>`stagesValidated`: Anzahl Backend-Stufen<br>`externalValidated`: Anzahl extern geprüfter Stufen<br>`toolsAvailable`: Werkzeuge verfügbar<br>`errors`: Fehlerliste<br>`warnings`: Hinweisliste | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean ok()` | Prüft, ob keine Fehler auftraten. | – | `true` bei 0 Fehlern | – |
| `String summary()` | Erzeugt eine einzeilige Abschlussmeldung. | – | Zusammenfassung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int programs()` | – | – | – | – |
| `int stagesValidated()` | – | – | – | – |
| `int externalValidated()` | – | – | – | – |
| `boolean toolsAvailable()` | – | – | – | – |
| `List<String> errors()` | – | – | – | – |
| `List<String> warnings()` | – | – | – | – |

## `ShaderSpirvValidator.ToolSet`

```text
static final record ShaderSpirvValidator.ToolSet
```

Erkannte externe Shader-Werkzeuge.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `glslangValidator` | `Path` | Pfad zu `glslangValidator` |
| `spirvVal` | `Path` | Pfad zu `spirv-val` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ToolSet(Path glslangValidator, Path spirvVal)` | Prüft Nicht-Null-Verträge. | `glslangValidator`: Pfad zu `glslangValidator`<br>`spirvVal`: Pfad zu `spirv-val` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<ShaderSpirvValidator.ToolSet> detect()` | Sucht `glslangValidator` und `spirv-val` im `PATH`. | – | `ToolSet`, sofern beide ausführbar gefunden wurden | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path glslangValidator()` | – | – | – | – |
| `Path spirvVal()` | – | – | – | – |

## `ShaderTuningEditor`

```text
final class ShaderTuningEditor<P> extends UiNode implements AutoCloseable
```

Shader-Editor mit Hot-Reload, Fehlerzeile und Slidern aus `@uniform`-Metadaten (`#1323`). Metadaten: `uniform float name; // @uniform min=0 max=1 default=0.5`. Scheitert die Übersetzung, bleibt die vorherige Pipeline aktiv und die gemeldete Zeile der Fragment-Stufe wird unterstrichen. Muss auf dem Thread laufen, auf dem die Fabrik kompilieren darf.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShaderTuningEditor(ShaderHotReloader.PipelineFactory<P> factory, String vertexSource)` | Erzeugt den Editor. | `factory`: Pipeline-Fabrik<br>`vertexSource`: feste Vertex-Stufe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ShaderTuningEditor.Uniform> uniforms(String glsl)` | Liest die Slider-Metadaten. | `glsl`: Quelltext | Uniforms in Quellreihenfolge | – |
| `boolean apply(String fragment)` | Übernimmt neuen Fragment-Quelltext und übersetzt ihn sofort. | `fragment`: Quelltext | `true`, wenn die neue Pipeline aktiv ist | – |
| `P current()` | Liefert die aktive Pipeline. | – | letzte gültige Pipeline oder `null` | – |
| `ErrorLineCodeArea codeArea()` | Liefert den Editor. | – | Code-Bereich | – |
| `String error()` | Liefert die letzte Compiler-Meldung. | – | Meldung oder leer | – |
| `Map<String, Slider> sliders()` | Liefert die Slider je Uniform. | – | Slider | – |
| `Map<String, Float> values()` | Liefert die Werte, die vor dem Zeichnen als Uniform zu setzen sind. | – | Werte | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |
| `void close()` | – | – | – | – |

## `ShaderTuningEditor.Uniform`

```text
static final record ShaderTuningEditor.Uniform
```

Metadaten eines Uniforms.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `min` | `float` | Minimum |
| `max` | `float` | Maximum |
| `value` | `float` | Vorgabe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Uniform(String name, float min, float max, float value)` | – | `name`<br>`min`<br>`max`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `float min()` | – | – | – | – |
| `float max()` | – | – | – | – |
| `float value()` | – | – | – | – |

## `SharedDebugSession`

```text
final class SharedDebugSession
```

Geteilte Debugging-Sitzung zweier Studio-Instanzen (`#1319`): Breakpoints, Pause-Zustand, Watch-Ergebnisse und `Step Over` als zeilenweises JSON über TCP. Der Host besitzt Laufzeit und Debugger. Befehle des Clients werden erst in `Host#poll()` auf dem Laufzeit-Thread ausgeführt. Ein Client muss zuerst das Sitzungs-Token senden. Gelauscht wird nur auf der übergebenen Adresse.

## `SharedDebugSession.Client`

```text
static final class SharedDebugSession.Client implements AutoCloseable
```

Client-Seite.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Client(InetAddress host, int port, String token, Consumer<SharedDebugSession.Message> listener)` | Verbindet sich mit einem Host. | `host`: Adresse<br>`port`: Port<br>`token`: Sitzungs-Token<br>`listener`: wird nach jeder Nachricht gerufen (Leser-Thread) | `IOException`: bei Verbindungsfehlern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SharedDebugSession.Message pause()` | Liefert den letzten Pause-Zustand. | – | Nachricht oder `null`, solange nicht angehalten wurde | – |
| `List<String> breakpoints()` | Liefert die gespiegelte Breakpoint-Liste. | – | Einträge `label:index` | – |
| `void stepOver()` | Fordert Step Over an. | – | – | – |
| `void addBreakpoint(String label, int index)` | Setzt einen Breakpoint auf dem Host. | `label`: Label<br>`index`: Anweisungsindex | – | – |
| `void close()` | – | – | – | `IOException` |

## `SharedDebugSession.Host`

```text
static final class SharedDebugSession.Host implements AutoCloseable
```

Host-Seite.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Host(ScriptDebugger debugger, ScriptRuntime runtime, InetAddress address, String token, List<String> watches)` | Öffnet die Sitzung. | `debugger`: Debugger, bereits mit `runtime` verbunden<br>`runtime`: Laufzeit<br>`address`: Bindeadresse<br>`token`: Sitzungs-Token<br>`watches`: Watch-Ausdrücke | `IOException`: wenn nicht gelauscht werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int port()` | Liefert den Port. | – | Port | – |
| `void poll()` | Führt eingegangene Client-Befehle auf dem aufrufenden Laufzeit-Thread aus. | – | – | – |
| `void publishBreakpoints()` | Sendet die aktuelle Breakpoint-Liste. | – | – | – |
| `void close()` | – | – | – | `IOException` |

## `SharedDebugSession.Message`

```text
static final record SharedDebugSession.Message
```

Nachricht des Protokolls.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `type` | `String` | `hello`, `breakpoints`, `paused`, `stepOver`, `addBreakpoint` oder `removeBreakpoint` |
| `token` | `String` | Sitzungs-Token (nur `hello`) |
| `label` | `String` | Label |
| `index` | `int` | Anweisungsindex |
| `location` | `String` | Quelldatei:Zeile der angehaltenen Anweisung |
| `watches` | `Map<String, String>` | Watch-Ausdruck zu Ergebnis |
| `breakpoints` | `List<String>` | Einträge `label:index` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Message(String type, String token, String label, int index, String location, Map<String, String> watches, List<String> breakpoints)` | – | `type`<br>`token`<br>`label`<br>`index`<br>`location`<br>`watches`<br>`breakpoints` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String type()` | – | – | – | – |
| `String token()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `int index()` | – | – | – | – |
| `String location()` | – | – | – | – |
| `Map<String, String> watches()` | – | – | – | – |
| `List<String> breakpoints()` | – | – | – | – |

## `ShikiVJavaTheme`

```text
final class ShikiVJavaTheme
```

Syntax-Highlighting für Web und Doku (`#5369`): Shiki-Sprache und -Theme, Prism-Definition sowie statisches Hervorheben der `vjava`-Blöcke in den HTML-Dokumentationsseiten (ohne JavaScript im Browser). Alle Ausgaben teilen sich dieselben Wortlisten: Kernschlüsselwörter aus `vjava.ungram` (überall), Anweisungswörter der Story-DSL (nur am Zeilenanfang oder nach `->`) und Klauselwörter.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String shikiLanguage()` | Shiki-Sprachregistrierung: die erzeugte TextMate-Grammatik, ergänzt um die Story-DSL. | – | JSON | `IOException`: wenn die Grammatikressource fehlt |
| `static String shikiTheme(boolean dark)` | Shiki-Theme in hellem oder dunklem Ton, passend zum Doku-Stylesheet. | `dark`: dunkle Variante | JSON | – |
| `static String prismDefinition()` | Prism-Sprachdefinition. | – | JavaScript | `IOException`: wenn die Grammatikressource fehlt |
| `static String highlight(String source)` | Hebt einen vJava-Quelltext hervor. | `source`: Quelltext | HTML mit `span class="tok-…"`; der Textinhalt entspricht dem Quelltext | `IOException`: wenn die Grammatikressource fehlt |
| `static String highlightPage(String html)` | Hebt alle `language-vjava`-Blöcke einer HTML-Seite hervor (mehrfach anwendbar). | `html`: Seite | Seite mit hervorgehobenen Blöcken | `IOException`: wenn die Grammatikressource fehlt |
| `static void main(String[] args)` | Schreibt die Definitionen nach `editors/highlighting` und hebt die Seiten unter `docs` hervor. | `args`: optional die Repository-Wurzel | – | `IOException`: bei Ein-/Ausgabefehlern |

## `ShowcaseBenchmarkSuite`

```text
final class ShowcaseBenchmarkSuite
```

Reproduzierbare Benchmark-Harness über alle Showcase-Szenen (`#3026`). Jede `ShowcaseScene` läuft nach einer Warmup-Phase über eine feste Anzahl Frames; gemessen werden Frame-Zeiten (min/avg/p95/p99/max), Draw-Calls der Mess-Frames, VRAM-Delta (Saldo von Szenen-Setup bis Messende) und GC-Pausen (über `GarbageCollectorMXBean`). Das Ergebnis wird als JSON-Report (Schema `SCHEMA_ID`) geschrieben und vor dem Schreiben gegen das Schema validiert. Ehrliche Einordnung: Draw-Calls und VRAM stammen aus einer `GpuProbe`. Die mitgelieferte Referenz `SimulatedGpuProbe` zählt die von den Szenen abgesetzten Batches und Texturallokationen headless (`"gpuMetricsSource": "headless-simulated"`); echte GPU-Zähler erfordern eine GL-/Vulkan-Implementierung der Probe. Frame-Zeiten messen die CPU-Arbeit der Szenen ohne Rendering. Pass-Dauern (`#3048`): Szenen mit mehreren Render-Passes melden deren Dauer je Frame über `GpuProbe#passNanos(String, long)`; der Report enthält sie getrennt je Pass unter `gpuPassMs` (Stichproben, min/avg/p95/p99/max in ms), z. B. `light_culling` und `shadow_map`. CLI: `--benchmark-suite [--frames N] [--warmup N] [--output pfad]`; Standardausgabe `build/reports/benchmark.json` relativ zum Arbeitsverzeichnis.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCHEMA_ID` | `String` | `"kagayaki.benchmark/v1"` | Schema-Kennung des Reports. |
| `CLI_FLAG` | `String` | `"--benchmark-suite"` | CLI-Schalter. |
| `DEFAULT_FRAMES` | `int` | `1200` | Standard-Frameanzahl. |
| `DEFAULT_WARMUP` | `int` | `120` | Standard-Warmup-Frames. |
| `DEFAULT_OUTPUT` | `String` | `"build/reports/benchmark.json"` | Standard-Ausgabepfad relativ zum Arbeitsverzeichnis. |
| `EXIT_USAGE` | `int` | `1` | Exit-Code bei ungültigen Argumenten. |
| `EXIT_INVALID_REPORT` | `int` | `3` | Exit-Code bei schemawidrigem Report. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShowcaseBenchmarkSuite(List<ShowcaseBenchmarkSuite.ShowcaseScene> scenes, ShowcaseBenchmarkSuite.GpuProbe gpu)` | Erzeugt eine Suite. | `scenes`: Szenen<br>`gpu`: GPU-Probe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ShowcaseBenchmarkSuite.ShowcaseScene> defaultScenes()` | Liefert die Standard-Showcase-Szenen: Visual-Novel-Dialog (FULL\_DEMO-Vorlage im `ScriptRuntime`), 2D-Sprite-Batching, CPU-Partikel und alle sieben Genre-Kernel-Module. | – | Szenen | – |
| `JsonObject run(int frames, int warmup)` | Führt alle Szenen aus und liefert den Report. | `frames`: Mess-Frames je Szene (`> 0`)<br>`warmup`: Warmup-Frames je Szene (`>= 0`) | Report-JSON | `IOException`: bei Szenen-Ressourcenfehlern |
| `static List<String> validateReport(JsonObject report)` | Validiert einen Report gegen das Schema `SCHEMA_ID`. | `report`: Report-JSON | Liste der Schemaverstöße (leer = gültig) | – |
| `static boolean isRequested(String[] args)` | Prüft, ob die Argumente die Benchmark-Suite anfordern. | `args`: CLI-Argumente | `true`, wenn `CLI_FLAG` enthalten ist | – |
| `static int runCli(String[] args, Path workingDir, PrintStream out)` | CLI-Einstieg ohne `System#exit(int)`. | `args`: `--benchmark-suite [--frames N] [--warmup N] [--output pfad]`<br>`workingDir`: Basis für relative Ausgabepfade<br>`out`: Ausgabestrom | Exit-Code (`0`, `EXIT_USAGE` oder `EXIT_INVALID_REPORT`) | – |

## `ShowcaseBenchmarkSuite.FrameStats`

```text
static final record ShowcaseBenchmarkSuite.FrameStats
```

Frame-Zeit-Statistik in Millisekunden.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `min` | `double` | Minimum |
| `avg` | `double` | Mittelwert |
| `p95` | `double` | 95. Perzentil |
| `p99` | `double` | 99. Perzentil |
| `max` | `double` | Maximum |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameStats(double min, double avg, double p95, double p99, double max)` | – | `min`<br>`avg`<br>`p95`<br>`p99`<br>`max` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ShowcaseBenchmarkSuite.FrameStats of(long[] nanos)` | Berechnet die Statistik (Perzentile nach Nearest-Rank). | `nanos`: Frame-Zeiten in Nanosekunden (nicht leer) | Statistik | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double min()` | – | – | – | – |
| `double avg()` | – | – | – | – |
| `double p95()` | – | – | – | – |
| `double p99()` | – | – | – | – |
| `double max()` | – | – | – | – |

## `ShowcaseBenchmarkSuite.GpuProbe`

```text
static interface ShowcaseBenchmarkSuite.GpuProbe
```

SPI für GPU-Metriken. Implementierungen mit echtem Grafik-Backend lesen Treiberzähler; die Referenz `SimulatedGpuProbe` zählt headless.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String source()` | Kennzeichnung der Metrikquelle im Report. | – | z. B. `"headless-simulated"` | – |
| `void drawCalls(int count)` | Meldet abgesetzte Draw-Calls. | `count`: Anzahl | – | – |
| `void allocate(long bytes)` | Meldet eine VRAM-Allokation (negativ = Freigabe). | `bytes`: Bytes | – | – |
| `long totalDrawCalls()` | Liefert die Draw-Calls seit dem letzten `reset()`. | – | Draw-Calls | – |
| `long vramDelta()` | Liefert den VRAM-Saldo seit dem letzten `reset()`. | – | Bytes | – |
| `void reset()` | Setzt alle Zähler zurück. | – | – | – |
| `void passNanos(String pass, long nanos)` | Meldet die Dauer eines benannten Render-Passes im aktuellen Frame (`#3048`), z. B. `light_culling` oder `shadow_map`. Echte Backends melden GPU-Zeit aus `GL_TIME_ELAPSED`-Queries, die headless-Referenz die CPU-Zeit der Referenz-Passes. Standard: ignoriert. | `pass`: Pass-Name<br>`nanos`: Dauer in Nanosekunden (`>= 0`) | – | – |
| `Map<String, long[]> passSamples()` | Liefert die seit `resetPasses()` gemeldeten Pass-Dauern je Pass (eine Messung je Meldung). | – | Pass-Name auf Nanosekunden in Meldungsreihenfolge; Standard: leer | – |
| `void resetPasses()` | Verwirft die gemeldeten Pass-Dauern; die Suite ruft dies nach dem Warmup jeder Szene. | – | – | – |

## `ShowcaseBenchmarkSuite.ShowcaseScene`

```text
static interface ShowcaseBenchmarkSuite.ShowcaseScene
```

Eine Showcase-Szene der Suite.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | Stabile Szenen-ID. | – | ID | – |
| `void setUp(ShowcaseBenchmarkSuite.GpuProbe gpu)` | Bereitet die Szene vor (nicht gemessen). | `gpu`: GPU-Probe | – | `IOException`: bei Ressourcenfehlern |
| `void frame(int frame, ShowcaseBenchmarkSuite.GpuProbe gpu)` | Simuliert einen Frame. | `frame`: Frame-Index (Warmup und Messung fortlaufend)<br>`gpu`: GPU-Probe | – | – |
| `void tearDown(ShowcaseBenchmarkSuite.GpuProbe gpu)` | Gibt Ressourcen frei. | `gpu`: GPU-Probe | – | – |

## `ShowcaseBenchmarkSuite.SimulatedGpuProbe`

```text
static final class ShowcaseBenchmarkSuite.SimulatedGpuProbe implements ShowcaseBenchmarkSuite.GpuProbe
```

Referenz der `GpuProbe`: zählt gemeldete Batches, Allokationen und Pass-Dauern. Standardmäßig als `headless-simulated` gekennzeichnet; Backends mit echten Treiberzählern übergeben ihre Quelle selbst.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedGpuProbe()` | Erzeugt die Probe mit der Quelle `headless-simulated`. | – | – |
| `SimulatedGpuProbe(String source)` | Erzeugt die Probe mit eigener Quellenkennung (z. B. `opengl-timer-query`). | `source`: Kennung der Metrikquelle im Report | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String source()` | – | – | – | – |
| `void passNanos(String pass, long nanos)` | – | `pass`<br>`nanos` | – | – |
| `Map<String, long[]> passSamples()` | – | – | – | – |
| `void resetPasses()` | – | – | – | – |
| `void drawCalls(int count)` | – | `count` | – | – |
| `void allocate(long bytes)` | – | `bytes` | – | – |
| `long totalDrawCalls()` | – | – | – | – |
| `long vramDelta()` | – | – | – | – |
| `void reset()` | – | – | – | – |

## `SkeletonImporter`

```text
final class SkeletonImporter implements AssetImporter
```

Importiert Gelenkhierarchien, Bind-Posen, Skin-Gewichte und Animationen aus glTF 2.0 und FBX (binär) und erzeugt `SkeletonAsset` plus `ClipAsset`s (`#4827`). Ablauf: Format erkennen (`.glb`, `.gltf`-JSON, FBX-Binär) → formatneutrales `ImportedRig` (Bones topologisch sortiert: Skin-Gelenke plus alle Vorfahren) → Normalisierung auf die Engine-Konvention (rechtshändig, Y oben, Meter): Hochachse und Einheit der Quelle (glTF: Y/Meter; FBX: `GlobalSettings` `UpAxis`/`UnitScaleFactor`) werden als Konversion `C = s·R` in die Wurzel-Bones, alle Translationen und die inversen Bind-Matrizen (`IBM' = S(s) · IBM · C⁻¹`) eingerechnet; Mesh-Vertices sind mit `Result#axisConversion()` zu transformieren → Animationen werden mit fester Rate abgetastet (`ClipAsset`, Rotation glTF-konform per Slerp bzw. Hermite für `CUBICSPLINE`). Als `AssetImporter` schreibt er die Artefakte `{@value #SKELETON_ARTIFACT}`, `{@value #SKIN_ARTIFACT}` und je Animation `clips/NNN-name.kclp`. Einstellungen: `sampleRate` (Hz, Standard 30), `unitScale` (Meter je Quelleinheit, `0` = automatisch), `skin` (Skin-Index, Standard 0).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ID` | `String` | `"kagayaki.skeleton.gltf-fbx"` | Importer-ID. |
| `SKELETON_ARTIFACT` | `String` | `"skeleton.kskl"` | Artefakt des Skeletts. |
| `SKIN_ARTIFACT` | `String` | `"skin.kskw"` | Artefakt der Skin-Gewichte. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SkeletonImporter()` | Erstellt den Importer. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | – | – | – | – |
| `int version()` | – | – | – | – |
| `void importAsset(byte[] source, ImportSettings settings, ImportContext context)` | – | `source`<br>`settings`<br>`context` | – | – |
| `static SkeletonImporter.SourceFormat detect(byte[] source)` | Erkennt das Quellformat. | `source`: Quellbytes | Format | `IllegalArgumentException`: bei unbekanntem Format (z. B. FBX-ASCII) |
| `static SkeletonImporter.Result importRig(byte[] source, SkeletonImporter.Options options)` | Importiert ein Rig. | `source`: Quellbytes<br>`options`: Optionen | Skelett, Clips, Skin-Gewichte und Achsenkonversion | `IllegalArgumentException`: bei ungültigen oder nicht unterstützten Daten |

## `SkeletonImporter.Options`

```text
static final record SkeletonImporter.Options
```

Importoptionen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sampleRate` | `float` | Abtastrate der Clips in Hz |
| `unitScale` | `double` | Meter je Quelleinheit oder `0` für automatisch (glTF: 1, FBX: aus `UnitScaleFactor` in cm) |
| `skin` | `int` | Index des zu importierenden Skins (glTF) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Options(float sampleRate, double unitScale, int skin)` | Prüft die Optionen. | `sampleRate`: Abtastrate<br>`unitScale`: Einheitenfaktor<br>`skin`: Skin-Index | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SkeletonImporter.Options defaults()` | Standard: 30 Hz, automatische Einheit, Skin 0. | – | Optionen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float sampleRate()` | – | – | – | – |
| `double unitScale()` | – | – | – | – |
| `int skin()` | – | – | – | – |

## `SkeletonImporter.Result`

```text
static final record SkeletonImporter.Result
```

Importergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `format` | `SkeletonImporter.SourceFormat` | Quellformat |
| `skeleton` | `SkeletonAsset` | Skelett (Engine-Konvention) |
| `clips` | `List<ClipAsset>` | Animationen |
| `skin` | `SkeletonImporter.SkinWeights` | Skin-Gewichte |
| `axisConversion` | `float[]` | 4×4-Konversion Quelle → Engine (spaltenweise) für Mesh-Vertices |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(SkeletonImporter.SourceFormat format, SkeletonAsset skeleton, List<ClipAsset> clips, SkeletonImporter.SkinWeights skin, float[] axisConversion)` | Kopiert die Listen. | `format`: Format<br>`skeleton`: Skelett<br>`clips`: Clips<br>`skin`: Gewichte<br>`axisConversion`: Konversion | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] axisConversion()` | Liefert eine Kopie der Achsenkonversion. | – | 4×4-Matrix, spaltenweise | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SkeletonImporter.SourceFormat format()` | – | – | – | – |
| `SkeletonAsset skeleton()` | – | – | – | – |
| `List<ClipAsset> clips()` | – | – | – | – |
| `SkeletonImporter.SkinWeights skin()` | – | – | – | – |

## `SkeletonImporter.SkinWeights`

```text
static final record SkeletonImporter.SkinWeights
```

Skin-Gewichte: je Vertex vier Einflüsse (Bone-Index im Skelett, Gewicht, Summe 1).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vertexCount` | `int` | Vertices |
| `bones` | `int[]` | `4 · vertexCount` Bone-Indizes |
| `weights` | `float[]` | `4 · vertexCount` Gewichte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SkinWeights(int vertexCount, int[] bones, float[] weights)` | Prüft und kopiert die Daten. | `vertexCount`: Vertices<br>`bones`: Bone-Indizes<br>`weights`: Gewichte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int[] bones()` | Liefert eine Kopie der Bone-Indizes. | – | Bone-Indizes | – |
| `float[] weights()` | Liefert eine Kopie der Gewichte. | – | Gewichte | – |
| `byte[] toBytes()` | Serialisiert die Gewichte (Magic `KSKW`, Big Endian, Bone-Index als `u16`). | – | Bytes | – |
| `static SkeletonImporter.SkinWeights fromBytes(byte[] data)` | Liest serialisierte Gewichte. | `data`: Bytes | Gewichte | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int vertexCount()` | – | – | – | – |

## `SkeletonImporter.SourceFormat`

```text
static final enum SkeletonImporter.SourceFormat
```

Erkanntes Quellformat.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GLTF` | glTF 2.0 JSON mit eingebetteten Puffern. |
| `GLB` | glTF 2.0 Binärcontainer. |
| `FBX_BINARY` | FBX-Binärformat (7.x). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SkeletonImporter.SourceFormat[] values()` | – | – | – | – |
| `static SkeletonImporter.SourceFormat valueOf(String name)` | – | `name` | – | – |

## `SlsaProvenanceGenerator`

```text
final class SlsaProvenanceGenerator
```

Erzeugt In-Toto-Provenance im Format `https://slsa.dev/provenance/v1` als `build.slsa.json` und signiert sie auf Wunsch als DSSE-Umschlag mit Ed25519 (`#2847`). Das zugehörige JSON-Schema liegt unter `SCHEMA_RESOURCE`. Das Dokument allein belegt kein SLSA-Level 3: dafür muss ein isolierter Build-Dienst es erzeugen und mit einem Schlüssel signieren, den der Build-Schritt nicht lesen kann.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FILE_NAME` | `String` | `"build.slsa.json"` | Dateiname der Provenance. |
| `SCHEMA_RESOURCE` | `String` | `"/de/swfdtf/tools/slsa-provenance-v1.schema.json"` | Classpath-Ort des JSON-Schemas. |
| `PAYLOAD_TYPE` | `String` | `"application/vnd.in-toto+json"` | Payload-Typ des DSSE-Umschlags. |
| `BUILD_TYPE` | `String` | `"https://github.com/SWFD/KAGAYAKI/buildtypes/gradle/v1"` | `buildType` der KAGAYAKI-Builds. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path write(SlsaProvenanceGenerator.Build build, Path outputDir)` | Schreibt `build.slsa.json` mit den SHA-256-Digests aller Outputs. | `build`: Build-Angaben<br>`outputDir`: Zielverzeichnis | geschriebene Datei | `IOException`: wenn ein Artefakt nicht lesbar ist oder nicht geschrieben werden kann |
| `static Path sign(Path provenance, PrivateKey key, String keyId)` | Verpackt eine Provenance-Datei als signierten DSSE-Umschlag neben der Datei (`*.dsse.json`). | `provenance`: Provenance-Datei<br>`key`: privater Ed25519-Schlüssel<br>`keyId`: Kennung des Schlüssels | geschriebener Umschlag | `IOException`: bei Lese-, Schreib- oder Signaturfehlern |

## `SlsaProvenanceGenerator.Build`

```text
static final record SlsaProvenanceGenerator.Build
```

Angaben eines Builds.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `builderId` | `String` | URI des Builders |
| `sourceUri` | `String` | Repository-URI |
| `gitCommit` | `String` | Commit-Hash (40 Hex-Zeichen) |
| `externalParameters` | `Map<String, String>` | vom Aufrufer bestimmte Build-Parameter |
| `internalParameters` | `Map<String, String>` | vom Builder bestimmte Parameter |
| `outputs` | `List<Path>` | erzeugte Artefakte |
| `invocationId` | `String` | Lauf-Kennung |
| `startedOn` | `Instant` | Build-Beginn |
| `finishedOn` | `Instant` | Build-Ende |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Build(String builderId, String sourceUri, String gitCommit, Map<String, String> externalParameters, Map<String, String> internalParameters, List<Path> outputs, String invocationId, Instant startedOn, Instant finishedOn)` | Prüft die Pflichtangaben. | `builderId`<br>`sourceUri`<br>`gitCommit`<br>`externalParameters`<br>`internalParameters`<br>`outputs`<br>`invocationId`<br>`startedOn`<br>`finishedOn` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String builderId()` | – | – | – | – |
| `String sourceUri()` | – | – | – | – |
| `String gitCommit()` | – | – | – | – |
| `Map<String, String> externalParameters()` | – | – | – | – |
| `Map<String, String> internalParameters()` | – | – | – | – |
| `List<Path> outputs()` | – | – | – | – |
| `String invocationId()` | – | – | – | – |
| `Instant startedOn()` | – | – | – | – |
| `Instant finishedOn()` | – | – | – | – |

## `SmartCollections`

```text
final class SmartCollections
```

Gespeicherte Suchabfragen als virtuelle Ordner, die bei Index-Änderungen nachgeführt werden (`#1278`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SmartCollections()` | Leere Sammlung. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void define(SmartCollections.Query query)` | Legt eine Sammlung an oder ersetzt sie. | `query`: Abfrage | – | – |
| `void update(Collection<AssetCatalogIndex.AssetRecord> changed)` | Führt geänderte oder neue Assets nach. | `changed`: Datensätze aus dem Index | – | – |
| `void remove(String path)` | Entfernt gelöschte oder umbenannte Assets. | `path`: alter Pfad | – | – |
| `List<String> members(String name)` | Inhalt eines virtuellen Ordners. | `name`: Ordnername | sortierte Pfade | – |
| `void save(Path file)` | Speichert die Abfragen als JSON. | `file`: Ziel | – | `IOException`: bei Schreibfehlern |
| `void load(Path file)` | Lädt gespeicherte Abfragen. | `file`: Quelle | – | `IOException`: bei Lesefehlern |

## `SmartCollections.Query`

```text
static final record SmartCollections.Query
```

Abfrage; `null` bzw. `0`/`false` bedeutet keine Einschränkung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Ordnername |
| `mediaType` | `AssetMetadataInspector.MediaType` | Medienart |
| `tag` | `String` | verlangtes Tag |
| `untagged` | `boolean` | nur Assets ohne Tags |
| `minBytes` | `long` | Mindestgröße (exklusiv) |
| `pathPrefix` | `String` | Pfadanfang |
| `usedBy` | `String` | nur Assets, die dieser Verwender referenziert (z. B. `kapitel1.vjava`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Query(String name, AssetMetadataInspector.MediaType mediaType, String tag, boolean untagged, long minBytes, String pathPrefix, String usedBy)` | – | `name`<br>`mediaType`<br>`tag`<br>`untagged`<br>`minBytes`<br>`pathPrefix`<br>`usedBy` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `AssetMetadataInspector.MediaType mediaType()` | – | – | – | – |
| `String tag()` | – | – | – | – |
| `boolean untagged()` | – | – | – | – |
| `long minBytes()` | – | – | – | – |
| `String pathPrefix()` | – | – | – | – |
| `String usedBy()` | – | – | – | – |

## `SnippetPack`

```text
final class SnippetPack
```

Editor-unabhängige Snippet-Bibliothek für `.vjava` (`#5376`). Eine einzige Definition wird als VSCode-/Neovim-JSON im Format `*.code-snippets` (LuaSnip lädt dasselbe Format) und als IntelliJ- Live-Template-XML erzeugt. Die IntelliJ-Vorlagen verwenden den Kontext `VJAVA`; dieser Kontext muss das IntelliJ-Plugin (`plugin/`) noch registrieren. Die Erzeugung ist damit vorhanden, das Erscheinen im Editor ist es nicht.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<SnippetPack.Snippet> defaults()` | Liefert die mitgelieferten Snippets. | – | unveränderliche Liste | – |
| `static String toVsCodeJson(List<SnippetPack.Snippet> snippets)` | Erzeugt die Snippet-Datei im VSCode-Format. Neovim lädt dieselbe Datei über LuaSnip. | `snippets`: Snippets | JSON-Text mit einem Eintrag je Präfix | – |
| `static String toIntelliJXml(List<SnippetPack.Snippet> snippets)` | Erzeugt eine IntelliJ-Live-Template-Gruppe. Tab-Stopps werden zu Template-Variablen `V<n>`, `$0` wird zu `$END$`. | `snippets`: Snippets | XML-Text mit `templateSet` und Kontext `VJAVA` | – |

## `SnippetPack.Snippet`

```text
static final record SnippetPack.Snippet
```

Ein Snippet.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `prefix` | `String` | Auslöse-Präfix und Name des Snippets |
| `description` | `String` | Kurzbeschreibung für den Editor |
| `body` | `String` | Körper im VSCode-Format mit Tab-Stopps `$1`, `${2:Text}`, Endposition `$0` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snippet(String prefix, String description, String body)` | Prüft, dass alle Felder gesetzt sind. | `prefix`: Auslöse-Präfix<br>`description`: Kurzbeschreibung<br>`body`: Körper | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String prefix()` | – | – | – | – |
| `String description()` | – | – | – | – |
| `String body()` | – | – | – | – |

## `SplineRoadTool`

```text
final class SplineRoadTool
```

Straßen-Werkzeug des Level-Editors (`#3847`): macht aus einem `RoadSplineEditor`-Spline (Catmull-Rom oder Hermite) eine Straße. Es ebnet das Terrain unter der Trasse samt Böschung, malt Straße und Spurrillen in eine Splatmap und extrudiert ein UV-korrektes Straßen-Mesh. Trasse: Die Kurve wird in gleichen Bogenlängenschritten abgetastet. Die Straßenhöhe folgt dem Terrain entlang der Mittellinie, wird mit einem Dreieckskern geglättet, auf ein Maximalgefälle begrenzt und noch einmal geglättet; dadurch hat auch das Längsprofil keine Knicke. Quer zur Fahrtrichtung ist die Fahrbahn eben. Terrain: Texel bis zur halben Fahrbahnbreite plus Randstreifen erhalten exakt die Straßenhöhe. Dahinter steigt (Einschnitt) bzw. fällt (Damm) die Böschung mit der Neigung `batter` (Höhe je Meter), bis sie das ursprüngliche Terrain trifft und dort stetig in dieses übergeht; jenseits `halfWidth + shoulder + maxEmbankment` bleibt das Terrain unverändert. Erreicht die Böschung das Terrain nicht rechtzeitig, zählt der Bericht die ungeschlossenen Texel. Mesh: Pro Station eine Querreihe (`lateralSegments + 1` Eckpunkte). `u` läuft quer von 0 bis 1, `v` ist die kumulierte 3D-Länge der Mittellinie geteilt durch `tileLength`; die Textur hat damit entlang der Straße eine konstante Dichte (Texel je Meter), unabhängig von Kurven und Gefälle. Am Innen- bzw. Außenrand einer Kurve weicht die Dichte um `halfWidth / Kurvenradius` ab.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SplineRoadTool.Road carve(RoadSplineEditor editor, TerrainSculptor terrain, double originX, double originY, double originZ, SplineRoadTool.Config config, byte[] splat)` | Baut eine Straße: ebnet das Terrain, malt die Splatmap und erzeugt das Mesh. | `editor`: Spline<br>`terrain`: Höhenkarte (wird verändert; Normalmap und Collider werden mit aktualisiert)<br>`originX`: Weltposition des Texels `(0, 0)` in X<br>`originY`: vertikaler Versatz des Terrains<br>`originZ`: Weltposition des Texels `(0, 0)` in Z<br>`config`: Einstellungen<br>`splat`: RGBA8-Splatmap (`4 · width · height` Bytes, Schichten 0–3) oder `null` | Straße | `IllegalArgumentException`: wenn die Trasse das Terrain verlässt oder die Splatmap falsch dimensioniert ist |

## `SplineRoadTool.Config`

```text
static final record SplineRoadTool.Config
```

Straßen-Einstellungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `halfWidth` | `double` | halbe Fahrbahnbreite in Metern |
| `shoulder` | `double` | ebener Randstreifen neben der Fahrbahn in Metern (mindestens ein Texelabstand, damit die Fahrbahnkante bündig auf dem Terrain liegt) |
| `batter` | `double` | Böschungsneigung (Höhe je Meter seitlicher Entfernung, z. B. `0.667` = 1:1,5) |
| `maxEmbankment` | `double` | größte Breite der Böschung neben der Fahrbahn in Metern |
| `stationSpacing` | `double` | Abstand der Querreihen entlang der Kurve in Metern |
| `tileLength` | `double` | Länge einer Texturwiederholung in Metern |
| `maxGrade` | `double` | größtes Längsgefälle (Höhe je Meter, z. B. `0.1`) |
| `smoothing` | `double` | Radius des Glättungskerns für das Längsprofil in Metern |
| `lateralSegments` | `int` | Segmente quer über die Fahrbahn (mindestens 1) |
| `surfaceLift` | `double` | Höhe des Meshes über der Fahrbahn-Heightmap in Metern (gegen Z-Fighting) |
| `splatFade` | `double` | Breite des weichen Übergangs der Straßenschicht außerhalb der Fahrbahn in Metern |
| `roadLayer` | `int` | Splat-Schicht der Straße (`0..3`) |
| `rutLayer` | `int` | Splat-Schicht der Spurrillen (`0..3`) oder `-1` für keine |
| `rutOffset` | `double` | Abstand der Spurrillen von der Mittellinie in Metern |
| `rutWidth` | `double` | Breite einer Spurrille in Metern |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(double halfWidth, double shoulder, double batter, double maxEmbankment, double stationSpacing, double tileLength, double maxGrade, double smoothing, int lateralSegments, double surfaceLift, double splatFade, int roadLayer, int rutLayer, double rutOffset, double rutWidth)` | Prüft Maße und Schichten. | `halfWidth`<br>`shoulder`<br>`batter`<br>`maxEmbankment`<br>`stationSpacing`<br>`tileLength`<br>`maxGrade`<br>`smoothing`<br>`lateralSegments`<br>`surfaceLift`<br>`splatFade`<br>`roadLayer`<br>`rutLayer`<br>`rutOffset`<br>`rutWidth` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SplineRoadTool.Config countryRoad()` | Übliche Landstraße: 6 m breit mit 1,5 m Randstreifen, Böschung 1:1,5 bis 30 m, Stationen alle 2 m, Textur alle 6 m, Gefälle höchstens 12 %, Längsprofil auf 30 m geglättet. | – | Standard-Einstellungen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double halfWidth()` | – | – | – | – |
| `double shoulder()` | – | – | – | – |
| `double batter()` | – | – | – | – |
| `double maxEmbankment()` | – | – | – | – |
| `double stationSpacing()` | – | – | – | – |
| `double tileLength()` | – | – | – | – |
| `double maxGrade()` | – | – | – | – |
| `double smoothing()` | – | – | – | – |
| `int lateralSegments()` | – | – | – | – |
| `double surfaceLift()` | – | – | – | – |
| `double splatFade()` | – | – | – | – |
| `int roadLayer()` | – | – | – | – |
| `int rutLayer()` | – | – | – | – |
| `double rutOffset()` | – | – | – | – |
| `double rutWidth()` | – | – | – | – |

## `SplineRoadTool.Mesh`

```text
static final record SplineRoadTool.Mesh
```

Extrudiertes Straßen-Mesh: `rows × columns` Eckpunkte, zwei Dreiecke je Zelle (Normale nach oben).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `positions` | `float[]` | Eckpunkte `x, y, z` (Welt) |
| `normals` | `float[]` | Vertex-Normalen |
| `uvs` | `float[]` | Texturkoordinaten `u, v` |
| `indices` | `int[]` | Dreiecksindizes |
| `rows` | `int` | Querreihen |
| `columns` | `int` | Eckpunkte je Querreihe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Mesh(float[] positions, float[] normals, float[] uvs, int[] indices, int rows, int columns)` | – | `positions`<br>`normals`<br>`uvs`<br>`indices`<br>`rows`<br>`columns` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] positions()` | – | – | – | – |
| `float[] normals()` | – | – | – | – |
| `float[] uvs()` | – | – | – | – |
| `int[] indices()` | – | – | – | – |
| `int rows()` | – | – | – | – |
| `int columns()` | – | – | – | – |

## `SplineRoadTool.Report`

```text
static final record SplineRoadTool.Report
```

Ergebnis des Terrain-Carvings.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `changedTexels` | `int` | Texel, deren Höhe sich geändert hat |
| `unclosedTexels` | `int` | Texel am äußeren Böschungsrand, die das Terrain nicht erreichen (sollte `0` sein) |
| `x0` | `int` | erste Spalte des bearbeiteten Rechtecks |
| `z0` | `int` | erste Zeile des bearbeiteten Rechtecks |
| `w` | `int` | Breite des Rechtecks in Texeln |
| `h` | `int` | Höhe des Rechtecks in Texeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(int changedTexels, int unclosedTexels, int x0, int z0, int w, int h)` | – | `changedTexels`<br>`unclosedTexels`<br>`x0`<br>`z0`<br>`w`<br>`h` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int changedTexels()` | – | – | – | – |
| `int unclosedTexels()` | – | – | – | – |
| `int x0()` | – | – | – | – |
| `int z0()` | – | – | – | – |
| `int w()` | – | – | – | – |
| `int h()` | – | – | – | – |

## `SplineRoadTool.Road`

```text
static final record SplineRoadTool.Road
```

Fertige Straße.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `length` | `double` | Länge der Mittellinie in Metern |
| `stationX` | `double[]` | Welt X je Station |
| `stationY` | `double[]` | Straßenhöhe (Welt Y, ohne `surfaceLift`) je Station |
| `stationZ` | `double[]` | Welt Z je Station |
| `mesh` | `SplineRoadTool.Mesh` | Mesh |
| `report` | `SplineRoadTool.Report` | Carving-Bericht |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Road(double length, double[] stationX, double[] stationY, double[] stationZ, SplineRoadTool.Mesh mesh, SplineRoadTool.Report report)` | – | `length`<br>`stationX`<br>`stationY`<br>`stationZ`<br>`mesh`<br>`report` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double length()` | – | – | – | – |
| `double[] stationX()` | – | – | – | – |
| `double[] stationY()` | – | – | – | – |
| `double[] stationZ()` | – | – | – | – |
| `SplineRoadTool.Mesh mesh()` | – | – | – | – |
| `SplineRoadTool.Report report()` | – | – | – | – |

## `SplitLanguagePreview`

```text
final class SplitLanguagePreview extends UiNode
```

Gekoppelte Quell- und Zielsprachen-Vorschau mit zwei Viewports (`#1329`). Zwei Sitzungen desselben Projekts laufen im Gleichschritt: jede Eingabe wird im selben Aufruf auf beide angewendet; gekoppelt wird über den Choice-Index, nie über übersetzten Text. Ein Dialog, der mehr als `maxChars` Zeichen hat, gilt als Überlauf der Dialogbox.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SplitLanguagePreview(ScriptSession source, ScriptSession target, int maxChars)` | Erzeugt die Vorschau und startet beide Sitzungen. | `source`: Sitzung in der Quellsprache<br>`target`: Sitzung in der Zielsprache (Sprache bereits gesetzt)<br>`maxChars`: Zeichen, die in die Dialogbox passen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void advance()` | Geht in beiden Viewports eine Zeile weiter. | – | – | – |
| `void choose(int index)` | Wählt in beiden Viewports dieselbe Choice. | `index`: Choice-Index | – | – |
| `boolean inSync()` | Meldet, ob beide Sitzungen an derselben Stelle stehen. | – | `true` bei gleichem Status, Label und Anweisungsindex | – |
| `String sourceText()` | Liefert den Text des Quell-Viewports. | – | Dialog oder Choice-Liste | – |
| `String targetText()` | Liefert den Text des Übersetzungs-Viewports. | – | Dialog oder Choice-Liste | – |
| `boolean targetOverflows()` | Meldet einen Textüberlauf in der Übersetzung. | – | `true`, wenn der Dialog nicht in die Box passt | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `SpritePivotAligner`

```text
final class SpritePivotAligner
```

Ermittelt Alpha-Bounding-Boxen und Standlinien aller Ausdrucks-Varianten eines Charakters und berechnet vertikale Versätze, die jede Variante auf eine gemeinsame Bodenlinie setzen (`#1384`). Die Standlinie ist die unterste Zeile, in der mindestens ein Pixel über dem Alpha-Schwellwert liegt. Als Bezugslinie dient die tiefste Standlinie aller Varianten, damit kein Sprite nach oben verschoben werden muss, das Zittern entfällt trotzdem.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SpritePivotAligner.Bounds alphaBounds(PngImageCodec.Image image, int alphaThreshold)` | Berechnet die Alpha-Bounding-Box. | `image`: Variante als RGBA-Bild<br>`alphaThreshold`: Alpha-Wert (0..255), ab dem ein Pixel als sichtbar gilt | Bounding-Box | `IllegalArgumentException`: wenn kein Pixel über dem Schwellwert liegt |
| `static int[] groundOffsets(List<PngImageCodec.Image> variants, int alphaThreshold)` | Berechnet je Variante den vertikalen Versatz, der ihre Standlinie auf die gemeinsame Bezugslinie setzt. | `variants`: alle Ausdrucks- und Posen-Varianten eines Charakters<br>`alphaThreshold`: Alpha-Schwellwert (0..255) | Versatz in Pixeln je Variante (positiv = nach unten verschieben) | – |

## `SpritePivotAligner.Bounds`

```text
static final record SpritePivotAligner.Bounds
```

Alpha-Bounding-Box einer Variante (Koordinaten inklusiv).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `left` | `int` | erste Spalte mit sichtbarem Pixel |
| `top` | `int` | erste Zeile mit sichtbarem Pixel |
| `right` | `int` | letzte Spalte mit sichtbarem Pixel |
| `bottom` | `int` | letzte Zeile mit sichtbarem Pixel (Standlinie) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Bounds(int left, int top, int right, int bottom)` | – | `left`<br>`top`<br>`right`<br>`bottom` | – |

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

## `StableDiffFormatting`

```text
final class StableDiffFormatting
```

Diff-freundlicher Formatiermodus für Listen in `.vjava`-Quelltext (`#5401`). Eine einzeilige Liste `name = [a, b, c]` wird in eine Zeile je Element aufgelöst, jede Elementzeile endet mit einem Komma. Ein neues Listenelement erzeugt dadurch genau eine zusätzliche Zeile im Diff, weil die übrigen Elemente unverändert bleiben. Kommentarzeilen (`#` bzw. `//`) und Inhalte in `@->{ … }<<`-Java-Blöcken bleiben unverändert. Klammern und Kommas in Zeichenketten zählen nicht. Die Ausgabe ist idempotent: Bereits mehrzeilige Listen mit nachgestelltem Komma bleiben unverändert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String format(String source)` | Löst einzeilige Listen am Zeilenende in Elementzeilen mit nachgestelltem Komma auf. | `source`: Quelltext | Quelltext mit aufgelösten Listen; Zeilenumbrüche werden als `\n` ausgegeben | – |

## `StandaloneBuilder`

```text
final class StandaloneBuilder
```

Exports a validated KAGAYAKI project into a self-contained standalone distribution directory containing `game.vpak`, launcher scripts (`run_game.sh` / `run_game.bat`) targeting `de.swfdtf.StandaloneMain --standalone .` (Window B only, without Studio tools), optional bundled standalone JAR, and `standalone-packaging.json` for `jpackage`/`jlink`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_ASSET_SIZE_BUDGET_BYTES` | `long` | `5242880` | Default per-asset uncompressed size budget in bytes (`5 MiB`) for `#0151`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Command line export used by the Gradle task `exportGame`. | `args`: `--project <dir> --out <dir> [--export vpak\|jar] [--runtime <jar>] [--obfuscate] [--encrypt-strings]` | – | `IOException`: if the export fails |
| `static StandaloneBuilder.BuildResult build(Path projectDir, Path outputDir, Path optionalStandaloneJar)` | Lints, packs, and generates standalone distribution artifacts for `projectDir` into `outputDir`. | `projectDir`: source KAGAYAKI project root directory<br>`outputDir`: target standalone distribution directory<br>`optionalStandaloneJar`: optional prebuilt `kagayaki-standalone.jar` to bundle (nullable) | immutable `BuildResult` describing generated artifacts | `IOException`: if reading project metadata or writing distribution files fails<br>`IllegalStateException`: if `VJavaLinter#lint(Path)` reports any errors |
| `static StandaloneBuilder.BuildResult build(Path projectDir, Path outputDir, Path optionalStandaloneJar, StandaloneBuilder.ExportProfile profile, long assetSizeBudgetBytes)` | Lints, packs, checks asset size budgets, writes SHA-256 checksums, and generates standalone distribution artifacts for `projectDir` using an explicit `ExportProfile`. | `projectDir`: source KAGAYAKI project root directory<br>`outputDir`: target standalone distribution directory<br>`optionalStandaloneJar`: optional prebuilt `kagayaki-standalone.jar` to bundle (nullable)<br>`profile`: target platform/build profile (defaults to `ExportProfile#RELEASE`)<br>`assetSizeBudgetBytes`: uncompressed per-asset warning threshold in bytes (`<= 0` disables check) | immutable `BuildResult` describing generated artifacts | `IOException`: if reading project metadata or writing distribution files fails<br>`IllegalStateException`: if `VJavaLinter#lint(Path)` reports any errors |
| `static StandaloneBuilder.BuildResult build(Path projectDir, Path outputDir, Path optionalStandaloneJar, StandaloneBuilder.ExportProfile profile, long assetSizeBudgetBytes, StandaloneBuilder.JarOptions jarOptions)` | Like `build(Path, Path, Path, ExportProfile, long)`, optionally writing `game.jar` with compiled script classes instead of `game.vpak`. | `projectDir`: source KAGAYAKI project root directory<br>`outputDir`: target standalone distribution directory<br>`optionalStandaloneJar`: optional prebuilt `kagayaki-standalone.jar` to bundle (nullable)<br>`profile`: target platform/build profile<br>`assetSizeBudgetBytes`: uncompressed per-asset warning threshold in bytes<br>`jarOptions`: `null` for the default `.vpak` export | immutable `BuildResult` describing generated artifacts | `IOException`: if writing distribution files fails |
| `static Map<String, byte[]> subsetLargeFonts(Path project)` | Kürzt große Schriften (`.ttf`, `.otf`, `.ttc`) unter `assets/` für einen Export auf die im Projekt und in der Engine-Oberfläche benutzten Glyphen (`#1997`). Nicht unterstützte Schriften fehlen im Ergebnis und bleiben damit ganz. | `project`: Projektwurzel | relativer Pfad (mit `/`) zu neuem Inhalt | `IOException`: bei Lesefehlern |
| `static List<StandaloneBuilder.AssetBudgetWarning> inspectAssetSizeBudget(Path projectDir, long maxFileBytes)` | Inspects `projectDir/assets` and returns warnings for files exceeding `maxFileBytes`. | `projectDir`: project root directory<br>`maxFileBytes`: maximum recommended asset size in bytes (`<= 0` returns empty list) | immutable list of `AssetBudgetWarning` records sorted by path | `IOException`: if directory traversal fails |

## `StandaloneBuilder.AssetBudgetWarning`

```text
static final record StandaloneBuilder.AssetBudgetWarning
```

Warning entry emitted when an uncompressed asset exceeds the configured export budget (`#0151`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `assetPath` | `String` | project-relative asset path |
| `sizeBytes` | `long` | actual file size on disk |
| `budgetBytes` | `long` | configured threshold in bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetBudgetWarning(String assetPath, long sizeBytes, long budgetBytes)` | – | `assetPath`<br>`sizeBytes`<br>`budgetBytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String assetPath()` | – | – | – | – |
| `long sizeBytes()` | – | – | – | – |
| `long budgetBytes()` | – | – | – | – |

## `StandaloneBuilder.BuildResult`

```text
static final record StandaloneBuilder.BuildResult
```

Summary of a completed standalone export build.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `outputDir` | `Path` | normalized export output directory |
| `vpakFile` | `Path` | path to generated `game.vpak` (or `game.jar` for a JAR export) |
| `standaloneJar` | `Path` | path to bundled standalone JAR inside `outputDir`, or `null` if omitted |
| `launcherScript` | `Path` | path to generated POSIX launcher `run_game.sh` |
| `packagingDescriptor` | `Path` | path to generated `standalone-packaging.json` |
| `packagedEntries` | `int` | number of entries packed into `game.vpak` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BuildResult(Path outputDir, Path vpakFile, Path standaloneJar, Path launcherScript, Path packagingDescriptor, int packagedEntries)` | – | `outputDir`<br>`vpakFile`<br>`standaloneJar`<br>`launcherScript`<br>`packagingDescriptor`<br>`packagedEntries` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path outputDir()` | – | – | – | – |
| `Path vpakFile()` | – | – | – | – |
| `Path standaloneJar()` | – | – | – | – |
| `Path launcherScript()` | – | – | – | – |
| `Path packagingDescriptor()` | – | – | – | – |
| `int packagedEntries()` | – | – | – | – |

## `SaveLoader`

```text
final class SaveLoader
```

Gehärteter Spielstand-Lader (`#3263`) für `.ksav` und `KST2`; wirft bei jedem Defekt `SaveCorruptionException`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SaveSlotData loadKsav(byte[] rawBytes)` | Lädt einen GZIP-JSON-Spielstand. | `rawBytes`: Bytes | Spielstand | `SaveCorruptionException` |
| `static SaveSlotData loadKsav(byte[] rawBytes, ClassLoader optionalUserClassLoader)` | Lädt einen GZIP-JSON-Spielstand mit ClassLoader. | `rawBytes`: Bytes<br>`optionalUserClassLoader`: optional | Spielstand | `SaveCorruptionException` |
| `static SaveSlotData loadKsav(Path file)` | Lädt eine `.ksav`-Datei. | `file`: Pfad | Spielstand | `SaveCorruptionException` |
| `static SaveSlotData loadKsav(Path file, ClassLoader optionalUserClassLoader)` | Lädt eine `.ksav`-Datei mit ClassLoader. | `file`: Pfad<br>`optionalUserClassLoader`: optional | Spielstand | `SaveCorruptionException` |
| `static SaveSlotData loadSlot(SaveManager manager, String slotId, ClassLoader optionalUserClassLoader)` | Lädt einen Slot samt Backup-Fallback. | `manager`: SaveManager<br>`slotId`: Slot-ID<br>`optionalUserClassLoader`: optional | Spielstand | `SaveCorruptionException` |
| `static SaveSlotData parseKsavJson(String json, ClassLoader optionalUserClassLoader)` | Parst und validiert `.ksav`-JSON. | `json`: JSON<br>`optionalUserClassLoader`: optional | Spielstand | `SaveCorruptionException` |
| `static KStateV2Codec.Snapshot loadBinaryKStateV2(byte[] rawBytes)` | Dekodiert einen `KST2`-Container. | `rawBytes`: Bytes | Snapshot | `SaveCorruptionException` |

## `SavegameFuzzCorpus`

```text
final class SavegameFuzzCorpus
```

Deterministischer Savegame-Fuzzing-Corpus gegen korrupte Binär- und JSON-Stände (`#3263`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<SavegameFuzzCorpus.Case> buildCorpus(long seed)` | Erzeugt einen deterministischen Corpus. | `seed`: Startwert | Testfälle | – |
| `static SavegameFuzzCorpus.Report run(List<SavegameFuzzCorpus.Case> corpus)` | Führt den Corpus gegen `SaveLoader` aus. | `corpus`: Testfälle | Prüfbericht | – |
