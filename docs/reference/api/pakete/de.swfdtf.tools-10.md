# `de.swfdtf.tools`: VpakStreamInstaller bis ZstdFrameCodec

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `VpakStreamInstaller`

```text
final class VpakStreamInstaller implements AutoCloseable
```

Lädt Chunk-Gruppen eines `VpakStreamManifest` on demand in ein Installationsverzeichnis (`#2851`). Erlaubt sind `https` sowie `http` nur auf Loopback; Größe und SHA-256 werden vor dem Entpacken geprüft, Archivpfade dürfen das Zielverzeichnis nicht verlassen. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VpakStreamInstaller(VpakStreamManifest manifest, Path installDir)` | Erzeugt einen Installer. | `manifest`: geprüftes Manifest<br>`installDir`: Zielverzeichnis des Spiels | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void installBootstrap()` | Installiert die Bootstrap-Gruppe. | – | – | `IOException`: bei Download-, Prüf- oder Schreibfehlern |
| `boolean ensureLabel(String label)` | Stellt sicher, dass die Gruppe installiert ist, die das Label definiert. | `label`: Label-Name | `true`, wenn dafür jetzt heruntergeladen wurde | `IOException`: bei Download-, Prüf- oder Schreibfehlern<br>`IllegalArgumentException`: wenn keine Gruppe das Label kennt |
| `Set<String> installedGroups()` | Installierte Gruppen dieser Instanz. | – | Gruppen-IDs in Installationsreihenfolge | – |
| `static VpakStreamManifest readManifest(Path file)` | Liest ein Manifest aus einer Datei. | `file`: Manifest-Datei | geprüftes Manifest | `IOException`: bei Lesefehlern oder Überschreiten der Größengrenze |
| `void close()` | – | – | – | – |

## `VpakStreamManifest`

```text
final record VpakStreamManifest
```

Streaming-Manifest `.vpak.stream.json` (`#2851`): Chunk-Gruppen (`bootstrap`, `episodic_N`) mit CDN-URL, Größe, SHA-256, Asset-Bytes und enthaltenen Labels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `groups` | `List<VpakStreamManifest.Group>` | Gruppen in Ladereihenfolge; die erste ist `BOOTSTRAP` |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCHEMA` | `String` | `"kagayaki.vpak.stream/v1"` | Schema-Kennung des Manifests. |
| `FILE_SUFFIX` | `String` | `".vpak.stream.json"` | Dateiendung des Manifests. |
| `BOOTSTRAP` | `String` | `"bootstrap"` | Name der Gruppe für die Erstinstallation. |
| `MAX_JSON_BYTES` | `int` | `1048576` | Obergrenze für eingelesene Manifeste in Bytes. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VpakStreamManifest(List<VpakStreamManifest.Group> groups)` | Kopiert die Gruppen und verlangt eine führende Bootstrap-Gruppe. | `groups` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double bootstrapAssetShare()` | Anteil der Bootstrap-Assets an allen Assets. | – | Wert zwischen 0 und 1 (0 ohne Assets) | – |
| `String toJson()` | Serialisiert das Manifest als JSON. | – | JSON-Text | – |
| `static VpakStreamManifest parse(String json)` | Liest ein Manifest; der Inhalt gilt als nicht vertrauenswürdig. | `json`: JSON-Text | geprüftes Manifest | `IllegalArgumentException`: bei unbekanntem Schema oder ungültigen Feldern |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<VpakStreamManifest.Group> groups()` | – | – | – | – |

## `VpakStreamManifest.Group`

```text
static final record VpakStreamManifest.Group
```

Eine nachladbare Chunk-Gruppe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | `bootstrap` oder `episodic_N` |
| `url` | `String` | Download-Adresse auf dem CDN |
| `size` | `long` | Größe der `.vpak`-Datei in Bytes |
| `sha256` | `String` | Prüfsumme der `.vpak`-Datei (hexadezimal) |
| `assetBytes` | `long` | unkomprimierte Bytes der enthaltenen Dateien unter `assets/` |
| `labels` | `List<String>` | in den Skripten der Gruppe definierte Labels |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Group(String id, String url, long size, String sha256, long assetBytes, List<String> labels)` | Prüft die Felder und kopiert die Labels. | `id`<br>`url`<br>`size`<br>`sha256`<br>`assetBytes`<br>`labels` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String url()` | – | – | – | – |
| `long size()` | – | – | – | – |
| `String sha256()` | – | – | – | – |
| `long assetBytes()` | – | – | – | – |
| `List<String> labels()` | – | – | – | – |

## `VpakStreamPackager`

```text
final class VpakStreamPackager
```

Teilt ein Projekt in `bootstrap.vpak` und `episodic_N.vpak` samt `VpakStreamManifest` (`#2851`). Skripte und übrige Nicht-Asset-Dateien liegen vollständig im Bootstrap (das Projekt wird beim Start komplett geparst). Assets folgen dem ersten Skript, das sie braucht: als Pfad-Literal oder über ein per `scene`/`show` benutztes Bild. Alles, was kein Episoden-Skript allein braucht, bleibt im Bootstrap; nirgends referenzierte Assets landen in der letzten Episode. Dynamisch zusammengesetzte Pfade werden nicht erkannt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VpakStreamManifest build(Path projectDir, Path outputDir, String cdnBaseUrl, List<List<String>> episodeScripts)` | Baut die Chunk-Dateien und das Manifest `game.vpak.stream.json`. | `projectDir`: Projektwurzel<br>`outputDir`: Zielverzeichnis<br>`cdnBaseUrl`: Basis-URL, unter der die `.vpak`-Dateien liegen werden<br>`episodeScripts`: je Episode die projektrelativen Skripte; alle übrigen Skripte gehören zum Bootstrap | geschriebenes Manifest | `IOException`: bei Lese- oder Schreibfehlern |

## `VpakV3Archive`

```text
final class VpakV3Archive implements VfsSource, AutoCloseable
```

Lesezugriff auf `.vpak`-Container im Format v3 (`#2824`); Format siehe `VpakV3Writer`. Einträge werden nie komplett dekomprimiert, um einen Ausschnitt zu lesen: `openSeekable(String)` liefert einen `VpakSeekableChannel`, der über die Seek-Table nur die betroffenen Frames liest. Archive im Format v1/v2 liest weiterhin `VpakArchiver`; `isV3(Path)` unterscheidet die Formate.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VpakV3Archive open(Path file)` | Öffnet ein v3-Archiv mit den Referenz-Codecs (`ZstdFrameCodec`, `DeflateFrameCodec`). | `file`: Archivdatei | geöffnetes Archiv | `IOException`: wenn Kopf oder Inhaltsverzeichnis ungültig sind |
| `static VpakV3Archive open(Path file, List<VpakFrameCodec> extraCodecs)` | Öffnet ein v3-Archiv; zusätzliche Codecs ersetzen Referenz-Codecs gleicher Kennung (z. B. nativer Zstd). | `file`: Archivdatei<br>`extraCodecs`: zusätzliche oder ersetzende Codecs | geöffnetes Archiv | `IOException`: wenn Kopf oder Inhaltsverzeichnis ungültig sind |
| `static VpakV3Archive openVerified(Path file, PackageSignatureVerifier verifier)` | Prüft die abgetrennte Ed25519-Signatur (`<archiv>.sig`) und öffnet das Archiv erst danach (`#3225`). | `file`: Archivdatei<br>`verifier`: Signaturprüfer | geöffnetes Archiv | `IOException`: wenn Kopf oder Inhaltsverzeichnis ungültig sind<br>`SecurityException`: wenn die Signatur fehlt oder das Archiv manipuliert ist |
| `static boolean isV3(Path file)` | Prüft, ob eine Datei ein `.vpak` im Format v3 ist. | `file`: Datei | `true` bei Magic `VPAK` und Version 3 | `IOException`: wenn die Datei nicht gelesen werden kann |
| `List<VpakV3Writer.EntryInfo> entries()` | Liefert alle Einträge in Archivreihenfolge. | – | unveränderliche Liste | – |
| `VpakSeekableChannel openSeekable(String path)` | Öffnet einen Eintrag für wahlfreien Zugriff. | `path`: Archivpfad | Kanal über den Klartext des Eintrags (lädt nur die Seek-Table) | `IOException`: wenn der Eintrag fehlt, der Codec unbekannt oder die Seek-Table beschädigt ist |
| `String describe()` | – | – | – | – |
| `boolean exists(String path)` | – | `path` | – | – |
| `byte[] read(String path)` | – | `path` | – | `IOException` |
| `List<String> list(String directory)` | – | `directory` | – | – |
| `void close()` | – | – | – | `IOException` |

