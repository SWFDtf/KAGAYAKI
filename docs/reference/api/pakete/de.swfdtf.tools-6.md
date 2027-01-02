# `de.swfdtf.tools`: ProjectRefactorService bis ShowcaseBenchmarkSuite.GpuProbe

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `ProjectRefactorService`

```text
final class ProjectRefactorService
```

Project refactoring, scaffolding, backup, version-bumping, external asset import, and batch script formatting service for KAGAYAKI Studio (`#0131`, `#0132`, `#0148`, `#0149`, `#0155`, `#0166`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProjectRefactorService()` | Creates a new `ProjectRefactorService`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ProjectRefactorService.RenameResult renameLabel(Path projectRoot, String oldLabel, String newLabel)` | Renames a script label across `label`, `jump`, `call`, `menu`, `on_collide`, `on_overlap`, `on_interact`, `trigger_zone`, `after`, `spawn_cutscene`, screen actions, and `project.vjava.json` (`#0132`). | `projectRoot`: project root directory<br>`oldLabel`: existing label name<br>`newLabel`: replacement label name | `RenameResult` summary | `IOException`: if reading or writing project files fails |
| `ProjectRefactorService.RenameResult renameAssetTag(Path projectRoot, String oldTag, String newTag)` | Renames an image/sprite tag consistently across `image`, `show`, `hide`, `move`, `rotate`, `scale`, `wasd_init`, and `physics_init` statements (`#0132`). | `projectRoot`: project root directory<br>`oldTag`: existing sprite/image tag<br>`newTag`: replacement sprite/image tag | `RenameResult` summary | `IOException`: if reading or writing project files fails |
| `int duplicateProject(Path sourceDir, Path targetDir)` | Safely duplicates a project directory excluding `build/`, `.git/`, `.gradle/`, `out/`, and `dist/` (`#0131`). | `sourceDir`: existing source project directory<br>`targetDir`: destination backup directory | number of files copied | `IOException`: if copying fails |
| `Path archiveProjectZip(Path sourceDir, Path outputZip)` | Archives a project directory to a ZIP backup excluding `build/`, `.git/`, `.gradle/`, `out/`, and `dist/` (`#0131`). | `sourceDir`: existing source project directory<br>`outputZip`: destination ZIP archive path | normalized path to written ZIP archive | `IOException`: if archiving fails |
| `Path createNewScript(Path projectRoot, String relativeScriptPath, String initialLabel)` | Creates a new `.vjava` script file inside `projectRoot` with an initial starter label and return stub so `ProjectScanner#scan(Path)` indexes it immediately (`#0155`). | `projectRoot`: project root directory<br>`relativeScriptPath`: relative script path (e.g., `"scenes/chap2.vjava"`)<br>`initialLabel`: initial label identifier | normalized path to the newly created script file | `IOException`: if file already exists or writing fails |
| `String bumpProjectVersion(Path projectRoot, ProjectRefactorService.VersionBump bump)` | Increments the semantic version stored in `project.vjava.json` and saves it (`#0166`). | `projectRoot`: project root directory<br>`bump`: semantic version bump component | updated semantic version string | `IOException`: if loading or saving `project.vjava.json` fails |
| `Path importExternalAsset(Path projectRoot, Path externalFile)` | Imports an external PNG/JPG/WEBP/WAV/OGG file into the project's organized `assets/` subdirectory (`assets/images/` or `assets/audio/`) (`#0148`). | `projectRoot`: project root directory<br>`externalFile`: source media file | normalized path inside project `assets/` | `IOException`: if copying fails |
| `List<ProjectRefactorService.FormatFileResult> formatAllScripts(Path projectRoot, boolean dryRun)` | Batch-formats all `.vjava` scripts in `projectRoot` using `VJavaScriptFormatter` and verifies structural AST equivalence per file (`#0149`). | `projectRoot`: project root directory<br>`dryRun`: when `true`, returns diffs without overwriting files | immutable list of `FormatFileResult` entries | `IOException`: if reading or writing script files fails |

## `ProjectRefactorService.FormatFileResult`

```text
static final record ProjectRefactorService.FormatFileResult
```

Preview / result of batch formatting a single script file (`#0149`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | normalized script file path |
| `changed` | `boolean` | `true` when formatted text differs from original |
| `astPreserved` | `boolean` | `true` when parsed label/statement counts match pre-format AST |
| `formattedText` | `String` | formatted script content |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FormatFileResult(Path file, boolean changed, boolean astPreserved, String formattedText)` | – | `file`<br>`changed`<br>`astPreserved`<br>`formattedText` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `boolean changed()` | – | – | – | – |
| `boolean astPreserved()` | – | – | – | – |
| `String formattedText()` | – | – | – | – |

## `ProjectRefactorService.RenameResult`

```text
static final record ProjectRefactorService.RenameResult
```

Summary of a batch rename refactoring across project scripts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `filesModified` | `int` | number of `.vjava` files updated |
| `replacements` | `int` | total token occurrences rewritten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenameResult(int filesModified, int replacements)` | – | `filesModified`<br>`replacements` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int filesModified()` | – | – | – | – |
| `int replacements()` | – | – | – | – |

## `ProjectRefactorService.VersionBump`

```text
static final enum ProjectRefactorService.VersionBump
```

Semantic version bump component (`#0166`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PATCH` | Increments the patch component (`x.y.Z -> x.y.(Z+1)`). |
| `MINOR` | Increments the minor component and resets patch (`x.Y.z -> x.(Y+1).0`). |
| `MAJOR` | Increments the major component and resets minor/patch (`X.y.z -> (X+1).0.0`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ProjectRefactorService.VersionBump[] values()` | – | – | – | – |
| `static ProjectRefactorService.VersionBump valueOf(String name)` | – | `name` | – | – |

## `ProjectSearchService`

```text
final class ProjectSearchService
```

Deterministic full-text and regex search service across KAGAYAKI project files. Skips build, VCS, and runtime directories (`.git`, `build`, `.gradle`, `saves`, `out`, `dist`) as well as binary files, returning results sorted deterministically by project-relative path, 1-based line number, and 1-based column.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SKIPPED_DIRECTORIES` | `Set<String>` | – | Directory names excluded from recursive project searches. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProjectSearchService()` | Creates a new `ProjectSearchService`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<ProjectSearchService.SearchMatch> searchPlainText(Path projectRoot, String query, boolean caseSensitive)` | Searches all text files under `projectRoot` for plain-text occurrences of `query`. | `projectRoot`: root directory of the project (must not be `null`)<br>`query`: non-empty literal search string (must not be `null`)<br>`caseSensitive`: `true` for case-sensitive matching, `false` for case-insensitive matching | unmodifiable list of `SearchMatch` sorted by file, line number, and column | `IllegalArgumentException`: if `query` is empty or `projectRoot` is not a directory<br>`UncheckedIOException`: if filesystem traversal fails |
| `List<ProjectSearchService.SearchMatch> searchRegex(Path projectRoot, Pattern pattern)` | Searches all text files under `projectRoot` using the compiled regex `pattern`. | `projectRoot`: root directory of the project (must not be `null`)<br>`pattern`: compiled regular expression pattern (must not be `null` or empty) | unmodifiable list of `SearchMatch` sorted by file, line number, and column | `IllegalArgumentException`: if `pattern` has an empty expression or `projectRoot` is invalid<br>`UncheckedIOException`: if filesystem traversal fails |
| `ProjectSearchService.ReplaceResult replacePlainText(Path projectRoot, String query, String replacement, boolean caseSensitive, boolean dryRun)` | Replaces all plain-text occurrences of `query` with `replacement` across text files under `projectRoot` (`dryRun=true` returns previews without writing files). | `projectRoot`: project root directory<br>`query`: non-empty literal search string<br>`replacement`: replacement string<br>`caseSensitive`: whether matching is case-sensitive<br>`dryRun`: when `true`, leaves disk untouched | `ReplaceResult` detailing counts and per-file previews | – |
| `ProjectSearchService.ReplaceResult replaceRegex(Path projectRoot, Pattern pattern, String replacement, boolean dryRun)` | Replaces all regex matches of `pattern` with `replacement` across text files under `projectRoot`. | `projectRoot`: project root directory<br>`pattern`: compiled regex pattern<br>`replacement`: regex replacement string<br>`dryRun`: when `true`, leaves disk untouched | `ReplaceResult` detailing counts and per-file previews | – |

## `ProjectSearchService.FileReplacePreview`

```text
static final record ProjectSearchService.FileReplacePreview
```

Preview of replacements applied to a single file.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | normalized file path |
| `replacements` | `int` | number of matches replaced inside this file |
| `updatedPreview` | `String` | resulting file content preview |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FileReplacePreview(Path file, int replacements, String updatedPreview)` | – | `file`<br>`replacements`<br>`updatedPreview` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `int replacements()` | – | – | – | – |
| `String updatedPreview()` | – | – | – | – |

## `ProjectSearchService.ReplaceResult`

```text
static final record ProjectSearchService.ReplaceResult
```

Summary result of a project-wide search-and-replace or dry-run preview operation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `totalReplacements` | `int` | total occurrences replaced across all matched files |
| `modifiedFiles` | `int` | number of files modified |
| `previews` | `List<ProjectSearchService.FileReplacePreview>` | immutable per-file replacement previews |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReplaceResult(int totalReplacements, int modifiedFiles, List<ProjectSearchService.FileReplacePreview> previews)` | Normalizes preview list. | `totalReplacements`<br>`modifiedFiles`<br>`previews` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int totalReplacements()` | – | – | – | – |
| `int modifiedFiles()` | – | – | – | – |
| `List<ProjectSearchService.FileReplacePreview> previews()` | – | – | – | – |

## `ProjectSearchService.SearchMatch`

```text
static final record ProjectSearchService.SearchMatch
```

Single text search match within a project file.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | normalized absolute path to the matched file |
| `lineNumber` | `int` | 1-based line number within `file` |
| `column` | `int` | 1-based column offset where the match begins |
| `lineText` | `String` | full line content without line terminators |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SearchMatch(Path file, int lineNumber, int column, String lineText)` | Validates match coordinates and normalizes `lineText`. | `file`<br>`lineNumber`<br>`column`<br>`lineText` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `int lineNumber()` | – | – | – | – |
| `int column()` | – | – | – | – |
| `String lineText()` | – | – | – | – |

## `ProjectTemplateGenerator`

```text
final class ProjectTemplateGenerator
```

Generates complete, lint-clean KAGAYAKI starter projects with `project.vjava.json`, `.vjava` scripts (including embedded Java classes, `layeredimage` with lip-sync mouth groups, branching choices, UI screen, and English translation), plus procedural PNG and WAV assets generated without `java.awt.*` or `javax.imageio.*`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path generate(Path targetDir)` | Generates a starter KAGAYAKI project in `targetDir` using a default title, `"2D"` render mode, and `TemplateType#STARTER`. | `targetDir`: destination project root directory | normalized path to the generated project root directory | `IOException`: if writing project files or assets fails |
| `static Path generate(Path targetDir, String title, String renderMode)` | Generates a starter KAGAYAKI project in `targetDir` with the specified title and render mode, defaulting to `TemplateType#STARTER`. | `targetDir`: destination project root directory<br>`title`: project display title (falls back to default if null or blank)<br>`renderMode`: render backend mode (`"2D"` or `"3D"`) | normalized path to the generated project root directory | `IOException`: if writing project files or assets fails |
| `static Path generate(Path targetDir, String title, String renderMode, ProjectTemplateGenerator.TemplateType templateType)` | Generates a KAGAYAKI project in `targetDir` using the requested `TemplateType`. | `targetDir`: destination project root directory<br>`title`: project display title (falls back to default if null or blank)<br>`renderMode`: render backend mode (`"2D"` or `"3D"`)<br>`templateType`: scaffolding preset (`TemplateType#FULL_DEMO`, `TemplateType#STARTER`, or `TemplateType#MINIMAL`) | normalized path to the generated project root directory | `IOException`: if writing project files or assets fails |
| `static Path generate(Path targetDir, String title, String author, String renderMode, ProjectTemplateGenerator.TemplateType templateType)` | Generates a KAGAYAKI project in `targetDir` with custom author metadata using the requested `TemplateType`. | `targetDir`: destination project root directory<br>`title`: project display title (falls back to default if null or blank)<br>`author`: project author metadata (falls back to Studio default if null or blank)<br>`renderMode`: render backend mode (`"2D"` or `"3D"`)<br>`templateType`: scaffolding preset (`TemplateType#FULL_DEMO`, `TemplateType#STARTER`, or `TemplateType#MINIMAL`) | normalized path to the generated project root directory | `IOException`: if writing project files or assets fails |
| `static Path generate(Path targetDir, String title, String author, String renderMode, ProjectTemplateGenerator.TemplateType templateType, String starterLanguage)` | Generates a KAGAYAKI project in `targetDir` with custom author and starter language (`"deutsch"` or `"english"`) (`#0909`). | `targetDir`: destination project root directory<br>`title`: project display title (falls back to default if null or blank)<br>`author`: project author metadata (falls back to Studio default if null or blank)<br>`renderMode`: render backend mode (`"2D"` or `"3D"`)<br>`templateType`: scaffolding preset<br>`starterLanguage`: base script language (`"deutsch"` or `"english"`) | normalized path to the generated project root directory | `IOException`: if writing project files or assets fails |

## `ProjectTemplateGenerator.TemplateType`

```text
static final enum ProjectTemplateGenerator.TemplateType
```

Available project scaffolding templates offered in Studio and CLI generators.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FULL_DEMO` | Full playable demo template with Main Menu, Save/Load screens, branching story, and WASD arena. |
| `STARTER` | Classic compact visual-novel starter template (3 labels, layeredimage, HUD, EN translation). |
| `MINIMAL` | Lightweight minimal project skeleton with entry label and HUD badge. |
| `ACTION_ADVENTURE_2D` | Walkable 2D action-adventure template with platforms, NPCs, dialog zones, and key puzzle. |
| `HYBRID_3D_EXPLORATION` | Hybrid 3D exploration template with 3D hall/pillar meshes, WASD3D camera, fog, and 2D backdrop fallback. |
| `HYBRID_3D_MYSTERY` | Hybrid 3D mystery interrogation template combining 3D scene clues with ADV questioning (#0867). |
| `NVL_LITERARY` | Literary NVL narrative preset with full-screen prose, epigraphs, and glossary cards (#0868). |
| `TUTORIAL_5_MIN` | Five-minute interactive walkthrough covering say, menu, show, move, WASD, collide &amp; Java (#0869). |
| `SANDBOX_2D_LAB` | Open 2D WASD + physics playground laboratory for rapid DSL prototyping (#0900). |
| `TOP_DOWN_RPG` | Walkable top-down RPG: layered tilemap, village NPCs, quest log, inventory, dungeon portal (#3028). |
| `TURN_TACTICS` | Turn-based 12x12 tactics battle with 3 hero classes, terrain heights, AP, and enemy AI (#3030). |
| `DETECTIVE_BOARD` | Detective mystery with crime-scene hotspots, 10 clues, interrogations, and pinboard (#3032). |
| `ACTION_PLATFORMER_2D` | Side-scrolling 2D platformer with 3 enemy types, checkpoints, moving platforms, and boss (#3034). |
| `COOP_LOCAL_ONLINE` | Two-player co-op switch puzzle playable in local splitscreen or loopback online session (#3036). |
| `CARD_DECKBUILDER` | Card deckbuilder with 18 starter cards, 3 encounters, path map, card shop, and boss (#3038). |
| `FARMING_LIFE_SIM` | Farming life sim with 24 plots, 3 seed types, watering can, shipping box, and 2 NPC schedules (#3040). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ProjectTemplateGenerator.TemplateType[] values()` | – | – | – | – |
| `static ProjectTemplateGenerator.TemplateType valueOf(String name)` | – | `name` | – | – |

## `ProjectTemplateWizard`

```text
final class ProjectTemplateWizard
```

Neues-Projekt-Assistent mit Vorlagen für Kinetic-Novel und Hybrid-Spiel (`#5379`). Der Assistent erzeugt die Projekte über `OfficialTemplateCatalog`; der Editor-Dialog in IntelliJ und VSCode fehlt noch. Dating-Sim hat im `ProjectTemplateGenerator` keine Vorlage und steht deshalb in `UNAVAILABLE`. Kinetic-Novel wird auf die Starter-Visual-Novel abgebildet.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PRESETS` | `List<ProjectTemplateWizard.Preset>` | – | Vorlagen, die der Assistent anbietet. |
| `UNAVAILABLE` | `List<String>` | – | Vorlagen aus der Vorgabe ohne Generator-Unterstützung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path create(ProjectTemplateWizard.Preset preset, Path targetDir)` | Legt ein Projekt aus einer Vorlage an. | `preset`: gewählte Vorlage<br>`targetDir`: Zielverzeichnis | Projekt-Wurzel | `IOException`: wenn Dateien nicht geschrieben werden können |

## `ProjectTemplateWizard.Preset`

```text
static final record ProjectTemplateWizard.Preset
```

Auswählbare Vorlage im Assistenten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Anzeigename |
| `template` | `ProjectTemplateGenerator.TemplateType` | Generator-Vorlage |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Preset(String label, ProjectTemplateGenerator.TemplateType template)` | Prüft, dass Anzeigename und Vorlage gesetzt sind. | `label`: Anzeigename<br>`template`: Vorlage | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `ProjectTemplateGenerator.TemplateType template()` | – | – | – | – |

## `PseudoLocEngine`

```text
final class PseudoLocEngine
```

Multi-Profil-Pseudolokalisierung (`#2643`). Erzeugt aus einem Quelltext vier gezielte Test-Locales: • `de-PSEUDO`: reine ASCII-Buchstaben, Länge +35 % (Expansions-Simulation), • `acc-PSEUDO`: Diakritika auf jedem Buchstaben, Länge +20 % (Diakritika-Stress), • `ja-PSEUDO`: ASCII-Zeichen als CJK-Vollbreite (U+FF01–U+FF5E), Länge +30 %, • `ar-PSEUDO`: RTL-Simulation mit Bidi-Umschluss (RLE/PDF) und isoliertem Platzhalter (`LRI/PDI`), Länge +30 %. Platzhalter `{tags}` und `[vars]` bleiben zeichengenau und in unveränderter Reihenfolge erhalten. Die Längenerhöhung ist deterministisch: Für `v` sichtbare Codepunkte (ohne Platzhalter und Präfix) werden `ceil(v * (Prozent - 100) / 100)` Füllzeichen angehängt. Jeder Ausgabe ist ein eindeutiger Segment-Präfix `<Kürzel>:<Segment-ID>` vorangestellt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PseudoLocEngine()` | Erstellt eine `PseudoLocEngine`; die Klasse besitzt nur statische Methoden. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String transform(String sourceText, PseudoLocEngine.Profile profile, String segmentId)` | Erzeugt die pseudolokalisierte Fassung eines Quelltexts für ein Profil. | `sourceText`: Quelltext mit optionalen `{tags}` und `[vars]`<br>`profile`: Ziel-Profil<br>`segmentId`: eindeutige Segment-ID (nur `A-Z a-z 0-9 _ . -`, max. 64 Zeichen) | pseudolokalisierter Text mit Segment-Präfix | `NullPointerException`: wenn ein Argument `null` ist<br>`IllegalArgumentException`: wenn die Segment-ID ungültig ist |
| `static int visibleCodePointCount(String sourceText)` | Zählt die sichtbaren Codepunkte eines Quelltexts ohne `{tags}` und `[vars]`. | `sourceText`: Quelltext | Anzahl sichtbarer Codepunkte | `NullPointerException`: wenn `sourceText` `null` ist |
| `static int expectedPadCodePoints(int visibleCodePoints, PseudoLocEngine.Profile profile)` | Berechnet die Anzahl der Füllzeichen für eine Quelllänge und ein Profil (aufgerundet, ganzzahlig). | `visibleCodePoints`: sichtbare Codepunkte des Quelltexts<br>`profile`: Ziel-Profil | Anzahl anzuhängender Füllzeichen | `NullPointerException`: wenn `profile` `null` ist |

## `PseudoLocEngine.Profile`

```text
static final enum PseudoLocEngine.Profile
```

Pseudolokalisierungs-Profil mit Locale-Kennung, Präfix-Kürzel, Längenfaktor in Prozent und Füllzeichen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DE_EXPANSION` | Expansions-Simulation: `de-PSEUDO`, +35 %. |
| `ACCENTED` | Diakritika-Stress: `acc-PSEUDO`, +20 %. |
| `CJK_FULLWIDTH` | CJK-Vollbreite: `ja-PSEUDO`, +30 %. |
| `RTL_MIRROR` | RTL-Simulation: `ar-PSEUDO`, +30 %. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PseudoLocEngine.Profile[] values()` | – | – | – | – |
| `static PseudoLocEngine.Profile valueOf(String name)` | – | `name` | – | – |
| `String localeTag()` | Liefert die Locale-Kennung des Profils. | – | z. B. `de-PSEUDO` | – |
| `String prefixCode()` | Liefert das kurze Präfix-Kürzel des Profils. | – | z. B. `DE` | – |
| `int expansionPercent()` | Liefert den Längenfaktor in Prozent (135 entspricht +35 %). | – | Längenfaktor in Prozent | – |
| `char padChar()` | Liefert das Füllzeichen, mit dem die Längenerhöhung aufgefüllt wird. | – | Füllzeichen | – |

## `PseudoLocLayoutAuditor`

```text
final class PseudoLocLayoutAuditor
```

Headless-Clipping- und Overlap-Detektor für Pseudolokalisierung (`#2644`). Prüft einen bereits gelayouteten `UiNode`-Baum auf Text, der seinen Container überläuft (`CODE_TEXT_OVERFLOW`), und auf Geschwister-Textfelder, deren Begrenzungsrechtecke sich überlappen (`CODE_TEXT_OVERLAP`). Die Textmaße berechnet `StyledTextLayout` mit einem `FontManager`, also ohne GL-Kontext. Der Aufrufer legt die Texte in der Pseudo-Locale an (z. B. über `PseudoLocEngine`) und ruft vorher `root.layout(...)` auf. Ein Befund trägt den exakten Widget-Pfad: Segmente aus der `id` des Knotens, sonst aus Klassenname und Index unter dem Elternteil, getrennt durch `/`. `run(UiNode, PrintStream)` gibt den Bericht aus und liefert den CI-Exit-Code `1` bei mindestens einem Befund, sonst `0`. Nicht abgedeckt: das automatische Rendern aller registrierten Screens (braucht den GL-Kontext des Studios). Geprüft werden die Layout-Bounds eines übergebenen Baums.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CODE_TEXT_OVERFLOW` | `String` | `"TEXT_OVERFLOW"` | Diagnosecode: Text läuft über die Innenfläche seines Knotens hinaus. |
| `CODE_TEXT_OVERLAP` | `String` | `"TEXT_OVERLAP"` | Diagnosecode: zwei Textknoten derselben Eltern überlappen sich. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PseudoLocLayoutAuditor()` | Erstellt einen `PseudoLocLayoutAuditor`; die Klasse besitzt nur statische Methoden. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<PseudoLocLayoutAuditor.Finding> audit(UiNode root)` | Prüft den Baum und liefert alle Befunde in Traversierungsreihenfolge. | `root`: Wurzelknoten, dessen Layout bereits berechnet ist | Befunde; leer, wenn kein Text überläuft oder überlappt | `NullPointerException`: wenn `root` `null` ist |
| `static int run(UiNode root, PrintStream out)` | Gibt den Bericht aus und liefert den CI-Exit-Code. | `root`: Wurzelknoten mit berechnetem Layout<br>`out`: Ausgabe für den Bericht | `1` bei mindestens einem Befund, sonst `0` | `NullPointerException`: wenn ein Argument `null` ist |

## `PseudoLocLayoutAuditor.Finding`

```text
static final record PseudoLocLayoutAuditor.Finding
```

Ein Befund.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | exakter Widget-Pfad des betroffenen Knotens |
| `code` | `String` | Diagnosecode |
| `message` | `String` | Beschreibung mit Maßen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(String path, String code, String message)` | Prüft die Felder. | `path`: Widget-Pfad<br>`code`: Diagnosecode<br>`message`: Beschreibung | `NullPointerException`: wenn ein Feld `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `String code()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `PseudoLocScreenCheck`

```text
final class PseudoLocScreenCheck
```

CI-Prüfung `#2644`: baut alle eingebauten Screens eines Projekts ohne Fenster auf, ersetzt ihre Texte durch Pseudotext und meldet Überläufe und Überlappungen mit Widget-Pfad. Bekannte Befunde stehen in einer Basisliste (eine Zeile `CODE<TAB>Pfad`); Exit-Code 1 nur bei neuen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Kommandozeile. | `args`: Projektverzeichnis, optional Basisliste | – | `IOException`: wenn Projekt oder Basisliste nicht lesbar sind |

## `PunctuationQaCheck`

```text
final class PunctuationQaCheck
```

Satzzeichen- und Leerzeichenregeln je Sprache samt Normalisierung (`#2686`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<QaFinding> check(String text, String language)` | Prüft die Zeichensetzung. | `text`: Übersetzung<br>`language`: Sprachkürzel, `fr` und `en` haben eigene Regeln | Warnungen | – |
| `static String normalize(String text, String language)` | Gleicht die Zeichensetzung an. | `text`: Übersetzung<br>`language`: Sprachkürzel | Text, auf den `check` nicht mehr anschlägt | – |

## `QaFinding`

```text
final record QaFinding
```

Befund einer Übersetzungsprüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `String` | Diagnosecode |
| `severity` | `VJavaLinter.Severity` | Schwere |
| `message` | `String` | Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QaFinding(String code, VJavaLinter.Severity severity, String message)` | – | `code`<br>`severity`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String code()` | – | – | – | – |
| `VJavaLinter.Severity severity()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `QualityAssuranceAndReleaseServices`

```text
final class QualityAssuranceAndReleaseServices
```

Chapter 12 quality assurance, roadmap statistics, repository link validation, compatibility notice formatting, live sprite inspection, studio collision warper, screenshot export formatters, changelog validation, and consolidated multi-template playtest runner (`#0982`, `#0986`, `#0989`, `#1005`, `#1006`, `#1010`, `#1011`, `#1016`, `#1017`).

## `QualityAssuranceAndReleaseServices.ArenaScenarioCollisionWarper`

```text
static final class QualityAssuranceAndReleaseServices.ArenaScenarioCollisionWarper
```

Studio-only instant scenario warper moving the player sprite directly to a target object to test `on_collide` outcomes rapidly (`#1006`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ArenaScenarioCollisionWarper()` | Creates an `ArenaScenarioCollisionWarper`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean warpPlayerToTarget(SceneController controller, String playerTag, String targetTag, boolean studioMode)` | Warps `playerTag` onto `targetTag`'s coordinates when running inside Studio mode (`#1006`). | `controller`: target stage controller<br>`playerTag`: player sprite tag<br>`targetTag`: goal/hazard sprite tag<br>`studioMode`: must be `true`; standalone runtime strictly blocks warping | `true` if both sprites exist in Studio mode and player was warped | – |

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

## `ReadabilityReport`

```text
final class ReadabilityReport
```

Flesch-Index je Kapitel (Label) samt den fünf schwersten Dialogzeilen (`#2792`), deutsch nach Amstad. Aufruf: `ReadabilityReport <projekt> de|en [<translate-sprache>]`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ReadabilityReport.Chapter> analyze(VJavaAst.ProjectAst project, boolean german, String language)` | Bewertet ein Projekt. | `project`: Projekt<br>`german`: deutsche Formel, sonst englische<br>`language`: Name des `translate`-Blocks oder leer für den Quelltext | Kapitel mit Text, in Skriptreihenfolge | – |
| `static void main(String[] args)` | Kommandozeile. | `args`: siehe Klassenbeschreibung | – | `IOException`: wenn das Projekt nicht lesbar ist |

## `ReadabilityReport.Chapter`

```text
static final record ReadabilityReport.Chapter
```

Ergebnis eines Kapitels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Labelname |
| `score` | `double` | Flesch-Index über alle Zeilen |
| `hardest` | `List<ReadabilityReport.Line>` | bis zu fünf Zeilen, die schwerste zuerst |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Chapter(String label, double score, List<ReadabilityReport.Line> hardest)` | – | `label`<br>`score`<br>`hardest` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `double score()` | – | – | – | – |
| `List<ReadabilityReport.Line> hardest()` | – | – | – | – |

## `ReadabilityReport.Line`

```text
static final record ReadabilityReport.Line
```

Eine bewertete Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Dialogtext ohne Tags |
| `score` | `double` | Flesch-Index, höher ist leichter |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Line(String text, double score)` | – | `text`<br>`score` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `double score()` | – | – | – | – |

## `RegisterQaCheck`

```text
final class RegisterQaCheck
```

`#2729`: meldet Anrede, die nicht zur Höflichkeitsstufe des Sprechers passt. Die Stufe steht in der Konfiguration als `register_<sprecher> = "formal"` oder `"informal"`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<QaFinding> check(VJavaAst.ProjectAst project, String language)` | Prüft die deutschen Übersetzungen eines Projekts. | `project`: Projekt<br>`language`: Name des `translate`-Blocks | Befunde `LQA_REGISTER_MISMATCH` | – |

## `RemoteLocSyncCli`

```text
final class RemoteLocSyncCli
```

Gleicht ein Projekt mit einer Weblate-Komponente ab (`#2680`): Quelltexte hochladen, wenn sie sich geändert haben, und nur geprüfte (`approved`) Übersetzungen nach `tl/<lang>/weblate.vjava` holen. Aufruf: `RemoteLocSyncCli push|pull <projekt> <komponenten-url> <sprachkürzel> [<sprache>] [--dry-run]`, die Komponenten-URL in der Form `https://server/api/translations/projekt/komponente`. Das Token steht in der Umgebungsvariable `WEBLATE_TOKEN` und wird nirgends gespeichert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RemoteLocSyncCli(String component, String token)` | Verbindet mit einer Komponente. | `component`: Komponenten-URL<br>`token`: API-Token | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> push(Path project, String sourceCode, boolean dryRun)` | Lädt die Quelltexte hoch, falls sie vom letzten Stand abweichen. | `project`: Projektordner<br>`sourceCode`: Sprachkürzel der Ausgangssprache auf dem Server<br>`dryRun`: nur den Unterschied melden | Unterschied als `+`/`-`-Zeilen, leer wenn nichts zu tun ist | `IOException`: bei Lese-, Netz- oder Serverfehlern<br>`InterruptedException`: bei Abbruch |
| `List<String> pull(Path project, String code, String language, boolean dryRun)` | Holt die geprüften Übersetzungen. | `project`: Projektordner<br>`code`: Sprachkürzel auf dem Server<br>`language`: Sprachordner im Projekt<br>`dryRun`: nur den Unterschied melden | Zeilen der Datei, die neu sind oder wegfallen | `IOException`: bei Lese-, Netz- oder Serverfehlern<br>`InterruptedException`: bei Abbruch |
| `static void main(String[] args)` | Kommandozeile. | `args`: siehe Klassenbeschreibung | – | `IOException`: bei Lese-, Netz- oder Serverfehlern<br>`InterruptedException`: bei Abbruch |

## `RenameLocKey`

```text
final class RenameLocKey
```

Benennt einen UI-String-Schlüssel projektweit um (`#2793`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, Integer> rename(Path project, String oldKey, String newKey)` | Ersetzt den Schlüssel in Skripten, Screens, Java-Tests, `tl/`- und Begleitdateien. Ein Treffer ist nur der ganze Schlüssel, nicht ein Teil von `menu.start_game_hint`. Schlägt ein Schreiben fehl, werden die schon geschriebenen Dateien zurückgesetzt. | `project`: Projektordner<br>`oldKey`: bisheriger Schlüssel<br>`newKey`: neuer Schlüssel, darf noch nicht vorkommen | geänderte Dateien, relativ zum Projekt, mit Zahl der Treffer | `IOException`: bei Lese- oder Schreibfehlern |
| `static void main(String[] args)` | `<projekt> <alt> <neu>`. | `args`: Argumente | – | `IOException`: bei Fehlern |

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

## `SheetSyncBridge`

```text
final class SheetSyncBridge
```

Gleicht ein als CSV exportiertes Google-Sheets- oder Airtable-Blatt mit `tl/<lang>/sheet.vjava` ab (`#2681`). Die Spalten werden über ihre Überschrift gefunden: `key`, `source_de`, je Sprache eine Spalte, dazu wahlweise `lqa_status` und `notes`. Aufruf: `SheetSyncBridge import|export <projekt> <blatt.csv> <spalte=sprache>...`, z. B. `en=english ja=japanese`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int importSheet(Path csv, Path project, Map<String, String> languages)` | Schreibt die Übersetzungen des Blatts ins Projekt; leere Zellen und gesperrte Zeilen bleiben unberührt. | `csv`: Blatt<br>`project`: Projektordner<br>`languages`: Spaltenüberschrift zu Sprachordner | Anzahl übernommener Zellen | `IOException`: bei Lese- oder Schreibfehlern oder fehlerhaftem Blatt |
| `static void exportSheet(Path project, Path csv, Map<String, String> languages)` | Schreibt den Stand des Projekts zurück ins Blatt; Notizen einer vorhandenen Datei bleiben erhalten. | `project`: Projektordner<br>`csv`: Blatt<br>`languages`: Spaltenüberschrift zu Sprachordner | – | `IOException`: bei Lese- oder Schreibfehlern |
| `static void main(String[] args)` | Kommandozeile. | `args`: siehe Klassenbeschreibung | – | `IOException`: bei Lese- oder Schreibfehlern |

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
