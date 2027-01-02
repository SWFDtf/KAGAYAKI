# `de.swfdtf.platform`: PointerFrameStream.Letterbox bis WorkerPlatformThreads

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `PointerFrameStream.Letterbox`

```text
static final record PointerFrameStream.Letterbox
```

Letterbox-Abbildung Fenster → Framebuffer → logische Auflösung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `logicalWidth` | `int` | logische Breite |
| `logicalHeight` | `int` | logische Höhe |
| `windowWidth` | `float` | Fensterbreite in Punkten |
| `windowHeight` | `float` | Fensterhöhe in Punkten |
| `contentScale` | `float` | HiDPI-Faktor (Pixel je Punkt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Letterbox(int logicalWidth, int logicalHeight, float windowWidth, float windowHeight, float contentScale)` | Validiert die Abbildung. | `logicalWidth`: logische Breite<br>`logicalHeight`: logische Höhe<br>`windowWidth`: Fensterbreite<br>`windowHeight`: Fensterhöhe<br>`contentScale`: HiDPI-Faktor | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double framebufferWidth()` | Framebuffer-Breite in Pixeln. | – | Pixel | – |
| `double framebufferHeight()` | Framebuffer-Höhe in Pixeln. | – | Pixel | – |
| `double[] viewport()` | Viewport `[x, y, w, h]` in Framebuffer-Pixeln (zentrierte Letterbox/Pillarbox). | – | Viewport | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int logicalWidth()` | – | – | – | – |
| `int logicalHeight()` | – | – | – | – |
| `float windowWidth()` | – | – | – | – |
| `float windowHeight()` | – | – | – | – |
| `float contentScale()` | – | – | – | – |

## `PointerFrameStream.Phase`

```text
static final enum PointerFrameStream.Phase
```

Phase eines Pointer- oder Gesten-Ereignisses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DOWN` | Kontakt beginnt bzw. Geste startet. |
| `MOVE` | Kontakt bewegt sich bzw. Geste aktualisiert. |
| `UP` | Kontakt endet bzw. Geste endet. |
| `CANCEL` | Kontakt wurde abgebrochen (z. B. verlorenes UP, Systemgeste). |
| `HOVER` | Bewegung ohne Kontakt (Maus, Stift in Reichweite). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PointerFrameStream.Phase[] values()` | – | – | – | – |
| `static PointerFrameStream.Phase valueOf(String name)` | – | `name` | – | – |

## `PointerFrameStream.PointerEvent`

```text
static final record PointerFrameStream.PointerEvent
```

Normalisiertes Pointer-Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pointerId` | `long` | sitzungsweit eindeutige ID |
| `kind` | `PointerFrameStream.PointerKind` | Geräteart |
| `phase` | `PointerFrameStream.Phase` | Phase |
| `nativeId` | `int` | ursprüngliche native ID |
| `logicalX` | `float` | logisches X (Spielauflösung) |
| `logicalY` | `float` | logisches Y |
| `insideViewport` | `boolean` | ob der Punkt innerhalb des Letterbox-Viewports liegt |
| `pressure` | `float` | Druck `0..1` |
| `tiltX` | `float` | Neigung X in Grad |
| `tiltY` | `float` | Neigung Y in Grad |
| `buttons` | `int` | Tastenmaske |
| `timestampNanos` | `long` | Zeitstempel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PointerEvent(long pointerId, PointerFrameStream.PointerKind kind, PointerFrameStream.Phase phase, int nativeId, float logicalX, float logicalY, boolean insideViewport, float pressure, float tiltX, float tiltY, int buttons, long timestampNanos)` | – | `pointerId`<br>`kind`<br>`phase`<br>`nativeId`<br>`logicalX`<br>`logicalY`<br>`insideViewport`<br>`pressure`<br>`tiltX`<br>`tiltY`<br>`buttons`<br>`timestampNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long pointerId()` | – | – | – | – |
| `PointerFrameStream.PointerKind kind()` | – | – | – | – |
| `PointerFrameStream.Phase phase()` | – | – | – | – |
| `int nativeId()` | – | – | – | – |
| `float logicalX()` | – | – | – | – |
| `float logicalY()` | – | – | – | – |
| `boolean insideViewport()` | – | – | – | – |
| `float pressure()` | – | – | – | – |
| `float tiltX()` | – | – | – | – |
| `float tiltY()` | – | – | – | – |
| `int buttons()` | – | – | – | – |
| `long timestampNanos()` | – | – | – | – |

## `PointerFrameStream.PointerFrame`

```text
static final record PointerFrameStream.PointerFrame
```

Ereignisse eines Frames.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `frameIndex` | `long` | fortlaufende Frame-Nummer |
| `events` | `List<PointerFrameStream.PointerEvent>` | Pointer-Ereignisse in Eingangsreihenfolge |
| `gestures` | `List<PointerFrameStream.GestureEvent>` | Gesten in Eingangsreihenfolge |
| `active` | `List<PointerFrameStream.PointerEvent>` | am Frame-Ende aktive Kontakte (letzter Zustand je pointerId) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PointerFrame(long frameIndex, List<PointerFrameStream.PointerEvent> events, List<PointerFrameStream.GestureEvent> gestures, List<PointerFrameStream.PointerEvent> active)` | Kopiert die Listen unveränderlich. | `frameIndex`: Frame-Nummer<br>`events`: Ereignisse<br>`gestures`: Gesten<br>`active`: aktive Kontakte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long frameIndex()` | – | – | – | – |
| `List<PointerFrameStream.PointerEvent> events()` | – | – | – | – |
| `List<PointerFrameStream.GestureEvent> gestures()` | – | – | – | – |
| `List<PointerFrameStream.PointerEvent> active()` | – | – | – | – |

## `PointerFrameStream.PointerKind`

```text
static final enum PointerFrameStream.PointerKind
```

Geräteart eines Pointers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MOUSE` | Maus (eine persistente pointerId je Sitzung). |
| `TOUCH` | Finger auf einem Touchscreen. |
| `PEN` | Stift mit Druck, Tilt und Hover. |
| `TRACKPAD` | Trackpad (nur Gesten). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PointerFrameStream.PointerKind[] values()` | – | – | – | – |
| `static PointerFrameStream.PointerKind valueOf(String name)` | – | `name` | – | – |

## `PointerFrameStream.RawPointer`

```text
static final record PointerFrameStream.RawPointer
```

Rohes Plattform-Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `PointerFrameStream.PointerKind` | Geräteart |
| `nativeId` | `int` | native Kontakt-ID der Plattform (darf recycelt werden) |
| `phase` | `PointerFrameStream.Phase` | Phase (`HOVER` nur Maus/Stift) |
| `x` | `float` | X in `Units` |
| `y` | `float` | Y in `Units` |
| `pressure` | `float` | Druck `0..1` |
| `tiltX` | `float` | Neigung X in Grad |
| `tiltY` | `float` | Neigung Y in Grad |
| `buttons` | `int` | Tastenmaske (Maus/Stift) |
| `timestampNanos` | `long` | Zeitstempel |
| `majorAxis` | `float` | größte Ausdehnung der Kontaktfläche in `Units`, 0 = unbekannt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RawPointer(PointerFrameStream.PointerKind kind, int nativeId, PointerFrameStream.Phase phase, float x, float y, float pressure, float tiltX, float tiltY, int buttons, long timestampNanos)` | Ereignis ohne Kontaktfläche. | `kind`: Geräteart<br>`nativeId`: native ID<br>`phase`: Phase<br>`x`: X<br>`y`: Y<br>`pressure`: Druck<br>`tiltX`: Neigung X<br>`tiltY`: Neigung Y<br>`buttons`: Tastenmaske<br>`timestampNanos`: Zeitstempel | – |
| `RawPointer(PointerFrameStream.PointerKind kind, int nativeId, PointerFrameStream.Phase phase, float x, float y, float pressure, float tiltX, float tiltY, int buttons, long timestampNanos, float majorAxis)` | – | `kind`<br>`nativeId`<br>`phase`<br>`x`<br>`y`<br>`pressure`<br>`tiltX`<br>`tiltY`<br>`buttons`<br>`timestampNanos`<br>`majorAxis` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PointerFrameStream.RawPointer touch(int nativeId, PointerFrameStream.Phase phase, float x, float y, long timestampNanos)` | Kurzform für Finger-Ereignisse (Druck 1, kein Tilt). | `nativeId`: native ID<br>`phase`: Phase<br>`x`: X<br>`y`: Y<br>`timestampNanos`: Zeitstempel | Rohereignis | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PointerFrameStream.PointerKind kind()` | – | – | – | – |
| `int nativeId()` | – | – | – | – |
| `PointerFrameStream.Phase phase()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `float pressure()` | – | – | – | – |
| `float tiltX()` | – | – | – | – |
| `float tiltY()` | – | – | – | – |
| `int buttons()` | – | – | – | – |
| `long timestampNanos()` | – | – | – | – |
| `float majorAxis()` | – | – | – | – |

## `PointerFrameStream.Units`

```text
static final enum PointerFrameStream.Units
```

Einheit der Rohkoordinaten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `POINTS` | Fenster-Punkte (GLFW-Cursor, macOS/Windows-Points); werden mit dem Content-Scale multipliziert. |
| `PIXELS` | Physische Pixel (Android/iOS-Touch in Pixeln, Web mit devicePixelRatio). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PointerFrameStream.Units[] values()` | – | – | – | – |
| `static PointerFrameStream.Units valueOf(String name)` | – | `name` | – | – |

## `PortalFileDialog`

```text
final class PortalFileDialog implements FileDialog
```

Dateidialoge über das XDG-Desktop-Portal (`org.freedesktop.portal.FileChooser`) per D-Bus (`#5453`). Unter Flatpak und Snap darf die Anwendung das Dateisystem nicht direkt durchsuchen. Der Portal-Dienst zeigt den Dialog außerhalb der Sandbox und stellt die gewählte Datei über das Dokumentenportal bereit (`file:///run/user/…/doc/…`); die Anwendung erhält nur, was der Nutzer auswählt. Der D-Bus-Zugriff ist reines Java (`DBusClient`), sodass keine native Bibliothek nötig ist.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortalFileDialog()` | Erzeugt einen Dialog für den Sitzungsbus des Prozesses (`DBUS_SESSION_BUS_ADDRESS`). | – | – |
| `PortalFileDialog(Supplier<String> busAddress, long responseTimeoutMs)` | Erzeugt einen Dialog mit eigener Busadresse. | `busAddress`: liefert die Busadresse, z. B. `unix:path=/run/user/1000/bus`<br>`responseTimeoutMs`: Zeitgrenze für die Antwort des Nutzers in Millisekunden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String sessionBusAddress()` | Liefert die Adresse des Sitzungsbusses. | – | Wert von `DBUS_SESSION_BUS_ADDRESS` oder der Standardpfad unter `XDG_RUNTIME_DIR` | – |
| `Optional<Path> openFile(String title, Path startDir, FileDialogFilter filter)` | – | `title`<br>`startDir`<br>`filter` | – | `IOException` |
| `Optional<Path> saveFile(String title, Path startDir, FileDialogFilter filter)` | – | `title`<br>`startDir`<br>`filter` | – | `IOException` |
| `Optional<Path> chooseDirectory(String title, Path startDir)` | – | `title`<br>`startDir` | – | `IOException` |

## `PrecacheManifest`

```text
final class PrecacheManifest
```

Erzeugt das Precache-Manifest und den Service-Worker für Web-Builds, sodass geladene Kapitel ohne Netzwerk spielbar bleiben (`#5466`). Alle Dateien unter dem Build-Verzeichnis werden mit URL (relativ, `/`-getrennt), SHA-256-Revision (Hex), Größe und Gruppe erfasst. Gruppe ist der Kapitelname bei Pfaden `chapters/<name>/…`, sonst `{@value #CORE_GROUP}`. Die Ausgabe ist deterministisch (nach URL sortiert); die Manifest-Version ist der SHA-256 über alle URL/Revision-Paare und wandelt den Cache-Namen, sodass veraltete Caches beim Aktivieren gelöscht werden. Der Service-Worker liefert cache-first aus dem Cache und fällt für Navigationen auf `index.html` zurück.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CORE_GROUP` | `String` | `"core"` | Gruppe für Dateien außerhalb von `chapters/`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PrecacheManifest scan(Path root)` | Scannt ein Web-Build-Verzeichnis. | `root`: Build-Verzeichnis | Manifest | `IOException`: bei Lesefehlern |
| `List<PrecacheManifest.Entry> entries()` | Alle Einträge, nach URL sortiert. | – | unveränderliche Liste | – |
| `String version()` | Manifest-Version (16 Hex-Zeichen). | – | Version | – |
| `List<PrecacheManifest.Entry> group(String group)` | Einträge einer Gruppe. | `group`: `core` oder Kapitelname | Einträge | – |
| `String toJson()` | Manifest als JSON. | – | JSON-Text | – |
| `String serviceWorkerScript()` | Erzeugt den Service-Worker-Quelltext, der alle Einträge vorab cached. Installation holt jede Datei frisch vom Server (`cache: 'reload'`), damit kein veralteter HTTP-Cache in den neuen Cache gelangt. Navigationen erhalten die gecachte `index.html`; Anfragen mit `Range`-Header gehen unverändert ans Netz. Ein neuer Stand wird erst aktiv, wenn alle Fenster des alten Stands geschlossen sind (kein `skipWaiting`, damit laufende Partien nicht umschalten). | – | JavaScript | – |
| `void writeTo(Path root)` | Schreibt `precache-manifest.json` und `sw.js` in das Build-Verzeichnis. | `root`: Build-Verzeichnis | – | `IOException`: bei Schreibfehlern |

## `PrecacheManifest.Entry`

```text
static final record PrecacheManifest.Entry
```

Ein Eintrag des Manifests.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `url` | `String` | relative URL |
| `revision` | `String` | SHA-256 des Inhalts (Hex) |
| `size` | `long` | Größe in Bytes |
| `group` | `String` | `core` oder Kapitelname |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String url, String revision, long size, String group)` | – | `url`<br>`revision`<br>`size`<br>`group` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String url()` | – | – | – | – |
| `String revision()` | – | – | – | – |
| `long size()` | – | – | – | – |
| `String group()` | – | – | – | – |

## `QuirkRegistry`

```text
final class QuirkRegistry
```

Register bekannter Geräteeigenheiten: aktiviert gezielte Umgehungen anhand der Modellkennung (`#5594`). Ein Eintrag passt, wenn die Modellkennung die hinterlegte Teilzeichenkette enthält (Groß-/Kleinschreibung egal). Jede aktive Umgehung wird mit Grund in die Log-Kategorie `LOG_CATEGORY` geschrieben. Das Register ist leer, bis ein Gerätefehler belegt ist.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LOG_CATEGORY` | `String` | `"Quirks"` | Log-Kategorie für aktivierte Umgehungen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuirkRegistry(List<QuirkRegistry.Quirk> quirks)` | Erstellt das Register. | `quirks`: bekannte Gerätefehler in Prüfreihenfolge | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Set<String> activeWorkarounds(String modelId, EngineLogger logger)` | Ermittelt die für ein Modell aktiven Umgehungen und protokolliert sie. | `modelId`: Modellkennung des Geräts, z. B. aus `hw.model`<br>`logger`: Logger für die Einträge | sortierte, unveränderliche Menge der aktiven Umgehungskennungen | – |

## `QuirkRegistry.Quirk`

```text
static final record QuirkRegistry.Quirk
```

Eintrag eines bekannten Gerätefehlers.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `modelContains` | `String` | Teilzeichenkette der Modellkennung |
| `workaround` | `String` | Kennung der Umgehung, z. B. `skip-async-upload` |
| `reason` | `String` | Grund für den Logeintrag |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Quirk(String modelContains, String workaround, String reason)` | Prüft, dass alle Felder gesetzt und die Muster nicht leer sind. | `modelContains`<br>`workaround`<br>`reason` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String modelContains()` | – | – | – | – |
| `String workaround()` | – | – | – | – |
| `String reason()` | – | – | – | – |

## `QuitCoordinator`

```text
final class QuitCoordinator
```

Geordnetes Beenden mit Speicherabfrage (`#5455`): Cmd+Q, das Schließen des Fensters und der Menüeintrag „Beenden“ münden alle in `requestQuit()`. Liegen ungespeicherte Änderungen vor, beendet die Anwendung nicht sofort, sondern zeigt zuerst den Speichern-Dialog.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuitCoordinator(QuitCoordinator.UnsavedChanges documents, QuitCoordinator.Prompt prompt, Runnable terminate)` | Erzeugt den Koordinator. | `documents`: Zustand der Dokumente<br>`prompt`: Speichern-Dialog<br>`terminate`: beendet die Anwendung endgültig | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean requestQuit()` | Verarbeitet eine Beenden-Anfrage. Ohne ungespeicherte Änderungen wird sofort beendet; sonst erscheint der Speichern-Dialog. Weitere Anfragen, solange der Dialog offen ist, werden ignoriert. | – | `true`, wenn die Anwendung ohne Rückfrage beendet wird | – |
| `boolean isPromptOpen()` | Prüft, ob der Speichern-Dialog gerade offen ist. | – | `true` bei offenem Dialog | – |