## `VpakV3Writer`

```text
final class VpakV3Writer implements AutoCloseable
```

Schreibt `.vpak`-Container im Format v3 mit Seekable-Frame-Einträgen (`#2824`). Layout (Big Endian außer den Zstd-Strukturen): Kopf (20 B) "VPAK" · u32 version = 3 · u32 entryCount · u64 tocOffset Einträge je Eintrag: unabhängige Frames (je `frameSize` Bytes Klartext) + Seek-Table als Zstd-Skippable-Frame (Magic 0x184D2A5E) im Zstd-Seekable-Format: \[u32 LE compressedSize · u32 LE decompressedSize · u32 LE XXH64-Low32\]\* · u32 LE frameCount · u8 descriptor (Bit 7 = Checksummen) · u32 LE 0x8F92EAB1 TOC je Eintrag: u16 Pfadlänge · UTF-8-Pfad · u8 codecId · u32 frameSize · u64 uncompressedSize · u64 dataOffset · u64 storedSize (inkl. Seek-Table) Mit `ZstdFrameCodec` ist jeder Eintrag ein gültiger Zstd-Seekable-Stream. Einträge werden gestreamt geschrieben, sind also nicht durch den Heap begrenzt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FORMAT_VERSION` | `int` | `3` | Formatversion des Containers. |
| `DEFAULT_FRAME_SIZE` | `int` | `131072` | Standard-Framegröße (= maximale Zstd-Blockgröße). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VpakV3Writer(Path output, VpakFrameCodec codec, int frameSize)` | Öffnet eine neue Archivdatei (wird überschrieben). | `output`: Zieldatei<br>`codec`: Frame-Codec<br>`frameSize`: Klartext-Bytes je Frame (4 KiB .. 16 MiB) | `IOException`: wenn die Datei nicht angelegt werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `VpakV3Writer.EntryInfo addEntry(String path, byte[] data)` | Fügt einen Eintrag aus einem Byte-Array hinzu. | `path`: Archivpfad<br>`data`: Inhalt | Metadaten | `IOException`: bei Schreibfehlern |
| `VpakV3Writer.EntryInfo addEntry(String path, InputStream source)` | Fügt einen Eintrag gestreamt hinzu. | `path`: Archivpfad<br>`source`: Quelle (wird bis zum Ende gelesen, nicht geschlossen) | Metadaten | `IOException`: bei Lese- oder Schreibfehlern |
| `List<VpakV3Writer.EntryInfo> entries()` | Liefert die bisher geschriebenen Einträge. | – | unveränderliche Liste | – |
| `void close()` | Schreibt Inhaltsverzeichnis und Kopf und schließt die Datei. | – | – | `IOException`: bei Schreibfehlern |

## `VpakV3Writer.EntryInfo`

```text
static final record VpakV3Writer.EntryInfo
```

Metadaten eines geschriebenen Eintrags.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `path` | `String` | Archivpfad |
| `codecId` | `int` | Codec-Kennung |
| `frameSize` | `int` | Klartext-Bytes je Frame (letzter Frame ggf. kürzer) |
| `uncompressedSize` | `long` | Klartextgröße |
| `dataOffset` | `long` | Dateiposition des ersten Frames |
| `storedSize` | `long` | gespeicherte Größe inklusive Seek-Table |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EntryInfo(String path, int codecId, int frameSize, long uncompressedSize, long dataOffset, long storedSize)` | – | `path`<br>`codecId`<br>`frameSize`<br>`uncompressedSize`<br>`dataOffset`<br>`storedSize` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String path()` | – | – | – | – |
| `int codecId()` | – | – | – | – |
| `int frameSize()` | – | – | – | – |
| `long uncompressedSize()` | – | – | – | – |
| `long dataOffset()` | – | – | – | – |
| `long storedSize()` | – | – | – | – |

## `VpakVfsSource`

```text
final class VpakVfsSource implements VfsSource, AutoCloseable
```

Schreibgeschützte `VfsSource` auf einem `.vpak`-Archiv (`#5424`). Liest Einträge CRC32-verifiziert über `VpakArchiver.VpakArchive`, ohne das Archiv zu entpacken.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VpakVfsSource(Path archivePath)` | Öffnet ein unverschlüsseltes Archiv. | `archivePath`: Pfad der `.vpak`-Datei | `IOException`: wenn das Archiv nicht gelesen werden kann |
| `VpakVfsSource(Path archivePath, String decryptionKey)` | Öffnet ein (optional verschlüsseltes) Archiv. | `archivePath`: Pfad der `.vpak`-Datei<br>`decryptionKey`: Passphrase für Format v2 oder `null` | `IOException`: wenn das Archiv nicht gelesen werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VpakVfsSource openVerified(Path archivePath, String decryptionKey, PackageSignatureVerifier verifier)` | Prüft die abgetrennte Ed25519-Signatur (`<archiv>.sig`) und mountet das Archiv erst danach (`#3225`). Bei manipuliertem Kopf oder Inhalt wird nichts gelesen oder extrahiert. | `archivePath`: Pfad der `.vpak`-Datei<br>`decryptionKey`: Passphrase für Format v2 oder `null`<br>`verifier`: Signaturprüfer | gemountete Quelle | `IOException`: wenn das Archiv nicht gelesen werden kann<br>`SecurityException`: wenn die Signatur fehlt oder das Archiv manipuliert ist |
| `String describe()` | – | – | – | – |
| `boolean exists(String path)` | – | `path` | – | – |
| `byte[] read(String path)` | – | `path` | – | `IOException` |
| `List<String> list(String directory)` | – | `directory` | – | – |
| `void close()` | – | – | – | `IOException` |

