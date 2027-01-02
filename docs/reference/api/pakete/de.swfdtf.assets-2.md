# `de.swfdtf.assets`: SceneAssetSwitcher bis VoiceSilenceTrimmer.TrimResult

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `SceneAssetSwitcher`

```text
final class SceneAssetSwitcher<T> implements ScriptRuntime.PreloadHandler
```

Lädt und entlädt Assets gesammelt beim Szenenwechsel anhand eines `SceneAssetManifest` (`#5642`) und bedient die `preload`-Anweisungen der DSL (`#5644`). Die Klasse hält je Asset genau einen `AssetHandle`. `switchTo(String)` besorgt zuerst alle Assets der neuen Szene (bereits vorgeladene oder gehaltene Assets werden ohne neuen Ladevorgang übernommen) und gibt erst danach die nicht mehr benötigten frei; so bleiben gemeinsam genutzte Assets durchgehend resident. `preloadChapter(String)` und `preloadAsset(String)` stoßen das Laden an und kehren sofort zurück; die Handles werden gehalten, bis eine Szene sie übernimmt oder `dropPreloaded()` sie freigibt. Unbekannte Kapitel werden bei `preload` still ignoriert (das Skript-Lint meldet sie), bei `switchTo(String)` aber mit `IllegalArgumentException` abgewiesen. Threadsicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SceneAssetSwitcher(SceneAssetManifest manifest, Function<SceneAssetManifest.AssetRef, AssetHandle<T>> acquirer)` | Erzeugt einen Wechsler. | `manifest`: Szenen-Manifest<br>`acquirer`: besorgt einen Handle zu einem Asset (z. B. über `AssetCache#acquire` oder `AssetMemoryBudget#acquire`); wird je Asset höchstens einmal gleichzeitig gehalten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SceneAssetSwitcher.Switch switchTo(String newScene)` | Wechselt zu einer Szene. | `newScene`: Szenenname (Label) | Bilanz des Wechsels | `IllegalArgumentException`: bei unbekannter Szene |
| `void preloadChapter(String chapter)` | – | `chapter` | – | – |
| `void preloadAsset(String assetPath)` | – | `assetPath` | – | – |
| `void dropPreloaded()` | Gibt alle vorgeladenen, noch nicht von einer Szene übernommenen Assets frei. | – | – | – |
| `String currentScene()` | Aktuelle Szene. | – | Szenenname oder `null` vor dem ersten Wechsel | – |
| `int heldCount()` | Gehaltene Assets der aktuellen Szene. | – | Anzahl | – |
| `int preloadedCount()` | Noch nicht übernommene vorgeladene Assets. | – | Anzahl | – |
| `boolean allReady()` | Prüft, ob alle gehaltenen und vorgeladenen Handles fertig geladen sind. | – | `true`, wenn kein Ladevorgang mehr läuft | – |

## `SceneAssetSwitcher.Switch`

```text
static final record SceneAssetSwitcher.Switch
```

Ergebnis eines Szenenwechsels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `loaded` | `int` | neu angeforderte Assets (Ladevorgang gestartet) |
| `reused` | `int` | übernommene Assets (bereits gehalten oder vorgeladen) |
| `released` | `int` | freigegebene, nicht mehr benötigte Assets |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Switch(int loaded, int reused, int released)` | – | `loaded`<br>`reused`<br>`released` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int loaded()` | – | – | – | – |
| `int reused()` | – | – | – | – |
| `int released()` | – | – | – | – |

## `SourceAsset`

```text
final record SourceAsset
```

