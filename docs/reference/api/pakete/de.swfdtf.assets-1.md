# `de.swfdtf.assets`: ArtifactCache bis SceneAssetManifest.Kind

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `ArtifactCache`

```text
final class ArtifactCache
```

Inhaltsadressierter Artefakt-Cache unter `.kagayaki/cache` (`#5630`). Der Cache-Schlüssel ist der BLAKE3-Hash über Importer-ID, Importer-Version, Quell-Hash und Einstellungs-Hash (`keyOf`). Unter dem Schlüssel liegt ein kleiner Eintrag (Artefaktnamen mit Hashes, Abhängigkeiten); die Artefakt-Bytes selbst liegen dedupliziert als Blobs unter ihrem eigenen Inhalts-Hash. Alle Dateien schreibt der `AtomicArtifactWriter` (Staging unter `tmp`, `force`, `ATOMIC_MOVE`, `#5647`); beim Lesen wird jeder Blob gegen seinen Hash geprüft, ein beschädigter Eintrag zählt als Fehltreffer und wird entfernt. Importer müssen deterministisch sein (siehe `AssetImporter`); die GUID des Assets ist bewusst nicht Teil des Schlüssels, damit Kopien derselben Datei den Cache teilen. Thread-sicher (nur atomare Dateioperationen und Zähler).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `RELATIVE_PATH` | `String` | `".kagayaki/cache"` | Relativer Pfad des Cache-Verzeichnisses im Projektordner. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ArtifactCache(Path projectRoot)` | Öffnet (und erzeugt bei Bedarf) den Cache eines Projekts. | `projectRoot`: Projektordner | `IOException`: wenn das Verzeichnis nicht angelegt werden kann |
| `ArtifactCache(Path projectRoot, AtomicArtifactWriter.Probe probe)` | Öffnet den Cache mit Fehlerinjektion für Abbruchtests (`#5647`); räumt dabei Reste abgebrochener Schreibvorgänge im Staging-Verzeichnis `tmp` auf, die älter als eine Minute sind. | `projectRoot`: Projektordner<br>`probe`: Beobachter je Schreibstufe | `IOException`: wenn das Verzeichnis nicht angelegt werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AtomicArtifactWriter writer()` | Liefert den Schreiber des Caches (Staging-Verzeichnis, Aufräumen liegengebliebener Dateien). | – | atomarer Schreiber | – |
| `static ContentHash keyOf(String importerId, int importerVersion, ContentHash sourceHash, ContentHash settingsHash)` | Berechnet den Cache-Schlüssel eines Importlaufs. | `importerId`: Importer-ID<br>`importerVersion`: Importer-Version<br>`sourceHash`: Hash der Quellbytes<br>`settingsHash`: Hash der Einstellungen | Schlüssel | – |
| `Optional<ImportResult> load(AssetGuid guid, String importerId, int importerVersion, ContentHash sourceHash, ContentHash settingsHash)` | Sucht ein Importergebnis zu den gegebenen Eingaben. | `guid`: GUID, für die das Ergebnis aufgebaut wird<br>`importerId`: Importer-ID<br>`importerVersion`: Importer-Version<br>`sourceHash`: Quell-Hash<br>`settingsHash`: Einstellungs-Hash | Ergebnis bei intaktem Treffer | – |
| `void store(ImportResult result)` | Legt ein Importergebnis im Cache ab (idempotent). | `result`: Ergebnis | – | `IOException`: bei Schreibfehlern |
| `long hits()` | Liefert die Anzahl der Treffer seit dem Erzeugen dieser Instanz. | – | Treffer | – |
| `long misses()` | Liefert die Anzahl der Fehltreffer. | – | Fehltreffer | – |
| `long stores()` | Liefert die Anzahl geschriebener Einträge. | – | Schreibvorgänge | – |
| `Path directory()` | Liefert das Cache-Verzeichnis. | – | `<projekt>/.kagayaki/cache` | – |
| `int entryCount()` | Zählt die gespeicherten Einträge. | – | Anzahl Einträge | `IOException`: bei Lesefehlern |
| `String toString()` | – | – | – | – |

## `ArtifactCacheGc`

```text
final class ArtifactCacheGc
```

Größenbasierte Bereinigung (LRU) für einen `ArtifactCache` (`#5683`). Entfernt zunächst nicht mehr referenzierte Blobs. Liegt die Gesamtgröße danach noch über dem Limit, werden die ältesten Einträge (nach `lastModifiedTime`) samt ihrer nur von ihnen genutzten Blobs gelöscht, bis der Cache das Limit einhält. Unterstützt auch den CLI-Aufruf `cache gc --max 10G [--cache <dir>]`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long parseSize(String text)` | Parst eine Größenangabe wie `10G`, `500M`, `128K` oder `1024B` (binär, Basis 1024). | `text`: Größenangabe | Byte-Anzahl (&ge; 0) | `IllegalArgumentException`: bei ungültiger Angabe |
| `static ArtifactCacheGc.GcReport collect(Path cacheDir, long maxBytes)` | Führt eine LRU-Bereinigung auf dem angegebenen Cache-Verzeichnis durch. | `cacheDir`: Verzeichnis `.kagayaki/cache`<br>`maxBytes`: erlaubte Maximalgröße in Bytes (&ge; 0) | Bericht über entfernte Dateien und Byte-Bilanz | `IOException`: bei Dateisystemfehlern |
| `static int runCli(String[] args, PrintStream out, PrintStream err)` | CLI-Einstiegspunkt für `cache gc --max <size> [--cache <cacheDir>]`. | `args`: Argumente nach `cache`<br>`out`: Standardausgabe<br>`err`: Fehlerausgabe | Exitcode (0 bei Erfolg, sonst ungleich 0) | – |

## `ArtifactCacheGc.GcReport`

```text
static final record ArtifactCacheGc.GcReport
```

Ergebnis eines Bereinigungslaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entriesRemoved` | `int` | Anzahl gelöschter Einträge |
| `blobsRemoved` | `int` | Anzahl gelöschter Blobs |
| `bytesBefore` | `long` | Gesamtgröße vor dem Lauf in Bytes |
| `bytesAfter` | `long` | Gesamtgröße nach dem Lauf in Bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GcReport(int entriesRemoved, int blobsRemoved, long bytesBefore, long bytesAfter)` | – | `entriesRemoved`<br>`blobsRemoved`<br>`bytesBefore`<br>`bytesAfter` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long bytesFreed()` | Freigegebene Bytes. | – | `bytesBefore - bytesAfter` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int entriesRemoved()` | – | – | – | – |
| `int blobsRemoved()` | – | – | – | – |
| `long bytesBefore()` | – | – | – | – |
| `long bytesAfter()` | – | – | – | – |

## `AssetCache`

```text
final class AssetCache<T>
```

Referenzgezählter, asynchroner Asset-Cache, der `AssetHandle`s ausgibt (`#5626`). `acquire(AssetGuid)` liefert für dieselbe GUID dasselbe geladene Objekt und erhöht den Referenzzähler; der Ladevorgang läuft auf dem übergebenen `Executor`, der aufrufende (Render-)Thread blockiert nie. Gibt der letzte Handle frei, wird das Asset aus dem Cache entfernt und über den Entlader freigegeben — sofort, falls es geladen ist, sonst unmittelbar nach Abschluss des noch laufenden Ladevorgangs. `orphanedResources()` meldet geladene, nicht entladene Ressourcen ohne lebenden Handle (Leak-Prüfung). Thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetCache(Executor loadExecutor, Function<AssetGuid, T> loader, Consumer<? super T> unloader)` | Erstellt einen Cache. | `loadExecutor`: Executor für Ladevorgänge (z. B. I/O-Planer oder Job-System)<br>`loader`: lädt ein Asset (darf werfen; der Handle wird dann `AssetHandle.State#FAILED`)<br>`unloader`: gibt ein geladenes Asset frei (z. B. GPU-Ressource löschen) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AssetHandle<T> acquire(AssetGuid guid)` | Fordert ein Asset an, ohne zu blockieren. | `guid`: Asset-GUID | neuer Handle (Referenzzähler + 1) | – |
| `int referenceCount(AssetGuid guid)` | Liefert den aktuellen Referenzzähler einer GUID. | `guid`: Asset-GUID | Anzahl lebender Handles (0, falls nicht im Cache) | – |
| `int size()` | Liefert die Anzahl der Cache-Einträge (geladen oder ladend). | – | Anzahl | – |
| `int residentCount()` | Liefert die Anzahl geladener, noch nicht entladener Ressourcen. | – | Anzahl | – |
| `long loadCount()` | Liefert die Gesamtzahl erfolgreicher Ladevorgänge. | – | Ladevorgänge | – |
| `long unloadCount()` | Liefert die Gesamtzahl der Entladevorgänge. | – | Entladevorgänge | – |
| `List<AssetGuid> orphanedResources()` | Leak-Prüfung: geladene, nicht entladene Ressourcen ohne lebenden Handle. | – | GUIDs verwaister Ressourcen (leer, wenn alles korrekt freigegeben wurde) | – |

## `AssetDependencyGraph`

```text
final class AssetDependencyGraph
```

Gerichteter, azyklischer Abhängigkeitsgraph zwischen Quellen, Importeinstellungen, Importschritten und Artefakten (`#5625`). Eine Kante `from → to` bedeutet „`to` hängt von `from` ab“. Typische Struktur: `SOURCE(a) → IMPORT(a)`, `SETTINGS(a) → IMPORT(a)`, `IMPORT(a) → ARTIFACT(a, name)` und für deklarierte Asset-Abhängigkeiten `IMPORT(tileset) → IMPORT(map)`. `invalidate(Collection)` liefert die transitive Hülle der Abhängigen in deterministischer topologischer Reihenfolge. Zyklen werden beim Einfügen abgelehnt. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetDependencyGraph()` | Erstellt einen leeren Graphen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addNode(AssetDependencyGraph.Node node)` | Fügt einen Knoten ohne Kanten hinzu. | `node`: Knoten | – | – |
| `void addEdge(AssetDependencyGraph.Node from, AssetDependencyGraph.Node to)` | Fügt eine Kante hinzu (`to` hängt von `from` ab). | `from`: Eingabe<br>`to`: Abhängiger | – | `IllegalArgumentException`: wenn die Kante einen Zyklus erzeugen würde |
| `void replaceInputs(AssetDependencyGraph.Node target, Collection<AssetDependencyGraph.Node> newInputs)` | Ersetzt alle eingehenden Kanten eines Knotens atomar (bei Zyklus bleibt der alte Zustand erhalten). | `target`: Knoten<br>`newInputs`: neue Eingaben | – | `IllegalArgumentException`: wenn eine Eingabe einen Zyklus erzeugen würde |
| `void removeEdge(AssetDependencyGraph.Node from, AssetDependencyGraph.Node to)` | Entfernt eine Kante, falls vorhanden. | `from`: Eingabe<br>`to`: Abhängiger | – | – |
| `void removeNode(AssetDependencyGraph.Node node)` | Entfernt einen Knoten samt aller Kanten. | `node`: Knoten | – | – |
| `boolean contains(AssetDependencyGraph.Node node)` | Prüft, ob ein Knoten existiert. | `node`: Knoten | `true`, falls vorhanden | – |
| `Set<AssetDependencyGraph.Node> dependentsOf(AssetDependencyGraph.Node node)` | Liefert die direkten Abhängigen eines Knotens. | `node`: Knoten | sortierte, unveränderliche Menge | – |
| `Set<AssetDependencyGraph.Node> inputsOf(AssetDependencyGraph.Node node)` | Liefert die direkten Eingaben eines Knotens. | `node`: Knoten | sortierte, unveränderliche Menge | – |
| `int nodeCount()` | Liefert die Anzahl der Knoten. | – | Knotenzahl | – |
| `int edgeCount()` | Liefert die Anzahl der Kanten. | – | Kantenzahl | – |
| `List<AssetDependencyGraph.Node> invalidate(Collection<AssetDependencyGraph.Node> changed)` | Berechnet die transitiv betroffenen Knoten (inklusive der geänderten selbst) in topologischer Reihenfolge; gleichrangige Knoten werden nach ihrer natürlichen Ordnung sortiert. | `changed`: geänderte Knoten (unbekannte werden ignoriert) | betroffene Knoten, Eingaben stets vor ihren Abhängigen | – |
| `List<AssetGuid> importsAffectedBy(Collection<AssetDependencyGraph.Node> changed)` | Liefert die neu zu importierenden Assets (betroffene `Kind#IMPORT`-Knoten) in topologischer Reihenfolge. | `changed`: geänderte Knoten | GUIDs der betroffenen Importschritte | – |

## `AssetDependencyGraph.Kind`

```text
static final enum AssetDependencyGraph.Kind
```

Knotenart.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SOURCE` | Quelldatei eines Assets. |
| `SETTINGS` | Importeinstellungen eines Assets. |
| `IMPORT` | Importschritt eines Assets. |
| `ARTIFACT` | Erzeugtes Artefakt eines Assets. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AssetDependencyGraph.Kind[] values()` | – | – | – | – |
| `static AssetDependencyGraph.Kind valueOf(String name)` | – | `name` | – | – |

## `AssetDependencyGraph.Node`

```text
static final record AssetDependencyGraph.Node implements Comparable<AssetDependencyGraph.Node>
```

Knoten des Graphen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `AssetDependencyGraph.Kind` | Knotenart |
| `guid` | `AssetGuid` | zugehöriges Asset |
| `name` | `String` | Artefaktname (leer für andere Knotenarten) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Node(AssetDependencyGraph.Kind kind, AssetGuid guid, String name)` | Prüft die Komponenten. | `kind`: Knotenart<br>`guid`: zugehöriges Asset<br>`name`: Artefaktname (leer außer bei `Kind#ARTIFACT`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AssetDependencyGraph.Node source(AssetGuid guid)` | Quellknoten. | `guid`: Asset | Knoten | – |
| `static AssetDependencyGraph.Node settings(AssetGuid guid)` | Einstellungsknoten. | `guid`: Asset | Knoten | – |
| `static AssetDependencyGraph.Node importOf(AssetGuid guid)` | Importknoten. | `guid`: Asset | Knoten | – |
| `static AssetDependencyGraph.Node artifact(AssetGuid guid, String name)` | Artefaktknoten. | `guid`: Asset<br>`name`: Artefaktname | Knoten | – |
| `int compareTo(AssetDependencyGraph.Node other)` | – | `other` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `AssetDependencyGraph.Kind kind()` | – | – | – | – |
| `AssetGuid guid()` | – | – | – | – |
| `String name()` | – | – | – | – |

## `AssetGuid`

```text
final record AssetGuid implements Comparable<AssetGuid>
```

Stabile, global eindeutige Asset-Kennung im UUIDv7-Format (RFC 9562) (`#5623`). Die oberen 48 Bit enthalten den Unix-Zeitstempel in Millisekunden, die nächsten 12 Bit einen monoton steigenden Zähler innerhalb derselben Millisekunde und die unteren 62 Bit Zufall. Dadurch sind innerhalb eines Prozesses erzeugte GUIDs strikt aufsteigend sortiert. Die natürliche Ordnung vergleicht vorzeichenlos.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `uuid` | `UUID` | zugrunde liegende UUID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetGuid(UUID uuid)` | Prüft die Komponente. | `uuid`: zugrunde liegende UUID | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AssetGuid newGuid()` | Erzeugt eine neue UUIDv7-GUID mit der aktuellen Systemzeit. | – | neue GUID | – |
| `static AssetGuid parse(String text)` | Parst die kanonische 36-Zeichen-Textform. | `text`: UUID-Text, z. B. `0190f3a2-...` | GUID | `IllegalArgumentException`: wenn der Text keine gültige UUID ist |
| `int version()` | Liefert die UUID-Version (7 für mit `newGuid()` erzeugte GUIDs). | – | Versionsnummer | – |
| `long timestampMillis()` | Liefert den eingebetteten Unix-Zeitstempel (nur für Version 7 sinnvoll). | – | Millisekunden seit der Epoche | – |
| `int compareTo(AssetGuid other)` | – | `other` | – | – |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `UUID uuid()` | – | – | – | – |

## `AssetGuidIndex`

```text
final class AssetGuidIndex
```

Index der stabilen Asset-GUIDs eines Projektordners über `.vmeta`-Sidecars (`#5623`). `scan()` legt für jede Quelldatei ohne Sidecar eine neue `.vmeta` mit UUIDv7 an und baut die Zuordnung GUID ↔ relativer Pfad auf. Skripte referenzieren Assets über `guid:<uuid>` (`referenceOf(Path)`), sodass Umbenennen/Verschieben Referenzen nicht bricht: • Wird die Sidecar mitverschoben (`moveAsset(Path, Path)`, Studio, `git mv` beider Dateien), wandert die GUID einfach mit. • Wird nur die Quelldatei verschoben (Dateimanager), bleibt die Sidecar verwaist zurück. Der nächste `scan()` ordnet sie über den zuletzt bekannten BLAKE3-Inhalts-Hash der neuen Datei zu, schreibt die Sidecar dorthin und löscht die verwaiste. • Kopien inklusive Sidecar (doppelte GUID) erhalten eine neue GUID; der bisherige Pfad behält die alte. Ordner, deren Name mit `.` beginnt (z. B. `.kagayaki`), werden ignoriert. Die Inhalts-Hashes leben im Speicher dieser Instanz. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `REFERENCE_PREFIX` | `String` | `"guid:"` | Präfix von GUID-Referenzen in Skripten. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetGuidIndex(Path root, Function<Path, String> importerIdResolver)` | Erstellt einen Index. | `root`: Projektordner<br>`importerIdResolver`: bestimmt die Importer-ID für neue Sidecars aus dem relativen Pfad | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AssetGuidIndex.ScanReport scan()` | Gleicht den Index mit dem Dateisystem ab und legt fehlende Sidecars an. | – | Bericht über angelegte, neu zugeordnete, duplizierte und verwaiste Sidecars | `IOException`: bei Dateisystemfehlern |
| `void moveAsset(Path fromRelative, Path toRelative)` | Verschiebt eine Quelldatei samt Sidecar (legt Zielordner an) und aktualisiert den Index. | `fromRelative`: bisheriger relativer Pfad<br>`toRelative`: neuer relativer Pfad | – | `IOException`: bei Dateisystemfehlern<br>`IllegalArgumentException`: wenn die Quelle nicht indiziert ist |
| `Optional<AssetGuid> guidOf(Path relativePath)` | Liefert die GUID eines relativen Pfads. | `relativePath`: Pfad relativ zum Projektordner | GUID, falls indiziert | – |
| `Optional<Path> pathOf(AssetGuid guid)` | Liefert den aktuellen relativen Pfad einer GUID. | `guid`: Asset-GUID | Pfad, falls indiziert | – |
| `Optional<AssetMeta> metaOf(AssetGuid guid)` | Liefert die Metadaten einer GUID. | `guid`: Asset-GUID | Metadaten, falls indiziert | – |
| `String referenceOf(Path relativePath)` | Liefert die umbenennungsstabile Skriptreferenz `guid:<uuid>` eines Assets. | `relativePath`: Pfad relativ zum Projektordner | Referenztext | `IllegalArgumentException`: wenn der Pfad nicht indiziert ist |
| `Optional<Path> resolve(String reference)` | Löst eine Skriptreferenz `guid:<uuid>` auf den aktuellen relativen Pfad auf. | `reference`: Referenztext | aktueller Pfad, falls die Referenz gültig ist | – |
| `Path root()` | Liefert den absoluten Projektordner. | – | Projektordner | – |
| `int size()` | Liefert die Anzahl indizierter Assets. | – | Anzahl | – |