## `VpatchTransaction`

```text
final class VpatchTransaction
```

Atomares In-Place-Anwenden mehrerer `.vpatch`-Dateien mit Write-Ahead-Journal (`#2830`). Ablauf: Journal `{@value #JOURNAL}` mit allen Zielnamen schreiben (fsync), je Ziel das Original als `<name>``{@value #BACKUP_SUFFIX}` sichern (Hardlink, sonst Kopie mit atomarem Rename), dann jedes Ziel über `VpakDeltaPatcher` neu bauen und atomar ersetzen. Erst die Zeile `COMMIT` macht die Transaktion gültig. `recover(Path)` stellt ohne `COMMIT` alle Originale wieder her; der Spielstart (`StandaloneMain`) ruft es auf. Zielnamen sind reine Dateinamen im Verzeichnis (kein Pfad-Traversal). Nicht für gleichzeitige Aufrufe auf demselben Verzeichnis gedacht.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `JOURNAL` | `String` | `".vpatch.journal"` | Dateiname des Journals. |
| `BACKUP_SUFFIX` | `String` | `".vpatch-bak"` | Endung der Sicherungskopien. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void apply(Path directory, Map<String, Path> patches)` | Wendet alle Patches als eine Transaktion an. | `directory`: Installationsverzeichnis<br>`patches`: Zieldateiname → Patch-Datei (Reihenfolge = Anwendungsreihenfolge) | – | `IOException`: bei jedem Fehler; die Originale sind dann wiederhergestellt |
| `static boolean recover(Path directory)` | Schließt eine unterbrochene Transaktion ab: ohne `COMMIT` Rollback, sonst Aufräumen. | `directory`: Installationsverzeichnis | `true`, wenn ein Rollback durchgeführt wurde | `IOException`: wenn das Journal ungültig ist oder die Wiederherstellung scheitert |

## `VramTreemap`

```text
final class VramTreemap extends UiNode
```

Flächenproportionale Darstellung des Texturspeichers; ein Klick selektiert das Asset im Browser und bietet das Verkleinern an (`#1285`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VramTreemap(AssetBrowserView browser, Consumer<String> downscale)` | Erzeugt die Treemap. | `browser`: Asset-Browser für die Selektion<br>`downscale`: Aktion, z. B. `AssetBatchProcessor.Operation#HALVE` auf dem Pfad | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void show(List<VramTreemap.Entry> textures)` | Zeigt die Texturen. | `textures`: Einträge | – | – |
| `List<VramTreemap.Block> blocks()` | Platzierte Blöcke. | – | Blöcke | – |
| `void layout(Rect2f resolvedBounds)` | – | `resolvedBounds` | – | – |

## `VramTreemap.Block`

```text
static final record VramTreemap.Block
```

Ein platzierter Block.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entry` | `VramTreemap.Entry` | Textur |
| `area` | `Rect2f` | Rechteck |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Block(VramTreemap.Entry entry, Rect2f area)` | – | `entry`<br>`area` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `VramTreemap.Entry entry()` | – | – | – | – |
| `Rect2f area()` | – | – | – | – |

## `VramTreemap.Entry`

```text
static final record VramTreemap.Entry
```

Eine Textur.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `asset` | `String` | Asset-Pfad |
| `bytes` | `long` | belegter GPU-Speicher |
| `format` | `String` | Pixelformat |
| `mipmapped` | `boolean` | mit Mipmaps |
| `lastUsedNanos` | `long` | letzte Verwendung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String asset, long bytes, String format, boolean mipmapped, long lastUsedNanos)` | – | `asset`<br>`bytes`<br>`format`<br>`mipmapped`<br>`lastUsedNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VramTreemap.Entry of(Texture texture)` | Aus einer geladenen Textur. | `texture`: Textur; ihr Name ist der Asset-Pfad | Eintrag | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String asset()` | – | – | – | – |
| `long bytes()` | – | – | – | – |
| `String format()` | – | – | – | – |
| `boolean mipmapped()` | – | – | – | – |
| `long lastUsedNanos()` | – | – | – | – |

## `VSCodeLaunchConfigGenerator`

```text
final class VSCodeLaunchConfigGenerator
```

