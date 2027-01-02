# `de.swfdtf.tools`: SecretScanner.Finding bis StudioAuthoringToolkit.AudioPeakDiagnostic

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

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

## `SpeakerGlossary`

```text
final class SpeakerGlossary
```

Sprecherliste für Übersetzung und Synchron mit Lese- oder IPA-Hinweis (`#2788`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String csv(VJavaAst.ProjectAst project)` | Erzeugt eine CSV-Liste. | `project`: Projekt | Zeilen `id,name,reading` | – |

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

## `StandaloneBuilder.ExportProfile`

```text
static final enum StandaloneBuilder.ExportProfile
```

Target export profile for Standalone packaging (`#0126`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WINDOWS` | Windows desktop distribution profile. |
| `MACOS` | macOS desktop distribution profile requiring `-XstartOnFirstThread`. |
| `LINUX` | Linux desktop distribution profile. |
| `DEBUG` | Diagnostic debug profile enabling assertions and verbose logging. |
| `RELEASE` | Optimized release profile. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StandaloneBuilder.ExportProfile[] values()` | – | – | – | – |
| `static StandaloneBuilder.ExportProfile valueOf(String name)` | – | `name` | – | – |
| `String id()` | Returns the export profile identifier. | – | profile identifier | – |
| `List<String> jvmOptions()` | Returns the configured JVM flags for this profile. | – | immutable JVM flags configured for this profile | – |
| `String primaryLauncher()` | Returns the primary launcher filename for this profile. | – | primary launcher filename | – |

## `StandaloneBuilder.JarOptions`

```text
static final record StandaloneBuilder.JarOptions
```

Options of the JAR export (`-Pexport=jar`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `obfuscate` | `boolean` | rename classes and strip debug information |
| `encryptStrings` | `boolean` | store script texts encrypted |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `JarOptions(boolean obfuscate, boolean encryptStrings)` | – | `obfuscate`<br>`encryptStrings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean obfuscate()` | – | – | – | – |
| `boolean encryptStrings()` | – | – | – | – |

## `StartupConfigLoader`

```text
final class StartupConfigLoader
```

Liest den `startup:`-Block der `main.vjava` (`#5621d`) und installiert den `StartupScreen` an der `EngineApplication`. Es wird nur die `main.vjava` geparst (nicht das ganze Projekt), damit der Startbildschirm im ersten Frame stehen kann, bevor das Projekt geladen ist. Fehler im Block werden protokolliert; dann gelten die Standardwerte.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAIN_SCRIPT` | `String` | `"main.vjava"` | Name der Hauptskriptdatei im Projektstamm. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StartupConfig defaultsFor(boolean studio, String projectTitle)` | Liefert die Standardkonfiguration: im Studio `KAGAYAKI / Studio`, sonst der Projekttitel. | `studio`: `true` im Studio-Modus<br>`projectTitle`: Projekttitel (darf `null` sein) | Standardwerte | – |
| `static StartupConfig fromScript(StartupConfig base, Path scriptPath, String scriptSource)` | Parst `scriptSource` und überlagert `base` mit dem enthaltenen `startup:`-Block. | `base`: Ausgangswerte<br>`scriptPath`: Pfad für Fehlermeldungen<br>`scriptSource`: Quelltext der `main.vjava` | Konfiguration inklusive `startup:`-Block | `IllegalArgumentException`: bei ungültigen `startup`-Werten<br>`VJavaParseException`: bei Syntaxfehlern |
| `static StartupConfig load(StartupConfig base, Path projectDir, ResourceProvider provider)` | Lädt die Konfiguration eines Projekts aus `main.vjava` (Verzeichnis oder `.vpak`). | `base`: Ausgangswerte<br>`projectDir`: Projektverzeichnis (darf `null` sein)<br>`provider`: Ressourcenanbieter eines `.vpak` (darf `null` sein) | Konfiguration; `base`, wenn keine `main.vjava` existiert | `IOException`: bei Lesefehlern |
| `static Optional<StartupScreen> install(EngineApplication app, EngineConfig config)` | Erzeugt aus der Konfiguration der Anwendung den Startbildschirm und setzt ihn in `app` (außer im Headless-Betrieb oder bei `startup.enabled = false`). | `app`: noch nicht initialisierte Anwendung<br>`config`: Engine-Konfiguration | installierter Startbildschirm oder leer | – |

## `StartupScreen`

```text
final class StartupScreen implements StartupOverlay
```

Startbildschirm im Apple-Stil für Studio und Standalone (`#5621d`, Leitlinie `docs/APPLE_STIL_LEITLINIE.md`). Bewegung: Die Einblendung ist eine unterbrechbare Feder (`ResponseSpring`, Dämpfung 1,0, Reaktionszeit `{@value #APPEAR_RESPONSE_SECONDS}` s) statt einer festen Dauer. Sie startet bei `INITIAL_PRESENCE`, damit bereits der erste gerenderte Frame Hintergrund und Titel zeigt. Das Ausblenden (`skip()` oder Ende der Mindestdauer) startet immer vom aktuellen Wert und übernimmt die aktuelle Geschwindigkeit. Es gibt keine Eingabesperre. Im Reduced-Motion-Modus gibt es nur ein lineares Cross-Fade von `{@value #REDUCED_FADE_SECONDS}` s ohne Skalierung, Versatz, Unschärfe oder Überschwingen. Zeit: Die Mindestdauer gilt ab Fenstererzeugung und umfasst die Ausblendung. Die Ausblendung dauert höchstens `{@value #DISMISS_SECONDS}` s (und nie länger als die Mindestdauer) und beginnt, sobald das Laden fertig und die Mindestdauer abzüglich der Ausblendung erreicht ist. Der Startbildschirm endet damit spätestens bei `max(Ladeende + Ausblendung, Mindestdauer)`, verlängert den Start also um höchstens die Mindestdauer. Material und Typografie: Eine transluzente Karte (halbtransparente Füllung, helle Oberkante) trägt den Inhalt; die Laufweite der Schrift hängt von der Größe ab (`trackingEm(float)`), die Zeilenhöhe verhält sich umgekehrt zur Größe (`lineHeight(float)`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `INITIAL_PRESENCE` | `double` | `0.3` | Anfangswert der Einblendung, damit der erste Frame sichtbaren Inhalt hat. |
| `APPEAR_RESPONSE_SECONDS` | `double` | `0.45` | Reaktionszeit der Einblendungsfeder in Sekunden. |
| `COVER_RESPONSE_SECONDS` | `double` | `0.3` | Reaktionszeit der Hintergrundfeder in Sekunden. |
| `DISMISS_SECONDS` | `double` | `0.35` | Obergrenze der Ausblendedauer in Sekunden. |
| `REDUCED_FADE_SECONDS` | `double` | `0.2` | Dauer des Reduced-Motion-Cross-Fades in Sekunden (volle Skala 0 bis 1). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StartupScreen(StartupConfig config)` | Erzeugt einen Startbildschirm; Reduced Motion folgt der Systemeinstellung (`systemPrefersReducedMotion()`). | `config`: Konfiguration | – |
| `StartupScreen(StartupConfig config, BooleanSupplier systemReducedMotion, boolean reduceTransparency)` | Erzeugt einen Startbildschirm mit eingespeister Systemeinstellung. | `config`: Konfiguration<br>`systemReducedMotion`: Quelle der Systemeinstellung (nur bei `StartupConfig.ReducedMotion#AUTO`)<br>`reduceTransparency`: `true` für deckende statt transluzente Flächen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean systemPrefersReducedMotion()` | Liest die Systemeinstellung „Bewegung reduzieren“ aus der Property `kagayaki.reducedMotion` bzw. der Umgebungsvariable `KAGAYAKI_REDUCED_MOTION` (`true`/`1`). | – | `true`, wenn Bewegung reduziert werden soll | – |
| `static float trackingEm(float sizePx)` | Laufweite in `em` abhängig von der Schriftgröße: kleine Schrift leicht weiter (+0,06 em bei 11 px), Fließtext nahe 0 (17 px), große Schrift enger (-0,022 em ab 40 px), dazwischen linear. | `sizePx`: Schriftgröße in logischen Pixeln | Laufweite in em | – |
| `static float lineHeight(float sizePx)` | Zeilenhöhe als Vielfaches der Schriftgröße, umgekehrt zur Größe: eng bei Überschriften (1,1 ab 48 px), locker im Fließtext (1,45 bis 15 px), dazwischen linear. | `sizePx`: Schriftgröße in logischen Pixeln | Zeilenhöhen-Faktor | – |
| `StartupConfig config()` | Liefert die verwendete Konfiguration. | – | Konfiguration | – |
| `boolean isReducedMotion()` | Liefert, ob der Reduced-Motion-Modus (nur Cross-Fade) aktiv ist. | – | `true` im Cross-Fade-Modus | – |
| `double appearValue()` | Liefert den aktuell angezeigten Wert der Einblendung in `[0, 1]`. | – | Einblendungswert | – |
| `double appearVelocity()` | Liefert die aktuelle Geschwindigkeit der Einblendung (Einheiten pro Sekunde, 0 bei Reduced Motion). | – | Geschwindigkeit | – |
| `double elapsedSeconds()` | Liefert die seit der Fenstererzeugung verstrichene Zeit des Startbildschirms. | – | Sekunden | – |
| `boolean isDismissing()` | Liefert, ob die Ausblendung begonnen hat. | – | `true` während und nach der Ausblendung | – |
| `double dismissSeconds()` | Liefert die Dauer der Ausblendung: `min(0,35 s bzw. 0,2 s bei Reduced Motion, Mindestdauer)`. | – | Sekunden | – |
| `boolean isActive()` | – | – | – | – |
| `void reportProgress(float fraction)` | – | `fraction` | – | – |
| `void markLoadingComplete()` | – | – | – | – |
| `void skip()` | Überspringt den Rest der Mindestdauer: Die Ausblendung beginnt sofort (sobald das Laden fertig ist), mitten in der Einblendung vom aktuellen Wert und mit der aktuellen Geschwindigkeit. | – | – | – |
| `void update(double dtSeconds, InputManager input)` | – | `dtSeconds`<br>`input` | – | – |
| `StartupScreen.StartupFrame frame(float logicalHeight)` | Berechnet den aktuellen Frame-Zustand ohne GL-Zugriff. | `logicalHeight`: logische Höhe der Zeichenfläche in Pixeln (Typografie skaliert damit) | Frame-Zustand | – |
| `void render(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textures)` | – | `pipeline`<br>`fontManager`<br>`textures` | – | – |

## `StartupScreen.StartupFrame`

```text
static final record StartupScreen.StartupFrame
```

Zustand eines Frames ohne Zeichenaufrufe, getrennt von der GL-Ausgabe prüfbar.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `backgroundColorHex` | `String` | Hintergrundfarbe (bei Bildhintergrund die Ersatzfarbe) |
| `backgroundImage` | `String` | Bildpfad oder leer |
| `coverAlpha` | `float` | Deckkraft des Hintergrunds in `[0, 1]` |
| `contentAlpha` | `float` | Deckkraft von Karte, Logo und Texten in `[0, 1]` |
| `contentScale` | `float` | Skalierung des Inhalts (`1` im Ruhezustand und bei Reduced Motion) |
| `contentOffsetY` | `float` | vertikaler Versatz des Inhalts in logischen Pixeln (0 bei Reduced Motion) |
| `blurRadius` | `float` | Unschärferadius des Inhalts in logischen Pixeln (0 bei Reduced Motion) |
| `reducedMotion` | `boolean` | `true` im Cross-Fade-Modus |
| `reduceTransparency` | `boolean` | `true`: deckende Karte statt Transluzenz |
| `logo` | `String` | Logo-Pfad oder leer |
| `title` | `String` | Titel |
| `subtitle` | `String` | Untertitel |
| `titleSize` | `float` | Titelschriftgröße in logischen Pixeln |
| `titleTrackingPx` | `float` | Titel-Laufweite in logischen Pixeln je Zeichen |
| `titleLineHeight` | `float` | Titel-Zeilenhöhe als Vielfaches der Schriftgröße |
| `subtitleSize` | `float` | Untertitelschriftgröße in logischen Pixeln |
| `subtitleTrackingPx` | `float` | Untertitel-Laufweite in logischen Pixeln je Zeichen |
| `subtitleLineHeight` | `float` | Untertitel-Zeilenhöhe als Vielfaches der Schriftgröße |
| `showProgress` | `boolean` | Ladebalken sichtbar |
| `progress` | `float` | angezeigter Fortschritt in `[0, 1]` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StartupFrame(String backgroundColorHex, String backgroundImage, float coverAlpha, float contentAlpha, float contentScale, float contentOffsetY, float blurRadius, boolean reducedMotion, boolean reduceTransparency, String logo, String title, String subtitle, float titleSize, float titleTrackingPx, float titleLineHeight, float subtitleSize, float subtitleTrackingPx, float subtitleLineHeight, boolean showProgress, float progress)` | – | `backgroundColorHex`<br>`backgroundImage`<br>`coverAlpha`<br>`contentAlpha`<br>`contentScale`<br>`contentOffsetY`<br>`blurRadius`<br>`reducedMotion`<br>`reduceTransparency`<br>`logo`<br>`title`<br>`subtitle`<br>`titleSize`<br>`titleTrackingPx`<br>`titleLineHeight`<br>`subtitleSize`<br>`subtitleTrackingPx`<br>`subtitleLineHeight`<br>`showProgress`<br>`progress` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String backgroundColorHex()` | – | – | – | – |
| `String backgroundImage()` | – | – | – | – |
| `float coverAlpha()` | – | – | – | – |
| `float contentAlpha()` | – | – | – | – |
| `float contentScale()` | – | – | – | – |
| `float contentOffsetY()` | – | – | – | – |
| `float blurRadius()` | – | – | – | – |
| `boolean reducedMotion()` | – | – | – | – |
| `boolean reduceTransparency()` | – | – | – | – |
| `String logo()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `String subtitle()` | – | – | – | – |
| `float titleSize()` | – | – | – | – |
| `float titleTrackingPx()` | – | – | – | – |
| `float titleLineHeight()` | – | – | – | – |
| `float subtitleSize()` | – | – | – | – |
| `float subtitleTrackingPx()` | – | – | – | – |
| `float subtitleLineHeight()` | – | – | – | – |
| `boolean showProgress()` | – | – | – | – |
| `float progress()` | – | – | – | – |

## `StateSnapshotDiffService`

```text
final class StateSnapshotDiffService
```

Computes structured, deterministic diffs between two VN state variable maps or `SaveSlotData` snapshots.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StateSnapshotDiffService()` | Creates a new `StateSnapshotDiffService`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StateSnapshotDiffService.StateDiff diff(Map<String, Object> before, Map<String, Object> after)` | Computes a structural diff between two variable maps using deep equality semantics for collections, maps, and arrays. | `before`: baseline variable map (must not be `null`)<br>`after`: updated variable map (must not be `null`) | immutable `StateDiff` | – |
| `StateSnapshotDiffService.StateDiff diff(SaveSlotData before, SaveSlotData after)` | Computes the variable diff between two `SaveSlotData` snapshots. | `before`: baseline save slot snapshot (must not be `null`)<br>`after`: updated save slot snapshot (must not be `null`) | immutable `StateDiff` comparing `before.variables()` and `after.variables()` | – |

## `StateSnapshotDiffService.StateDiff`

```text
static final record StateSnapshotDiffService.StateDiff
```

Immutable diff between two state snapshots partitioned into added, removed, and modified keys.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `added` | `Map<String, Object>` | unmodifiable sorted map of keys introduced in `after` |
| `removed` | `Map<String, Object>` | unmodifiable sorted map of keys removed from `before` |
| `modified` | `Map<String, StateSnapshotDiffService.ValueChange>` | unmodifiable sorted map of keys whose values changed |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StateDiff(Map<String, Object> added, Map<String, Object> removed, Map<String, StateSnapshotDiffService.ValueChange> modified)` | Defensively copies and enforces unmodifiable sorted maps. | `added`<br>`removed`<br>`modified` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isEmpty()` | Returns `true` if no keys were added, removed, or modified. | – | `true` when there are zero differences | – |
| `int totalChanges()` | Returns the total number of changed keys across added, removed, and modified maps. | – | sum of added, removed, and modified key counts | – |
| `String formatSummary()` | Formats a deterministic, human-readable summary of all state differences. | – | formatted diff report string | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, Object> added()` | – | – | – | – |
| `Map<String, Object> removed()` | – | – | – | – |
| `Map<String, StateSnapshotDiffService.ValueChange> modified()` | – | – | – | – |

## `StateSnapshotDiffService.ValueChange`

```text
static final record StateSnapshotDiffService.ValueChange
```

Represents a value change for a key present in both compared snapshots.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `key` | `String` | variable key (must not be `null`) |
| `beforeValue` | `Object` | value in the baseline snapshot (may be `null`) |
| `afterValue` | `Object` | value in the updated snapshot (may be `null`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ValueChange(String key, Object beforeValue, Object afterValue)` | Validates that `key` is non-null. | `key`<br>`beforeValue`<br>`afterValue` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String key()` | – | – | – | – |
| `Object beforeValue()` | – | – | – | – |
| `Object afterValue()` | – | – | – | – |

## `StateWatchHistory`

```text
final class StateWatchHistory
```

Historie der Zustandsänderungen zwischen Debugger-Schritten als aufklappbarer Delta-Baum (`#1296`). Jeder Schritt speichert nur die gegenüber dem vorherigen Schritt geänderten Schlüssel; verschachtelte Maps und Schlüssel mit Punkten werden zu Teilbäumen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StateWatchHistory()` | Erzeugt eine leere Historie. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void record(int step, Map<String, Object> snapshot)` | Speichert den Zustand nach einem Debugger-Schritt. | `step`: Schrittnummer<br>`snapshot`: vollständiger Zustand | – | – |
| `StateWatchHistory.Node delta(int step)` | Delta-Baum eines Schritts. | `step`: Schrittnummer | Wurzel | `IllegalArgumentException`: bei unbekanntem Schritt |
| `String toJson(int step)` | JSON-Diff eines Schritts. | `step`: Schrittnummer | JSON-Objekt mit `added`, `modified`, `removed` | – |
| `String render(int step)` | Textdarstellung des Baums unter Beachtung zugeklappter Knoten. | `step`: Schrittnummer | eingerückte Zeilen mit Farbmarke | – |

## `StateWatchHistory.Change`

```text
static final enum StateWatchHistory.Change
```

Änderungsart mit Anzeigefarbe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ADDED` | Neu (grün). |
| `MODIFIED` | Geändert (gelb). |
| `REMOVED` | Entfernt (rot). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StateWatchHistory.Change[] values()` | – | – | – | – |
| `static StateWatchHistory.Change valueOf(String name)` | – | `name` | – | – |
| `String color()` | Anzeigefarbe. | – | Farbname | – |

## `StateWatchHistory.Node`

```text
static final class StateWatchHistory.Node
```

Knoten des Delta-Baums.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Map<String, StateWatchHistory.Node> children()` | Unterknoten. | – | Name auf Knoten | – |
| `StateWatchHistory.Change change()` | Änderungsart eines Blatts. | – | Art oder `null` bei reinen Gruppenknoten | – |
| `void setExpanded(boolean open)` | Klappt den Knoten auf oder zu. | `open`: `true` = aufgeklappt | – | – |

## `StoreCapsuleComposer`

```text
final class StoreCapsuleComposer
```

Setzt Szenen-Ebenen zu Store-Kapselgrafiken in festen Zielmaßen zusammen (`#1390`, Bildanteil). Jede Ebene wird mit einem einheitlichen Faktor für beide Achsen vergrößert, bis sie das Ziel füllt, und mittig beschnitten. So entsteht keine Verzerrung. Die Ausgabe hat exakt das angeforderte Format, etwa 616x353 oder 460x215. Die ersten Ebenen liegen unten, spätere darüber; Alpha wird per Src-over verrechnet. Projekttitel als Text sind nicht enthalten, weil hier keine Schrift-Rasterung verfügbar ist.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double coverScale(int srcWidth, int srcHeight, int dstWidth, int dstHeight)` | Gleichmäßiger Füllfaktor, mit dem eine Quelle das Ziel bedeckt (kleinster Faktor, der beide Achsen abdeckt). | `srcWidth`: Breite der Quelle<br>`srcHeight`: Höhe der Quelle<br>`dstWidth`: Zielbreite<br>`dstHeight`: Zielhöhe | Skalierungsfaktor | – |
| `static PngImageCodec.Image render(List<PngImageCodec.Image> layers, int width, int height)` | Komponiert die Ebenen in das Zielformat. | `layers`: unterste Ebene zuerst; mindestens eine<br>`width`: Zielbreite in Pixeln<br>`height`: Zielhöhe in Pixeln | fertiges RGBA-Bild mit exakt `width` x `height` | – |

## `StoreTextExporter`

```text
final class StoreTextExporter
```

Store- und Achievement-Texte aus demselben `translate`-Ablauf wie das Spiel (`#2740`): Schlüssel, die mit `store.`, `achievement.` oder `patch.` beginnen, je Sprache als JSON.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StoreTextExporter.Result export(VJavaAst.ProjectAst project, String sourceLanguage, List<String> languages, Collection<String> names)` | Exportiert und prüft. | `project`: Projekt<br>`sourceLanguage`: Sprache, deren Schlüssel gelten, z. B. `english`<br>`languages`: Zielsprachen<br>`names`: Eigennamen zusätzlich zu den Figurennamen | Dateien und Befunde | – |

## `StoreTextExporter.Result`

```text
static final record StoreTextExporter.Result
```

Ergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `json` | `Map<String, String>` | je Sprache eine Datei im Steam-Format |
| `findings` | `List<String>` | fehlende Schlüssel und veränderte Eigennamen; leer, wenn alles stimmt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(Map<String, String> json, List<String> findings)` | – | `json`<br>`findings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, String> json()` | – | – | – | – |
| `List<String> findings()` | – | – | – | – |

## `StoryDecision`

```text
final record StoryDecision
```

Eine Spielerentscheidung an einem Haltepunkt der Story (`#5408`, `#5409`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `StoryDecision.Kind` | Art der Entscheidung |
| `option` | `int` | Optionsindex bei `Kind#CHOICE`, sonst `-1` |
| `text` | `String` | Eingabetext bei `Kind#INPUT`, sonst `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StoryDecision(StoryDecision.Kind kind, int option, String text)` | – | `kind`<br>`option`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `StoryDecision.Kind kind()` | – | – | – | – |
| `int option()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `StoryDecision.Kind`

```text
static final enum StoryDecision.Kind
```

Art der Entscheidung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CHOICE` | Menüauswahl. |
| `INPUT` | Texteingabe. |
| `TIMEOUT` | Ablauf eines Menü-Zeitlimits. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StoryDecision.Kind[] values()` | – | – | – | – |
| `static StoryDecision.Kind valueOf(String name)` | – | `name` | – | – |

## `StoryFlagDependencyAnalyzer`

```text
final class StoryFlagDependencyAnalyzer
```

Statische Flag-Abhängigkeitsanalyse über alle Szenen eines Projekts (`#4244`). Schreibstellen sind die Zuweisungen aus `VJavaAst.SetVarStatement` (auch innerhalb von `set:`-Blöcken), ohne reine `default`-Deklarationen. Lesend gilt jeder Bezeichner, der in einer Quellzeile irgendeines Skripts außerhalb der Zuweisungsseite vorkommt: Bedingungen, Zuweisungs-Rechte-Seiten, Dialogtext mit Interpolation, `match`-Subjekte und eingebettete Java-Blöcke. Diese Auswertung ist bewusst überapproximierend, damit keine echte Lesestelle übersehen und kein Fehlalarm erzeugt wird. Ein Flag, das ausschließlich in Kommentarzeilen vorkommt, gilt als ungelesen. Jede Schreibstelle eines Flags, das im gesamten Projekt nie gelesen wird, löst eine Warnung `{@value #CODE_ORPHAN_FLAG}` mit Datei und Zeile der Schreibstelle aus.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CODE_ORPHAN_FLAG` | `String` | `"NAR002_ORPHAN_FLAG"` | Diagnosecode für eine Schreibstelle ohne jede Lesestelle im Projekt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<NarrativeLinter.Diagnostic> analyze(List<VJavaAst.ScriptFileAst> scripts)` | Analysiert die Skripte eines Projekts und meldet jede Schreibstelle ohne Lesestelle. | `scripts`: geparste Skripte | eine Diagnose je verwaister Schreibstelle, in Skriptreihenfolge | `UncheckedIOException`: wenn eine Skriptdatei nicht gelesen werden kann |

## `StoryGraphStructuralDiff`

```text
final class StoryGraphStructuralDiff
```

Strukturvergleich zweier Story-Graph-Snapshots (`#4249`) mit CLI. Knoten werden über ihren stabilen Schlüssel (`StoryNode#key()`) verglichen, nie über die Topologie-ID, die sich beim Hinzufügen von Knoten verschiebt. Kanten werden über die Identität `(Quellschlüssel, Art, Text)` verglichen; gleiche Identität mit anderem Ziel ist eine Umleitung. Ein Wechsel ist brechend , wenn er einen Szenenknoten betrifft, den ein Spielstand weiterhin referenziert: Gespeichert wird das aktive Label (`currentLabel`, siehe `docs/SAVE_SCHEMA.md`), also der Schlüssel eines `SceneNode`. Ein entfernter oder in der Art gewechselter Szenenknoten ist daher brechend. Hinzugefügte oder umgeleitete Kanten und entfernte Verschmelzungsknoten sind es nicht. Exitcodes der CLI: `0` ohne brechende Änderung, `1` mit mindestens einer brechenden Änderung, `2` bei Aufrufs- oder Lesefehlern.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_SNAPSHOT_BYTES` | `long` | `16777216` | Größenlimit je Snapshot-Datei in Byte (Schutz vor übergroßen Eingaben). |
| `EXIT_COMPATIBLE` | `int` | `0` | Exitcode ohne brechende Änderung. |
| `EXIT_BREAKING` | `int` | `1` | Exitcode mit brechender Änderung. |
| `EXIT_USAGE` | `int` | `2` | Exitcode bei Aufrufs- oder Lesefehlern. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StoryGraphStructuralDiff.Result compare(StoryGraph before, StoryGraph after)` | Vergleicht zwei Snapshots. | `before`: Snapshot vor der Änderung<br>`after`: Snapshot nach der Änderung | Ergebnis mit allen Änderungen | – |
| `static int run(String[] args, PrintStream out, PrintStream err)` | CLI: vergleicht zwei `.kstg`-Dateien (`<vorher> <nachher>`) und schreibt die Änderungen. | `args`: Argumente: alte und neue Snapshot-Datei<br>`out`: Ausgabe für Änderungen und Zusammenfassung<br>`err`: Ausgabe für Aufrufs- und Lesefehler | Exitcode, siehe Klassenbeschreibung | – |
| `static void main(String[] args)` | Startpunkt für `java -cp … de.swfdtf.tools.StoryGraphStructuralDiff <vorher> <nachher>`. | `args`: alte und neue Snapshot-Datei | – | – |

## `StoryGraphStructuralDiff.Change`

```text
static final record StoryGraphStructuralDiff.Change
```

Eine einzelne Änderung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `StoryGraphStructuralDiff.ChangeKind` | Art der Änderung |
| `breaking` | `boolean` | `true`, wenn gespeicherte Stände betroffen sein können |
| `subject` | `String` | betroffener Schlüssel (Knoten) oder Kantenbeschreibung |
| `detail` | `String` | zusätzliche Angabe, z. B. das neue Ziel bei einer Umleitung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Change(StoryGraphStructuralDiff.ChangeKind kind, boolean breaking, String subject, String detail)` | Prüft die Komponenten. | `kind`<br>`breaking`<br>`subject`<br>`detail` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `StoryGraphStructuralDiff.ChangeKind kind()` | – | – | – | – |
| `boolean breaking()` | – | – | – | – |
| `String subject()` | – | – | – | – |
| `String detail()` | – | – | – | – |

## `StoryGraphStructuralDiff.ChangeKind`

```text
static final enum StoryGraphStructuralDiff.ChangeKind
```

Art einer Änderung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NODE_ADDED` | Knoten neu hinzugefügt. |
| `NODE_REMOVED` | Knoten entfernt. |
| `NODE_KIND_CHANGED` | Knoten mit gleichem Schlüssel, aber anderer Art (Szene oder Verschmelzung). |
| `EDGE_ADDED` | Kante neu hinzugefügt. |
| `EDGE_REMOVED` | Kante entfernt. |
| `EDGE_REROUTED` | Kante mit gleicher Identität, aber anderem Ziel. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StoryGraphStructuralDiff.ChangeKind[] values()` | – | – | – | – |
| `static StoryGraphStructuralDiff.ChangeKind valueOf(String name)` | – | `name` | – | – |

## `StoryGraphStructuralDiff.Result`

```text
static final record StoryGraphStructuralDiff.Result
```

Ergebnis eines Vergleichs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `changes` | `List<StoryGraphStructuralDiff.Change>` | alle Änderungen, deterministisch sortiert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(List<StoryGraphStructuralDiff.Change> changes)` | Kopiert die Änderungsliste defensiv. | `changes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean breaking()` | Gibt an, ob eine brechende Änderung vorliegt. | – | `true` bei mindestens einer brechenden Änderung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<StoryGraphStructuralDiff.Change> changes()` | – | – | – | – |

## `StoryGuardSatisfiability`

```text
final class StoryGuardSatisfiability
```

Statischer Erfüllbarkeitsprüfer für `ConditionGuard`-Ausdrücke an `ChoiceEdge`-Kanten (`#4229`). Der Prüfer nimmt an, dass jede Variable (`GuardExpr.Ref`) einen booleschen Wert hat, und probiert alle Belegungen durch. Ausdrücke mit Zahlen, Zeichenketten, Aufrufen, Feldzugriffen oder `GuardExpr.Raw` werden mit dem Wert unbekannt ausgewertet. Eine Kante gilt nur dann als unerfüllbar (`{@value #CODE_UNSAT}`), wenn jede Belegung sicher `false` ergibt. Dadurch gibt es keine falschen Meldungen für unbekannte Konstrukte. Geprüft werden nur Kanten, deren Quellknoten vom Startknoten erreichbar ist. Eine Pfadkonjunktion über mehrere Kanten wird nicht modelliert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CODE_UNSAT` | `String` | `"NAR004_UNSAT_GUARD"` | Diagnosecode für eine unerfüllbare Bedingung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<StoryReachabilityAnalyzer.Diagnostic> analyze(StoryGraph graph, String entryKey)` | Prüft alle Kanten mit Bedingung, deren Quelle vom Startknoten aus erreichbar ist. | `graph`: Graph<br>`entryKey`: Schlüssel des Startknotens | je unerfüllbarer Kante eine Diagnose, sortiert nach Kanten-ID | – |
| `static boolean isUnsatisfiable(ConditionGuard guard)` | Prüft, ob ein Ausdruck unter keiner booleschen Belegung wahr sein kann. | `guard`: Bedingung | `true`, wenn sicher unerfüllbar; `false` bei Erfüllbarkeit oder Unbekanntem | – |

## `StoryPathSampler`

```text
final class StoryPathSampler
```

Monte-Carlo-Analyse einer Story (`#5408`): spielt das Projekt viele Male mit gleichverteilt zufälligen Menüentscheidungen in der echten `ScriptRuntime` und schätzt End-Häufigkeiten und Pfadlängen. Flags und Bedingungen wirken wie im Spiel. Für die ersten `{@value #QUASI_DIMENSIONS}` Entscheidungen kommt eine zufällig verschobene Halton-Folge zum Einsatz (randomisiertes Quasi-Monte-Carlo, deutlich kleinerer Schätzfehler als unabhängige Ziehungen), danach Pseudozufall. Ein „Ende“ ist das Label, in dem die Story endet. Eingaben erhalten den Vorgabewert, Zeitlimits laufen nicht ab.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `QUASI_DIMENSIONS` | `int` | `16` | Anzahl der Entscheidungen mit Halton-Folge. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StoryPathSampler(VJavaAst.ProjectAst project, String entryLabel)` | Erzeugt den Sampler. | `project`: geladenes Projekt<br>`entryLabel`: Startlabel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StoryPathSampler.Report sample(int samples, long seed)` | Zieht Stichproben. | `samples`: Anzahl Durchläufe (mindestens 1)<br>`seed`: Startwert; gleiche Werte liefern gleiche Ergebnisse | Schätzung | – |

## `StoryPathSampler.Report`

```text
static final record StoryPathSampler.Report
```

Schätzung aus einer Stichprobe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `samples` | `int` | Anzahl gespielter Durchläufe |
| `endFrequencies` | `Map<String, Double>` | End-Label auf relative Häufigkeit |
| `meanDecisions` | `double` | mittlere Zahl der Entscheidungen |
| `meanSteps` | `double` | mittlere Zahl gezeigter Dialoge, Menüs und Eingaben |
| `maxSteps` | `int` | längster Pfad in Schritten |
| `unfinished` | `int` | Durchläufe, die das Entscheidungslimit erreichten (in keiner Häufigkeit enthalten) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(int samples, Map<String, Double> endFrequencies, double meanDecisions, double meanSteps, int maxSteps, int unfinished)` | – | `samples`<br>`endFrequencies`<br>`meanDecisions`<br>`meanSteps`<br>`maxSteps`<br>`unfinished` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int samples()` | – | – | – | – |
| `Map<String, Double> endFrequencies()` | – | – | – | – |
| `double meanDecisions()` | – | – | – | – |
| `double meanSteps()` | – | – | – | – |
| `int maxSteps()` | – | – | – | – |
| `int unfinished()` | – | – | – | – |

## `StoryPlaythroughFuzzer`

```text
final class StoryPlaythroughFuzzer
```

Deterministischer, grafikfreier Story-Fuzzer (`#4251`). Simuliert Playthroughs über einen `StoryGraph`: Ausgehend vom Einstiegsknoten wird pro Schritt eine ausgehende Kante gewählt, bis ein Ende (Knoten ohne Ausgang) oder das Schrittlimit erreicht ist. Jeder Playthrough hat einen eigenen, aus Startseed und Laufnummer abgeleiteten Zufallsstrom, daher ist der Bericht für gleiche Eingaben identisch. Jeder Lauf wird vollständig abgefangen; Fehler zählen als `failures`. Zwei Strategien: `Strategy#MONTE_CARLO` wählt gleichverteilt, `Strategy#COVERAGE_GUIDED` bevorzugt die bisher seltenste Kante und bricht Gleichstände zufällig.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StoryPlaythroughFuzzer.Report fuzz(StoryGraph graph, String entryKey, StoryPlaythroughFuzzer.Options options)` | Simuliert Playthroughs über den Graphen. | `graph`: Story-Graph<br>`entryKey`: Schlüssel des Einstiegsknotens<br>`options`: Parameter | Bericht | `IllegalArgumentException`: wenn der Einstiegsknoten fehlt |

## `StoryPlaythroughFuzzer.Options`

```text
static final record StoryPlaythroughFuzzer.Options
```

Parameter eines Fuzz-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `seed` | `long` | Startseed; gleiche Werte liefern gleiche Berichte |
| `playthroughs` | `int` | Anzahl simulierter Playthroughs (positiv) |
| `maxSteps` | `int` | Schrittlimit je Playthrough (positiv) |
| `strategy` | `StoryPlaythroughFuzzer.Strategy` | Auswahlstrategie |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Options(long seed, int playthroughs, int maxSteps, StoryPlaythroughFuzzer.Strategy strategy)` | Prüft die Parameter. | `seed`<br>`playthroughs`<br>`maxSteps`<br>`strategy` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long seed()` | – | – | – | – |
| `int playthroughs()` | – | – | – | – |
| `int maxSteps()` | – | – | – | – |
| `StoryPlaythroughFuzzer.Strategy strategy()` | – | – | – | – |

## `StoryPlaythroughFuzzer.Report`

```text
static final record StoryPlaythroughFuzzer.Report
```

Ergebnis eines Fuzz-Laufs. Enthält keine Laufzeitwerte, damit der Bericht reproduzierbar bleibt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `playthroughs` | `int` | simulierte Playthroughs |
| `completed` | `int` | Läufe, die ein Ende erreichten |
| `capped` | `int` | Läufe, die das Schrittlimit erreichten |
| `failures` | `int` | Läufe, die mit einem Fehler abbrachen |
| `firstFailure` | `String` | Beschreibung des ersten Fehlers oder leer |
| `steps` | `long` | Summe aller Schritte |
| `nodesVisited` | `int` | besuchte Knoten |
| `nodeCount` | `int` | Knoten im Graphen |
| `edgesVisited` | `int` | besuchte Kanten |
| `edgeCount` | `int` | Kanten im Graphen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(int playthroughs, int completed, int capped, int failures, String firstFailure, long steps, int nodesVisited, int nodeCount, int edgesVisited, int edgeCount)` | Setzt leeren Fehlertext als Standard. | `playthroughs`<br>`completed`<br>`capped`<br>`failures`<br>`firstFailure`<br>`steps`<br>`nodesVisited`<br>`nodeCount`<br>`edgesVisited`<br>`edgeCount` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int playthroughs()` | – | – | – | – |
| `int completed()` | – | – | – | – |
| `int capped()` | – | – | – | – |
| `int failures()` | – | – | – | – |
| `String firstFailure()` | – | – | – | – |
| `long steps()` | – | – | – | – |
| `int nodesVisited()` | – | – | – | – |
| `int nodeCount()` | – | – | – | – |
| `int edgesVisited()` | – | – | – | – |
| `int edgeCount()` | – | – | – | – |

## `StoryPlaythroughFuzzer.Strategy`

```text
static final enum StoryPlaythroughFuzzer.Strategy
```

Auswahlstrategie für ausgehende Kanten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MONTE_CARLO` | Gleichverteilte Zufallswahl unter den ausgehenden Kanten. |
| `COVERAGE_GUIDED` | Bevorzugt die bisher am seltensten besuchte Kante (Coverage-Guided). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StoryPlaythroughFuzzer.Strategy[] values()` | – | – | – | – |
| `static StoryPlaythroughFuzzer.Strategy valueOf(String name)` | – | `name` | – | – |

## `StoryReachabilityAnalyzer`

```text
final class StoryReachabilityAnalyzer
```

Erkennt unerreichbare Szenen, unbeabsichtigte Sackgassen und Fallen in einem `StoryGraph` (`#4228`). Die Analyse läuft per Breitensuche ab dem Startknoten (erreichbare Knoten) und per iterativem Tarjan-SCC-Verfahren (Zyklen ohne Ausgang). Diagnosen: • `{@value #CODE_UNREACHABLE}`: Ein vom Startknoten nicht erreichbarer, in sich zusammenhängender Teilgraph. Es wird eine Diagnose je Teilgraph gemeldet (ungerichteter Zusammenhang), nicht je Knoten. • `{@value #CODE_DEAD_END}`: Erreichbarer Knoten ohne ausgehende Kante, der kein Ending ist. • `{@value #CODE_TRAP}`: Erreichbare Zyklen-Komponente ohne Ausgang und ohne Ending. Ending-Konvention: vJava kennt kein eigenes Ending-Tag. Ein Ending ist eine `SceneNode`, deren Label mit `{@value #ENDING_PREFIX}` beginnt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CODE_UNREACHABLE` | `String` | `"NAR001"` | Diagnosecode für unerreichbare Teilgraphen. |
| `CODE_DEAD_END` | `String` | `"NAR002"` | Diagnosecode für erreichbare Sackgassen ohne Ending. |
| `CODE_TRAP` | `String` | `"NAR003"` | Diagnosecode für erreichbare Fallen (Zyklus ohne Ausgang und ohne Ending). |
| `ENDING_PREFIX` | `String` | `"ending"` | Label-Präfix, das ein Ending kennzeichnet. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<StoryReachabilityAnalyzer.Diagnostic> analyze(StoryGraph graph, String entryKey)` | Analysiert den Graphen ab dem Startknoten. | `graph`: zu prüfender Graph<br>`entryKey`: Schlüssel des Startknotens | Diagnosen, sortiert nach Code und Knotenschlüssel | `IllegalArgumentException`: wenn der Startknoten nicht existiert |

## `StoryReachabilityAnalyzer.Diagnostic`

```text
static final record StoryReachabilityAnalyzer.Diagnostic
```

Eine Diagnose der Erreichbarkeitsanalyse.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `String` | Diagnosecode, z. B. `{@value #CODE_UNREACHABLE}` |
| `nodeKey` | `String` | Schlüssel des ersten betroffenen Knotens |
| `message` | `String` | menschenlesbare Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Diagnostic(String code, String nodeKey, String message)` | Prüft die Komponenten. | `code`<br>`nodeKey`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String code()` | – | – | – | – |
| `String nodeKey()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `StoryRouteWordCounter`

```text
final class StoryRouteWordCounter
```

Berechnet je Ending die minimale, maximale und mediane Wortanzahl aller Routen vom Start (`#4236`). Eine Route ist ein einfacher Pfad (kein Knoten wiederholt sich) vom Startknoten bis zu einem Ending; die Route endet am ersten Ending. Die Wortanzahl einer Route ist die Summe der Wortzahlen aller Knoten auf dem Pfad, einschließlich Start und Ending. Median-Definition (ganzzahlig): bei ungerader Routenzahl der mittlere Wert der sortierten Liste, bei gerader Routenzahl das abgerundete arithmetische Mittel der beiden mittleren Werte.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_ROUTES` | `int` | `100000` | Obergrenze der aufgezählten Routen; darüber bricht die Analyse mit einer Ausnahme ab. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StoryRouteWordCounter()` | Erzeugt einen zustandslosen Zähler. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StoryRouteWordCounter.Report analyze(StoryGraph graph, String entryKey, Map<String, Integer> wordsByNodeKey, Set<String> endingKeys)` | Berechnet die Routenstatistik. | `graph`: Graph<br>`entryKey`: Schlüssel des Startknotens<br>`wordsByNodeKey`: Wortzahl je Knotenschlüssel; fehlende Schlüssel zählen als 0<br>`endingKeys`: Schlüssel aller Endings | Bericht | `IllegalArgumentException`: bei unbekanntem Start, negativen Wortzahlen oder kein Ending<br>`IllegalStateException`: wenn mehr als `MAX_ROUTES` Routen existieren |
| `String toJson(StoryRouteWordCounter.Report report)` | Serialisiert einen Bericht als kompaktes JSON. | `report`: Bericht | JSON-Text mit Feldern `entryKey` und `endings` | – |

## `StoryRouteWordCounter.EndingStats`

```text
static final record StoryRouteWordCounter.EndingStats
```

Statistik für ein Ending.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `endingKey` | `String` | Schlüssel des Endings |
| `routeCount` | `int` | Anzahl der Routen zu diesem Ending |
| `minWords` | `int` | kleinste Routenwortzahl |
| `maxWords` | `int` | größte Routenwortzahl |
| `medianWords` | `int` | ganzzahliger Median (siehe Klassen-Javadoc) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EndingStats(String endingKey, int routeCount, int minWords, int maxWords, int medianWords)` | Prüft die Komponenten. | `endingKey`<br>`routeCount`<br>`minWords`<br>`maxWords`<br>`medianWords` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String endingKey()` | – | – | – | – |
| `int routeCount()` | – | – | – | – |
| `int minWords()` | – | – | – | – |
| `int maxWords()` | – | – | – | – |
| `int medianWords()` | – | – | – | – |

## `StoryRouteWordCounter.Report`

```text
static final record StoryRouteWordCounter.Report
```

Gesamtbericht, sortiert nach Ending-Schlüssel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entryKey` | `String` | Schlüssel des Startknotens |
| `endings` | `List<StoryRouteWordCounter.EndingStats>` | Statistik je Ending |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(String entryKey, List<StoryRouteWordCounter.EndingStats> endings)` | Prüft die Komponenten und macht die Liste unveränderlich. | `entryKey`<br>`endings` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String entryKey()` | – | – | – | – |
| `List<StoryRouteWordCounter.EndingStats> endings()` | – | – | – | – |

## `StrengthReductionPlugin`

```text
final class StrengthReductionPlugin implements CompilerPluginHost.Plugin
```

Beispiel-Plugin zur Compiler-Plugin-API (`#5344`): der Pass `strength-reduce` ersetzt die Ganzzahlmultiplikation `x * 2` durch `x + x`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PASS` | `String` | `"strength-reduce"` | Name des Passes in Pipeline und KIR-Explorer. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StrengthReductionPlugin()` | Erzeugt das Plugin. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | – | – | – | – |
| `void register(CompilerPluginHost.Registry registry)` | – | `registry` | – | – |

## `StructuralAstReplace`

```text
final class StructuralAstReplace
```

Strukturelles Suchen-und-Ersetzen mit Pattern-Variablen wie `show $c at $pos` (`#1314`). Muster werden tokenweise gegen ganze Anweisungen verglichen: Leerraum, Einrückung und Zeilenumbrüche innerhalb von Klammern spielen keine Rolle. `$name` bindet einen Ausdruck (bis zum nächsten festen Token des Musters); ein alleinstehendes `$` ist wörtlich gemeint. Ersetzt wird nur der Trefferbereich, alles andere bleibt byteweise erhalten. Ergibt die Ersetzung keinen gültigen AST, wird nichts geändert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StructuralAstReplace()` | Erzeugt den Dienst. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StructuralAstReplace.Result replace(Path file, String source, String pattern, String template)` | Ersetzt alle Treffer von `pattern` durch `template`. | `file`: Dateipfad für Parsermeldungen<br>`source`: Quelltext<br>`pattern`: Muster mit Pattern-Variablen<br>`template`: Ersatz mit denselben Variablen | Ergebnis | `IllegalArgumentException`: bei leerem Muster oder unbekannter Variable im Ersatz |

## `StructuralAstReplace.Result`

```text
static final record StructuralAstReplace.Result
```

Ergebnis einer Ersetzung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `String` | neuer Quelltext (bei Fehler unverändert) |
| `matches` | `int` | Anzahl der Treffer |
| `error` | `String` | Parserfehler oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String source, int matches, String error)` | – | `source`<br>`matches`<br>`error` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String source()` | – | – | – | – |
| `int matches()` | – | – | – | – |
| `String error()` | – | – | – | – |

## `Studio3DInspectorService`

```text
final class Studio3DInspectorService
```

Studio-only 3D authoring and inspection service (`#0323`, `#0324`, `#0325`, `#0327`, `#0331`). Provides a live `Camera3D` parameter inspector, X/Y/Z axis gizmo prop dragging with `.vjava` snippet formatting, live `Material3D` uniform editing and JSON export, and Studio-gated 3D nav-path debug line generation.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Studio3DInspectorService()` | Creates a new Studio 3D inspector service with debug visualization enabled. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setStudioDebugEnabled(boolean enabled)` | Enables or disables Studio-only 3D debug visualizations (`#0331`). | `enabled`: `true` when running inside Studio debug view | – | – |
| `boolean isStudioDebugEnabled()` | Returns whether Studio 3D debug overlays are currently enabled. | – | `true` if Studio debug lines may be emitted | – |
| `Studio3DInspectorService.CameraSnapshot inspectCamera(Camera3D camera)` | Captures live parameters from `camera` (`#0323`). | `camera`: active 3D camera | immutable `CameraSnapshot` | – |
| `Studio3DInspectorService.CameraSnapshot applyCameraEdit(Camera3D camera, float x, float y, float z, float fovDegrees)` | Applies edited position and FOV values directly to `camera` in real time (`#0323`). | `camera`: target 3D camera<br>`x`: new world X<br>`y`: new world Y<br>`z`: new world Z<br>`fovDegrees`: new vertical FOV (clamped cleanly by `Camera3D`) | refreshed `CameraSnapshot` | – |
| `Studio3DInspectorService.PropDragResult dragNodeAlongAxis(Scene3DWorld world, String nodeId, Studio3DInspectorService.GizmoAxis axis, float delta, float snapStep)` | Moves an existing prop node in `world` along a single gizmo axis with optional grid snapping and returns an updated `spawn3d` DSL snippet (`#0324`). | `world`: active 3D scene world<br>`nodeId`: identifier of the prop node to move<br>`axis`: selected gizmo axis<br>`delta`: signed distance delta in world units<br>`snapStep`: grid snap increment in world units (`<= 0` disables snapping) | `PropDragResult` with updated coordinates and DSL snippet | – |
| `Material3D updateNodeMaterial(Scene3DWorld world, String nodeId, Material3D.ShaderStyle style, String albedoHex, Float metallic, Float roughness, Float emissiveFactor)` | Edits material shader style and uniform parameters on a 3D node at runtime (`#0325`). | `world`: active 3D scene world<br>`nodeId`: node identifier<br>`style`: optional new shader style (null preserves existing)<br>`albedoHex`: optional hex tint override (null preserves existing)<br>`metallic`: optional metallic override in `[0..1]` (null preserves existing)<br>`roughness`: optional roughness override in `[0..1]` (null preserves existing)<br>`emissiveFactor`: optional emissive multiplier (`>= 0`, null preserves existing) | updated `Material3D` instance attached to the node | – |
| `String exportMaterialsJson(Scene3DWorld world)` | Serializes all node material configurations in `world` to formatted JSON (`#0325`). | `world`: source 3D scene world | pretty-printed JSON map keyed by node ID | – |
| `List<Studio3DInspectorService.DebugLine3D> buildNavPathLines(List<Vector3f> waypoints, float halfWidth)` | Generates Studio-only debug segments for a 3D navigation path and waypoint markers (`#0331`). Returns an empty list when Studio debug visualization is disabled (e.g., standalone release builds). | `waypoints`: ordered 3D path points<br>`halfWidth`: corridor half-width indicator around waypoints | list of `DebugLine3D` segments, empty outside Studio debug mode | – |

## `Studio3DInspectorService.CameraSnapshot`

```text
static final record Studio3DInspectorService.CameraSnapshot
```

Immutable snapshot of `Camera3D` parameters for live Studio UI binding (`#0323`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `float` | camera world X position |
| `y` | `float` | camera world Y position |
| `z` | `float` | camera world Z position |
| `yawDegrees` | `float` | camera yaw angle in degrees |
| `pitchDegrees` | `float` | camera pitch angle in degrees |
| `fovDegrees` | `float` | vertical FOV in degrees |
| `nearClip` | `float` | near plane distance |
| `farClip` | `float` | far plane distance |
| `projectionMode` | `Camera3D.ProjectionMode` | active projection mode |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CameraSnapshot(float x, float y, float z, float yawDegrees, float pitchDegrees, float fovDegrees, float nearClip, float farClip, Camera3D.ProjectionMode projectionMode)` | – | `x`<br>`y`<br>`z`<br>`yawDegrees`<br>`pitchDegrees`<br>`fovDegrees`<br>`nearClip`<br>`farClip`<br>`projectionMode` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String formatSummary()` | Formats a human-readable Studio inspector summary string. | – | formatted camera inspector text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float z()` | – | – | – | – |
| `float yawDegrees()` | – | – | – | – |
| `float pitchDegrees()` | – | – | – | – |
| `float fovDegrees()` | – | – | – | – |
| `float nearClip()` | – | – | – | – |
| `float farClip()` | – | – | – | – |
| `Camera3D.ProjectionMode projectionMode()` | – | – | – | – |

## `Studio3DInspectorService.DebugLine3D`

```text
static final record Studio3DInspectorService.DebugLine3D
```

Debug line segment rendered exclusively in Studio for nav-path and collider inspection (`#0331`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ax` | `float` | start X |
| `ay` | `float` | start Y |
| `az` | `float` | start Z |
| `bx` | `float` | end X |
| `by` | `float` | end Y |
| `bz` | `float` | end Z |
| `colorHex` | `String` | hex color tag |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DebugLine3D(float ax, float ay, float az, float bx, float by, float bz, String colorHex)` | – | `ax`<br>`ay`<br>`az`<br>`bx`<br>`by`<br>`bz`<br>`colorHex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float ax()` | – | – | – | – |
| `float ay()` | – | – | – | – |
| `float az()` | – | – | – | – |
| `float bx()` | – | – | – | – |
| `float by()` | – | – | – | – |
| `float bz()` | – | – | – | – |
| `String colorHex()` | – | – | – | – |

## `Studio3DInspectorService.GizmoAxis`

```text
static final enum Studio3DInspectorService.GizmoAxis
```

Gizmo translation axis for 3D prop dragging in Studio.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `X` | World X axis. |
| `Y` | World Y axis. |
| `Z` | World Z axis. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Studio3DInspectorService.GizmoAxis[] values()` | – | – | – | – |
| `static Studio3DInspectorService.GizmoAxis valueOf(String name)` | – | `name` | – | – |

## `Studio3DInspectorService.PropDragResult`

```text
static final record Studio3DInspectorService.PropDragResult
```

Result of dragging a 3D scene node along a gizmo axis (`#0324`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `nodeId` | `String` | moved node identifier |
| `x` | `float` | updated world X position |
| `y` | `float` | updated world Y position |
| `z` | `float` | updated world Z position |
| `vjavaSnippet` | `String` | copy-ready `spawn3d` line for scripts |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PropDragResult(String nodeId, float x, float y, float z, String vjavaSnippet)` | – | `nodeId`<br>`x`<br>`y`<br>`z`<br>`vjavaSnippet` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String nodeId()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float z()` | – | – | – | – |
| `String vjavaSnippet()` | – | – | – | – |

## `StudioAuthoringToolkit`

```text
final class StudioAuthoringToolkit
```

Authoring utilities for KAGAYAKI Studio covering LayeredImage preview &amp; snippet building (`#0113`), keyframe timeline scrubbing (`#0114`), aspect-ratio Screen simulation (`#0123`), WCAG AA character contrast validation (`#0124`), form-based `project.vjava.json` editing (`#0134`), voice auto-matching (`#0137`), LipSync calibration (`#0142`), Transform presets (`#0143`), pixel screenshot diff (`#0152`), audio clipping diagnostics (`#0160`), and Character/Codex Markdown export (`#0167`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StudioAuthoringToolkit()` | Creates a new `StudioAuthoringToolkit`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Map.Entry<List<String>, String> buildLayeredPreviewAndSnippet(VJavaAst.LayeredImageDef def, List<String> attributes, String position)` | Resolves LayeredImage asset layer paths and builds the matching `show` command (`#0113`). | `def`: parsed `VJavaAst.LayeredImageDef`<br>`attributes`: selected attribute list<br>`position`: optional position name (nullable) | resolved layer asset list plus formatted `show` snippet | – |
| `List<StudioAuthoringToolkit.TimelineCue> buildTimelineCues(VJavaAst.LabelNode label)` | Extracts keyframe cues from a script label into a linear timeline (`#0114`). | `label`: source script label node | immutable list of `TimelineCue` entries | – |
| `float[] sampleStageAt(List<StudioAuthoringToolkit.TimelineCue> cues, String targetTag, double timeSeconds, float originX, float originY)` | Deterministically samples a sprite's interpolated X/Y position along timeline `move` cues at `timeSeconds` (`#0114`). | `cues`: timeline cue list<br>`targetTag`: sprite tag<br>`timeSeconds`: scrub timestamp in seconds<br>`originX`: initial sprite X<br>`originY`: initial sprite Y | interpolated `[x, y]` array | – |
| `List<StudioAuthoringToolkit.ScreenAspectSimulation> simulateScreenAspects()` | Simulates letterbox viewport and anchor coordinates across all `ScreenAspectPreset` ratios (`#0123`). | – | list of aspect ratio simulations | – |
| `StudioAuthoringToolkit.CharacterColorCheck checkCharacterContrast(String characterId, String colorHex, String backgroundHex)` | Checks character display color against `backgroundHex` for WCAG 2.1 AA contrast compliance (`#0124`). | `characterId`: character identifier<br>`colorHex`: foreground color hex<br>`backgroundHex`: panel background hex (defaults to `ThemePalette#PANEL_SURFACE`) | `CharacterColorCheck` result | – |
| `List<StudioAuthoringToolkit.VoiceMatchProposal> matchVoiceFiles(VJavaAst.ProjectAst project)` | Matches numbered voice files under `assets/audio/voice/` sequentially against project dialogue lines (`#0137`). | `project`: scanned project AST | ordered list of `VoiceMatchProposal` entries | – |
| `StudioAuthoringToolkit.LipSyncCalibration calibrateLipSync(Path audioFile)` | Computes an RMS curve and recommends optimal `closed`, `half_open`, and `open` mouth animation thresholds from a voice WAV/OGG asset (`#0142`). | `audioFile`: path to WAV/OGG file | `LipSyncCalibration` profile | `IOException`: if decoding fails |
| `String buildTransformPresetBlock(String presetName, float xalign, float yalign, float zoom)` | Generates a valid `transform <name>:` DSL block for built-in or custom positions (`#0143`). | `presetName`: transform identifier<br>`xalign`: horizontal align fraction<br>`yalign`: vertical align fraction<br>`zoom`: sprite zoom factor | valid parser-ready `.vjava` transform block | – |
| `StudioAuthoringToolkit.ScreenshotDiffResult diffRgbaImages(int width, int height, byte[] reference, byte[] candidate, int tolerance)` | Compares two equal-sized RGBA buffers pixel-by-pixel and returns high-contrast visual diff data (`#0152`). | `width`: image width<br>`height`: image height<br>`reference`: reference RGBA bytes<br>`candidate`: candidate RGBA bytes<br>`tolerance`: per-channel delta tolerance (`>= 0`) | `ScreenshotDiffResult` | – |
| `List<StudioAuthoringToolkit.AudioPeakDiagnostic> checkAudioClipping(Path projectDir)` | Checks all WAV/OGG audio files in `projectDir` for PCM clipping (`> 0.99f` FS) and returns structured `AUDIO_CLIPPING` diagnostics (`#0160`). | `projectDir`: project root directory | immutable list of audio diagnostics across discovered audio assets | `IOException`: if scanning or decoding fails |
| `String exportCharacterAndCodexMarkdown(VJavaAst.ProjectAst project, Map<String, String> codexEntries)` | Generates a Markdown character sheet &amp; Codex glossary export from AST and Codex entries (`#0167`). | `project`: parsed project AST<br>`codexEntries`: optional map of codex entry ID to description | formatted Markdown overview | – |

## `StudioAuthoringToolkit.AudioPeakDiagnostic`

```text
static final record StudioAuthoringToolkit.AudioPeakDiagnostic
```

Audio clipping / peak diagnostic entry emitted when a WAV sample exceeds `0.99f` FS (`#0160`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `assetPath` | `String` | relative asset path |
| `code` | `String` | diagnostic code (`"AUDIO_CLIPPING"` or `"OK"`) |
| `peakLevel` | `float` | peak absolute normalized sample amplitude |
| `rmsLevel` | `float` | overall RMS amplitude |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioPeakDiagnostic(String assetPath, String code, float peakLevel, float rmsLevel)` | – | `assetPath`<br>`code`<br>`peakLevel`<br>`rmsLevel` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String assetPath()` | – | – | – | – |
| `String code()` | – | – | – | – |
| `float peakLevel()` | – | – | – | – |
| `float rmsLevel()` | – | – | – | – |