## `AssetGuidIndex.ScanReport`

```text
static final record AssetGuidIndex.ScanReport
```

Ergebnis eines `scan()`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `created` | `List<Path>` | Quelldateien, für die eine neue Sidecar angelegt wurde |
| `relinked` | `List<Path>` | Quelldateien, denen eine verwaiste Sidecar per Inhalts-Hash zugeordnet wurde |
| `duplicated` | `List<Path>` | Quelldateien mit kopierter (doppelter) GUID, die eine neue GUID erhielten |
| `orphaned` | `List<Path>` | verbliebene Sidecars ohne Quelldatei |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScanReport(List<Path> created, List<Path> relinked, List<Path> duplicated, List<Path> orphaned)` | Erstellt unveränderliche Kopien. | `created`: neu angelegte Sidecars<br>`relinked`: neu zugeordnete Sidecars<br>`duplicated`: Dateien mit neuer GUID wegen Kopie<br>`orphaned`: verwaiste Sidecars | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<Path> created()` | – | – | – | – |
| `List<Path> relinked()` | – | – | – | – |
| `List<Path> duplicated()` | – | – | – | – |
| `List<Path> orphaned()` | – | – | – | – |

## `AssetHandle`

```text
final class AssetHandle<T> implements AutoCloseable
```

Asynchroner, referenzgezählter Handle auf ein Asset aus einem `AssetCache` (`#5626`). Jede Instanz hält genau eine Referenz. `state()`, `isReady()` und `getNow()` blockieren nie und sind für den Render-Thread gedacht; `await()` blockiert (Lade-Threads, Tests); `onReady(Consumer)`/`onError(Consumer)` registrieren Callbacks. `retain()` erzeugt einen weiteren Handle, `release()` (bzw. `close()`) gibt diese Referenz idempotent frei. Gibt der letzte Handle frei, entlädt der Cache das Asset. Thread-sicher.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AssetGuid guid()` | Liefert die GUID des Assets. | – | GUID | – |
| `AssetHandle.State state()` | Liefert den aktuellen Zustand, ohne zu blockieren. | – | Zustand | – |
| `boolean isReady()` | Prüft, ob das Asset geladen ist. | – | `true` im Zustand `State#READY` | – |
| `T getNow()` | Liefert das Asset, falls geladen, ohne zu blockieren. | – | Asset oder `null`, solange es lädt oder fehlgeschlagen ist | `IllegalStateException`: wenn dieser Handle freigegeben wurde |
| `Optional<Throwable> error()` | Liefert den Ladefehler, falls vorhanden. | – | Fehler oder leer | – |
| `T await()` | Wartet blockierend auf das Asset (nicht auf dem Render-Thread verwenden). | – | Asset | `InterruptedException`: bei Unterbrechung<br>`ExecutionException`: wenn das Laden fehlschlug |
| `T await(Duration timeout)` | Wartet höchstens `timeout` auf das Asset. | `timeout`: maximale Wartezeit | Asset | `InterruptedException`: bei Unterbrechung<br>`ExecutionException`: wenn das Laden fehlschlug<br>`TimeoutException`: bei Zeitüberschreitung |
| `AssetHandle<T> onReady(Consumer<? super T> callback)` | Registriert einen Callback für den Erfolgsfall (läuft sofort, falls bereits geladen, sonst auf dem Lade-Thread). Wurde der Handle bis dahin freigegeben, entfällt der Aufruf. | `callback`: Callback | dieser Handle | – |
| `AssetHandle<T> onError(Consumer<? super Throwable> callback)` | Registriert einen Callback für den Fehlerfall. | `callback`: Callback mit der Ursache | dieser Handle | – |
| `AssetHandle<T> retain()` | Erzeugt einen weiteren Handle auf dasselbe Asset (Referenzzähler + 1). | – | neuer Handle | `IllegalStateException`: wenn dieser Handle freigegeben wurde |
| `void release()` | Gibt diese Referenz frei (idempotent). | – | – | – |
| `boolean isReleased()` | Prüft, ob dieser Handle freigegeben wurde. | – | `true` nach `release()` | – |
| `void close()` | Entspricht `release()`. | – | – | – |

## `AssetHandle.State`

```text
static final enum AssetHandle.State
```

Ladezustand aus Sicht eines Handles.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOADING` | Ladevorgang läuft. |
| `READY` | Asset ist geladen und nutzbar. |
| `FAILED` | Laden ist fehlgeschlagen (`error()`). |
| `RELEASED` | Dieser Handle wurde freigegeben. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AssetHandle.State[] values()` | – | – | – | – |
| `static AssetHandle.State valueOf(String name)` | – | `name` | – | – |

## `AssetImporter`

```text
interface AssetImporter
```

Deterministischer Importer-Vertrag (`#5624`). Ein Importer ist eine reine Funktion `(Quellbytes, Einstellungen, Importer-Version) → Artefakte`. Verbindlich für Implementierungen: • Ausgaben ausschließlich über `ImportContext#writeArtifact(String, byte[])`; keine Dateisystem-, Netzwerk- oder Umgebungszugriffe. • Keine Abhängigkeit von Uhrzeit, Zufall, Locale, Zeitzone, Thread-Anzahl, Hash-Iterationsreihenfolge oder Gleitkomma-Akkumulation mit plattformabhängiger Reihenfolge (bevorzugt Ganzzahl-Arithmetik). • Jede Änderung am Ausgabeformat erhöht `version()`. `execute(AssetImporter, AssetGuid, byte[], ImportSettings)` übergibt eine Kopie der Quellbytes, versiegelt den Kontext nach dem Lauf und liefert ein kanonisch sortiertes `ImportResult`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | Liefert die stabile Importer-ID (wie in `.vmeta` eingetragen). | – | Importer-ID | – |
| `int version()` | Liefert die Importer-Version; Änderungen erzwingen Reimporte. | – | Version ≥ 1 | – |
| `void importAsset(byte[] source, ImportSettings settings, ImportContext context)` | Importiert ein Asset. | `source`: Quellbytes (Kopie, darf nicht aufbewahrt werden)<br>`settings`: Importeinstellungen<br>`context`: einziger Ausgabekanal | – | `IllegalArgumentException`: bei ungültigen Quelldaten |
| `static ImportResult execute(AssetImporter importer, AssetGuid guid, byte[] source, ImportSettings settings)` | Führt einen Importer vertragsgemäß aus. | `importer`: Importer<br>`guid`: GUID des Assets<br>`source`: Quellbytes<br>`settings`: Importeinstellungen | kanonisches Importergebnis | – |

## `AssetImportPipeline`

```text
final class AssetImportPipeline
```

Inkrementelle Importpipeline aus `ImportDatabase`, `AssetDependencyGraph` und registrierten `AssetImporter`n (`#5622`, `#5624`, `#5625`). `reimportChanged(Collection)` vergleicht Quell-Hash, Einstellungs-Hash und Importer-Version der gemeldeten Assets mit der Datenbank, invalidiert im Graphen nur die tatsächlich geänderten Knoten und arbeitet die transitive Hülle topologisch ab. Ein abhängiger Import läuft nur, wenn sich eine seiner Eingaben wirklich geändert hat (Early Cutoff: liefert ein Reimport bitidentische Artefakte, bleiben Abhängige unberührt). Alle Datenbankänderungen eines Laufs landen in einem einzigen atomaren `ImportDatabase.Batch`; der Graph wird erst nach erfolgreichem Commit aktualisiert. Artefakt-Bytes des letzten Laufs liegen über `latestResult(AssetGuid)` im Speicher; ihre Persistierung ist Sache des Aufrufers. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetImportPipeline(ImportDatabase database, AssetDependencyGraph graph, Function<AssetGuid, SourceAsset> sources)` | Erstellt eine Pipeline. | `database`: Import-Datenbank<br>`graph`: Abhängigkeitsgraph<br>`sources`: liefert die aktuelle Quelle eines Assets (z. B. aus `AssetGuidIndex` + Dateisystem) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerImporter(AssetImporter importer)` | Registriert einen Importer unter seiner ID. | `importer`: Importer | – | – |
| `void addImportListener(Consumer<List<String>> listener)` | Meldet nach jedem erfolgreich festgeschriebenen Lauf die Quellpfade der importierten Assets, z. B. an Auto-Tag-Regeln (`#1251`). | `listener`: Empfänger | – | – |
| `void useArtifactCache(ArtifactCache cache)` | Aktiviert den inhaltsadressierten Artefakt-Cache (`#5630`): Vor jedem Importerlauf wird der Cache befragt, nach jedem echten Lauf wird das Ergebnis abgelegt. | `cache`: Cache oder `null` zum Deaktivieren | – | – |
| `List<AssetGuid> importAll(Collection<AssetGuid> guids)` | Importiert alle übergebenen Assets, deren Datenbankeintrag fehlt oder veraltet ist, in einem Batch. | `guids`: Assets | tatsächlich importierte Assets in Ausführungsreihenfolge | `IOException`: bei Datenbankfehlern |
| `List<AssetGuid> reimportChanged(Collection<AssetGuid> changed)` | Verarbeitet geänderte Quellen bzw. Einstellungen und importiert genau die betroffenen Assets neu. | `changed`: gemeldete (möglicherweise) geänderte Assets | neu importierte Assets in topologischer Reihenfolge | `IOException`: bei Datenbankfehlern (dann wurde nichts übernommen) |
| `Optional<ImportResult> latestResult(AssetGuid guid)` | Liefert das Ergebnis des letzten Imports eines Assets in dieser Sitzung. | `guid`: Asset | Ergebnis, falls in dieser Sitzung importiert | – |
| `List<AssetGuid> importHistory()` | Liefert alle Importausführungen dieser Sitzung in Reihenfolge. | – | unveränderliche Liste | – |
| `AssetDependencyGraph graph()` | Liefert den Abhängigkeitsgraphen. | – | Graph | – |

## `AssetIoScheduler`

```text
final class AssetIoScheduler implements AutoCloseable
```

Prioritäts-I/O-Planer für Asset-Lese- und Dekodieraufträge (`#5627`). Aufträge landen in einer FIFO-Warteschlange je `Priority`; freie Leseslots nehmen stets den ältesten Auftrag der höchsten nicht leeren Klasse. Die Anzahl gleichzeitiger Plattenzugriffe ist durch die Zahl der Lese-Worker begrenzt. Dekodierung läuft nach Freigabe des Leseslots auf einem separaten `Executor`, damit CPU-Arbeit keine Plattenslots blockiert. Ein neu eingereihter szenenkritischer Auftrag überholt damit alle wartenden Prefetch-/Hintergrundaufträge und wartet höchstens auf das Ende eines bereits laufenden Lesevorgangs. Thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetIoScheduler(int maxConcurrentReads, Executor decodeExecutor)` | Erstellt einen Planer. | `maxConcurrentReads`: maximale Anzahl gleichzeitiger Plattenzugriffe (≥ 1)<br>`decodeExecutor`: Executor für Dekodierschritte (z. B. Job-System) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CompletableFuture<byte[]> submitRead(AssetIoScheduler.Priority priority, AssetIoScheduler.IoRead read)` | Reiht einen reinen Leseauftrag ein. | `priority`: Prioritätsklasse<br>`read`: Lesevorgang | Future mit den gelesenen Bytes | – |
| `<T> CompletableFuture<T> submit(AssetIoScheduler.Priority priority, AssetIoScheduler.IoRead read, Function<byte[], T> decoder)` | Reiht einen Lese- und Dekodierauftrag ein. | `priority`: Prioritätsklasse<br>`read`: Lesevorgang (auf einem Leseslot)<br>`decoder`: Dekodierung (auf dem Dekodier-Executor) | Future des dekodierten Ergebnisses; `cancel` entfernt noch wartende Aufträge | `IllegalStateException`: nach `close()` |
| `int queuedCount(AssetIoScheduler.Priority priority)` | Liefert die Anzahl wartender Aufträge einer Klasse. | `priority`: Prioritätsklasse | Anzahl | – |
| `int queuedCount()` | Liefert die Anzahl aller wartenden Aufträge. | – | Anzahl | – |
| `int maxObservedConcurrentReads()` | Liefert die höchste bisher beobachtete Zahl gleichzeitiger Lesevorgänge. | – | Maximum | – |
| `long completedReads()` | Liefert die Anzahl abgeschlossener Lesevorgänge. | – | Anzahl | – |
| `void close()` | Beendet die Worker; noch wartende Aufträge werden mit `CancellationException` abgebrochen. | – | – | – |

## `AssetIoScheduler.IoRead`

```text
static interface AssetIoScheduler.IoRead
```

Lesevorgang eines Auftrags (läuft auf einem Leseslot).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] read()` | Liest die Rohdaten. | – | gelesene Bytes | `IOException`: bei Lesefehlern |

## `AssetIoScheduler.Priority`

```text
static final enum AssetIoScheduler.Priority
```

Prioritätsklassen in absteigender Dringlichkeit.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IMMEDIATE` | Sofort benötigt (blockiert sonst den aktuellen Frame). |
| `SCENE` | Für die aktuelle bzw. gerade startende Szene erforderlich. |
| `PREFETCH` | Vorausladen für absehbar benötigte Inhalte. |
| `BACKGROUND` | Niedrigste Klasse (Caches aufwärmen, Thumbnails …). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AssetIoScheduler.Priority[] values()` | – | – | – | – |
| `static AssetIoScheduler.Priority valueOf(String name)` | – | `name` | – | – |

## `AssetMemoryBudget`

```text
final class AssetMemoryBudget<T>
```

Kategoriebasiertes Speicherbudget über einem `AssetCache` (`#5643`): begrenzt die Summe der deklarierten Größen je `Category` und verdrängt bei Überschreitung nach LRU. Jedes resident gehaltene Asset trägt einen eigenen Budget-Handle ("Pin") im `AssetCache`; das Asset bleibt also auch ohne Nutzer-Handles warm im Speicher. Als Verdrängungskandidat gilt nur, wer ausschließlich diesen Pin hat (`referenceCount == 1`); Assets mit aktiven Nutzer-Handles sind geschützt. Die Größe wird vor dem Laden reserviert: passt ein neues Asset auch nach Verdrängung aller Kandidaten nicht ins Limit, scheitert `acquire` mit `BudgetExceededException`, ohne etwas zu verändern. Damit ist `usedBytes(Kategorie) <= limit(Kategorie)` zu jedem Zeitpunkt garantiert. Alle Methoden sind threadsicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetMemoryBudget(AssetCache<T> cache, Map<AssetMemoryBudget.Category, Long> limits)` | Erzeugt ein Budget. | `cache`: zugrunde liegender Cache<br>`limits`: Limit in Byte je Kategorie; fehlende Kategorien sind unbegrenzt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AssetHandle<T> acquire(AssetGuid guid, AssetMemoryBudget.Category category, long bytes)` | Besorgt ein Asset und verbucht seine Größe; bei Bedarf werden unbenutzte Assets der Kategorie least-recently-used verdrängt. | `guid`: Asset<br>`category`: Kategorie<br>`bytes`: deklarierte Größe in Byte | Nutzer-Handle (vom Aufrufer freizugeben) | `BudgetExceededException`: wenn das Asset nicht ins Limit passt, weil der Rest durch aktive Handles geschützt ist |
| `long usedBytes(AssetMemoryBudget.Category category)` | Aktuell verbuchte Bytes einer Kategorie. | `category`: Kategorie | Byte | – |
| `long peakBytes(AssetMemoryBudget.Category category)` | Höchster je verbuchter Stand einer Kategorie. | `category`: Kategorie | Byte | – |
| `long limit(AssetMemoryBudget.Category category)` | Limit einer Kategorie. | `category`: Kategorie | Byte (`Long#MAX_VALUE` = unbegrenzt) | – |
| `long evictionCount()` | Anzahl der Verdrängungen seit Erzeugung. | – | Verdrängungen | – |
| `boolean isResident(AssetGuid guid)` | Prüft, ob ein Asset im Budget gehalten wird. | `guid`: Asset | `true`, wenn resident oder ladend | – |

## `AssetMemoryBudget.BudgetExceededException`

```text
static final class AssetMemoryBudget.BudgetExceededException extends RuntimeException
```