Erzeugt die VS-Code-Debug-Konfiguration `.vscode/launch.json` für ein KAGAYAKI-Projekt (#5292). Die erste Konfiguration ist „Spiel starten“ mit Debugger; VS Code startet sie bei „F5“ ohne weitere Auswahl. Zusätzlich gibt es „Start ab Label“ (über das Eingabefeld `startLabel`, Engine-Argument `--start-label`) und „An laufendes Studio anhängen“ (JDWP-Port `{@value #DEBUG_PORT}`). Der Attach-Eintrag setzt voraus, dass das Studio mit `-agentlib:jdwp` auf diesem Port gestartet wurde; die Engine tut das nicht selbst.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LAUNCH_FILE` | `String` | `".vscode/launch.json"` | Relativer Pfad der erzeugten Datei im Projektverzeichnis. |
| `MAIN_CLASS` | `String` | `"de.swfdtf.Main"` | Einstiegsklasse der Engine (Studio und Standalone). |
| `DEBUG_PORT` | `int` | `5005` | JDWP-Port für „An laufendes Studio anhängen“. |
| `START_LABEL_INPUT` | `String` | `"startLabel"` | Name des Eingabefelds für das Startlabel. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static JsonObject create()` | Baut das Launch-Dokument mit allen Konfigurationen. | – | JSON-Objekt mit `version`, `configurations` und `inputs` | – |
| `static String toJson()` | Liefert das Launch-Dokument als eingerückten JSON-Text. | – | JSON-Text für `LAUNCH_FILE` | – |
| `static Path write(Path projectDir)` | Schreibt `LAUNCH_FILE` in das Projektverzeichnis und legt das Verzeichnis `.vscode` an. | `projectDir`: Wurzel des KAGAYAKI-Projekts | Pfad der geschriebenen Datei | `IOException`: wenn das Schreiben fehlschlägt |

## `VulkanBackendPipelineFactory`

```text
final class VulkanBackendPipelineFactory implements ShaderHotReloader.PipelineFactory<Long>
```

Pipeline-Fabrik des `ShaderHotReloader` für den `PipelineBackend`-SPI (`#4650`): übersetzt die GLSL-Stufen mit dem `ShaderTranspiler` nach Vulkan-GLSL, validiert sie und lässt das Backend je Quelltext-Hash eine Pipeline erzeugen. Ohne echtes Vulkan im Build (kein `lwjgl-vulkan`) läuft sie nur gegen headless Backends wie `SimulatedPipelineCompiler`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VulkanBackendPipelineFactory(PipelineBackend backend)` | Erzeugt die Fabrik. | `backend`: Backend, das `createPipeline`/`destroyPipeline` ausführt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Long create(ShaderHotReloader.Program program)` | – | `program` | – | `ShaderHotReloader.ShaderCompileException` |
| `void destroy(Long pipeline)` | – | `pipeline` | – | – |

## `WasmSizeProfiler`

```text
final class WasmSizeProfiler
```

WASM-Größenprofiler (`#5546`): ordnet die Funktionsgrößen der Code-Sektion über die Name-Sektion (`paket.Klasse::methode`) Klassen und Paketen zu und zeigt die größten Beiträge als Treemap. Zugeordnet wird nur Code; Daten, Typen und Namen stehen als Sektionen im Bericht.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `RUNTIME` | `String` | `"(Laufzeit)"` | Sammelname für Funktionen ohne Java-Klasse (TeaVM-Hilfsfunktionen). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WasmSizeProfiler.Report analyze(byte[] wasm)` | Zerlegt ein Modul. | `wasm`: Modul | Bericht | `IllegalArgumentException`: wenn es kein WASM-Modul ist oder die Funktionsnamen fehlen |
| `static void main(String[] args)` | Kommandozeile: `<modul.wasm> <bericht.html>`. | `args`: Modul und Zieldatei | – | `IOException`: bei Dateifehlern |

## `WasmSizeProfiler.Entry`

```text
static final record WasmSizeProfiler.Entry
```

Beitrag einer Klasse oder eines Pakets.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `bytes` | `long` | Codebytes |
| `share` | `double` | Anteil an allen Codebytes in Prozent |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String name, long bytes, double share)` | – | `name`<br>`bytes`<br>`share` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `long bytes()` | – | – | – | – |
| `double share()` | – | – | – | – |

## `WasmSizeProfiler.Report`

```text
static final record WasmSizeProfiler.Report
```

Ergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `totalBytes` | `long` | Größe des Moduls |
| `codeBytes` | `long` | Summe aller Funktionsrümpfe |
| `classes` | `List<WasmSizeProfiler.Entry>` | Klassen, größte zuerst |
| `packages` | `List<WasmSizeProfiler.Entry>` | Pakete, größte zuerst |
| `sections` | `Map<String, Long>` | Bytes je Sektion |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(long totalBytes, long codeBytes, List<WasmSizeProfiler.Entry> classes, List<WasmSizeProfiler.Entry> packages, Map<String, Long> sections)` | – | `totalBytes`<br>`codeBytes`<br>`classes`<br>`packages`<br>`sections` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<WasmSizeProfiler.Entry> largestClasses(int count)` | Die größten Klassen. | `count`: Anzahl | höchstens `count` Einträge ohne `WasmSizeProfiler#RUNTIME` | – |
| `String toHtml()` | Selbstständige HTML-Seite mit Treemap der Pakete samt Klassen und den zehn größten Klassen. | – | HTML | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long totalBytes()` | – | – | – | – |
| `long codeBytes()` | – | – | – | – |
| `List<WasmSizeProfiler.Entry> classes()` | – | – | – | – |
| `List<WasmSizeProfiler.Entry> packages()` | – | – | – | – |
| `Map<String, Long> sections()` | – | – | – | – |

## `WavLoopPointFinder`

```text
final class WavLoopPointFinder
```

Schlägt knackfreie Schleifenpunkte für unkomprimierte 16-Bit-PCM-WAV-Dateien vor (`#1382`). Die Suche verwendet nur steigende Nulldurchgänge als Kandidaten, damit Anfang und Ende der Schleife in dieselbe Schwingungsrichtung zeigen. Gewählt wird das Paar mit der kleinsten Sprungdifferenz `|x[loopEnd - 1] - x[loopStart]|`, normiert auf den Bereich -1..1.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_JUMP` | `double` | `0.01` | Größte zulässige Sprungdifferenz am Schleifenübergang (normierte Amplitude). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double[] readMonoSamples(byte[] wav)` | Liest eine unkomprimierte 16-Bit-PCM-WAV-Datei und mischt alle Kanäle zu Mono. | `wav`: Dateiinhalt | Samples normiert auf -1..1 | `IOException`: wenn der Container kein gültiges 16-Bit-PCM-WAV ist |
| `static WavLoopPointFinder.LoopSuggestion suggest(double[] samples, int minLength)` | Sucht den Schleifenpunkt-Vorschlag mit der kleinsten Sprungdifferenz. | `samples`: Mono-Samples normiert auf -1..1<br>`minLength`: kleinste zulässige Schleifenlänge in Samples | Vorschlag mit Sprungdifferenz | `IllegalArgumentException`: wenn keine Kandidatenpaare existieren |

## `WavLoopPointFinder.LoopSuggestion`

```text
static final record WavLoopPointFinder.LoopSuggestion
```

Vorschlag für Schleifen-Offsets in Samples.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `loopStart` | `int` | erster Sample-Index der Schleife |
| `loopEnd` | `int` | Sample-Index hinter dem letzten gespielten Sample (exklusiv) |
| `jump` | `double` | Sprungdifferenz am Übergang, normiert auf -1..1 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LoopSuggestion(int loopStart, int loopEnd, double jump)` | – | `loopStart`<br>`loopEnd`<br>`jump` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int loopStart()` | – | – | – | – |
| `int loopEnd()` | – | – | – | – |
| `double jump()` | – | – | – | – |

## `WebManifestGenerator`

```text
final class WebManifestGenerator
```

Erzeugt `manifest.webmanifest` samt Icons aus den Projekteinstellungen (`#5467`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FILE_NAME` | `String` | `"manifest.webmanifest"` | Dateiname des Manifests. |
| `APPLE_ICON` | `String` | `"apple-touch-icon.png"` | Dateiname des Apple-Touch-Icons (iOS nutzt kein Manifest-Icon). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String themeColor(ProjectDescriptor descriptor)` | Theme-Farbe aus der Akzentfarbe oder `DEFAULT_COLOR`. | `descriptor`: Projekteinstellungen | `#rrggbb` | – |
| `static Path generate(ProjectDescriptor descriptor, Path projectRoot, Path outputDir)` | Schreibt Manifest und Icons (192 und 512 px, Maskable) sowie `{@value #APPLE_ICON}`. Ohne `iconPath` entsteht ein einfarbiges Icon in der Akzentfarbe. | `descriptor`: Projekteinstellungen<br>`projectRoot`: Projektwurzel für den Icon-Pfad<br>`outputDir`: Zielverzeichnis des Web-Builds | Manifestdatei | `IOException`: wenn das Icon fehlt, kein unterstütztes PNG ist oder nicht geschrieben werden kann |

## `WebPreviewServer`

```text
final class WebPreviewServer implements AutoCloseable
```

Lokaler Web-Vorschauserver (`#5490`) mit Cross-Origin-Isolation-Headern. Liefert ein Verzeichnis nur auf `127.0.0.1` aus und setzt bei jeder Antwort `Cross-Origin-Opener-Policy: same-origin` und `Cross-Origin-Embedder-Policy: require-corp`. Damit kann der Browser `crossOriginIsolated` setzen und `SharedArrayBuffer` sowie Threads freigeben. Pfade außerhalb des Wurzelverzeichnisses werden mit 403 abgewiesen. Ein einzelner `Range: bytes=a-b`-Bereich wird mit `206` und `Content-Range` beantwortet und streamend gelesen, damit der Browser Teile großer `.vpak`-Archive gezielt lädt (`#5439`). Ob ein echter Web-Build im Browser `crossOriginIsolated === true` meldet, prüft dieser Server nicht; das verlangt einen Browserlauf.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HEADER_OPENER_POLICY` | `String` | `"Cross-Origin-Opener-Policy"` | Header für Cross-Origin-Opener-Policy. |
| `HEADER_EMBEDDER_POLICY` | `String` | `"Cross-Origin-Embedder-Policy"` | Header für Cross-Origin-Embedder-Policy. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WebPreviewServer start(Path root, int port)` | Startet den Server auf `127.0.0.1`. | `root`: Verzeichnis mit dem Web-Build<br>`port`: Port; `0` wählt einen freien Port | laufender Server; mit `close()` beenden | `IOException`: wenn der Port nicht gebunden werden kann |
| `int port()` | Liefert den tatsächlich gebundenen Port. | – | Port | – |
| `void close()` | Beendet den Server sofort. | – | – | – |

## `WidgetBudgetPolicy`

```text
final class WidgetBudgetPolicy
```

Erlaubte Textausdehnung je Widget-Art gegenüber dem Quelltext (`#2736`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<QaFinding> check(String widget, String source, String target)` | Prüft die Ausdehnung gegen das Widget-Budget. | `widget`: Widget-Art, z. B. `TabButton`; unbekannte bekommen 35 %<br>`source`: Quelltext<br>`target`: Übersetzung | höchstens ein Befund `WIDGET_BUDGET_EXCEEDED` | – |

## `WorldEditCommandStack`

```text
final class WorldEditCommandStack
```

Transaktionaler Undo/Redo-Stack des World-Editors (`#3827`). Eine Transaktion (z. B. ein Pinselstrich) bündelt beliebig viele `WorldEditDelta`s, die der Aufrufer bereits auf die Szene angewandt hat. Undo macht die Deltas in umgekehrter Reihenfolge rückgängig, Redo wendet sie in Originalreihenfolge erneut an. Die History ist über ihren Byte-Bedarf begrenzt (Standard 64 MB); bei Überschreitung fallen die ältesten Transaktionen weg.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MAX_HISTORY_BYTES` | `long` | `67108864` | Standardobergrenze der History: 64 MB. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorldEditCommandStack(WorldEditorScene scene)` | Erzeugt einen Stack mit `DEFAULT_MAX_HISTORY_BYTES`. | `scene`: Szene | – |
| `WorldEditCommandStack(WorldEditorScene scene, long maxHistoryBytes)` | Erzeugt einen Stack. | `scene`: Szene<br>`maxHistoryBytes`: Obergrenze der History (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `WorldEditorScene scene()` | Szene des Stacks. | – | Szene | – |
| `void begin(String label)` | Öffnet eine Transaktion. | `label`: Beschreibung (z. B. „Tile-Pinsel“) | – | `IllegalStateException`: wenn bereits eine offen ist |
| `boolean isOpen()` | Ob eine Transaktion offen ist. | – | `true`, wenn offen | – |
| `void record(WorldEditDelta delta)` | Nimmt ein bereits angewandtes Delta in die offene Transaktion auf. | `delta`: Delta | – | `IllegalStateException`: ohne offene Transaktion |
| `boolean commit()` | Schließt die offene Transaktion ab; leere Transaktionen werden verworfen. Leert die Redo-History. | – | `true`, wenn eine nicht leere Transaktion gespeichert wurde | – |
| `void rollback()` | Verwirft die offene Transaktion und macht ihre Deltas in umgekehrter Reihenfolge rückgängig. | – | – | – |
| `boolean undo()` | Macht die letzte Transaktion rückgängig. | – | `false`, wenn nichts rückgängig zu machen ist | – |
| `boolean redo()` | Wiederholt die zuletzt rückgängig gemachte Transaktion. | – | `false`, wenn nichts zu wiederholen ist | – |
| `int undoSize()` | Anzahl rückgängig machbarer Transaktionen. | – | Anzahl | – |
| `int redoSize()` | Anzahl wiederholbarer Transaktionen. | – | Anzahl | – |
| `Optional<String> nextUndoLabel()` | Beschreibung der nächsten Undo-Transaktion. | – | Beschreibung, falls vorhanden | – |
| `long historyBytes()` | Geschätzter Heap-Bedarf der gesamten History (Undo und Redo). | – | Bytes | – |
| `long maxHistoryBytes()` | Obergrenze der History. | – | Bytes | – |

## `WorldEditDelta`

```text
sealed interface WorldEditDelta
```

Minimale, umkehrbare Änderung an einer `WorldEditorScene` (`#3827`). Gespeichert wird nur der betroffene Ausschnitt: eine Tile-Region, ein Heightmap-Rechteck oder der Vorher-/Nachher-Zustand einer Entity.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(WorldEditorScene scene)` | Wendet den Nachher-Zustand an. | `scene`: Szene | – | – |
| `void revert(WorldEditorScene scene)` | Stellt den Vorher-Zustand wieder her. | `scene`: Szene | – | – |
| `long historyBytes()` | Geschätzter Heap-Bedarf dieses Deltas in der History. | – | Bytes | – |

## `WorldEditDelta.EntityChange`

```text
static final record WorldEditDelta.EntityChange implements WorldEditDelta
```

Vorher-/Nachher-Zustand einer Entity (`null` = existiert nicht; Anlegen bzw. Löschen).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `long` | Entity-ID |
| `before` | `WorldEditorScene.EditorEntity` | Zustand vorher oder `null` |
| `after` | `WorldEditorScene.EditorEntity` | Zustand nachher oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EntityChange(long id, WorldEditorScene.EditorEntity before, WorldEditorScene.EditorEntity after)` | Prüft die Konsistenz. | `id`: ID<br>`before`: vorher<br>`after`: nachher | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(WorldEditorScene scene)` | – | `scene` | – | – |
| `void revert(WorldEditorScene scene)` | – | `scene` | – | – |
| `long historyBytes()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long id()` | – | – | – | – |
| `WorldEditorScene.EditorEntity before()` | – | – | – | – |
| `WorldEditorScene.EditorEntity after()` | – | – | – | – |

## `WorldEditDelta.HeightRect`

```text
static final record WorldEditDelta.HeightRect implements WorldEditDelta
```

Rechteck der Höhenkarte (zeilenweise Vorher-/Nachher-Höhen).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | Start-Sample X |
| `z` | `int` | Start-Sample Z |
| `w` | `int` | Breite in Samples |
| `h` | `int` | Höhe in Samples |
| `before` | `float[]` | Höhen vorher |
| `after` | `float[]` | Höhen nachher |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HeightRect(int x, int z, int w, int h, float[] before, float[] after)` | Prüft die Puffergrößen. | `x`: Start X<br>`z`: Start Z<br>`w`: Breite<br>`h`: Höhe<br>`before`: vorher<br>`after`: nachher | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(WorldEditorScene scene)` | – | `scene` | – | – |
| `void revert(WorldEditorScene scene)` | – | `scene` | – | – |
| `long historyBytes()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int z()` | – | – | – | – |
| `int w()` | – | – | – | – |
| `int h()` | – | – | – | – |
| `float[] before()` | – | – | – | – |
| `float[] after()` | – | – | – | – |

## `WorldEditDelta.TileRegion`

```text
static final record WorldEditDelta.TileRegion implements WorldEditDelta
```

Rechteckiger Tile-Ausschnitt einer Ebene (zeilenweise Vorher-/Nachher-IDs und -Flags).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `layer` | `int` | Ebenenindex |
| `x` | `int` | Start X |
| `y` | `int` | Start Y |
| `w` | `int` | Breite |
| `h` | `int` | Höhe |
| `beforeIds` | `short[]` | IDs vorher |
| `beforeFlags` | `byte[]` | Flags vorher |
| `afterIds` | `short[]` | IDs nachher |
| `afterFlags` | `byte[]` | Flags nachher |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TileRegion(int layer, int x, int y, int w, int h, short[] beforeIds, byte[] beforeFlags, short[] afterIds, byte[] afterFlags)` | Prüft die Puffergrößen. | `layer`: Ebenenindex<br>`x`: Start X<br>`y`: Start Y<br>`w`: Breite<br>`h`: Höhe<br>`beforeIds`: IDs vorher<br>`beforeFlags`: Flags vorher<br>`afterIds`: IDs nachher<br>`afterFlags`: Flags nachher | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(WorldEditorScene scene)` | – | `scene` | – | – |
| `void revert(WorldEditorScene scene)` | – | `scene` | – | – |
| `long historyBytes()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int layer()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int w()` | – | – | – | – |
| `int h()` | – | – | – | – |
| `short[] beforeIds()` | – | – | – | – |
| `byte[] beforeFlags()` | – | – | – | – |
| `short[] afterIds()` | – | – | – | – |
| `byte[] afterFlags()` | – | – | – | – |

## `WorldEditorScene`

```text
final class WorldEditorScene
```

Bearbeitungsdokument des World-Editors (`#3827`): 2D-Tilemap (`TileLayerStack`), Terrain-Höhenkarte (`TerrainHeightmap`) und platzierte Entities. Änderungen sollen über `WorldEditDelta`s in einem `WorldEditCommandStack` laufen, damit sie rückgängig gemacht werden können.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorldEditorScene(TileLayerStack tiles, TerrainHeightmap heightmap)` | Erzeugt eine Szene. | `tiles`: Tilemap<br>`heightmap`: Höhenkarte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TileLayerStack tiles()` | Tilemap. | – | Ebenenstapel | – |
| `TerrainHeightmap heightmap()` | Höhenkarte. | – | Höhenkarte | – |
| `WorldEditorScene.EditorEntity entity(long id)` | Entity über ihre ID. | `id`: ID | Entity oder `null` | – |
| `Collection<WorldEditorScene.EditorEntity> entities()` | Alle Entities in ID-Reihenfolge. | – | unveränderliche Sicht | – |
| `long allocateEntityId()` | Reserviert die nächste freie Entity-ID. | – | neue ID | – |
| `void putEntity(WorldEditorScene.EditorEntity entity)` | Setzt oder ersetzt eine Entity direkt (ohne History). | `entity`: Entity | – | – |
| `WorldEditorScene.EditorEntity removeEntity(long id)` | Entfernt eine Entity direkt (ohne History). | `id`: ID | entfernte Entity oder `null` | – |
| `long contentHash()` | Inhalts-Hash über Tilemap, Höhenkarte und Entities (Bitmuster aller Werte). | – | Hash | – |

## `WorldEditorScene.EditorEntity`

```text
static final record WorldEditorScene.EditorEntity
```

Platzierte Entity (unveränderlich; Änderungen ersetzen den Eintrag).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `long` | stabile ID |
| `name` | `String` | Name/Prefab |
| `x` | `double` | Welt X |
| `y` | `double` | Welt Y |
| `z` | `double` | Welt Z |
| `yaw` | `float` | Drehung um Y in Grad |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EditorEntity(long id, String name, double x, double y, double z, float yaw)` | Prüft den Namen. | `id`: ID<br>`name`: Name<br>`x`: X<br>`y`: Y<br>`z`: Z<br>`yaw`: Drehung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double z()` | – | – | – | – |
| `float yaw()` | – | – | – | – |

## `WorldEditorViewport`

```text
final class WorldEditorViewport
```

Headless Logik des Studio-World-Editor-Viewports (`#3827`): Draufsicht-Kamera (Verschieben, Zoom um den Mauszeiger, Bildschirm↔Welt), Tile-Pinsel und Radierer für 2D-Tilemaps, Terrain-Sculpt-Pinsel für die Höhenkarte sowie Platzieren, Verschieben und Löschen von Entities. Jede Operation erzeugt nur Deltas des tatsächlich betroffenen Ausschnitts im `WorldEditCommandStack`; mehrere Tupfer zwischen `beginStroke(String)` und `endStroke()` bilden eine Transaktion. Ein Tile ist eine Welteinheit groß; Bildschirm-Y wächst nach unten und entspricht Welt-Z.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorldEditorViewport(WorldEditCommandStack history, int widthPx, int heightPx)` | Erzeugt einen Viewport. | `history`: Command-Stack (bestimmt die Szene)<br>`widthPx`: Breite in Pixeln<br>`heightPx`: Höhe in Pixeln | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setCamera(double worldCenterX, double worldCenterZ, double pixelsPerUnit)` | Setzt die Kamera. | `worldCenterX`: Welt-X in der Bildmitte<br>`worldCenterZ`: Welt-Z in der Bildmitte<br>`pixelsPerUnit`: Zoom (`> 0`) | – | – |
| `void pan(double dxPx, double dyPx)` | Verschiebt die Ansicht um Pixel (Ziehen mit der mittleren Maustaste). | `dxPx`: Pixel X<br>`dyPx`: Pixel Y | – | – |
| `void zoomAt(double sx, double sy, double factor)` | Zoomt so, dass der Weltpunkt unter dem Mauszeiger fest bleibt. | `sx`: Bildschirm X<br>`sy`: Bildschirm Y<br>`factor`: Zoomfaktor (`> 0`) | – | – |
| `double worldX(double sx)` | Welt-X unter einer Bildschirmposition. | `sx`: Bildschirm X | Welt X | – |
| `double worldZ(double sy)` | Welt-Z unter einer Bildschirmposition. | `sy`: Bildschirm Y | Welt Z | – |
| `double screenX(double wx)` | Bildschirm-X einer Weltposition. | `wx`: Welt X | Bildschirm X | – |
| `double screenY(double wz)` | Bildschirm-Y einer Weltposition. | `wz`: Welt Z | Bildschirm Y | – |
| `double pixelsPerUnit()` | Aktueller Zoom. | – | Pixel pro Welteinheit | – |
| `void beginStroke(String label)` | Beginnt einen Pinselstrich (alle folgenden Operationen bis `endStroke()` sind eine Transaktion). | `label`: Beschreibung | – | – |
| `boolean endStroke()` | Beendet den Pinselstrich. | – | `true`, wenn etwas geändert wurde | – |
| `void cancelStroke()` | Bricht den Pinselstrich ab und macht alle seine Änderungen rückgängig. | – | – | – |
| `int paintTiles(int layerIndex, double sx, double sy, int radiusTiles, int tileId, int tileFlags)` | Malt einen kreisförmigen Tile-Tupfer (ID `0` radiert). | `layerIndex`: Ebene<br>`sx`: Bildschirm X<br>`sy`: Bildschirm Y<br>`radiusTiles`: Radius in Tiles (`>= 0`)<br>`tileId`: Tile-ID<br>`tileFlags`: Transformationsflags | Anzahl geänderter Tiles | – |
| `int sculpt(double sx, double sy, double radiusUnits, float amount)` | Hebt oder senkt das Terrain kreisförmig mit linearem Abfall zum Rand. | `sx`: Bildschirm X<br>`sy`: Bildschirm Y<br>`radiusUnits`: Radius in Welteinheiten (`> 0`)<br>`amount`: Höhenänderung in der Mitte | Anzahl geänderter Samples | – |
| `long placeEntity(double sx, double sy, String name)` | Platziert eine Entity unter dem Mauszeiger (Höhe = Terrainhöhe). | `sx`: Bildschirm X<br>`sy`: Bildschirm Y<br>`name`: Name/Prefab | neue Entity-ID | – |
| `boolean moveEntity(long id, double sx, double sy)` | Verschiebt eine Entity unter den Mauszeiger (Höhe = Terrainhöhe). | `id`: Entity-ID<br>`sx`: Bildschirm X<br>`sy`: Bildschirm Y | `false`, wenn die Entity nicht existiert | – |
| `boolean rotateEntity(long id, float yawDegrees)` | Dreht eine Entity um die Y-Achse. | `id`: Entity-ID<br>`yawDegrees`: neue Drehung | `false`, wenn die Entity nicht existiert | – |
| `boolean deleteEntity(long id)` | Löscht eine Entity. | `id`: Entity-ID | `false`, wenn die Entity nicht existiert | – |

## `Xliff21Bridge`

```text
final class Xliff21Bridge
```

Bidirektionale XLIFF-2.1-Brücke für `.vjava`-Dialoge mit Inline-Tag-Schutz (`#2627`). Export: Jede Dialogzeile (`say`) und jede Menüoption wird eine `<unit>` mit Kontext-`<notes>` (Sprecher, Label, Quelldatei:Zeile), `<originalData>` und einem `<segment state="…">`. VN-Tags werden geschützt: gepaarte Tags (`{color=#f00}…{/color}`, `{b}…{/b}`, verschachtelt) werden zu `<pc dataRefStart dataRefEnd>`, eigenständige Tags (`{w}`, `{w=0.5}`, `{p}`, `{nw}`, `[var]`, ungepaarte Öffner/Schließer) zu `<ph dataRef>`; der Originaltext jedes Tags steht bitgenau in `<data>`. Escapes `[[` und &#123;&#123; bleiben Text. Import: Liest `<source>`/`<target>` inklusive `<ph>`, `<pc>`, `<sc>`/`<ec>` zurück und setzt die Originaldaten wieder ein; unbekannte `dataRef`s werden abgelehnt. `validateTags(Unit)` meldet verlorene, hinzugefügte oder veränderte Tags im Ziel.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NAMESPACE` | `String` | `"urn:oasis:names:tc:xliff:document:2.0"` | XLIFF-2.x-Kern-Namespace. |
| `VERSION` | `String` | `"2.1"` | XLIFF-Version. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Xliff21Bridge()` | Erzeugt die Brücke. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<Xliff21Bridge.Unit> collectUnits(VJavaAst.ProjectAst project)` | Sammelt alle Dialogzeilen und Menüoptionen eines Projekts in Quellreihenfolge (Datei, Zeile). | `project`: Projekt-AST | Einheiten mit Status `SegmentState#INITIAL` | – |
| `static List<String> extractTags(String text)` | Liefert alle geschützten Tags eines `.vjava`-Textes in Reihenfolge (bitgenauer Originaltext). | `text`: Text | Tags wie `{color=#ff0000}`, `{/color}`, `[var]`, `{w}` | – |
| `static List<String> validateTags(Xliff21Bridge.Unit unit)` | Prüft den Tag-Schutz einer Einheit: Das Ziel muss dieselbe Tag-Multimenge wie die Quelle enthalten. | `unit`: Einheit | Verstöße (leer, wenn das Ziel leer ist oder alle Tags erhalten sind) | – |
| `String export(List<Xliff21Bridge.Unit> units, String sourceLanguage, String targetLanguage)` | Serialisiert Einheiten als XLIFF-2.1-Dokument. | `units`: Einheiten<br>`sourceLanguage`: Quellsprache (Engine-Name oder BCP-47, z. B. `deutsch` → `de`)<br>`targetLanguage`: Zielsprache | XML-Dokument | – |
| `String export(List<Xliff21Bridge.Unit> units, String sourceLanguage, String targetLanguage, Map<String, String> images)` | Wie `export(List, String, String)`, mit Kontextbild je Label als `mda:metadata` (`#2732`). | `units`: Einheiten<br>`sourceLanguage`: Ausgangssprache<br>`targetLanguage`: Zielsprache<br>`images`: Label und Bild-URL | XLIFF-Dokument | – |
| `List<Xliff21Bridge.Unit> importXliff(String xml)` | Liest ein XLIFF-2.x-Dokument zurück in Einheiten (Tags werden aus `<originalData>` rekonstruiert). | `xml`: XLIFF-Dokument | Einheiten in Dokumentreihenfolge | `IOException`: bei XML-Fehlern oder unbekannten Inline-Code-Referenzen |
| `String toTranslateStringsBlock(List<Xliff21Bridge.Unit> units, String language)` | Erzeugt einen `translate <sprache> strings:`-Block aus übersetzten Einheiten (leere Ziele werden übersprungen; Duplikate derselben Quelle nur einmal). | `units`: Einheiten<br>`language`: Zielsprache (Engine-Name, z. B. `english`) | `.vjava`-Quelltext | – |

## `Xliff21Bridge.Note`

```text
static final record Xliff21Bridge.Note
```

Kontextnotiz einer Einheit.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `category` | `String` | Kategorie (`speaker`, `label`, `location`, `comment` …) |
| `text` | `String` | Inhalt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Note(String category, String text)` | – | `category`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String category()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `Xliff21Bridge.SegmentState`

```text
static final enum Xliff21Bridge.SegmentState
```

XLIFF-Segmentstatus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INITIAL` | Unübersetzt. |
| `TRANSLATED` | Übersetzt. |
| `REVIEWED` | Geprüft. |
| `FINAL` | Final. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Xliff21Bridge.SegmentState[] values()` | – | – | – | – |
| `static Xliff21Bridge.SegmentState valueOf(String name)` | – | `name` | – | – |
| `String xmlName()` | Liefert den XLIFF-Attributwert. | – | Attributwert | – |
| `static Xliff21Bridge.SegmentState fromXml(String value)` | Parst einen XLIFF-Attributwert (`null` → `INITIAL`). | `value`: Attributwert | Status | – |

## `Xliff21Bridge.Unit`

```text
static final record Xliff21Bridge.Unit
```

Übersetzungseinheit.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | stabile Einheits-ID |
| `file` | `String` | Quelldatei relativ zum Projekt (Gruppierung in `<file>`) |
| `notes` | `List<Xliff21Bridge.Note>` | Kontextnotizen |
| `source` | `String` | Quelltext im `.vjava`-Format (mit Tags) |
| `target` | `String` | Zieltext im `.vjava`-Format (leer, wenn unübersetzt) |
| `state` | `Xliff21Bridge.SegmentState` | Segmentstatus |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Unit(String id, String file, List<Xliff21Bridge.Note> notes, String source, String target, Xliff21Bridge.SegmentState state)` | Validiert und kopiert die Notizen. | `id`: ID<br>`file`: Datei<br>`notes`: Notizen<br>`source`: Quelltext<br>`target`: Zieltext<br>`state`: Status | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Xliff21Bridge.Unit withTarget(String newTarget, Xliff21Bridge.SegmentState newState)` | Liefert eine Kopie mit neuem Ziel und Status. | `newTarget`: Zieltext<br>`newState`: Status | neue Einheit | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String file()` | – | – | – | – |
| `List<Xliff21Bridge.Note> notes()` | – | – | – | – |
| `String source()` | – | – | – | – |
| `String target()` | – | – | – | – |
| `Xliff21Bridge.SegmentState state()` | – | – | – | – |

## `ZstdAssetDictionaries`

```text
final class ZstdAssetDictionaries
```

Trainierte Zstd-Wörterbücher je Asset-Klasse (`vjava.zdict`, `json.zdict`) für `.vpak` v3 (`#2828`). `pack(Map, Path)` trainiert vor dem Packen je Klasse ein Raw-Content-Wörterbuch in reinem Java (kein `zstd-jni`): für `.vjava` aus den häufigsten Zeilen, für JSON mit `ZstdDictionaryTrainer`. Das Wörterbuch wird Eintrag im Archiv; die Dateien der Klasse werden mit `ZstdBlockCodec` dagegen komprimiert und ihre Literale Huffman-kodiert (`ZstdHuffmanLiterals`), die Frames bleiben `zstd -d -D`-kompatibel. `VpakV3Archive#open(Path)` lädt die Wörterbücher selbst. JSON-Dialoge und UI-Layouts teilen sich `json.zdict`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DICTIONARY_SIZE` | `int` | `32768` | Größe je Wörterbuch in Byte. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<ZstdAssetDictionaries.AssetClass, byte[]> train(Map<String, byte[]> files)` | Trainiert je vorkommender Asset-Klasse ein Wörterbuch. | `files`: Archivpfad → Inhalt | Wörterbuch je Klasse | – |
| `static void pack(Map<String, byte[]> files, Path output)` | Trainiert die Wörterbücher und packt alle Dateien in ein `.vpak` v3. | `files`: Archivpfad → Inhalt<br>`output`: Zieldatei | – | `IOException`: bei Schreibfehlern |

## `ZstdAssetDictionaries.AssetClass`

```text
static final enum ZstdAssetDictionaries.AssetClass
```

Asset-Klasse mit eigenem Wörterbuch.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VJAVA` | vJava-Skripte. |
| `JSON` | Dialog-JSONs und UI-Layouts. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ZstdAssetDictionaries.AssetClass[] values()` | – | – | – | – |
| `static ZstdAssetDictionaries.AssetClass valueOf(String name)` | – | `name` | – | – |
| `String dictionaryName()` | Liefert den Eintragsnamen. | – | Name des Wörterbuch-Eintrags im Archiv | – |
| `int codecId()` | Liefert die Codec-Kennung. | – | Codec-Kennung im Inhaltsverzeichnis | – |

## `ZstdFrameCodec`

```text
final class ZstdFrameCodec implements VpakFrameCodec
```

Zstandard-Frame-Codec (RFC 8878) in reinem Java für `.vpak`-v3-Einträge (`#2824`). Abgegrenzte Teilmenge: Der Encoder schreibt spezifikationskonforme Zstd-Frames (Magic `0xFD2FB528`, Single-Segment, Frame-Content-Size, Content-Checksum = XXH64) aus `Raw`- und `RLE`-Blöcken; diese Frames dekodiert jedes Zstd-Werkzeug. Der Decoder liest Frames aus `Raw`-/`RLE`-Blöcken beliebiger Herkunft; entropiekodierte `Compressed`-Blöcke (FSE/Huffman) sind nicht implementiert und erfordern einen nativen Codec, der sich über `VpakFrameCodec` unter `ID` registriert. Für echte Kompression in reinem Java steht `DeflateFrameCodec` bereit.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ID` | `int` | `1` | Codec-Kennung im Inhaltsverzeichnis. |
| `FRAME_MAGIC` | `int` | `-47205080` | Zstd-Frame-Magic (Little Endian). |
| `MAX_BLOCK_SIZE` | `int` | `131072` | Maximale Blockgröße laut Spezifikation. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ZstdFrameCodec()` | Erzeugt den Codec (zustandslos, threadsicher). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int id()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `byte[] encodeFrame(byte[] src, int off, int len)` | – | `src`<br>`off`<br>`len` | – | – |
| `int decodeFrame(byte[] frame, int off, int len, byte[] dst, int dstOff, int expected)` | – | `frame`<br>`off`<br>`len`<br>`dst`<br>`dstOff`<br>`expected` | – | `IOException` |
| `static long xxh64(byte[] data, int off, int len, long seed)` | Berechnet XXH64 (wie von Zstd für Content-Checksum und Seek-Table verwendet). | `data`: Daten<br>`off`: Startindex<br>`len`: Länge<br>`seed`: Seed | 64-Bit-Hash | – |