Momentaufnahme eines Quell-Assets als Eingabe der `AssetImportPipeline` (`#5625`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `guid` | `AssetGuid` | Asset-GUID (aus der `.vmeta`) |
| `path` | `String` | relativer Quellpfad |
| `importerId` | `String` | Importer-ID (aus der `.vmeta`) |
| `settings` | `ImportSettings` | Importeinstellungen (aus der `.vmeta`) |
| `bytes` | `byte[]` | Quellbytes (defensiv kopiert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SourceAsset(AssetGuid guid, String path, String importerId, ImportSettings settings, byte[] bytes)` | Prüft die Komponenten und kopiert die Bytes. | `guid`: Asset-GUID<br>`path`: relativer Quellpfad<br>`importerId`: Importer-ID<br>`settings`: Importeinstellungen<br>`bytes`: Quellbytes | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] bytes()` | Liefert eine Kopie der Quellbytes. | – | Quellbytes | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `AssetGuid guid()` | – | – | – | – |
| `String path()` | – | – | – | – |
| `String importerId()` | – | – | – | – |
| `ImportSettings settings()` | – | – | – | – |

## `TiledInfiniteMapStreamer`

```text
final class TiledInfiniteMapStreamer
```

Zerlegt unendliche Tiled-Karten (TMJ/TMX mit `infinite`) in einzelne Chunk-Dateien und streamt sie kamerabasiert unter Einhaltung eines harten Speicherbudgets (`#5659`). Jeder Chunk wird im kompakten Binärformat `KTC1` (Little Endian: 4-Byte-Magic, `chunkX`, `chunkY`, `width`, `height`, danach `width * height` rohe 32-Bit-GIDs) atomar unter `<storageDir>/<layer>/<chunkX>_<chunkY>.chunk` abgelegt. `updateCamera(double, double, double, double)` lädt nur sichtbare Chunks (zuzüglich konfigurierbarem Rand in Chunks) und verdrängt entfernte Chunks per LRU, sobald `maxResidentBytes()` überschritten wird (Standard: 64 MiB).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MAX_RESIDENT_BYTES` | `long` | `67108864` | Standard-Speicherlimit für geladene Chunks: 64 MiB. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TiledInfiniteMapStreamer(Path storageDir, int tileWidth, int tileHeight, int chunkWidth, int chunkHeight, int marginChunks)` | Erzeugt einen Streamer mit dem Standard-Limit von 64 MiB. | `storageDir`: Zielverzeichnis für gespeicherte Chunk-Dateien<br>`tileWidth`: Kachelbreite in Pixeln<br>`tileHeight`: Kachelhöhe in Pixeln<br>`chunkWidth`: Chunk-Breite in Kacheln<br>`chunkHeight`: Chunk-Höhe in Kacheln<br>`marginChunks`: zusätzlicher Vorlade-Rand in Chunks rund um die Kamera | `IOException`: wenn das Verzeichnis nicht angelegt werden kann |
| `TiledInfiniteMapStreamer(Path storageDir, int tileWidth, int tileHeight, int chunkWidth, int chunkHeight, int marginChunks, long maxResidentBytes)` | Erzeugt einen Streamer mit explizitem Speicherbudget. | `storageDir`: Zielverzeichnis für gespeicherte Chunk-Dateien<br>`tileWidth`: Kachelbreite in Pixeln<br>`tileHeight`: Kachelhöhe in Pixeln<br>`chunkWidth`: Chunk-Breite in Kacheln<br>`chunkHeight`: Chunk-Höhe in Kacheln<br>`marginChunks`: zusätzlicher Vorlade-Rand in Chunks rund um die Kamera<br>`maxResidentBytes`: maximale Byte-Zahl gleichzeitig geladener Chunks | `IOException`: wenn das Verzeichnis nicht angelegt werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerLayer(String layerName)` | Registriert eine Ebene für kamerabasiertes Nachladen. | `layerName`: Ebenenname | – | – |
| `void storeChunk(TiledInfiniteMapStreamer.TiledChunk chunk)` | Speichert einen einzelnen Chunk atomar auf der Platte. | `chunk`: Chunk | – | `IOException`: bei Schreibfehlern |
| `int ingestMap(byte[] source)` | Zerlegt eine unendliche TMJ- oder TMX-Karte in einzelne Chunk-Dateien und speichert sie in diesem Streamer. | `source`: UTF-8-Bytes der TMJ- oder TMX-Datei | Anzahl geschriebener Chunks | `IOException`: bei Lese-/Schreibfehlern<br>`IllegalArgumentException`: bei ungültiger oder nicht unterstützter Quelle |
| `int updateCamera(double viewX, double viewY, double viewWidth, double viewHeight)` | Aktualisiert die Kamera: lädt alle fehlenden Chunks im Sichtbereich (plus Rand) und verdrängt bei Überschreitung des Speicherbudgets die am längsten ungenutzten Chunks außerhalb des Sichtbereichs. | `viewX`: linke Kante des Sichtbereichs in Weltpixeln<br>`viewY`: obere Kante des Sichtbereichs in Weltpixeln<br>`viewWidth`: Breite des Sichtbereichs in Weltpixeln<br>`viewHeight`: Höhe des Sichtbereichs in Weltpixeln | Anzahl in diesem Aufruf geladener Chunks | `IOException`: bei Lesefehlern |
| `Optional<TiledInfiniteMapStreamer.TiledChunk> residentChunk(TiledInfiniteMapStreamer.ChunkKey key)` | Liefert einen aktuell geladenen Chunk aus dem Speicher. | `key`: Chunk-Schlüssel | geladener Chunk oder leer | – |
| `int residentCount()` | Anzahl aktuell im Speicher gehaltener Chunks. | – | Anzahl | – |
| `long residentBytes()` | Aktueller geschätzter Speicherbedarf der geladenen Chunks in Bytes. | – | Bytes | – |
| `long peakResidentBytes()` | Höchster bisher beobachteter Speicherbedarf in Bytes. | – | Spitzenwert in Bytes | – |
| `long maxResidentBytes()` | Konfigurierte Speicher-Obergrenze in Bytes. | – | Limit in Bytes | – |
| `long loadCount()` | Gesamtzahl der von der Platte geladenen Chunks. | – | Ladezähler | – |
| `long evictionCount()` | Gesamtzahl der verdrängten Chunks. | – | Verdrängungszähler | – |

## `TiledInfiniteMapStreamer.ChunkKey`

```text
static final record TiledInfiniteMapStreamer.ChunkKey
```

Eindeutiger Schlüssel eines Chunks innerhalb einer Kachelebene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `layerName` | `String` | Ebenenname |
| `chunkX` | `int` | X-Index des Chunks (in Chunk-Einheiten) |
| `chunkY` | `int` | Y-Index des Chunks (in Chunk-Einheiten) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChunkKey(String layerName, int chunkX, int chunkY)` | Prüft den Ebenennamen. | `layerName`: Ebenenname<br>`chunkX`: X-Index<br>`chunkY`: Y-Index | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String layerName()` | – | – | – | – |
| `int chunkX()` | – | – | – | – |
| `int chunkY()` | – | – | – | – |

## `TiledInfiniteMapStreamer.TiledChunk`

```text
static final record TiledInfiniteMapStreamer.TiledChunk
```

Einzelner Kachel-Chunk einer unendlichen Karte.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `key` | `TiledInfiniteMapStreamer.ChunkKey` | Chunk-Schlüssel |
| `width` | `int` | Breite in Kacheln |
| `height` | `int` | Höhe in Kacheln |
| `gids` | `int[]` | rohe 32-Bit-Kachel-IDs inklusive Flip-Flags (`width * height`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TiledChunk(TiledInfiniteMapStreamer.ChunkKey key, int width, int height, int[] gids)` | Prüft Größe und kopiert die IDs. | `key`: Chunk-Schlüssel<br>`width`: Breite<br>`height`: Höhe<br>`gids`: rohe IDs | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int[] gids()` | Liefert eine Kopie der rohen Kachel-IDs. | – | Kachel-IDs | – |
| `long memoryBytes()` | Geschätzter Speicherbedarf dieses Chunks im RAM in Bytes. | – | Bytes | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `TiledInfiniteMapStreamer.ChunkKey key()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `TiledMap`

```text
final record TiledMap
```

Unveränderliches Datenmodell einer importierten Tiled-Karte (`#5635`): orthogonale, endliche Karten mit Kachel-, Objekt-, Bild- und Gruppenebenen, eingebetteten Tilesets (Bildtilesets), Flip-Flags in den rohen Kachel-IDs und benutzerdefinierten Eigenschaften. `toCanonicalJson()` serialisiert das Modell deterministisch in ein TMJ-kompatibles JSON (Kacheldaten immer als unkomprimierte Zahlenfelder, externe Tilesets eingebettet); `TiledMapReader` liest es wieder ein. Das Importergebnis ist damit unabhängig davon, ob die Quelle TMX oder TMJ, CSV oder Base64 war.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite in Kacheln |
| `height` | `int` | Höhe in Kacheln |
| `tileWidth` | `int` | Kachelbreite in Pixeln |
| `tileHeight` | `int` | Kachelhöhe in Pixeln |
| `renderOrder` | `String` | Zeichenreihenfolge (`right-down`, `right-up`, `left-down`, `left-up`) |
| `backgroundColor` | `String` | Hintergrundfarbe wie in Tiled (`#AARRGGBB`/`#RRGGBB`) oder `null` |
| `properties` | `List<TiledMap.Property>` | benutzerdefinierte Eigenschaften der Karte |
| `tilesets` | `List<TiledMap.Tileset>` | Tilesets nach `firstGid` aufsteigend |
| `layers` | `List<TiledMap.Layer>` | Ebenen von unten nach oben |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FLIP_HORIZONTAL` | `long` | `2147483648` | Flip-Flag: horizontal spiegeln. |
| `FLIP_VERTICAL` | `long` | `1073741824` | Flip-Flag: vertikal spiegeln. |
| `FLIP_DIAGONAL` | `long` | `536870912` | Flip-Flag: diagonal (Anti-Diagonale) spiegeln. |
| `ROTATE_HEX_120` | `long` | `268435456` | Flag: 120°-Rotation (nur hexagonale Karten, hier unbenutzt). |
| `GID_MASK` | `int` | `268435455` | Maske der reinen Kachel-ID ohne Flags. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TiledMap(int width, int height, int tileWidth, int tileHeight, String renderOrder, String backgroundColor, List<TiledMap.Property> properties, List<TiledMap.Tileset> tilesets, List<TiledMap.Layer> layers)` | Kopiert die Listen. | `width`: Breite in Kacheln<br>`height`: Höhe in Kacheln<br>`tileWidth`: Kachelbreite<br>`tileHeight`: Kachelhöhe<br>`renderOrder`: Zeichenreihenfolge<br>`backgroundColor`: Hintergrundfarbe oder `null`<br>`properties`: Eigenschaften<br>`tilesets`: Tilesets<br>`layers`: Ebenen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] toCanonicalJson()` | Serialisiert die Karte deterministisch als kompaktes TMJ-kompatibles JSON. | – | UTF-8-Bytes | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int tileWidth()` | – | – | – | – |
| `int tileHeight()` | – | – | – | – |
| `String renderOrder()` | – | – | – | – |
| `String backgroundColor()` | – | – | – | – |
| `List<TiledMap.Property> properties()` | – | – | – | – |
| `List<TiledMap.Tileset> tilesets()` | – | – | – | – |
| `List<TiledMap.Layer> layers()` | – | – | – | – |

## `TiledMap.GroupLayer`

```text
static final record TiledMap.GroupLayer implements TiledMap.Layer
```

Gruppenebene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Ebenen-ID |
| `name` | `String` | Name |
| `visible` | `boolean` | sichtbar |
| `opacity` | `double` | Deckkraft |
| `offsetX` | `double` | Versatz X |
| `offsetY` | `double` | Versatz Y |
| `properties` | `List<TiledMap.Property>` | Eigenschaften |
| `layers` | `List<TiledMap.Layer>` | Kindebenen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GroupLayer(int id, String name, boolean visible, double opacity, double offsetX, double offsetY, List<TiledMap.Property> properties, List<TiledMap.Layer> layers)` | Kopiert die Listen. | `id`: Ebenen-ID<br>`name`: Name<br>`visible`: sichtbar<br>`opacity`: Deckkraft<br>`offsetX`: Versatz X<br>`offsetY`: Versatz Y<br>`properties`: Eigenschaften<br>`layers`: Kindebenen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `boolean visible()` | – | – | – | – |
| `double opacity()` | – | – | – | – |
| `double offsetX()` | – | – | – | – |
| `double offsetY()` | – | – | – | – |
| `List<TiledMap.Property> properties()` | – | – | – | – |
| `List<TiledMap.Layer> layers()` | – | – | – | – |

## `TiledMap.ImageLayer`

```text
static final record TiledMap.ImageLayer implements TiledMap.Layer
```

Bildebene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Ebenen-ID |
| `name` | `String` | Name |
| `visible` | `boolean` | sichtbar |
| `opacity` | `double` | Deckkraft |
| `offsetX` | `double` | Versatz X |
| `offsetY` | `double` | Versatz Y |
| `properties` | `List<TiledMap.Property>` | Eigenschaften |
| `image` | `String` | Bildpfad |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImageLayer(int id, String name, boolean visible, double opacity, double offsetX, double offsetY, List<TiledMap.Property> properties, String image)` | Kopiert die Liste. | `id`: Ebenen-ID<br>`name`: Name<br>`visible`: sichtbar<br>`opacity`: Deckkraft<br>`offsetX`: Versatz X<br>`offsetY`: Versatz Y<br>`properties`: Eigenschaften<br>`image`: Bildpfad | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `boolean visible()` | – | – | – | – |
| `double opacity()` | – | – | – | – |
| `double offsetX()` | – | – | – | – |
| `double offsetY()` | – | – | – | – |
| `List<TiledMap.Property> properties()` | – | – | – | – |
| `String image()` | – | – | – | – |

## `TiledMap.Layer`

```text
static sealed interface TiledMap.Layer
```

Gemeinsame Eigenschaften aller Ebenenarten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int id()` | Liefert die Ebenen-ID. | – | ID | – |
| `String name()` | Liefert den Namen. | – | Name | – |
| `boolean visible()` | Liefert die Sichtbarkeit. | – | `true` wenn sichtbar | – |
| `double opacity()` | Liefert die Deckkraft (0–1). | – | Deckkraft | – |
| `double offsetX()` | Liefert den horizontalen Versatz in Pixeln. | – | Versatz | – |
| `double offsetY()` | Liefert den vertikalen Versatz in Pixeln. | – | Versatz | – |
| `List<TiledMap.Property> properties()` | Liefert die Eigenschaften. | – | unveränderliche Liste | – |

## `TiledMap.MapObject`

```text
static final record TiledMap.MapObject
```

Objekt einer Objektebene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Objekt-ID |
| `name` | `String` | Name |
| `type` | `String` | Typ/Klasse (leer, wenn nicht gesetzt) |
| `x` | `double` | X in Pixeln |
| `y` | `double` | Y in Pixeln |
| `width` | `double` | Breite |
| `height` | `double` | Höhe |
| `rotation` | `double` | Rotation in Grad |
| `gid` | `long` | rohe Kachel-ID (0 ohne Kachel) |
| `visible` | `boolean` | sichtbar |
| `shape` | `TiledMap.Shape` | Form |
| `points` | `List<TiledMap.Point>` | Punkte für Polygon/Linienzug |
| `properties` | `List<TiledMap.Property>` | Eigenschaften |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MapObject(int id, String name, String type, double x, double y, double width, double height, double rotation, long gid, boolean visible, TiledMap.Shape shape, List<TiledMap.Point> points, List<TiledMap.Property> properties)` | Kopiert die Listen. | `id`: ID<br>`name`: Name<br>`type`: Typ<br>`x`: X<br>`y`: Y<br>`width`: Breite<br>`height`: Höhe<br>`rotation`: Rotation<br>`gid`: rohe Kachel-ID<br>`visible`: sichtbar<br>`shape`: Form<br>`points`: Punkte<br>`properties`: Eigenschaften | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `String type()` | – | – | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double width()` | – | – | – | – |
| `double height()` | – | – | – | – |
| `double rotation()` | – | – | – | – |
| `long gid()` | – | – | – | – |
| `boolean visible()` | – | – | – | – |
| `TiledMap.Shape shape()` | – | – | – | – |
| `List<TiledMap.Point> points()` | – | – | – | – |
| `List<TiledMap.Property> properties()` | – | – | – | – |

## `TiledMap.ObjectLayer`

```text
static final record TiledMap.ObjectLayer implements TiledMap.Layer
```

Objektebene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Ebenen-ID |
| `name` | `String` | Name |
| `visible` | `boolean` | sichtbar |
| `opacity` | `double` | Deckkraft |
| `offsetX` | `double` | Versatz X |
| `offsetY` | `double` | Versatz Y |
| `properties` | `List<TiledMap.Property>` | Eigenschaften |
| `objects` | `List<TiledMap.MapObject>` | Objekte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObjectLayer(int id, String name, boolean visible, double opacity, double offsetX, double offsetY, List<TiledMap.Property> properties, List<TiledMap.MapObject> objects)` | Kopiert die Listen. | `id`: Ebenen-ID<br>`name`: Name<br>`visible`: sichtbar<br>`opacity`: Deckkraft<br>`offsetX`: Versatz X<br>`offsetY`: Versatz Y<br>`properties`: Eigenschaften<br>`objects`: Objekte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `boolean visible()` | – | – | – | – |
| `double opacity()` | – | – | – | – |
| `double offsetX()` | – | – | – | – |
| `double offsetY()` | – | – | – | – |
| `List<TiledMap.Property> properties()` | – | – | – | – |
| `List<TiledMap.MapObject> objects()` | – | – | – | – |

## `TiledMap.Point`

```text
static final record TiledMap.Point
```

Punkt eines Polygons oder Linienzugs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | X relativ zum Objekt |
| `y` | `double` | Y relativ zum Objekt |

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

## `TiledMap.Property`

```text
static final record TiledMap.Property
```

Benutzerdefinierte Eigenschaft.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `type` | `String` | Tiled-Typ (`string`, `int`, `float`, `bool`, `color`, `file`, `object`) |
| `value` | `String` | Wert als Text |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Property(String name, String type, String value)` | – | `name`<br>`type`<br>`value` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String type()` | – | – | – | – |
| `String value()` | – | – | – | – |

## `TiledMap.Shape`

```text
static final enum TiledMap.Shape
```

Form eines Objekts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `RECTANGLE` | Rechteck (oder Kachelobjekt, wenn `gid != 0`). |
| `ELLIPSE` | Ellipse. |
| `POINT` | Punkt. |
| `POLYGON` | Geschlossenes Polygon. |
| `POLYLINE` | Offener Linienzug. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TiledMap.Shape[] values()` | – | – | – | – |
| `static TiledMap.Shape valueOf(String name)` | – | `name` | – | – |

## `TiledMap.TileInfo`

```text
static final record TiledMap.TileInfo
```

Zusatzdaten einer einzelnen Tileset-Kachel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | lokale Kachel-ID |
| `type` | `String` | benutzerdefinierter Typ (leer, wenn nicht gesetzt) |
| `properties` | `List<TiledMap.Property>` | Eigenschaften der Kachel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TileInfo(int id, String type, List<TiledMap.Property> properties)` | Kopiert die Liste. | `id`: lokale Kachel-ID<br>`type`: Typ<br>`properties`: Eigenschaften | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `String type()` | – | – | – | – |
| `List<TiledMap.Property> properties()` | – | – | – | – |

## `TiledMap.TileLayer`

```text
static final record TiledMap.TileLayer implements TiledMap.Layer
```

Kachelebene; `gids` enthält zeilenweise die rohen 32-Bit-IDs inklusive Flip-Flags.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Ebenen-ID |
| `name` | `String` | Name |
| `visible` | `boolean` | sichtbar |
| `opacity` | `double` | Deckkraft |
| `offsetX` | `double` | Versatz X |
| `offsetY` | `double` | Versatz Y |
| `properties` | `List<TiledMap.Property>` | Eigenschaften |
| `width` | `int` | Breite in Kacheln |
| `height` | `int` | Höhe in Kacheln |
| `gids` | `int[]` | rohe Kachel-IDs (`width * height`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TileLayer(int id, String name, boolean visible, double opacity, double offsetX, double offsetY, List<TiledMap.Property> properties, int width, int height, int[] gids)` | Prüft die Größe und kopiert die Daten. | `id`: Ebenen-ID<br>`name`: Name<br>`visible`: sichtbar<br>`opacity`: Deckkraft<br>`offsetX`: Versatz X<br>`offsetY`: Versatz Y<br>`properties`: Eigenschaften<br>`width`: Breite<br>`height`: Höhe<br>`gids`: rohe IDs | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int[] gids()` | Liefert eine Kopie der rohen Kachel-IDs. | – | IDs inklusive Flip-Flags, zeilenweise | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `boolean visible()` | – | – | – | – |
| `double opacity()` | – | – | – | – |
| `double offsetX()` | – | – | – | – |
| `double offsetY()` | – | – | – | – |
| `List<TiledMap.Property> properties()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `TiledMap.Tileset`

```text
static final record TiledMap.Tileset
```

Bildbasiertes Tileset.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `firstGid` | `int` | erste globale Kachel-ID |
| `name` | `String` | Name |
| `tileWidth` | `int` | Kachelbreite |
| `tileHeight` | `int` | Kachelhöhe |
| `tileCount` | `int` | Kachelanzahl |
| `columns` | `int` | Spaltenanzahl |
| `spacing` | `int` | Abstand zwischen Kacheln |
| `margin` | `int` | Rand um das Bild |
| `image` | `String` | Bildpfad (wie in der Quelle, relativ zur Karte bzw. zum Tileset) |
| `imageWidth` | `int` | Bildbreite |
| `imageHeight` | `int` | Bildhöhe |
| `properties` | `List<TiledMap.Property>` | Eigenschaften des Tilesets |
| `tiles` | `List<TiledMap.TileInfo>` | Zusatzdaten einzelner Kacheln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Tileset(int firstGid, String name, int tileWidth, int tileHeight, int tileCount, int columns, int spacing, int margin, String image, int imageWidth, int imageHeight, List<TiledMap.Property> properties, List<TiledMap.TileInfo> tiles)` | Kopiert die Listen. | `firstGid`: erste globale ID<br>`name`: Name<br>`tileWidth`: Kachelbreite<br>`tileHeight`: Kachelhöhe<br>`tileCount`: Kachelanzahl<br>`columns`: Spalten<br>`spacing`: Abstand<br>`margin`: Rand<br>`image`: Bildpfad<br>`imageWidth`: Bildbreite<br>`imageHeight`: Bildhöhe<br>`properties`: Eigenschaften<br>`tiles`: Kachel-Zusatzdaten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int firstGid()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `int tileWidth()` | – | – | – | – |
| `int tileHeight()` | – | – | – | – |
| `int tileCount()` | – | – | – | – |
| `int columns()` | – | – | – | – |
| `int spacing()` | – | – | – | – |
| `int margin()` | – | – | – | – |
| `String image()` | – | – | – | – |
| `int imageWidth()` | – | – | – | – |
| `int imageHeight()` | – | – | – | – |
| `List<TiledMap.Property> properties()` | – | – | – | – |
| `List<TiledMap.TileInfo> tiles()` | – | – | – | – |

## `TiledMapImporter`

```text
final class TiledMapImporter implements AssetImporter
```

Importer für Tiled-Karten (TMX und TMJ) (`#5635`). Liest die Karte mit `TiledMapReader` und schreibt das Artefakt `{@value #ARTIFACT}`: die deterministische, TMJ-kompatible Normalform (`TiledMap#toCanonicalJson()`). Quellen in TMX/TMJ, CSV/Base64/zlib/gzip liefern für dieselbe Karte bitidentische Artefakte. Externe Tilesets (`.tsx`/`.tsj`) werden über den Resolver des Konstruktors eingelesen und eingebettet; die Bilddateien der Tilesets bleiben eigene Assets (Importer `PpmTextureImporter` o. ä.) und werden von `TiledMapRenderer` über den Bildpfad angefordert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ID` | `String` | `"kagayaki.map.tiled"` | Importer-ID. |
| `ARTIFACT` | `String` | `"map.tmj"` | Name des Karten-Artefakts. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TiledMapImporter()` | Erzeugt einen Importer ohne Unterstützung externer Tilesets. | – | – |
| `TiledMapImporter(Function<String, byte[]> resolver)` | Erzeugt einen Importer mit Auflösung externer Tilesets. | `resolver`: liefert die Bytes einer Tileset-Datei zu ihrem `source`-Pfad (`null` wenn unbekannt); darf `null` sein | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | – | – | – | – |
| `int version()` | – | – | – | – |
| `void importAsset(byte[] source, ImportSettings settings, ImportContext context)` | – | `source`<br>`settings`<br>`context` | – | – |

## `TiledMapReader`

```text
final class TiledMapReader
```

Liest Tiled-Karten im XML-Format (TMX) und im JSON-Format (TMJ) in ein `TiledMap` (`#5635`). Unterstützt: orthogonale, endliche Karten; Kachel-Daten als CSV, Base64 (unkomprimiert, gzip, zlib) bzw. als `<tile gid>`-Elemente und JSON-Zahlenfelder; Objekt-, Bild- und Gruppenebenen; eingebettete und externe (TSX/TSJ, über den Resolver) Bild-Tilesets; Eigenschaften. Nicht unterstützt und mit `IllegalArgumentException` abgewiesen: andere Orientierungen, unendliche Karten (Chunks), Zstandard, Bildsammlungs-Tilesets. XML wird ohne DTD und ohne externe Entitäten geparst.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TiledMap read(byte[] source, Function<String, byte[]> resolver)` | Liest eine Karte; das Format (TMX/TMJ) wird am ersten Zeichen erkannt. | `source`: Quellbytes<br>`resolver`: löst externe Tileset-Verweise (`source`) zu Bytes auf; darf `null` sein | Karte | `IllegalArgumentException`: bei ungültigen oder nicht unterstützten Quellen |

## `TiledMapRenderer`

```text
final class TiledMapRenderer
```

Software-Renderer für `TiledMap`s mit pixelgenauer Kachelplatzierung nach den Regeln des Tiled-Editors (`#5635`). Regeln: Kachel (x, y) liegt bei `(x * tileWidth, y * tileHeight)` plus Ebenenversatz; größere Tileset- Kacheln sind an der unteren linken Zellenecke ausgerichtet; die Zeichenreihenfolge folgt `renderorder`; Flip-Flags werden in der Reihenfolge Diagonale, Horizontale, Vertikale angewandt (damit ergibt D+H eine Drehung um 90° im Uhrzeigersinn, H+V 180°, D+V 270°); Ebenen- und Gruppendeckkraft sowie -versatz werden akkumuliert; unsichtbare Ebenen entfallen. Kachelobjekte (Objekte mit `gid`) werden in Originalgröße mit der unteren linken Ecke bei `(x, y)` gezeichnet; Formobjekte (Rechteck, Ellipse, Polygon …) sind Editor-Overlays und werden nicht gerendert. Die Komposition ist „Source over“ auf nicht vormultiplizierten ARGB-Pixeln.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TileImage render(TiledMap map, Function<String, TileImage> images)` | Rendert die Karte. | `map`: Karte<br>`images`: liefert Bilder zu Tileset- und Bildebenen-Pfaden (kann `null` für fehlende Bilder liefern) | Bild der Größe `width * tileWidth` × `height * tileHeight` | `IllegalArgumentException`: wenn ein benötigtes Tileset-Bild fehlt |

## `TiledObjectComponentMapper`

```text
final class TiledObjectComponentMapper
```

Bildet Tiled-Objektklassen (`type`/`class`) und benutzerdefinierte Eigenschaften über eine Zuordnungstabelle auf typisierte Entity-Komponentendaten ab (`#5658`). Jede `MappingRule` verknüpft eine Tiled-Klasse (z. B. `Door`) mit einem Komponentennamen (z. B. `DoorComponent`), optionalen Feld-Umbenennungen, Standardwerten und Pflichtfeldern. Alle Ebenen einer `TiledMap` inklusive verschachtelter `GroupLayer` werden rekursiv durchlaufen. Reines Java, ohne Abhängigkeit von einem ECS-Paket.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TiledObjectComponentMapper()` | Erzeugt einen leeren Mapper ohne Zuordnungsregeln. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TiledObjectComponentMapper register(TiledObjectComponentMapper.MappingRule rule)` | Registriert eine Zuordnungsregel (überschreibt ggf. eine bestehende Regel für dieselbe Klasse). | `rule`: Regel | dieser Mapper | – |
| `boolean hasRule(String tiledClass)` | Prüft, ob für eine Tiled-Klasse eine Regel registriert ist. | `tiledClass`: Tiled-Klasse | `true`, falls eine Regel existiert | – |
| `TiledObjectComponentMapper.MappedComponent mapObject(TiledMap.MapObject object)` | Bildet ein einzelnes Tiled-Objekt ab, sofern für seine Klasse eine Regel registriert ist. | `object`: Tiled-Objekt | abgebildete Komponente oder `null`, wenn keine Regel passt | `IllegalArgumentException`: wenn ein Pflichtfeld fehlt oder ein Eigenschaftswert nicht konvertierbar ist |
| `List<TiledObjectComponentMapper.MappedEntity> mapAll(TiledMap map)` | Durchläuft alle Objekt- und Gruppenebenen einer Karte und bildet alle passenden Objekte ab. | `map`: importierte Tiled-Karte | unveränderliche Liste der erzeugten Entity-Zuordnungen in Ebenen- und Objektreihenfolge | – |

## `TiledObjectComponentMapper.MappedComponent`

```text
static final record TiledObjectComponentMapper.MappedComponent
```

Abgebildete Komponente mit typisierten Feldwerten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `componentName` | `String` | Komponentenname |
| `fields` | `Map<String, Object>` | unveränderliche Feldwerte (Feldname → `String`/`Integer`/`Double`/ `Boolean`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MappedComponent(String componentName, Map<String, Object> fields)` | Prüft Pflichtfelder und kopiert die Map unveränderlich. | `componentName`: Komponentenname<br>`fields`: Feldwerte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String stringField(String name)` | Liefert ein Feld als Text oder `null`. | `name`: Feldname | Textwert oder `null` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String componentName()` | – | – | – | – |
| `Map<String, Object> fields()` | – | – | – | – |

## `TiledObjectComponentMapper.MappedEntity`

```text
static final record TiledObjectComponentMapper.MappedEntity
```

Ergebnis der Abbildung eines einzelnen Tiled-Objekts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `objectId` | `int` | ID des Tiled-Objekts |
| `objectName` | `String` | Name des Tiled-Objekts |
| `layerName` | `String` | Name der Objektebene |
| `x` | `double` | X-Koordinate in Pixeln |
| `y` | `double` | Y-Koordinate in Pixeln |
| `component` | `TiledObjectComponentMapper.MappedComponent` | erzeugte Komponente |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MappedEntity(int objectId, String objectName, String layerName, double x, double y, TiledObjectComponentMapper.MappedComponent component)` | – | `objectId`<br>`objectName`<br>`layerName`<br>`x`<br>`y`<br>`component` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int objectId()` | – | – | – | – |
| `String objectName()` | – | – | – | – |
| `String layerName()` | – | – | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `TiledObjectComponentMapper.MappedComponent component()` | – | – | – | – |

## `TiledObjectComponentMapper.MappingRule`

```text
static final record TiledObjectComponentMapper.MappingRule
```

Zuordnungsregel von einer Tiled-Objektklasse auf eine Entity-Komponente.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tiledClass` | `String` | Tiled-Klasse (`type`/`class`, nicht leer) |
| `componentName` | `String` | Ziel-Komponentenname (z. B. `DoorComponent`) |
| `fieldRenames` | `Map<String, String>` | Umbenennung von Tiled-Eigenschaftsnamen auf Komponentenfeldnamen |
| `defaults` | `Map<String, Object>` | Standardwerte nach Ziel-Feldname, falls die Eigenschaft fehlt |
| `requiredFields` | `List<String>` | Pflicht-Ziel-Feldnamen (müssen durch Eigenschaft oder Standardwert belegt sein) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MappingRule(String tiledClass, String componentName, Map<String, String> fieldRenames, Map<String, Object> defaults, List<String> requiredFields)` | Prüft Pflichtangaben und kopiert die Kollektionen unveränderlich. | `tiledClass`: Tiled-Klasse<br>`componentName`: Komponentenname<br>`fieldRenames`: Feld-Umbenennungen<br>`defaults`: Standardwerte<br>`requiredFields`: Pflichtfelder | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TiledObjectComponentMapper.MappingRule.Builder builder(String tiledClass, String componentName)` | Erstellt einen Builder für eine Zuordnungsregel. | `tiledClass`: Tiled-Klasse<br>`componentName`: Ziel-Komponentenname | neuer Builder | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tiledClass()` | – | – | – | – |
| `String componentName()` | – | – | – | – |
| `Map<String, String> fieldRenames()` | – | – | – | – |
| `Map<String, Object> defaults()` | – | – | – | – |
| `List<String> requiredFields()` | – | – | – | – |

## `TiledObjectComponentMapper.MappingRule.Builder`

```text
static final class TiledObjectComponentMapper.MappingRule.Builder
```

Builder für `MappingRule`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TiledObjectComponentMapper.MappingRule.Builder rename(String propertyName, String fieldName)` | Bildet eine Tiled-Eigenschaft auf einen anderen Ziel-Feldnamen ab. | `propertyName`: Name in Tiled<br>`fieldName`: Ziel-Feldname in der Komponente | dieser Builder | – |
| `TiledObjectComponentMapper.MappingRule.Builder defaultValue(String fieldName, Object value)` | Hinterlegt einen Standardwert für ein Ziel-Feld. | `fieldName`: Ziel-Feldname<br>`value`: Standardwert | dieser Builder | – |
| `TiledObjectComponentMapper.MappingRule.Builder require(String fieldName)` | Markiert ein Ziel-Feld als Pflichtfeld. | `fieldName`: Ziel-Feldname | dieser Builder | – |
| `TiledObjectComponentMapper.MappingRule build()` | Erstellt die unveränderliche Regel. | – | Regel | – |

## `TiledTemplateResolver`

```text
final class TiledTemplateResolver
```

Löst Tiled-Objektvorlagen (`.tx` XML und `.tj` JSON) auf und führt Vorlagenwerte mit lokalen Überschreibungen einer Objektinstanz zusammen (`#5661`). Lokale Attribute (Name, Typ/Klasse, Position, Größe, Rotation, Sichtbarkeit, Form, Punkte, GID) sowie lokale benutzerdefinierte Eigenschaften überschreiben die Werte der Vorlage. Nicht gesetzte Felder werden aus der Vorlage übernommen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TiledTemplateResolver.ObjectTemplate parseTemplate(byte[] source)` | Parst eine einzelne Vorlagendatei (`.tx` XML oder `.tj` JSON). | `source`: UTF-8-Bytes der Vorlage | geparste Vorlage | `IllegalArgumentException`: bei ungültiger Quelle |
| `static List<TiledMap.MapObject> resolveMapObjects(byte[] mapSource, Function<String, byte[]> resolver)` | Löst alle Objekte in einer TMX- oder TMJ-Karte gegen ihre `template`-Verweise auf. | `mapSource`: UTF-8-Bytes der Karte<br>`resolver`: löst `template`-Pfade zu Bytes auf | Liste aller aufgelösten Objekte in Dokumentreihenfolge | `IllegalArgumentException`: wenn eine referenzierte Vorlage nicht aufgelöst werden kann oder ungültig ist |
| `static TiledMap.MapObject merge(TiledTemplateResolver.ObjectTemplate template, int localId, String localName, String localType, Double localX, Double localY, Double localWidth, Double localHeight, Double localRotation, Long localGid, Boolean localVisible, List<TiledMap.Property> localProperties)` | Verschmilzt eine Vorlage mit lokalen Überschreibungen aus einer Eigenschafts- und Attributmenge. | `template`: Vorlage<br>`localId`: Objekt-ID<br>`localName`: lokaler Name oder `null`<br>`localType`: lokale Klasse oder `null`<br>`localX`: lokales X oder `null`<br>`localY`: lokales Y oder `null`<br>`localWidth`: lokale Breite oder `null`<br>`localHeight`: lokale Höhe oder `null`<br>`localRotation`: lokale Rotation oder `null`<br>`localGid`: lokale GID oder `null`<br>`localVisible`: lokale Sichtbarkeit oder `null`<br>`localProperties`: lokale Eigenschaften (überschreiben gleichnamige Vorlageneigenschaften) | aufgelöstes `MapObject` | – |

## `TiledTemplateResolver.ObjectTemplate`

```text
static final record TiledTemplateResolver.ObjectTemplate
```

Geparste Objektvorlage.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tilesetSource` | `String` | optionaler Tileset-Pfad aus der Vorlage (leer, falls keiner vorhanden) |
| `defaultObject` | `TiledMap.MapObject` | Standardobjekt der Vorlage |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObjectTemplate(String tilesetSource, TiledMap.MapObject defaultObject)` | Prüft das Standardobjekt. | `tilesetSource`: Tileset-Pfad<br>`defaultObject`: Standardobjekt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String tilesetSource()` | – | – | – | – |
| `TiledMap.MapObject defaultObject()` | – | – | – | – |

## `TiledTileExtensions`

```text
final class TiledTileExtensions
```

Parst Tiled-Kachelanimationen und Wang-Sets aus TSX/TMX (XML) und TSJ/TMJ (JSON) und stellt eine einfache Laufzeit-Abfrage für animierte Kacheln sowie Wang-Autotiling bereit (`#5660`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TiledTileExtensions.TilesetExtensions parse(byte[] source)` | Parst Kachelanimationen und Wang-Sets aus einer TSX-/TMX- (XML) oder TSJ-/TMJ-Quelle (JSON). | `source`: UTF-8-Bytes | extrahierte Erweiterungen | `IllegalArgumentException`: bei ungültiger Quelle |

## `TiledTileExtensions.AnimationFrame`

```text
static final record TiledTileExtensions.AnimationFrame
```

Einzelnes Animationsbild einer Kachel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tileId` | `int` | lokale Kachel-ID innerhalb des Tilesets |
| `durationMillis` | `int` | Anzeigedauer in Millisekunden (&gt; 0) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnimationFrame(int tileId, int durationMillis)` | Prüft die Dauer. | `tileId`: lokale Kachel-ID<br>`durationMillis`: Dauer in Millisekunden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int tileId()` | – | – | – | – |
| `int durationMillis()` | – | – | – | – |

## `TiledTileExtensions.TileAnimation`

```text
static final record TiledTileExtensions.TileAnimation
```

Schleifenfähige Kachelanimation mit festen Frame-Dauern.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `baseTileId` | `int` | lokale Ausgangskachel-ID |
| `frames` | `List<TiledTileExtensions.AnimationFrame>` | unveränderliche Frame-Folge |
| `totalDurationMillis` | `long` | Gesamtdauer eines Zyklus in Millisekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TileAnimation(int baseTileId, List<TiledTileExtensions.AnimationFrame> frames, long totalDurationMillis)` | Prüft die Frames. | `baseTileId`: Ausgangskachel<br>`frames`: Frames<br>`totalDurationMillis`: Gesamtdauer | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TiledTileExtensions.TileAnimation of(int baseTileId, List<TiledTileExtensions.AnimationFrame> frames)` | Erstellt eine Animation aus einer Frame-Liste und berechnet die Gesamtdauer. | `baseTileId`: lokale Ausgangskachel-ID<br>`frames`: Frames | Animation | – |
| `int tileIdAt(long elapsedMillis)` | Bestimmt die anzuzeigende Kachel-ID zum Zeitpunkt `elapsedMillis` (zyklisch per Modulo). | `elapsedMillis`: verstrichene Zeit in Millisekunden (nicht negativ) | lokale Kachel-ID des aktiven Frames | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int baseTileId()` | – | – | – | – |
| `List<TiledTileExtensions.AnimationFrame> frames()` | – | – | – | – |
| `long totalDurationMillis()` | – | – | – | – |

## `TiledTileExtensions.TilesetExtensions`

```text
static final record TiledTileExtensions.TilesetExtensions
```

Extrahierte Animationen und Wang-Sets eines Tilesets.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `animations` | `Map<Integer, TiledTileExtensions.TileAnimation>` | Animationen nach lokaler Ausgangskachel-ID |
| `wangSets` | `List<TiledTileExtensions.WangSet>` | Wang-Sets in Dokumentreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TilesetExtensions(Map<Integer, TiledTileExtensions.TileAnimation> animations, List<TiledTileExtensions.WangSet> wangSets)` | Kopiert Map und Liste unveränderlich. | `animations`: Animationen<br>`wangSets`: Wang-Sets | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<Integer, TiledTileExtensions.TileAnimation> animations()` | – | – | – | – |
| `List<TiledTileExtensions.WangSet> wangSets()` | – | – | – | – |

## `TiledTileExtensions.WangColor`

```text
static final record TiledTileExtensions.WangColor
```

Farbe innerhalb eines Wang-Sets.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name der Farbe |
| `color` | `String` | Farbwert als Hex-String (z. B. `#ff0000`) |
| `tileId` | `int` | Repräsentationskachel (-1 falls ungesetzt) |
| `probability` | `double` | relative Auswahlwahrscheinlichkeit |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WangColor(String name, String color, int tileId, double probability)` | – | `name`<br>`color`<br>`tileId`<br>`probability` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String color()` | – | – | – | – |
| `int tileId()` | – | – | – | – |
| `double probability()` | – | – | – | – |

## `TiledTileExtensions.WangSet`

```text
static final record TiledTileExtensions.WangSet
```

Wang-Set-Definition für Laufzeit-Autotiling.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name des Wang-Sets |
| `type` | `String` | Art (`corner`, `edge` oder `mixed`) |
| `colors` | `List<TiledTileExtensions.WangColor>` | definierte Farben |
| `tiles` | `List<TiledTileExtensions.WangTile>` | zugeordnete Kacheln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WangSet(String name, String type, List<TiledTileExtensions.WangColor> colors, List<TiledTileExtensions.WangTile> tiles)` | Kopiert Listen unveränderlich. | `name`: Name<br>`type`: Typ<br>`colors`: Farben<br>`tiles`: Kacheln | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `OptionalInt matchTile(int[] desiredWangIds)` | Sucht die erste Kachel, deren 8 Wang-IDs exakt zu `desiredWangIds` passen. | `desiredWangIds`: gesuchte 8 Wang-IDs (N, NE, E, SE, S, SW, W, NW) | passende lokale Kachel-ID oder leer | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String type()` | – | – | – | – |
| `List<TiledTileExtensions.WangColor> colors()` | – | – | – | – |
| `List<TiledTileExtensions.WangTile> tiles()` | – | – | – | – |

## `TiledTileExtensions.WangTile`

```text
static final record TiledTileExtensions.WangTile
```

Zuordnung einer Kachel zu den 8 Wang-Farbpositionen (im Uhrzeigersinn ab oben: N, NE, E, SE, S, SW, W, NW).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tileId` | `int` | lokale Kachel-ID |
| `wangIds` | `int[]` | 8 Wang-Farb-IDs (0 = ungesetzt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WangTile(int tileId, int[] wangIds)` | Prüft die Länge und kopiert das Array. | `tileId`: lokale Kachel-ID<br>`wangIds`: genau 8 Wang-IDs | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int[] wangIds()` | Liefert eine Kopie der 8 Wang-IDs. | – | Array der Länge 8 | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int tileId()` | – | – | – | – |

## `TileImage`

```text
final record TileImage
```

Unveränderliches CPU-Bild aus ARGB-Pixeln (nicht vormultipliziert), Eingabe und Ausgabe des `TiledMapRenderer`s.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite in Pixeln |
| `height` | `int` | Höhe in Pixeln |
| `argb` | `int[]` | `width * height` Pixel im Format `0xAARRGGBB`, zeilenweise |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TileImage(int width, int height, int[] argb)` | Prüft die Größe und kopiert die Pixel. | `width`: Breite<br>`height`: Höhe<br>`argb`: Pixel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int[] argb()` | Liefert eine Kopie der Pixel. | – | `width * height` ARGB-Werte | – |
| `int pixel(int x, int y)` | Liefert ein Pixel. | `x`: Spalte<br>`y`: Zeile | `0xAARRGGBB` | – |
| `static TileImage fromKtex(byte[] ktex)` | Dekodiert die oberste Mip-Stufe eines `texture.rgba`-Artefakts des `PpmTextureImporter`. | `ktex`: Artefakt-Bytes (`KTEX`, Breite, Höhe, Mips, RGBA8) | Bild | `IllegalArgumentException`: bei ungültigem Format |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `VideoImporter`

```text
final class VideoImporter implements AssetImporter
```

Video-Importer über die `FfmpegBridge` (`#5638`): transkodiert beliebige Quellvideos (z. B. MOV) nach VP9/WebM mit Opus-Ton und festem Keyframe-Abstand. Damit die Keyframes exakt im Raster liegen, wird die Bildrate auf eine ganze Zahl `f` konstant (CFR) gerundet und der Keyframe-Abstand auf `round(Sekunden * f)` Bilder festgelegt (`-g` = `-keyint_min`, zusätzlich `-force_key_frames`); bei 2 s ergibt das Keyframes bei 0 s, 2 s, 4 s … Einstellungen: `{@value #KEY_KEYFRAME_SECONDS}` (Standard 2), `{@value #KEY_CRF}` (Standard 32), `{@value #KEY_AUDIO_KBPS}` (Standard 96). Artefakte: `{@value #ARTIFACT_VIDEO}` und `{@value #ARTIFACT_META}`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ID` | `String` | `"kagayaki.video.webm"` | Importer-ID. |
| `ARTIFACT_VIDEO` | `String` | `"video.webm"` | Artefaktname des transkodierten Videos. |
| `ARTIFACT_META` | `String` | `"video.meta"` | Artefaktname der Metadaten (Schlüssel=Wert je Zeile). |
| `KEY_KEYFRAME_SECONDS` | `String` | `"video.keyframe.seconds"` | Einstellung: Keyframe-Abstand in Sekunden. |
| `KEY_CRF` | `String` | `"video.crf"` | Einstellung: VP9-CRF (0–63). |
| `KEY_AUDIO_KBPS` | `String` | `"video.audio.kbps"` | Einstellung: Opus-Bitrate in kbit/s. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VideoImporter(FfmpegBridge bridge)` | Erzeugt einen Importer. | `bridge`: Prozessbrücke | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | – | – | – | – |
| `int version()` | – | – | – | – |
| `void importAsset(byte[] source, ImportSettings settings, ImportContext context)` | – | `source`<br>`settings`<br>`context` | – | – |

## `VoiceAssetMapper`

```text
final class VoiceAssetMapper
```

Ordnet Voice-Dateien wie `ch01_0042_aya.ogg` per konfigurierbarem Namensmuster automatisch Dialogzeilen und Sprechern zu (`#5670`). Platzhalter im Muster: `{chapter}`, `{line}` und `{speaker}`. Alle übrigen Zeichen werden als Literale behandelt und sicher für den regulären Ausdruck maskiert. Dateiverzeichnis und Dateiendung werden vor dem Abgleich entfernt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_PATTERN` | `String` | `"{chapter}_{line}_{speaker}"` | Standardmuster für `ch01_0042_aya.ogg`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VoiceAssetMapper()` | Erzeugt einen Mapper mit dem Standardmuster `{@value #DEFAULT_PATTERN}` und führender-Null-Normalisierung. | – | – |
| `VoiceAssetMapper(String pattern, boolean normalizeLeadingZeros)` | Erzeugt einen Mapper mit konfigurierbarem Muster. | `pattern`: Muster mit `{chapter}`, `{line}`, `{speaker}`<br>`normalizeLeadingZeros`: bei `true` entsprechen `0042` und `42` derselben Zeile | `IllegalArgumentException`: wenn das Muster keinen gültigen Platzhalter enthält |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<VoiceAssetMapper.ParsedVoiceFile> parseFileName(String filePath)` | Parst einen einzelnen Dateipfad gegen das konfigurierte Muster. | `filePath`: Pfad (z. B. `assets/voice/ch01_0042_aya.ogg`) | extrahierte Felder oder leer, wenn der Name nicht zum Muster passt | – |
| `VoiceAssetMapper.MappingReport map(Collection<String> filePaths, Collection<VoiceAssetMapper.DialogueLineRef> lines)` | Verknüpft eine Menge von Voice-Dateipfaden mit Dialogzeilen. | `filePaths`: Voice-Dateipfade<br>`lines`: Dialogzeilen | Zuordnungsbericht | – |

## `VoiceAssetMapper.DialogueLineRef`

```text
static final record VoiceAssetMapper.DialogueLineRef
```

Referenz auf eine Dialogzeile im Skript.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `chapter` | `String` | Kapitelkennung (z. B. `ch01`) |
| `lineId` | `String` | Zeilenkennung (z. B. `0042` oder `42`) |
| `speaker` | `String` | Sprecherkennung (z. B. `aya`) |
| `lineKey` | `String` | eindeutiger Dialogzeilenschlüssel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DialogueLineRef(String chapter, String lineId, String speaker, String lineKey)` | Prüft Pflichtfelder. | `chapter`: Kapitel<br>`lineId`: Zeilenkennung<br>`speaker`: Sprecher<br>`lineKey`: Zeilenschlüssel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String chapter()` | – | – | – | – |
| `String lineId()` | – | – | – | – |
| `String speaker()` | – | – | – | – |
| `String lineKey()` | – | – | – | – |

## `VoiceAssetMapper.MappingReport`

```text
static final record VoiceAssetMapper.MappingReport
```

Ergebnis eines Zuordnungslaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `assignments` | `List<VoiceAssetMapper.VoiceAssignment>` | erfolgreiche Verknüpfungen |
| `unmatchedFiles` | `List<String>` | Dateien ohne passende Dialogzeile |
| `unmatchedLines` | `List<VoiceAssetMapper.DialogueLineRef>` | Dialogzeilen ohne passende Voice-Datei |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MappingReport(List<VoiceAssetMapper.VoiceAssignment> assignments, List<String> unmatchedFiles, List<VoiceAssetMapper.DialogueLineRef> unmatchedLines)` | Kopiert alle Listen unveränderlich. | `assignments`: Verknüpfungen<br>`unmatchedFiles`: nicht zugeordnete Dateien<br>`unmatchedLines`: nicht zugeordnete Zeilen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Map<String, String> byLineKey()` | Liefert die Zuordnung nach Dialogzeilenschlüssel. | – | unveränderliche Map (lineKey → Dateipfad) | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VoiceAssetMapper.VoiceAssignment> assignments()` | – | – | – | – |
| `List<String> unmatchedFiles()` | – | – | – | – |
| `List<VoiceAssetMapper.DialogueLineRef> unmatchedLines()` | – | – | – | – |

## `VoiceAssetMapper.ParsedVoiceFile`

```text
static final record VoiceAssetMapper.ParsedVoiceFile
```

Aus einem Dateinamen extrahierte Voice-Information.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `filePath` | `String` | ursprünglicher Dateipfad |
| `chapter` | `String` | Kapitel |
| `lineId` | `String` | Zeilenkennung |
| `speaker` | `String` | Sprecher |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ParsedVoiceFile(String filePath, String chapter, String lineId, String speaker)` | – | `filePath`<br>`chapter`<br>`lineId`<br>`speaker` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String filePath()` | – | – | – | – |
| `String chapter()` | – | – | – | – |
| `String lineId()` | – | – | – | – |
| `String speaker()` | – | – | – | – |

## `VoiceAssetMapper.VoiceAssignment`

```text
static final record VoiceAssetMapper.VoiceAssignment
```

Verknüpfung zwischen Voice-Datei und Dialogzeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `filePath` | `String` | Voice-Dateipfad |
| `line` | `VoiceAssetMapper.DialogueLineRef` | zugeordnete Dialogzeile |
| `speaker` | `String` | extrahierter Sprechername |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VoiceAssignment(String filePath, VoiceAssetMapper.DialogueLineRef line, String speaker)` | – | `filePath`<br>`line`<br>`speaker` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String filePath()` | – | – | – | – |
| `VoiceAssetMapper.DialogueLineRef line()` | – | – | – | – |
| `String speaker()` | – | – | – | – |

## `VoiceSilenceTrimmer`

```text
final class VoiceSilenceTrimmer
```

Entfernt führende und nachlaufende Stille aus Voice-Aufnahmen anhand eines Pegel-Schwellenwerts mit kurzer Fade-Zone gegen Knackser (`#5671`). Standardwerte: Schwelle `{@value #DEFAULT_THRESHOLD_DBFS}` dBFS, Sicherheitsrand `{@value #DEFAULT_PAD_MILLIS}` ms (strikt &le; 50 ms) und Fade-Zone `{@value #DEFAULT_FADE_MILLIS}` ms. Reines Java, mono- und mehrkanaltauglich.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_THRESHOLD_DBFS` | `double` | `-45.0` | Standard-Stille-Schwelle in dBFS. |
| `DEFAULT_PAD_MILLIS` | `double` | `10.0` | Standard-Sicherheitsrand vor und nach dem Nutzsignal in Millisekunden. |
| `DEFAULT_FADE_MILLIS` | `double` | `5.0` | Standard-Fade-Dauer an den Schnittkanten in Millisekunden. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VoiceSilenceTrimmer.TrimResult trim(float[] interleaved, int channels, int sampleRate)` | Trimmt mit Standardwerten (`{@value #DEFAULT_THRESHOLD_DBFS}` dBFS, `{@value #DEFAULT_PAD_MILLIS}` ms Rand, `{@value #DEFAULT_FADE_MILLIS}` ms Fade). | `interleaved`: interleavte Samples<br>`channels`: Kanalzahl (&ge; 1)<br>`sampleRate`: Abtastrate in Hz (&gt; 0) | Trimmergebnis | – |
| `static VoiceSilenceTrimmer.TrimResult trim(float[] interleaved, int channels, int sampleRate, double thresholdDbfs, double padMillis, double fadeMillis)` | Trimmt führende und nachlaufende Stille mit konfigurierbaren Parametern. | `interleaved`: interleavte Samples<br>`channels`: Kanalzahl (&ge; 1)<br>`sampleRate`: Abtastrate in Hz (&gt; 0)<br>`thresholdDbfs`: Pegelschwelle in dBFS (z. B. `-45.0`)<br>`padMillis`: Sicherheitsrand vor/nach dem Nutzsignal in ms (&ge; 0)<br>`fadeMillis`: Dauer von Fade-in/Fade-out in ms (&ge; 0) | Trimmergebnis | – |

## `VoiceSilenceTrimmer.TrimResult`

```text
static final record VoiceSilenceTrimmer.TrimResult
```

Ergebnis einer Stille-Trimmung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `samples` | `float[]` | getrimmte interleavte Samples |
| `trimmedLeadingFrames` | `int` | entfernte Frames am Anfang |
| `trimmedTrailingFrames` | `int` | entfernte Frames am Ende |
| `leadingSilenceMillis` | `double` | verbleibende führende Stille in Millisekunden |
| `trailingSilenceMillis` | `double` | verbleibende nachlaufende Stille in Millisekunden |
| `allSilent` | `boolean` | `true`, wenn kein Sample über der Schwelle lag |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TrimResult(float[] samples, int trimmedLeadingFrames, int trimmedTrailingFrames, double leadingSilenceMillis, double trailingSilenceMillis, boolean allSilent)` | Kopiert das Ergebnis-Array. | `samples`: Samples<br>`trimmedLeadingFrames`: entfernte Anfangs-Frames<br>`trimmedTrailingFrames`: entfernte End-Frames<br>`leadingSilenceMillis`: führende Stille in ms<br>`trailingSilenceMillis`: nachlaufende Stille in ms<br>`allSilent`: komplett still | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float[] samples()` | Liefert eine Kopie der getrimmten Samples. | – | Samples | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int trimmedLeadingFrames()` | – | – | – | – |
| `int trimmedTrailingFrames()` | – | – | – | – |
| `double leadingSilenceMillis()` | – | – | – | – |
| `double trailingSilenceMillis()` | – | – | – | – |
| `boolean allSilent()` | – | – | – | – |