## `QuitCoordinator.Answer`

```text
static final enum QuitCoordinator.Answer
```

Antwort des Nutzers im Speichern-Dialog.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SAVE` | Speichern und danach beenden. |
| `DISCARD` | Änderungen verwerfen und beenden. |
| `CANCEL` | Beenden abbrechen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static QuitCoordinator.Answer[] values()` | – | – | – | – |
| `static QuitCoordinator.Answer valueOf(String name)` | – | `name` | – | – |

## `QuitCoordinator.Prompt`

```text
static interface QuitCoordinator.Prompt
```

Zeigt den Speichern-Dialog an.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void ask(Consumer<QuitCoordinator.Answer> answer)` | Zeigt den Dialog und meldet die Antwort des Nutzers, ohne den aufrufenden Thread zu blockieren. | `answer`: Rückruf, der genau einmal mit der Antwort aufgerufen wird | – | – |

## `QuitCoordinator.UnsavedChanges`

```text
static interface QuitCoordinator.UnsavedChanges
```

Zustand der offenen Dokumente.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean hasUnsavedChanges()` | Prüft auf ungespeicherte Änderungen. | – | `true`, wenn mindestens ein Dokument geändert ist | – |
| `boolean saveAll()` | Speichert alle geänderten Dokumente. | – | `true`, wenn alles gespeichert werden konnte | – |

## `QuotaExceededException`

```text
final class QuotaExceededException extends IOException
```