Wird geworfen, wenn ein Asset trotz Verdrängung nicht ins Kategorie-Limit passt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BudgetExceededException(String message)` | Erzeugt die Ausnahme. | `message`: Beschreibung | – |

## `AssetMemoryBudget.Category`

```text
static final enum AssetMemoryBudget.Category
```

Budgetkategorie.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TEXTURE` | Texturen. |
| `AUDIO` | Audiodaten. |
| `MESH` | Meshes. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AssetMemoryBudget.Category[] values()` | – | – | – | – |
| `static AssetMemoryBudget.Category valueOf(String name)` | – | `name` | – | – |

## `AssetMeta`

```text
final record AssetMeta
```

Inhalt einer `.vmeta`-Sidecar-Datei: GUID, Importer-ID und Importeinstellungen (`#5623`). Textformat (UTF-8, eine Zuweisung pro Zeile, `#` leitet Kommentare ein, unbekannte Schlüssel werden aus Vorwärtskompatibilität ignoriert): # KAGAYAKI asset meta v1 guid=0190f3a2-7c1d-7abc-8def-0123456789ab importer=kagayaki.texture.ppm setting.mipmaps=true

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `guid` | `AssetGuid` | stabile Asset-GUID |
| `importerId` | `String` | ID des zuständigen `AssetImporter` |
| `settings` | `ImportSettings` | Importeinstellungen |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SIDECAR_EXTENSION` | `String` | `".vmeta"` | Dateiendung der Sidecar-Dateien. |
| `FORMAT_HEADER` | `String` | `"# KAGAYAKI asset meta v1"` | Kopfzeile des Formats. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetMeta(AssetGuid guid, String importerId, ImportSettings settings)` | Prüft die Komponenten. | `guid`: stabile Asset-GUID<br>`importerId`: ID des zuständigen Importers (nicht leer, ohne Zeilenumbruch)<br>`settings`: Importeinstellungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path sidecarOf(Path source)` | Liefert den Pfad der Sidecar-Datei zu einer Quelldatei (`park.png → park.png.vmeta`). | `source`: Quelldatei | Sidecar-Pfad | – |
| `static boolean isSidecar(Path path)` | Prüft, ob ein Pfad eine Sidecar-Datei bezeichnet. | `path`: Pfad | `true` bei Endung `.vmeta` | – |
| `String toText()` | Serialisiert die Metadaten deterministisch. | – | Textform | – |
| `static AssetMeta parse(String text)` | Parst die Textform. | `text`: Inhalt einer `.vmeta`-Datei | Metadaten | `IllegalArgumentException`: wenn `guid` oder `importer` fehlen oder ungültig sind |
| `static AssetMeta read(Path sidecar)` | Liest eine Sidecar-Datei. | `sidecar`: Pfad der `.vmeta`-Datei | Metadaten | `IOException`: bei Lesefehlern |
| `void write(Path sidecar)` | Schreibt die Sidecar-Datei atomar (temporäre Datei + `ATOMIC_MOVE`). | `sidecar`: Zielpfad der `.vmeta`-Datei | – | `IOException`: bei Schreibfehlern |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `AssetGuid guid()` | – | – | – | – |
| `String importerId()` | – | – | – | – |
| `ImportSettings settings()` | – | – | – | – |

## `AssetMetaMigrator`

```text
final class AssetMetaMigrator
```

Schema-Migration für `.vmeta`-Sidecar-Dateien von Legacy-Schema v1 auf v2 (`#5698`). Ältere v1-Dateien (`{@value AssetMeta#FORMAT_HEADER}`) werden unter Erhalt von GUID, Importer-ID und Einstellungen auf das v2-Format (`{@value #HEADER_V2}` mit `schema_version=2`) angehoben; optionale Schlüssel-Umbenennungen werden dabei angewandt und jede Änderung wird protokolliert. Ein bereits migriertes Projekt öffnet anschließend ohne Migrationswarnungen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HEADER_V2` | `String` | `"# KAGAYAKI asset meta v2"` | Kopfzeile des aktuellen v2-Schemas. |
| `CURRENT_VERSION` | `int` | `2` | Aktuelle Ziel-Schemaversion. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetMetaMigrator()` | Erzeugt einen Migrator ohne zusätzliche Schlüssel-Umbenennungen. | – | – |
| `AssetMetaMigrator(Map<String, String> v1ToV2KeyRenames)` | Erzeugt einen Migrator mit optionalen Schlüssel-Umbenennungen für Importeinstellungen (v1 → v2). | `v1ToV2KeyRenames`: alter Einstellungsschlüssel → neuer Einstellungsschlüssel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int detectVersion(String text)` | Erkennt die Schemaversion eines `.vmeta`-Textes. | `text`: Inhalt der Sidecar-Datei | `1` für v1, `2` für v2 | – |
| `AssetMetaMigrator.MigrationResult migrateText(String text)` | Migriert den Text einer einzelnen `.vmeta`-Datei auf v2. | `text`: Ausgangstext | Migrationsergebnis | – |
| `AssetMetaMigrator.ProjectReport migrateProject(Path projectRoot)` | Durchsucht ein Projektverzeichnis nach `.vmeta`-Dateien und migriert alle v1-Dateien atomar auf v2. | `projectRoot`: Projektordner | Gesamtbericht | `IOException`: bei Lese-/Schreibfehlern |
| `static String formatV2(AssetMeta meta)` | Serialisiert Metadaten deterministisch im v2-Format. | `meta`: Metadaten | v2-Text | – |

## `AssetMetaMigrator.MigrationResult`

```text
static final record AssetMetaMigrator.MigrationResult
```

Ergebnis der Migration einer einzelnen `.vmeta`-Datei.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `fromVersion` | `int` | erkannte Ausgangsversion |
| `toVersion` | `int` | Zielversion nach der Migration |
| `migrated` | `boolean` | `true`, wenn Änderungen vorgenommen wurden |
| `meta` | `AssetMeta` | resultierende Metadaten |
| `text` | `String` | serialisierter v2-Text |
| `changes` | `List<String>` | protokollierte Änderungen |
| `warnings` | `List<String>` | Warnungen (leer nach sauberer Migration) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MigrationResult(int fromVersion, int toVersion, boolean migrated, AssetMeta meta, String text, List<String> changes, List<String> warnings)` | Prüft Pflichtfelder und kopiert Listen unveränderlich. | `fromVersion`: Ausgangsversion<br>`toVersion`: Zielversion<br>`migrated`: Migrationsflag<br>`meta`: Metadaten<br>`text`: serialisierter Text<br>`changes`: Änderungsprotokoll<br>`warnings`: Warnungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int fromVersion()` | – | – | – | – |
| `int toVersion()` | – | – | – | – |
| `boolean migrated()` | – | – | – | – |
| `AssetMeta meta()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `List<String> changes()` | – | – | – | – |
| `List<String> warnings()` | – | – | – | – |

## `AssetMetaMigrator.ProjectReport`

```text
static final record AssetMetaMigrator.ProjectReport
```

Zusammenfassung der Migration eines ganzen Projektordners.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `migratedFiles` | `List<Path>` | migrierte Sidecar-Dateien |
| `currentFiles` | `List<Path>` | bereits aktuelle Sidecar-Dateien |
| `changes` | `List<String>` | alle protokollierten Änderungen |
| `warnings` | `List<String>` | verbleibende Warnungen (leer bei sauberem Projekt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProjectReport(List<Path> migratedFiles, List<Path> currentFiles, List<String> changes, List<String> warnings)` | Kopiert alle Listen unveränderlich. | `migratedFiles`: migrierte Dateien<br>`currentFiles`: aktuelle Dateien<br>`changes`: Änderungen<br>`warnings`: Warnungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<Path> migratedFiles()` | – | – | – | – |
| `List<Path> currentFiles()` | – | – | – | – |
| `List<String> changes()` | – | – | – | – |
| `List<String> warnings()` | – | – | – | – |

## `AssetReachability`

```text
final class AssetReachability
```

Erreichbarkeitsanalyse für den Release-Build (`#5651`). Ausgehend von Einstiegsskripten werden alle erreichbaren `.vjava`-Skripte und daraus die referenzierten Assets bestimmt; alles unter `assets/`, was nicht erreichbar ist, wird im `Report` als ausgeschlossen geführt. Die Analyse ist bewusst konservativ (im Zweifel bleibt ein Asset im Archiv): • Skripte: Einstiegsskripte, per `include` oder Literal `"….vjava"` eingebundene Skripte, Skripte, deren Label im Quelltext eines erreichbaren Skripts als Bezeichner oder Literal vorkommt (`jump`, `call`, Menüziele, `Jump("…")`), sowie Skripte ohne Labels (reine Deklarationsdateien mit globalen `image`/`define`/`screen`). • Assets: jedes Zeichenkettenliteral eines erreichbaren Skripts (außerhalb von Kommentaren `#` und `//`) benennt ein Asset, wenn es dem Projektpfad (`assets/bg/a.png`), dem auf `assets/` bezogenen Pfad, einer dieser Formen ohne Endung, einer `guid:<uuid>`-Referenz (gelesen aus den `.vmeta`-Sidecars) entspricht oder ein Verzeichnispräfix mit `/` am Ende ist. • Transitiv: erreichbare Textassets (`json`, `tmj`, `tmx`, `tsx`, `tsj`, `gltf`, `scene`, `vscene`) und `project.vjava.json` werden nach Literalen durchsucht, die relativ zur Datei oder zum Projekt auf weitere Assets zeigen. • Sidecars: `.vmeta` folgt seiner Quelle; Sidecars ausgeschlossener oder fehlender Quellen sind ebenfalls ausgeschlossen. Dynamisch zusammengesetzte Pfade (Konkatenation zur Laufzeit) sind statisch nicht auflösbar; dafür dient das Verzeichnispräfix-Literal. Zustandslos und thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ASSETS_PREFIX` | `String` | `"assets/"` | Projektrelativer Asset-Ordner. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> scriptsDefiningLabel(Path projectRoot, String label)` | Liefert alle Skripte, die das Label (z. B. `ProjectDescriptor.getEntryLabel()`) definieren. | `projectRoot`: Projektordner<br>`label`: Label-Name | projektrelative Skriptpfade (sortiert) | – |
| `static AssetReachability.Report analyze(Path projectRoot, Collection<String> entryScripts)` | Analysiert ein Projekt. | `projectRoot`: Projektordner<br>`entryScripts`: projektrelative Einstiegsskripte (Unix-Pfade) | Bericht | `IllegalArgumentException`: wenn ein Einstiegsskript nicht existiert |

## `AssetReachability.Report`

```text
static final record AssetReachability.Report
```

Ergebnis der Analyse; alle Listen sind sortiert und unveränderlich.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entryScripts` | `List<String>` | verwendete Einstiegsskripte |
| `reachableScripts` | `List<String>` | erreichbare Skripte |
| `unreachableScripts` | `List<String>` | nicht erreichbare Skripte (bleiben im Archiv, ihre Assets zählen nicht) |
| `reachableAssets` | `List<String>` | erreichbare Assets (ohne Sidecars) |
| `excludedAssets` | `List<String>` | ausgeschlossene Assets (ohne Sidecars) |
| `excludedPaths` | `List<String>` | alle auszuschließenden Dateien, also `excludedAssets` plus verwaiste/zugehörige Sidecars |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(List<String> entryScripts, List<String> reachableScripts, List<String> unreachableScripts, List<String> reachableAssets, List<String> excludedAssets, List<String> excludedPaths)` | Erstellt unveränderliche Kopien. | `entryScripts`: Einstiegsskripte<br>`reachableScripts`: erreichbare Skripte<br>`unreachableScripts`: nicht erreichbare Skripte<br>`reachableAssets`: erreichbare Assets<br>`excludedAssets`: ausgeschlossene Assets<br>`excludedPaths`: auszuschließende Dateien | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toText()` | Rendert den Bericht als Text (eine Zeile je Datei, Präfix `kept`/`excluded`). | – | Berichtstext | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<String> entryScripts()` | – | – | – | – |
| `List<String> reachableScripts()` | – | – | – | – |
| `List<String> unreachableScripts()` | – | – | – | – |
| `List<String> reachableAssets()` | – | – | – | – |
| `List<String> excludedAssets()` | – | – | – | – |
| `List<String> excludedPaths()` | – | – | – | – |

## `AssetReferenceRegistry`

```text
final class AssetReferenceRegistry
```

Unterscheidet harte (sofort mitgeladene) und weiche (erst bei Bedarf geladene) Asset-Referenzen (`#5689`). Beim Szenenstart werden über `loadScene(AssetGuid, Consumer)` ausschließlich das Wurzel-Asset und transitiv erreichbare `Strength#HARD`-Ziele geladen. `Strength#SOFT`-Ziele (z. B. ein Bonus-Video) werden weder verfolgt noch vorgeladen, bis `loadSoft(AssetGuid, Consumer)` explizit aufgerufen wird.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetReferenceRegistry()` | Erzeugt eine leere Referenz-Registry. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addHard(AssetGuid owner, AssetGuid target)` | Registriert eine harte Referenz. | `owner`: besitzendes Asset<br>`target`: zwingend benötigtes Ziel-Asset | – | – |
| `void addSoft(AssetGuid owner, AssetGuid target)` | Registriert eine weiche Referenz. | `owner`: besitzendes Asset<br>`target`: erst bei Bedarf zu ladendes Ziel-Asset | – | – |
| `void add(AssetGuid owner, AssetReferenceRegistry.AssetReference reference)` | Registriert eine Referenz. | `owner`: besitzendes Asset<br>`reference`: Referenz | – | – |
| `List<AssetReferenceRegistry.AssetReference> directReferences(AssetGuid owner)` | Liefert die direkten Referenzen eines Assets. | `owner`: Asset | unveränderliche Liste | – |
| `Set<AssetGuid> resolveEagerSet(AssetGuid root)` | Ermittelt das Wurzel-Asset und alle transitiv über `Strength#HARD` erreichbaren Abhängigkeiten. Weiche Referenzen werden übersprungen. | `root`: Wurzel-Asset (z. B. Szene) | geordnete, unveränderliche Menge eager zu ladender Assets | – |
| `Set<AssetGuid> loadScene(AssetGuid root, Consumer<AssetGuid> loader)` | Lädt eine Szene: ruft `loader` für `root` und alle transitiven harten Abhängigkeiten auf. Weiche Referenzen werden nicht geladen. | `root`: Szenen-Asset<br>`loader`: Ladefunktion je Asset | tatsächlich geladene Assets in Ladereihenfolge | – |
| `Set<AssetGuid> loadSoft(AssetGuid softTarget, Consumer<AssetGuid> loader)` | Lädt eine weiche Referenz (z. B. Bonus-Video) explizit bei Bedarf samt ihrer harten Abhängigkeiten. | `softTarget`: Ziel der weichen Referenz<br>`loader`: Ladefunktion je Asset | geladene Assets | – |

## `AssetReferenceRegistry.AssetReference`

```text
static final record AssetReferenceRegistry.AssetReference
```

