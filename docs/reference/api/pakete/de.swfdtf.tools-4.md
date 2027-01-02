# `de.swfdtf.tools`: GameVfsAndModServices.PluginHotReloader bis LightmapUvGenerator.Chart

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `GameVfsAndModServices.PluginHotReloader`

```text
static final class GameVfsAndModServices.PluginHotReloader implements AutoCloseable
```

Manages hot-reloadable plugin JARs over isolated `URLClassLoader` closing old loaders cleanly (`#0838`) plus multi-module \`.vjava\` dependency lookup (`#0847`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginHotReloader()` | Creates a `PluginHotReloader`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `URLClassLoader reload(List<Path> jarOrDirPaths)` | Replaces any existing isolated `URLClassLoader`, closing the previous loader cleanly, and opens a fresh loader for `jarOrDirPaths` (`#0838`). | `jarOrDirPaths`: plugin JAR/directory paths | newly opened `URLClassLoader` | `IOException`: if closing prior loader or building URLs fails |
| `boolean hasActiveLoader()` | Returns whether an active plugin classloader is loaded. | – | `true` if active | – |
| `int getReloadCount()` | Returns reload invocation count. | – | reload count | – |
| `void close()` | – | – | – | `IOException` |
| `static Optional<Path> resolveModuleScript(List<Path> moduleRoots, String moduleName)` | Resolves reusable `.vjava` module dependency paths by namespace (`#0847`). | `moduleRoots`: configured shared library directories<br>`moduleName`: requested library package name (e.g. `"inventory_pack"`) | resolved module script path if present | – |
| `static boolean isValidModsJson(String modsJson)` | Parses valid JSON syntax check cleanly on mod manifests (\`mods.json\`) (`#0772`). | `modsJson`: raw `mods.json` text | true if syntactically valid JSON | – |

## `GiBakeJob`

```text
final class GiBakeJob
```

Hintergrund-Job für GI-Lightmap-Bakes (`#4642`): backt eine Liste von Lightmap-Atlanten nacheinander mit dem `PathTracedLightmapBaker`, kann pausiert, abgebrochen und später fortgesetzt werden und schreibt jedes Ergebnis als KTX2 (`VK_FORMAT_R16G16B16A16_SFLOAT`) in ein Projektverzeichnis. Abbruch-Sicherheit: Jeder Atlas wird zuerst in `<name>.ktx2.part` geschrieben und erst nach vollständigem Schreiben atomar nach `<name>.ktx2` verschoben. Beim Abbruch (und beim Start nach einem Absturz) werden `.part`-Dateien gelöscht, sodass nie halbfertige Dateien liegen bleiben. Ein Manifest (`{@value #MANIFEST}`) hält je fertigem Atlas Fingerabdruck der Eingabe und SHA-256 der Datei; ein neuer Job mit derselben Eingabe überspringt geprüfte Atlanten und setzt am ersten unfertigen Atlas fort (der laufende Atlas wird komplett neu gebacken, die Samples sind deterministisch). Der Job läuft auf einem eigenen Daemon-Thread; Pause und Abbruch greifen zwischen zwei Sample-Blöcken.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MANIFEST` | `String` | `"gi-bake.manifest.json"` | Dateiname des Manifests im Ausgabeverzeichnis. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GiBakeJob(Path outputDir, List<GiBakeJob.AtlasSpec> atlases, int batchSamples, long seed)` | Erzeugt einen Job. | `outputDir`: Ausgabeverzeichnis (wird angelegt)<br>`atlases`: Atlanten in Backreihenfolge<br>`batchSamples`: Samples je Block zwischen zwei Pause-/Abbruch-Prüfungen<br>`seed`: Zufallsstartwert (Atlas `i` verwendet `seed + i`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addListener(Consumer<GiBakeJob> listener)` | Registriert einen Beobachter, der nach jedem Sample-Block und jedem Zustandswechsel auf dem Job-Thread aufgerufen wird. | `listener`: Beobachter | – | – |
| `void start()` | Startet den Job im Hintergrund. | – | – | `IllegalStateException`: wenn der Job bereits gestartet wurde |
| `void pause()` | Hält den Job vor dem nächsten Sample-Block an. | – | – | – |
| `void resume()` | Setzt einen pausierten Job fort. | – | – | – |
| `void cancel()` | Bricht den Job ab; halbfertige Dateien werden gelöscht, fertige Atlanten bleiben. | – | – | – |
| `GiBakeJob.State await(long timeoutMillis)` | Wartet auf das Ende des Jobs. | `timeoutMillis`: längste Wartezeit | Endzustand (oder aktueller Zustand bei Zeitüberschreitung) | `InterruptedException`: bei Unterbrechung |
| `GiBakeJob.State state()` | Liefert den Zustand. | – | Zustand | – |
| `Throwable failure()` | Liefert den Fehler eines gescheiterten Jobs. | – | Fehler oder `null` | – |
| `List<GiBakeJob.AtlasSpec> atlases()` | Liefert die Atlanten. | – | Beschreibungen | – |
| `GiBakeJob.AtlasState atlasState(int index)` | Liefert den Zustand eines Atlas. | `index`: Atlas | Zustand | – |
| `double atlasProgress(int index)` | Liefert den Fortschritt eines Atlas. | `index`: Atlas | Anteil `0..1` | – |
| `double overallProgress()` | Liefert den Gesamtfortschritt. | – | Mittel der Atlas-Fortschritte | – |
| `int bakedAtlasCount()` | Zählt die in diesem Lauf tatsächlich gebackenen Atlanten (ohne übernommene). | – | gebackene Atlanten | – |
| `Path outputFile(int index)` | Liefert den Pfad der fertigen KTX2-Datei eines Atlas. | `index`: Atlas | Pfad | – |

## `GiBakeJob.AtlasSpec`

```text
static final record GiBakeJob.AtlasSpec
```

Beschreibung eines Atlas.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Dateiname ohne Endung (`[A-Za-z0-9_-]+`) |
| `surfaces` | `List<PathTracedLightmapBaker.Surface>` | Szene des Atlas |
| `texelsPerSide` | `int` | Texel je Seite und gebackener Fläche |
| `samples` | `int` | Ziel-Samples je Texel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AtlasSpec(String name, List<PathTracedLightmapBaker.Surface> surfaces, int texelsPerSide, int samples)` | Prüft Name und Größen. | `name`<br>`surfaces`<br>`texelsPerSide`<br>`samples` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<PathTracedLightmapBaker.Surface> surfaces()` | – | – | – | – |
| `int texelsPerSide()` | – | – | – | – |
| `int samples()` | – | – | – | – |

## `GiBakeJob.AtlasState`

```text
static final enum GiBakeJob.AtlasState
```

Zustand eines einzelnen Atlas.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PENDING` | Wartet. |
| `BAKING` | Wird gebacken. |
| `DONE` | In diesem Lauf fertig gebacken. |
| `RESUMED` | Aus einem früheren Lauf übernommen (Manifest und SHA-256 geprüft). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GiBakeJob.AtlasState[] values()` | – | – | – | – |
| `static GiBakeJob.AtlasState valueOf(String name)` | – | `name` | – | – |

## `GiBakeJob.State`

```text
static final enum GiBakeJob.State
```

Zustand des Gesamtjobs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IDLE` | Noch nicht gestartet. |
| `RUNNING` | Läuft. |
| `PAUSED` | Pausiert zwischen zwei Sample-Blöcken. |
| `CANCELLED` | Abgebrochen; keine halbfertigen Dateien. |
| `COMPLETED` | Alle Atlanten fertig. |
| `FAILED` | Mit Fehler beendet. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GiBakeJob.State[] values()` | – | – | – | – |
| `static GiBakeJob.State valueOf(String name)` | – | `name` | – | – |

## `GiBakeJobPanel`

```text
final class GiBakeJobPanel extends UiNode
```

Studio-Panel „GI-Bake“ (`#4642`): Knöpfe Starten, Pausieren/Weiter und Abbrechen steuern einen `GiBakeJob` im Hintergrund, je Lightmap-Atlas zeigt ein Fortschrittsbalken (`Bar`) mit Statuszeile den Stand. „Starten“ erzeugt über die Fabrik einen neuen Job; nach einem Abbruch setzt er dank Manifest am ersten unfertigen Atlas fort. Das Panel liest den Job in `update(double)`; es ist noch nicht in das `StudioWindowController`- Layout eingehängt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GiBakeJobPanel(Supplier<GiBakeJob> jobFactory)` | Erzeugt das Panel. | `jobFactory`: erzeugt bei „Starten“ einen frischen Job (jeweils mit Ausgabeverzeichnis des Projekts) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GiBakeJob job()` | Liefert den laufenden oder zuletzt gestarteten Job. | – | Job oder `null` | – |
| `TextButton startButton()` | Knopf „Starten“. | – | Knopf | – |
| `TextButton pauseButton()` | Knopf „Pausieren“ bzw. „Weiter“. | – | Knopf | – |
| `TextButton cancelButton()` | Knopf „Abbrechen“. | – | Knopf | – |
| `List<Bar> atlasBars()` | Liefert die Fortschrittsbalken (einer je Atlas). | – | Balken | – |
| `List<String> atlasLabels()` | Liefert die Statuszeilen (eine je Atlas). | – | Texte | – |
| `String summaryText()` | Liefert die Zusammenfassung. | – | Text | – |
| `void update(double dt)` | – | `dt` | – | – |
| `void refresh()` | Liest Zustand und Fortschritt aus dem Job und aktualisiert Balken, Zeilen und Knöpfe. | – | – | – |

## `GlFramebufferReader`

```text
final class GlFramebufferReader implements FrameCaptureRecorder.AttachmentReader
```

Liest Attachments eines OpenGL-Framebuffer-Objekts für den `FrameCaptureRecorder` zurück (`#4645`) per `glReadPixels` in ihrem eigenen Format (kein Umweg über RGBA8). Das Ergebnis hat Zeile 0 oben (OpenGL liefert unten zuerst; die Zeilen werden umgedreht). Der aufrufende Thread braucht den GL-Kontext.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlFramebufferReader(int framebuffer, Map<String, Integer> colorIndex, String depthName)` | Erzeugt einen Leser. | `framebuffer`: FBO-Name<br>`colorIndex`: Attachmentname → Index des Farb-Attachments (`GL_COLOR_ATTACHMENT0 + index`)<br>`depthName`: Name des Tiefen-Attachments oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] read(FrameCapture.AttachmentDesc desc)` | – | `desc` | – | – |

## `GlossaryStemmer`

```text
final enum GlossaryStemmer
```

Sprachspezifische, lemmagestützte Stammformerkennung für den `GlossaryVerifier` (`#2640`). Statt Wörter blind auf einen Stamm zu kürzen (was „Messe“ und „Messer“ zusammenwirft), werden zu jeder bekannten Benennung die erlaubten Flexionsformen und die plausiblen, aber falschen Formen gebildet. Deutsch kennt Genus-Paradigmen (Genitiv, Dativ Plural, n-Deklination, Umlautplural), Englisch Plural und Genitiv.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GERMAN` | Deutsch. |
| `ENGLISH` | Englisch. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GlossaryStemmer[] values()` | – | – | – | – |
| `static GlossaryStemmer valueOf(String name)` | – | `name` | – | – |
| `static GlossaryStemmer forLanguage(String language)` | Wählt den Stemmer zu einem Sprachcode. | `language`: Sprachcode wie `de-DE` oder `en` | Stemmer | `IllegalArgumentException`: für andere Sprachen |
| `Set<String> validForms(String lemma, String plural, String gender)` | Liefert die korrekt gebeugten Formen eines Substantivs (kleingeschrieben). | `lemma`: Grundform<br>`plural`: Pluralform oder `null` (dann werden alle regelmäßigen Plurale akzeptiert)<br>`gender`: Genus oder `null` | erlaubte Formen | – |
| `boolean isInflectionOf(String token, String lemma, String plural)` | Prüft, ob ein Wort wie eine Flexionsform des Lemmas aussieht – ob korrekt oder nicht. | `token`: Wort (kleingeschrieben)<br>`lemma`: Grundform<br>`plural`: Pluralform oder `null` | `true`, wenn Stamm plus Flexionsendung vorliegt | – |
| `Boolean attributeForm(String token, String lemma)` | Prüft ein Attribut (Adjektiv) einer Mehrwortbenennung. | `token`: Wort (kleingeschrieben)<br>`lemma`: Adjektiv der Benennung | `TRUE` korrekt gebeugt, `FALSE` gleicher Stamm mit unzulässiger Endung, `null` anderes Wort | – |

## `GlossaryVerifier`

```text
final class GlossaryVerifier
```

LQA-Prüfung übersetzter Zeilen gegen ein `TbxGlossary` (`#2640`). Verbotenes Synonym: Eine als veraltet/verboten markierte Benennung kommt in irgendeiner Flexionsform vor. Falsch gebeugt: Ein Wort besteht aus dem Stamm einer erlaubten Benennung und einer Flexionsendung, gehört aber nicht zu deren Paradigma (z. B. „des Schwertens“, „die Baume“ bei Plural „Bäume“). Zusammensetzungen und fremde Wörter mit gleichem Anfang werden nicht gemeldet; im Deutschen zählen Substantive nur großgeschrieben. Nicht erkannt werden Fehler, die selbst eine gültige Form desselben Wortes sind (z. B. falscher Kasus bei korrekter Form).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlossaryVerifier(TbxGlossary glossary, String language)` | Bereitet die Prüfung für eine Zielsprache vor. | `glossary`: Glossar<br>`language`: Zielsprache, `de*` oder `en*` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<GlossaryVerifier.Finding> verify(String text)` | Prüft eine Zeile. | `text`: übersetzter Text | Befunde in Textreihenfolge | – |

## `GlossaryVerifier.Finding`

```text
static final record GlossaryVerifier.Finding
```

Ein Befund.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `GlossaryVerifier.Kind` | Art |
| `found` | `String` | gefundene Textstelle |
| `start` | `int` | Position im Text |
| `entryId` | `String` | Kennung des Begriffseintrags |
| `suggestion` | `String` | zu verwendende Benennung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(GlossaryVerifier.Kind kind, String found, int start, String entryId, String suggestion)` | – | `kind`<br>`found`<br>`start`<br>`entryId`<br>`suggestion` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GlossaryVerifier.Kind kind()` | – | – | – | – |
| `String found()` | – | – | – | – |
| `int start()` | – | – | – | – |
| `String entryId()` | – | – | – | – |
| `String suggestion()` | – | – | – | – |

## `GlossaryVerifier.Kind`

```text
static final enum GlossaryVerifier.Kind
```

Art eines Befunds.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FORBIDDEN_SYNONYM` | Verbotene Benennung. |
| `WRONG_INFLECTION` | Falsch gebeugte Fachbenennung. |
| `SPELLING_VARIANT` | Abweichende Umschrift eines Namens, z. B. `Kagajaki` (`#2741`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GlossaryVerifier.Kind[] values()` | – | – | – | – |
| `static GlossaryVerifier.Kind valueOf(String name)` | – | `name` | – | – |

## `GlShaderPipelineFactory`

```text
final class GlShaderPipelineFactory implements ShaderHotReloader.PipelineFactory<ShaderProgram>
```

Pipeline-Fabrik des `ShaderHotReloader` für OpenGL (`#4650`): kompiliert und linkt `ShaderProgram`s auf dem Hintergrund-Thread in einem eigenen, mit dem Render-Kontext geteilten GLFW-Kontext, damit der Render-Thread nicht blockiert. Das fertige Programm wird mit `glFinish()` sichtbar gemacht und vom Render-Thread bei `destroy` gelöscht. Das versteckte Fenster des geteilten Kontexts muss auf dem Haupt-Thread erzeugt werden (macOS); siehe `createSharedContext(long)`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlShaderPipelineFactory(long sharedWindow)` | Erzeugt die Fabrik. | `sharedWindow`: GLFW-Fenster, das mit dem Render-Kontext Objekte teilt (aus `createSharedContext`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long createSharedContext(long share)` | Erzeugt ein verstecktes Fenster, dessen Kontext die Objekte des Kontexts von `share` teilt. Muss auf dem Haupt-Thread aufgerufen werden. | `share`: Render-Fenster | Fensterhandle für `GlShaderPipelineFactory(long)` | – |
| `ShaderProgram create(ShaderHotReloader.Program program)` | – | `program` | – | `ShaderHotReloader.ShaderCompileException` |
| `void destroy(ShaderProgram pipeline)` | – | `pipeline` | – | – |

## `GltfAssetImporter`

```text
final class GltfAssetImporter implements AssetImporter
```

Importer `kagayaki.model.gltf` (`#5631`) für glTF-2.0-JSON-Dateien. Der Importer validiert Version und Struktur und legt die Zusammenfassung `{@value #ARTIFACT}` ab. Er liest ausschließlich die übergebenen Bytes (keine Dateizugriffe). GLB-Container werden abgelehnt. Jede Änderung am Ausgabeformat erhöht `VERSION`; dadurch werden nur glTF-Assets beim nächsten Import neu erzeugt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ID` | `String` | `"kagayaki.model.gltf"` | Stabile Importer-ID. |
| `ARTIFACT` | `String` | `"model.summary"` | Artefaktname der Zusammenfassung. |
| `VERSION` | `int` | `1` | Aktuelle Importer-Version. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GltfAssetImporter()` | Erzeugt den Importer. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | – | – | – | – |
| `int version()` | – | – | – | – |
| `void importAsset(byte[] source, ImportSettings settings, ImportContext context)` | – | `source`<br>`settings`<br>`context` | – | – |

## `GlyphCoverageHeatmap`

```text
final class GlyphCoverageHeatmap
```

Codepoint-Bedarf je Sprache und geschätzte Ersparnis durch Subsetting als CSV (`#2694`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String csv(OpenTypeFontFile font, long fontBytes, Map<String, SortedSet<Integer>> required)` | Zählt die Abdeckung je Sprache als CSV. | `font`: Schrift<br>`fontBytes`: Größe der Schriftdatei<br>`required`: Codepoints je Sprache, z. B. aus `FontCoverage#requiredByLanguage` | CSV `language,codepoints,missing,used_glyphs,estimated_saving_bytes`, letzte Zeile über alle | – |

## `GoapPlanInspector`

```text
final class GoapPlanInspector extends VBox
```

Suchbaum einer GOAP-Planung im Studio-Overlay (`#4460`): je Knoten eine Zeile mit g, h und f, der gewählte Minimalpfad hervorgehoben, verworfene Aktionen mit der fehlenden Vorbedingung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GoapPlanInspector(GoapTrace trace, IntFunction<String> factName)` | Baut die Anzeige aus einem Suchprotokoll. | `trace`: Protokoll einer Suche<br>`factName`: Name eines Faktbits | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<GoapPlanInspector.Row> rows()` | Zeilen in Anzeigereihenfolge (Tiefensuche). | – | Zeilen | – |

## `GoapPlanInspector.Row`

```text
static final record GoapPlanInspector.Row
```

Eine Zeile der Anzeige.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `depth` | `int` | Tiefe im Suchbaum |
| `text` | `String` | Beschriftung |
| `chosen` | `boolean` | Teil des gewählten Pfads |
| `rejected` | `boolean` | verworfene Aktion |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Row(int depth, String text, boolean chosen, boolean rejected)` | – | `depth`<br>`text`<br>`chosen`<br>`rejected` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int depth()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `boolean chosen()` | – | – | – | – |
| `boolean rejected()` | – | – | – | – |

## `GpuInfoInspector`

```text
final class GpuInfoInspector
```

Geräte-Inspektor für GPU-Informationen (`#5587`), der prüfbare Teil: Renderer, Treiberversion, Extensions und Limits aus den Rohwerten einer GL-Abfrage. Die Abfrage selbst und die Studio-Anzeige sind nicht enthalten; die Extension-Zeichenkette ist das Ergebnis von `glGetString(GL_EXTENSIONS)` bzw. der Einzelabfragen mit `glGetStringi`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GpuInfoInspector.GpuInfo parse(String renderer, String vendor, String version, String extensionsRaw, Map<String, Long> limits)` | Baut die Inspektor-Sicht aus den Rohwerten. Leerraum trennt Extensions; doppelte Namen werden entfernt. | `renderer`: Renderer-Name<br>`vendor`: Hersteller<br>`version`: Treiberversion<br>`extensionsRaw`: Extension-Zeichenkette, durch Leerraum getrennt; `null` gilt als leer<br>`limits`: benannte Limits | Inspektor-Sicht | – |
| `static String render(GpuInfoInspector.GpuInfo info)` | Textdarstellung für den Inspektor: Kopfzeilen, Limits und jede Extension in einer Zeile. | `info`: Inspektor-Sicht | mehrzeiliger Text | – |

## `GpuInfoInspector.GpuInfo`

```text
static final record GpuInfoInspector.GpuInfo
```

Gesammelte GPU-Informationen eines Geräts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `renderer` | `String` | Renderer-Name |
| `vendor` | `String` | Hersteller |
| `version` | `String` | Treiberversion als Zeichenkette |
| `extensions` | `List<String>` | sortierte, eindeutige Extension-Namen |
| `limits` | `Map<String, Long>` | benannte Limits mit ihrem Wert, sortiert nach Name |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GpuInfo(String renderer, String vendor, String version, List<String> extensions, Map<String, Long> limits)` | Kompakter Konstruktor: kopiert Listen und Map unveränderlich. | `renderer`<br>`vendor`<br>`version`<br>`extensions`<br>`limits` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String renderer()` | – | – | – | – |
| `String vendor()` | – | – | – | – |
| `String version()` | – | – | – | – |
| `List<String> extensions()` | – | – | – | – |
| `Map<String, Long> limits()` | – | – | – | – |

## `GrammarRailroadDocs`

```text
final class GrammarRailroadDocs
```

Erzeugt Railroad-Diagramme (SVG) aller Grammatikregeln für die Sprachreferenz (`#5367`): die Kernsprache aus `vjava.ungram` und die Story-DSL aus den `ebnf`-Blöcken von `docs/VJAVA_EBNF.md`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `OUTPUT` | `String` | `"docs/grammatik-diagramme.html"` | Zieldatei relativ zur Repository-Wurzel. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String generate(String ungram, String ebnfDoc)` | Baut die Referenzseite. | `ungram`: Inhalt von `vjava.ungram`<br>`ebnfDoc`: Inhalt von `docs/VJAVA_EBNF.md` | vollständiges HTML-Dokument | – |
| `static String generate(Path repoRoot)` | Erzeugt die Seite aus dem Repository-Stand. | `repoRoot`: Repository-Wurzel | HTML | `IOException`: bei Lesefehlern |
| `static void main(String[] args)` | Schreibt `{@value #OUTPUT}`. | `args`: optional die Repository-Wurzel | – | `IOException`: bei Ein-/Ausgabefehlern |

## `HiddenCharSanitizer`

```text
final class HiddenCharSanitizer
```

Findet unsichtbare Zeichen aus Word oder Google Docs (`#2738`) und bringt `.vjava`-Dateien auf NFC mit `LF` (`#2760`). Aufruf: `HiddenCharSanitizer <ordner> [--fix]`; Exit-Code 1, solange Befunde offen sind.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<QaFinding> scan(String text)` | Sucht versteckte Zeichen, NFD und CR. | `text`: Dateiinhalt | ein Befund je verstecktem Zeichen mit Zeile und Spalte, dazu NFD und `CR` | – |
| `static String strip(String text)` | Bereinigt einen Text. | `text`: Dateiinhalt | ohne unsichtbare Zeichen, Sonderleerzeichen als Leerzeichen, NFC und `LF` | – |
| `static List<String> run(Path root, boolean fix)` | Prüft alle `.vjava`-Dateien unter `root`. | `root`: Projektordner<br>`fix`: Dateien bereinigen | Befunde als `Datei: Meldung`, vor dem Bereinigen | `IOException`: bei Lese- oder Schreibfehlern |
| `static void main(String[] args)` | Kommandozeile. | `args`: Ordner und wahlweise `--fix` | – | `IOException`: bei Lese- oder Schreibfehlern |

## `HotFontWatcher`

```text
final class HotFontWatcher implements Runnable
```

Lädt im laufenden Studio geänderte Projektschriften neu (`#2795`). Geprüft werden die Änderungszeiten unter `fonts/` und `assets/fonts/`; ein `WatchService` meldet unter macOS erst nach Sekunden. `run()` gehört auf den Render-Thread, weil das Neuladen Texturen freigibt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HotFontWatcher(Path projectRoot, FontManager fonts)` | Merkt sich den jetzigen Stand; nur spätere Änderungen werden geladen. | `projectRoot`: Projektwurzel<br>`fonts`: Schriftverwaltung der Engine | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void run()` | – | – | – | – |

## `HotReloadChangeSet`

```text
final class HotReloadChangeSet
```

Änderungserkennung für das drahtlose Hot-Reload auf Mobilgeräten (`#5489`). Erzeugt aus einem Verzeichnis einen Snapshot (`relativer Pfad -> SHA-256`) und ermittelt daraus, welche Dateien hinzugekommen, geändert oder entfernt wurden. Nur die geänderten Dateien sollen anschließend an das Gerät gesendet werden. Der WebSocket-Transport und das Einspielen auf einem laufenden Mobil-Build sind hier nicht enthalten. Das Akzeptanzkriterium (Änderung auf dem Gerät in unter 2 s) braucht ein echtes Gerät im selben Netz.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, String> snapshot(Path root)` | Erstellt einen Snapshot aller regulären Dateien unterhalb der Wurzel. Versteckte Verzeichnisse werden übersprungen. | `root`: Projekt- oder Asset-Wurzel | sortierte Zuordnung relativer Pfad zu SHA-256 in Hex | `IOException`: wenn eine Datei nicht gelesen werden kann |
| `static List<HotReloadChangeSet.Change> diff(Map<String, String> before, Map<String, String> after)` | Vergleicht zwei Snapshots. | `before`: Snapshot vor der Änderung<br>`after`: Snapshot nach der Änderung | Änderungen, sortiert nach Pfad; leer, wenn nichts geändert wurde | – |

## `HotReloadChangeSet.Change`

```text
static final record HotReloadChangeSet.Change
```

Eine Dateiänderung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | relativer Pfad mit `/` als Trenner |
| `kind` | `HotReloadChangeSet.Kind` | Art der Änderung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Change(String path, HotReloadChangeSet.Kind kind)` | – | `path`<br>`kind` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `HotReloadChangeSet.Kind kind()` | – | – | – | – |

## `HotReloadChangeSet.Kind`

```text
static final enum HotReloadChangeSet.Kind
```

Art einer Änderung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ADDED` | Datei neu hinzugekommen. |
| `CHANGED` | Datei geändert. |
| `REMOVED` | Datei entfernt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HotReloadChangeSet.Kind[] values()` | – | – | – | – |
| `static HotReloadChangeSet.Kind valueOf(String name)` | – | `name` | – | – |

## `HotSwapCompatibilityCheck`

```text
final class HotSwapCompatibilityCheck
```

Prüft vor dem Anwenden eines Patches, ob nahtloser Hot-Swap möglich ist oder ein Soft-Reset nötig wird (`#1297`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HotSwapCompatibilityCheck()` | Erzeugt die Prüfung. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `HotSwapCompatibilityCheck.Report check(VJavaAst.ProjectAst oldProject, VJavaAst.ProjectAst newProject, Set<String> activeLabels)` | Vergleicht zwei Stände. | `oldProject`: laufender AST<br>`newProject`: neuer AST<br>`activeLabels`: Labels im Callstack einschließlich des aktuellen | Bericht | – |
| `HotSwapCompatibilityCheck.Report applyIfSafe(ScriptSession session, VJavaAst.ProjectAst running, VJavaAst.ProjectAst newProject)` | Wendet den Patch nur an, wenn er nahtlos möglich ist; sonst bleibt die Sitzung unverändert. | `session`: laufende Sitzung<br>`running`: AST, den die Sitzung ausführt<br>`newProject`: neuer AST | Bericht mit Hinweisen | – |

## `HotSwapCompatibilityCheck.Report`

```text
static final record HotSwapCompatibilityCheck.Report
```

Ergebnis der Prüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `warnings` | `List<String>` | Gründe für einen Soft-Reset; leer = nahtlos |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(List<String> warnings)` | – | `warnings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean seamless()` | Ob der Patch nahtlos angewendet werden kann. | – | `true` ohne Warnungen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> warnings()` | – | – | – | – |

## `HumanoidAvatarMapper`

```text
final class HumanoidAvatarMapper
```

Automatische Humanoid-Avatar-Zuordnung anhand von Bone-Namen und Hierarchie (`#4881`). Erkennt gängige Benennungsschemata (Mixamo `mixamorig:*`, Unity/VRM, Unreal, Blender `.L/.R`, generische Präfixe) sowie Pflicht-Bones und liefert ein validiertes Mapping auf `HumanoidBone`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HumanoidAvatarMapper()` | Erzeugt einen neuen Mapper. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `HumanoidAvatarMapper.AvatarMapping map(SkeletonAsset skeleton)` | Ordnet die Bones eines Skeletts automatisch den Standard-Humanoid-Bones zu. | `skeleton`: zu analysierendes Skelett | Mapping inklusive Liste fehlender Pflicht-Bones | – |

## `HumanoidAvatarMapper.AvatarMapping`

```text
static final record HumanoidAvatarMapper.AvatarMapping
```

Ergebnis einer automatischen Avatar-Zuordnung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mapping` | `Map<HumanoidAvatarMapper.HumanoidBone, Integer>` | zugeordnete Bone-Indizes im `SkeletonAsset` |
| `missingRequired` | `List<HumanoidAvatarMapper.HumanoidBone>` | Liste fehlender Pflicht-Bones (leer bei vollständigem Humanoid) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AvatarMapping(Map<HumanoidAvatarMapper.HumanoidBone, Integer> mapping, List<HumanoidAvatarMapper.HumanoidBone> missingRequired)` | – | `mapping`<br>`missingRequired` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isComplete()` | Prüft, ob alle Pflicht-Bones erfolgreich zugeordnet wurden. | – | `true`, wenn vollständig | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<HumanoidAvatarMapper.HumanoidBone, Integer> mapping()` | – | – | – | – |
| `List<HumanoidAvatarMapper.HumanoidBone> missingRequired()` | – | – | – | – |

## `HumanoidAvatarMapper.HumanoidBone`

```text
static final enum HumanoidAvatarMapper.HumanoidBone
```

Standardisierte Pflicht-Bones eines Humanoid-Avatars.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HIPS` | Hüfte / Becken (Wurzel). |
| `SPINE` | Wirbelsäule. |
| `HEAD` | Kopf. |
| `LEFT_UPPER_ARM` | Linker Oberarm. |
| `LEFT_LOWER_ARM` | Linker Unterarm. |
| `LEFT_HAND` | Linke Hand. |
| `RIGHT_UPPER_ARM` | Rechter Oberarm. |
| `RIGHT_LOWER_ARM` | Rechter Unterarm. |
| `RIGHT_HAND` | Rechte Hand. |
| `LEFT_UPPER_LEG` | Linker Oberschenkel. |
| `LEFT_LOWER_LEG` | Linker Unterschenkel. |
| `LEFT_FOOT` | Linker Fuß. |
| `RIGHT_UPPER_LEG` | Rechter Oberschenkel. |
| `RIGHT_LOWER_LEG` | Rechter Unterschenkel. |
| `RIGHT_FOOT` | Rechter Fuß. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HumanoidAvatarMapper.HumanoidBone[] values()` | – | – | – | – |
| `static HumanoidAvatarMapper.HumanoidBone valueOf(String name)` | – | `name` | – | – |

## `IcuMigrationCli`

```text
final class IcuMigrationCli
```

Codemod für alte Mehrzahl-Behelfe (`#2730`): `[n] Münze(n)` und `[n] Kind/Kinder` werden zu ICU-`plural`. Ohne `--write` nur Vorschläge; zu jedem gehören die erwarteten Ausgaben für 1 und 2.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String convert(String text, Path file, int line, List<IcuMigrationCli.Change> changes)` | Wandelt eine Zeile um und sammelt die Vorschläge. | `text`: Quellzeile<br>`file`: Datei für den Bericht<br>`line`: Zeilennummer<br>`changes`: nimmt die Vorschläge auf | umgewandelte Zeile | – |
| `static List<IcuMigrationCli.Change> migrate(Path root, boolean write)` | Durchsucht alle `.vjava`-Dateien. | `root`: Projektordner<br>`write`: Dateien ändern | Vorschläge | `IOException`: bei Lese- oder Schreibfehlern |
| `static void main(String[] args)` | Aufruf: `IcuMigrationCli <projekt> [--write]`. | `args`: Argumente | – | `IOException`: bei Lese- oder Schreibfehlern |

## `IcuMigrationCli.Change`

```text
static final record IcuMigrationCli.Change
```

Ein Vorschlag mit Testfall.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `Path` | Datei |
| `line` | `int` | Zeile ab 1 |
| `before` | `String` | alter Text |
| `after` | `String` | ICU-Ausdruck |
| `variable` | `String` | Zählvariable |
| `one` | `String` | erwartete Ausgabe für 1 |
| `other` | `String` | erwartete Ausgabe für 2 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Change(Path file, int line, String before, String after, String variable, String one, String other)` | – | `file`<br>`line`<br>`before`<br>`after`<br>`variable`<br>`one`<br>`other` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String before()` | – | – | – | – |
| `String after()` | – | – | – | – |
| `String variable()` | – | – | – | – |
| `String one()` | – | – | – | – |
| `String other()` | – | – | – | – |

## `IdeSetup`

```text
final class IdeSetup
```

Legt in einem bestehenden vJava-Projekt `build.gradle` und `settings.gradle` an, damit die IDE die eigenen `.java`-Dateien versteht (`setupIde`). Vorhandene Dateien bleiben unberuehrt, auch ihre `.kts`-Fassungen. `createProject` ruft das nie auf.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Programmstart; Exit-Code ungleich 0 bei Fehlern. | `args`: `[0]` Projektordner | – | – |

## `ImageRegressionHarness`

```text
final class ImageRegressionHarness
```

Headless Frame-Capture und SSIM-Bildregression gegen Golden-PNGs (`#3226`). Rendert definierte Referenzszenen offscreen über ein `RenderDevice` in ein Render-Target (Framebuffer), liest es wie `glReadPixels` als RGBA8 aus und vergleicht es per SSIM (Wang et al. 2004: Gauß-Fenster 11×11, σ = 1,5, `C1 = (0,01·255)²`, `C2 = (0,03·255)²`, Mittel über R, G, B und Alpha) mit einem Golden-PNG. Bei Unterschreitung der Schwelle (Standard `0.995`) schreibt der Harness das Ist-Bild und eine Diff-Heatmap (1 − SSIM je Pixel, schwarz → rot → gelb → weiß) in das Ausgabeverzeichnis und meldet einen Fehlschlag. Die mitgelieferten `RenderDevice`s rasterisieren headless und deterministisch; ein natives GPU-Backend wird über dieselbe Schnittstelle angebunden.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_SSIM_THRESHOLD` | `double` | `0.995` | Standard-Schwelle: darunter gilt ein Frame als Regression. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImageRegressionHarness(RenderDevice device, Path goldenDir, Path outputDir, boolean updateGoldens, double threshold)` | Erzeugt einen Harness. | `device`: Render-Gerät für die Offscreen-Captures<br>`goldenDir`: Verzeichnis der Golden-PNGs<br>`outputDir`: Verzeichnis für Ist-Bilder und Heatmaps bei Fehlschlägen<br>`updateGoldens`: `true`: fehlende oder abweichende Goldens werden (neu) geschrieben<br>`threshold`: SSIM-Schwelle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PngImageCodec.Image capture(ImageRegressionHarness.ReferenceScene scene)` | Rendert eine Szene offscreen und liest den Framebuffer aus. | `scene`: Szene | Bild (Zeile 0 = oben) | – |
| `ImageRegressionHarness.Comparison check(ImageRegressionHarness.ReferenceScene scene)` | Rendert eine Szene und vergleicht sie mit ihrem Golden-PNG. | `scene`: Szene | Vergleichsergebnis | `IOException`: wenn Golden fehlt (ohne Update-Modus) oder Dateien nicht lesbar/schreibbar sind |
| `ImageRegressionHarness.Comparison compare(String name, PngImageCodec.Image actual)` | Vergleicht ein Ist-Bild mit dem Golden-PNG eines Namens. | `name`: Szenenname<br>`actual`: Ist-Bild | Vergleichsergebnis | `IOException`: wenn Golden fehlt (ohne Update-Modus) oder Dateien nicht lesbar/schreibbar sind |
| `ImageRegressionHarness.Comparison verify(ImageRegressionHarness.ReferenceScene scene)` | Prüft eine Szene und wirft bei Regression. | `scene`: Szene | Vergleichsergebnis (bestanden) | `IOException`: bei Dateifehlern<br>`AssertionError`: wenn `SSIM < threshold` |
| `static double ssim(PngImageCodec.Image a, PngImageCodec.Image b)` | Mittlerer SSIM-Index zweier gleich großer Bilder. | `a`: Bild A<br>`b`: Bild B | SSIM in `[-1, 1]` | – |
| `static float[] ssimMap(PngImageCodec.Image a, PngImageCodec.Image b)` | SSIM-Karte (Mittel über die vier Kanäle) je Pixel. | `a`: Bild A<br>`b`: Bild B | `width · height` Werte, Zeile 0 = oben | – |
| `static PngImageCodec.Image heatmap(float[] ssimMap, int width, int height)` | Diff-Heatmap aus einer SSIM-Karte: `1 − SSIM` auf einer Schwarz-Rot-Gelb-Weiß-Rampe (volle Sättigung ab `1 − SSIM = 0,2`). | `ssimMap`: SSIM-Karte<br>`width`: Breite<br>`height`: Höhe | Heatmap-Bild | – |
| `static List<ImageRegressionHarness.ReferenceScene> referenceScenes()` | Die definierten Referenzszenen (deckende Dreiecke mit Farbverlauf, vormultiplizierte Alpha-Mischung, additive Mischung mit Viewport und Scissor). | – | Szenen | – |
| `static ImageRegressionHarness.ReferenceScene sceneOpaque(float shiftNdc)` | Deckende Referenzszene; `shiftNdc` verschiebt die Geometrie (für Regressionsproben). | `shiftNdc`: horizontale Verschiebung in NDC | Szene | – |

## `ImageRegressionHarness.Comparison`

```text
static final record ImageRegressionHarness.Comparison
```

Ergebnis eines Vergleichs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `scene` | `String` | Szenenname |
| `ssim` | `double` | mittlerer SSIM-Index (1 = identisch) |
| `threshold` | `double` | Schwelle |
| `passed` | `boolean` | ob `ssim >= threshold` |
| `heatmap` | `PngImageCodec.Image` | Diff-Heatmap |
| `actualFile` | `Path` | geschriebenes Ist-Bild bei Fehlschlag, sonst `null` |
| `heatmapFile` | `Path` | geschriebene Heatmap bei Fehlschlag, sonst `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Comparison(String scene, double ssim, double threshold, boolean passed, PngImageCodec.Image heatmap, Path actualFile, Path heatmapFile)` | – | `scene`<br>`ssim`<br>`threshold`<br>`passed`<br>`heatmap`<br>`actualFile`<br>`heatmapFile` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String scene()` | – | – | – | – |
| `double ssim()` | – | – | – | – |
| `double threshold()` | – | – | – | – |
| `boolean passed()` | – | – | – | – |
| `PngImageCodec.Image heatmap()` | – | – | – | – |
| `Path actualFile()` | – | – | – | – |
| `Path heatmapFile()` | – | – | – | – |

## `ImageRegressionHarness.ReferenceScene`

```text
static final record ImageRegressionHarness.ReferenceScene
```

Eine Referenzszene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name (Dateiname des Golden-PNGs ohne Endung) |
| `width` | `int` | Breite in Pixeln |
| `height` | `int` | Höhe in Pixeln |
| `commands` | `RenderCommandBuffer` | Befehlspuffer der Szene |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReferenceScene(String name, int width, int height, RenderCommandBuffer commands)` | Validiert die Szene. | `name`: Name<br>`width`: Breite<br>`height`: Höhe<br>`commands`: Befehle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `RenderCommandBuffer commands()` | – | – | – | – |

## `ImportProtocolModel`

```text
final class ImportProtocolModel
```

Datenmodell des Import-Protokolls (`#5641`): je Asset Importdauer, Artefaktgröße, Warnungen und Fehler. Die Ansicht ist zeilenweise: Jedes Asset ergibt eine Zeile `Severity#OK` ohne Befunde, sonst je Warnung bzw. Fehler eine eigene Zeile. `visibleRows()` wendet Schweregrad-Filter und Pfadfilter an; `activate(int)` liefert für eine Warnungs- oder Fehlerzeile die Anfrage, die betroffene Datei im Asset-Inspector zu öffnen. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImportProtocolModel()` | Erzeugt ein leeres Protokoll. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void record(ImportProtocolModel.Entry entry)` | Hängt einen Eintrag an. | `entry`: Eintrag | – | – |
| `int size()` | Anzahl der Einträge (Assets). | – | Anzahl | – |
| `void setFilter(ImportProtocolModel.Filter filter)` | Setzt den Schweregrad-Filter. | `filter`: Filter | – | – |
| `void setPathFilter(String text)` | Setzt den Pfadfilter (Teilstring ohne Groß-/Kleinschreibung); `null` oder leer hebt ihn auf. | `text`: Teilstring | – | – |
| `List<ImportProtocolModel.Row> visibleRows()` | Liefert die sichtbaren Zeilen in Eingabereihenfolge unter Anwendung der Filter. | – | unveränderliche Zeilenliste | – |
| `Optional<ImportProtocolModel.InspectorRequest> activate(int visibleRow)` | Aktiviert eine sichtbare Zeile (z. B. per Doppelklick). Nur Warnungs- und Fehlerzeilen liefern eine Anfrage. | `visibleRow`: Index in `visibleRows()` | Anfrage an den Asset-Inspector oder leer | `IndexOutOfBoundsException`: bei ungültigem Index |

## `ImportProtocolModel.Entry`

```text
static final record ImportProtocolModel.Entry
```

Protokolleintrag eines Assets.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | relativer Quellpfad |
| `importerId` | `String` | Importer-ID (leer, wenn keiner gefunden wurde) |
| `durationNanos` | `long` | Importdauer in Nanosekunden |
| `artifactBytes` | `long` | Summe der Artefaktgrößen in Bytes |
| `warnings` | `List<String>` | Warnungen |
| `errors` | `List<String>` | Fehler |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String path, String importerId, long durationNanos, long artifactBytes, List<String> warnings, List<String> errors)` | Prüft Pflichtfelder und kopiert Listen. | `path`<br>`importerId`<br>`durationNanos`<br>`artifactBytes`<br>`warnings`<br>`errors` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `String importerId()` | – | – | – | – |
| `long durationNanos()` | – | – | – | – |
| `long artifactBytes()` | – | – | – | – |
| `List<String> warnings()` | – | – | – | – |
| `List<String> errors()` | – | – | – | – |

## `ImportProtocolModel.Filter`

```text
static final enum ImportProtocolModel.Filter
```

Schweregrad-Filter der Ansicht.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ALL` | Alle Zeilen. |
| `WARNINGS` | Nur Warnungen. |
| `ERRORS` | Nur Fehler. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ImportProtocolModel.Filter[] values()` | – | – | – | – |
| `static ImportProtocolModel.Filter valueOf(String name)` | – | `name` | – | – |

## `ImportProtocolModel.InspectorRequest`

```text
static final record ImportProtocolModel.InspectorRequest
```

Anfrage an den Asset-Inspector, die betroffene Datei zu öffnen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | relativer Quellpfad |
| `severity` | `ImportProtocolModel.Severity` | Schweregrad des Befunds |
| `message` | `String` | Befundtext |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InspectorRequest(String path, ImportProtocolModel.Severity severity, String message)` | – | `path`<br>`severity`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `ImportProtocolModel.Severity severity()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `ImportProtocolModel.Row`

```text
static final record ImportProtocolModel.Row
```

Zeile der Ansicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | relativer Quellpfad |
| `severity` | `ImportProtocolModel.Severity` | Schweregrad |
| `message` | `String` | Befundtext (leer bei `Severity#OK`) |
| `durationNanos` | `long` | Importdauer des Assets in Nanosekunden |
| `artifactBytes` | `long` | Artefaktgröße des Assets in Bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Row(String path, ImportProtocolModel.Severity severity, String message, long durationNanos, long artifactBytes)` | – | `path`<br>`severity`<br>`message`<br>`durationNanos`<br>`artifactBytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `ImportProtocolModel.Severity severity()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `long durationNanos()` | – | – | – | – |
| `long artifactBytes()` | – | – | – | – |

## `ImportProtocolModel.Severity`

```text
static final enum ImportProtocolModel.Severity
```

Schweregrad einer Protokollzeile.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `OK` | Asset ohne Befunde. |
| `WARNING` | Warnung. |
| `ERROR` | Fehler. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ImportProtocolModel.Severity[] values()` | – | – | – | – |
| `static ImportProtocolModel.Severity valueOf(String name)` | – | `name` | – | – |

## `ImportProtocolPanel`

```text
final class ImportProtocolPanel extends UiNode
```

Studio-Panel „Import-Protokoll“ (`#5641`): zeigt je sichtbarer Zeile des `ImportProtocolModel` ein `TextWidget` mit Schweregrad, Pfad, Importdauer, Artefaktgröße und Befund. Ein Doppelklick (zwei linke Klicks auf dieselbe Zeile innerhalb von `DOUBLE_CLICK_MILLIS`) auf eine Warnungs- oder Fehlerzeile sendet eine `ImportProtocolModel.InspectorRequest` an den Asset-Inspector. Das Panel ist noch nicht in das `StudioWindowController`-Layout eingehängt; der Aufrufer muss die Inspector-Anbindung übergeben und `refresh()` nach neuen Importen aufrufen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DOUBLE_CLICK_MILLIS` | `long` | `400` | Maximaler Abstand zweier Klicks eines Doppelklicks in Millisekunden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImportProtocolPanel(ImportProtocolModel model, Consumer<ImportProtocolModel.InspectorRequest> inspector)` | Erzeugt das Panel und baut die Zeilen aus dem aktuellen Modellzustand auf. | `model`: Protokollmodell<br>`inspector`: Empfänger der Inspector-Anfragen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void refresh()` | Baut die Zeilen-Widgets nach dem aktuellen Stand des Modells neu auf. | – | – | – |
| `int rowCount()` | Liefert die Anzahl der aktuell angezeigten Zeilen. | – | Zeilenanzahl | – |
| `String rowText(int index)` | Liefert den Quelltext einer angezeigten Zeile. | `index`: Zeilenindex | Text der Zeile | `IndexOutOfBoundsException`: bei ungültigem Index |
| `Optional<ImportProtocolModel.InspectorRequest> activateRow(int index)` | Aktiviert eine Zeile: Warnungs- und Fehlerzeilen öffnen die betroffene Datei im Asset-Inspector. | `index`: Zeilenindex | die gesendete Anfrage oder leer | `IndexOutOfBoundsException`: bei ungültigem Index |

## `InfiniteScriptLoopDetector`

```text
final class InfiniteScriptLoopDetector
```

Statische Endlosschleifen-Prüfung des Label-Kontrollflusses (`#1360`). Ein Zyklus aus `jump`-Kanten ist verdächtig, wenn kein Label darauf einen Wartepunkt (`Say`, `menu`, `pause`) oder eine Abbruchbedingungs-Mutation trägt und keine Kante den Zyklus verlässt. Solche Zyklen werden als `INFINITE_SCRIPT_LOOP` gemeldet. Die Anbindung an den VJavaLinter liegt außerhalb dieser Klasse.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CODE` | `String` | `"INFINITE_SCRIPT_LOOP"` | Fehlerkennung für Endlosschleifen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<InfiniteScriptLoopDetector.Finding> analyze(List<InfiniteScriptLoopDetector.LabelBlock> blocks)` | Sucht ungebremste Zyklen über die stark zusammenhängenden Komponenten des Sprunggraphen. | `blocks`: Labels mit Sprungzielen | Befunde je Zyklus, leer wenn jeder Zyklus gebremst oder verlassbar ist | – |

## `InfiniteScriptLoopDetector.Finding`

```text
static final record InfiniteScriptLoopDetector.Finding
```

Ein gefundener Zyklus.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `labels` | `Set<String>` | Labels des Zyklus, sortiert |
| `code` | `String` | Fehlerkennung, immer `CODE` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(Set<String> labels, String code)` | – | `labels`<br>`code` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Set<String> labels()` | – | – | – | – |
| `String code()` | – | – | – | – |

## `InfiniteScriptLoopDetector.LabelBlock`

```text
static final record InfiniteScriptLoopDetector.LabelBlock
```

Ein Label mit seinen Sprungzielen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Labelname |
| `jumpTargets` | `List<String>` | Ziele der `jump`-Anweisungen |
| `hasYield` | `boolean` | `true`, wenn das Label `Say`, `menu` oder `pause` enthält oder eine Abbruchbedingung verändert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LabelBlock(String label, List<String> jumpTargets, boolean hasYield)` | Kopiert die Sprungziele. | `label`<br>`jumpTargets`<br>`hasYield` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `List<String> jumpTargets()` | – | – | – | – |
| `boolean hasYield()` | – | – | – | – |

## `IosProjectGenerator`

```text
final class IosProjectGenerator
```

Erzeugt aus dem Web-Build ein Xcode-Projekt, das das Spiel in einer `WKWebView` zeigt (Task `buildIos`). Name und Version stammen aus `project.vjava.json`; `kagayaki.toml` kann `orientation` (`landscape`, Standard, oder `portrait`), `audio_session` (`playback`, Standard, oder `ambient`; `#5475`) und `[ios] application_id` setzen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void main(String[] args)` | Befehlszeile: `<web-build> <vjava-projekt> <ausgabeordner>` oder `--plist <vorlage> <vjava-projekt> <Info.plist>` (nativer Bau, Task `buildIosNative`). | `args`: die Argumente | – | `IOException`: bei Dateifehlern oder ungültiger Konfiguration |
| `static void generate(Path web, Path project, Path out)` | Schreibt `KagayakiGame.xcodeproj`, Swift-Quelle, `Info.plist` und den Ordner `web`. | `web`: Ergebnisordner des Web-Builds (mit `index.html`)<br>`project`: vJava-Projektordner<br>`out`: Zielordner; der Unterordner `web` wird ersetzt | – | `IOException`: bei Dateifehlern oder ungültiger Konfiguration |

## `IrAnalysis`

```text
final record IrAnalysis<R>
```

Benannte, cachebare Analyse einer KIR-Funktion (`#5304`). Gleichheit ist die Objektidentität der Berechnung plus Name; Analysen werden deshalb als Konstanten angelegt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | eindeutiger Name |
| `compute` | `Function<KagayakiIr.Function, R>` | Berechnung aus der Funktion; das Ergebnis darf nicht verändert werden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IrAnalysis(String name, Function<KagayakiIr.Function, R> compute)` | Prüft die Komponenten. | `name`: Name<br>`compute`: Berechnung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `Function<KagayakiIr.Function, R> compute()` | – | – | – | – |

## `IrBinaryFormat`

```text
final class IrBinaryFormat
```

Binärformat für KIR-Module (`#5342`): Kopf `"KIRB"` plus Versionsbyte, danach Deflate-komprimierte Nutzdaten mit Stringtabelle, Varint-Zahlen, relativen Wertreferenzen und Zeilendeltas. Struktur, Operanden und Positionen liegen in getrennten Teilströmen, das komprimiert deutlich besser. Der Round-Trip ist verlustfrei: `decode(encode(m)).equals(m)`. Für inkrementelle Builds und Remote-Caches: eine fremde Version oder beschädigte Daten werfen `IrFormatException`, der Aufrufer baut dann neu.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VERSION` | `int` | `1` | Formatversion im Kopf. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encode(KagayakiIr.Module module)` | Kodiert ein Modul. | `module`: Modul | Binärdaten | `IllegalArgumentException`: wenn eine Instruktion ohne `call`/`builtin` einen Namen trägt |
| `static KagayakiIr.Module decode(byte[] data)` | Dekodiert ein Modul. | `data`: Binärdaten aus `encode` | Modul | `IrFormatException`: bei falschem Kopf, fremder Version oder beschädigten Daten |

## `IrBinaryFormat.IrFormatException`

```text
static final class IrBinaryFormat.IrFormatException extends RuntimeException
```

Ungültige oder inkompatible Binärdaten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IrFormatException(String message)` | Erzeugt die Ausnahme. | `message`: Beschreibung | – |

## `IrExplorerView`

```text
final class IrExplorerView extends VBox
```

Studio-Ansicht „KIR-Explorer“ (`#5305`): zeigt die KIR einer Funktion vor und nach dem gewählten Pass als zeilenweisen Diff. Entfernte Zeilen beginnen mit `-` und sind rot, neue beginnen mit `+` und sind grün; unveränderte Zeilen beginnen mit zwei Leerzeichen. Die Pipeline läuft einmal im Konstruktor; die Auswahl eines Passes zeigt nur dessen Zwischenstände.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IrExplorerView(IrPassManager manager, KagayakiIr.Module module)` | Führt die konfigurierte Pipeline aus und zeigt den ersten Pass der ersten Funktion. | `manager`: konfigurierter Passmanager<br>`module`: KIR-Modul | `IllegalArgumentException`: bei leerer Pipeline oder leerem Modul |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void selectPass(int index)` | Wählt einen Pass. | `index`: Position in der Pipeline | – | `IndexOutOfBoundsException`: bei ungültigem Index |
| `void selectFunction(int index)` | Wählt eine Funktion. | `index`: Position im Modul | – | `IndexOutOfBoundsException`: bei ungültigem Index |
| `List<IrExplorerView.DiffLine> lines()` | Liefert die angezeigten Diff-Zeilen. | – | Zeilen des gewählten Passes | – |
| `List<TextButton> passButtons()` | Liefert die Pass-Knöpfe in Pipeline-Reihenfolge. | – | Knöpfe | – |
| `List<UiNode> lineWidgets()` | Liefert die Zeilen-Widgets. | – | Widgets in Anzeigereihenfolge | – |
| `static List<IrExplorerView.DiffLine> diff(List<String> before, List<String> after)` | Zeilenweiser Diff über die längste gemeinsame Teilfolge; bei Gleichstand stehen Entfernungen zuerst. | `before`: alte Zeilen<br>`after`: neue Zeilen | Diff, dessen `SAME`+`REMOVED` die alten und `SAME`+`ADDED` die neuen Zeilen sind | – |
| `static List<String> printLines(String sourceFile, KagayakiIr.Function function)` | Liefert die KIR-Textzeilen einer einzelnen Funktion (ohne Modulkopf). | `sourceFile`: Quelldatei des Moduls<br>`function`: Funktion | Zeilen ab `fn` | – |
| `static KagayakiIr.Module load(Path file, String source, Path projectRoot, int cursorLine)` | Senkt das Skript im Editor nach KIR. Beginnt es mit `module`, ist es vJava-Kernsprache und der Editorinhalt wird gesenkt. Sonst ist es ein Visual-Novel-Skript: Einstieg ist das Label dieser Datei unter dem Cursor (davor: das erste); weil Label aus dem Projekt gelesen werden, muss die Datei gespeichert sein. | `file`: aktive Datei<br>`source`: aktueller Editorinhalt<br>`projectRoot`: Projektwurzel<br>`cursorLine`: 1-basierte Cursorzeile | KIR-Modul | `IOException`: bei Lesefehlern<br>`RuntimeException`: wenn das Skript nicht gesenkt werden kann |
| `static Screen overlay(String name, IrExplorerView view, Runnable close)` | Baut das modale Studio-Overlay um eine Ansicht. | `name`: Screen-Name<br>`view`: Explorer<br>`close`: Aktion für „Schließen“ | unsichtbarer Screen | – |

## `IrExplorerView.DiffLine`

```text
static final record IrExplorerView.DiffLine
```

Eine Zeile des Diffs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `IrExplorerView.Kind` | Art |
| `text` | `String` | KIR-Zeile ohne Präfix |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DiffLine(IrExplorerView.Kind kind, String text)` | – | `kind`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `IrExplorerView.Kind kind()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `IrExplorerView.Kind`

```text
static final enum IrExplorerView.Kind
```

Art einer Diff-Zeile.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SAME` | Unverändert. |
| `REMOVED` | Nur vor dem Pass vorhanden. |
| `ADDED` | Nur nach dem Pass vorhanden. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static IrExplorerView.Kind[] values()` | – | – | – | – |
| `static IrExplorerView.Kind valueOf(String name)` | – | `name` | – | – |

## `IrInterpreter`

```text
final class IrInterpreter
```

Referenzinterpreter für KIR (`#5251`) zum Testen von Optimierungen und für die Konstanten-Auswertung in Werkzeugen. Semantik: `int` ist eine 64-Bit-Ganzzahl mit Überlauf (wie JVM-`long`), `float` ein IEEE-754-double (Vergleiche wie `dcmp`, `toInt` wie `d2l`), Division und Rest durch null werfen `IrExecutionException`. Der Aufrufstapel ist explizit (kein Java-Rekursionstiefenproblem); dadurch können Coroutinen an `builtin frame()` (Ergebnis dt) und `builtin sleep(s)` anhalten und später fortgesetzt werden. `update(double)` hat dieselbe Tick-Semantik wie der `CoroutineScheduler`: die erste Runde startet, `frame` setzt in der nächsten Runde mit dt fort, `sleep` zieht je Runde dt ab und setzt bei `<= 0` fort; ein Aufruf einer Funktion, die (transitiv) anhalten kann, startet eine Kind-Coroutine, die hinten in die Liste eingereiht und sofort bis zu ihrem ersten Anhalten ausgeführt wird, danach setzt der Aufrufer sofort fort (gleiche Reihenfolge wie `await` im AST-Interpreter). Eingebaute Builtins: `toFloat`, `toInt`, `sqrt`, `trace`, `frame`, `sleep`; alle anderen Builtins gehen an den `Host`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IrInterpreter(KagayakiIr.Module module)` | Erzeugt einen Interpreter ohne Host (unbekannte Builtins sind ein Fehler). | `module`: KIR-Modul | – |
| `IrInterpreter(KagayakiIr.Module module, IrInterpreter.Host host)` | Erzeugt einen Interpreter. | `module`: KIR-Modul<br>`host`: Behandlung unbekannter Builtins oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Object evaluate(KagayakiIr.Module module, String function, Object... args)` | Wertet eine Funktion einmalig aus (Konstanten-Auswertung in Werkzeugen). | `module`: KIR-Modul<br>`function`: Funktionsname<br>`args`: Argumente | Ergebnis (`Long`, `Double`, `Boolean` oder `null` bei `void`) | – |
| `IrInterpreter setStepLimit(long limit)` | Setzt das Instruktionslimit (Schutz vor Endlosschleifen). | `limit`: maximale Zahl ausgeführter Instruktionen und Terminatoren | dieser Interpreter | – |
| `IrInterpreter setMaxDepth(int depth)` | Setzt die maximale Aufruftiefe. | `depth`: Frames | dieser Interpreter | – |
| `List<Long> trace()` | Liefert die bisher aufgezeichneten `trace`-Werte. | – | unveränderliche Kopie | – |
| `long steps()` | Liefert die Zahl bisher ausgeführter Instruktionen und Terminatoren. | – | Schrittzähler | – |
| `Object call(String function, Object... args)` | Ruft eine Funktion synchron auf. | `function`: Funktionsname<br>`args`: Argumente | Ergebnis (`null` bei `void`) | `IrExecutionException`: bei Laufzeitfehlern<br>`IllegalStateException`: wenn die Funktion an `frame`/`sleep` anhält (dann `spawn`) |
| `IrInterpreter.Task spawn(String function, Object... args)` | Erzeugt und reiht eine Coroutine ein; sie läuft beim nächsten `update(double)` an. | `function`: Funktionsname<br>`args`: Argumente | Handle | – |
| `void update(double dt)` | Setzt alle lebenden Coroutinen einmal fort (Semantik wie `CoroutineScheduler.update`). | `dt`: vergangene Zeit in Sekunden | – | – |
| `int activeCount()` | Liefert die Zahl lebender Coroutinen. | – | Anzahl nicht beendeter Coroutinen | – |

## `IrInterpreter.Host`

```text
static interface IrInterpreter.Host
```

Behandelt Builtins, die der Interpreter nicht selbst kennt (z. B. `say`, `menu`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Object call(String name, Object[] args)` | Führt ein Host-Builtin aus. | `name`: Builtin-Name<br>`args`: Argumente (`Long`, `Double` oder `Boolean`) | Ergebnis passend zum Ergebnistyp der Instruktion (`null` bei `void`) | – |

## `IrInterpreter.IrExecutionException`

```text
static final class IrInterpreter.IrExecutionException extends RuntimeException
```

Laufzeitfehler bei der KIR-Ausführung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IrExecutionException(String message)` | Erzeugt die Ausnahme. | `message`: Fehlerbeschreibung | – |

## `IrInterpreter.Task`

```text
final class IrInterpreter.Task
```

Coroutine mit explizitem Aufrufstapel.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isDone()` | Prüft, ob die Coroutine beendet ist. | – | `true` nach dem Rücksprung der Wurzelfunktion | – |
| `Object result()` | Liefert das Ergebnis. | – | Rückgabewert (`null` bei `void` oder solange nicht beendet) | – |

## `IrLowering`

```text
final class IrLowering
```

AST-zu-KIR-Lowering (`#5249`): senkt Kontrollfluss, `menu`-Konstrukte, Pattern-Matching und Coroutinen in KIR-Basisblöcke (`KagayakiIr`) ab. Die SSA-Form entsteht direkt aus dem AST nach Braun et al. (lokale Wertnummerierung, unvollständige Phis in noch nicht versiegelten Blöcken, anschließende Entfernung trivialer Phis); dadurch genügt dieselbe Maschinerie für strukturierten Kontrollfluss (`if`/`while`/`match`) und für den beliebigen Sprunggraphen von VN-Labels. Blöcke stehen im Ergebnis in Reverse-Postorder, Werte und Blöcke sind dicht neu nummeriert. Kernsprache (`lower(VJavaTypeChecker.Result, String)`) • Kontrollfluss: `if`/`elif`/`else`, `while`, `return`, Kurzschluss `&&`/`||`, `if`-Ausdruck, Schattierung von Variablen. • Pattern-Matching: `match` über skalare Muster (Literal, Bindung, Wildcard) mit `when`-Guards, Zweige in Deklarationsreihenfolge. ADT-Konstruktor-, Tupel- und Listenmuster sind nicht senkbar, weil KIR nur Skalare kennt (`UnsupportedConstructException`). • Coroutinen: `async def`; `await frame()` wird `builtin frame()` (Ergebnis `float` = dt), `await sleep(s)` wird `builtin sleep(s)`, `await f(..)` wird `call f(..)`. Der `IrInterpreter` hält den Aufrufstapel explizit und kann an diesen Suspensionspunkten anhalten. • Builtins: `toFloat`, `toInt`, `sqrt`, `trace`. VN-Skripte (`lowerScript(VJavaAst.ProjectAst, String)`) Ein Skript wird zu einer KIR-Funktion `main`; jedes erreichbare Label ist ein Basisblock, `jump` eine Kante, VN-Variablen sind SSA-Werte. Beobachtbare Ereignisse sind Host-Builtins: `builtin say(speakerId, textId, werte..)` und `builtin menu(captionId, {textId, aktiv, ausgeblendetWennInaktiv}..)` (liefert den gewählten Index, danach folgt eine Vergleichskette zu den Auswahlkörpern). Texte stehen in `LoweredScript#texts()`. Unterstützt: `say`, `$`/`default`, `if`/`elif`/`else`, `while`, `menu`, `jump`, `return`. Ausdrücke sind skalar (Int/Float/Bool).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KagayakiIr.Module lowerSource(String sourceFile, String source)` | Prüft und senkt eine Kernsprachen-Quelle. | `sourceFile`: Dateiname für Positionen<br>`source`: vJava-Quelltext (Modulkopf `module name`) | KIR-Modul aller Funktionen mit skalarer Signatur | `IllegalArgumentException`: bei Typfehlern<br>`UnsupportedConstructException`: bei nicht senkbaren Konstrukten |
| `static KagayakiIr.Module lower(VJavaTypeChecker.Result checked, String module)` | Senkt alle Funktionen mit skalarer Signatur (`Int`/`Float`/`Bool`/`Unit`) eines typgeprüften Moduls. Funktionen mit anderen Signaturen (Records, Strings, Generics) werden übersprungen. | `checked`: typgeprüftes Programm ohne Fehler<br>`module`: Modulname | KIR-Modul | `UnsupportedConstructException`: bei nicht senkbaren Konstrukten in einer skalaren Funktion |
| `static IrLowering.LoweredScript lowerScript(VJavaAst.ProjectAst project, String entryLabel)` | Senkt ein VN-Skript ab dem Einstiegslabel (nur von dort erreichbare Labels). | `project`: gescanntes Projekt<br>`entryLabel`: Einstiegslabel | KIR-Modul `script` mit Funktion `main` und Texttabelle | `UnsupportedConstructException`: bei nicht senkbaren Anweisungen |
| `static IrLowering.LoweredScript lowerScriptForFlow(VJavaAst.ProjectAst project, String entryLabel)` | Senkt ein vollständiges VN-Projekt ab dem Einstiegslabel in ein verifizierbares Kontrollfluss-KIR (`#5306`): Präsentations-, Audio-, Bewegungs- und Java-Block-Anweisungen werden als opake Host-Builtins mit erhaltenem Quellanker abgebildet, dynamische Bedingungen als `flow_cond`-Builtins und Sprung-/Aufruf-/Kollisions-/Timeout-Kanten als explizite KIR-Kontrollflusskanten. | `project`: gescanntes Projekt<br>`entryLabel`: Einstiegslabel | KIR-Modul `script` mit Funktion `main` und Texttabelle | `UnsupportedConstructException`: wenn das Einstiegslabel unbekannt ist |

## `IrLowering.LoweredScript`

```text
static final record IrLowering.LoweredScript
```

Ergebnis der Skript-Senkung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `module` | `KagayakiIr.Module` | KIR-Modul mit der Funktion `main` |
| `texts` | `List<String>` | Texttabelle; die `textId`/`speakerId`/`captionId`-Operanden der Host-Builtins indizieren diese Liste |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LoweredScript(KagayakiIr.Module module, List<String> texts)` | Kopiert die Texttabelle. | `module`: KIR-Modul<br>`texts`: Texttabelle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `KagayakiIr.Module module()` | – | – | – | – |
| `List<String> texts()` | – | – | – | – |

## `IrLowering.UnsupportedConstructException`

```text
static final class IrLowering.UnsupportedConstructException extends RuntimeException
```

Nicht senkbares Konstrukt (mit Quellposition, soweit bekannt).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UnsupportedConstructException(String message, VJavaCoreAst.Pos pos)` | Erzeugt die Ausnahme. | `message`: Beschreibung des Konstrukts<br>`pos`: Quellposition oder `null` | – |

## `IrPass`

```text
interface IrPass
```

Ein KIR-Optimierungs-Pass (`#5304`). Passes nummerieren Werte und Blöcke nicht neu, damit Diffs nur die tatsächlichen Änderungen zeigen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Namen, unter dem der Pass konfiguriert wird. | – | Pass-Name | – |
| `KagayakiIr.Function run(KagayakiIr.Function function, IrPassManager.Analyses analyses)` | Transformiert eine Funktion. Ohne Änderung wird eine zur Eingabe gleiche Funktion zurückgegeben. | `function`: Eingabe<br>`analyses`: Analyse-Zugriff mit Cache | Ergebnis | – |
| `Set<IrAnalysis<?>> preservedAnalyses()` | Liefert die Analysen, die auch nach einer Änderung durch diesen Pass gültig bleiben. | – | erhaltene Analysen (Standard: keine) | – |

## `IrPassManager`

```text
final class IrPassManager
```

Registriert, ordnet und führt KIR-Passes aus und hält Analyse-Ergebnisse je Funktion vor (`#5304`). Die Pipeline ist eine Liste registrierter Pass-Namen; sie lässt sich per `configure(List)` oder aus dem Abschnitt `[ir]` einer `kagayaki.toml` (`passes = ["constfold", "dce"]`) setzen. Ein Analyse-Ergebnis bleibt gültig, solange sich die Funktion nicht ändert oder der ändernde Pass die Analyse in `IrPass#preservedAnalyses()` nennt. Nach jedem Pass prüft `IrVerifier` das Modul. Nicht threadsicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IrPassManager()` | Erzeugt einen Manager ohne Passes und mit leerer Pipeline. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static IrPassManager standard()` | Liefert einen Manager mit den Standard-Passes aus `IrStandardPasses` in deren Reihenfolge. | – | Manager mit konfigurierter Standard-Pipeline | – |
| `void register(IrPass pass)` | Registriert einen Pass; er läuft erst, wenn die Pipeline ihn nennt. | `pass`: Pass | – | `IllegalArgumentException`: bei doppeltem Namen |
| `void configure(List<String> names)` | Legt Reihenfolge und Auswahl der Passes fest; ein Name darf mehrfach vorkommen. | `names`: Pass-Namen | – | `IllegalArgumentException`: bei unbekanntem Namen (die alte Pipeline bleibt) |
| `void configureFromToml(String toml)` | Setzt die Pipeline aus einem `kagayaki.toml`-Text. Fehlt `[ir] passes`, bleibt sie unverändert. | `toml`: Dateiinhalt | – | `IllegalArgumentException`: bei unbekanntem Pass-Namen oder wenn `passes` keine Liste ist |
| `List<String> pipeline()` | Liefert die aktive Pipeline. | – | Pass-Namen in Ausführungsreihenfolge | – |
| `IrPassManager.Result run(KagayakiIr.Module module)` | Führt die Pipeline aus: jeder Pass läuft über alle Funktionen, bevor der nächste beginnt. | `module`: Eingabemodul | optimiertes Modul und Zwischenstände | `IrVerifier.IrVerificationException`: wenn ein Pass ungültiges KIR erzeugt |
| `IrPassManager.Analyses analyses()` | Liefert den gecachten Analyse-Zugriff (auch außerhalb eines Laufs nutzbar). | – | Zugriff | – |
| `int computationCount(IrAnalysis<?> analysis, String function)` | Liefert, wie oft eine Analyse für eine Funktion tatsächlich berechnet wurde. | `analysis`: Analyse<br>`function`: Funktionsname | Anzahl der Berechnungen | – |

## `IrPassManager.Analyses`

```text
static interface IrPassManager.Analyses
```

Zugriff der Passes auf gecachte Analysen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `<R> R get(KagayakiIr.Function function, IrAnalysis<R> analysis)` | Liefert das Analyse-Ergebnis, bei Bedarf neu berechnet. | `function`: Funktion<br>`analysis`: Analyse | Ergebnis | – |

## `IrPassManager.Result`

```text
static final record IrPassManager.Result
```

Ergebnis eines Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `module` | `KagayakiIr.Module` | optimiertes Modul |
| `steps` | `List<IrPassManager.Step>` | alle Pass-Anwendungen in Ausführungsreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(KagayakiIr.Module module, List<IrPassManager.Step> steps)` | Kopiert die Liste. | `module`: Modul<br>`steps`: Schritte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `KagayakiIr.Module module()` | – | – | – | – |
| `List<IrPassManager.Step> steps()` | – | – | – | – |

## `IrPassManager.Step`

```text
static final record IrPassManager.Step
```

Anwendung eines Passes auf eine Funktion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `index` | `int` | Position in der Pipeline (ab 0) |
| `pass` | `String` | Pass-Name |
| `before` | `KagayakiIr.Function` | Funktion vor dem Pass |
| `after` | `KagayakiIr.Function` | Funktion nach dem Pass |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Step(int index, String pass, KagayakiIr.Function before, KagayakiIr.Function after)` | – | `index`<br>`pass`<br>`before`<br>`after` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int index()` | – | – | – | – |
| `String pass()` | – | – | – | – |
| `KagayakiIr.Function before()` | – | – | – | – |
| `KagayakiIr.Function after()` | – | – | – | – |

## `IrStandardPasses`

```text
final class IrStandardPasses
```

Standard-Passes und -Analysen für den `IrPassManager` (`#5304`): Konstantenfaltung (`constfold`), Entfernen toter Kanten und Blöcke (`simplifycfg`) und Entfernen toter Instruktionen (`dce`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `REACHABLE_BLOCKS` | `IrAnalysis<Set<Integer>>` | – | Vom Eintrittsblock erreichbare Block-IDs. |
| `USE_COUNTS` | `IrAnalysis<Map<Integer, Integer>>` | – | Anzahl der Verwendungen je SSA-Wert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<IrPass> all()` | Liefert die Standard-Passes in sinnvoller Reihenfolge. | – | `constfold`, `simplifycfg`, `dce` | – |

## `IrSuperoptimizer`

```text
final class IrSuperoptimizer
```

Superoptimierer für kleine KIR-Funktionen (`#5407`): sucht für geradlinige Ganzzahlfunktionen (`add`, `sub`, `mul`, `neg`) die kürzeste äquivalente Instruktionsfolge. Die Suche zählt Programme mit wachsender Länge auf (iterative Vertiefung), filtert Kandidaten über feste Testvektoren und beweist jeden Treffer durch Vergleich der Polynom-Normalform im Ring `Z/2^64`. Gleiche Normalform bedeutet für alle Eingaben gleiche Ergebnisse (auch bei Überlauf). Es wird kein SMT-Solver eingesetzt; Funktionen mit Verzweigungen, Aufrufen, Division oder anderen Typen bleiben unverändert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_LENGTH` | `int` | `4` | Größte gesuchte Programmlänge. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IrSuperoptimizer()` | Erzeugt den Superoptimierer mit einem Budget von zwei Millionen Suchknoten je Funktion. | – | – |
| `IrSuperoptimizer(long nodeBudget)` | Erzeugt den Superoptimierer. | `nodeBudget`: maximale Zahl untersuchter Suchknoten je Funktion | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KagayakiIr.Module optimize(KagayakiIr.Module module)` | Optimiert alle Funktionen eines Moduls. | `module`: KIR-Modul | neues Modul | – |
| `IrSuperoptimizer.Result optimize(KagayakiIr.Function fn)` | Optimiert eine Funktion. | `fn`: Funktion | Ergebnis; bei nicht unterstützten Funktionen die Eingabe selbst | – |

## `IrSuperoptimizer.Result`

```text
static final record IrSuperoptimizer.Result
```

Ergebnis für eine Funktion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `function` | `KagayakiIr.Function` | optimierte (oder unveränderte) Funktion |
| `before` | `int` | Instruktionen vorher |
| `after` | `int` | Instruktionen nachher |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(KagayakiIr.Function function, int before, int after)` | – | `function`<br>`before`<br>`after` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double reduction()` | Liefert die relative Verkürzung. | – | Anteil eingesparter Instruktionen (0 bis 1) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `KagayakiIr.Function function()` | – | – | – | – |
| `int before()` | – | – | – | – |
| `int after()` | – | – | – | – |

## `IrToJsEmitter`

```text
final class IrToJsEmitter
```

KIR-Backend für JavaScript (`#5340`). Erzeugt eine Fabrik `function createModule(host)`, die ein Objekt mit allen Modulfunktionen und dem Array `trace` liefert. Semantik wie `IrInterpreter`: `int` ist ein `BigInt` mit 64-Bit-Überlauf, `float` eine `number`, `bool` ein `boolean`; Ganzzahldivision durch null wirft. Unbekannte Builtins rufen `host.name(..)` auf. Die Coroutinen-Builtins `frame` und `sleep` werden nicht unterstützt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String emit(KagayakiIr.Module module)` | Übersetzt ein Modul. | `module`: verifiziertes KIR-Modul | JavaScript-Quelltext mit der Fabrik `createModule` | `UnsupportedOperationException`: bei `frame`/`sleep` |

## `IrToWasmEmitter`

```text
final class IrToWasmEmitter
```

KIR-Backend für WebAssembly (`#5341`); schreibt das Binärformat direkt, ohne externe Werkzeuge. Abbildung: `int` → `i64`, `float` → `f64`, `bool` → `i32`. Der beliebige KIR-Sprunggraph wird zu einer Schleife mit `br_table`. Das Protokoll von `trace` liegt in einem wachsenden WasmGC-Array; KIR selbst kennt nur Skalare, weitere GC-Typen entstehen deshalb nicht. Semantik wie `IrInterpreter`; Ganzzahldivision durch null ist ein Trap. Exporte: jede Modulfunktion unter ihrem Namen sowie `__traceLength()` und `__traceGet(i)`. Importe: `env.frem` (Gleitkommarest, in JavaScript `(a, b) => a % b`), falls benötigt, und je Host-Builtin `host.<name>$<Signatur>` (Signatur aus `I`, `F`, `B`, `V`). `frame` und `sleep` werden nicht unterstützt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] emit(KagayakiIr.Module module)` | Übersetzt ein Modul. | `module`: verifiziertes KIR-Modul | WebAssembly-Binärmodul | `UnsupportedOperationException`: bei `frame`/`sleep` |

## `IrVerifier`

```text
final class IrVerifier
```

KIR-Verifier (`#5250`): prüft Typkonsistenz, Dominanzbeziehungen, Terminatoren und Positionsanker in KIR-Funktionen und meldet jeden Verstoß als `Diagnostic` mit Funktion, Block-ID und (falls zutreffend) Wertnummer. Geprüfte Regeln: • `Code#STRUCTURE`: Eintrittsblock ohne Vorgänger, eindeutige Block-IDs, Vorgängerlisten passen zu den Kanten, keine unerreichbaren Blöcke, Phis stehen am Blockanfang und haben genau einen Eingang je Vorgänger; • `Code#DEFINITION`: jeder Wert wird genau einmal definiert, jeder Operand ist definiert; • `Code#TYPE`: Operanden-, Ergebnis-, Aufruf-, Phi-, Bedingungs- und Rückgabetypen stimmen; • `Code#DOMINANCE`: jede Definition dominiert alle ihre Verwendungen (bei Phis: das Ende des jeweiligen Vorgängerblocks; im selben Block muss die Definition vor der Verwendung stehen); • `Code#TERMINATOR`: jeder Block endet in genau einem Terminator mit gültigen Zielen; • `Code#ANCHOR`: jede Instruktion (außer Phi), jeder Terminator und jede Funktion trägt einen Anker mit Zeile und Spalte `>= 1` (abschaltbar über `Options#requireAnchors()`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<IrVerifier.Diagnostic> verify(KagayakiIr.Module module)` | Prüft ein Modul mit den Standardoptionen. | `module`: KIR-Modul | gefundene Verstöße (leer = gültig) | – |
| `static List<IrVerifier.Diagnostic> verify(KagayakiIr.Module module, IrVerifier.Options options)` | Prüft ein Modul. | `module`: KIR-Modul<br>`options`: Optionen | gefundene Verstöße (leer = gültig) | – |
| `static void verifyOrThrow(KagayakiIr.Module module)` | Prüft ein Modul und wirft bei Verstößen. | `module`: KIR-Modul | – | `IrVerificationException`: bei mindestens einem Verstoß |

## `IrVerifier.Code`

```text
static final enum IrVerifier.Code
```

Regelgruppe eines Verstoßes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STRUCTURE` | Graphstruktur (Blöcke, Kanten, Vorgänger, Erreichbarkeit, Phi-Platzierung). |
| `DEFINITION` | Fehlende oder mehrfache Definition. |
| `TYPE` | Typverstoß. |
| `DOMINANCE` | Verstoß gegen die Dominanzbeziehung. |
| `TERMINATOR` | Fehlender oder ungültiger Terminator. |
| `ANCHOR` | Fehlender oder ungültiger Positionsanker. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static IrVerifier.Code[] values()` | – | – | – | – |
| `static IrVerifier.Code valueOf(String name)` | – | `name` | – | – |

## `IrVerifier.Diagnostic`

```text
static final record IrVerifier.Diagnostic
```

Ein Verstoß.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `IrVerifier.Code` | Regelgruppe |
| `function` | `String` | Funktionsname |
| `block` | `int` | Block-ID oder `-1` bei Verstößen auf Funktionsebene |
| `value` | `int` | Wertnummer oder `-1` |
| `message` | `String` | Beschreibung (enthält bei Blockbezug die Block-ID als `bN`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Diagnostic(IrVerifier.Code code, String function, int block, int value, String message)` | – | `code`<br>`function`<br>`block`<br>`value`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toString()` | Formatiert den Verstoß als `[CODE] fn bN %v: Text`. | – | Meldungstext | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `IrVerifier.Code code()` | – | – | – | – |
| `String function()` | – | – | – | – |
| `int block()` | – | – | – | – |
| `int value()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `IrVerifier.IrVerificationException`

```text
static final class IrVerifier.IrVerificationException extends RuntimeException
```

Wird von `verifyOrThrow(KagayakiIr.Module)` bei Verstößen geworfen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IrVerificationException(List<IrVerifier.Diagnostic> diagnostics)` | Erzeugt die Ausnahme. | `diagnostics`: Verstöße (nicht leer) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<IrVerifier.Diagnostic> diagnostics()` | Liefert alle Verstöße. | – | Verstöße | – |

## `IrVerifier.Options`

```text
static final record IrVerifier.Options
```

Prüfoptionen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `requireAnchors` | `boolean` | verlangt Positionsanker an Funktionen, Instruktionen (außer Phi) und Terminatoren |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `IrVerifier.Options` | – | Standard: Anker sind Pflicht. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Options(boolean requireAnchors)` | – | `requireAnchors` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean requireAnchors()` | – | – | – | – |

## `JavaBlockImportAssistant`

```text
final class JavaBlockImportAssistant
```

Vervollständigung für Engine-APIs und JOML-Typen innerhalb von `@->{ ... }<<` samt automatischem Header-Import (`#1302`). Der Import steht in einem Java-Block am Skriptkopf; der Java-Block-Compiler hebt Importe in alle Blöcke.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `JavaBlockImportAssistant()` | Erzeugt den Assistenten. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isInJavaBlock(String source, int caret)` | Prüft, ob die Position in einem Java-Block liegt. | `source`: Quelltext<br>`caret`: Zeichenposition | `true` innerhalb von `@->{ ... }<<` | – |
| `List<JavaBlockImportAssistant.Completion> suggest(String source, int caret)` | Vorschläge zum Bezeichner links vom Cursor. | `source`: Quelltext<br>`caret`: Cursorposition | passende Typen, außerhalb von Java-Blöcken leer | – |
| `String apply(String source, int caret, JavaBlockImportAssistant.Completion completion)` | Übernimmt einen Vorschlag und ergänzt bei Bedarf den Import im Skriptkopf. | `source`: Quelltext<br>`caret`: Cursorposition<br>`completion`: gewählter Eintrag | neuer Quelltext | – |

## `JavaBlockImportAssistant.Completion`

```text
static final record JavaBlockImportAssistant.Completion
```

Ein Popup-Eintrag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `simpleName` | `String` | einfacher Typname |
| `qualifiedName` | `String` | vollqualifizierter Typname |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Completion(String simpleName, String qualifiedName)` | – | `simpleName`<br>`qualifiedName` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String simpleName()` | – | – | – | – |
| `String qualifiedName()` | – | – | – | – |

## `JfrAllocationProfilerGate`

```text
final class JfrAllocationProfilerGate
```

JFR-Allocation-Profiler-Gate für den Render-Loop (`#3252`). Zeichnet während einer definierten Frame-Sequenz Objektallokationen via Java Flight Recorder (`jdk.ObjectAllocationSample`, `jdk.ObjectAllocationInNewTLAB`, `jdk.ObjectAllocationOutsideTLAB`) sowie exakt pro Thread über `com.sun.management.ThreadMXBean#getCurrentThreadAllocatedBytes()` auf und erzwingt Zero-Allocation-Disziplin im Hot-Path (Standardgrenze: `< 1.024 Bytes/Frame` über `1.000` Frames).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_FRAMES` | `int` | `1000` | Standardanzahl gemessener Frames. |
| `DEFAULT_WARMUP` | `int` | `200` | Standardanzahl Warmup-Frames vor Beginn der Aufzeichnung. |
| `DEFAULT_MAX_BYTES_PER_FRAME` | `long` | `1024` | Strenge Standardgrenze in Bytes pro Frame (`< 1 KB/Frame`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static JfrAllocationProfilerGate.Report profileStandardRenderLoop()` | Profiliert die Standard-Render-Loop-Last über `{@value #DEFAULT_FRAMES}` Frames. | – | `Report` | `IOException`: bei Fehlern beim Schreiben/Lesen der temporären JFR-Datei |
| `static JfrAllocationProfilerGate.Report profileStandardRenderLoop(int frames, int warmup, long maxBytesPerFrame)` | Profiliert die Standard-Render-Loop-Last (`SceneGraph#update(float)`, `RenderPipeline2D#prepareZeroAllocationBatch(int)`, `FrameProfiler`) via JFR. | `frames`: Anzahl gemessener Frames (`> 0`)<br>`warmup`: Anzahl Warmup-Frames (`>= 0`)<br>`maxBytesPerFrame`: strikte Obergrenze in Bytes/Frame (`> 0`) | `Report` | `IOException`: bei JFR-E/A-Fehlern |
| `static JfrAllocationProfilerGate.Report profile(int frames, int warmup, long maxBytesPerFrame, IntConsumer frameAction)` | Profiliert eine beliebige Frame-Aktion per Java Flight Recorder und `ThreadMXBean`. | `frames`: Anzahl gemessener Frames (`> 0`)<br>`warmup`: Anzahl Warmup-Frames (`>= 0`)<br>`maxBytesPerFrame`: strikte Obergrenze in Bytes/Frame (`> 0`)<br>`frameAction`: auszuführender Render-Loop-Schritt (erhält 0-basierten Frame-Index) | `Report` | `IOException`: bei JFR-E/A-Fehlern |
| `static int runCli(String[] args, PrintStream out, PrintStream err)` | CLI-Einstieg ohne `System#exit(int)`. | `args`: `[--frames N] [--warmup N] [--max-bytes-per-frame B]`<br>`out`: Standardausgabe<br>`err`: Fehlerausgabe | `0` bestanden, `1` Budget verletzt, `2` falscher Aufruf | – |
| `static void main(String[] args)` | Startpunkt für den Gradle-Task `jfrAllocGate`. | `args`: CLI-Argumente | – | – |

## `JfrAllocationProfilerGate.AllocGateBoundary`

```text
static final class JfrAllocationProfilerGate.AllocGateBoundary extends Event
```

JFR-Grenzmarke zur exakten Begrenzung des gemessenen Frame-Fensters, damit Aufwärmphasen und JFR-eigene Start-/Stop-Instrumentierung (z. B. ASM-`MethodNode`) nicht in den Messwert einfließen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `end` | `boolean` | – | `false` für den Beginn, `true` für das Ende des Messfensters. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AllocGateBoundary()` | Erzeugt eine neue Grenzmarke. | – | – |

## `JfrAllocationProfilerGate.Report`

```text
static final record JfrAllocationProfilerGate.Report
```

Ergebnisbericht eines JFR-Allokations-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `frames` | `int` | gemessene Frame-Anzahl |
| `maxBytesPerFrame` | `long` | strenge Obergrenze in Bytes/Frame (`effective < maxBytesPerFrame`) |
| `jfrSampledBytes` | `long` | Summe der `jdk.ObjectAllocationSample`-Gewichte auf dem Messthread |
| `jfrTlabBytes` | `long` | Summe der `jdk.ObjectAllocationInNewTLAB`-Größen auf dem Messthread |
| `jfrOutsideTlabBytes` | `long` | Summe der `jdk.ObjectAllocationOutsideTLAB`-Größen auf dem Messthread |
| `threadAllocatedBytes` | `long` | exakter `ThreadMXBean`-Allokationszuwachs (`-1` falls nicht unterstützt) |
| `jfrEventCount` | `int` | Anzahl ausgewerteter JFR-Allokationsevents |
| `profilerScopeEvents` | `int` | Anzahl erfasster `de.swfdtf.ProfilerScope`-Events |
| `topAllocationSites` | `List<String>` | häufigste Allokationsorte laut JFR-Stacktraces |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(int frames, long maxBytesPerFrame, long jfrSampledBytes, long jfrTlabBytes, long jfrOutsideTlabBytes, long threadAllocatedBytes, int jfrEventCount, int profilerScopeEvents, List<String> topAllocationSites)` | Defensiv kopierter Listenkonstruktor. | `frames`<br>`maxBytesPerFrame`<br>`jfrSampledBytes`<br>`jfrTlabBytes`<br>`jfrOutsideTlabBytes`<br>`threadAllocatedBytes`<br>`jfrEventCount`<br>`profilerScopeEvents`<br>`topAllocationSites` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double jfrBytesPerFrame()` | Durchschnittliche per JFR gemeldete Allokation pro Frame (Maximum aus Sample- und TLAB-Summe). | – | Bytes pro Frame | – |
| `double threadBytesPerFrame()` | Exakte durchschnittliche Thread-Allokation pro Frame (`0.0`, falls nicht messbar). | – | Bytes pro Frame | – |
| `double effectiveBytesPerFrame()` | Konservatives Maß: Maximum aus JFR-Schätzung und exakter Thread-Messung. | – | maßgebliche Bytes pro Frame | – |
| `boolean passed()` | Prüft, ob die Allokation strikt unterhalb `maxBytesPerFrame()` bleibt. | – | `true` bei bestandenem Gate | – |
| `String formatSummary()` | Formatiert eine kompakte Zusammenfassung. | – | formatierte Berichtzeile | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int frames()` | – | – | – | – |
| `long maxBytesPerFrame()` | – | – | – | – |
| `long jfrSampledBytes()` | – | – | – | – |
| `long jfrTlabBytes()` | – | – | – | – |
| `long jfrOutsideTlabBytes()` | – | – | – | – |
| `long threadAllocatedBytes()` | – | – | – | – |
| `int jfrEventCount()` | – | – | – | – |
| `int profilerScopeEvents()` | – | – | – | – |
| `List<String> topAllocationSites()` | – | – | – | – |

## `JsonSchemaValidator`

```text
final class JsonSchemaValidator
```

Prüft JSON gegen eine Teilmenge von JSON Schema (`#5486`): `type`, `required`, `properties`, `additionalProperties: false`, `items`, `minItems`, `minLength`, `enum`, `pattern`, `minimum` und `maximum`. Andere Schlüsselwörter werden abgelehnt, damit keine Regel unbemerkt wirkungslos bleibt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> validate(JsonElement value, JsonObject schema)` | Prüft ein Dokument. | `value`: Dokument<br>`schema`: Schema | Fehlermeldungen mit JSON-Pfad; leer, wenn das Dokument gültig ist | `IllegalArgumentException`: bei nicht unterstützten Schlüsselwörtern |

## `KagayakiIr`

```text
final class KagayakiIr
```

KIR — die Kompilier-Zwischendarstellung von KAGAYAKI zwischen getyptem AST und JVM-Bytecode (`#5227`). KIR ist die stabile, dokumentierte Werkzeug-Schnittstelle über der internen `VJavaSsaIr`: SSA-Form mit getypten Werten, Basisblöcken, expliziten Kontrollflusskanten (Vorgängerlisten plus Sprungziele im Terminator) und Quellpositionsankern an jeder Instruktion und jedem Terminator. `lower(VJavaTypeChecker.Result, String)` erzeugt KIR aus einem typgeprüften Modul (dieselbe SSA-Konstruktion wie der Bytecode-Compiler), `print(Module)` und `parse(String)` bilden das textuelle Format verlustfrei aufeinander ab: `parse(print(m)).equals(m)` und `print(parse(t)).equals(t)` für jeden gedruckten Text `t`. Textformat (Version `{@value #FORMAT_VERSION}`) module = "kir " VERSION NL "module " MODNAME " " STRING NL \{ NL function \} function = "fn " IDENT "(" \[ param \{ ", " param \} \] ") -&gt; " type \[ anchor \] " \{" NL \{ block \} "\}" NL param = VALUE ": " type block = LABEL ":" \[ " preds(" LABEL \{ ", " LABEL \} ")" \] NL \{ " " instr NL \} " " term NL instr = VALUE ": " type " = " op \[ anchor \] op = binop " " operand ", " operand binop = add|sub|mul|div|rem|cmp.eq|cmp.ne|cmp.lt|cmp.le | unop " " operand |cmp.gt|cmp.ge; unop = neg|not | "call " IDENT "(" \[ operands \] ")" | "builtin " IDENT "(" \[ operands \] ")" | "phi " "\[" LABEL ": " operand "\]" \{ ", \[" LABEL ": " operand "\]" \} term = ( "jump " LABEL | "br " operand ", " LABEL ", " LABEL | "ret" \[ " " operand \] ) \[ anchor \] operand = VALUE | "int " LONG | "float " DOUBLE | "bool " ( "true" | "false" ) anchor = " @" \[ STRING ":" \] LINE ":" COLUMN (ohne Datei = Quelldatei des Moduls) type = "int" | "float" | "bool" | "void" VALUE = "%" ZAHL; LABEL = "b" ZAHL; STRING = Java-artig mit \" und \\ maskiert; DOUBLE = Double.toString Semantik: `int` = 64-Bit-Ganzzahl, `float` = IEEE-754-double, `bool` = Wahrheitswert, `void` nur als Rückgabetyp. Jeder Wert wird genau einmal definiert (Parameter oder Instruktion); Phi-Eingänge stehen in der Reihenfolge der Vorgängerliste. Die Blöcke stehen in Reverse-Postorder, der erste ist der Eintritt. Konstanten sind Inline-Operanden. `verify(Module)` prüft diese Invarianten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FORMAT_VERSION` | `String` | `"1"` | Version des Textformats. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KagayakiIr.Module lower(VJavaTypeChecker.Result checked, String module)` | Übersetzt alle bytecodefähigen (skalaren) Funktionen eines typgeprüften Moduls nach KIR. | `checked`: typgeprüftes Programm ohne Fehler<br>`module`: Modulname | KIR-Modul | `IllegalArgumentException`: bei Typfehlern oder unbekanntem Modul |
| `static KagayakiIr.Function lower(VJavaSsaIr.Function fn, String sourceFile, VJavaCoreAst.Pos declPos)` | Übersetzt eine SSA-Funktion nach KIR. | `fn`: SSA-Funktion<br>`sourceFile`: Standarddatei für Anker ohne Dateiangabe<br>`declPos`: Position der Deklaration oder `null` | KIR-Funktion | – |
| `static String print(KagayakiIr.Module module)` | Druckt ein Modul im Textformat. | `module`: Modul | KIR-Text | – |
| `static KagayakiIr.Module parse(String text)` | Parst KIR-Text. | `text`: KIR-Text | Modul | `KirParseException`: bei Syntaxfehlern |
| `static List<String> verify(KagayakiIr.Module module)` | Prüft die strukturellen KIR-Invarianten (eindeutige Definitionen, definierte Operanden, Kanten konsistent zu Vorgängerlisten, Phi-Eingänge = Vorgänger, Typen der Konstanten und Bedingungen). | `module`: Modul | gefundene Verstöße (leer = gültig) | – |

## `KagayakiIr.Anchor`

```text
static final record KagayakiIr.Anchor
```

Quellpositionsanker.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `file` | `String` | Quelldatei |
| `line` | `int` | 1-basierte Zeile |
| `column` | `int` | 1-basierte Spalte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Anchor(String file, int line, int column)` | – | `file`<br>`line`<br>`column` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String file()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `int column()` | – | – | – | – |

## `KagayakiIr.Block`

```text
static final record KagayakiIr.Block
```

Basisblock.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Blocknummer |
| `predecessors` | `List<Integer>` | Vorgänger (Reihenfolge = Reihenfolge der Phi-Eingänge) |
| `instructions` | `List<KagayakiIr.Instruction>` | Instruktionen (Phis zuerst) |
| `terminator` | `KagayakiIr.Terminator` | Terminator |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Block(int id, List<Integer> predecessors, List<KagayakiIr.Instruction> instructions, KagayakiIr.Terminator terminator)` | Kopiert die Listen. | `id`: Blocknummer<br>`predecessors`: Vorgänger<br>`instructions`: Instruktionen<br>`terminator`: Terminator | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `List<Integer> predecessors()` | – | – | – | – |
| `List<KagayakiIr.Instruction> instructions()` | – | – | – | – |
| `KagayakiIr.Terminator terminator()` | – | – | – | – |

## `KagayakiIr.BoolConst`

```text
static final record KagayakiIr.BoolConst implements KagayakiIr.Operand
```

Wahrheitswertkonstante.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `boolean` | Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BoolConst(boolean value)` | – | `value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KagayakiIr.Type constantType()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean value()` | – | – | – | – |

## `KagayakiIr.Branch`

```text
static final record KagayakiIr.Branch implements KagayakiIr.Terminator
```

Bedingte Verzweigung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `condition` | `KagayakiIr.Operand` | Bedingung (`bool`) |
| `ifTrue` | `int` | Ziel bei `true` |
| `ifFalse` | `int` | Ziel bei `false` |
| `anchor` | `KagayakiIr.Anchor` | Quellanker |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Branch(KagayakiIr.Operand condition, int ifTrue, int ifFalse, KagayakiIr.Anchor anchor)` | – | `condition`<br>`ifTrue`<br>`ifFalse`<br>`anchor` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<Integer> successors()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `KagayakiIr.Operand condition()` | – | – | – | – |
| `int ifTrue()` | – | – | – | – |
| `int ifFalse()` | – | – | – | – |
| `KagayakiIr.Anchor anchor()` | – | – | – | – |

## `KagayakiIr.FloatConst`

```text
static final record KagayakiIr.FloatConst implements KagayakiIr.Operand
```

Gleitkommakonstante (Gleichheit bitgenau wie `Double#compare`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `double` | Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FloatConst(double value)` | – | `value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KagayakiIr.Type constantType()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double value()` | – | – | – | – |

## `KagayakiIr.Function`

```text
static final record KagayakiIr.Function
```

Funktion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `params` | `List<KagayakiIr.Param>` | Parameter |
| `returnType` | `KagayakiIr.Type` | Rückgabetyp |
| `anchor` | `KagayakiIr.Anchor` | Quellanker der Deklaration oder `null` |
| `blocks` | `List<KagayakiIr.Block>` | Blöcke in Reverse-Postorder (erster = Eintritt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Function(String name, List<KagayakiIr.Param> params, KagayakiIr.Type returnType, KagayakiIr.Anchor anchor, List<KagayakiIr.Block> blocks)` | Kopiert die Listen. | `name`: Name<br>`params`: Parameter<br>`returnType`: Rückgabetyp<br>`anchor`: Quellanker<br>`blocks`: Blöcke | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `List<KagayakiIr.Param> params()` | – | – | – | – |
| `KagayakiIr.Type returnType()` | – | – | – | – |
| `KagayakiIr.Anchor anchor()` | – | – | – | – |
| `List<KagayakiIr.Block> blocks()` | – | – | – | – |

## `KagayakiIr.Instruction`

```text
static final record KagayakiIr.Instruction
```

Instruktion `%result: type = opcode ...`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `result` | `int` | Ergebniswertnummer |
| `type` | `KagayakiIr.Type` | Ergebnistyp |
| `opcode` | `KagayakiIr.Opcode` | Opcode |
| `callee` | `String` | Funktions-/Builtin-Name bei `call`/`builtin`, sonst `null` |
| `operands` | `List<KagayakiIr.Operand>` | Operanden (bei Phis leer) |
| `incoming` | `List<KagayakiIr.PhiInput>` | Phi-Eingänge (sonst leer) |
| `anchor` | `KagayakiIr.Anchor` | Quellanker oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Instruction(int result, KagayakiIr.Type type, KagayakiIr.Opcode opcode, String callee, List<KagayakiIr.Operand> operands, List<KagayakiIr.PhiInput> incoming, KagayakiIr.Anchor anchor)` | Kopiert die Listen. | `result`: Ergebniswertnummer<br>`type`: Ergebnistyp<br>`opcode`: Opcode<br>`callee`: Funktionsname<br>`operands`: Operanden<br>`incoming`: Phi-Eingänge<br>`anchor`: Quellanker | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int result()` | – | – | – | – |
| `KagayakiIr.Type type()` | – | – | – | – |
| `KagayakiIr.Opcode opcode()` | – | – | – | – |
| `String callee()` | – | – | – | – |
| `List<KagayakiIr.Operand> operands()` | – | – | – | – |
| `List<KagayakiIr.PhiInput> incoming()` | – | – | – | – |
| `KagayakiIr.Anchor anchor()` | – | – | – | – |

## `KagayakiIr.IntConst`

```text
static final record KagayakiIr.IntConst implements KagayakiIr.Operand
```

Ganzzahlkonstante.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `long` | Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `IntConst(long value)` | – | `value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KagayakiIr.Type constantType()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long value()` | – | – | – | – |

## `KagayakiIr.Jump`

```text
static final record KagayakiIr.Jump implements KagayakiIr.Terminator
```

Unbedingter Sprung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `int` | Zielblock |
| `anchor` | `KagayakiIr.Anchor` | Quellanker |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Jump(int target, KagayakiIr.Anchor anchor)` | – | `target`<br>`anchor` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<Integer> successors()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int target()` | – | – | – | – |
| `KagayakiIr.Anchor anchor()` | – | – | – | – |

## `KagayakiIr.KirParseException`

```text
static final class KagayakiIr.KirParseException extends RuntimeException
```

Syntaxfehler im KIR-Text.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KirParseException(int line, String message)` | Erzeugt die Ausnahme. | `line`: 1-basierte Zeile<br>`message`: Meldung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int line()` | Liefert die Zeile. | – | 1-basierte Zeile | – |

## `KagayakiIr.Module`

```text
static final record KagayakiIr.Module
```

KIR-Modul.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Modulname |
| `sourceFile` | `String` | Quelldatei (Standarddatei der Anker) |
| `functions` | `List<KagayakiIr.Function>` | Funktionen in Deklarationsreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Module(String name, String sourceFile, List<KagayakiIr.Function> functions)` | Kopiert die Liste. | `name`: Modulname<br>`sourceFile`: Quelldatei<br>`functions`: Funktionen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KagayakiIr.Function function(String functionName)` | Sucht eine Funktion. | `functionName`: Name | Funktion oder `null` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `List<KagayakiIr.Function> functions()` | – | – | – | – |

## `KagayakiIr.Opcode`

```text
static final enum KagayakiIr.Opcode
```

Opcode einer Instruktion.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ADD` | Addition. |
| `SUB` | Subtraktion. |
| `MUL` | Multiplikation. |
| `DIV` | Division. |
| `REM` | Rest. |
| `CMP_EQ` | Gleichheit. |
| `CMP_NE` | Ungleichheit. |
| `CMP_LT` | Kleiner. |
| `CMP_LE` | Kleiner-gleich. |
| `CMP_GT` | Größer. |
| `CMP_GE` | Größer-gleich. |
| `NEG` | Arithmetische Negation. |
| `NOT` | Logische Negation. |
| `CALL` | Aufruf einer Modulfunktion. |
| `BUILTIN` | Eingebaute Funktion (`toFloat`, `toInt`, `sqrt`). |
| `PHI` | Phi-Knoten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KagayakiIr.Opcode[] values()` | – | – | – | – |
| `static KagayakiIr.Opcode valueOf(String name)` | – | `name` | – | – |
| `String mnemonic()` | Liefert das Mnemonic im Textformat. | – | Mnemonic | – |
| `int arity()` | Liefert die feste Operandenzahl. | – | Operandenzahl oder `-1` bei variabler Zahl | – |

## `KagayakiIr.Operand`

```text
static sealed interface KagayakiIr.Operand
```

Operand: Wertreferenz oder Konstante.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KagayakiIr.Type constantType()` | Liefert den Typ des Operanden, sofern er ohne Kontext bekannt ist. | – | Typ oder `null` bei Wertreferenzen | – |

## `KagayakiIr.Param`

```text
static final record KagayakiIr.Param
```

Funktionsparameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Wertnummer |
| `type` | `KagayakiIr.Type` | Typ |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Param(int id, KagayakiIr.Type type)` | – | `id`<br>`type` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `KagayakiIr.Type type()` | – | – | – | – |

## `KagayakiIr.PhiInput`

```text
static final record KagayakiIr.PhiInput
```

Phi-Eingang.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `block` | `int` | Vorgängerblock |
| `value` | `KagayakiIr.Operand` | Wert auf dieser Kante |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PhiInput(int block, KagayakiIr.Operand value)` | – | `block`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int block()` | – | – | – | – |
| `KagayakiIr.Operand value()` | – | – | – | – |

## `KagayakiIr.Return`

```text
static final record KagayakiIr.Return implements KagayakiIr.Terminator
```

Rücksprung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `KagayakiIr.Operand` | Rückgabewert oder `null` bei `void` |
| `anchor` | `KagayakiIr.Anchor` | Quellanker |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Return(KagayakiIr.Operand value, KagayakiIr.Anchor anchor)` | – | `value`<br>`anchor` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<Integer> successors()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `KagayakiIr.Operand value()` | – | – | – | – |
| `KagayakiIr.Anchor anchor()` | – | – | – | – |

## `KagayakiIr.Terminator`

```text
static sealed interface KagayakiIr.Terminator
```

Blockterminator mit expliziten Kontrollflusskanten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KagayakiIr.Anchor anchor()` | Liefert den Quellanker. | – | Anker oder `null` | – |
| `List<Integer> successors()` | Liefert die Nachfolgerblöcke. | – | Blocknummern | – |

## `KagayakiIr.Type`

```text
static final enum KagayakiIr.Type
```

Werttyp.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INT` | 64-Bit-Ganzzahl (vJava `Int`). |
| `FLOAT` | IEEE-754-double (vJava `Float`). |
| `BOOL` | Wahrheitswert (vJava `Bool`). |
| `VOID` | Kein Wert (vJava `Unit`, nur Rückgabe). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KagayakiIr.Type[] values()` | – | – | – | – |
| `static KagayakiIr.Type valueOf(String name)` | – | `name` | – | – |
| `String keyword()` | Liefert das Schlüsselwort im Textformat. | – | Schlüsselwort | – |

## `KagayakiIr.ValueRef`

```text
static final record KagayakiIr.ValueRef implements KagayakiIr.Operand
```

Referenz auf einen SSA-Wert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Wertnummer |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ValueRef(int id)` | – | `id` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KagayakiIr.Type constantType()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |

## `KagdictChecker`

```text
final class KagdictChecker
```

Prüft Dialogtexte gegen eine `.kagdict`-Wortliste (`#1375`). Format je Zeile (Leerzeilen und Zeilen mit `#` werden ignoriert): • `variant <Schreibweise> -> <Kanonisch>`: falsche Schreibweise, Auto-Fix ersetzt sie. • `forbid <Wort>`: verbotener Anachronismus oder Begriff, ohne Auto-Fix, Groß-/Kleinschreibung egal. Treffer nur an Wortgrenzen, damit etwa `KAGAYAKIs` nicht eigenständig gewertet wird.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KagdictChecker parse(String dictionary)` | Liest eine Wortliste. | `dictionary`: Inhalt der `.kagdict`-Datei | Prüfer | `IllegalArgumentException`: bei einer unbekannten oder fehlerhaften Zeile |
| `List<KagdictChecker.Finding> check(String text)` | Prüft einen Text. | `text`: Dialogtext | Warnungen in Textreihenfolge | – |
| `static String autoFix(String text, List<KagdictChecker.Finding> findings)` | Wendet alle Auto-Fixes an. Die Ersetzungen laufen von hinten nach vorn, damit sich die Positionen davor nicht verschieben. | `text`: Originaltext<br>`findings`: Ergebnis von `check(String)` für denselben Text | korrigierter Text | – |

## `KagdictChecker.Finding`

```text
static final record KagdictChecker.Finding
```

Stilwarnung mit Position (1-basiert) und optionalem Ersatztext.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `line` | `int` | Zeile im Dialogtext (1-basiert) |
| `column` | `int` | Spalte im Dialogtext (1-basiert) |
| `found` | `String` | gefundener Text |
| `message` | `String` | Warntext |
| `replacement` | `String` | Ersatz für den Auto-Fix, `null` wenn es keinen gibt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(int line, int column, String found, String message, String replacement)` | – | `line`<br>`column`<br>`found`<br>`message`<br>`replacement` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int line()` | – | – | – | – |
| `int column()` | – | – | – | – |
| `String found()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `String replacement()` | – | – | – | – |

## `KagProfile`

```text
final class KagProfile
```

Profiler-Aufzeichnung im komprimierten Binärformat `.kagprof` mit A/B-Vergleich (`#1288`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KagProfile()` | Erzeugt eine leere Aufzeichnung. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void add(KagProfile.Frame frame)` | Hängt einen Frame an. | `frame`: Frame | – | – |
| `List<KagProfile.Frame> frames()` | Alle Frames. | – | unveränderliche Kopie | – |
| `void save(Path file)` | Speichert die Aufzeichnung gzip-komprimiert. | `file`: Zieldatei (`.kagprof`) | – | `IOException`: bei Schreibfehlern |
| `static KagProfile load(Path file)` | Lädt eine Aufzeichnung. | `file`: `.kagprof`-Datei | Aufzeichnung | `IOException`: bei Lesefehlern oder ungültigem Format |
| `static List<KagProfile.Diff> compare(KagProfile baseline, KagProfile current, double thresholdMs)` | Vergleicht Mittelwerte je Pass (CPU, GPU) und den Speicher. | `baseline`: Basisaufzeichnung<br>`current`: aktuelle Sitzung<br>`thresholdMs`: ab dieser Differenz wird eine Zeit markiert (Speicher: ab 1 %) | Zeilen in Pass-Reihenfolge | – |
| `static String render(List<KagProfile.Diff> rows)` | Formatiert die Differenz-Tabelle mit ANSI-Farben. | `rows`: Vergleichszeilen | Text | – |

## `KagProfile.Diff`

```text
static final record KagProfile.Diff
```

Eine Zeile der Differenz-Tabelle.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `metric` | `String` | Messgröße, z. B. `shadow GPU ms` |
| `baseline` | `double` | Mittelwert der Basis |
| `current` | `double` | Mittelwert der aktuellen Sitzung |
| `delta` | `double` | absolute Differenz |
| `percent` | `double` | relative Differenz; unendlich bei Basis 0 |
| `highlight` | `KagProfile.Highlight` | Markierung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Diff(String metric, double baseline, double current, double delta, double percent, KagProfile.Highlight highlight)` | – | `metric`<br>`baseline`<br>`current`<br>`delta`<br>`percent`<br>`highlight` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String metric()` | – | – | – | – |
| `double baseline()` | – | – | – | – |
| `double current()` | – | – | – | – |
| `double delta()` | – | – | – | – |
| `double percent()` | – | – | – | – |
| `KagProfile.Highlight highlight()` | – | – | – | – |

## `KagProfile.Frame`

```text
static final record KagProfile.Frame
```

Ein Frame.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `memoryBytes` | `long` | belegter Speicher |
| `passes` | `Map<String, KagProfile.Pass>` | Zeiten je Pass |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Frame(long memoryBytes, Map<String, KagProfile.Pass> passes)` | Kopiert die Map. | `memoryBytes`<br>`passes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long memoryBytes()` | – | – | – | – |
| `Map<String, KagProfile.Pass> passes()` | – | – | – | – |

## `KagProfile.Highlight`

```text
static final enum KagProfile.Highlight
```

Markierung einer Vergleichszeile.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RED` | Regression. |
| `GREEN` | Verbesserung. |
| `NONE` | Unverändert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KagProfile.Highlight[] values()` | – | – | – | – |
| `static KagProfile.Highlight valueOf(String name)` | – | `name` | – | – |

## `KagProfile.Pass`

```text
static final record KagProfile.Pass
```

Zeiten eines Render-Passes in einem Frame.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cpuNanos` | `long` | CPU-Zeit |
| `gpuNanos` | `long` | GPU-Zeit |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pass(long cpuNanos, long gpuNanos)` | – | `cpuNanos`<br>`gpuNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long cpuNanos()` | – | – | – | – |
| `long gpuNanos()` | – | – | – | – |

## `KagRecording`

```text
final class KagRecording
```

Aufzeichnung von RNG-Seed, Frame-Deltas, Eingaben und Choices als `.kagrec` mit deterministischem Replay und Scrubbing (`#1266`). Aufzeichnen und Abspielen wenden jedes Ereignis über dieselbe Funktion auf die Laufzeit an.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KagRecording(long seed, String entryLabel)` | Leere Aufzeichnung. | `seed`: RNG-Seed der Laufzeit<br>`entryLabel`: Startlabel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start(ScriptRuntime runtime)` | Startet eine frische Laufzeit mit Seed und Startlabel. | `runtime`: unbenutzte Laufzeit | – | – |
| `void record(ScriptRuntime runtime, KagRecording.Event event)` | Zeichnet ein Ereignis auf und wendet es an. | `runtime`: laufende Laufzeit<br>`event`: Ereignis | – | – |
| `List<KagRecording.Event> events()` | Ereignisse in Aufnahmereihenfolge. | – | Kopie | – |
| `ScriptRuntime replay(Supplier<ScriptRuntime> factory, int upTo)` | Spielt bis vor das Ereignis `upTo` ab (Scrubbing: beliebige Position, jeweils ab Start). | `factory`: liefert eine frische Laufzeit<br>`upTo`: Anzahl anzuwendender Ereignisse | Laufzeit an dieser Position | – |
| `KagRecording.StateSnapshot replayToEnd(Supplier<ScriptRuntime> factory)` | Spielt die ganze Aufzeichnung ab. | `factory`: liefert eine frische Laufzeit | Endstand | – |
| `void save(Path file)` | Schreibt die `.kagrec`-Datei. | `file`: Ziel | – | – |
| `static KagRecording load(Path file)` | Liest eine `.kagrec`-Datei. | `file`: Quelle | Aufzeichnung | `IllegalArgumentException`: bei fremdem oder beschädigtem Inhalt |

## `KagRecording.Event`

```text
static final record KagRecording.Event
```

Ein Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `KagRecording.Kind` | Art |
| `a` | `long` | erster Wert |
| `b` | `int` | zweiter Wert |
| `c` | `int` | dritter Wert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Event(KagRecording.Kind kind, long a, int b, int c)` | – | `kind`<br>`a`<br>`b`<br>`c` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `KagRecording.Kind kind()` | – | – | – | – |
| `long a()` | – | – | – | – |
| `int b()` | – | – | – | – |
| `int c()` | – | – | – | – |

## `KagRecording.Kind`

```text
static final enum KagRecording.Kind
```

Ereignisart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FRAME` | Frame; `a` = Delta in Nanosekunden. |
| `KEY` | Taste; `a` = GLFW-Keycode, `b` = Aktion. |
| `MOUSE` | Maus; `a` = x, `b` = y, `c` = Aktion (1 = Klick). |
| `CHOICE` | Menüwahl; `a` = Optionsindex. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KagRecording.Kind[] values()` | – | – | – | – |
| `static KagRecording.Kind valueOf(String name)` | – | `name` | – | – |

## `KagRecording.StateSnapshot`

```text
static final record KagRecording.StateSnapshot
```

Stand der Laufzeit nach einem Replay.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `hash` | `String` | SHA-256 über Variablen, Position und Status |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StateSnapshot(String hash)` | – | `hash` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KagRecording.StateSnapshot of(ScriptRuntime runtime)` | Erfasst den aktuellen Stand. | `runtime`: Laufzeit | Snapshot | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String hash()` | – | – | – | – |

## `KgyTraceCoverageAnalyzer`

```text
final class KgyTraceCoverageAnalyzer
```

Aggregiert `.kgytrace`-Playthrough-Logs zu Knoten-, Kanten- und Choice-Abdeckung (`#4237`). Trace-Format (Text, UTF-8): je Zeile ein Eintrag. `N <id>` markiert einen besuchten Knoten, `E <id>` eine durchlaufene Kante. Leere Zeilen und Zeilen, die mit `#` beginnen, werden ignoriert. Jede andere Zeile, unbekannte IDs und Verstöße gegen die Grenzen werden abgelehnt. Die Choice-Abdeckung betrachtet nur Kanten der Art `ChoiceEdge.Kind#CHOICE`. Prozentwerte sind `covered * 100.0 / total`; bei `total == 0` ist der Wert `100.0`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_TRACE_BYTES` | `int` | `4194304` | Obergrenze der Dateigröße in Bytes. |
| `MAX_TRACE_LINES` | `int` | `1000000` | Obergrenze der Zeilen je Trace. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KgyTraceCoverageAnalyzer.Report analyze(StoryGraph graph, Collection<String> traces)` | Aggregiert mehrere Traces eines Builds. | `graph`: Graph, zu dem die Traces gehören<br>`traces`: Trace-Texte (je ein Playthrough) | Abdeckungsbericht | `IllegalArgumentException`: bei Format-, Grenz- oder ID-Verstößen |

## `KgyTraceCoverageAnalyzer.Report`

```text
static final record KgyTraceCoverageAnalyzer.Report
```

Abdeckungsbericht über alle übergebenen Traces.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `nodeCount` | `int` | Anzahl der Knoten im Graphen |
| `coveredNodes` | `int` | Anzahl besuchter Knoten |
| `nodePercent` | `double` | Knotenabdeckung in Prozent |
| `edgeCount` | `int` | Anzahl der Kanten |
| `coveredEdges` | `int` | Anzahl durchlaufener Kanten |
| `edgePercent` | `double` | Kantenabdeckung in Prozent |
| `choiceCount` | `int` | Anzahl der Choice-Kanten |
| `coveredChoices` | `int` | Anzahl durchlaufener Choice-Kanten |
| `choicePercent` | `double` | Choice-Abdeckung in Prozent |
| `uncoveredChoiceIds` | `List<Integer>` | IDs ungetesteter Choice-Kanten, aufsteigend sortiert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(int nodeCount, int coveredNodes, double nodePercent, int edgeCount, int coveredEdges, double edgePercent, int choiceCount, int coveredChoices, double choicePercent, List<Integer> uncoveredChoiceIds)` | Prüft die Komponenten und macht die Liste unveränderlich. | `nodeCount`<br>`coveredNodes`<br>`nodePercent`<br>`edgeCount`<br>`coveredEdges`<br>`edgePercent`<br>`choiceCount`<br>`coveredChoices`<br>`choicePercent`<br>`uncoveredChoiceIds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int nodeCount()` | – | – | – | – |
| `int coveredNodes()` | – | – | – | – |
| `double nodePercent()` | – | – | – | – |
| `int edgeCount()` | – | – | – | – |
| `int coveredEdges()` | – | – | – | – |
| `double edgePercent()` | – | – | – | – |
| `int choiceCount()` | – | – | – | – |
| `int coveredChoices()` | – | – | – | – |
| `double choicePercent()` | – | – | – | – |
| `List<Integer> uncoveredChoiceIds()` | – | – | – | – |

## `KirReferenceSemantics`

```text
final class KirReferenceSemantics
```

Referenzsemantik für eine Teilmenge von KIR (`#5405`). Die Auswertung ist eine unabhängige Groß-Schritt-Umgebung über ganzzahlige SSA-Werte und dient als Vergleichsinstanz zum `IrInterpreter`. Unterstützt werden einblockige Funktionen mit `int`-Parametern, den Opcodes `add`, `sub`, `mul`, `neg` sowie `return`. Eine formale Beweisumgebung in K oder Lean ist damit nicht enthalten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long evaluate(KagayakiIr.Function function, long... args)` | Wertet eine unterstützte Funktion mit ganzzahligen Argumenten aus. | `function`: Funktion mit einem Block<br>`args`: Argumente in Parameterreihenfolge | Rückgabewert | `IllegalArgumentException`: bei nicht unterstützten Konstrukten oder falscher Argumentzahl |

## `LabelBookmarkManager`

```text
final class LabelBookmarkManager
```

Thread-safe manager for authoring bookmarks on `.vjava` script labels, supporting categorization, notes, lookup, category filtering, and atomic JSON persistence via Gson.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LabelBookmarkManager()` | Creates an empty `LabelBookmarkManager`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `LabelBookmarkManager.LabelBookmark addOrUpdate(String label, String category, String note)` | Adds a new bookmark or updates an existing bookmark for `label`. | `label`: target `.vjava` label name (must not be `null` or blank)<br>`category`: bookmark category (must not be `null` or blank)<br>`note`: authoring note (must not be `null`; may be empty) | the stored immutable `LabelBookmark` | – |
| `boolean remove(String label)` | Removes the bookmark associated with `label`, if present. | `label`: label name to remove (must not be `null`) | `true` if a bookmark existed and was removed, `false` otherwise | – |
| `Optional<LabelBookmarkManager.LabelBookmark> find(String label)` | Looks up a bookmark by label name. | `label`: label name to look up (must not be `null`) | `Optional` containing the bookmark if present | – |
| `List<LabelBookmarkManager.LabelBookmark> listAll()` | Returns an unmodifiable snapshot list of all stored bookmarks in insertion order. | – | unmodifiable list of all `LabelBookmark` entries | – |
| `List<LabelBookmarkManager.LabelBookmark> filterByCategory(String category)` | Returns an unmodifiable list of bookmarks matching `category` (case-insensitive). | `category`: category filter string (must not be `null` or blank) | unmodifiable list of matching `LabelBookmark` entries | – |
| `void save(Path targetFile)` | Atomically serializes all bookmarks to `targetFile` in JSON format, creating parent directories if needed. | `targetFile`: destination JSON file path (must not be `null`) | – | `IOException`: if directory creation, serialization, or atomic file move fails |
| `static LabelBookmarkManager load(Path sourceFile)` | Loads bookmarks from a JSON file previously written by `save(Path)`. | `sourceFile`: source JSON file path (must not be `null`) | populated `LabelBookmarkManager` | `IOException`: if the file does not exist, cannot be read, or contains invalid JSON |

## `LabelBookmarkManager.LabelBookmark`

```text
static final record LabelBookmarkManager.LabelBookmark
```

Immutable bookmark attached to a `.vjava` script label.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | target `.vjava` label name (must not be `null` or blank) |
| `category` | `String` | bookmark category tag (must not be `null` or blank) |
| `note` | `String` | authoring note text (must not be `null`; may be empty) |
| `createdAt` | `Instant` | UTC creation/update timestamp (defaults to `Instant#now()` if `null`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LabelBookmark(String label, String category, String note, Instant createdAt)` | Validates and normalizes bookmark fields. | `label`<br>`category`<br>`note`<br>`createdAt` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `String category()` | – | – | – | – |
| `String note()` | – | – | – | – |
| `Instant createdAt()` | – | – | – | – |

## `LabelEditHints`

```text
final class LabelEditHints
```

Weiche Belegungshinweise für Labels (`#1353`): Wer ein Label gerade bearbeitet, wird allen Beobachtern sofort gemeldet, bevor ein zweiter Autor dieselbe Szene umschreibt. Die Hinweise sperren nichts; sie sind nur Badges. Die Übertragung im Team-Netzwerk liegt außerhalb dieser Klasse, der Kern ist synchron und ohne Wartezeit.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LabelEditHints()` | Erzeugt einen Hinweis-Dienst ohne Belegungen und Beobachter. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void subscribe(Consumer<LabelEditHints.Hint> listener)` | Meldet einen Beobachter an. Er erhält jede Belegungsänderung. | `listener`: Empfänger | – | – |
| `Optional<String> claim(String label, String user)` | Belegt ein Label. Eine bestehende Belegung durch einen anderen Autor bleibt bestehen; der Hinweis zeigt, dass beide bearbeiten. | `label`: Labelname<br>`user`: Autor | bisheriger Halter, wenn ein anderer Autor das Label schon hielt | – |
| `void release(String label, String user)` | Gibt ein Label frei, sofern `user` es hält. | `label`: Labelname<br>`user`: Autor | – | – |
| `Optional<String> holder(String label)` | Liefert den aktuellen Halter eines Labels. | `label`: Labelname | Halter oder leer | – |

## `LabelEditHints.Hint`

```text
static final record LabelEditHints.Hint
```

Belegungsänderung eines Labels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Labelname |
| `user` | `String` | Autor |
| `claimed` | `boolean` | `true` bei Übernahme, `false` bei Freigabe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hint(String label, String user, boolean claimed)` | – | `label`<br>`user`<br>`claimed` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `String user()` | – | – | – | – |
| `boolean claimed()` | – | – | – | – |

## `LanguageChangelog`

```text
final class LanguageChangelog
```

Erzeugt einen Änderungsbericht zwischen zwei Sprachversionen aus Grammatik- und API-Diffs (`#5396`). Ein `Snapshot` hält je Sprachversion die Schlüsselwörter der Grammatik und die API-Symbole. Der Bericht vergleicht beide Mengen und listet Hinzugefügtes und Entferntes sortiert als Markdown. Jedes neue Schlüsselwort oder Symbol im neuen Snapshot erscheint damit automatisch im Changelog.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String markdown(LanguageChangelog.Snapshot from, LanguageChangelog.Snapshot to)` | Erzeugt den Änderungsbericht von `from` nach `to`. | `from`: Ausgangsversion<br>`to`: Zielversion | Markdown-Bericht; ohne Unterschiede ein Hinweis darauf | – |

## `LanguageChangelog.Snapshot`

```text
static final record LanguageChangelog.Snapshot
```

Stand einer Sprachversion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `version` | `String` | Versionsbezeichnung, z. B. `1.1.0` |
| `keywords` | `Set<String>` | Schlüsselwörter der Grammatik |
| `apiSymbols` | `Set<String>` | API-Symbole (z. B. vollqualifizierte Namen) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snapshot(String version, Set<String> keywords, Set<String> apiSymbols)` | Validiert und kopiert die Mengen unveränderlich. | `version`: Versionsbezeichnung<br>`keywords`: Schlüsselwörter<br>`apiSymbols`: API-Symbole | `NullPointerException`: bei `null`-Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String version()` | – | – | – | – |
| `Set<String> keywords()` | – | – | – | – |
| `Set<String> apiSymbols()` | – | – | – | – |

## `LegacyEditorPackages`

```text
final class LegacyEditorPackages
```

Erzeugt das Emacs-Paket `vjava-mode.el` (`eglot` und `lsp-mode`) und das LSP-Paket für Sublime Text (`#5352`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, String> files(List<String> command)` | Erzeugt alle Dateien. | `command`: Startbefehl des Sprachservers, z. B. `EditorConfigsBundle#serverCommand(Path)` | Inhalte je relativem Pfad | – |
| `static void write(Path target, List<String> command)` | Schreibt die Dateien von `files(List)` unter ein Verzeichnis. | `target`: Zielverzeichnis<br>`command`: Startbefehl des Sprachservers | – | `IOException`: bei Schreibfehlern |

## `LicenseHeaderLint`

```text
final class LicenseHeaderLint implements VJavaLintEngine.LintRule
```

Lint-Regel für Lizenzköpfe in `.vjava`-Dateien mit `--fix` (`#5392`). Der Kopf steht als reiner Text (ohne Kommentarzeichen) in `{@value #HEADER_FILE}` im Projektwurzelverzeichnis oder in der mit `--header` angegebenen Datei. Eine Datei hat den Kopf, wenn ihre ersten Zeilen (nach einem BOM) Kommentare (`//` oder `#`) mit genau diesem Text sind. Ergänzt wird der Kopf als `//`-Block mit folgender Leerzeile; BOM, Zeilenenden und der übrige Inhalt bleiben erhalten. Aufruf: `LicenseHeaderLint [--fix] [--header <datei>] <projekt>`; Exit-Codes: `0` ok, `1` Köpfe fehlen, `2` Fehler.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HEADER_FILE` | `String` | `".vjava-license-header"` | Dateiname des Kopftexts im Projekt. |
| `RULE_ID` | `String` | `"license-header"` | Regelkennung. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LicenseHeaderLint(List<String> header)` | Erzeugt die Regel. | `header`: Kopfzeilen ohne Kommentarzeichen | `IllegalArgumentException`: wenn der Kopf leer ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean hasHeader(String source)` | Prüft, ob der Quelltext mit dem Kopf beginnt. | `source`: Quelltext | `true`, wenn der Kopf vorhanden ist | – |
| `String addHeader(String source)` | Ergänzt den Kopf, falls er fehlt. | `source`: Quelltext | Quelltext mit Kopf; unverändert, wenn er schon vorhanden ist | – |
| `List<VJavaDiagnostic> check(Path projectRoot)` | – | `projectRoot` | – | – |
| `List<Path> affected(Path projectRoot)` | Liefert alle Skripte ohne Kopf. | `projectRoot`: Projektwurzel | sortierte Dateien | `IOException`: bei Lesefehlern (auch bei Dateien, die kein UTF-8 sind) |
| `List<Path> fix(Path projectRoot)` | Ergänzt den Kopf in allen betroffenen Skripten. | `projectRoot`: Projektwurzel | geänderte Dateien | `IOException`: bei Lese- oder Schreibfehlern |
| `static int run(String[] args, PrintStream out, PrintStream err)` | Kommandozeilenlauf ohne `System.exit`. | `args`: Argumente<br>`out`: Standardausgabe<br>`err`: Fehlerausgabe | Exit-Code | – |
| `static void main(String[] args)` | Einstiegspunkt. | `args`: Argumente | – | – |

## `LightmapUvGenerator`

```text
final class LightmapUvGenerator
```

Automatischer Lightmap-UV-Unwrapper (`#4644`): erzeugt ein zweites, überlappungsfreies UV-Set für ein Dreiecksnetz. Ablauf: (1) Dreiecke werden per Region-Growing über Kantenadjazenz zu Charts zusammengefasst, solange die Normale eines Dreiecks höchstens `Config#maxNormalAngleDegrees()` von der Normale des Start-Dreiecks und der mittleren Chart-Normale abweicht. (2) Jedes Chart wird planar entlang seiner mittleren Normale projiziert und flächentreu skaliert (Weltfläche = UV-Fläche), sodass alle Charts dieselbe mittlere Texeldichte erhalten (Texel-Dichte-Ausgleich). Faltet sich ein projiziertes Chart selbst über, wird es mit halbem Winkelkriterium neu zerlegt. (3) Jedes Chart wird auf sein flächenminimales umschließendes Rechteck gedreht. (4) Die Rechtecke werden mit MaxRects (90°-Drehung erlaubt) und einem festen Gutter von `Config#paddingTexels()` Texeln zwischen Charts und zum Atlasrand gepackt; die größte Texeldichte, bei der alles in den Atlas `Config#maxAtlasSize()`² passt, wird per Bisektion gesucht. (5) Der Atlas wird auf ein rechteckiges Minimum zugeschnitten (Breite und Höhe Vielfache von 4 wegen BC7-Blöcken). Der Algorithmus arbeitet rein in Java auf der CPU. Nicht in der Studio-Oberfläche verdrahtet; die Auslastung ist die Summe der tatsächlichen UV-Dreiecksflächen geteilt durch die Atlasfläche (nicht die der Chart-Rechtecke).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static LightmapUvGenerator.Result unwrap(LightmapUvGenerator.Mesh mesh, LightmapUvGenerator.Config config)` | Berechnet das Lightmap-UV-Set. Der Unwrap wird für mehrere Normalenwinkel (`max`, `0,75·max`, `0,55·max`, `0,4·max`) parallel berechnet; zurückgegeben wird das Ergebnis mit der größten Auslastung (bei Gleichstand der größere Winkel). Jedes Ergebnis hält den Winkel `max` ein. | `mesh`: Eingabenetz (keine entarteten Dreiecke)<br>`config`: Parameter | Ergebnis mit neuem Vertexpuffer, Indizes, UV-Set und Kennzahlen | `IllegalArgumentException`: bei entarteten Dreiecken, leerem Netz oder zu kleinem Atlas |

## `LightmapUvGenerator.Chart`

```text
static final record LightmapUvGenerator.Chart
```

Ein Chart im Atlas.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Chart-Nummer |
| `triangles` | `int[]` | Dreiecke des Eingabenetzes |
| `x` | `double` | linke Kante des Chart-Rechtecks in Texeln (ohne Gutter) |
| `y` | `double` | obere Kante in Texeln |
| `width` | `double` | Breite in Texeln |
| `height` | `double` | Höhe in Texeln |
| `rotation` | `int` | Drehung des Charts im Atlas in 90°-Schritten (`0..3`) |
| `worldArea` | `double` | Fläche im Weltraum |
| `uvAreaTexels` | `double` | Fläche im Atlas in Texeln² |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Chart(int id, int[] triangles, double x, double y, double width, double height, int rotation, double worldArea, double uvAreaTexels)` | – | `id`<br>`triangles`<br>`x`<br>`y`<br>`width`<br>`height`<br>`rotation`<br>`worldArea`<br>`uvAreaTexels` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `int[] triangles()` | – | – | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double width()` | – | – | – | – |
| `double height()` | – | – | – | – |
| `int rotation()` | – | – | – | – |
| `double worldArea()` | – | – | – | – |
| `double uvAreaTexels()` | – | – | – | – |