Der Browser-Speicher ist erschöpft (`QuotaExceededError`, `#5438`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuotaExceededException(String message)` | Erzeugt die Ausnahme. | `message`: Beschreibung | – |

## `RangeFetcher`

```text
interface RangeFetcher
```

Transport für Teilabrufe (`Range`-Requests) einer Ressource (`#5439`). Im Browser über die Fetch-API, auf dem Desktop über `HttpRangeFetcher`, in Tests über Mocks.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RangeFetcher.Part fetch(URI uri, long offset, long length)` | Lädt `length` Bytes ab `offset`. | `uri`: Ressource<br>`offset`: erstes Byte<br>`length`: Anzahl Bytes (wird am Ende der Ressource gekürzt) | gelieferte Bytes und Gesamtlänge | `IOException`: bei Transportfehlern oder wenn der Server keine Range-Requests unterstützt |

## `RangeFetcher.Part`

```text
static final record RangeFetcher.Part
```

Antwort eines Teilabrufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `data` | `byte[]` | gelieferte Bytes |
| `totalLength` | `long` | Gesamtlänge der Ressource laut `Content-Range` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Part(byte[] data, long totalLength)` | – | `data`<br>`totalLength` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `byte[] data()` | – | – | – | – |
| `long totalLength()` | – | – | – | – |

## `RangeVpakSource`

```text
final class RangeVpakSource implements VfsSource
```

Schreibgeschützte `VfsSource` über ein entferntes `.vpak`-Archiv (`#5439`). Beim Öffnen werden nur der 20-Byte-Header und das Inhaltsverzeichnis (Ende der Datei) per `Range`-Request geladen; Einträge werden erst beim `read(String)` gezielt nachgeladen, entpackt und per CRC32 geprüft. Das Archiv wird nie vollständig übertragen. Verschlüsselte Archive (Format 2) werden nicht unterstützt. `bytesTransferred()` und `requestCount()` zählen die übertragenen Nutzbytes. Thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RangeVpakSource(URI uri, RangeFetcher fetcher)` | Öffnet das entfernte Archiv (lädt Header und Inhaltsverzeichnis). | `uri`: URI der `.vpak`-Datei<br>`fetcher`: Transport | `IOException`: bei Netzwerkfehlern oder ungültigem Archiv |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long bytesTransferred()` | Bisher übertragene Nutzbytes (Header, Verzeichnis und gelesene Einträge). | – | Bytes | – |
| `long requestCount()` | Anzahl bisher gestellter Range-Requests. | – | Requests | – |
| `String describe()` | – | – | – | – |
| `boolean exists(String path)` | – | `path` | – | – |
| `byte[] read(String path)` | – | `path` | – | `IOException` |
| `List<String> list(String directory)` | – | `directory` | – | – |

## `ReadOnlyMediaRedirect`

```text
final class ReadOnlyMediaRedirect
```

Wählt das Verzeichnis für Spielstände und Caches, wenn das Spiel von schreibgeschützten Medien läuft (`#5597`). Ist das App-Verzeichnis beschreibbar, bleibt es unverändert. Andernfalls (z. B. ein schreibgeschütztes Disk-Image oder eine CD) wird das Benutzerverzeichnis verwendet, das `UserDirs` liefert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path resolve(Path appFilesDir, Path userFilesDir)` | Ermittelt das beschreibbare Dateiverzeichnis. | `appFilesDir`: Dateiverzeichnis neben dem Spiel; bevorzugt, wenn beschreibbar<br>`userFilesDir`: Ausweichverzeichnis im Benutzerprofil | `appFilesDir`, wenn dort geschrieben werden kann, sonst `userFilesDir` (angelegt) | `IOException`: wenn das Ausweichverzeichnis nicht angelegt werden kann |

## `RemotePlayDetector`

```text
final class RemotePlayDetector
```

Erkennt Streaming-Sitzungen (Steam Remote Play, Sunshine, Windows-Remotedesktop) und vergrößert die Schrift (`#5553`). Ausgewertet werden nur Umgebungsvariablen des Spielprozesses: `SteamStreaming=1`, `SUNSHINE_CLIENT_WIDTH` und `SESSIONNAME=RDP-…`. Ein Stream, der erst nach dem Spielstart beginnt, wird dadurch nicht erkannt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isRemoteSession(Map<String, String> env)` | Prüft, ob der Prozess in einer Streaming-Sitzung läuft. | `env`: Umgebungsvariablen | `true` bei Streaming-Sitzung | – |
| `static boolean apply(EngineAPI api, Map<String, String> env)` | Registriert in einer Streaming-Sitzung den Schriftfaktor des Profils `remote` an der Engine. | `api`: Engine-API, vor dem Start<br>`env`: Umgebungsvariablen | `true`, wenn das Profil aktiviert wurde | – |

## `RenderBackendSelector`

```text
final class RenderBackendSelector
```

Wählt beim Start das Render-Backend per `--renderer=gl|vk` (`#4626`). `gl` (Standard) liefert das OpenGL-3.3-Gerät. Bei `vk` wird zuerst die `VulkanProbe` befragt (Loader-Bibliothek `libvulkan`/`vulkan-1.dll`/MoltenVK vorhanden, Vulkan-1.3-fähiges Gerät); fehlt etwas oder scheitert die Geräteerzeugung, fällt der Selektor mit einer Log-Warnung auf OpenGL 3.3 zurück. Die Geräte entstehen über Fabriken, damit `platform` nicht von den Vulkan-Typen in `graphics` abhängt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FLAG` | `String` | `"--renderer="` | Präfix des Startflags. |
| `LOG_CATEGORY` | `String` | `"Renderer"` | Log-Kategorie. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RenderBackendSelector(RenderBackendSelector.VulkanProbe probe, Supplier<RenderDevice> glFactory, Supplier<RenderDevice> vkFactory, EngineLogger logger)` | Erzeugt den Selektor. | `probe`: Vulkan-Prüfung<br>`glFactory`: Fabrik des OpenGL-3.3-Geräts<br>`vkFactory`: Fabrik des Vulkan-Geräts (darf werfen)<br>`logger`: Logger für Fallback-Warnungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RenderBackendSelector.Backend requestedBackend(String[] args)` | Liest das angeforderte Backend aus den Startargumenten (letztes `--renderer=` gewinnt). | `args`: Startargumente | Backend (`Backend#GL` ohne Flag) | `IllegalArgumentException`: bei unbekanntem Wert |
| `RenderBackendSelector.Selection select(String[] args)` | Wählt das Backend gemäß Startargumenten. | `args`: Startargumente | Auswahl | – |
| `RenderBackendSelector.Selection select(RenderBackendSelector.Backend requested)` | Wählt das Backend. | `requested`: angefordertes Backend | Auswahl | – |
| `static List<String> loaderLibraryNames(String osName)` | Dateinamen der Vulkan-Loader-Bibliothek je Betriebssystem (auf macOS zusätzlich MoltenVK). | `osName`: Wert von `os.name` | Kandidaten | – |
| `static List<Path> defaultSearchDirectories()` | Standard-Suchpfade: `java.library.path` plus übliche Systemverzeichnisse. | – | Verzeichnisse | – |
| `static RenderBackendSelector.VulkanProbe librarySearch(String osName, List<Path> searchDirectories, BooleanSupplier vulkan13DeviceCheck)` | Prüfung per Dateisuche nach der Loader-Bibliothek und anschließender Geräteprüfung (ohne native Aufrufe). | `osName`: Betriebssystem (`os.name`)<br>`searchDirectories`: Suchverzeichnisse<br>`vulkan13DeviceCheck`: prüft nach gefundenem Loader, ob ein Vulkan-1.3-Gerät existiert | Prüfung | – |

## `RenderBackendSelector.Backend`

```text
static final enum RenderBackendSelector.Backend
```

Render-Backend.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GL` | OpenGL 3.3 Core. |
| `VK` | Vulkan 1.3. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RenderBackendSelector.Backend[] values()` | – | – | – | – |
| `static RenderBackendSelector.Backend valueOf(String name)` | – | `name` | – | – |
| `static RenderBackendSelector.Backend parse(String value)` | Parst den Flag-Wert (`gl`, `opengl`, `vk`, `vulkan`). | `value`: Wert | Backend | `IllegalArgumentException`: bei unbekanntem Wert |

## `RenderBackendSelector.Selection`

```text
static final record RenderBackendSelector.Selection
```

Ergebnis der Auswahl.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `requested` | `RenderBackendSelector.Backend` | angefordertes Backend |
| `selected` | `RenderBackendSelector.Backend` | tatsächlich gewähltes Backend |
| `device` | `RenderDevice` | erzeugtes Render-Gerät |
| `warnings` | `List<String>` | ausgegebene Warnungen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Selection(RenderBackendSelector.Backend requested, RenderBackendSelector.Backend selected, RenderDevice device, List<String> warnings)` | Kopiert die Warnungen. | `requested`: angefordertes Backend<br>`selected`: gewähltes Backend<br>`device`: Gerät<br>`warnings`: Warnungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean fellBack()` | Gibt an, ob auf OpenGL zurückgefallen wurde. | – | `true` bei Fallback | – |
| `PlatformCapabilities applyTo(PlatformCapabilities capabilities)` | Gleicht eine Fähigkeitsmatrix an das gewählte Gerät an (Texturgröße, Float-Render-Targets). | `capabilities`: Plattform-Fähigkeiten | angepasste Matrix | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `RenderBackendSelector.Backend requested()` | – | – | – | – |
| `RenderBackendSelector.Backend selected()` | – | – | – | – |
| `RenderDevice device()` | – | – | – | – |
| `List<String> warnings()` | – | – | – | – |

## `RenderBackendSelector.VulkanAvailability`

```text
static final record RenderBackendSelector.VulkanAvailability
```

Ergebnis einer Vulkan-Verfügbarkeitsprüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `available` | `boolean` | verfügbar |
| `reason` | `String` | Grund bei Nichtverfügbarkeit (sonst leer) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VulkanAvailability(boolean available, String reason)` | – | `available`<br>`reason` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RenderBackendSelector.VulkanAvailability yes()` | Vulkan ist verfügbar. | – | Ergebnis | – |
| `static RenderBackendSelector.VulkanAvailability no(String reason)` | Vulkan ist nicht verfügbar. | `reason`: Grund | Ergebnis | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean available()` | – | – | – | – |
| `String reason()` | – | – | – | – |

## `RenderBackendSelector.VulkanProbe`

```text
static interface RenderBackendSelector.VulkanProbe
```

Prüft, ob der Vulkan-Pfad gestartet werden kann.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `RenderBackendSelector.VulkanAvailability probe()` | Führt die Prüfung durch. | – | Ergebnis | – |

## `ResumableRangeDownloader`

```text
final class ResumableRangeDownloader
```

Lädt eine große Datei per `HEAD` plus `Range: bytes=...`-Requests in 256-KB-Chunks und setzt nach einem Verbindungsabbruch automatisch am letzten verifizierten Chunk fort (`#2844`). Fortschritt liegt in zwei Dateien neben dem Ziel: `<ziel>.part` (Teildaten) und `<ziel>.part.chunks` (eine SHA-256-Zeile je vollständig geschriebenem Chunk). Beim Start werden alle vorhandenen Chunks gegen ihren gespeicherten Hash geprüft; der erste fehlerhafte oder unvollständige Chunk und alles danach wird verworfen. Ein Chunk gilt erst als verifiziert, wenn seine Bytes vollständig empfangen, geschrieben und gehasht wurden. Ein Teilchunk wird nie als Fortschritt gespeichert. Die fertige Datei wird atomar an das Ziel verschoben. Nicht thread-sicher; eine Instanz lädt eine Datei.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CHUNK_SIZE` | `int` | `262144` | Chunkgröße in Bytes (256 KiB). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ResumableRangeDownloader(URI uri, Path target, Duration timeout)` | Erzeugt einen Downloader. | `uri`: HTTP(S)-URI der Ressource<br>`target`: Zieldatei nach erfolgreichem Download<br>`timeout`: Verbindungs- und Antwort-Timeout je Request | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long head()` | Liefert die Gesamtlänge per `HEAD`; verlangt `Accept-Ranges: bytes`. | – | Länge in Bytes | `IOException`: wenn der Server keine Ranges unterstützt oder keine Länge meldet |
| `ResumableRangeDownloader.Result download()` | Lädt die Datei bis zum Ende, ab dem letzten verifizierten Chunk, falls ein Teilstand existiert. | – | Ergebnis mit Hash der fertigen Datei | `IOException`: bei Netzwerkfehlern (Fortschritt bleibt erhalten) oder ungültigem Server |

## `ResumableRangeDownloader.Result`

```text
static final record ResumableRangeDownloader.Result
```

Ergebnis eines Download-Laufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `totalBytes` | `long` | Gesamtlänge laut `HEAD` |
| `resumedFromChunk` | `int` | Index des ersten Chunks, der in diesem Lauf neu geladen wurde |
| `requests` | `int` | Anzahl der `Range`-Requests in diesem Lauf |
| `sha256` | `String` | SHA-256 der fertigen Datei |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(long totalBytes, int resumedFromChunk, int requests, String sha256)` | – | `totalBytes`<br>`resumedFromChunk`<br>`requests`<br>`sha256` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long totalBytes()` | – | – | – | – |
| `int resumedFromChunk()` | – | – | – | – |
| `int requests()` | – | – | – | – |
| `String sha256()` | – | – | – | – |

## `ResumeAppIntent`

```text
final class ResumeAppIntent
```

Aktion „Kapitel fortsetzen“ für Kurzbefehle und Siri (`#5577`). Ermittelt den letzten Spielstand und übergibt dessen Deep-Link an eine Startfunktion. Die App-Intent-Registrierung unter iOS (Swift, Xcode) ist nicht Teil dieser Klasse.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TITLE` | `String` | `"Kapitel fortsetzen"` | Anzeigename der Aktion. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ResumeAppIntent(ResumeAppIntent.Launcher launcher)` | Erzeugt die Aktion. | `launcher`: Startfunktion | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean perform(Collection<ResumePoint> saves)` | Führt die Aktion aus. | `saves`: Spielstände | `true`, wenn ein Spielstand geöffnet wurde; `false` ohne Spielstand | – |

## `ResumeAppIntent.Launcher`

```text
static interface ResumeAppIntent.Launcher
```

Startfunktion, die einen Deep-Link öffnet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void open(URI link)` | Öffnet den Deep-Link. | `link`: Deep-Link zum Lesestand | – | – |

## `ResumeDeepLink`

```text
final class ResumeDeepLink
```

Deep-Link `kagayaki://resume/<kapitel>?line=<zeilenindex>` zum Fortsetzen eines Lesestands. Wird von Sprungliste, Startbildschirm-Widget und Kurzbefehl-Aktion gemeinsam genutzt (`#5574`, `#5576`, `#5577`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SCHEME` | `String` | `"kagayaki"` | URI-Schema der Engine. |
| `RESUME_HOST` | `String` | `"resume"` | Host-Teil für das Fortsetzen eines Lesestands. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static URI encode(ResumePoint point)` | Baut den Link für einen Lesestand. | `point`: Lesestand | Deep-Link | – |
| `static Optional<ResumeDeepLink.Target> decode(URI uri)` | Liest ein Ziel aus einem Deep-Link. | `uri`: zu prüfender Link | Ziel oder leer, wenn Schema, Host, Pfad oder Zeilenindex nicht passen | – |

## `ResumeDeepLink.Target`

```text
static final record ResumeDeepLink.Target
```

Ziel eines Deep-Links.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `chapterId` | `String` | Kapitel-ID |
| `lineIndex` | `int` | Zeilenindex |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Target(String chapterId, int lineIndex)` | – | `chapterId`<br>`lineIndex` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String chapterId()` | – | – | – | – |
| `int lineIndex()` | – | – | – | – |

## `ResumePoint`

```text
final record ResumePoint
```

Lesestand eines Spielstands: Kapitel-ID, Zeilenindex, Anzeigetitel und Speicherzeitpunkt. Gemeinsame Eingabe für Sprungliste, Handoff, Startbildschirm-Widget und Kurzbefehl-Aktion (`#5574`–`#5577`). Die Klasse hängt nicht von `de.swfdtf.state` ab; der Aufrufer übersetzt seine Spielstände in diesen Datentyp.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `chapterId` | `String` | Kapitel-ID, nur `A-Z a-z 0-9 _ . -`, 1 bis 64 Zeichen |
| `lineIndex` | `int` | Zeilenindex im Kapitel, nicht negativ |
| `title` | `String` | Anzeigetitel des Spielstands |
| `savedAt` | `Instant` | Speicherzeitpunkt |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NEWEST_FIRST` | `Comparator<ResumePoint>` | – | Sortiert vom neuesten zum ältesten Spielstand. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ResumePoint(String chapterId, int lineIndex, String title, Instant savedAt)` | Prüft die Werte. | `chapterId`<br>`lineIndex`<br>`title`<br>`savedAt` | `IllegalArgumentException`: bei ungültiger Kapitel-ID oder negativem Zeilenindex<br>`NullPointerException`: bei fehlendem Titel oder Zeitpunkt |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<ResumePoint> latest(Collection<ResumePoint> points)` | Liefert den neuesten Lesestand. | `points`: Spielstände, auch leer | neuester Lesestand oder leer | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String chapterId()` | – | – | – | – |
| `int lineIndex()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `Instant savedAt()` | – | – | – | – |

## `ResumeWidgetModel`

```text
final record ResumeWidgetModel
```

Inhalt des Android-Startbildschirm-Widgets `ResumeWidget` (`#5576`). Zeigt Kapitel und Titel des letzten Spielstands und liefert den Tipp-Link. Das Vorschaubild und das Widget selbst (Android-Widget-Provider) fehlen, weil dafür das Android-SDK nötig ist.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `title` | `String` | Anzeigetext, z. B. Kapitel-ID und Titel oder ein Hinweis ohne Spielstand |
| `tapTarget` | `Optional<URI>` | Deep-Link beim Antippen, leer ohne Spielstand |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EMPTY_TITLE` | `String` | `"Kein Spielstand"` | Anzeigetext ohne vorhandenen Spielstand. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ResumeWidgetModel(String title, Optional<URI> tapTarget)` | Prüft die Werte. | `title`<br>`tapTarget` | `NullPointerException`: bei fehlendem Text oder fehlender Option |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ResumeWidgetModel of(Optional<ResumePoint> last)` | Erzeugt das Modell aus dem letzten Spielstand. | `last`: letzter Spielstand, leer wenn keiner existiert | Widget-Modell | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String title()` | – | – | – | – |
| `Optional<URI> tapTarget()` | – | – | – | – |

## `RiscvLaunchProfile`

```text
final class RiscvLaunchProfile
```

Startkonfiguration für das experimentelle Linux-RISC-V-Ziel (`#5534`). Auf `linux-riscv64` erzwingt die Klasse Mesa-Software-Rendering (Umgebungsvariable `LIBGL_ALWAYS_SOFTWARE=1`), weil für diese Architektur keine Hardware-Treiber eingebunden sind. Die Plattformkennung selbst kommt aus `NativeLoader#platformId(String, String)`. Nicht belegt: Die Abnahme verlangt einen erfolgreichen Headless-Smoke-Test unter QEMU-RISC-V. Diese Klasse prüft nur Kennung und Umgebungsvariablen. LWJGL 3.3.6 liefert keine `linux-riscv64`-Natives.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PLATFORM_ID` | `String` | `"linux-riscv64"` | Plattformkennung des RISC-V-Ziels. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, String> launchEnvironment(String platformId)` | Liefert die zusätzlichen Umgebungsvariablen für den Prozessstart. | `platformId`: Plattformkennung aus `NativeLoader#platformId(String, String)` | Umgebungsvariablen; leer für alle anderen Plattformen | – |

## `RotatingLogFile`

```text
final class RotatingLogFile implements Consumer<EngineLogger.LogEntry>, AutoCloseable
```

Größenbegrenzte, rotierende Logdatei als `EngineLogger`-Listener (`#5507`). Jeder Start legt eine neue Datei an; überschreitet sie die Größengrenze, folgt die nächste. Insgesamt bleiben höchstens `maxFiles` Dateien `kagayaki-*.log` erhalten, die ältesten werden gelöscht. Schreibfehler werden ignoriert, Logging darf die Engine nicht anhalten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MAX_FILES` | `int` | `5` | Standard-Höchstzahl der Logdateien. |
| `DEFAULT_MAX_BYTES` | `long` | `1048576` | Standard-Größengrenze je Datei in Bytes. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RotatingLogFile open(Path directory, int maxFiles, long maxBytes)` | Öffnet eine neue Logdatei und räumt alte weg. | `directory`: Logordner (wird angelegt)<br>`maxFiles`: Höchstzahl der Dateien (`>= 1`)<br>`maxBytes`: Größengrenze je Datei (`>= 1`) | offene Logdatei | `IOException`: wenn Ordner oder Datei nicht angelegt werden können |
| `Path currentFile()` | Aktuell beschriebene Datei. | – | Pfad | – |
| `void accept(EngineLogger.LogEntry entry)` | – | `entry` | – | – |
| `void close()` | – | – | – | – |

## `SaveVersion`

```text
final record SaveVersion
```

Ein Spielstand mit Vorschaubild und Änderungszeit (`#5496`). Die Revision ist der SHA-256-Hash aus Daten und Vorschaubild. Sie dient dem Abgleich, ob zwei Stände identisch sind, unabhängig von Zeitstempeln.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `data` | `byte[]` | Spielstanddaten, nicht `null` |
| `preview` | `byte[]` | Vorschaubild als Bytes, nicht `null` |
| `modified` | `Instant` | Zeitpunkt der letzten Änderung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveVersion(byte[] data, byte[] preview, Instant modified)` | Prüft die Felder und kopiert die Byte-Arrays. | `data`<br>`preview`<br>`modified` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] data()` | Liefert eine Kopie der Spielstanddaten. | – | Daten | – |
| `byte[] preview()` | Liefert eine Kopie des Vorschaubilds. | – | Vorschaubild | – |
| `String revision()` | Berechnet die Revision aus Daten und Vorschaubild. | – | hexkodierter SHA-256-Hash | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Instant modified()` | – | – | – | – |

## `SceneFrameRatePolicy`

```text
final class SceneFrameRatePolicy
```

Wahl der Bildrate je Szenentyp für die Android-Bildwiederholraten-Wahl (`#5474`) und die ProMotion-Unterstützung unter iOS (`#5477`). Reine Logik; die Übergabe an `Surface.setFrameRate` bzw. `preferredFrameRateRange` erfolgt über `FrameRateRequester`. Nicht belegt: Beide Abnahmen verlangen ein echtes 120-Hz-Android-Gerät bzw. ein ProMotion-iPhone mit gemessenem Frame-Zähler. Diese Klasse prüft nur die Auswahl gegen simulierte Gerätefähigkeiten.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DIALOGUE_HZ` | `int` | `60` | Standardrate für Dialogszenen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float androidRateHz(SceneFrameRatePolicy.Scene scene, float[] supportedHz)` | Android: wählt die Rate für eine Szene aus den vom Display unterstützten Raten. Dialogszenen erhalten 60 Hz, wenn das Display 60 Hz kann; sonst die kleinste Rate über 60 Hz. Animationen erhalten die höchste unterstützte Rate. | `scene`: Szenentyp<br>`supportedHz`: unterstützte Raten des Displays, nicht leer | angeforderte Rate in Hz | – |
| `static SceneFrameRatePolicy.FrameRateRange iosRange(SceneFrameRatePolicy.Scene scene, int maxHz)` | iOS: liefert den Bildratenbereich für eine Szene, begrenzt auf die Höchstrate des Displays. | `scene`: Szenentyp<br>`maxHz`: höchste Rate des Displays (120 auf ProMotion, 60 sonst); muss positiv sein | Bereich für `preferredFrameRateRange` | – |

## `SceneFrameRatePolicy.FrameRateRange`

```text
static final record SceneFrameRatePolicy.FrameRateRange
```

Bildratenbereich für `preferredFrameRateRange` (iOS).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minimum` | `int` | unterste zulässige Rate |
| `maximum` | `int` | oberste zulässige Rate |
| `preferred` | `int` | bevorzugte Rate |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameRateRange(int minimum, int maximum, int preferred)` | Prüft die Reihenfolge `minimum <= preferred <= maximum` und positive Werte. | `minimum`<br>`maximum`<br>`preferred` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int minimum()` | – | – | – | – |
| `int maximum()` | – | – | – | – |
| `int preferred()` | – | – | – | – |

## `SceneFrameRatePolicy.Scene`

```text
static final enum SceneFrameRatePolicy.Scene
```

Szenentyp, der die Bildrate bestimmt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DIALOGUE` | Dialogszene mit Text, ohne Bewegung. |
| `ANIMATION` | Übergang oder Animation. |
| `STATIC` | Standbild ohne Eingabe. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SceneFrameRatePolicy.Scene[] values()` | – | – | – | – |
| `static SceneFrameRatePolicy.Scene valueOf(String name)` | – | `name` | – | – |

## `ScopedSaveStore`

```text
final class ScopedSaveStore
```

Android-Spielstandspeicher im App-spezifischen Speicher (Scoped Storage) mit Export über das Storage Access Framework (`#5471`). Spielstände liegen unter `<filesDir>/``{@value #SAVES_DIR}``/<slot>.sav`; dort greift das Auto-Backup gemäß `AndroidBackupRules`. Geschrieben wird atomar (temporäre Datei, dann Verschieben), damit ein Backup nie einen halben Stand erfasst. Slot-Namen sind auf `[A-Za-z0-9_-]` beschränkt (kein Pfadausbruch). Der Export schreibt alle Stände als ZIP in einen vom SAF gelieferten `OutputStream` (Ergebnis von `ACTION_CREATE_DOCUMENT`). Nicht thread-sicher je Instanz.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SAVES_DIR` | `String` | `"saves"` | Unterverzeichnis der Spielstände im App-Dateiverzeichnis. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScopedSaveStore(Path filesDir)` | Erzeugt den Speicher. | `filesDir`: App-spezifisches Dateiverzeichnis (`Context.getFilesDir()`) | `IOException`: wenn das Verzeichnis nicht angelegt werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void save(String slot, byte[] data)` | Speichert einen Spielstand atomar. | `slot`: Slot-Kennung<br>`data`: Daten | – | `IOException`: bei Schreibfehlern |
| `byte[] load(String slot)` | Lädt einen Spielstand. | `slot`: Slot-Kennung | Daten oder `null`, wenn nicht vorhanden | `IOException`: bei Lesefehlern |
| `List<String> slots()` | Alle Slots, sortiert. | – | Slot-Kennungen | `IOException`: bei Lesefehlern |
| `void exportTo(OutputStream out)` | Exportiert alle Spielstände als ZIP in einen SAF-Stream. | `out`: Ziel aus `ACTION_CREATE_DOCUMENT`; wird nicht geschlossen | – | `IOException`: bei Schreibfehlern |

## `ScreenSaverInhibitor`

```text
final class ScreenSaverInhibitor
```

Verhindert Bildschirmschoner und Display-Sleep während Video-Cutscenes und Auto-Modus (`#5459`). Unter macOS hält ein Kindprozess `caffeinate -d -i -w <pid>` die Assertion. Mit `-w` beendet er sich selbst, sobald die JVM endet. Mehrere Halteanforderungen teilen sich einen Prozess; er endet erst mit der letzten Freigabe. Unter Linux und Windows ist die Unterdrückung nicht umgesetzt; `acquire()` ist dort ein No-op. Nicht thread-sicher gegen gleichzeitiges Beenden der JVM, aber synchronisiert zwischen Threads.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScreenSaverInhibitor(HostOs os, ScreenSaverInhibitor.ProcessStarter starter)` | Erzeugt den Inhibitor. | `os`: Betriebssystem des Hosts<br>`starter`: Prozessstart | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ScreenSaverInhibitor forHost()` | Inhibitor für den laufenden Host mit echtem Prozessstart. | – | Inhibitor | – |
| `static List<String> command(HostOs os, long pid)` | Befehl, der die Unterdrückung für den angegebenen Prozess hält. | `os`: Betriebssystem<br>`pid`: Prozess-ID der JVM, deren Ende den Befehl beendet | Befehl, leer wenn nicht unterstützt | – |
| `boolean isSupported()` | Ob die Unterdrückung auf dem Host umgesetzt ist. | – | `true` nur unter macOS | – |
| `ScreenSaverInhibitor.Hold acquire()` | Fordert die Unterdrückung an. Der erste Aufruf startet den Hintergrundprozess. | – | Halteanforderung, die beim Schließen freigegeben wird | `IOException`: wenn der Hintergrundprozess nicht gestartet werden kann |
| `int activeHolds()` | Anzahl offener Halteanforderungen. | – | Anzahl | – |
| `boolean isInhibiting()` | Ob gerade ein Hintergrundprozess die Unterdrückung hält. | – | `true`, solange der Prozess lebt | – |

## `ScreenSaverInhibitor.Hold`

```text
static interface ScreenSaverInhibitor.Hold extends AutoCloseable
```

Eine Halteanforderung; `close()` gibt sie frei und ist idempotent.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void close()` | Gibt die Halteanforderung frei. | – | – | – |

## `ScreenSaverInhibitor.ProcessStarter`

```text
static interface ScreenSaverInhibitor.ProcessStarter
```

Startet einen Hintergrundprozess.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Process start(List<String> argv)` | Startet den Prozess. | `argv`: Befehl mit Argumenten | gestarteter Prozess | `IOException`: wenn der Start fehlschlägt |

## `ScreenshotShareRequest`

```text
final class ScreenshotShareRequest
```

Teilen-Auftrag für einen Screenshot als PNG-Anhang (`#5578`). Prüft Dateiname und PNG-Signatur. Das eigentliche Share-Sheet (Android-Intent, Web Share API) liefert die jeweilige Plattform über `ShareSheet`; diese Klasse enthält keine plattformspezifische Anbindung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIME_TYPE` | `String` | `"image/png"` | MIME-Typ des Anhangs. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ScreenshotShareRequest of(String fileName, byte[] png)` | Erzeugt den Auftrag. | `fileName`: Dateiname, muss auf `.png` enden und darf keinen Pfad enthalten<br>`png`: PNG-Daten, beginnend mit der PNG-Signatur | Teilen-Auftrag | `IllegalArgumentException`: bei ungültigem Dateinamen oder fehlender PNG-Signatur |
| `String fileName()` | Liefert den Dateinamen. | – | Dateiname | – |
| `byte[] png()` | Liefert eine Kopie der PNG-Daten. | – | PNG-Daten | – |
| `void shareVia(ScreenshotShareRequest.ShareSheet sheet)` | Übergibt den Auftrag an das Teilen-Menü. | `sheet`: Teilen-Menü | – | – |

## `ScreenshotShareRequest.ShareSheet`

```text
static interface ScreenshotShareRequest.ShareSheet
```

Native oder webbasierte Anzeige des Teilen-Menüs.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void present(ScreenshotShareRequest request)` | Öffnet das Teilen-Menü mit dem Anhang. | `request`: Teilen-Auftrag | – | – |

## `SdkStorefrontService`

```text
final class SdkStorefrontService implements StorefrontService
```

`StorefrontService` über einen nativen Store-Adapter (`StoreSdkBridge`) mit automatischem DRM-freien Offline-Fallback (`#2826`). Spielinterne Achievement-IDs werden über eine Zuordnungstabelle auf store-spezifische Kennungen abgebildet (fehlende Einträge = gleiche ID). Wirft der Adapter eine `StoreSdkException` (Client beendet, SDK nicht bereit), schaltet der Dienst auf den `OfflineStorefrontService` um: Achievements und Cloud-Saves werden dort gesichert und als ausstehend vorgemerkt; `syncPending()` spielt sie nach, sobald das SDK wieder erreichbar ist. Spiel-Code merkt davon nichts.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SdkStorefrontService(StoreSdkBridge bridge, Map<String, String> achievementIds, OfflineStorefrontService offline)` | Erzeugt den Dienst über ein bereits initialisiertes SDK. | `bridge`: Store-Adapter<br>`achievementIds`: spielinterne ID → store-spezifische Kennung<br>`offline`: Offline-Dienst für den Fallback | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean isOnline()` | Liefert, ob der Dienst aktuell das Store-SDK nutzt. | – | `false` im Offline-Fallback | – |
| `int pendingCount()` | Liefert die Anzahl noch nicht an den Store übertragener Achievements und Saves. | – | ausstehende Vorgänge | – |
| `boolean syncPending()` | Versucht, ausstehende Achievements und Cloud-Saves an den Store zu übertragen. | – | `true`, wenn danach nichts mehr aussteht und der Dienst wieder online ist | – |
| `StorefrontKind kind()` | – | – | – | – |
| `String userId()` | – | – | – | – |
| `boolean unlockAchievement(String achievementId)` | – | `achievementId` | – | – |
| `boolean isAchievementUnlocked(String achievementId)` | – | `achievementId` | – | – |
| `Set<String> unlockedAchievements()` | – | – | – | – |
| `void writeCloudSave(String slot, byte[] data)` | – | `slot`<br>`data` | – | – |
| `Optional<byte[]> readCloudSave(String slot)` | – | `slot` | – | – |
| `StorefrontService.OverlayStatus overlayStatus()` | – | – | – | – |
| `List<StorefrontService.WorkshopItem> workshopItems()` | – | – | – | – |
| `StorefrontService.WorkshopItem publishWorkshopItem(String title, byte[] content)` | – | `title`<br>`content` | – | – |

## `SimulatedAchievementRemote`

```text
final class SimulatedAchievementRemote implements AchievementRemote
```

Simulierter `AchievementRemote` für Tests ohne Store-SDK (`#5495`). Zählt jeden Meldeaufruf, damit Tests belegen können, dass eine Freischaltung genau einmal gemeldet wird.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedAchievementRemote(String name)` | Erzeugt einen simulierten Erfolgsdienst. | `name`: Anzeigename, nicht leer | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setReachable(boolean reachable)` | Schaltet die Erreichbarkeit um, z. B. für einen Verbindungsverlust. | `reachable`: `true` = verbunden | – | – |
| `Set<String> unlocked()` | Liefert alle beim Dienst freigeschalteten Kennungen. | – | unveränderliche Kopie | – |
| `int unlockCalls()` | Liefert die Anzahl der Meldeaufrufe an den Dienst, inklusive wiederholter Meldungen. | – | Anzahl der `unlock(String)`-Aufrufe | – |
| `String name()` | – | – | – | – |
| `boolean isReachable()` | – | – | – | – |
| `boolean isUnlocked(String achievementId)` | – | `achievementId` | – | – |
| `void unlock(String achievementId)` | – | `achievementId` | – | – |

## `SimulatedCloudSaveBackend`

```text
final class SimulatedCloudSaveBackend implements CloudSaveBackend
```

Simulierter `CloudSaveBackend` im Speicher, für Tests ohne Plattform-SDK (`#5496`). Zählt Schreibvorgänge, damit Tests belegen können, dass vor einer Nutzerwahl nichts überschrieben wird.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedCloudSaveBackend(String name)` | Erzeugt einen simulierten Cloud-Speicher. | `name`: Anzeigename, nicht leer | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void seed(String slot, SaveVersion version)` | Legt einen Stand direkt ab, ohne den Schreibzähler zu erhöhen. So lassen sich Änderungen auf einem anderen Gerät nachbilden. | `slot`: Steckplatzname<br>`version`: Stand | – | – |
| `int writes()` | Liefert die Anzahl der `write(String, SaveVersion)`-Aufrufe. | – | Schreibzähler | – |
| `String name()` | – | – | – | – |
| `Optional<SaveVersion> read(String slot)` | – | `slot` | – | – |
| `void write(String slot, SaveVersion version)` | – | `slot`<br>`version` | – | – |

## `SimulatedConsolePlatformBridge`

```text
final class SimulatedConsolePlatformBridge implements ConsolePlatformBridge
```

Mock-Implementierung von `ConsolePlatformBridge` (`#5491`) für Tests ohne Konsolen-SDK. Protokolliert angezeigte Dialoge und lässt die Suspend-Erlaubnis von außen umschalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedConsolePlatformBridge(String userId, VirtualFileSystem storage, boolean confirmAnswer)` | Erzeugt eine simulierte Konsole. | `userId`: Benutzer-ID, nicht leer<br>`storage`: Speicher unter `user://`<br>`confirmAnswer`: Antwort auf jeden Bestätigungsdialog | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setSuspendAllowed(boolean allowed)` | Erlaubt oder verbietet das Pausieren, z. B. während eines Konsolen-Ladevorgangs. | `allowed`: `true` = Suspend wird angenommen | – | – |
| `List<String> dialogTitles()` | Liefert die Titel aller bisher angezeigten Dialoge in Anzeigereihenfolge. | – | unveränderliche Kopie | – |
| `String userId()` | – | – | – | – |
| `VirtualFileSystem storage()` | – | – | – | – |
| `boolean requestSuspend()` | – | – | – | – |
| `boolean confirm(String title, String message)` | – | `title`<br>`message` | – | – |

## `SimulatedForceFeedbackBackend`

```text
final class SimulatedForceFeedbackBackend implements ForceFeedbackBackend
```

Headless-Referenz-Backend für `ForceFeedbackDriver` (`#2440`): führt Buch über angelegte Effekte, zuletzt gesetzte Kräfte und freigegebene Handles; `disconnect()` simuliert das Abziehen des Geräts.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedForceFeedbackBackend()` | Erzeugt ein verbundenes Gerät ohne Effekte. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | – | – | – | – |
| `boolean connected()` | – | – | – | – |
| `void disconnect()` | Simuliert das Trennen des Geräts: weitere `destroy(long)`-Aufrufe schlagen fehl, die Handles sind jedoch erloschen (zählen nicht mehr als live). | – | – | – |
| `long upload(ForceFeedbackEffect effect)` | – | `effect` | – | – |
| `void setForce(long handle, double force)` | – | `handle`<br>`force` | – | – |
| `void destroy(long handle)` | – | `handle` | – | – |
| `int liveHandles()` | Liefert die Anzahl der noch nicht freigegebenen nativen Handles. | – | Anzahl | – |
| `int destroyedHandles()` | Liefert die Anzahl insgesamt freigegebener Handles. | – | Anzahl | – |
| `int uploadedEffects()` | Liefert die Anzahl insgesamt angelegter Effekte. | – | Anzahl | – |
| `double lastForce(long handle)` | Liefert die zuletzt gesetzte Kraft eines Handles. | `handle`: natives Handle | Kraft oder `0` | – |
| `void close()` | – | – | – | – |

## `SimulatedGazeProvider`

```text
final class SimulatedGazeProvider implements GazeProvider
```

Headless Referenz-Provider: liefert eingespeiste Messpunkte (Tests, Replay aufgezeichneter Daten). Die nativen Adapter für Tobii, OpenXR und Webcam benötigen Hardware bzw. Laufzeitbibliotheken und sind nicht enthalten. Thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedGazeProvider(GazeProvider.Kind kind)` | Erstellt einen verfügbaren Provider. | `kind`: simulierte Art | – |
| `SimulatedGazeProvider(GazeProvider.Kind kind, boolean available)` | Erstellt einen Provider. | `kind`: simulierte Art<br>`available`: ob die Quelle verfügbar ist | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void offer(GazeSample sample)` | Stellt einen Messpunkt in die Warteschlange. | `sample`: Messpunkt | – | – |
| `GazeProvider.Kind kind()` | – | – | – | – |
| `boolean isAvailable()` | – | – | – | – |
| `Optional<GazeSample> poll()` | – | – | – | – |
| `void close()` | – | – | – | – |

## `SimulatedHidTransportService`

```text
final class SimulatedHidTransportService implements HidTransportService
```

Headless Referenz-Implementierung der `HidTransportService`-SPI (`#2424`) mit simulierten Geräten. Jedes geöffnete Handle besitzt eine eigene `HidNativeArena`; Reports laufen wie bei einem FFM-Backend über ein natives Segment (Gerät → Segment → Java-Puffer). `HidDevice#close()` schließt die Arena; die Leck-Bilanz liefert `liveNativeBytes()`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_NATIVE_REPORT_BYTES` | `int` | `65` | Mindestgröße des nativen Report-Puffers je Handle (64-Byte-Reports + Report-ID). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedHidTransportService()` | Erzeugt einen Service ohne Geräte. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SimulatedHidTransportService.VirtualDevice addDevice(HidDeviceInfo info, byte[] descriptor)` | Steckt ein simuliertes Gerät an. | `info`: Gerätebeschreibung (Pfad eindeutig)<br>`descriptor`: Report-Deskriptor | Steuerobjekt des Geräts (Report-Quelle und -Senke) | – |
| `String backendName()` | – | – | – | – |
| `List<HidDeviceInfo> enumerate()` | – | – | – | – |
| `HidDevice open(String path)` | – | `path` | – | – |
| `int openHandleCount()` | – | – | – | – |
| `long liveNativeBytes()` | – | – | – | – |
| `void close()` | – | – | – | – |

## `SimulatedHidTransportService.VirtualDevice`

```text
static final class SimulatedHidTransportService.VirtualDevice
```

Simuliertes Gerät: Quelle für Input-Reports, Senke für Output-/Feature-Reports.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `HidDeviceInfo info()` | Gerätebeschreibung. | – | Info | – |
| `void pushInputReport(byte[] report)` | Stellt einen Input-Report bereit (wie ein Interrupt-IN-Transfer). | `report`: Report-Bytes | – | – |
| `int pendingInputReports()` | Anzahl wartender Input-Reports. | – | Anzahl | – |
| `List<byte[]> outputReports()` | Bisher empfangene Output-Reports. | – | Kopien in Empfangsreihenfolge | – |
| `void setFeatureReport(byte[] report)` | Setzt den Inhalt eines Feature-Reports (`report[0]` = Report-ID). | `report`: Report | – | – |
| `byte[] featureReport(int reportId)` | Aktueller Inhalt eines Feature-Reports. | `reportId`: Report-ID | Kopie oder `null` | – |

## `SimulatedStoreSdkBridge`

```text
final class SimulatedStoreSdkBridge implements StoreSdkBridge
```

Headless Referenz-Adapter für Steam, GOG und Epic (`#2826`): bildet den Zustand eines Store-Clients im Speicher nach (Konto, Achievements unter store-spezifischen Kennungen, Cloud-Speicher, Overlay, UGC) und protokolliert jeden SDK-Aufruf. Der Client lässt sich „beenden“ (`setClientRunning(boolean)`), um den Offline-Fallback zu prüfen. Echte Adapter binden Steamworks, das GOG-Galaxy-SDK bzw. Epic Online Services an.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedStoreSdkBridge(StorefrontKind kind, String userId, Set<String> knownAchievements)` | Erzeugt einen simulierten Store-Client. | `kind`: Plattform (nicht `StorefrontKind#STANDALONE`)<br>`userId`: Benutzer-ID des angemeldeten Kontos<br>`knownAchievements`: im Store hinterlegte Achievement-Kennungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setClientRunning(boolean running)` | Startet oder beendet den simulierten Store-Client. | `running`: `true` = Client läuft | – | – |
| `void setOverlayActive(boolean active)` | Öffnet oder schließt das simulierte Overlay. | `active`: `true` = geöffnet | – | – |
| `List<String> calls()` | Liefert das Protokoll aller SDK-Aufrufe, z. B. `setAchievement(ACH_WIN)`. | – | unveränderliche Kopie | – |
| `Set<String> storeUnlocked()` | Liefert die im Store freigeschalteten Kennungen. | – | unveränderliche Menge | – |
| `StorefrontKind kind()` | – | – | – | – |
| `boolean initialize()` | – | – | – | – |
| `String userId()` | – | – | – | – |
| `void setAchievement(String storeAchievementId)` | – | `storeAchievementId` | – | – |
| `boolean achievement(String storeAchievementId)` | – | `storeAchievementId` | – | – |
| `void cloudWrite(String name, byte[] data)` | – | `name`<br>`data` | – | – |
| `Optional<byte[]> cloudRead(String name)` | – | `name` | – | – |
| `boolean overlayActive()` | – | – | – | – |
| `List<StorefrontService.WorkshopItem> subscribedItems()` | – | – | – | – |
| `StorefrontService.WorkshopItem publishItem(String title, byte[] content)` | – | `title`<br>`content` | – | – |

## `SimulatedVehicle`

```text
final class SimulatedVehicle implements VehicleStateSource
```

Simuliertes Fahrzeug für Prototyp und Tests (`#5605`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimulatedVehicle()` | Erzeugt ein geparktes Fahrzeug. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void listen(Consumer<DrivingState> listener)` | – | `listener` | – | – |
| `void set(DrivingState next)` | Setzt den Fahrzustand und benachrichtigt alle Beobachter. | `next`: neuer Zustand | – | – |

## `SoftwareRendererNotice`

```text
final class SoftwareRendererNotice
```

Erkennung von Software-Renderern (llvmpipe, SwiftShader, WARP) mit einmaligem Hinweis (`#5588`). Der vom Treiber gemeldete Renderer-Name wird gegen bekannte Software-Renderer geprüft. Ob der Hinweis schon gezeigt wurde, merkt sich eine Markerdatei. Die Klasse öffnet keinen Dialog selbst: sie liefert die Meldung über `pendingMessage(String)`, und der Aufrufer bestätigt die Anzeige über `acknowledge()`. Nicht belegt: ein echter Start unter llvmpipe oder SwiftShader ist auf dem Entwicklungsrechner (Apple M3, OpenGL 4.1) nicht möglich; die Verdrahtung in den Engine-Start fehlt noch.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LLVMPIPE` | `String` | `"llvmpipe"` | Mesa-Software-Renderer (Linux). |
| `SWIFTSHADER` | `String` | `"SwiftShader"` | Google-Software-Renderer (Chrome, Android-Emulator). |
| `WARP` | `String` | `"WARP"` | Microsoft-Software-Renderer (Windows). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SoftwareRendererNotice(Path markerFile)` | Erstellt die Prüfung mit einer Markerdatei für den einmaligen Hinweis. | `markerFile`: Datei, deren Vorhandensein bedeutet, dass der Hinweis bereits gezeigt wurde | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<String> classify(String rendererName)` | Ordnet einen Renderer-Namen einem bekannten Software-Renderer zu. | `rendererName`: vom Treiber gemeldeter Renderer-Name, z. B. `llvmpipe (LLVM 17.0.6)` | kanonischer Name des Software-Renderers oder leer bei Hardware-Renderern | – |
| `Optional<String> pendingMessage(String rendererName)` | Liefert die Hinweismeldung, falls der Renderer ein Software-Renderer ist und der Hinweis noch fehlt. | `rendererName`: vom Treiber gemeldeter Renderer-Name | Meldungstext oder leer | – |
| `void acknowledge()` | Merkt sich, dass der Hinweis gezeigt wurde, damit er beim nächsten Start entfällt. | – | – | `UncheckedIOException`: wenn die Markerdatei nicht geschrieben werden kann |

## `SteamDeckSelfTest`

```text
final class SteamDeckSelfTest
```

Selbsttest gegen die Steam-Deck-Kriterien (`#5568`). Der Test bewertet vom Aufrufer gelieferte Messwerte je Kriterium (Auflösung, Textgröße, Vollbild, Standardsteuerung) gegen das Profil `DeviceProfile#STEAM_DECK` und erzeugt einen Bericht mit Bestanden/Nicht-bestanden je Kriterium. Die Messung selbst (Fenstergröße am echten Gerät, Steam-Eingabe) liegt außerhalb dieser Klasse; auf dieser Maschine gibt es kein Steam Deck.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SteamDeckSelfTest.Report evaluate(SteamDeckSelfTest.Measurements measured)` | Bewertet die Messwerte gegen das Steam-Deck-Profil. | `measured`: gemessene Werte | Bericht mit vier Kriterien | – |

## `SteamDeckSelfTest.CriterionResult`

```text
static final record SteamDeckSelfTest.CriterionResult
```

Ergebnis eines einzelnen Kriteriums.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `criterion` | `String` | Kriterium, z. B. `Auflösung` |
| `passed` | `boolean` | `true`, wenn das Kriterium erfüllt ist |
| `detail` | `String` | Erläuterung mit Soll- und Istwert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CriterionResult(String criterion, boolean passed, String detail)` | – | `criterion`<br>`passed`<br>`detail` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String criterion()` | – | – | – | – |
| `boolean passed()` | – | – | – | – |
| `String detail()` | – | – | – | – |

## `SteamDeckSelfTest.Measurements`

```text
static final record SteamDeckSelfTest.Measurements
```

Gemessene Werte des laufenden Geräts.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `windowWidth` | `int` | Fensterbreite in Pixeln |
| `windowHeight` | `int` | Fensterhöhe in Pixeln |
| `fontScale` | `float` | wirksame Schriftskalierung |
| `fullscreen` | `boolean` | `true`, wenn das Fenster im Vollbild läuft |
| `standardControlsMapped` | `boolean` | `true`, wenn die Standard-Gamepad-Belegung aktiv ist |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Measurements(int windowWidth, int windowHeight, float fontScale, boolean fullscreen, boolean standardControlsMapped)` | – | `windowWidth`<br>`windowHeight`<br>`fontScale`<br>`fullscreen`<br>`standardControlsMapped` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int windowWidth()` | – | – | – | – |
| `int windowHeight()` | – | – | – | – |
| `float fontScale()` | – | – | – | – |
| `boolean fullscreen()` | – | – | – | – |
| `boolean standardControlsMapped()` | – | – | – | – |

## `SteamDeckSelfTest.Report`

```text
static final record SteamDeckSelfTest.Report
```

Bericht über alle Kriterien.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `results` | `List<SteamDeckSelfTest.CriterionResult>` | Ergebnisse in fester Reihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(List<SteamDeckSelfTest.CriterionResult> results)` | Prüft die Liste und kopiert sie. | `results` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean passed()` | Gibt an, ob alle Kriterien bestanden wurden. | – | `true`, wenn kein Kriterium fehlschlägt | – |
| `String toText()` | Erzeugt eine lesbare Textfassung des Berichts. | – | eine Zeile je Kriterium plus Zusammenfassung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<SteamDeckSelfTest.CriterionResult> results()` | – | – | – | – |

## `SteamInputBridge`

```text
final class SteamInputBridge implements AutoCloseable
```

Steam-Input-Brücke (`#2435`) ohne harte Steam-Laufzeitabhängigkeit. `open(Supplier, HidTransportService)` fragt den Lader nach einer `SteamInputNative`-Bindung (Standard: `FfmSteamInputNative#loadDefault()`, die `steam_api64` dynamisch per FFM bindet). Fehlt die Bibliothek, liefert der Lader nichts oder schlägt `Init` fehl, arbeitet die Brücke im Modus `Backend#GLFW_HID_FALLBACK`: alle Abfragen liefern leere Ergebnisse, nichts wirft, und `fallbackHid()` nennt den HID-Transport, über den der Aufrufer die Eingabe wie bisher (GLFW/HID, `DualSenseReportCodec`) bezieht. Im Steam-Modus werden Action-Set- und Aktions-Handles je Name einmal aufgelöst und zwischengespeichert; ein Handle `0` (unbekannter Name) wird als leer gemeldet. Nicht thread-sicher (Steam Input gehört auf den Hauptthread).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SteamInputBridge open(HidTransportService fallbackHid)` | Öffnet die Brücke mit dem Standard-Lader (`steam_api64` per FFM). | `fallbackHid`: HID-Transport für den Fallback (darf `null` sein) | Brücke (nie `null`) | – |
| `static SteamInputBridge open(Supplier<Optional<SteamInputNative>> loader, HidTransportService fallbackHid)` | Öffnet die Brücke mit einem eigenen Lader. | `loader`: liefert die Steam-Bindung oder leer<br>`fallbackHid`: HID-Transport für den Fallback (darf `null` sein) | Brücke (nie `null`); bei fehlender Bibliothek oder fehlgeschlagenem `Init` im Fallback | – |
| `SteamInputBridge.Backend backend()` | Liefert das aktive Backend. | – | Backend | – |
| `Optional<HidTransportService> fallbackHid()` | Liefert den HID-Transport für den Fallback. | – | Transport oder leer | – |
| `void runFrame()` | Verarbeitet einen Steam-Input-Frame (im Fallback ohne Wirkung). | – | – | – |
| `OptionalLong actionSetHandle(String name)` | Löst ein Action-Set auf; das Ergebnis wird zwischengespeichert. | `name`: Name des Action-Sets | Handle oder leer (Fallback oder unbekannter Name) | – |
| `OptionalLong digitalActionHandle(String name)` | Löst eine digitale Aktion auf. | `name`: Aktionsname | Handle oder leer | – |
| `OptionalLong analogActionHandle(String name)` | Löst eine analoge Aktion auf. | `name`: Aktionsname | Handle oder leer | – |
| `boolean activateActionSet(long controller, String actionSetName)` | Aktiviert ein Action-Set über seinen Namen für einen Controller. | `controller`: Controller-Handle<br>`actionSetName`: Name des Action-Sets | `true`, wenn das Set aufgelöst und aktiviert wurde | – |
| `Optional<SteamInputNative.DigitalActionData> digital(long controller, String actionName)` | Liest eine digitale Aktion. | `controller`: Controller-Handle<br>`actionName`: Aktionsname | Zustand oder leer | – |
| `Optional<SteamInputNative.AnalogActionData> analog(long controller, String actionName)` | Liest eine analoge Aktion. | `controller`: Controller-Handle<br>`actionName`: Aktionsname | Zustand oder leer | – |
| `Optional<SteamInputNative.MotionData> motion(long controller)` | Liest die Bewegungsdaten eines Controllers. | `controller`: Controller-Handle | Daten oder leer im Fallback | – |
| `long[] controllers()` | Liefert die verbundenen Steam-Controller. | – | Handles (im Fallback leer) | – |
| `void close()` | – | – | – | – |

## `SteamInputBridge.Backend`

```text
static final enum SteamInputBridge.Backend
```

Aktives Eingabe-Backend.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STEAM_INPUT` | Steam Input über die native Bibliothek. |
| `GLFW_HID_FALLBACK` | Steam nicht verfügbar: natives GLFW/HID. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SteamInputBridge.Backend[] values()` | – | – | – | – |
| `static SteamInputBridge.Backend valueOf(String name)` | – | `name` | – | – |

## `SteamInputNative`

```text
interface SteamInputNative extends AutoCloseable
```

Teilmenge der Steam-Input-API (`ISteamInput`) in Java-Typen (`#2435`). Implementierungen binden die native Steam-Bibliothek (siehe `FfmSteamInputNative`); Handles sind die 64-Bit-Werte der Steam-API.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean init()` | Initialisiert Steam Input (`Init`). | – | `true` bei Erfolg | – |
| `void runFrame()` | Verarbeitet einen Frame (`RunFrame`). | – | – | – |
| `long actionSetHandle(String name)` | Löst ein Action-Set auf (`GetActionSetHandle`). | `name`: Name aus der Steam-Input-Konfiguration | Handle, `0` wenn unbekannt | – |
| `void activateActionSet(long controller, long actionSet)` | Aktiviert ein Action-Set für einen Controller (`ActivateActionSet`). | `controller`: Controller-Handle<br>`actionSet`: Action-Set-Handle | – | – |
| `long digitalActionHandle(String name)` | Löst eine digitale Aktion auf (`GetDigitalActionHandle`). | `name`: Aktionsname | Handle, `0` wenn unbekannt | – |
| `long analogActionHandle(String name)` | Löst eine analoge Aktion auf (`GetAnalogActionHandle`). | `name`: Aktionsname | Handle, `0` wenn unbekannt | – |
| `SteamInputNative.DigitalActionData digitalActionData(long controller, long action)` | Liest den Zustand einer digitalen Aktion (`GetDigitalActionData`). | `controller`: Controller-Handle<br>`action`: Aktions-Handle | Zustand | – |
| `SteamInputNative.AnalogActionData analogActionData(long controller, long action)` | Liest den Zustand einer analogen Aktion (`GetAnalogActionData`). | `controller`: Controller-Handle<br>`action`: Aktions-Handle | Zustand | – |
| `SteamInputNative.MotionData motionData(long controller)` | Liest die Bewegungsdaten eines Controllers (`GetMotionData`). | `controller`: Controller-Handle | Bewegungsdaten | – |
| `long[] connectedControllers()` | Liefert die verbundenen Controller (`GetConnectedControllers`). | – | Controller-Handles | – |
| `void close()` | – | – | – | – |

## `SteamInputNative.AnalogActionData`

```text
static final record SteamInputNative.AnalogActionData
```

Analoge Aktion (`InputAnalogActionData_t`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mode` | `int` | Quellmodus (`EInputSourceMode`) |
| `x` | `float` | horizontale Auslenkung |
| `y` | `float` | vertikale Auslenkung |
| `active` | `boolean` | Aktion im aktuellen Action-Set aktiv |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AnalogActionData(int mode, float x, float y, boolean active)` | – | `mode`<br>`x`<br>`y`<br>`active` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int mode()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `boolean active()` | – | – | – | – |

## `SteamInputNative.DigitalActionData`

```text
static final record SteamInputNative.DigitalActionData
```

Digitale Aktion (`InputDigitalActionData_t`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `state` | `boolean` | gedrückt |
| `active` | `boolean` | Aktion im aktuellen Action-Set aktiv |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DigitalActionData(boolean state, boolean active)` | – | `state`<br>`active` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean state()` | – | – | – | – |
| `boolean active()` | – | – | – | – |

## `SteamInputNative.MotionData`

```text
static final record SteamInputNative.MotionData
```

Bewegungsdaten (`InputMotionData_t`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rotationQuaternion` | `float[]` | Orientierung als Quaternion (x, y, z, w) |
| `positionAcceleration` | `float[]` | lineare Beschleunigung (x, y, z) |
| `rotationVelocity` | `float[]` | Winkelgeschwindigkeit (x, y, z) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MotionData(float[] rotationQuaternion, float[] positionAcceleration, float[] rotationVelocity)` | – | `rotationQuaternion`<br>`positionAcceleration`<br>`rotationVelocity` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float[] rotationQuaternion()` | – | – | – | – |
| `float[] positionAcceleration()` | – | – | – | – |
| `float[] rotationVelocity()` | – | – | – | – |

## `SteamStorefrontProvider`

```text
final class SteamStorefrontProvider implements StoreSdkBridge, AutoCloseable
```

Steamworks-Adapter (`#2835`): bindet die C-Flat-API der `steam_api64`-Bibliothek (`SteamAPI_*`) über Java-21-FFM ohne JNI-C-Wrapper für Achievements, Stats, Cloud-Speicher samt Quote und Overlay-Callbacks. Als `StoreSdkBridge` fügt er sich in `SdkStorefrontService` und `StorefrontServices` ein; fehlt die Bibliothek oder liefert `SteamAPI_Init` `false`, meldet `initialize()` `false` und der Offline-Fallback übernimmt. `pump()` ruft `SteamAPI_RunCallbacks()` auf und gehört einmal pro Frame in die Hauptschleife. Das Overlay wird über ein natives `CCallbackBase`-Objekt (vtable aus FFM-Upcall-Stubs) für `GameOverlayActivated_t` (`331`) verfolgt. Der Workshop wird nicht unterstützt (`subscribedItems()` leer, `publishItem` wirft `UnsupportedOperationException`). Nicht thread-sicher außer `overlayActive()`; alle Steam-Aufrufe gehören auf den Hauptthread.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LIBRARY_CANDIDATES` | `List<String>` | – | Kandidaten für den Bibliotheksnamen (Windows, macOS, Linux). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SteamStorefrontProvider loadDefault()` | Lädt `steam_api64` aus den Standardkandidaten. | – | Adapter; `initialize()` liefert `false`, wenn Steam nicht vorhanden ist | – |
| `static SteamStorefrontProvider load(String pathOrName)` | Lädt eine bestimmte Bibliothek (Tests, portable Installationen). | `pathOrName`: Pfad oder Name der Bibliothek | Adapter; `initialize()` liefert `false`, wenn sie nicht ladbar ist | – |
| `static SteamStorefrontProvider load(Function<String, Optional<Object>> symbols)` | Bindet an eine beliebige Symboltabelle. | `symbols`: liefert zu einem Symbolnamen die Adresse (`MemorySegment`) oder leer | Adapter | – |
| `StorefrontKind kind()` | – | – | – | – |
| `boolean initialize()` | – | – | – | – |
| `void pump()` | Ruft `SteamAPI_RunCallbacks()` auf (einmal pro Frame): liefert Overlay- und Statistik-Callbacks aus. | – | – | `StoreSdkException`: wenn das SDK nicht initialisiert ist |
| `String userId()` | – | – | – | – |
| `void setAchievement(String storeAchievementId)` | – | `storeAchievementId` | – | – |
| `boolean achievement(String storeAchievementId)` | – | `storeAchievementId` | – | – |
| `void setIntStat(String name, int value)` | Schreibt einen ganzzahligen Statistikwert und überträgt ihn an Steam. | `name`: Statistikname<br>`value`: Wert | – | `StoreSdkException`: wenn Steam den Wert ablehnt |
| `int intStat(String name)` | Liest einen ganzzahligen Statistikwert. | `name`: Statistikname | Wert | `StoreSdkException`: wenn die Statistik unbekannt ist |
| `void cloudWrite(String name, byte[] data)` | – | `name`<br>`data` | – | – |
| `Optional<byte[]> cloudRead(String name)` | – | `name` | – | – |
| `SteamStorefrontProvider.CloudQuota cloudQuota()` | Liefert die Steam-Cloud-Quote des Nutzers. | – | Gesamt- und freie Bytes | `StoreSdkException`: wenn Steam die Quote nicht liefert |
| `boolean overlayActive()` | – | – | – | – |
| `List<StorefrontService.WorkshopItem> subscribedItems()` | – | – | – | – |
| `StorefrontService.WorkshopItem publishItem(String title, byte[] content)` | – | `title`<br>`content` | – | – |
| `void close()` | Meldet das Callback ab und ruft `SteamAPI_Shutdown()` auf (idempotent). | – | – | – |

## `SteamStorefrontProvider.CloudQuota`

```text
static final record SteamStorefrontProvider.CloudQuota
```

Cloud-Quote des Nutzers.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `totalBytes` | `long` | Gesamtkontingent in Bytes |
| `availableBytes` | `long` | noch freie Bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CloudQuota(long totalBytes, long availableBytes)` | – | `totalBytes`<br>`availableBytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long usedBytes()` | Belegte Bytes. | – | Gesamtkontingent abzüglich frei | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long totalBytes()` | – | – | – | – |
| `long availableBytes()` | – | – | – | – |

## `StorefrontKind`

```text
final enum StorefrontKind
```

Vertriebsplattform, unter der das Spiel läuft (`#2826`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STEAM` | Valve Steam (Steamworks-SDK). |
| `GOG` | GOG Galaxy (GOG-Galaxy-SDK). |
| `EPIC` | Epic Games Store (Epic Online Services). |
| `STANDALONE` | DRM-freie Standalone-Version ohne Store-SDK (lokaler Offline-Dienst). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StorefrontKind[] values()` | – | – | – | – |
| `static StorefrontKind valueOf(String name)` | – | `name` | – | – |

## `StorefrontService`

```text
interface StorefrontService
```

Plattformneutrale Store-Schnittstelle für Spiel-Code (`#2826`): Achievements, Cloud-Saves, Benutzer-ID, Overlay-Status und UGC-Workshop. Spiel-Code ruft ausschließlich diese Schnittstelle auf — identisch unter Steam, GOG, Epic und der DRM-freien Standalone-Version. Implementierungen: `SdkStorefrontService` (Store-SDK über `StoreSdkBridge` mit automatischem Offline-Fallback) und `OfflineStorefrontService`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StorefrontKind kind()` | Liefert die Plattform, deren Dienste tatsächlich genutzt werden. | – | aktive Plattform (`StorefrontKind#STANDALONE` im Offline-Fallback) | – |
| `String userId()` | Liefert die stabile Benutzer-ID der Plattform. | – | Benutzer-ID | – |
| `boolean unlockAchievement(String achievementId)` | Schaltet ein Achievement frei (idempotent). | `achievementId`: spielinterne Achievement-ID | `true`, wenn es neu freigeschaltet wurde | – |
| `boolean isAchievementUnlocked(String achievementId)` | Prüft, ob ein Achievement freigeschaltet ist. | `achievementId`: spielinterne Achievement-ID | `true`, wenn freigeschaltet | – |
| `Set<String> unlockedAchievements()` | Liefert alle freigeschalteten Achievements (spielinterne IDs). | – | sortierte, unveränderliche Menge | – |
| `void writeCloudSave(String slot, byte[] data)` | Schreibt einen Cloud-Save. | `slot`: Slot-Name (`[A-Za-z0-9_.-]+`)<br>`data`: Inhalt | – | – |
| `Optional<byte[]> readCloudSave(String slot)` | Liest einen Cloud-Save. | `slot`: Slot-Name | Inhalt oder leer | – |
| `StorefrontService.OverlayStatus overlayStatus()` | Liefert den Overlay-Status. | – | Overlay-Status | – |
| `List<StorefrontService.WorkshopItem> workshopItems()` | Liefert die abonnierten bzw. lokal installierten Workshop-Einträge. | – | Einträge | – |
| `StorefrontService.WorkshopItem publishWorkshopItem(String title, byte[] content)` | Veröffentlicht einen Workshop-Eintrag. | `title`: Titel<br>`content`: Inhalt | veröffentlichter Eintrag | – |

## `StorefrontService.OverlayStatus`

```text
static final enum StorefrontService.OverlayStatus
```

Zustand des Store-Overlays.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNAVAILABLE` | Kein Overlay vorhanden (z. B. Standalone oder SDK offline). |
| `INACTIVE` | Overlay verfügbar, aber geschlossen. |
| `ACTIVE` | Overlay ist geöffnet (Spiel sollte pausieren). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StorefrontService.OverlayStatus[] values()` | – | – | – | – |
| `static StorefrontService.OverlayStatus valueOf(String name)` | – | `name` | – | – |

## `StorefrontService.WorkshopItem`

```text
static final record StorefrontService.WorkshopItem
```

Ein Workshop-/UGC-Eintrag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | store-spezifische Kennung |
| `title` | `String` | Titel |
| `sizeBytes` | `long` | Inhaltsgröße in Bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorkshopItem(String id, String title, long sizeBytes)` | – | `id`<br>`title`<br>`sizeBytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `long sizeBytes()` | – | – | – | – |

## `StorefrontServices`

```text
final class StorefrontServices
```

Fabrik für den `StorefrontService` beim Spielstart (`#2826`). Probiert die übergebenen Store-Adapter in Reihenfolge; der erste, dessen SDK initialisiert, liefert einen `SdkStorefrontService`. Läuft kein Store-Client (oder ist es ein Standalone-Build), entsteht automatisch der DRM-freie `OfflineStorefrontService`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static StorefrontService select(List<StoreSdkBridge> bridges, Map<StorefrontKind, Map<String, String>> achievementIds, Path offlineDir, String localUser)` | Wählt den Store-Dienst. | `bridges`: verfügbare Store-Adapter in Prioritätsreihenfolge (leer = Standalone)<br>`achievementIds`: je Plattform: spielinterne ID → store-spezifische Kennung<br>`offlineDir`: Verzeichnis des Offline-Dienstes oder `null` (nur Speicher)<br>`localUser`: lokale Benutzer-ID für den Offline-Dienst | Store-Dienst (nie `null`) | – |

## `StoreSdkBridge`

```text
interface StoreSdkBridge
```

SPI für einen nativen Store-SDK-Adapter (Steamworks, GOG Galaxy, Epic Online Services) (`#2826`). Ein Adapter übersetzt nur noch auf die SDK-Aufrufe; Achievement-Zuordnung, Idempotenz und Offline-Fallback übernimmt `SdkStorefrontService`. Alle Methoden außer `kind()` und `initialize()` dürfen `StoreSdkException` werfen, wenn der Store-Client nicht (mehr) erreichbar ist. Headless-Referenz: `SimulatedStoreSdkBridge`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StorefrontKind kind()` | Liefert die Plattform des Adapters. | – | Plattform | – |
| `boolean initialize()` | Initialisiert das SDK (z. B. `SteamAPI_Init`). | – | `true`, wenn der Store-Client läuft und das SDK bereit ist | – |
| `String userId()` | Liefert die Benutzer-ID des angemeldeten Store-Kontos. | – | Benutzer-ID | – |
| `void setAchievement(String storeAchievementId)` | Setzt ein Achievement mit seiner store-spezifischen Kennung. | `storeAchievementId`: store-spezifische Kennung | – | – |
| `boolean achievement(String storeAchievementId)` | Fragt ein Achievement ab. | `storeAchievementId`: store-spezifische Kennung | `true`, wenn freigeschaltet | – |
| `void cloudWrite(String name, byte[] data)` | Schreibt eine Datei in den Store-Cloud-Speicher. | `name`: Dateiname<br>`data`: Inhalt | – | – |
| `Optional<byte[]> cloudRead(String name)` | Liest eine Datei aus dem Store-Cloud-Speicher. | `name`: Dateiname | Inhalt oder leer | – |
| `boolean overlayActive()` | Liefert, ob das Store-Overlay gerade geöffnet ist. | – | `true`, wenn geöffnet | – |
| `List<StorefrontService.WorkshopItem> subscribedItems()` | Liefert die abonnierten UGC-Einträge. | – | Einträge | – |
| `StorefrontService.WorkshopItem publishItem(String title, byte[] content)` | Veröffentlicht einen UGC-Eintrag. | `title`: Titel<br>`content`: Inhalt | veröffentlichter Eintrag | – |

## `StoreSdkException`

```text
final class StoreSdkException extends RuntimeException
```

Fehler eines Store-SDK-Adapters (SDK nicht initialisiert, Client beendet, Netzwerk weg) (`#2826`). `SdkStorefrontService` fängt ihn ab und fällt auf den Offline-Dienst zurück.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StoreSdkException(String message)` | Erzeugt die Ausnahme. | `message`: Beschreibung | – |

## `SystemFontLocator`

```text
final class SystemFontLocator implements SystemGlyphSource
```

Findet systemweite CJK-, Symbol- und Emoji-Schriften als Glyphen-Fallback (`#5503`). Geprüft wird die cmap und der Glyph-Umriss: reine Bitmap-Farbschriften (z. B. Apple Color Emoji) kann STB nicht rastern und sie werden deshalb übergangen. Schriftdateien werden nur eingeblendet (memory-mapped), nicht kopiert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SystemFontLocator(List<Path> candidates)` | Erzeugt einen Locator über eine feste Kandidatenliste. | `candidates`: Schriftdateien in Prioritätsreihenfolge; fehlende werden übersprungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SystemFontLocator forOs(HostOs os)` | Locator mit den üblichen Systemschriften eines Betriebssystems. | `os`: Betriebssystemfamilie | Locator | – |
| `static SystemFontLocator install()` | Registriert den Locator des laufenden Systems als `SystemGlyphSource`. | – | registrierter Locator | – |
| `Optional<Path> fontFor(int codepoint)` | – | `codepoint` | – | – |

## `SystemLocaleProbe`

```text
final class SystemLocaleProbe
```

Systemsprachen-Erkennung: ermittelt die bevorzugten Sprachen aus den OS-Einstellungen, `navigator.languages` bzw. der Android-`LocaleList` und mappt sie auf vorhandene Spielübersetzungen (`#5449`). Die Quelle ist über `Supplier` austauschbar; die Fabriken `desktop(Map, Locale)`, `browser(List)` und `android(List)` liefern Quellen je Plattform. Das Mapping `match(List, Set)` bevorzugt je Wunschsprache (in Rangfolge) den exakten Tag, dann dieselbe Sprache mit anderer Region und löst damit `de-AT` auf `de` auf. Zustandslos, thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SystemLocaleProbe(Supplier<List<String>> source)` | Erzeugt eine Erkennung. | `source`: liefert die bevorzugten Sprachen als BCP-47-Tags (wichtigste zuerst) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Supplier<List<String>> desktop(Map<String, String> env, Locale defaultLocale)` | Desktop-Quelle: POSIX-Variablen (`LANGUAGE`, `LC_ALL`, `LC_MESSAGES`, `LANG`), danach die JVM-Standardsprache (unter Windows/macOS aus den OS-Einstellungen gespeist). | `env`: Umgebungsvariablen<br>`defaultLocale`: JVM-Standardsprache | Quelle | – |
| `static Supplier<List<String>> browser(List<String> navigatorLanguages)` | Browser-Quelle (`navigator.languages`). | `navigatorLanguages`: Wert von `navigator.languages` | Quelle | – |
| `static Supplier<List<String>> android(List<String> localeList)` | Android-Quelle (`LocaleList.toLanguageTags()`, durch Komma getrennt). | `localeList`: Einträge der `LocaleList` | Quelle | – |
| `List<String> preferredLanguages()` | Bevorzugte Sprachen der Quelle. | – | normalisierte BCP-47-Tags, wichtigste zuerst | – |
| `Optional<String> select(Set<String> available)` | Wählt die Übersetzung für die bevorzugten Sprachen. | `available`: vorhandene Spielübersetzungen (Sprach-Tags, z. B. `de`, `en-GB`) | gewählte Übersetzung oder leer, wenn keine passt | – |
| `static Optional<String> match(List<String> preferred, Set<String> available)` | Mappt eine Rangfolge von Wunschsprachen auf vorhandene Übersetzungen. | `preferred`: Wunschsprachen, wichtigste zuerst<br>`available`: vorhandene Übersetzungen | erste passende Übersetzung (Groß-/Kleinschreibung der Quelle bleibt erhalten) oder leer | – |

## `SystemThemeProbe`

```text
final class SystemThemeProbe implements AutoCloseable
```

Liest den Hell-/Dunkelmodus des Betriebssystems und merkt sich Wechsel (`#5506`). Gelesen wird über die Bordwerkzeuge (`defaults`, `reg`, `gsettings`). `start(long)` fragt in einem Daemon-Thread ab; der Verbraucher holt Wechsel per `pollChange()` auf seinem eigenen Thread ab. Der erste gelesene Wert ist der Ausgangsstand und zählt nicht als Wechsel.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SystemThemeProbe(Supplier<Optional<SystemThemeProbe.Appearance>> reader)` | Erzeugt eine Probe über einen Leser. | `reader`: liefert das aktuelle Erscheinungsbild oder leer, wenn unbekannt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SystemThemeProbe system()` | Probe für das laufende Betriebssystem. | – | Probe | – |
| `static Optional<SystemThemeProbe.Appearance> read(HostOs os)` | Liest das Erscheinungsbild einmal. | `os`: Betriebssystemfamilie | Erscheinungsbild oder leer, wenn es nicht ermittelbar ist | – |
| `void start(long periodMillis)` | Startet die wiederholte Abfrage. | `periodMillis`: Abstand zwischen zwei Abfragen | – | – |
| `void refresh()` | Liest einmal und merkt einen Wechsel vor. | – | – | – |
| `Optional<SystemThemeProbe.Appearance> pollChange()` | Holt den jüngsten noch nicht abgeholten Wechsel. | – | neues Erscheinungsbild oder leer | – |
| `void close()` | – | – | – | – |

## `SystemThemeProbe.Appearance`

```text
static final enum SystemThemeProbe.Appearance
```

Erscheinungsbild des Betriebssystems.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LIGHT` | Hell. |
| `DARK` | Dunkel. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SystemThemeProbe.Appearance[] values()` | – | – | – | – |
| `static SystemThemeProbe.Appearance valueOf(String name)` | – | `name` | – | – |

## `SystemTrayController`

```text
final class SystemTrayController
```

Steuert das Tray-Symbol für Idle- und Hintergrundspiele (`#5573`). Die Klasse hält den Zustand (im Tray oder sichtbar) und das Schnellmenü. Das native Symbol liefert ein `Backend`. Dieses Projekt enthält kein Backend für Windows, Linux oder macOS; ohne eines bleibt das Ziel teilweise erfüllt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SystemTrayController(SystemTrayController.Backend backend, List<SystemTrayController.QuickMenuItem> quickMenu)` | Erzeugt den Controller. | `backend`: natives Backend<br>`quickMenu`: Schnellmenü in Anzeigereihenfolge | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void minimizeToTray(String tooltip)` | Minimiert in den Tray. Ein zweiter Aufruf ohne Wiederherstellung bleibt wirkungslos. | `tooltip`: Hinweistext des Symbols | – | – |
| `void restore()` | Stellt das Fenster wieder her und entfernt das Symbol. Ohne vorheriges Minimieren ohne Wirkung. | – | – | – |
| `boolean isInTray()` | Gibt an, ob das Spiel im Tray liegt. | – | `true` nach `minimizeToTray(String)` bis `restore()` | – |
| `boolean activate(String itemId)` | Führt einen Schnellmenü-Eintrag aus. | `itemId`: Kennung des Eintrags | `true`, wenn der Eintrag existiert und ausgeführt wurde | – |
| `List<SystemTrayController.QuickMenuItem> quickMenu()` | Liefert das Schnellmenü. | – | unveränderliche Liste der Einträge | – |

## `SystemTrayController.Backend`

```text
static interface SystemTrayController.Backend
```

Native Anbindung des Tray-Symbols.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void showIcon(String tooltip)` | Zeigt das Symbol mit Hinweistext. | `tooltip`: Hinweistext | – | – |
| `void hideIcon()` | Entfernt das Symbol. | – | – | – |

## `SystemTrayController.QuickMenuItem`

```text
static final record SystemTrayController.QuickMenuItem
```

Eintrag des Schnellmenüs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Kennung |
| `label` | `String` | Anzeigetext |
| `action` | `Runnable` | auszuführende Aktion |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `QuickMenuItem(String id, String label, Runnable action)` | Prüft die Felder. | `id`<br>`label`<br>`action` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `Runnable action()` | – | – | – | – |

## `TaskbarProgress`

```text
final class TaskbarProgress
```

Fortschrittsanzeige in der Taskleiste bzw. am Dock für lange Exporte und Builds (`#5457`). Der Fortschritt ist monoton: Werte werden auf 0 bis 1 geklammert, Rückschritte und `NaN` ignoriert. `finish()` und `fail()` entfernen die Anzeige. Die nativen Anbindungen (Windows `ITaskbarList3`, macOS `NSDockTile`) implementiert `ProgressSink`. Unter Wine/Proton wird die Senke nicht aufgerufen (`#5554`). Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TaskbarProgress(TaskbarProgress.ProgressSink sink)` | Erzeugt die Anzeige für eine native Senke. | `sink`: native Anzeige | – |
| `TaskbarProgress(TaskbarProgress.ProgressSink sink, boolean wine)` | Erzeugt die Anzeige mit vorgegebener Wine-Erkennung. | `sink`: native Anzeige<br>`wine`: `true` unter Wine oder Proton; dann bleibt die Senke unberührt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void begin()` | Beginnt eine Anzeige bei 0 %; eine laufende Anzeige wird neu gestartet. | – | – | – |
| `void update(double fraction)` | Meldet den Fortschritt. Ohne vorheriges `begin()` wird nichts angezeigt. | `fraction`: Anteil; Werte über 1 gelten als 1, Werte unter 0 als 0, `NaN` wird ignoriert | – | – |
| `void finish()` | Beendet die Anzeige nach erfolgreichem Vorgang. | – | – | – |
| `void fail()` | Beendet die Anzeige nach einem Fehler. | – | – | – |
| `double lastFraction()` | Zuletzt angezeigter Anteil seit dem letzten `begin()`. | – | Anteil zwischen 0 und 1 | – |

## `TaskbarProgress.ProgressSink`

```text
static interface TaskbarProgress.ProgressSink
```

Native Anzeige (Taskleiste oder Dock).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void show(double fraction)` | Zeigt den Fortschritt an. | `fraction`: Anteil zwischen 0 und 1 | – | – |
| `void clear()` | Entfernt die Anzeige. | – | – | – |

## `ThermalGovernor`

```text
final class ThermalGovernor
```

Thermik-Regler (`#5473`): senkt Auflösung und Bildrate, bevor das Betriebssystem drosselt. Eingang sind Abtastwerte in einer gemeinsamen Stufe `Level`. Android liefert den Headroom (`getThermalHeadroom`, `1.0` = Drosselung), iOS den `thermalState`. Beide werden in `fromAndroidHeadroom(double)` und `fromIosThermalState(int)` übersetzt. Ein Anstieg wirkt sofort, eine Abkühlung erst nach `COOL_SAMPLES_TO_STEP_DOWN` aufeinanderfolgenden kühleren Abtastwerten (Hysterese). Unbekannte Abtastwerte (Headroom `NaN`) ändern den Zustand nicht. Nicht belegt: Die Abnahme verlangt 30 Minuten Dauerlauf auf realer Hardware. Die Klasse ist die pure-Java-Logik. Die Anbindung an `getThermalHeadroom` und `thermalState` auf echten Geräten fehlt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `COOL_SAMPLES_TO_STEP_DOWN` | `int` | `3` | Anzahl kühlerer Abtastwerte in Folge, bevor die Stufe sinkt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ThermalGovernor()` | Erzeugt den Regler im Zustand `Level#NOMINAL`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<ThermalGovernor.Level> fromAndroidHeadroom(double headroom)` | Übersetzt den Android-Headroom in eine Stufe. | `headroom`: Headroom aus `getThermalHeadroom`; `NaN` bedeutet unbekannt | Stufe oder leer, wenn der Wert unbekannt ist | – |
| `static ThermalGovernor.Level fromIosThermalState(int thermalState)` | Übersetzt den iOS-`ProcessInfo.ThermalState` (0 nominal, 1 fair, 2 serious, 3 critical) in eine Stufe. | `thermalState`: Rohwert des Zustands | Stufe | `IllegalArgumentException`: bei unbekanntem Rohwert |
| `ThermalGovernor.Decision update(Optional<ThermalGovernor.Level> sample)` | Verarbeitet einen Abtastwert und liefert die aktuelle Vorgabe. | `sample`: gemessene Stufe; leer bedeutet unbekannt und lässt den Zustand unverändert | Vorgabe für Auflösung und Bildrate | – |
| `ThermalGovernor.Level level()` | Aktuelle Stufe ohne neuen Abtastwert. | – | Stufe | – |

## `ThermalGovernor.Decision`

```text
static final record ThermalGovernor.Decision
```

Vorgabe für den Renderer.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `level` | `ThermalGovernor.Level` | angewendete Stufe |
| `resolutionScale` | `float` | Skalierung der Renderauflösung zwischen `0.0` und `1.0` |
| `targetFps` | `int` | angeforderte Bildrate |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Decision(ThermalGovernor.Level level, float resolutionScale, int targetFps)` | – | `level`<br>`resolutionScale`<br>`targetFps` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ThermalGovernor.Level level()` | – | – | – | – |
| `float resolutionScale()` | – | – | – | – |
| `int targetFps()` | – | – | – | – |

## `ThermalGovernor.Level`

```text
static final enum ThermalGovernor.Level
```

Gemeinsame Thermikstufe, aufsteigend nach Schwere.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NOMINAL` | Keine Maßnahmen nötig. |
| `ELEVATED` | Leichte Absenkung der Auflösung. |
| `HOT` | Stärkere Absenkung von Auflösung und Bildrate. |
| `CRITICAL` | Drosselung steht unmittelbar bevor. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ThermalGovernor.Level[] values()` | – | – | – | – |
| `static ThermalGovernor.Level valueOf(String name)` | – | `name` | – | – |

## `TilingWindowManagerProfile`

```text
final class TilingWindowManagerProfile
```

Anpassungen für Kachel-Fenstermanager (i3, Sway) mit Mindestgrößen und Fokusverhalten (`#5590`). Der Manager wird über die Umgebungsvariablen `SWAYSOCK` bzw. `I3SOCK` erkannt. Die Werte sind Startwerte; sie sind nicht gegen eine laufende Sway- oder i3-Sitzung gemessen. Nicht belegt: der Abnahmefall (zwei Studio-Fenster unter Sway) braucht eine echte Sway-Sitzung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SWAY` | `TilingWindowManagerProfile.Profile` | – | Profil für Sway. |
| `I3` | `TilingWindowManagerProfile.Profile` | – | Profil für i3. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<TilingWindowManagerProfile.Profile> detect(Map<String, String> env)` | Erkennt den laufenden Kachel-Fenstermanager anhand der Umgebung. | `env`: Umgebungsvariablen, z. B. `System.getenv()` | passendes Profil oder leer bei anderen Umgebungen | – |

## `TilingWindowManagerProfile.Profile`

```text
static final record TilingWindowManagerProfile.Profile
```

Anpassungen für einen Fenstermanager.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name des Managers |
| `minWindowWidth` | `int` | kleinste Fensterbreite in Pixeln |
| `minWindowHeight` | `int` | kleinste Fensterhöhe in Pixeln |
| `focusFollowsMouse` | `boolean` | `true`, wenn der Fokus dem Mauszeiger folgt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Profile(String name, int minWindowWidth, int minWindowHeight, boolean focusFollowsMouse)` | – | `name`<br>`minWindowWidth`<br>`minWindowHeight`<br>`focusFollowsMouse` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int clampWidth(int width)` | Begrenzt eine gewünschte Breite auf die Mindestbreite. | `width`: gewünschte Breite | Breite, mindestens `minWindowWidth()` | – |
| `int clampHeight(int height)` | Begrenzt eine gewünschte Höhe auf die Mindesthöhe. | `height`: gewünschte Höhe | Höhe, mindestens `minWindowHeight()` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int minWindowWidth()` | – | – | – | – |
| `int minWindowHeight()` | – | – | – | – |
| `boolean focusFollowsMouse()` | – | – | – | – |

## `UrlLauncher`

```text
final class UrlLauncher
```

Öffnet externe Links nach Whitelist-Prüfung im Standardbrowser (`#5505`). Ohne `java.awt.Desktop`: gestartet wird `open`, `xdg-open` bzw. `rundll32 url.dll,FileProtocolHandler` mit Argumentliste (keine Shell).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_SCHEMES` | `Set<String>` | – | Standard-Whitelist. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UrlLauncher(HostOs os, Set<String> allowedSchemes, UrlLauncher.CommandStarter starter)` | Erzeugt einen Öffner. | `os`: Betriebssystemfamilie<br>`allowedSchemes`: erlaubte Schemata in Kleinbuchstaben<br>`starter`: Prozessstarter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UrlLauncher system()` | Öffner des laufenden Systems mit `DEFAULT_SCHEMES`. | – | Öffner | – |
| `boolean open(String url)` | Öffnet eine freigegebene URL. | `url`: absolute URL mit Host | `false`, wenn das System keinen Öffner hat oder dessen Start misslingt | `SecurityException`: wenn die URL ungültig ist, keinen Host hat oder ihr Schema nicht freigegeben ist |
| `URI validate(String url)` | Prüft eine URL gegen die Whitelist, ohne sie zu öffnen (`#5505`; nutzt auch der Web-Build). | `url`: absolute URL mit Host | geprüfte URI | `SecurityException`: wenn die URL leer, ungültig, ohne Host oder ihr Schema nicht freigegeben ist |

## `UrlLauncher.CommandStarter`

```text
static interface UrlLauncher.CommandStarter
```

Startet ein Kommando.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void start(List<String> command)` | Startet den Prozess. | `command`: Programm und Argumente | – | `IOException`: wenn der Start misslingt |

## `UserDirs`

```text
final record UserDirs
```

Benutzerverzeichnis-Auflöser für Spielstände, Konfiguration, Cache und Zustandsdaten (`#5434`). Folgt je Betriebssystem den Konventionen: • Linux/BSD: XDG Base Directory Specification (`XDG_DATA_HOME`, `XDG_CONFIG_HOME`, `XDG_CACHE_HOME`, `XDG_STATE_HOME`); nicht gesetzte, leere oder relative Werte werden gemäß Spezifikation ignoriert und durch `~/.local/share`, `~/.config`, `~/.cache` bzw. `~/.local/state` ersetzt. • Windows: `%APPDATA%` für Daten und Konfiguration, `%LOCALAPPDATA%` für Cache und Zustand. • macOS: `~/Library/Application Support`, `~/Library/Preferences` und `~/Library/Caches`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `dataDir` | `Path` | persistente Nutzerdaten |
| `configDir` | `Path` | Konfiguration |
| `cacheDir` | `Path` | verwerfbarer Cache |
| `stateDir` | `Path` | Laufzeitzustand (Logs, zuletzt geöffnet) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SAVES_FOLDER` | `String` | `"saves"` | Unterordner der Spielstände innerhalb von `dataDir()`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UserDirs(Path dataDir, Path configDir, Path cacheDir, Path stateDir)` | – | `dataDir`<br>`configDir`<br>`cacheDir`<br>`stateDir` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static UserDirs resolve(String osName, String userHome, Map<String, String> env, String appId)` | Löst die Verzeichnisse für ein Betriebssystem auf. | `osName`: Wert von `os.name`<br>`userHome`: Wert von `user.home`<br>`env`: Umgebungsvariablen<br>`appId`: Anwendungskennung (Verzeichnisname) | aufgelöste Verzeichnisse | – |
| `static UserDirs current(String appId)` | Löst die Verzeichnisse für den laufenden Prozess auf. | `appId`: Anwendungskennung | aufgelöste Verzeichnisse | – |
| `Path saveDir()` | Verzeichnis der Spielstände. | – | `dataDir/saves` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path dataDir()` | – | – | – | – |
| `Path configDir()` | – | – | – | – |
| `Path cacheDir()` | – | – | – | – |
| `Path stateDir()` | – | – | – | – |

## `VehicleStateSource`

```text
interface VehicleStateSource
```

Quelle des Fahrzustands (`#5605`). Unter Android Automotive wäre das eine Brücke zu `CarUxRestrictionsManager`; in diesem Stand gibt es nur `SimulatedVehicle`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void listen(Consumer<DrivingState> listener)` | Registriert einen Beobachter; er erhält sofort den aktuellen Zustand. | `listener`: Beobachter | – | – |

## `VrrFrameLimit`

```text
final class VrrFrameLimit
```

Bildratengrenze für Displays mit variabler Bildwiederholrate (`#5538`, G-Sync, FreeSync, Adaptive-Sync). Auf einem adaptiven Display liegt die Grenze drei Hz unter der Maximalrate, damit das Display innerhalb seines Synchronisationsbereichs bleibt. Feste Displays und unbekannte Fähigkeiten erhalten die volle Maximalrate. Nicht belegt: Die Abnahme verlangt die automatische Erkennung auf einem echten VRR-Monitor. Diese Klasse berechnet die Grenze aus einer übergebenen Fähigkeit. Die Erkennung selbst fehlt; sie muss vom Plattform-Backend kommen und ist auf Hardware zu prüfen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VRR_MARGIN_HZ` | `float` | `3.0` | Abstand unter der Maximalrate, den adaptive Displays verlangen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static float limitHz(float maxRefreshHz, VrrFrameLimit.Sync sync)` | Liefert die Bildratengrenze für ein Display. | `maxRefreshHz`: Maximalrate des Displays in Hz, positiv<br>`sync`: Synchronisationsfähigkeit | `maxRefreshHz - 3` bei `Sync#ADAPTIVE`, sonst `maxRefreshHz`; Raten bis drei Hz bleiben unverändert | – |

## `VrrFrameLimit.Sync`

```text
static final enum VrrFrameLimit.Sync
```

Synchronisationsfähigkeit eines Displays.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ADAPTIVE` | G-Sync, FreeSync oder Adaptive-Sync. |
| `FIXED` | Feste Bildwiederholrate. |
| `UNKNOWN` | Fähigkeit nicht ermittelt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static VrrFrameLimit.Sync[] values()` | – | – | – | – |
| `static VrrFrameLimit.Sync valueOf(String name)` | – | `name` | – | – |

## `WasmHeapMonitor`

```text
final class WasmHeapMonitor
```

Beobachtet das lineare Speicherwachstum des WASM-Builds und räumt Caches, bevor das Browserlimit erreicht wird (`#5468`). Der Adapter meldet nach jedem Wachstum `onHeapSize(long)` (Bytes). Überschreitet die Größe `highWater × Limit`, werden die registrierten `EvictableCache` in Registrierreihenfolge (billigste zuerst) geleert, bis `lowWater × Limit` erreicht ist oder keine Cache-Daten mehr existieren. Jede Räumung wird als Meldung abgesetzt. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WasmHeapMonitor(long limitBytes, double highWater, double lowWater, Consumer<String> messages)` | Erzeugt den Monitor. | `limitBytes`: Browserlimit des Heaps<br>`highWater`: Anteil, ab dem geräumt wird (0 bis 1)<br>`lowWater`: Anteil, auf den geräumt wird (kleiner highWater)<br>`messages`: Meldesenke | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(WasmHeapMonitor.EvictableCache cache)` | Registriert einen Cache. | `cache`: Cache | – | – |
| `WasmHeapMonitor.Report onHeapSize(long heapBytes)` | Wertet eine Heap-Größe aus. | `heapBytes`: aktuelle Heap-Größe | Ergebnis | – |

## `WasmHeapMonitor.EvictableCache`

```text
static interface WasmHeapMonitor.EvictableCache
```

Räumbarer Cache.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Name für die Meldung. | – | Name | – |
| `long sizeBytes()` | Aktuell belegte Bytes. | – | Bytes | – |
| `long evict(long bytes)` | Gibt höchstens `bytes` frei. | `bytes`: gewünschte Freigabe | tatsächlich freigegebene Bytes | – |

## `WasmHeapMonitor.Report`

```text
static final record WasmHeapMonitor.Report
```

Ergebnis einer Auswertung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `heapBytes` | `long` | gemeldete Größe |
| `freedBytes` | `long` | geräumte Bytes |
| `evicted` | `boolean` | `true`, wenn geräumt wurde |
| `stillAbove` | `boolean` | `true`, wenn trotz Räumung über dem Hochwasserstand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(long heapBytes, long freedBytes, boolean evicted, boolean stillAbove)` | – | `heapBytes`<br>`freedBytes`<br>`evicted`<br>`stillAbove` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long heapBytes()` | – | – | – | – |
| `long freedBytes()` | – | – | – | – |
| `boolean evicted()` | – | – | – | – |
| `boolean stillAbove()` | – | – | – | – |

## `WaylandRegistryProbe`

```text
final class WaylandRegistryProbe implements GlfwPlatformSelector.WaylandProbe
```

Fragt einen Wayland-Compositor in reinem Java nach seinen globalen Protokollen (`#5431`). Verbindet sich mit dem Unix-Domain-Socket, sendet `wl_display.get_registry` und `wl_display.sync` und liest die `wl_registry.global`-Ereignisse bis zum `wl_callback.done`. Das Wire-Format ist Wayland-Standard: Header aus Objekt-ID und `(Größe << 16) | Opcode` in nativer Byte-Reihenfolge, Strings mit Länge inklusive NUL und auf 4 Byte aufgefüllt. Zustandslos, thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WaylandRegistryProbe()` | Erzeugt die Abfrage. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Set<String> globals(Path socket)` | – | `socket` | – | `IOException` |

## `WebHostBridge`

```text
final class WebHostBridge
```

`postMessage`-Protokoll zwischen Spiel und einbettender Webseite (`#5556`). Die Webseite sendet `{type: "kagayaki:command", command: "subscribe" | "pause" | "resume"}`. Abonnenten erhalten `{type: "kagayaki:event", event: "chapterStarted", chapter: …}` sowie `paused` und `resumed`. Nur ausdrücklich erlaubte Ursprünge werden beachtet; es gibt keinen Platzhalter `*`. Die Browser-Anbindung implementiert `Transport`. Nicht thread-sicher (Browser-Hauptthread).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `COMMAND_TYPE` | `String` | `"kagayaki:command"` | Nachrichtentyp der Befehle. |
| `EVENT_TYPE` | `String` | `"kagayaki:event"` | Nachrichtentyp der Ereignisse. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WebHostBridge(Set<String> allowedOrigins, WebHostBridge.Transport transport, Consumer<Boolean> pause)` | Erzeugt die Brücke. | `allowedOrigins`: erlaubte Ursprünge der einbettenden Seite, z. B. `https://example.org`<br>`transport`: Sendeseite<br>`pause`: pausiert (`true`) oder setzt das Spiel fort (`false`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean receive(String origin, Map<String, String> message)` | Verarbeitet eine eingehende `message`-Nachricht. | `origin`: Ursprung des Absenders (`MessageEvent.origin`)<br>`message`: flaches Nachrichtenobjekt | `true`, wenn ein Befehl ausgeführt wurde | – |
| `void chapterStarted(String chapter)` | Meldet den Kapitelbeginn an alle Abonnenten. | `chapter`: Kapitelkennung | – | – |

## `WebHostBridge.Transport`

```text
static interface WebHostBridge.Transport
```

Sendeseite der Brücke (`window.parent.postMessage`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void post(Map<String, String> message, String targetOrigin)` | Sendet eine Nachricht. | `message`: flaches Nachrichtenobjekt<br>`targetOrigin`: Ziel-Ursprung | – | – |

## `WebPlatformServices`

```text
final class WebPlatformServices extends AbstractPlatformServices
```

Web-Backend (WebAssembly im Browser) der `PlatformServices` (`#5422`). `res://` wird per HTTP-Fetch relativ zur Spiel-URL geladen, `user://` und `cache://` liegen im Speicher (Stellvertreter für IndexedDB/OPFS, daher kein persistenter Schreibzugriff). Ohne Cross-Origin-Isolation gibt es keine Threads: Aufgaben laufen kooperativ. Den Takt gibt `requestAnimationFrame` über den `HostCallbackFrameDriver` vor.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WebPlatformServices(VfsSource resources)` | Erzeugt das Backend. | `resources`: Ressourcenquelle (typisch `HttpVfsSource`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WebPlatformServices forSandbox(Path root)` | Backend, dessen HTTP-Quelle aus `root/res` bedient wird (simulierter Webserver für Tests und Vorschau ohne Netzwerk). | `root`: Sandbox-Wurzel | Backend | – |
| `PlatformKind kind()` | – | – | – | – |
| `FrameDriver newFrameDriver()` | – | – | – | – |

## `WindowAspectFit`

```text
final class WindowAspectFit
```

Verzerrungsfreie Einpassung der Entwurfsfläche in ein frei skalierbares iPadOS-Fenster (`#5530`). Die Entwurfsfläche (Standard 1920×1080) wird mit einheitlichem Faktor skaliert und zentriert, bis sie das Fenster ausfüllt. Die Seitenverhältnisse von Entwurf und Viewport stimmen dadurch bis auf Rundung überein. Bei jeder Größenänderung im Stage Manager genügt ein neuer Aufruf, ein Neustart der Engine ist nicht nötig. Nicht belegt: Die Abnahme verlangt flüssiges Rendern im Stage Manager auf einem iPad. Diese Klasse berechnet nur die Anordnung, das Messen auf dem Gerät fehlt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DESIGN_WIDTH` | `int` | `1920` | Standard-Entwurfsbreite. |
| `DESIGN_HEIGHT` | `int` | `1080` | Standard-Entwurfshöhe. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static WindowAspectFit.Viewport fit(int windowWidth, int windowHeight, int designWidth, int designHeight)` | Berechnet den zentrierten, verzerrungsfreien Viewport. | `windowWidth`: Fensterbreite, positiv<br>`windowHeight`: Fensterhöhe, positiv<br>`designWidth`: Entwurfsbreite, positiv<br>`designHeight`: Entwurfshöhe, positiv | Viewport | `IllegalArgumentException`: bei nicht positiver Größe |
| `static double aspectDistortion(WindowAspectFit.Viewport viewport, int designWidth, int designHeight)` | Liefert die relative Abweichung des Viewport-Seitenverhältnisses vom Entwurf. | `viewport`: Viewport<br>`designWidth`: Entwurfsbreite, positiv<br>`designHeight`: Entwurfshöhe, positiv | relative Abweichung, 0 bei unverzerrter Darstellung | – |

## `WindowAspectFit.Viewport`

```text
static final record WindowAspectFit.Viewport
```

Viewport innerhalb des Fensters.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | linke Kante |
| `y` | `int` | obere Kante |
| `width` | `int` | Breite |
| `height` | `int` | Höhe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Viewport(int x, int y, int width, int height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `WindowPlacement`

```text
final record WindowPlacement
```

Gespeicherte Position, Größe und Monitor eines Fensters (`#5460`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `windowId` | `String` | stabile Fensterkennung (z. B. `studio` oder `game`) |
| `monitorName` | `String` | Name des Monitors zum Speicherzeitpunkt |
| `x` | `int` | linke Kante in Bildschirmkoordinaten |
| `y` | `int` | obere Kante in Bildschirmkoordinaten |
| `width` | `int` | Breite, muss größer als 0 sein |
| `height` | `int` | Höhe, muss größer als 0 sein |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WindowPlacement(String windowId, String monitorName, int x, int y, int width, int height)` | Prüft die Größe. | `windowId`<br>`monitorName`<br>`x`<br>`y`<br>`width`<br>`height` | `IllegalArgumentException`: wenn Breite oder Höhe nicht positiv sind |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String windowId()` | – | – | – | – |
| `String monitorName()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `WindowPlacementStore`

```text
final class WindowPlacementStore
```

Merkt sich Position, Größe und Monitor der Studio-Fenster und korrigiert sie, wenn der Monitor fehlt (`#5460`). Die Datei ist JSON (Gson) und enthält eine Zuordnung von Fensterkennung zu `WindowPlacement`. Eine unlesbare Datei gilt als leer, damit der Start nicht scheitert. `resolve` liefert eine sichtbare Platzierung: bleibt sie auf dem gespeicherten oder einem anderen Monitor sichtbar, bleibt sie unverändert, sonst wird sie auf dem Hauptmonitor (Index 0) zentriert. Immer wird auf die Monitorgröße begrenzt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WindowPlacementStore(Path file)` | Erzeugt den Speicher. | `file`: JSON-Datei der Platzierungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void save(Map<String, WindowPlacement> placements)` | Schreibt alle Platzierungen. | `placements`: Zuordnung von Fensterkennung zu Platzierung | – | `IOException`: wenn die Datei nicht geschrieben werden kann |
| `Map<String, WindowPlacement> load()` | Liest die Platzierungen. Fehlt die Datei oder ist sie unlesbar, wird eine leere Zuordnung geliefert. | – | Zuordnung von Fensterkennung zu Platzierung | `IOException`: wenn die Datei existiert, aber nicht gelesen werden kann |
| `static WindowPlacement resolve(WindowPlacement stored, List<DisplayBackend.Monitor> monitors)` | Liefert eine auf einem vorhandenen Monitor sichtbare Platzierung. | `stored`: gespeicherte Platzierung<br>`monitors`: aktuell angeschlossene Monitore; Index 0 ist der Hauptmonitor | Platzierung, die vollständig auf einem Monitor liegt | `IllegalArgumentException`: wenn keine Monitore übergeben werden |
| `static Map<String, WindowPlacement> resolveAll(Map<String, WindowPlacement> stored, List<DisplayBackend.Monitor> monitors)` | Löst alle gespeicherten Fensterplatzierungen gegen die aktuell angeschlossenen Monitore auf. | `stored`: gespeicherte Platzierungen je Fensterkennung<br>`monitors`: aktuell angeschlossene Monitore; Index 0 ist der Hauptmonitor | unveränderliche Zuordnung sichtbarer Platzierungen in Eingabereihenfolge | `IllegalArgumentException`: wenn keine Monitore übergeben werden |

## `WindowsJumpList`

```text
final class WindowsJumpList
```

Modell der Windows-Sprungliste „Weiterlesen“ (`#5574`): die drei letzten Spielstände als Einträge. Diese Klasse erzeugt nur die Einträge. Das Eintragen in die Taskleiste (`ICustomDestinationList`) braucht eine native Windows-Anbindung, die in dieser Umgebung nicht vorhanden ist.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CATEGORY` | `String` | `"Weiterlesen"` | Kategorie-Name der Sprungliste. |
| `MAX_ENTRIES` | `int` | `3` | Maximale Anzahl Einträge. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<WindowsJumpList.Entry> recentEntries(Collection<ResumePoint> points)` | Liefert die drei neuesten Spielstände, neueste zuerst. | `points`: Spielstände | höchstens `MAX_ENTRIES` Einträge | – |

## `WindowsJumpList.Entry`

```text
static final record WindowsJumpList.Entry
```

Ein Eintrag der Sprungliste.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `title` | `String` | Anzeigetitel |
| `link` | `URI` | Deep-Link, der beim Anklicken geöffnet wird |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String title, URI link)` | – | `title`<br>`link` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String title()` | – | – | – | – |
| `URI link()` | – | – | – | – |

## `WindowsLongPath`

```text
final class WindowsLongPath
```

Normalisiert Windows-Pfade für Aufrufe, die kein automatisches Langpfad-Handling kennen (`#5432`). Win32 begrenzt Pfade ohne Präfix auf `MAX_PATH` = 260 Zeichen inklusive abschließender NUL. Ab `{@value #PREFIX_THRESHOLD}` Zeichen setzt `toExtended(String)` das `\\?\`-Präfix (UNC: `\\?\UNC\server\share`). Weil `\\?\` die Win32-Normalisierung abschaltet, werden vorher Schrägstriche vereinheitlicht sowie `.`, `..` und doppelte Trenner aufgelöst. Unicode (Japanisch, Emoji als Surrogatpaare) bleibt Zeichen für Zeichen erhalten — es wird nur die Trennerstruktur umgeschrieben. Java-NIO setzt das Präfix für eigene Dateizugriffe meist selbst; wichtig ist die Normalisierung für native Verbraucher (STB, OpenAL-Loader, Kindprozesse). Zustandslos, thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PREFIX_THRESHOLD` | `int` | `260` | Ab dieser Länge (in `char`) wird das Präfix gesetzt. |
| `EXTENDED_PREFIX` | `String` | `"\\?\"` | Erweitertes Präfix. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path forIo(Path path)` | Liefert den Pfad für native/E-A-Aufrufe: unter Windows mit Präfix bei langen Pfaden, sonst unverändert. | `path`: Pfad | Pfad für E/A | – |
| `static String toExtended(String path)` | Wandelt einen absoluten Windows-Pfad bei Länge ab `{@value #PREFIX_THRESHOLD}` in die `\\?\`-Form um; kürzere, relative und bereits erweiterte Pfade bleiben unverändert. | `path`: Pfadtext (`C:\…`, `C:/…` oder `\\server\share\…`) | Pfadtext für Win32 | – |

## `WineRuntime`

```text
final class WineRuntime
```

Erkennt, ob der Windows-Build unter Wine oder Proton läuft (`#5554`). Unter Wine sind manche DWM- und Taskleistenfunktionen nicht implementiert; `DarkTitleBar` und `TaskbarProgress` rufen sie dann nicht auf.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean detect(HostOs os, Map<String, String> env, BooleanSupplier ntdllExportsWine)` | Prüft die Merkmale. Außerhalb von Windows ist das Ergebnis immer `false`. | `os`: Betriebssystem, das die JVM meldet<br>`env`: Umgebungsvariablen<br>`ntdllExportsWine`: liefert, ob `ntdll.dll` das Symbol `wine_get_version` exportiert | `true` unter Wine oder Proton | – |
| `static boolean isCurrentProcess()` | Prüft den laufenden Prozess. | – | `true` unter Wine oder Proton | – |

## `WorkerPlatformThreads`

```text
final class WorkerPlatformThreads implements PlatformThreads
```

`PlatformThreads` mit einem festen Pool von Daemon-Plattform-Threads (`#5422`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WorkerPlatformThreads(int workers, String namePrefix)` | Erzeugt den Pool. | `workers`: Anzahl Worker (mindestens 1)<br>`namePrefix`: Präfix der Thread-Namen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean supportsBackgroundThreads()` | – | – | – | – |
| `int workerCount()` | – | – | – | – |
| `<T> CompletableFuture<T> submit(Callable<T> task)` | – | `task` | – | – |
| `int runPending()` | – | – | – | – |
| `void close()` | – | – | – | – |