Gerichtete Referenz auf ein Ziel-Asset mit Stärke.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `AssetGuid` | Ziel-Asset |
| `strength` | `AssetReferenceRegistry.Strength` | Referenzstärke (`Strength#HARD` oder `Strength#SOFT`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetReference(AssetGuid target, AssetReferenceRegistry.Strength strength)` | Prüft Pflichtfelder. | `target`: Ziel-Asset<br>`strength`: Referenzstärke | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `AssetGuid target()` | – | – | – | – |
| `AssetReferenceRegistry.Strength strength()` | – | – | – | – |

## `AssetReferenceRegistry.Strength`

```text
static final enum AssetReferenceRegistry.Strength
```

Verbindlichkeit einer Asset-Referenz.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HARD` | Zwingend mitzuladende Abhängigkeit. |
| `SOFT` | Optionale, erst bei explizitem Bedarf zu ladende Referenz. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AssetReferenceRegistry.Strength[] values()` | – | – | – | – |
| `static AssetReferenceRegistry.Strength valueOf(String name)` | – | `name` | – | – |

## `AssetRenamer`

```text
final class AssetRenamer
```

GUID-basiertes Umbenennen mit Neuschreiben der Pfadreferenzen (`#5648`). Das umzubenennende Asset wird über seine `AssetGuid` identifiziert. `rename(AssetGuid, Path)` ermittelt daraus den aktuellen Pfad, schreibt in allen Text-Projektdateien (Standard: `.vjava`, `.scene`, `.vscene`, `.json`, `.tmj`) jedes vollständig quotierte Zeichenkettenliteral um, das den alten Pfad benennt, und verschiebt danach Quelle samt `.vmeta`-Sidecar. Erkannt werden der projektrelative Pfad (`"assets/images/a.png"`) und die auf `assets/` bezogene Kurzform (`"images/a.png"`). Teilstrings anderer Literale (z. B. `a.png.bak`) und `guid:`-Referenzen bleiben unberührt. Jede Datei wird atomar ersetzt; scheitert eine spätere Phase, werden bereits umgeschriebene Dateien wiederhergestellt. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_TEXT_EXTENSIONS` | `Set<String>` | – | Standardmäßig durchsuchte Dateiendungen (ohne Punkt, kleingeschrieben). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetRenamer(AssetGuidIndex index)` | Erstellt einen Umbenenner mit den Standard-Endungen. | `index`: bereits mit `AssetGuidIndex#scan()` aufgebauter GUID-Index | – |
| `AssetRenamer(AssetGuidIndex index, Set<String> textExtensions)` | Erstellt einen Umbenenner. | `index`: bereits mit `AssetGuidIndex#scan()` aufgebauter GUID-Index<br>`textExtensions`: zu durchsuchende Dateiendungen (ohne Punkt) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AssetRenamer.RenameReport rename(Path from, Path to)` | Benennt das Asset mit dem gegebenen alten Pfad um. | `from`: bisheriger relativer Pfad<br>`to`: neuer relativer Pfad | Bericht | `IOException`: bei Dateisystemfehlern (Zustand wird zurückgesetzt)<br>`IllegalArgumentException`: wenn der Pfad nicht indiziert ist |
| `AssetRenamer.RenameReport rename(AssetGuid guid, Path newRelativePath)` | Benennt das Asset mit der gegebenen GUID um und schreibt alle Pfadreferenzen neu. | `guid`: GUID des Assets<br>`newRelativePath`: neuer Pfad relativ zum Projektordner | Bericht | `IOException`: bei Dateisystemfehlern (Zustand wird zurückgesetzt)<br>`IllegalArgumentException`: wenn die GUID unbekannt oder das Ziel bereits belegt ist |

## `AssetRenamer.RenameReport`

```text
static final record AssetRenamer.RenameReport
```

Ergebnis eines Umbenennens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `guid` | `AssetGuid` | GUID des Assets (unverändert) |
| `from` | `Path` | alter relativer Pfad |
| `to` | `Path` | neuer relativer Pfad |
| `referencesRewritten` | `int` | Anzahl umgeschriebener Literale |
| `changedFiles` | `List<Path>` | Dateien, in denen mindestens eine Referenz umgeschrieben wurde (relativ, sortiert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenameReport(AssetGuid guid, Path from, Path to, int referencesRewritten, List<Path> changedFiles)` | Erstellt eine unveränderliche Kopie. | `guid`: GUID<br>`from`: alter Pfad<br>`to`: neuer Pfad<br>`referencesRewritten`: Anzahl umgeschriebener Literale<br>`changedFiles`: geänderte Dateien | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `AssetGuid guid()` | – | – | – | – |
| `Path from()` | – | – | – | – |
| `Path to()` | – | – | – | – |
| `int referencesRewritten()` | – | – | – | – |
| `List<Path> changedFiles()` | – | – | – | – |

## `AssetRuleValidator`

```text
final class AssetRuleValidator
```

Konfigurierbare Validierungsregeln für Assets beim Import (z. B. Maximalgröße, Seitenverhältnis, Namensschema) (`#5705`). Jede Regel trägt eine stabile ID (z. B. `max-size`), ein Pfad-Glob-Muster (wie in `ImportPresetRules`) und eine Prüfbedingung. Verstöße werden als `Violation` gesammelt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetRuleValidator()` | Erzeugt einen leeren Validator. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AssetRuleValidator addRule(AssetRuleValidator.AssetRule rule)` | Fügt eine Validierungsregel hinzu. | `rule`: Regel | dieser Validator | – |
| `AssetRuleValidator.ValidationReport validate(AssetRuleValidator.AssetDescriptor asset)` | Validiert ein einzelnes Asset gegen alle passenden Regeln. | `asset`: Asset-Beschreibung | Bericht | – |
| `AssetRuleValidator.ValidationReport validateAll(Collection<AssetRuleValidator.AssetDescriptor> assets)` | Validiert mehrere Assets gegen alle passenden Regeln. | `assets`: Assets | Bericht | – |

## `AssetRuleValidator.AssetDescriptor`

```text
static final record AssetRuleValidator.AssetDescriptor
```

Beschreibende Metadaten eines zu prüfenden Assets.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `relativePath` | `String` | relativer Asset-Pfad (Trenner `/` oder `\`) |
| `width` | `int` | Bildbreite in Pixeln (0 für Nicht-Bild-Assets) |
| `height` | `int` | Bildhöhe in Pixeln (0 für Nicht-Bild-Assets) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetDescriptor(String relativePath, int width, int height)` | Prüft Pflichtfelder und nicht negative Abmessungen. | `relativePath`: Asset-Pfad<br>`width`: Breite<br>`height`: Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String relativePath()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `AssetRuleValidator.AssetRule`

```text
static final record AssetRuleValidator.AssetRule
```

Einzelne Asset-Validierungsregel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Regel-ID (z. B. `max-size`) |
| `pathPattern` | `Pattern` | kompiliertes Pfad-Muster |
| `check` | `AssetRuleValidator.RuleCheck` | Prüfbedingung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetRule(String id, Pattern pathPattern, AssetRuleValidator.RuleCheck check)` | Prüft Pflichtfelder. | `id`: Regel-ID<br>`pathPattern`: Pfadmuster<br>`check`: Prüfbedingung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AssetRuleValidator.AssetRule maxSize(String glob, int maxWidth, int maxHeight)` | Erzeugt eine Maximalgrößen-Regel (`max-size`). | `glob`: Glob-Muster auf relativen Pfaden<br>`maxWidth`: maximale Breite in Pixeln<br>`maxHeight`: maximale Höhe in Pixeln | Regel | – |
| `static AssetRuleValidator.AssetRule aspectRatio(String glob, double expectedRatio, double tolerance)` | Erzeugt eine Seitenverhältnis-Regel (`aspect-ratio`). | `glob`: Glob-Muster auf relativen Pfaden<br>`expectedRatio`: erwartetes Verhältnis `width / height`<br>`tolerance`: erlaubte absolute Abweichung | Regel | – |
| `static AssetRuleValidator.AssetRule naming(String glob, Pattern fileNameRegex)` | Erzeugt eine Namensschema-Regel (`naming`). | `glob`: Glob-Muster auf relativen Pfaden<br>`fileNameRegex`: Muster für den reinen Dateinamen | Regel | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `Pattern pathPattern()` | – | – | – | – |
| `AssetRuleValidator.RuleCheck check()` | – | – | – | – |

## `AssetRuleValidator.RuleCheck`

```text
static interface AssetRuleValidator.RuleCheck
```

Prüfbedingung einer einzelnen `AssetRule`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String check(AssetRuleValidator.AssetDescriptor asset)` | Prüft ein Asset und liefert eine Fehlermeldung oder `null` bei Erfolg. | `asset`: Asset-Beschreibung | Fehlermeldung oder `null` | – |

## `AssetRuleValidator.ValidationReport`

```text
static final record AssetRuleValidator.ValidationReport
```

Ergebnis eines Validierungslaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `violations` | `List<AssetRuleValidator.Violation>` | gefundene Verstöße in Prüfungsreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ValidationReport(List<AssetRuleValidator.Violation> violations)` | Kopiert die Liste unveränderlich. | `violations`: Verstöße | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean hasErrors()` | Prüft, ob mindestens ein Fehler aufgetreten ist. | – | `true` bei mindestens einem Verstoß | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<AssetRuleValidator.Violation> violations()` | – | – | – | – |

## `AssetRuleValidator.Violation`

```text
static final record AssetRuleValidator.Violation
```

Einzelner Regelverstoß.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ruleId` | `String` | ID der verletzten Regel (z. B. `max-size`) |
| `assetPath` | `String` | normalisierter relativer Asset-Pfad |
| `message` | `String` | verständliche Fehlerbeschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Violation(String ruleId, String assetPath, String message)` | – | `ruleId`<br>`assetPath`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String ruleId()` | – | – | – | – |
| `String assetPath()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `AtomicArtifactWriter`

```text
final class AtomicArtifactWriter
```

Schreibt Artefakte atomar (`#5647`): erst vollständig in eine temporäre Datei in einem eigenen Staging-Verzeichnis, dann `force` auf den Datenträger, zuletzt ein `ATOMIC_MOVE` an den Zielort. Am Zielort existiert damit zu jedem Zeitpunkt entweder die vorherige oder die vollständig neue Datei, nie ein Teilzustand. Bricht der Prozess hart ab, bleibt höchstens eine Datei im Staging-Verzeichnis zurück, das von keinem Leser betrachtet wird und per `sweepStale(Duration)` aufgeräumt wird. Bei `IOException` und `RuntimeException` wird die temporäre Datei sofort gelöscht; ein `Error` (z. B. simulierter Prozessabbruch im Test) lässt sie bewusst liegen. Thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TEMP_PREFIX` | `String` | `".tmp-"` | Präfix temporärer Dateien. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AtomicArtifactWriter(Path tempDirectory)` | Erstellt einen Schreiber ohne Fehlerinjektion. | `tempDirectory`: Staging-Verzeichnis auf demselben Dateisystem wie die Ziele | `IOException`: wenn das Verzeichnis nicht angelegt werden kann |
| `AtomicArtifactWriter(Path tempDirectory, AtomicArtifactWriter.Probe probe)` | Erstellt einen Schreiber mit Fehlerinjektion. | `tempDirectory`: Staging-Verzeichnis auf demselben Dateisystem wie die Ziele<br>`probe`: Beobachter je Schreibstufe | `IOException`: wenn das Verzeichnis nicht angelegt werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void write(Path target, byte[] data)` | Schreibt `data` atomar nach `target` (legt Elternordner an, ersetzt eine vorhandene Datei). | `target`: Zielpfad<br>`data`: Inhalt | – | `IOException`: bei Schreibfehlern; das Ziel bleibt dann unverändert |
| `int sweepStale(Duration minimumAge)` | Löscht liegengebliebene temporäre Dateien (Reste eines abgebrochenen Prozesses). | `minimumAge`: Mindestalter; jüngere Dateien könnten zu einem laufenden Schreibvorgang gehören | Anzahl gelöschter Dateien | `IOException`: bei Lesefehlern des Verzeichnisses |
| `Path tempDirectory()` | Liefert das Staging-Verzeichnis. | – | Verzeichnis temporärer Dateien | – |

## `AtomicArtifactWriter.Probe`

```text
static interface AtomicArtifactWriter.Probe
```

Beobachter für Fehlerinjektion in Tests; darf Exceptions oder Errors werfen, um einen Abbruch zu simulieren.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NONE` | `AtomicArtifactWriter.Probe` | – | Probe ohne Wirkung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void reached(AtomicArtifactWriter.Stage stage, Path target, long bytesWritten)` | Wird an jeder `Stage` aufgerufen. | `stage`: Schreibstufe<br>`target`: endgültiger Zielpfad<br>`bytesWritten`: bis dahin in die temporäre Datei geschriebene Bytes | – | `IOException`: zur Simulation eines Schreibfehlers |

## `AtomicArtifactWriter.Stage`

```text
static final enum AtomicArtifactWriter.Stage
```

Schreibstufen, an denen eine `Probe` den Ablauf unterbrechen kann.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CHUNK_WRITTEN` | Nach jedem geschriebenen Block der temporären Datei. |
| `BEFORE_MOVE` | Temporäre Datei vollständig geschrieben und synchronisiert, Umbenennen steht bevor. |
| `AFTER_MOVE` | Zieldatei ist atomar ersetzt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AtomicArtifactWriter.Stage[] values()` | – | – | – | – |
| `static AtomicArtifactWriter.Stage valueOf(String name)` | – | `name` | – | – |

## `AudioImporter`

```text
final class AudioImporter implements AssetImporter
```

Audio-Importer mit EBU-R128-Normalisierung (`#5637`): liest WAV, FLAC (reines Java), MP3 und Ogg Vorbis, misst die gegatete integrierte Lautheit (`LoudnessMeter`, ITU-R BS.1770-4), verstärkt auf die Ziel-Lautheit der `Category` (BGM −16 LUFS) und begrenzt Spitzen über den `TruePeakLimiter` (−1 dBTP). Die Verstärkung wird iterativ nachgeregelt, bis die gemessene Lautheit des Ergebnisses höchstens `{@value #TOLERANCE_LU}` LU vom Ziel abweicht; bei den verlustbehafteten Codecs wird dazu das tatsächlich kodierte Artefakt zurückgelesen und gemessen. Ausgabe je Einstellung `{@value #KEY_CODEC}`: `vorbis` (Ogg Vorbis, Standard), `opus` (Ogg Opus) oder `pcm` (16-Bit-WAV). Vorbis/Opus-Kodierung sowie MP3-Dekodierung laufen über die `FfmpegBridge`, weil das JDK weder Encoder noch MP3-Decoder bietet; fehlt `ffmpeg`, wird mit `IllegalStateException` abgebrochen (WAV/FLAC mit `pcm` bleiben ohne externe Programme möglich). Artefakte: `{@value #ARTIFACT_AUDIO_OGG}` bzw. `{@value #ARTIFACT_AUDIO_WAV}` und `{@value #ARTIFACT_META}`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ID` | `String` | `"kagayaki.audio.normalized"` | Importer-ID. |
| `ARTIFACT_AUDIO_OGG` | `String` | `"audio.ogg"` | Artefaktname bei Vorbis/Opus. |
| `ARTIFACT_AUDIO_WAV` | `String` | `"audio.wav"` | Artefaktname bei PCM. |
| `ARTIFACT_META` | `String` | `"audio.meta"` | Artefaktname der Messwerte (Schlüssel=Wert je Zeile). |
| `KEY_CATEGORY` | `String` | `"audio.category"` | Einstellung: Kategorie (`bgm`, `se`, `voice`). |
| `KEY_CODEC` | `String` | `"audio.codec"` | Einstellung: Zielcodec (`vorbis`, `opus`, `pcm`). |
| `KEY_KBPS` | `String` | `"audio.kbps"` | Einstellung: Bitrate in kbit/s für Vorbis/Opus. |
| `TOLERANCE_LU` | `double` | `0.2` | Zulässige Abweichung der gemessenen Lautheit vom Ziel in LU. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioImporter(FfmpegBridge bridge)` | Erzeugt einen Importer. | `bridge`: Prozessbrücke für MP3-Dekodierung und Vorbis/Opus-Kodierung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | – | – | – | – |
| `int version()` | – | – | – | – |
| `void importAsset(byte[] source, ImportSettings settings, ImportContext context)` | – | `source`<br>`settings`<br>`context` | – | – |
| `static double measure(float[] interleaved, int channels, int sampleRate)` | Misst die gegatete integrierte Lautheit interleavter Samples. | `interleaved`: interleavte Samples in `[-1, 1]`<br>`channels`: Kanalzahl<br>`sampleRate`: Abtastrate in Hz | integrierte Lautheit in LUFS (`-Infinity` bei Stille) | – |
| `static AudioImporter.Normalized normalize(float[] interleaved, int channels, int sampleRate, double targetLufs)` | Verstärkt Samples auf eine Ziel-Lautheit und begrenzt den True-Peak auf −1 dBTP. Die Verstärkung wird nachgeregelt, bis die Lautheit des begrenzten Ergebnisses höchstens `{@value #TOLERANCE_LU}` LU / 2 abweicht (oder die Begrenzung das Ziel unerreichbar macht). | `interleaved`: interleavte Quellsamples<br>`channels`: Kanalzahl<br>`sampleRate`: Abtastrate in Hz<br>`targetLufs`: Ziel-Lautheit in LUFS | Ergebnis mit gemessenen Werten | – |

## `AudioImporter.Category`

```text
static final enum AudioImporter.Category
```

Audiokategorie mit Ziel-Lautheit.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BGM` | Hintergrundmusik, −16 LUFS. |
| `SE` | Soundeffekte, −20 LUFS. |
| `VOICE` | Sprachausgabe, −19 LUFS. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AudioImporter.Category[] values()` | – | – | – | – |
| `static AudioImporter.Category valueOf(String name)` | – | `name` | – | – |
| `double targetLufs()` | Ziel-Lautheit. | – | integrierte Lautheit in LUFS | – |

## `AudioImporter.Normalized`

```text
static final record AudioImporter.Normalized
```

Ergebnis der Normalisierung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `samples` | `float[]` | interleavte, verstärkte (und ggf. begrenzte) Float-Samples |
| `sourceLufs` | `double` | gemessene Lautheit vor der Verstärkung |
| `outputLufs` | `double` | gemessene Lautheit der Samples |
| `gainDb` | `double` | angewandte Verstärkung in dB |
| `truePeakDbtp` | `double` | True-Peak der Samples |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Normalized(float[] samples, double sourceLufs, double outputLufs, double gainDb, double truePeakDbtp)` | – | `samples`<br>`sourceLufs`<br>`outputLufs`<br>`gainDb`<br>`truePeakDbtp` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] samples()` | – | – | – | – |
| `double sourceLufs()` | – | – | – | – |
| `double outputLufs()` | – | – | – | – |
| `double gainDb()` | – | – | – | – |
| `double truePeakDbtp()` | – | – | – | – |

## `AudioLoopDetector`

```text
final class AudioLoopDetector
```

Erkennt Audio-Loop-Punkte in WAV-`smpl`-Chunks sowie in Ogg-Vorbis-/Opus-Kommentartags (`LOOPSTART`, `LOOPLENGTH`, `LOOPEND`), speichert sie in `ImportSettings` und bietet ein nahtloses Sample-Looping mit optionaler Kreuzblende (`#5668`). Reines Java ohne native Bibliotheken oder externe Programme.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `KEY_LOOP_START` | `String` | `"audio.loop.start"` | Einstellungsschlüssel für den Loop-Startframe in `ImportSettings`. |
| `KEY_LOOP_LENGTH` | `String` | `"audio.loop.length"` | Einstellungsschlüssel für die Loop-Länge in Frames in `ImportSettings`. |
| `KEY_LOOP_COUNT` | `String` | `"audio.loop.count"` | Einstellungsschlüssel für die Wiederholungsanzahl (0 = endlos) in `ImportSettings`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<AudioLoopDetector.LoopPoints> detect(byte[] audioBytes)` | Erkennt Loop-Punkte automatisch anhand des Dateikopfs (WAV `smpl` oder Ogg Vorbis/Opus). | `audioBytes`: Rohbytes der Audiodatei | Loop-Punkte oder leer, falls keine vorhanden oder Format unbekannt | – |
| `static Optional<AudioLoopDetector.LoopPoints> detectWavSmpl(byte[] wavBytes)` | Liest den ersten Sample-Loop aus dem RIFF-WAVE-`smpl`-Chunk. | `wavBytes`: WAV-Bytes | Loop-Punkte oder leer | – |
| `static Optional<AudioLoopDetector.LoopPoints> detectOggTags(byte[] oggBytes)` | Liest `LOOPSTART`/`LOOPLENGTH` (bzw. `LOOPEND`) aus den Kommentarpaketen eines Ogg-Vorbis- oder Ogg-Opus-Streams. `LOOPEND` wird ohne `LOOPLENGTH` als exklusiver Endframe interpretiert. | `oggBytes`: Ogg-Bytes | Loop-Punkte oder leer | – |
| `static float[] renderLooped(float[] interleaved, int channels, AudioLoopDetector.LoopPoints loop, int totalOutputFrames, int crossfadeFrames)` | Erzeugt einen nahtlos geloopten Ausschnitt aus interleavten Samples ab `loop.startFrame()`. Eine optionale kurze Kreuzblende am Schleifenübergang vermeidet Klicks bei nicht nulldurchgangssynchronen Wellenformen. | `interleaved`: interleavte Quellsamples<br>`channels`: Kanalzahl (&ge; 1)<br>`loop`: Loop-Grenzen<br>`totalOutputFrames`: Anzahl zu erzeugender Frames<br>`crossfadeFrames`: Länge der Kreuzblende am Schleifenübergang in Frames (0 = harter Schnitt) | geloopte interleavte Samples (`totalOutputFrames * channels`) | – |

## `AudioLoopDetector.LoopPoints`

```text
static final record AudioLoopDetector.LoopPoints
```

Erkannte Loop-Punkte eines Audiostücks in Frames (Sample-Paaren pro Kanal).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startFrame` | `long` | inklusiver Startframe (&ge; 0) |
| `lengthFrames` | `long` | Länge der Schleife in Frames (&gt; 0) |
| `playCount` | `int` | Wiederholungsanzahl (0 = unendlich, gemäß WAV-`smpl`-Konvention) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LoopPoints(long startFrame, long lengthFrames, int playCount)` | Prüft Gültigkeit der Loop-Grenzen. | `startFrame`: Startframe<br>`lengthFrames`: Länge in Frames<br>`playCount`: Wiederholungsanzahl | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long endFrameExclusive()` | Exklusiver Endframe (`startFrame + lengthFrames`). | – | exklusiver Endframe | – |
| `ImportSettings applyTo(ImportSettings settings)` | Schreibt diese Loop-Punkte in die gegebenen `ImportSettings`. | `settings`: Ausgangseinstellungen | neue Einstellungen mit gesetzten Loop-Metadaten | – |
| `static Optional<AudioLoopDetector.LoopPoints> fromSettings(ImportSettings settings)` | Liest gespeicherte Loop-Punkte aus `ImportSettings`. | `settings`: Einstellungen | Loop-Punkte, falls `{@value #KEY_LOOP_START}` und `{@value #KEY_LOOP_LENGTH}` vorhanden sind | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long startFrame()` | – | – | – | – |
| `long lengthFrames()` | – | – | – | – |
| `int playCount()` | – | – | – | – |

## `AudioLoudnessReport`

```text
final class AudioLoudnessReport
```

Erstellt einen Lautheitsbericht über mehrere Audio-Assets (`#5669`): misst pro Track integrierte Lautheit (LUFS, ITU-R BS.1770-4), Lautheitsbereich (LRA in LU nach EBU Tech 3342) und True Peak (dBTP) und markiert Ausreißer (insbesondere True Peak über `{@value #DEFAULT_MAX_TRUE_PEAK_DBTP}` dBTP) als Warnung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MAX_TRUE_PEAK_DBTP` | `double` | `-1.0` | Standard-Warnschwelle für True Peak in dBTP. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AudioLoudnessReport.Report analyze(List<AudioLoudnessReport.TrackInput> tracks)` | Erzeugt einen Bericht mit der Standard-True-Peak-Schwelle von `{@value #DEFAULT_MAX_TRUE_PEAK_DBTP}` dBTP. | `tracks`: zu prüfende Tracks | Bericht | – |
| `static AudioLoudnessReport.Report analyze(List<AudioLoudnessReport.TrackInput> tracks, double maxTruePeakDbtp)` | Erzeugt einen Bericht mit expliziter True-Peak-Schwelle. | `tracks`: zu prüfende Tracks<br>`maxTruePeakDbtp`: maximale zulässige True-Peak-Grenze in dBTP | Bericht | – |
| `static AudioLoudnessReport.TrackReport analyzeTrack(AudioLoudnessReport.TrackInput track, double maxTruePeakDbtp)` | Misst einen einzelnen Track. | `track`: Eingangsdaten<br>`maxTruePeakDbtp`: maximale zulässige True-Peak-Grenze in dBTP | Einzelergebnis | – |

## `AudioLoudnessReport.Report`

```text
static final record AudioLoudnessReport.Report
```

Gesamtbericht über alle geprüften Audio-Assets.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `maxTruePeakDbtp` | `double` | verwendete True-Peak-Warnschwelle in dBTP |
| `tracks` | `List<AudioLoudnessReport.TrackReport>` | Einzelergebnisse in Eingabereihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(double maxTruePeakDbtp, List<AudioLoudnessReport.TrackReport> tracks)` | Kopiert die Trackliste unveränderlich. | `maxTruePeakDbtp`: Schwellenwert<br>`tracks`: Einzelergebnisse | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<AudioLoudnessReport.TrackReport> warningTracks()` | Liefert alle Tracks mit mindestens einer Warnung. | – | Warnungs-Tracks | – |
| `boolean hasWarnings()` | Prüft, ob mindestens eine Warnung aufgetreten ist. | – | `true` bei mindestens einer Warnung | – |
| `String toText()` | Formatiert den Bericht als lesbaren Text. | – | mehrzeiliger Textbericht | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double maxTruePeakDbtp()` | – | – | – | – |
| `List<AudioLoudnessReport.TrackReport> tracks()` | – | – | – | – |

## `AudioLoudnessReport.TrackInput`

```text
static final record AudioLoudnessReport.TrackInput
```

Eingangsdaten eines einzelnen Audio-Tracks.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | relativer Asset-Pfad |
| `interleaved` | `float[]` | interleavte Samples in `[-1, 1]` |
| `channels` | `int` | Kanalzahl (&ge; 1) |
| `sampleRate` | `int` | Abtastrate in Hz (&ge; 8000) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TrackInput(String path, float[] interleaved, int channels, int sampleRate)` | Prüft Pflichtangaben und kopiert die Samples. | `path`: Pfad<br>`interleaved`: Samples<br>`channels`: Kanalzahl<br>`sampleRate`: Abtastrate | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] interleaved()` | Liefert eine Kopie der interleavten Samples. | – | Samples | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `int channels()` | – | – | – | – |
| `int sampleRate()` | – | – | – | – |

## `AudioLoudnessReport.TrackReport`

```text
static final record AudioLoudnessReport.TrackReport
```

Messergebnis für einen einzelnen Track.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | relativer Asset-Pfad |
| `integratedLufs` | `double` | gegatete integrierte Lautheit in LUFS |
| `loudnessRangeLu` | `double` | Lautheitsbereich in LU (0.0 bei Tracks kürzer als 3 s) |
| `truePeakDbtp` | `double` | maximaler True Peak in dBTP |
| `truePeakWarning` | `boolean` | `true`, wenn `truePeakDbtp` über dem Schwellenwert liegt |
| `warnings` | `List<String>` | lesbare Warnmeldungen für diesen Track |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TrackReport(String path, double integratedLufs, double loudnessRangeLu, double truePeakDbtp, boolean truePeakWarning, List<String> warnings)` | Kopiert die Warnliste unveränderlich. | `path`: Pfad<br>`integratedLufs`: integrierte Lautheit<br>`loudnessRangeLu`: Lautheitsbereich<br>`truePeakDbtp`: True Peak<br>`truePeakWarning`: True-Peak-Warnung aktiv<br>`warnings`: Warnungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `double integratedLufs()` | – | – | – | – |
| `double loudnessRangeLu()` | – | – | – | – |
| `double truePeakDbtp()` | – | – | – | – |
| `boolean truePeakWarning()` | – | – | – | – |
| `List<String> warnings()` | – | – | – | – |

## `ByteLoadProgressEstimator`

```text
final class ByteLoadProgressEstimator
```

Schätzt den Ladefortschritt anhand erwarteter Bytegrößen und Dekodierkosten statt nach bloßer Asset-Anzahl (`#5696`). Ein einzelnes 40-MB-Asset wiegt entsprechend mehr als viele 10-KB-Dateien, sodass der Fortschrittsbalken annähernd linear zur tatsächlichen Ladezeit verläuft. Der gemeldete Fortschritt ist monoton steigend in `[0.0, 1.0]`. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ByteLoadProgressEstimator()` | Erzeugt einen leeren Fortschrittsschätzer. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(String assetId, long expectedBytes)` | Registriert ein zu ladendes Asset mit Dekodiergewicht `1.0`. | `assetId`: eindeutige Asset-Kennung<br>`expectedBytes`: erwartete Bytegröße (&ge; 0) | – | – |
| `void register(String assetId, long expectedBytes, double decodeCostFactor)` | Registriert ein zu ladendes Asset mit Bytegröße und Dekodierkostenfaktor. | `assetId`: eindeutige Asset-Kennung<br>`expectedBytes`: erwartete Bytegröße (&ge; 0)<br>`decodeCostFactor`: Faktor für Dekodieraufwand (&gt; 0, z. B. `1.0` roh, `2.0` komprimiert) | – | – |
| `void reportBytesLoaded(String assetId, long bytesLoaded)` | Meldet gelesene Bytes für ein registriertes Asset (werden auf `expectedBytes` begrenzt). | `assetId`: Asset-Kennung<br>`bytesLoaded`: bisher geladene Bytes (&ge; 0) | – | – |
| `void markCompleted(String assetId)` | Markiert ein Asset als vollständig geladen und dekodiert. | `assetId`: Asset-Kennung | – | – |
| `double progress()` | Berechnet den geschätzten Gesamtfortschritt in `[0.0, 1.0]` (monoton nicht fallend). | – | Fortschrittswert; `1.0`, wenn keine Kosten registriert sind | – |
| `double totalCost()` | Liefert die gewichteten Gesamtkosten aller registrierten Assets. | – | Gesamtkosten | – |

## `ChapterSizeReport`

```text
final class ChapterSizeReport
```

Erstellt einen Größenbericht von Artefakten aufgeschlüsselt nach Kapitel, Asset-Typ und Sprache sowie das Delta gegenüber einem früheren Build (`#5707`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ChapterSizeReport.Report generate(Collection<ChapterSizeReport.AssetSizeEntry> current)` | Erzeugt einen Bericht ohne Vergleich zum vorherigen Build. | `current`: aktuelle Artefakte | Bericht | – |
| `static ChapterSizeReport.Report generate(Collection<ChapterSizeReport.AssetSizeEntry> current, Map<String, Long> previousBytesByChapter)` | Erzeugt einen Bericht mit Vergleich der Kapitelgrößen gegen den vorherigen Build. | `current`: aktuelle Artefakte<br>`previousBytesByChapter`: Kapitelgrößen des letzten Builds in Bytes | Bericht | – |

## `ChapterSizeReport.AssetSizeEntry`

```text
static final record ChapterSizeReport.AssetSizeEntry
```

Einzelner Artefakt-Größeneintrag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | relativer Pfad |
| `chapter` | `String` | Kapitelkennung (z. B. `ch01`) |
| `assetType` | `String` | Asset-Typ (z. B. `texture`, `audio`, `video`) |
| `language` | `String` | Sprachcode (z. B. `de`, `ja`, `common`) |
| `sizeBytes` | `long` | Artefaktgröße in Bytes (&ge; 0) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetSizeEntry(String path, String chapter, String assetType, String language, long sizeBytes)` | Prüft Pflichtfelder und nicht negative Größe. | `path`: Pfad<br>`chapter`: Kapitel<br>`assetType`: Typ<br>`language`: Sprache<br>`sizeBytes`: Größe in Bytes | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `String chapter()` | – | – | – | – |
| `String assetType()` | – | – | – | – |
| `String language()` | – | – | – | – |
| `long sizeBytes()` | – | – | – | – |

## `ChapterSizeReport.Report`

```text
static final record ChapterSizeReport.Report
```

Aggregierter Größenbericht inklusive optionalem Vergleich zum vorherigen Build.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `totalBytes` | `long` | Gesamtgröße in Bytes |
| `bytesByChapter` | `SortedMap<String, Long>` | Summe je Kapitel |
| `bytesByType` | `SortedMap<String, Long>` | Summe je Asset-Typ |
| `bytesByLanguage` | `SortedMap<String, Long>` | Summe je Sprache |
| `deltaByChapter` | `SortedMap<String, Long>` | Differenz je Kapitel gegenüber dem Basis-Build |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(long totalBytes, SortedMap<String, Long> bytesByChapter, SortedMap<String, Long> bytesByType, SortedMap<String, Long> bytesByLanguage, SortedMap<String, Long> deltaByChapter)` | Kopiert alle Maps unveränderlich. | `totalBytes`: Gesamtgröße<br>`bytesByChapter`: Summe je Kapitel<br>`bytesByType`: Summe je Typ<br>`bytesByLanguage`: Summe je Sprache<br>`deltaByChapter`: Delta je Kapitel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toText()` | Formatiert den Bericht als lesbaren Text. | – | Textbericht | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long totalBytes()` | – | – | – | – |
| `SortedMap<String, Long> bytesByChapter()` | – | – | – | – |
| `SortedMap<String, Long> bytesByType()` | – | – | – | – |
| `SortedMap<String, Long> bytesByLanguage()` | – | – | – | – |
| `SortedMap<String, Long> deltaByChapter()` | – | – | – | – |

## `ChunkAssignmentRules`

```text
final class ChunkAssignmentRules
```

Glob-basierte Chunk-Zuordnungsregeln für Download- und Archiv-Chunks (`#5690`). Regeln wie `assets/voice/ja/** -> voice-ja` werden in Definitionsreihenfolge geprüft; die letzte passende Regel gewinnt. Passt keine Regel, greift der konfigurierbare Standard-Chunk (Standard: `{@value #DEFAULT_CHUNK}`). Nutzt dieselbe Glob-Syntax wie `ImportPresetRules`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_CHUNK` | `String` | `"default"` | Name des Standard-Chunks, wenn keine Regel passt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChunkAssignmentRules()` | Erzeugt einen Regelsatz mit dem Standard-Chunk `{@value #DEFAULT_CHUNK}`. | – | – |
| `ChunkAssignmentRules(String defaultChunk)` | Erzeugt einen Regelsatz mit explizitem Standard-Chunk. | `defaultChunk`: Chunk-ID für nicht zugeordnete Assets (nicht leer) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ChunkAssignmentRules parse(String text)` | Parst einen Text-Regelsatz mit Zeilen der Form `<glob> -> <chunkId>` (auch mit `→`) und optionaler `default = <chunkId>`-Zeile sowie `#`-Kommentaren. | `text`: Textdefinition | geparster Regelsatz | `IllegalArgumentException`: bei ungültiger Syntax |
| `ChunkAssignmentRules addRule(String glob, String chunkId)` | Fügt eine Zuordnungsregel hinzu. | `glob`: Glob-Muster auf relativen Pfaden mit `/`<br>`chunkId`: Ziel-Chunk-ID (nicht leer) | dieser Regelsatz | – |
| `String assign(String relativePath)` | Ordnet einen relativen Asset-Pfad genau einem Chunk zu. | `relativePath`: relativer Asset-Pfad (Trenner `/` oder `\`) | Chunk-ID | – |
| `Map<String, List<String>> partition(Collection<String> relativePaths)` | Partitioniert eine Menge von Asset-Pfaden deterministisch nach Chunk-ID. | `relativePaths`: Asset-Pfade | unveränderliche, sortierte Map (Chunk-ID → sortierte Pfadliste) | – |
| `int ruleCount()` | Liefert die Anzahl der Regeln. | – | Regelanzahl | – |

## `CompositeCacheKey`

```text
final class CompositeCacheKey
```

Zusammengesetzter Cache-Schlüssel aus Quell-Hash, Einstellungs-Hash, Importer-ID/-Version, Zielplattform und sortierten Abhängigkeits-Hashes (`#5684`). Jeder Faktor wird längenpräfigiert in den BLAKE3-Hash eingespeist und kann über `changedFactors(CompositeCacheKey)` getrennt gegen einen anderen Schlüssel geprüft werden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CompositeCacheKey(ContentHash sourceHash, ContentHash settingsHash, String importerId, int importerVersion, String targetPlatform, Map<String, ContentHash> dependencyHashes)` | Erzeugt einen neuen zusammengesetzten Cache-Schlüssel. | `sourceHash`: Hash der Quellbytes<br>`settingsHash`: Hash der Importeinstellungen<br>`importerId`: Importer-ID (nicht leer)<br>`importerVersion`: Importer-Version (&ge; 1)<br>`targetPlatform`: Zielplattform-Kennung (nicht leer, wird kleingeschrieben normalisiert)<br>`dependencyHashes`: Abhängigkeitsname bzw. -GUID auf Inhalts-Hash (wird sortiert kopiert) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ContentHash hash()` | Liefert den kombinierten BLAKE3-Hash aller Faktoren. | – | Cache-Schlüssel-Hash | – |
| `ContentHash sourceHash()` | Liefert den Quell-Hash. | – | Quell-Hash | – |
| `ContentHash settingsHash()` | Liefert den Einstellungs-Hash. | – | Einstellungs-Hash | – |
| `String importerId()` | Liefert die Importer-ID. | – | Importer-ID | – |
| `int importerVersion()` | Liefert die Importer-Version. | – | Importer-Version | – |
| `String targetPlatform()` | Liefert die normalisierte Zielplattform. | – | Zielplattform | – |
| `SortedMap<String, ContentHash> dependencyHashes()` | Liefert die sortierten Abhängigkeits-Hashes. | – | unveränderliche, sortierte Map | – |
| `CompositeCacheKey withPlatform(String newPlatform)` | Erzeugt eine Kopie mit geänderter Zielplattform. | `newPlatform`: neue Zielplattform | neuer Schlüssel | – |
| `CompositeCacheKey withSourceHash(ContentHash newSourceHash)` | Erzeugt eine Kopie mit geändertem Quell-Hash. | `newSourceHash`: neuer Quell-Hash | neuer Schlüssel | – |
| `CompositeCacheKey withSettingsHash(ContentHash newSettingsHash)` | Erzeugt eine Kopie mit geändertem Einstellungs-Hash. | `newSettingsHash`: neuer Einstellungs-Hash | neuer Schlüssel | – |
| `CompositeCacheKey withImporterVersion(int newVersion)` | Erzeugt eine Kopie mit geänderter Importer-Version. | `newVersion`: neue Importer-Version | neuer Schlüssel | – |
| `CompositeCacheKey withDependencies(Map<String, ContentHash> newDependencies)` | Erzeugt eine Kopie mit geänderten Abhängigkeits-Hashes. | `newDependencies`: neue Abhängigkeiten | neuer Schlüssel | – |
| `Set<CompositeCacheKey.Factor> changedFactors(CompositeCacheKey other)` | Ermittelt, welche einzelnen Faktoren sich gegenüber `other` unterscheiden. | `other`: Vergleichsschlüssel | unveränderliche Menge der abweichenden Faktoren | – |
| `boolean equals(Object obj)` | – | `obj` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `CompositeCacheKey.Factor`

```text
static final enum CompositeCacheKey.Factor
```

Einzelner Einflussfaktor eines zusammengesetzten Cache-Schlüssels.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SOURCE` | Hash der Quelldatei. |
| `SETTINGS` | Hash der Importeinstellungen. |
| `IMPORTER` | Importer-ID oder -Version. |
| `PLATFORM` | Zielplattform (z. B. `desktop-vulkan`, `web-wasm32`). |
| `DEPENDENCIES` | Hashes der direkten/transitiven Abhängigkeiten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CompositeCacheKey.Factor[] values()` | – | – | – | – |
| `static CompositeCacheKey.Factor valueOf(String name)` | – | `name` | – | – |

## `ContentHasher`

```text
final class ContentHasher implements AutoCloseable
```

BLAKE3-Inhalts-Hashing für Quellen und Artefakte über Memory-Mapping und parallele Baumverarbeitung (`#5628`). Die Eingabe wird in ausgerichtete Blätter aus `leafChunks` Chunks (Standard 1 MiB) zerlegt. Jedes Blatt ist ein vollständiger Teilbaum des BLAKE3-Merkle-Baums, dessen Chaining Value unabhängig berechnet wird; die Blätter werden auf einem `ForkJoinPool` parallel verarbeitet und anschließend linkslastig zur Wurzel verschmolzen. Das Ergebnis ist bitidentisch zum sequentiellen `de.swfdtf.state.Blake3`. Dateien werden in Regionen von 16 Blättern abschnittsweise per `FileChannel#map` eingeblendet (kein Limit durch die 2-GiB-Grenze eines einzelnen Puffers). Die Kompressionsfunktion arbeitet allokationsfrei auf lokalen Variablen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_LEAF_CHUNKS` | `int` | `1024` | Standardgröße eines parallelen Blatts in Chunks (1024 Chunks = 1 MiB). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ContentHasher()` | Erzeugt einen Hasher mit allen verfügbaren Prozessoren und 1-MiB-Blättern. | – | – |
| `ContentHasher(int parallelism, int leafChunks)` | Erzeugt einen Hasher. | `parallelism`: Anzahl Worker-Threads (mindestens 1)<br>`leafChunks`: Chunks je paralleles Blatt (Zweierpotenz, mindestens 1) | `IllegalArgumentException`: bei ungültigen Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ContentHash hash(byte[] data)` | Hasht ein Byte-Array. | `data`: Daten | BLAKE3-Hash | – |
| `ContentHash hash(ByteBuffer buffer)` | Hasht den restlichen Inhalt eines Puffers (Position und Limit bleiben unverändert). | `buffer`: Daten (heap, direkt oder gemappt) | BLAKE3-Hash | – |
| `ContentHash hash(Path file)` | Hasht eine Datei per Memory-Mapping. | `file`: Datei | BLAKE3-Hash | `IOException`: bei Lesefehlern |
| `void close()` | – | – | – | – |

## `DebouncedReimporter`

```text
final class DebouncedReimporter implements AutoCloseable
```

Überwacht einen Asset-Ordner per `WatchService` und löst entprellte Reimporte aus (`#5629`). Jedes Dateiereignis (auch die vielen Schreib-, Umbenennungs- und Löschereignisse, die Bildeditoren beim Speichern erzeugen) verschiebt die Auslösung auf `window` (Standard 300 ms) nach dem letzten Ereignis. Beim Auslösen wird für jede betroffene Datei der BLAKE3-Inhalts-Hash (`ContentHasher`) mit dem zuletzt bekannten verglichen; nur tatsächlich geänderte Dateien gelangen in einen Aufruf des Reimport-Callbacks. Sidecars (`.vmeta`), versteckte und temporäre Dateien (`.tmp`, `.swp`, `.part`, Namen mit `~` oder `.` am Anfang) werden ignoriert; verschwundene Dateien lösen keinen Reimport aus. Hinweis: Unter macOS liefert das JDK nur einen Polling-`WatchService`; dort wird die höchste Abtastrate (2 s) angefordert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_WINDOW` | `Duration` | – | Standard-Bündelungsfenster. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DebouncedReimporter(Path root, Consumer<List<Path>> reimport)` | Erzeugt einen Reimporter mit Standardfenster. | `root`: zu überwachender Asset-Ordner<br>`reimport`: Callback, der mit den geänderten Dateien (relativ zu `root`, sortiert) aufgerufen wird | – |
| `DebouncedReimporter(Path root, Duration window, Consumer<List<Path>> reimport)` | Erzeugt einen Reimporter. | `root`: zu überwachender Asset-Ordner<br>`window`: Ruhezeit nach dem letzten Ereignis<br>`reimport`: Callback für die geänderten Dateien (relativ zu `root`, sortiert) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start()` | Erfasst die Inhalts-Hashes des Ist-Zustands als Basis und beginnt die Überwachung des Baums. | – | – | `IOException`: bei Dateisystemfehlern |
| `void notifyChanged(Path file)` | Meldet eine mögliche Änderung (wird vom Watcher-Thread genutzt; auch für künstliche Ereignisse). | `file`: absoluter oder zu `root` relativer Pfad | – | – |
| `int reimportCount()` | Liefert die Anzahl der ausgelösten Reimporte. | – | Aufrufe des Callbacks | – |
| `Throwable lastError()` | Liefert den letzten Fehler des Callbacks oder der Hash-Berechnung. | – | Fehler oder `null` | – |
| `void close()` | – | – | – | – |

## `DurableKvStore`

```text
final class DurableKvStore implements AutoCloseable
```

Eingebetteter, absturzsicherer Key-Value-Store in reinem Java (`#5622`). Ersatz für H2-MVStore ohne neue Abhängigkeit, mit derselben für die Import-Datenbank relevanten Semantik: atomare, dauerhafte Transaktionen über mehrere Schlüssel, Wiederherstellung nach Absturz ohne Teilzustände und Kompaktierung. Format: • Header `KKV1` (4 Byte), danach Transaktionsdatensätze `[Magic KTX1][int Länge][Payload][int CRC32C(Payload)]`. • Payload: `int opCount` und je Operation `byte op (1 = put, 2 = delete)`, Schlüssel (UTF-8, längenpräfixiert) und bei `put` der Wert (längenpräfixiert). • Ein `Transaction#commit()` schreibt genau einen Datensatz und erzwingt ihn per `FileChannel#force(boolean)` auf das Medium — das ist der Commit-Punkt. • Beim Öffnen werden Datensätze bis zum ersten unvollständigen oder CRC-ungültigen Datensatz eingespielt; der abgerissene Rest wird abgeschnitten. Eine halb geschriebene Transaktion ist damit vollständig unsichtbar. • `compact()` schreibt einen Snapshot in eine temporäre Datei, erzwingt ihn und ersetzt die Logdatei per `ATOMIC_MOVE`; ein Absturz währenddessen hinterlässt die alte oder die neue Datei. Alle öffentlichen Methoden sind thread-sicher (synchronisiert).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DurableKvStore open(Path file)` | Öffnet (oder erzeugt) einen Store und spielt das Log ein. | `file`: Pfad der Store-Datei (Elternordner werden angelegt) | geöffneter Store | `IOException`: bei Ein-/Ausgabefehlern oder fremdem Dateiformat |
| `Optional<byte[]> get(String key)` | Liest einen Wert. | `key`: Schlüssel | Kopie des Werts, falls vorhanden | – |
| `List<String> keys()` | Liefert alle Schlüssel in sortierter Reihenfolge. | – | Schlüsselliste (Kopie) | – |
| `int size()` | Liefert die Anzahl der Einträge. | – | Anzahl | – |
| `DurableKvStore.Transaction begin()` | Startet eine neue Transaktion. Bis zum `Transaction#commit()` ist nichts sichtbar oder persistiert. | – | Transaktion | – |
| `long logSizeBytes()` | Liefert die aktuelle Größe der Logdatei. | – | Bytes | `IOException`: bei Ein-/Ausgabefehlern |
| `long discardedTailBytes()` | Liefert die Anzahl der beim Öffnen verworfenen Bytes eines abgerissenen Log-Endes. | – | verworfene Bytes (0 nach sauberem Schließen) | – |
| `void compact()` | Schreibt den aktuellen Zustand als einzigen Datensatz neu (atomarer Snapshot-Austausch). | – | – | `IOException`: bei Ein-/Ausgabefehlern |
| `void close()` | – | – | – | `IOException` |

## `DurableKvStore.Transaction`

```text
final class DurableKvStore.Transaction
```

Gepufferte Schreibtransaktion. Nicht thread-sicher; nach `commit()` unbrauchbar.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DurableKvStore.Transaction put(String key, byte[] value)` | Setzt einen Wert. | `key`: Schlüssel<br>`value`: Wert (wird kopiert) | diese Transaktion | – |
| `DurableKvStore.Transaction delete(String key)` | Löscht einen Wert. | `key`: Schlüssel | diese Transaktion | – |
| `int size()` | Liefert die Anzahl gepufferter Operationen. | – | Anzahl | – |
| `void commit()` | Schreibt alle Operationen atomar und dauerhaft. | – | – | `IOException`: bei Ein-/Ausgabefehlern (dann ist nichts sichtbar) |
| `void rollback()` | Verwirft die Transaktion. | – | – | – |

## `FfmpegBridge`

```text
final class FfmpegBridge
```

Gekapselte Prozessbrücke zu `ffmpeg` und `ffprobe` (`#5638`, `#5637`). Es werden nur Argumentlisten ohne Shell übergeben (keine Injektion über Dateinamen). Jeder Aufruf hat ein Zeitlimit; bei Überschreitung wird der Prozessbaum beendet. Die Ausgabe (stdout und stderr gemeinsam) wird parallel gelesen, damit volle Pipes den Prozess nicht blockieren, und auf `{@value #MAX_OUTPUT}` Byte begrenzt. Die Programme werden über `-Dkagayaki.ffmpeg=<pfad>`, die Umgebungsvariable `KAGAYAKI_FFMPEG`, den `PATH` oder übliche Installationsorte gefunden; ist keines vorhanden, meldet `isAvailable()` `false`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PROPERTY` | `String` | `"kagayaki.ffmpeg"` | Name der Systemeigenschaft mit dem Pfad zu `ffmpeg`. |
| `ENVIRONMENT` | `String` | `"KAGAYAKI_FFMPEG"` | Name der Umgebungsvariable mit dem Pfad zu `ffmpeg`. |
| `MAX_OUTPUT` | `int` | `8388608` | Obergrenze der gelesenen Prozessausgabe in Byte. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FfmpegBridge(String ffmpeg, String ffprobe, Duration timeout)` | Erzeugt eine Brücke mit expliziten Programmen. | `ffmpeg`: Pfad oder Name von `ffmpeg` (`null` = nicht vorhanden)<br>`ffprobe`: Pfad oder Name von `ffprobe` (`null` = nicht vorhanden)<br>`timeout`: Zeitlimit je Aufruf | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FfmpegBridge discover()` | Sucht `ffmpeg` und `ffprobe` in Systemeigenschaft, Umgebung, `PATH` und Standardverzeichnissen. | – | Brücke (ggf. ohne verfügbare Programme) | – |
| `boolean isAvailable()` | Prüft einmalig, ob `ffmpeg` und `ffprobe` startbar sind. | – | `true`, wenn beide Programme `-version` erfolgreich melden | – |
| `boolean hasEncoder(String encoder)` | Prüft, ob ein Encoder im `ffmpeg` verfügbar ist. | `encoder`: Encodername, z. B. `libvpx-vp9` | `true`, wenn der Encoder gelistet ist | – |
| `FfmpegBridge.Result ffmpeg(List<String> args)` | Führt `ffmpeg` mit den Argumenten aus (ergänzt `-hide_banner -nostdin -y`). | `args`: Argumente ohne Programmnamen | Ergebnis | `IllegalStateException`: wenn `ffmpeg` nicht verfügbar ist |
| `FfmpegBridge.Result ffprobe(List<String> args)` | Führt `ffprobe` mit den Argumenten aus. | `args`: Argumente ohne Programmnamen | Ergebnis | `IllegalStateException`: wenn `ffprobe` nicht verfügbar ist |
| `double frameRate(Path video)` | Liest die mittlere Bildrate des ersten Videostroms. | `video`: Videodatei | Bildrate in Hz | `IllegalArgumentException`: wenn kein Videostrom gefunden wird |
| `List<Double> keyframeTimes(Path video)` | Liefert die Zeitstempel aller Keyframes des ersten Videostroms (Pakete mit Flag `K`). | `video`: Videodatei | Keyframe-Zeiten in Sekunden, aufsteigend | `IllegalArgumentException`: wenn die Datei nicht lesbar ist |

## `FfmpegBridge.Result`

```text
static final record FfmpegBridge.Result
```

Ergebnis eines Prozesslaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `exitCode` | `int` | Exitcode (`-1` bei Zeitüberschreitung) |
| `output` | `String` | stdout und stderr gemeinsam (UTF-8, auf `MAX_OUTPUT` begrenzt) |
| `timedOut` | `boolean` | `true`, wenn das Zeitlimit den Prozess beendet hat |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(int exitCode, String output, boolean timedOut)` | – | `exitCode`<br>`output`<br>`timedOut` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean success()` | Prüft den Erfolg. | – | `true` bei Exitcode 0 ohne Zeitüberschreitung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int exitCode()` | – | – | – | – |
| `String output()` | – | – | – | – |
| `boolean timedOut()` | – | – | – | – |

## `FlacDecoder`

```text
final class FlacDecoder
```

Reiner Java-Decoder für FLAC (`#5637`): STREAMINFO, alle Subframe-Arten (Constant, Verbatim, Fixed, LPC), Rice-Residuen (beide Codierungen, Escape-Partitionen), Wasted-Bits sowie die Stereo-Zerlegungen Left/Side, Side/Right und Mid/Side bei 8 bis 32 Bit Tiefe. Die CRC-8/CRC-16-Prüfsummen der Frames und der MD5 aus STREAMINFO werden nicht ausgewertet; Beschädigungen fallen über Sync-, Längen- und Plausibilitätsprüfungen auf. Streams ohne Gesamtlänge in STREAMINFO werden abgewiesen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isFlac(byte[] bytes)` | Prüft die FLAC-Signatur. | `bytes`: Dateiinhalt | `true` bei Magic `fLaC` | – |
| `static AudioDecoder.DecodedAudio decode(byte[] flac)` | Dekodiert eine FLAC-Datei vollständig. | `flac`: Dateiinhalt | dekodiertes Audio (Float und PCM16 interleaved) | `IOException`: bei ungültigen oder nicht unterstützten Daten |

## `ImportContext`

```text
final class ImportContext
```

Einziger Ausgabekanal eines `AssetImporter` (`#5624`). Sammelt Artefakte (Name → Bytes) und deklarierte Abhängigkeiten auf andere Assets (`#5625`). Artefaktnamen sind auf `[a-z0-9._/-]` beschränkt, eindeutig und werden kanonisch sortiert. Nach dem Versiegeln durch `AssetImporter#execute(AssetImporter, AssetGuid, byte[], ImportSettings)` sind weitere Schreibversuche Fehler. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImportContext(AssetGuid guid)` | Erstellt einen Kontext für ein Asset. | `guid`: GUID des importierten Assets | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AssetGuid guid()` | Liefert die GUID des importierten Assets. | – | GUID | – |
| `void writeArtifact(String name, byte[] data)` | Schreibt ein Artefakt. | `name`: eindeutiger Artefaktname (`[a-z0-9._/-]`, max. 128 Zeichen)<br>`data`: Inhalt (wird kopiert) | – | `IllegalArgumentException`: bei ungültigem oder doppeltem Namen<br>`IllegalStateException`: wenn der Kontext versiegelt ist |
| `void dependsOn(AssetGuid other)` | Deklariert eine Abhängigkeit auf ein anderes Asset (z. B. Karte → Tileset). | `other`: GUID des benötigten Assets | – | `IllegalArgumentException`: bei Selbstabhängigkeit<br>`IllegalStateException`: wenn der Kontext versiegelt ist |
| `boolean isSealed()` | Prüft, ob der Kontext versiegelt ist. | – | `true` nach Abschluss des Imports | – |

## `ImportCycleDetector`

```text
final class ImportCycleDetector
```

Erkennt zyklische Abhängigkeiten in Importketten (z. B. sich gegenseitig referenzierende Prefabs) und meldet den vollständigen Zykluspfad (`#5688`). Arbeitet deterministisch per Tiefensuche in sortierter Knotenreihenfolge.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<List<String>> findCycle(Map<String, ? extends Collection<String>> dependencies)` | Sucht einen Zyklus im Abhängigkeitsgraphen (`asset -> referenzierte Assets`). | `dependencies`: Adjazenzliste der Abhängigkeiten | vollständiger Zykluspfad (z. B. `[a, b, a]`) oder leer, wenn azyklisch | – |
| `static void assertAcyclic(Map<String, ? extends Collection<String>> dependencies)` | Prüft, ob der Abhängigkeitsgraph azyklisch ist, und wirft andernfalls `ImportCycleException` mit dem vollständigen Zykluspfad. | `dependencies`: Adjazenzliste der Abhängigkeiten | – | `ImportCycleException`: bei erkanntem Zyklus |

## `ImportCycleDetector.ImportCycleException`

```text
static final class ImportCycleDetector.ImportCycleException extends IllegalStateException
```

Ausnahme bei erkanntem Abhängigkeitszyklus inklusive vollständigem Zykluspfad.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImportCycleException(List<String> cyclePath)` | Erzeugt die Ausnahme für einen erkannten Zyklus. | `cyclePath`: vollständiger Zyklus (Startknoten steht am Anfang und Ende) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> cyclePath()` | Liefert den vollständigen Zykluspfad. | – | unveränderliche Liste der Knotennamen | – |

## `ImportDatabase`

```text
final class ImportDatabase implements AutoCloseable
```

Transaktionale Import-Datenbank unter `.kagayaki/import.db` (`#5622`). Verwaltet pro Quell-Asset GUID, Importer-ID/-Version, Einstellungs-Hash, Quell-Hash und erzeugte Artefakte (`ImportRecord`). Statt H2-MVStore (neue Abhängigkeit) liegt ein eigener `DurableKvStore` (Append-Log mit CRC32C-geschützten Transaktionsdatensätzen und atomaren Snapshots) darunter: Ein `Batch` wird als genau ein Datensatz geschrieben und ist nach einem Absturz entweder vollständig oder gar nicht vorhanden. Thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `RELATIVE_PATH` | `String` | `".kagayaki/import.db"` | Pfad der Datenbank relativ zum Projektordner. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ImportDatabase open(Path projectRoot)` | Öffnet die Datenbank eines Projekts (`<projectRoot>/.kagayaki/import.db`). | `projectRoot`: Projektordner | geöffnete Datenbank | `IOException`: bei Ein-/Ausgabefehlern |
| `static ImportDatabase openFile(Path dbFile)` | Öffnet eine Datenbank unter einem expliziten Dateipfad. | `dbFile`: Datenbankdatei | geöffnete Datenbank | `IOException`: bei Ein-/Ausgabefehlern |
| `Optional<ImportRecord> get(AssetGuid guid)` | Liest den Eintrag eines Assets. | `guid`: Asset-GUID | Eintrag, falls vorhanden | – |
| `List<ImportRecord> records()` | Liefert alle Einträge, nach GUID-Text sortiert. | – | Einträge | – |
| `int size()` | Liefert die Anzahl der Einträge. | – | Anzahl | – |
| `ImportDatabase.Batch begin()` | Startet einen transaktionalen Batch. | – | Batch | – |
| `void compact()` | Kompaktiert die Datenbankdatei atomar. | – | – | `IOException`: bei Ein-/Ausgabefehlern |
| `long discardedTailBytes()` | Liefert die Anzahl beim Öffnen verworfener Bytes eines abgerissenen Batches. | – | verworfene Bytes | – |
| `void close()` | – | – | – | `IOException` |

## `ImportDatabase.Batch`

```text
static final class ImportDatabase.Batch
```

Atomarer Schreib-Batch über beliebig viele Einträge.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ImportDatabase.Batch put(ImportRecord record)` | Setzt oder ersetzt einen Eintrag. | `record`: Eintrag | dieser Batch | – |
| `ImportDatabase.Batch remove(AssetGuid guid)` | Entfernt einen Eintrag. | `guid`: Asset-GUID | dieser Batch | – |
| `int size()` | Liefert die Anzahl gepufferter Änderungen. | – | Anzahl | – |
| `void commit()` | Schreibt den Batch atomar und dauerhaft. | – | – | `IOException`: bei Ein-/Ausgabefehlern |
| `void rollback()` | Verwirft den Batch. | – | – | – |

## `ImporterDeterminismChecker`

```text
final class ImporterDeterminismChecker
```

Prüft einen `AssetImporter` auf bitidentische Reproduzierbarkeit (`#5685`). Führt denselben Import mindestens zweimal mit identischer GUID, identischer Kopie der Quellbytes und identischen Einstellungen aus und vergleicht Artefaktnamen, Artefaktinhalte sowie deklarierte Abhängigkeiten. Nicht-deterministische Importer (z. B. mit Zeitstempel oder Zufallszahl im Ergebnis) werden mit konkreten Abweichungen gemeldet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ImporterDeterminismChecker.CheckReport verify(AssetImporter importer, AssetGuid guid, byte[] source, ImportSettings settings)` | Führt einen Importer zweimal aus und prüft auf Bitidentität. | `importer`: zu prüfender Importer<br>`guid`: Asset-GUID<br>`source`: Quellbytes<br>`settings`: Importeinstellungen | Prüfbericht | – |
| `static ImporterDeterminismChecker.CheckReport verify(AssetImporter importer, AssetGuid guid, byte[] source, ImportSettings settings, int runs)` | Führt einen Importer `runs`-mal aus und vergleicht jeden Folgelauf mit dem ersten Lauf. | `importer`: zu prüfender Importer<br>`guid`: Asset-GUID<br>`source`: Quellbytes<br>`settings`: Importeinstellungen<br>`runs`: Anzahl der Läufe (&ge; 2) | Prüfbericht | – |

## `ImporterDeterminismChecker.CheckReport`

```text
static final record ImporterDeterminismChecker.CheckReport
```

Ergebnis einer Reproduzierbarkeitsprüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `importerId` | `String` | geprüfte Importer-ID |
| `runs` | `int` | Anzahl durchgeführter Läufe |
| `deterministic` | `boolean` | `true`, wenn alle Läufe bitidentisch waren |
| `baselineFingerprint` | `ContentHash` | Fingerabdruck des ersten Laufs |
| `differences` | `List<String>` | gefundene Abweichungen (leer bei Determinismus) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CheckReport(String importerId, int runs, boolean deterministic, ContentHash baselineFingerprint, List<String> differences)` | Prüft Pflichtfelder und kopiert die Abweichungsliste unveränderlich. | `importerId`: Importer-ID<br>`runs`: Anzahl der Läufe<br>`deterministic`: Determinismus-Ergebnis<br>`baselineFingerprint`: Fingerabdruck des Referenzlaufs<br>`differences`: Abweichungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String importerId()` | – | – | – | – |
| `int runs()` | – | – | – | – |
| `boolean deterministic()` | – | – | – | – |
| `ContentHash baselineFingerprint()` | – | – | – | – |
| `List<String> differences()` | – | – | – | – |

## `ImportPreset`

```text
final record ImportPreset
```

Benannte Gruppe von Importeinstellungen, die über Glob-Regeln (`ImportPresetRules`) zugeordnet wird (`#5632`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name des Presets (`[A-Za-z0-9_-]+`) |
| `settings` | `ImportSettings` | die Einstellungen des Presets |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImportPreset(String name, ImportSettings settings)` | Prüft den Namen. | `name`: Name des Presets<br>`settings`: Einstellungen | `IllegalArgumentException`: bei ungültigem Namen |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `ImportSettings settings()` | – | – | – | – |

## `ImportPresetRules`

```text
final class ImportPresetRules
```

Glob-basierte Zuordnung von `ImportPreset`s zu Asset-Pfaden (`#5632`). Regeln wie `assets/bg/** -> preset:background` werden in Definitionsreihenfolge ausgewertet; passen mehrere Regeln, überschreiben spätere Presets schlüsselweise frühere. Zuletzt überschreiben die Werte der `.vmeta`-Sidecar (`AssetMeta#settings()`) gezielt einzelne Schlüssel. Ein neu angelegtes Asset mit leerer `.vmeta` erhält damit automatisch genau die Einstellungen seines Presets; Änderungen am Preset ändern den Einstellungs-Hash und lösen deshalb in der `AssetImportPipeline` einen Reimport aus. Glob-Syntax über Pfade mit `/`: `*` (innerhalb eines Segments), `**` (über Segmente hinweg; `a/**` passt auf alles unterhalb von `a`, `**``/x` auch auf `x` an der Wurzel) und `?`. Textformat (`parse(String)`): Zeilen `preset.<name>.<schlüssel> = <wert>`, `rule <glob> -> preset:<name>` (auch mit Pfeil `→`) und `#`-Kommentare.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImportPresetRules()` | Erzeugt einen leeren Regelsatz. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ImportPresetRules parse(String text)` | Parst einen Regelsatz aus Text. | `text`: Textformat (siehe Klassenbeschreibung) | Regelsatz | `IllegalArgumentException`: bei Syntaxfehlern oder Regeln auf unbekannte Presets |
| `void definePreset(ImportPreset preset)` | Definiert (oder ersetzt) ein Preset. | `preset`: Preset | – | – |
| `void addRule(String glob, String presetName)` | Fügt eine Regel hinzu. | `glob`: Glob-Muster auf relativen Pfaden mit `/`<br>`presetName`: Name eines definierten Presets | – | `IllegalArgumentException`: wenn das Preset nicht definiert ist |
| `List<String> matchingPresets(String relativePath)` | Liefert die Namen aller auf den Pfad passenden Presets in Regelreihenfolge. | `relativePath`: relativer Pfad (Trenner `/` oder `\`) | Presetnamen (ohne Duplikate) | – |
| `ImportSettings effective(String relativePath, ImportSettings metaSettings)` | Berechnet die wirksamen Einstellungen: Presets der passenden Regeln, darüber die expliziten `.vmeta`-Werte. | `relativePath`: relativer Asset-Pfad<br>`metaSettings`: Einstellungen aus der `.vmeta` | wirksame Einstellungen | – |
| `ImportSettings effective(String relativePath, AssetMeta meta)` | Berechnet die wirksamen Einstellungen für eine Sidecar. | `relativePath`: relativer Asset-Pfad<br>`meta`: Sidecar-Inhalt | wirksame Einstellungen | – |
| `int ruleCount()` | Liefert die Anzahl der Regeln. | – | Regelanzahl | – |

## `ImportRecord`

```text
final record ImportRecord
```

Eintrag der `ImportDatabase` für ein Quell-Asset (`#5622`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `guid` | `AssetGuid` | Asset-GUID |
| `sourcePath` | `String` | relativer Quellpfad zum Importzeitpunkt (informativ) |
| `importerId` | `String` | ID des verwendeten Importers |
| `importerVersion` | `int` | Version des verwendeten Importers |
| `settingsHash` | `ContentHash` | Hash der Importeinstellungen |
| `sourceHash` | `ContentHash` | Hash der Quellbytes |
| `artifacts` | `SortedMap<String, ContentHash>` | erzeugte Artefakte (Name → Inhalts-Hash), sortiert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImportRecord(AssetGuid guid, String sourcePath, String importerId, int importerVersion, ContentHash settingsHash, ContentHash sourceHash, SortedMap<String, ContentHash> artifacts)` | Prüft die Komponenten und kopiert die Artefaktliste unveränderlich. | `guid`: Asset-GUID<br>`sourcePath`: relativer Quellpfad<br>`importerId`: Importer-ID<br>`importerVersion`: Importer-Version<br>`settingsHash`: Einstellungs-Hash<br>`sourceHash`: Quell-Hash<br>`artifacts`: Artefakte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isUpToDate(int currentImporterVersion, ContentHash currentSettingsHash, ContentHash currentSourceHash)` | Prüft, ob der Eintrag noch aktuell ist. | `currentImporterVersion`: aktuelle Importer-Version<br>`currentSettingsHash`: aktueller Einstellungs-Hash<br>`currentSourceHash`: aktueller Quell-Hash | `true`, wenn kein Reimport nötig ist | – |
| `byte[] encode()` | Serialisiert den Eintrag binär. | – | Bytes | – |
| `static ImportRecord decode(byte[] data)` | Liest einen mit `encode()` erzeugten Eintrag. | `data`: Bytes | Eintrag | `IllegalArgumentException`: bei ungültigen Daten |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `AssetGuid guid()` | – | – | – | – |
| `String sourcePath()` | – | – | – | – |
| `String importerId()` | – | – | – | – |
| `int importerVersion()` | – | – | – | – |
| `ContentHash settingsHash()` | – | – | – | – |
| `ContentHash sourceHash()` | – | – | – | – |
| `SortedMap<String, ContentHash> artifacts()` | – | – | – | – |

## `ImportResult`

```text
final record ImportResult
```

Kanonisches Ergebnis eines Importlaufs (`#5624`). Artefakte und Abhängigkeiten sind sortiert; `fingerprint()` hasht Importer-ID/-Version, Quell- und Einstellungs-Hash sowie alle Artefakte in fester Reihenfolge und ist damit auf jedem Rechner identisch, wenn der Importer den Vertrag aus `AssetImporter` einhält. Byte-Arrays werden defensiv kopiert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `guid` | `AssetGuid` | Asset-GUID |
| `importerId` | `String` | Importer-ID |
| `importerVersion` | `int` | Importer-Version |
| `sourceHash` | `ContentHash` | Hash der Quellbytes |
| `settingsHash` | `ContentHash` | Hash der Einstellungen |
| `artifacts` | `SortedMap<String, byte[]>` | Artefakte (Name → Bytes), sortiert |
| `dependencies` | `SortedSet<AssetGuid>` | deklarierte Abhängigkeiten, sortiert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImportResult(AssetGuid guid, String importerId, int importerVersion, ContentHash sourceHash, ContentHash settingsHash, SortedMap<String, byte[]> artifacts, SortedSet<AssetGuid> dependencies)` | Prüft die Komponenten und erstellt tiefe, unveränderliche Kopien. | `guid`: Asset-GUID<br>`importerId`: Importer-ID<br>`importerVersion`: Importer-Version<br>`sourceHash`: Quell-Hash<br>`settingsHash`: Einstellungs-Hash<br>`artifacts`: Artefakte<br>`dependencies`: Abhängigkeiten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SortedMap<String, byte[]> artifacts()` | Liefert eine tiefe Kopie der Artefakte. | – | Artefakte (Name → Bytes) | – |
| `byte[] artifact(String name)` | Liefert ein einzelnes Artefakt. | `name`: Artefaktname | Kopie der Bytes oder `null` | – |
| `SortedMap<String, ContentHash> artifactHashes()` | Liefert die Inhalts-Hashes aller Artefakte. | – | Name → Hash, sortiert | – |
| `ContentHash fingerprint()` | Liefert einen deterministischen Fingerabdruck über das gesamte Ergebnis. | – | BLAKE3-Hash | – |
| `ImportRecord toRecord(String sourcePath)` | Erzeugt den zugehörigen Datenbankeintrag. | `sourcePath`: relativer Quellpfad | Eintrag für die `ImportDatabase` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `AssetGuid guid()` | – | – | – | – |
| `String importerId()` | – | – | – | – |
| `int importerVersion()` | – | – | – | – |
| `ContentHash sourceHash()` | – | – | – | – |
| `ContentHash settingsHash()` | – | – | – | – |
| `SortedSet<AssetGuid> dependencies()` | – | – | – | – |

## `ImportSettings`

```text
final class ImportSettings
```

Unveränderliche, kanonisch sortierte Importeinstellungen eines Assets (`#5623`, `#5624`). Die Byte-Form (`canonicalBytes()`) ist unabhängig von Einfügereihenfolge, Locale und Plattform und dient als Grundlage des Einstellungs-Hashes in der `ImportDatabase`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EMPTY` | `ImportSettings` | – | Leere Einstellungen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ImportSettings of(Map<String, String> values)` | Erzeugt Einstellungen aus einer beliebigen Map. | `values`: Schlüssel/Wert-Paare (Schlüssel ohne `=`, Zeilenumbrüche und Leerraum am Rand) | Einstellungen | `IllegalArgumentException`: bei ungültigen Schlüsseln oder Werten |
| `ImportSettings with(String key, String value)` | Liefert eine Kopie mit gesetztem Wert. | `key`: Schlüssel<br>`value`: Wert | neue Einstellungen | – |
| `String get(String key, String defaultValue)` | Liest einen Wert. | `key`: Schlüssel<br>`defaultValue`: Rückfallwert | Wert oder Rückfallwert | – |
| `int getInt(String key, int defaultValue)` | Liest einen ganzzahligen Wert. | `key`: Schlüssel<br>`defaultValue`: Rückfallwert | Wert oder Rückfallwert | `NumberFormatException`: wenn der gespeicherte Wert keine Zahl ist |
| `boolean getBoolean(String key, boolean defaultValue)` | Liest einen booleschen Wert (`true`/`false`, Groß-/Kleinschreibung egal). | `key`: Schlüssel<br>`defaultValue`: Rückfallwert | Wert oder Rückfallwert | – |
| `SortedMap<String, String> asMap()` | Liefert alle Einträge sortiert und unveränderlich. | – | sortierte Map | – |
| `byte[] canonicalBytes()` | Liefert die kanonische UTF-8-Form (`key=value\n` je Eintrag, nach Schlüssel sortiert). | – | kanonische Bytes | – |
| `ContentHash hash()` | Liefert den BLAKE3-Hash der kanonischen Form. | – | Einstellungs-Hash | – |
| `boolean equals(Object obj)` | – | `obj` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |

## `ImportWarning`

```text
final record ImportWarning
```

Warnung beim Import eines Assets (`#5640`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `String` | Maschinenlesbarer Code, z. B. `{@value #MISSING_REF}` |
| `path` | `String` | betroffener (fehlender) Pfad relativ zum Projektstamm |
| `location` | `String` | Quellstelle innerhalb der importierten Datei, z. B. `material "Skin"` |
| `source` | `String` | Pfad der importierten Quelldatei (`""`, wenn unbekannt) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MISSING_REF` | `String` | `"MISSING_REF"` | Code für eine extern referenzierte, aber nicht vorhandene Datei. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImportWarning(String code, String path, String location, String source)` | Prüft die Pflichtfelder. | `code`<br>`path`<br>`location`<br>`source` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toLine()` | Einzeilige Textform `CODE path=<pfad> at=<quellstelle> in=<quelle>`. | – | Textzeile | – |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String code()` | – | – | – | – |
| `String path()` | – | – | – | – |
| `String location()` | – | – | – | – |
| `String source()` | – | – | – | – |

## `MissingReferenceScanner`

```text
final class MissingReferenceScanner
```

Erkennt beim Import von glTF/GLB, Tiled (TMX/TMJ) und Live2D (`model3.json`) fehlende extern referenzierte Dateien und meldet jede als `ImportWarning` mit Code `{@value ImportWarning#MISSING_REF}`, Pfad und Quellstelle (`#5640`). Quellstellen: bei glTF der Materialname (`material "Name"`, sonst `materials[i]`) je Material, das die fehlende Textur verwendet, sowie `images[i]`/`buffers[i]` für nicht verwendete Bilder und Puffer; bei Tiled Tileset-, Ebenen- und Objektnamen; bei Live2D der JSON-Pfad (`FileReferences.Textures[1]`). Referenzen werden relativ zum Verzeichnis der Quelldatei aufgelöst; `data:`-URIs und URLs mit Schema sind eingebettet bzw. extern und werden nicht geprüft. Pfade, die den Projektstamm verlassen, gelten als fehlend.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ImportWarning> scanGltf(byte[] source, String sourcePath, MissingReferenceScanner.FileAccess files)` | Prüft eine glTF- oder GLB-Datei. | `source`: Dateiinhalt (JSON oder GLB)<br>`sourcePath`: Pfad der Quelldatei relativ zum Projektstamm<br>`files`: Dateizugriff | Warnungen in stabiler Reihenfolge | `IllegalArgumentException`: wenn die Datei kein gültiges glTF ist |
| `static List<ImportWarning> scanTiled(byte[] source, String sourcePath, MissingReferenceScanner.FileAccess files)` | Prüft eine Tiled-Karte (TMX oder TMJ), einschließlich extern referenzierter Tilesets. | `source`: Dateiinhalt<br>`sourcePath`: Pfad der Quelldatei relativ zum Projektstamm<br>`files`: Dateizugriff | Warnungen in stabiler Reihenfolge | `IllegalArgumentException`: wenn die Datei nicht lesbar ist |
| `static List<ImportWarning> scanLive2d(byte[] source, String sourcePath, MissingReferenceScanner.FileAccess files)` | Prüft eine Live2D-`model3.json`. | `source`: Dateiinhalt<br>`sourcePath`: Pfad der Quelldatei relativ zum Projektstamm<br>`files`: Dateizugriff | Warnungen in stabiler Reihenfolge | `IllegalArgumentException`: wenn die Datei kein gültiges JSON ist |

## `MissingReferenceScanner.FileAccess`

```text
static interface MissingReferenceScanner.FileAccess
```

Dateizugriff relativ zum Projektstamm.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean exists(String path)` | Prüft, ob eine Datei existiert. | `path`: Pfad relativ zum Projektstamm (Schrägstriche) | `true`, wenn vorhanden | – |
| `byte[] read(String path)` | Liest eine Datei. | `path`: Pfad relativ zum Projektstamm | Inhalt oder `null`, wenn nicht vorhanden | – |
| `static MissingReferenceScanner.FileAccess of(Path root)` | Dateizugriff auf ein Verzeichnis im Dateisystem. | `root`: Projektstamm | Zugriff | – |

## `Moc3Importer`

```text
final class Moc3Importer implements AssetImporter
```

Importer für Live2D-Cubism-Modelle (`#5636`): liest den `.moc3`-Header und die `model3.json`, prüft die Cubism-Version und extrahiert Parameter, Parts und Drawables. Quelle ist entweder eine `.moc3`-Datei (Magic `MOC3`) oder eine `model3.json`, deren `FileReferences.Moc` über den Resolver zu den moc3-Bytes aufgelöst wird. Artefakt `{@value #ARTIFACT}` ist `Moc3Model#toSettings()` in kanonischer Textform; `Moc3Model#applyTo(AssetMeta)` übernimmt dieselben Werte in die `.vmeta`. Layout nach der öffentlichen Beschreibung des Formats (OpenL2D/moc3ingbird `moc3.hexpat`): Header 64 Byte (Magic, Versionsbyte 1–5, Big-Endian-Flag), Section-Offset-Tabelle bei `0x40` aus `u32`-Offsets, Count-Info-Tabelle mit Zählern (Parts, Deformer, Warp, Rotation, Art-Meshes, Parameter …), IDs als feste 64-Byte-Felder. Da die Tabelle je nach Cubism-Version Platzhalter-Slots („runtime space“) vor den ID-Feldern führt, werden beide bekannten Slot-Belegungen gegen die Dateiinhalte validiert (Offsets im Bereich, gültige ID-Zeichen); passt keine, wird die Datei als beschädigt abgewiesen. Bekannte Einschränkung: es lag kein offiziell exportiertes Cubism-Modell zur Verifikation vor.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ID` | `String` | `"kagayaki.model.moc3"` | Importer-ID. |
| `ARTIFACT` | `String` | `"model.meta"` | Name des Metadaten-Artefakts. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Moc3Importer()` | Erzeugt einen Importer, der nur direkte `.moc3`-Quellen versteht. | – | – |
| `Moc3Importer(Function<String, byte[]> resolver)` | Erzeugt einen Importer mit Auflösung der moc3-Datei einer `model3.json`. | `resolver`: liefert die Bytes zu einem `FileReferences.Moc`-Pfad oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | – | – | – | – |
| `int version()` | – | – | – | – |
| `void importAsset(byte[] source, ImportSettings settings, ImportContext context)` | – | `source`<br>`settings`<br>`context` | – | – |
| `static Moc3Model extract(byte[] source, Function<String, byte[]> resolver)` | Extrahiert die Modellmetadaten aus einer moc3- oder model3.json-Quelle. | `source`: moc3- oder model3.json-Bytes<br>`resolver`: Auflösung der moc3-Datei bei model3.json (darf `null` sein) | Metadaten | `IllegalArgumentException`: bei unbekannter Version, beschädigten oder unlesbaren Daten |

## `Moc3Model`

```text
final record Moc3Model
```

Aus einem Live2D-Cubism-Modell (`.moc3` und optional `model3.json`) extrahierte Metadaten (`#5636`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `formatVersion` | `int` | Versionsbyte der moc3-Datei (1 = Cubism 3.0 … 5 = Cubism 5.0) |
| `cubismVersion` | `String` | lesbare Cubism-Version, z. B. `4.0` |
| `parameters` | `List<Moc3Model.Parameter>` | vollständige Parameterliste in Dateireihenfolge |
| `parts` | `List<String>` | Part-IDs |
| `drawables` | `List<String>` | Drawable-(Art-Mesh-)IDs in Dateireihenfolge |
| `mocFile` | `String` | Dateiname der moc3 laut `model3.json` (leer ohne model3) |
| `textures` | `List<String>` | Texturdateien laut `model3.json` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Moc3Model(int formatVersion, String cubismVersion, List<Moc3Model.Parameter> parameters, List<String> parts, List<String> drawables, String mocFile, List<String> textures)` | Kopiert die Listen. | `formatVersion`: Versionsbyte<br>`cubismVersion`: Cubism-Version<br>`parameters`: Parameter<br>`parts`: Parts<br>`drawables`: Drawables<br>`mocFile`: moc3-Dateiname<br>`textures`: Texturen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ImportSettings toSettings()` | Erzeugt die flachen Einstellungswerte für die `.vmeta` (Schlüssel wie `parameter.0.id`). | – | sortierte Einstellungen | – |
| `AssetMeta applyTo(AssetMeta meta)` | Schreibt die extrahierten Werte in eine Sidecar (bestehende Schlüssel gleichen Namens werden ersetzt, übrige Einstellungen bleiben). | `meta`: bisheriger Sidecar-Inhalt | neue Sidecar mit denselben GUID und Importer-ID | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int formatVersion()` | – | – | – | – |
| `String cubismVersion()` | – | – | – | – |
| `List<Moc3Model.Parameter> parameters()` | – | – | – | – |
| `List<String> parts()` | – | – | – | – |
| `List<String> drawables()` | – | – | – | – |
| `String mocFile()` | – | – | – | – |
| `List<String> textures()` | – | – | – | – |

## `Moc3Model.Parameter`

```text
static final record Moc3Model.Parameter
```

Ein Cubism-Parameter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Parameter-ID, z. B. `ParamAngleX` |
| `min` | `float` | Minimalwert |
| `max` | `float` | Maximalwert |
| `defaultValue` | `float` | Standardwert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Parameter(String id, float min, float max, float defaultValue)` | – | `id`<br>`min`<br>`max`<br>`defaultValue` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `float min()` | – | – | – | – |
| `float max()` | – | – | – | – |
| `float defaultValue()` | – | – | – | – |

## `PpmTextureImporter`

```text
final class PpmTextureImporter implements AssetImporter
```

Deterministischer Referenz-Importer für Netpbm-Bilder (PPM `P3`/`P6`, PGM `P2`/`P5`) (`#5624`). Erzeugt das Artefakt `texture.rgba`: Header `KTEX` (Little Endian: Breite, Höhe, Mip-Anzahl) gefolgt von allen Mip-Stufen als RGBA8. Mip-Stufen entstehen per 2×2-Box-Filter in reiner Ganzzahl-Arithmetik (`(a+b+c+d+2)/4`), ungerade Kanten werden geklemmt. Einstellungen: `mipmaps` (Standard `true`) und `flipY` (Standard `false`). Kein AWT, keine Gleitkommazahlen, keine Umgebungsabhängigkeit.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ID` | `String` | `"kagayaki.texture.netpbm"` | Importer-ID. |
| `ARTIFACT` | `String` | `"texture.rgba"` | Name des erzeugten Artefakts. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PpmTextureImporter()` | Erstellt den Importer. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | – | – | – | – |
| `int version()` | – | – | – | – |
| `void importAsset(byte[] source, ImportSettings settings, ImportContext context)` | – | `source`<br>`settings`<br>`context` | – | – |

## `ReferenceCheckedImporter`

```text
final class ReferenceCheckedImporter implements AssetImporter
```

Dekorator, der nach dem eigentlichen Import alle extern referenzierten Dateien prüft (`#5640`) und Warnungen als Artefakt `{@value #ARTIFACT}` (eine Zeile je Warnung) ablegt. Der Pfad der Quelldatei (für relative Referenzen und die Quellstelle) kommt aus der Einstellung `{@value #KEY_SOURCE}`. Der Import selbst wird nicht verändert; ohne Warnungen entsteht kein Artefakt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ARTIFACT` | `String` | `"import.warnings"` | Artefaktname der Warnungen. |
| `KEY_SOURCE` | `String` | `"import.source"` | Einstellung: Pfad der Quelldatei relativ zum Projektstamm. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReferenceCheckedImporter(AssetImporter delegate, ReferenceCheckedImporter.Kind kind, MissingReferenceScanner.FileAccess files)` | Erzeugt den Dekorator. | `delegate`: eigentlicher Importer<br>`kind`: Quellformat<br>`files`: Dateizugriff für die Prüfung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | – | – | – | – |
| `int version()` | – | – | – | – |
| `void importAsset(byte[] source, ImportSettings settings, ImportContext context)` | – | `source`<br>`settings`<br>`context` | – | – |

## `ReferenceCheckedImporter.Kind`

```text
static final enum ReferenceCheckedImporter.Kind
```

Quellformat, dessen Referenzen geprüft werden.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GLTF` | glTF 2.0 / GLB. |
| `TILED` | Tiled TMX/TMJ. |
| `LIVE2D` | Live2D `model3.json`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ReferenceCheckedImporter.Kind[] values()` | – | – | – | – |
| `static ReferenceCheckedImporter.Kind valueOf(String name)` | – | `name` | – | – |

## `RemoteArtifactCache`

```text
final class RemoteArtifactCache
```

HTTP-Client für einen geteilten Team-Artefakt-Cache (`#5682`). Lädt und veröffentlicht Einträge (`GET/PUT /entries/<hex>`) und Inhalts-Blobs (`GET/PUT /blobs/<hex>`) kompatibel zum Layout von `ArtifactCache`. Alle geladenen Blobs werden gegen ihren BLAKE3-Hash geprüft; beschädigte Antworten oder Netzwerkfehler werden sauber als Fehltreffer behandelt, sodass der lokale Import unverändert weiterläuft. Ein eingebetteter `CacheServer` dient für lokale Teams oder automatisierte Tests ohne externe Infrastruktur.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RemoteArtifactCache(URI baseUri)` | Erzeugt einen Remote-Cache-Client mit Standard-`HttpClient`. | `baseUri`: Basis-URI des Cache-Servers (z. B. `http://127.0.0.1:8080`) | – |
| `RemoteArtifactCache(URI baseUri, HttpClient client)` | Erzeugt einen Remote-Cache-Client mit übergebenem `HttpClient`. | `baseUri`: Basis-URI des Cache-Servers<br>`client`: HTTP-Client | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<ImportResult> load(ArtifactCache localCache, AssetGuid guid, String importerId, int importerVersion, ContentHash sourceHash, ContentHash settingsHash)` | Lädt ein Importergebnis zunächst aus dem lokalen Cache und bei Fehltreffer aus dem Remote-Cache (inklusive Ablage im lokalen Cache). | `localCache`: lokaler Artefakt-Cache<br>`guid`: Asset-GUID für das zurückgegebene Ergebnis<br>`importerId`: Importer-ID<br>`importerVersion`: Importer-Version<br>`sourceHash`: Quell-Hash<br>`settingsHash`: Einstellungs-Hash | Ergebnis bei lokalem oder entferntem Treffer, sonst leer | – |
| `boolean fetchEntry(ArtifactCache localCache, ContentHash key)` | Lädt einen einzelnen Cache-Eintrag samt fehlenden Blobs vom Server in den lokalen Cache. | `localCache`: lokaler Cache<br>`key`: Cache-Schlüssel | `true`, wenn der Eintrag vollständig und hash-geprüft geladen wurde | – |
| `int pushAll(ArtifactCache localCache)` | Veröffentlicht alle Einträge und zugehörigen Blobs eines lokalen Caches auf dem Remote-Server. | `localCache`: lokaler Cache | Anzahl hochgeladener Einträge | `IOException`: bei Lesefehlern im lokalen Cache |
| `long localHits()` | Anzahl lokaler Cache-Treffer. | – | Zähler | – |
| `long remoteHits()` | Anzahl Treffer aus dem Remote-Cache. | – | Zähler | – |
| `long remoteMisses()` | Anzahl Fehltreffer (weder lokal noch remote vorhanden/gültig). | – | Zähler | – |
| `long uploads()` | Anzahl erfolgreich hochgeladener Einträge. | – | Zähler | – |

## `RemoteArtifactCache.CacheServer`

```text
static final class RemoteArtifactCache.CacheServer implements AutoCloseable
```

Eingebetteter HTTP-Cache-Server auf Basis des JDK-`HttpServer` für lokale Teams und Tests.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CacheServer(Path storageDir, int port)` | Startet einen Cache-Server auf dem gewünschten Port (0 = freier Port auf `127.0.0.1`). | `storageDir`: Speicherverzeichnis des Servers<br>`port`: Port (0 für ephemeren Port) | `IOException`: bei Start- oder Verzeichnisfehlern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `URI baseUri()` | Basis-URI des laufenden Servers. | – | URI | – |
| `void close()` | – | – | – | – |

## `ResumableImportRunner`

```text
final class ResumableImportRunner
```

Abbrechbarer und fortsetzbarer Batch-Import mit persistenter Fortschrittsdatei (`#5687`). Jedes erfolgreich importierte Asset wird unmittelbar atomar in einer Fortschrittsdatei vermerkt. Wird der Lauf über `isCancelled` abgebrochen, überspringt der nächste Lauf alle bereits erledigten GUIDs und importiert ausschließlich die verbleibenden Assets. Nach vollständigem Abschluss wird die Fortschrittsdatei wieder entfernt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_CHECKPOINT_PATH` | `String` | `".kagayaki/import.progress"` | Standardpfad der Fortschrittsdatei relativ zum Projektordner. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ResumableImportRunner(Path projectRoot)` | Erzeugt einen Runner mit dem Standard-Checkpoint `{@value #DEFAULT_CHECKPOINT_PATH}` im Projektordner. | `projectRoot`: Projektordner | `IOException`: wenn das Staging-Verzeichnis nicht angelegt werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ResumableImportRunner forCheckpoint(Path checkpointFile)` | Erzeugt einen Runner mit explizitem Checkpoint-Pfad. | `checkpointFile`: Pfad der Fortschrittsdatei | neuer Runner | `IOException`: wenn das Staging-Verzeichnis nicht angelegt werden kann |
| `ResumableImportRunner.RunReport run(AssetImportPipeline pipeline, Collection<AssetGuid> guids, BooleanSupplier isCancelled)` | Führt die übergebenen Importaufträge schrittweise über `pipeline` aus und prüft vor jedem Auftrag `isCancelled`. | `pipeline`: Import-Pipeline<br>`guids`: zu importierende Assets in gewünschter Reihenfolge<br>`isCancelled`: Abbruchbedingung (wird vor jedem einzelnen Asset abgefragt) | Laufbericht | `IOException`: bei Lese-/Schreib- oder Datenbankfehlern |
| `void clearCheckpoint()` | Löscht eine eventuell vorhandene Fortschrittsdatei. | – | – | `IOException`: bei Dateisystemfehlern |
| `Set<AssetGuid> completedInCheckpoint()` | Liefert die aktuell im Checkpoint gespeicherten GUIDs. | – | unveränderliche Menge erledigter GUIDs | `IOException`: bei Lesefehlern |
| `Path checkpointFile()` | Pfad der Fortschrittsdatei. | – | Pfad | – |

## `ResumableImportRunner.RunReport`

```text
static final record ResumableImportRunner.RunReport
```

Ergebnis eines abbrechbaren Importlaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `completedThisRun` | `List<AssetGuid>` | in diesem Lauf neu importierte Assets |
| `skippedAlreadyDone` | `List<AssetGuid>` | aus dem Checkpoint übernommene, übersprungene Assets |
| `remainingAssets` | `List<AssetGuid>` | noch unerledigte Assets (leer bei vollständigem Abschluss) |
| `cancelled` | `boolean` | `true`, wenn der Lauf vorzeitig abgebrochen wurde |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RunReport(List<AssetGuid> completedThisRun, List<AssetGuid> skippedAlreadyDone, List<AssetGuid> remainingAssets, boolean cancelled)` | Kopiert alle Listen unveränderlich. | `completedThisRun`: in diesem Lauf erledigte Assets<br>`skippedAlreadyDone`: bereits zuvor erledigte Assets<br>`remainingAssets`: offene Assets<br>`cancelled`: Abbruchmarke | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isComplete()` | Prüft, ob alle Aufträge abgeschlossen sind. | – | `true`, wenn kein offenes Asset verbleibt | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<AssetGuid> completedThisRun()` | – | – | – | – |
| `List<AssetGuid> skippedAlreadyDone()` | – | – | – | – |
| `List<AssetGuid> remainingAssets()` | – | – | – | – |
| `boolean cancelled()` | – | – | – | – |

## `SceneAssetManifest`

```text
final class SceneAssetManifest
```

Statisches Szenen-Asset-Manifest (`#5642`): ermittelt je Szene (= `label`) aus den Skript-ASTs, welche Assets sie benötigt. Erfasst werden `scene`- und `show`-Bilder (über die `image`-Definitionen zu Dateipfaden aufgelöst; ein Pfad-Literal wird direkt übernommen) als `Kind#TEXTURE` sowie `play`, `queue` und `voice` als `Kind#AUDIO`. Verschachtelte Anweisungen (if, menu, match, repeat, parallel …) werden vollständig durchlaufen. Bilder, die sich keiner Definition zuordnen lassen, stehen in `unresolved()`. Nicht erfasst werden `layeredimage`-Ebenen und dynamische Ausdrücke (Pfade aus Variablen).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SceneAssetManifest build(List<VJavaAst.ScriptFileAst> scripts)` | Erzeugt das Manifest aus Skript-ASTs. | `scripts`: alle Skriptdateien des Projekts | Manifest | – |
| `Set<String> scenes()` | Namen aller Szenen. | – | sortierte Szenennamen | – |
| `boolean contains(String scene)` | Prüft, ob eine Szene bekannt ist. | `scene`: Szenenname | `true`, wenn ein Label dieses Namens existiert | – |
| `Set<SceneAssetManifest.AssetRef> assetsOf(String scene)` | Assets einer Szene. | `scene`: Szenenname | unveränderliche, sortierte Menge | `IllegalArgumentException`: bei unbekannter Szene |
| `List<String> unresolved()` | Bild-Referenzen (`Szene: Tag`), die keiner `image`-Definition zugeordnet werden konnten. | – | Liste | – |

## `SceneAssetManifest.AssetRef`

```text
static final record SceneAssetManifest.AssetRef implements Comparable<SceneAssetManifest.AssetRef>
```

Ein benötigtes Asset.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | Dateipfad bzw. Schlüssel wie im Skript |
| `kind` | `SceneAssetManifest.Kind` | Art |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AssetRef(String path, SceneAssetManifest.Kind kind)` | Prüft die Pflichtfelder. | `path`<br>`kind` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int compareTo(SceneAssetManifest.AssetRef other)` | – | `other` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `SceneAssetManifest.Kind kind()` | – | – | – | – |

## `SceneAssetManifest.Kind`

```text
static final enum SceneAssetManifest.Kind
```

Art eines Assets.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TEXTURE` | Bild/Textur. |
| `AUDIO` | Audiodatei. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SceneAssetManifest.Kind[] values()` | – | – | – | – |
| `static SceneAssetManifest.Kind valueOf(String name)` | – | `name` | – | – |
