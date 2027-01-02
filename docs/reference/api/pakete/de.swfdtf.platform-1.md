# `de.swfdtf.platform`: AbstractPlatformServices bis GlfwPointerBridge

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `AbstractPlatformServices`

```text
abstract class AbstractPlatformServices implements PlatformServices
```

Gemeinsame Basis der mitgelieferten `PlatformServices`-Backends (`#5422`): hält die Dienste, die die jeweilige Unterklasse plattformspezifisch zusammenstellt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final VirtualFileSystem fileSystem()` | – | – | – | – |
| `final PlatformWindow window()` | – | – | – | – |
| `final MonotonicClock clock()` | – | – | – | – |
| `final PlatformThreads threads()` | – | – | – | – |
| `final PlatformClipboard clipboard()` | – | – | – | – |
| `final PlatformCapabilities capabilities()` | – | – | – | – |
| `final RenderDevice renderDevice()` | – | – | – | – |
| `void close()` | – | – | – | – |

## `AchievementRemote`

```text
interface AchievementRemote
```

Entfernter Erfolgsdienst einer Plattform, z. B. Steam, Game Center oder Google Play Games (`#5495`). Die Schnittstelle ist bewusst klein: sie fragt den Zustand einer Kennung ab, damit `PlatformAchievementService` Meldungen idempotent wiederholen kann, ohne doppelt zu melden.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Anzeigename des Dienstes. | – | Name, nicht leer | – |
| `boolean isReachable()` | Ob der Dienst gerade erreichbar ist. | – | `true` bei bestehender Verbindung | – |
| `boolean isUnlocked(String achievementId)` | Ob der Dienst die Kennung bereits als freigeschaltet führt. | `achievementId`: Erfolgskennung | `true`, wenn bereits gemeldet | – |
| `void unlock(String achievementId)` | Meldet eine Freischaltung an den Dienst. | `achievementId`: Erfolgskennung | – | `IllegalStateException`: wenn der Dienst nicht erreichbar ist |

## `AndroidBackupRules`

```text
final class AndroidBackupRules
```

Erzeugt die Auto-Backup-Regeln für den Spielstandspeicher (`#5471`): `backup_rules.xml` (`fullBackupContent`, Android bis 11) und `data_extraction_rules.xml` (Android 12+). Gesichert wird ausschließlich das Spielstandverzeichnis `{@value ScopedSaveStore#SAVES_DIR}` im App-Speicher (`domain="file"`); Caches und alle übrigen Dateien bleiben außen vor. Die Regeln gelten für Cloud-Backup und Gerät-zu-Gerät-Übertragung gleichermaßen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> includedFilePaths()` | Pfade (Domäne `file`), die im Backup enthalten sind. | – | Pfade relativ zum App-Dateiverzeichnis | – |
| `static String fullBackupContentXml()` | Inhalt von `res/xml/backup_rules.xml`. | – | XML | – |
| `static String dataExtractionRulesXml()` | Inhalt von `res/xml/data_extraction_rules.xml`. | – | XML | – |

## `AndroidPlatformServices`

```text
final class AndroidPlatformServices extends AbstractPlatformServices
```

Android-Backend der `PlatformServices` (`#5422`). `res://` aus den APK-Assets, `user://` unter `Context.getFilesDir()`, `cache://` unter `Context.getCacheDir()`; GLES 3, kein Cursor, Takt durch `Choreographer`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AndroidPlatformServices(VfsSource resources, VfsPlatformPaths paths)` | Erzeugt das Backend. | `resources`: Ressourcenquelle für `res://`<br>`paths`: Sandbox-Orte für `user://` und `cache://` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AndroidPlatformServices forSandbox(Path root)` | Backend in einer Sandbox: `res/` als Ressourcen, `files` und `cache` unterhalb von `root`. | `root`: Sandbox-Wurzel | Backend | – |
| `PlatformKind kind()` | – | – | – | – |
| `FrameDriver newFrameDriver()` | – | – | – | – |

## `ArmBoardProfile`

```text
final class ArmBoardProfile
```

Qualitätsprofil für Linux-ARM64-Einplatinenrechner wie den Raspberry Pi 5 (`#5533`). Wählt anhand der Plattformkennung und der GL-Versionszeichenkette, ob Mesa einen OpenGL-ES-3.1-Kontext liefert. Mit GLES 3.1 gilt das Dialogprofil mit 60 Hz und voller Renderskalierung; ohne GLES 3.1 fällt das Profil auf 30 Hz und 0,67 Renderskalierung zurück. Andere Plattformen erhalten kein Profil. Nicht belegt: Die Abnahme verlangt 60 FPS im Dialogbetrieb auf einem echten Raspberry Pi 5. Diese Klasse prüft nur die Auswahl aus Kennung und Versionszeichenkette, nicht die gemessene Bildrate.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PLATFORM_ID` | `String` | `"linux-arm64"` | Plattformkennung, unter der Einplatinenrechner laufen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<ArmBoardProfile.Quality> select(String platformId, String glVersionString)` | Wählt das Qualitätsprofil für einen Einplatinenrechner. | `platformId`: Plattformkennung, z. B. `linux-arm64`<br>`glVersionString`: Wert von `GL_VERSION`, z. B. `OpenGL ES 3.1 Mesa 24.2`; `null` gilt als unbekannt | Profil, oder leer, wenn die Plattform kein Einplatinenrechner ist | – |

## `ArmBoardProfile.Quality`

```text
static final record ArmBoardProfile.Quality
```

Qualitätsvorgabe für einen Einplatinenrechner.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `targetFps` | `int` | Ziel-Bildrate im Dialogbetrieb |
| `renderScale` | `float` | Renderskalierung (1,0 = volle Auflösung) |
| `gles31` | `boolean` | `true`, wenn der Kontext OpenGL ES 3.1 meldet |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Quality(int targetFps, float renderScale, boolean gles31)` | – | `targetFps`<br>`renderScale`<br>`gles31` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int targetFps()` | – | – | – | – |
| `float renderScale()` | – | – | – | – |
| `boolean gles31()` | – | – | – | – |

## `AudioSessionPolicy`

```text
final class AudioSessionPolicy
```

Konfigurierbare iOS-Audiositzungs-Kategorie (`#5475`). Die Kategorie wird aus den wirksamen Plattformwerten gelesen (Schlüssel `{@value #CONFIG_KEY}`, Werte `ambient` oder `playback`; Standard `playback`). Nach iOS-Regel verstummt nur die Kategorie `Category#AMBIENT` beim Umlegen des Stummschalters, `Category#PLAYBACK` spielt weiter. Nicht belegt: Die Abnahme verlangt, dass Musik auf einem echten iPhone beim Umlegen des Schalters verstummt. Die Konfiguration landet über `tools.IosProjectGenerator` in der iOS-Hülle (`AVAudioSession` und `navigator.audioSession`); ein Testgerät mit Stummschalter fehlt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CONFIG_KEY` | `String` | `"audio_session"` | Konfigurationsschlüssel im Abschnitt `[platform.ios]` bzw. in den Basiswerten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AudioSessionPolicy.Category fromConfig(Map<String, String> effective)` | Liest die Kategorie aus den wirksamen Plattformwerten. | `effective`: wirksame Plattformwerte, z. B. das Ergebnis von `core.PlatformConfigMerger` | Kategorie, Standard `Category#PLAYBACK` | `IllegalArgumentException`: bei unbekanntem Wert |
| `static boolean musicAudible(AudioSessionPolicy.Category category, boolean muteSwitchOn)` | Ob die Musik bei gegebener Kategorie und Schalterstellung hörbar bleibt. | `category`: Kategorie der Audiositzung<br>`muteSwitchOn`: `true`, wenn der Stummschalter umgelegt ist | `false`, wenn die Ambient-Kategorie den Stummschalter respektiert | – |

## `AudioSessionPolicy.Category`

```text
static final enum AudioSessionPolicy.Category
```

Audiositzungs-Kategorie von `AVAudioSession`.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AMBIENT` | Respektiert den Stummschalter; mischt sich mit fremder Audioausgabe. |
| `PLAYBACK` | Ignoriert den Stummschalter; für Spielmusik mit eigener Audioausgabe. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AudioSessionPolicy.Category[] values()` | – | – | – | – |
| `static AudioSessionPolicy.Category valueOf(String name)` | – | `name` | – | – |

## `AudioUnlockGate`

```text
final class AudioUnlockGate
```

Audio-Freigabe-Schranke: zeigt „Zum Starten klicken“, bis eine Nutzergeste den `AudioContext` gemäß Autoplay-Richtlinie entsperrt (`#5465`). Audio-Starts vor der Freigabe (`whenUnlocked(Runnable)`) werden gemerkt und unmittelbar nach der ersten erfolgreichen Geste in der Aufrufreihenfolge ausgeführt — im selben Aufruf von `onUserGesture()`, also ohne Zwischenframe. Schlägt `AudioContextHandle#resume()` fehl, bleibt die Schranke geschlossen und der Bildschirm sichtbar. Nicht thread-sicher; Aufruf aus dem Ereignis-Thread.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `PROMPT_TEXT` | `String` | `"Zum Starten klicken"` | Beschriftung des Wartebildschirms. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AudioUnlockGate(AudioUnlockGate.AudioContextHandle context)` | Erzeugt die Schranke. | `context`: `AudioContext`-Zugriff | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean promptVisible()` | Gibt an, ob der Wartebildschirm angezeigt werden muss. | – | `true` solange gesperrt | – |
| `boolean isUnlocked()` | Gibt an, ob Audio freigegeben ist. | – | `true` nach erfolgreicher Geste | – |
| `void whenUnlocked(Runnable action)` | Führt die Aktion sofort aus, wenn freigegeben, sonst unmittelbar nach der ersten Geste. | `action`: Audio-Start (z. B. Titelmusik) | – | – |
| `boolean onUserGesture()` | Verarbeitet Klick, Tastendruck oder Touch. | – | `true`, wenn dadurch entsperrt wurde | – |

## `AudioUnlockGate.AudioContextHandle`

```text
static interface AudioUnlockGate.AudioContextHandle
```

Zugriff auf den Browser-`AudioContext`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean resume()` | Versucht, den Kontext innerhalb einer Nutzergeste fortzusetzen. | – | `true`, wenn der Kontext danach `running` ist | – |

## `AutoModeWakeLock`

```text
final class AutoModeWakeLock
```

Hält das Display während des Auto-Modus wach (`#5579`). Beim Start des Auto-Modus wird genau eine Halteanforderung gestellt, beim Pausieren wieder freigegeben. Die Web-Anbindung über `navigator.wakeLock` liegt im Web-Quellset und ist hier nicht enthalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AutoModeWakeLock(AutoModeWakeLock.WakeLockSink sink)` | Erzeugt den Wake-Lock-Halter. | `sink`: plattformseitige Anforderung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void autoModeStarted()` | Wird beim Start des Auto-Modus aufgerufen; stellt die Anforderung nur, wenn keine offen ist. | – | – | – |
| `void paused()` | Wird beim Pausieren aufgerufen; gibt eine offene Anforderung frei und ist sonst wirkungslos. | – | – | – |
| `boolean isHeld()` | Gibt an, ob gerade eine Anforderung offen ist. | – | `true` bei offener Anforderung | – |

## `AutoModeWakeLock.Hold`

```text
static interface AutoModeWakeLock.Hold
```

Eine offene Halteanforderung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void release()` | Gibt die Anforderung frei. | – | – | – |

## `AutoModeWakeLock.WakeLockSink`

```text
static interface AutoModeWakeLock.WakeLockSink
```

Plattformseitige Halteanforderung für den Bildschirm.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AutoModeWakeLock.Hold request()` | Fordert an, dass das Display aktiv bleibt. | – | Halteanforderung, die beim Freigeben aufgelöst wird | – |

## `BrowserFullscreenBinder`

```text
final class BrowserFullscreenBinder
```

Bindet Vollbild und Pointer-Lock des Browsers an `DisplayModeController` (`#5463`). Der Browser verlangt für Vollbild und Pointer-Lock eine Nutzergeste; ohne sie wird die Anforderung abgelehnt. Verlässt der Nutzer das Vollbild (z. B. mit ESC), kehrt der Controller in den Fenstermodus zurück, und die zuletzt gemerkte Fenstergeometrie wird wiederhergestellt. Die Browser-Ereignisse selbst (Fullscreen-API, Pointer-Lock-API) kommen über die Callback-Methoden herein; ein echter Browser ist für die Abnahme nötig und hier nicht verfügbar. Nicht thread-sicher: nur vom Haupt-Thread aufrufen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BrowserFullscreenBinder(DisplayModeController controller, int monitor)` | Erzeugt die Bindung. | `controller`: Anzeigesteuerung des Spielfensters<br>`monitor`: Monitor-Index für das Vollbild | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean requestFullscreen(boolean userGesture)` | Fordert Vollbild an. | `userGesture`: `true`, wenn die Anforderung aus einer Nutzergeste (Klick, Taste) stammt | `true`, wenn der Wechsel in randloses Vollbild ausgelöst wurde | – |
| `boolean requestPointerLock(boolean userGesture)` | Fordert Pointer-Lock an. | `userGesture`: `true`, wenn die Anforderung aus einer Nutzergeste stammt | `true`, wenn die Anforderung angenommen wurde | – |
| `void onFullscreenChanged(boolean fullscreen)` | Callback des Browsers, wenn sich der Vollbildzustand ändert. | `fullscreen`: `true`, solange der Browser im Vollbild ist | – | – |
| `void onPointerLockChanged(boolean locked)` | Callback des Browsers, wenn sich der Pointer-Lock-Zustand ändert. | `locked`: `true`, solange der Zeiger gesperrt ist | – | – |
| `boolean pointerLocked()` | Ob der Zeiger gesperrt ist. | – | `true` bei aktivem Pointer-Lock | – |

## `CanvasSizeSync`

```text
final class CanvasSizeSync
```

Synchronisiert die Canvas-Pufferauflösung mit der CSS-Größe und dem `devicePixelRatio` (`#5464`). Der Browser-Adapter ruft `onResize(double, double, double)` aus dem `ResizeObserver` (und bei Änderung des `devicePixelRatio`, etwa durch Browser-Zoom). Der Puffer ist `round(css × dpr)` je Achse, mindestens 1 Pixel; die Abbildung CSS auf Puffer bleibt dadurch 1:1 auf die physische Auflösung ausgelegt. Das Seitenverhältnis des Puffers weicht höchstens um die Rundung (±0,5 Pixel je Achse) vom CSS-Seitenverhältnis ab. Nicht thread-sicher; Aufruf nur aus dem Hauptthread des Adapters.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CanvasSizeSync(Consumer<CanvasSizeSync.BufferSize> applyBuffer)` | Erzeugt die Synchronisation. | `applyBuffer`: setzt `canvas.width/height`; wird nur bei geänderter Größe aufgerufen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CanvasSizeSync.BufferSize bufferFor(double cssWidth, double cssHeight, double dpr)` | Berechnet die Pufferauflösung. | `cssWidth`: CSS-Breite<br>`cssHeight`: CSS-Höhe<br>`dpr`: `devicePixelRatio` (größer 0) | Pufferauflösung | – |
| `CanvasSizeSync.BufferSize onResize(double cssWidth, double cssHeight, double dpr)` | Verarbeitet eine Größen- oder DPR-Änderung. | `cssWidth`: CSS-Breite<br>`cssHeight`: CSS-Höhe<br>`dpr`: `devicePixelRatio` | neue Pufferauflösung | – |
| `CanvasSizeSync.BufferSize current()` | Aktuelle Pufferauflösung. | – | Auflösung oder `null` vor dem ersten Resize | – |
| `static double aspectError(double cssWidth, double cssHeight, CanvasSizeSync.BufferSize buffer)` | Abweichung des Puffer-Seitenverhältnisses vom CSS-Seitenverhältnis (relativ). | `cssWidth`: CSS-Breite (größer 0)<br>`cssHeight`: CSS-Höhe (größer 0)<br>`buffer`: Puffer | relative Abweichung, 0 = identisch | – |

## `CanvasSizeSync.BufferSize`

```text
static final record CanvasSizeSync.BufferSize
```

Pufferauflösung eines Canvas.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Pufferbreite in Pixeln |
| `height` | `int` | Pufferhöhe in Pixeln |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BufferSize(int width, int height)` | – | `width`<br>`height` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `CapabilityFallbacks`

```text
final class CapabilityFallbacks
```

Leitet aus einer `PlatformCapabilities`-Matrix ab, wie Engine-Systeme nicht unterstützte Merkmale abschalten, ohne abzustürzen (`#5425`). • kein Multithreading → `CooperativePlatformThreads` statt Worker-Pool • keine Float-Render-Targets → HDR-Puffer in `RGBA8` • kein Schreibzugriff → Saves in einen `InMemoryVfsSource` (Sitzungsdauer) • kein Cursor → Cursor bleibt aus, UI nutzt Touch-/Gamepad-Fokus • kleine maximale Texturgröße → Mip-Stufen werden beim Laden übersprungen

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CapabilityFallbacks(PlatformCapabilities capabilities)` | Erzeugt die Fallback-Logik. | `capabilities`: Fähigkeitsmatrix | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PlatformCapabilities capabilities()` | Zugrunde liegende Matrix. | – | Fähigkeiten | – |
| `Set<PlatformCapabilities.Feature> disabledFeatures()` | Abgeschaltete Merkmale. | – | fehlende Merkmale | – |
| `PlatformThreads threads(int requestedWorkers, String namePrefix)` | Thread-Dienst passend zur Matrix. | `requestedWorkers`: gewünschte Worker-Anzahl (mindestens 1)<br>`namePrefix`: Thread-Namenspräfix | Worker-Pool oder kooperativer Dienst | – |
| `RenderTargetFormat hdrFormat(RenderDevice device)` | Format für HDR-Zwischenpuffer. | `device`: Render-Gerät | `RGBA16F`, wenn Matrix und Gerät es erlauben, sonst `RGBA8` | – |
| `VfsSource saveStorage(VfsSource persistent)` | Speicherziel für Spielstände. | `persistent`: persistente Quelle (z. B. `user://`) | die persistente Quelle oder ein flüchtiger Speicher, wenn kein Schreibzugriff besteht | – |
| `boolean applyCursor(PlatformWindow window, boolean visible)` | Setzt die Cursor-Sichtbarkeit nur, wenn ein Cursor existiert. | `window`: Fenster<br>`visible`: gewünschte Sichtbarkeit | tatsächliche Sichtbarkeit | – |
| `int textureLevelsToSkip(int width, int height)` | Anzahl der Mip-Stufen, die beim Laden einer Textur übersprungen werden, damit sie in `PlatformCapabilities#maxTextureSize()` passt. | `width`: Breite der Basisstufe<br>`height`: Höhe der Basisstufe | übersprungene Stufen (`0`, wenn die Textur passt) | – |

## `CertificationEvent`

```text
final enum CertificationEvent
```

Pflichtereignisse für Plattformzertifizierungen (`#5493`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `USER_SWITCH` | Der angemeldete Nutzer wurde gewechselt. |
| `STORAGE_NOTICE` | Das System meldet, dass Speicherplatz knapp ist oder ein Speichersymbol angezeigt wird. |
| `NETWORK_LOSS` | Die Netzwerkverbindung ist verloren gegangen. |
| `SYSTEM_MENU_PAUSE` | Das Systemmenü hat die Anwendung pausiert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CertificationEvent[] values()` | – | – | – | – |
| `static CertificationEvent valueOf(String name)` | – | `name` | – | – |

## `CertificationHooks`

```text
final class CertificationHooks
```

Bündelt die Reaktionen auf Pflichtereignisse für Plattformanforderungen (`#5493`). Jedes Ereignis kann mehrere Handler haben. `uncovered()` zeigt Ereignisse ohne Handler, damit die Checkliste bei fehlender Verdrahtung auffällt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CertificationHooks()` | Erzeugt eine Instanz ohne registrierte Handler. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void on(CertificationEvent event, Consumer<CertificationEvent> handler)` | Registriert einen Handler für ein Ereignis. | `event`: Ereignis<br>`handler`: Reaktion der Engine | – | – |
| `int fire(CertificationEvent event)` | Löst alle Handler eines Ereignisses aus. | `event`: Ereignis | Anzahl der aufgerufenen Handler | – |
| `Set<CertificationEvent> uncovered()` | Liefert alle Ereignisse ohne registrierten Handler. | – | unveränderliche Menge | – |

## `ChapterStreamLoader`

```text
final class ChapterStreamLoader
```

Kapitelweises Streaming (`#5520`): hält nur die Assets des aktuellen und des nächsten Kapitels. Das aktuelle Kapitel wird sofort geladen, das nächste danach im Hintergrund, Datei für Datei. Plattformneutral und einfädig: alle Rückrufe der `Source` müssen auf demselben Thread ankommen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChapterStreamLoader(List<List<String>> chapters, ChapterStreamLoader.Source source)` | Erzeugt den Lader; lädt noch nichts. | `chapters`: je Kapitel die Adressen seiner Assets, in Spielreihenfolge<br>`source`: Datenquelle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void enter(int index, Runnable onReady, Consumer<String> onError)` | Wechselt das Kapitel: verwirft alles außer diesem und dem folgenden, lädt Fehlendes und beginnt danach den Prefetch des folgenden Kapitels. Ein noch offener früherer Wechsel wird nicht mehr gemeldet. | `index`: Kapitelindex ab 0<br>`onReady`: läuft, sobald alle Assets des Kapitels vorliegen (ggf. sofort)<br>`onError`: läuft, wenn ein Asset dieses Kapitels nicht geladen werden kann | – | `IndexOutOfBoundsException`: bei unbekanntem Kapitel |
| `byte[] data(String url)` | Inhalt eines geladenen Assets. | `url`: Adresse | Inhalt oder `null`, wenn (noch) nicht geladen | – |
| `boolean isLoaded(int index)` | Liegen alle Assets eines Kapitels vor? | `index`: Kapitelindex ab 0 | `true`, wenn nichts fehlt | – |
| `long residentBytes()` | Belegter Speicher. | – | Summe der gehaltenen Asset-Bytes | – |

## `ChapterStreamLoader.Source`

```text
static interface ChapterStreamLoader.Source
```

Asynchrone Datenquelle (im Browser `fetch`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void fetch(String url, Consumer<byte[]> data, Consumer<String> error)` | Fordert eine Datei an; genau einer der Rückrufe wird später aufgerufen. | `url`: Adresse der Datei<br>`data`: Empfänger des Inhalts<br>`error`: Empfänger der Fehlermeldung | – | – |

## `ChromeOsWindowPolicy`

```text
final class ChromeOsWindowPolicy
```

Erkennt ChromeOS über die Release-Datei und liefert das passende Fensterverhalten (`#5532`). ChromeOS legt in `lsb-release` die Zeile `CHROMEOS_RELEASE_NAME=…` ab. Ist sie vorhanden, startet das Spiel im freien Fenstermodus mit Maus-Hover und dem Tastatur-Standardlayout von ChromeOS. Ohne die Zeile bleibt das bisherige Verhalten erhalten. Nicht belegt: Die Abnahme verlangt den Start im ChromeOS-Emulator. Die Erkennung der Android-Laufzeit über Systemfunktionen fehlt; sie braucht das Android-SDK, das auf diesem Rechner nicht vorhanden ist. Getestet wird die Datei-Erkennung mit simulierten Release-Dateien.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `RELEASE_KEY` | `String` | `"CHROMEOS_RELEASE_NAME"` | Schlüssel in der Release-Datei, der nur auf ChromeOS gesetzt ist. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isChromeOs(Path lsbRelease)` | Prüft, ob die Release-Datei den ChromeOS-Schlüssel enthält. | `lsbRelease`: Pfad zur Release-Datei, z. B. `/etc/lsb-release` | `true` bei ChromeOS, `false` bei fehlender oder nicht lesbarer Datei | – |
| `static ChromeOsWindowPolicy.WindowPolicy policyFor(boolean chromeOs)` | Liefert das Fensterverhalten für die Erkennung. | `chromeOs`: `true` bei ChromeOS | Fensterverhalten | – |

## `ChromeOsWindowPolicy.WindowPolicy`

```text
static final record ChromeOsWindowPolicy.WindowPolicy
```

Fensterverhalten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `freeWindowed` | `boolean` | `true` für freien Fenstermodus mit Skalierung |
| `hoverEnabled` | `boolean` | `true`, wenn Maus-Hover aktiv ist |
| `chromeKeyboardLayout` | `boolean` | `true` für das ChromeOS-Tastatur-Standardlayout |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `WindowPolicy(boolean freeWindowed, boolean hoverEnabled, boolean chromeKeyboardLayout)` | – | `freeWindowed`<br>`hoverEnabled`<br>`chromeKeyboardLayout` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean freeWindowed()` | – | – | – | – |
| `boolean hoverEnabled()` | – | – | – | – |
| `boolean chromeKeyboardLayout()` | – | – | – | – |

## `ClipboardService`

```text
final class ClipboardService
```

Asynchrone Sicht auf die Plattform-Zwischenablage (`#5504`). Die Signaturen sind asynchron, weil die Web-Clipboard-API es ist. Auf dem Desktop läuft der Zugriff über den übergebenen Executor (bei GLFW: der Haupt-Thread). Im Web-Build übernimmt `web.platform.WebClipboard` diese Aufgabe, in den App-Hüllen über `window.KagayakiHost`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ClipboardService(PlatformClipboard clipboard, Executor executor)` | Erzeugt den Dienst. | `clipboard`: Backend<br>`executor`: Thread, auf dem das Backend benutzt werden darf | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CompletableFuture<Void> copy(String text)` | Kopiert Text. | `text`: Inhalt | abgeschlossen, sobald der Text abgelegt ist | – |
| `CompletableFuture<Optional<String>> paste()` | Liest Text. | – | Text oder leer | – |

## `CloudSaveBackend`

```text
interface CloudSaveBackend
```

Cloud-Speicher einer Plattform, z. B. Steam Cloud, iCloud oder Google Drive (`#5496`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Anzeigename des Speichers. | – | Name, nicht leer | – |
| `Optional<SaveVersion> read(String slot)` | Liest den Stand eines Steckplatzes. | `slot`: Steckplatzname | Stand oder leer, wenn keiner vorhanden ist | – |
| `void write(String slot, SaveVersion version)` | Schreibt den Stand eines Steckplatzes und ersetzt den bisherigen. | `slot`: Steckplatzname<br>`version`: neuer Stand | – | – |

## `CloudSaveProvider`

```text
final class CloudSaveProvider
```

Synchronisiert Spielstände mit einem `CloudSaveBackend` und löst Konflikte (`#5496`). Pro Steckplatz merkt sich der Anbieter die Revision des letzten Abgleichs. Hat nur eine Seite seither geändert, gewinnt diese Seite ohne Rückfrage. Haben beide Seiten geändert, wird der Nutzer über `ConflictDialog` befragt. Der Zeitstempel bestimmt nur die Vorauswahl. Bis zur Entscheidung wird nichts überschrieben.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CloudSaveProvider(CloudSaveBackend backend, CloudSaveProvider.ConflictDialog dialog)` | Erzeugt den Anbieter. | `backend`: Cloud-Speicher<br>`dialog`: Konfliktdialog | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CompletableFuture<CloudSaveProvider.SyncResult> sync(String slot, SaveVersion local)` | Gleicht den lokalen Stand eines Steckplatzes mit der Cloud ab. | `slot`: Steckplatzname, nicht leer<br>`local`: lokaler Stand | Ergebnis, das nach einem Konflikt erst mit der Nutzerwahl fertig ist | – |

## `CloudSaveProvider.Choice`

```text
static final enum CloudSaveProvider.Choice
```

Auswahl im Konfliktdialog.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LOCAL` | Lokalen Stand behalten. |
| `CLOUD` | Cloud-Stand übernehmen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CloudSaveProvider.Choice[] values()` | – | – | – | – |
| `static CloudSaveProvider.Choice valueOf(String name)` | – | `name` | – | – |

## `CloudSaveProvider.ConflictDialog`

```text
static interface CloudSaveProvider.ConflictDialog
```

Nutzerdialog für divergierende Stände. Die Engine wartet asynchron auf die Auswahl.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `CompletableFuture<CloudSaveProvider.Choice> choose(CloudSaveProvider.ConflictRequest request)` | Zeigt die beiden Versionen und liefert die Auswahl. | `request`: beide Stände und Vorauswahl | spätere Auswahl des Nutzers | – |

## `CloudSaveProvider.ConflictRequest`

```text
static final record CloudSaveProvider.ConflictRequest
```

Daten für den Konfliktdialog: beide divergierenden Stände mit Vorschaubild und die Vorauswahl.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `slot` | `String` | Steckplatzname |
| `local` | `SaveVersion` | lokaler Stand |
| `cloud` | `SaveVersion` | Cloud-Stand |
| `preselected` | `CloudSaveProvider.Choice` | Vorauswahl (neuerer Stand) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ConflictRequest(String slot, SaveVersion local, SaveVersion cloud, CloudSaveProvider.Choice preselected)` | – | `slot`<br>`local`<br>`cloud`<br>`preselected` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String slot()` | – | – | – | – |
| `SaveVersion local()` | – | – | – | – |
| `SaveVersion cloud()` | – | – | – | – |
| `CloudSaveProvider.Choice preselected()` | – | – | – | – |

## `CloudSaveProvider.Outcome`

```text
static final enum CloudSaveProvider.Outcome
```

Ergebnis eines Abgleichs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNCHANGED` | Beide Seiten sind identisch oder unverändert. |
| `UPLOADED` | Der lokale Stand wurde in die Cloud geschrieben. |
| `DOWNLOADED` | Der Cloud-Stand wurde übernommen. |
| `CONFLICT_RESOLVED_LOCAL` | Nach einem Konflikt wurde der lokale Stand gewählt. |
| `CONFLICT_RESOLVED_CLOUD` | Nach einem Konflikt wurde der Cloud-Stand gewählt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static CloudSaveProvider.Outcome[] values()` | – | – | – | – |
| `static CloudSaveProvider.Outcome valueOf(String name)` | – | `name` | – | – |

## `CloudSaveProvider.SyncResult`

```text
static final record CloudSaveProvider.SyncResult
```

Ergebnis eines Abgleichs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `outcome` | `CloudSaveProvider.Outcome` | Art des Ergebnisses |
| `effective` | `SaveVersion` | Stand, der danach auf beiden Seiten gilt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SyncResult(CloudSaveProvider.Outcome outcome, SaveVersion effective)` | – | `outcome`<br>`effective` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `CloudSaveProvider.Outcome outcome()` | – | – | – | – |
| `SaveVersion effective()` | – | – | – | – |

## `ConsolePlatformBridge`

```text
interface ConsolePlatformBridge
```

NDA-freie Konsolen-Brücke für Benutzer, Speicher, Suspend und Systemdialoge (`#5491`). Proprietäre Konsolen-Ports implementieren diese Schnittstelle als separate Module; die Engine kennt nur diesen Vertrag. Referenzimplementierungen sind `DesktopConsolePlatformBridge` und `SimulatedConsolePlatformBridge`. Beide müssen `ConsolePlatformBridgeContractTest` bestehen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String userId()` | Kennung des aktuell angemeldeten Benutzers. | – | nicht leere Benutzer-ID | – |
| `VirtualFileSystem storage()` | Speicher des angemeldeten Benutzers; Dateien liegen unter `user://`. | – | virtuelles Dateisystem | – |
| `boolean requestSuspend()` | Fragt, ob die Plattform jetzt pausieren darf (Systemmenü, Ruhezustand). | – | `true`, wenn die Suspend-Anfrage angenommen wurde | – |
| `boolean confirm(String title, String message)` | Zeigt einen Systembestätigungsdialog an. | `title`: Titel, nicht leer<br>`message`: anzuzeigender Text | `true`, wenn der Benutzer bestätigt hat | `IllegalArgumentException`: bei leerem Titel |

## `ConsoleShimSpecification`

```text
final class ConsoleShimSpecification
```

Entwurf einer offenen Schnittstellenspezifikation für Konsolen-Shims (`#5615`). Ein Konsolen-Shim ist die Schicht, die ein Plattform-Port zwischen Engine und Konsolensystem stellt. Der Entwurf beschreibt nur generische Ereignisse und Reaktionen aus `CertificationEvent`. Er enthält keine Details proprietärer Konsolen-SDKs und keine Signaturschlüssel. Jedes Pflichtereignis braucht genau einen Callback, damit die Zertifizierungs-Hooks vollständig verdrahtet sind.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ConsoleShimSpecification.Hook> draft()` | Liefert die Einträge des Entwurfs in fester Reihenfolge. | – | unveränderliche Liste | – |
| `static Set<CertificationEvent> uncoveredEvents()` | Liefert alle Pflichtereignisse, die der Entwurf nicht abdeckt. | – | unveränderliche Menge; leer, wenn der Entwurf vollständig ist | – |

## `ConsoleShimSpecification.Hook`

```text
static final record ConsoleShimSpecification.Hook
```

Ein Eintrag des Entwurfs: Ereignis, Callback-Name des Shims und erwartete Engine-Reaktion.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `event` | `CertificationEvent` | Pflichtereignis aus `CertificationEvent` |
| `shimCallback` | `String` | Name des Callbacks, den ein Shim bereitstellt (Kleinbuchstaben und Unterstrich) |
| `engineReaction` | `String` | erwartete Reaktion der Engine auf das Ereignis |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hook(CertificationEvent event, String shimCallback, String engineReaction)` | Prüft die Felder. | `event`<br>`shimCallback`<br>`engineReaction` | `NullPointerException`: wenn ein Feld `null` ist<br>`IllegalArgumentException`: wenn der Callback-Name leer ist oder Großbuchstaben enthält |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `CertificationEvent event()` | – | – | – | – |
| `String shimCallback()` | – | – | – | – |
| `String engineReaction()` | – | – | – | – |

## `CooperativePlatformThreads`

```text
final class CooperativePlatformThreads implements PlatformThreads
```

Kooperativer `PlatformThreads`-Dienst ohne Hintergrund-Threads (`#5422`, `#5425`). Für Plattformen ohne Multithreading (Web ohne Cross-Origin-Isolation) und als Fallback, wenn `PlatformCapabilities#multithreading()` `false` ist: Aufgaben werden in FIFO-Reihenfolge auf dem Haupt-Thread in `runPending()` ausgeführt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CooperativePlatformThreads()` | Erzeugt einen leeren Dienst. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean supportsBackgroundThreads()` | – | – | – | – |
| `int workerCount()` | – | – | – | – |
| `<T> CompletableFuture<T> submit(Callable<T> task)` | – | `task` | – | – |
| `int runPending()` | – | – | – | – |
| `void close()` | – | – | – | – |

## `CpuBilinearUpscaler`

```text
final class CpuBilinearUpscaler
```

Reine Java-Hochskalierung eines ARGB-Bildes per Bilineare Interpolation (`#5618`). Dient als CPU-Referenz; eine NPU-Auslagerung und die 20-ms-Grenze auf einer Test-NPU sind damit nicht belegt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int[] upscale(int[] src, int srcWidth, int srcHeight, int dstWidth, int dstHeight)` | Skaliert ein Bild auf die Zielgröße. Pixel liegen als packed ARGB vor, Zeile für Zeile. | `src`: Quellpixel<br>`srcWidth`: Quellbreite<br>`srcHeight`: Quellhöhe<br>`dstWidth`: Zielbreite<br>`dstHeight`: Zielhöhe | Zielpixel | `IllegalArgumentException`: bei nicht positiven Maßen oder falscher Pixelzahl |

## `DarkTitleBar`

```text
final class DarkTitleBar
```

Dunkle Windows-Titelleiste passend zum Studio-Theme (`#5456`). Der native Aufruf `DwmSetWindowAttribute` (aus `dwmapi.dll`) steckt hinter `DwmAttributeSetter`. Diese Klasse entscheidet nur, ob und mit welchem Wert gesetzt wird: ausschließlich unter Windows und nur mit einem gültigen Fensterhandle. Auf allen anderen Systemen und unter Wine/Proton (`#5554`) geschieht nichts.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ATTRIBUTE_USE_IMMERSIVE_DARK_MODE` | `int` | `20` | `DWMWA_USE_IMMERSIVE_DARK_MODE`, ab Windows 10 Build 18985. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DarkTitleBar(HostOs os, DarkTitleBar.DwmAttributeSetter setter)` | Erzeugt die Steuerung. | `os`: Betriebssystem des Hosts<br>`setter`: Schreiber für DWM-Fensterattribute | – |
| `DarkTitleBar(HostOs os, boolean wine, DarkTitleBar.DwmAttributeSetter setter)` | Erzeugt die Steuerung mit vorgegebener Wine-Erkennung. | `os`: Betriebssystem des Hosts<br>`wine`: `true` unter Wine oder Proton<br>`setter`: Schreiber für DWM-Fensterattribute | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean apply(long windowHandle, boolean dark)` | Setzt die Titelleiste auf dunkel oder hell. | `windowHandle`: nativer Fenstergriff (HWND); `0` ist ungültig<br>`dark`: `true` für dunkle Titelleiste | `true`, wenn ein Attribut geschrieben wurde | – |

## `DarkTitleBar.DwmAttributeSetter`

```text
static interface DarkTitleBar.DwmAttributeSetter
```

Schreibt ein ganzzahliges DWM-Fensterattribut.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean setIntAttribute(long windowHandle, int attribute, int value)` | Schreibt das Attribut. | `windowHandle`: nativer Fenstergriff<br>`attribute`: `DWMWINDOWATTRIBUTE`-Wert<br>`value`: Attributwert | `true` bei Erfolg (HRESULT ist ein Erfolgscode) | – |

## `DesktopConsolePlatformBridge`

```text
final class DesktopConsolePlatformBridge implements ConsolePlatformBridge
```

Desktop-Referenzimplementierung von `ConsolePlatformBridge` (`#5491`). Der Desktop kennt keine Suspend-Beschränkung. Systemdialoge sind in der headless Engine nicht verfügbar; sie antworten deshalb mit dem beim Erzeugen festgelegten Wert.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DesktopConsolePlatformBridge(String userId, VirtualFileSystem storage, boolean headlessConfirmAnswer)` | Erzeugt die Desktop-Brücke. | `userId`: Kennung des Betriebssystem-Benutzers, nicht leer<br>`storage`: Speicher unter `user://`<br>`headlessConfirmAnswer`: Antwort auf `confirm(String, String)` ohne sichtbaren Dialog | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String userId()` | – | – | – | – |
| `VirtualFileSystem storage()` | – | – | – | – |
| `boolean requestSuspend()` | – | – | – | – |
| `boolean confirm(String title, String message)` | – | `title`<br>`message` | – | – |

## `DesktopIntegrations`

```text
final class DesktopIntegrations implements AutoCloseable
```

Schaltet die Desktop-Integrationen einer laufenden Engine ein: Logdatei (`#5507`), Systemschrift-Fallback (`#5503`) und Overlay-Erkennung (`#5497`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `APP_ID` | `String` | `"KAGAYAKI"` | Anwendungskennung des Logordners. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DesktopIntegrations install(EngineApplication app)` | Verbindet die Integrationen mit der Engine; vor `EngineApplication#run()` aufrufen. | `app`: Engine | Handle, das beim Beenden geschlossen wird | – |
| `void close()` | – | – | – | – |

## `DesktopNotifier`

```text
final class DesktopNotifier
```

Systembenachrichtigungen für abgeschlossene Builds (`#5458`). macOS nutzt `osascript`, Linux `notify-send` (libnotify). Der Titel und der Text werden als Prozessargumente übergeben und nie in den Skripttext eingesetzt. Eine Meldung wird nur bei erfolgreichem Build gesendet. Windows-Toasts sind nicht umgesetzt (`commandFor` liefert dort leer).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `APP_NAME` | `String` | `"KAGAYAKI"` | Anzeigename in Benachrichtigungen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DesktopNotifier(HostOs os, DesktopNotifier.CommandRunner runner)` | Erzeugt den Notifier. | `os`: Betriebssystem des Hosts<br>`runner`: Befehlsausführung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DesktopNotifier forHost()` | Notifier für den laufenden Host mit echtem Prozessstart. | – | Notifier | – |
| `static Optional<List<String>> commandFor(HostOs os, String title, String body)` | Baut den Befehl für eine Benachrichtigung. | `os`: Betriebssystem<br>`title`: Titel (wird als Argument übergeben)<br>`body`: Text (wird als Argument übergeben) | Befehl, oder leer, wenn das System nicht unterstützt wird | – |
| `boolean notifyBuildFinished(String projectName, boolean success)` | Meldet einen abgeschlossenen Build. Bei fehlgeschlagenem Build wird nichts gesendet. | `projectName`: Projektname<br>`success`: `true`, wenn der Build erfolgreich war | `true`, wenn der Befehl erfolgreich (Exit-Code 0) beendet wurde | – |
| `boolean send(String title, String body)` | Sendet eine Benachrichtigung. Ein Exit-Code 0 belegt nur die Übergabe an das System, nicht das Erscheinen. | `title`: Titel<br>`body`: Text | `true`, wenn der Befehl mit Exit-Code 0 endete | – |

## `DesktopNotifier.CommandRunner`

```text
static interface DesktopNotifier.CommandRunner
```

Führt einen Befehl aus und liefert den Exit-Code (-1 bei Zeitüberschreitung).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int run(List<String> argv)` | Führt den Befehl aus. | `argv`: Befehl mit Argumenten | Exit-Code | `IOException`: wenn der Befehl nicht gestartet werden kann<br>`InterruptedException`: wenn das Warten unterbrochen wird |

## `DesktopPlatformServices`

```text
final class DesktopPlatformServices extends AbstractPlatformServices
```

Desktop-Backend (Windows, macOS, Linux) der `PlatformServices` (`#5422`). `user://`/`cache://` liegen an den Konventionsorten des Betriebssystems (`VfsPlatformPaths#currentDesktop(String)`), gerendert wird über GL 3.3 Core, getaktet von einer blockierenden Schleife mit 60-Hz-Pacing.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FRAME_NANOS` | `long` | `16666667` | Ziel-Frame-Dauer des Desktop-Treibers (60 Hz). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DesktopPlatformServices(VfsSource resources, VfsPlatformPaths paths)` | Erzeugt das Backend. | `resources`: Ressourcenquelle für `res://`<br>`paths`: Orte für `user://` und `cache://` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DesktopPlatformServices forCurrentUser(Path resourceDir, String appId)` | Backend für den aktuellen Nutzer mit Ressourcen aus einem Verzeichnis. | `resourceDir`: Ressourcenverzeichnis<br>`appId`: Anwendungskennung für die Nutzer-/Cache-Ordner | Backend | – |
| `static DesktopPlatformServices forSandbox(Path root)` | Backend in einer Sandbox (`res/`, `user/`, `cache/` unterhalb von `root`). | `root`: Sandbox-Wurzel | Backend | – |
| `PlatformKind kind()` | – | – | – | – |
| `FrameDriver newFrameDriver()` | – | – | – | – |

## `DeviceProfile`

```text
final record DeviceProfile
```

Geräteprofil mit den Standardwerten, die beim automatischen Laden gelten (`#5452`). Die Werte werden als Konfigurationsschlüssel geliefert und können über einen Abschnitt gleichen Namens in der Projektkonfiguration überschrieben werden (siehe `DeviceProfileLoader`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Profilname, z. B. `steamdeck` oder `desktop` |
| `windowWidth` | `int` | Fensterbreite in Pixeln |
| `windowHeight` | `int` | Fensterhöhe in Pixeln |
| `fontScale` | `float` | Schriftskalierung (1,0 = unverändert) |
| `refreshRatesHz` | `List<Integer>` | wählbare Bildwiederholraten in aufsteigender Reihenfolge |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `STEAM_DECK_NAME` | `String` | `"steamdeck"` | Profilname des Steam Decks. |
| `DESKTOP_NAME` | `String` | `"desktop"` | Profilname ohne Gerätebesonderheiten. |
| `STEAM_DECK` | `DeviceProfile` | – | Steam Deck: 1280×800, 25 % größere Schrift, 40-Hz-Option neben 60 Hz. |
| `REMOTE_NAME` | `String` | `"remote"` | Profilname einer Streaming-Sitzung. |
| `REMOTE` | `DeviceProfile` | – | Streaming-Sitzung: 35 % größere Schrift, damit Text die Videokompression übersteht. |
| `DESKTOP` | `DeviceProfile` | – | Standardprofil für Desktop-Rechner. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DeviceProfile(String name, int windowWidth, int windowHeight, float fontScale, List<Integer> refreshRatesHz)` | Prüft die Werte und kopiert die Raten. | `name`<br>`windowWidth`<br>`windowHeight`<br>`fontScale`<br>`refreshRatesHz` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean supports40Hz()` | Prüft, ob die Bildwiederholrate 40 Hz wählbar ist. | – | `true`, wenn 40 Hz zu den Optionen gehört | – |
| `Map<String, String> toConfig()` | Liefert die Profilwerte als Konfigurationsschlüssel. | – | Schlüssel `window.width`, `window.height`, `ui.font_scale`, `display.refresh_options_hz` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int windowWidth()` | – | – | – | – |
| `int windowHeight()` | – | – | – | – |
| `float fontScale()` | – | – | – | – |
| `List<Integer> refreshRatesHz()` | – | – | – | – |

## `DeviceProfileLoader`

```text
final class DeviceProfileLoader
```

Lädt beim Start automatisch das zum Gerät passende Profil (`#5452`). Die wirksame Konfiguration entsteht in drei Schichten: Basiswerte, Standardwerte des erkannten Profils (`DeviceProfile#toConfig()`) und zuletzt der gleichnamige Abschnitt der Projektkonfiguration (z. B. `[platform.steamdeck]`), der die Profilstandards überschreibt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DeviceProfileLoader.Loaded load(Map<String, String> env, DeviceProfileSelector.Dmi dmi, Map<String, String> base, Map<String, Map<String, String>> sections)` | Erkennt das Profil und führt die Konfiguration zusammen. | `env`: Umgebungsvariablen<br>`dmi`: DMI-Zugriff<br>`base`: Basiswerte der Projektkonfiguration<br>`sections`: Plattformabschnitte der Projektkonfiguration, Schlüssel ist der Profilname | erkanntes Profil und wirksame Werte | – |
| `static DeviceProfileLoader.Loaded loadForCurrentProcess()` | Lädt das Profil für den laufenden Prozess ohne Projektkonfiguration. | – | erkanntes Profil und dessen Werte | – |
| `static void main(String[] args)` | Gibt den Namen des automatisch geladenen Profils aus. | `args`: ohne Bedeutung | – | – |

## `DeviceProfileLoader.Loaded`

```text
static final record DeviceProfileLoader.Loaded
```

Ergebnis des Ladens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `profile` | `DeviceProfile` | erkanntes Profil |
| `effective` | `Map<String, String>` | wirksame Konfigurationswerte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Loaded(DeviceProfile profile, Map<String, String> effective)` | – | `profile`<br>`effective` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `DeviceProfile profile()` | – | – | – | – |
| `Map<String, String> effective()` | – | – | – | – |

## `DeviceProfileSelector`

```text
final class DeviceProfileSelector
```

Wählt das Geräteprofil aus Umgebungsvariablen und DMI-Daten (`#5452`). Steam Deck wird erkannt, wenn mindestens eine Bedingung zutrifft: • die Umgebungsvariable `SteamDeck` hat den Wert `1` (setzt Steam im Spielmodus), • die DMI-Angaben nennen den Hersteller `Valve` und das Produkt `Jupiter` (LCD) oder `Galileo` (OLED), • eine Gamescope-Sitzung (`GAMESCOPE_WAYLAND_DISPLAY` oder `XDG_CURRENT_DESKTOP=gamescope`) läuft zusammen mit `SteamOS=1` oder `SteamGameId`. Gamescope allein genügt nicht, weil es auch auf gewöhnlichen Desktop-Rechnern läuft. Eine Streaming-Sitzung (`RemotePlayDetector`) hat Vorrang und liefert `DeviceProfile#REMOTE` (`#5553`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean isSteamDeck(Map<String, String> env, DeviceProfileSelector.Dmi dmi)` | Prüft, ob das Gerät ein Steam Deck ist. | `env`: Umgebungsvariablen<br>`dmi`: DMI-Zugriff | `true` bei Steam Deck | – |
| `static DeviceProfile select(Map<String, String> env, DeviceProfileSelector.Dmi dmi)` | Wählt das Profil. | `env`: Umgebungsvariablen<br>`dmi`: DMI-Zugriff | `DeviceProfile#REMOTE`, `DeviceProfile#STEAM_DECK` oder `DeviceProfile#DESKTOP` | – |
| `static DeviceProfile detectCurrent()` | Wählt das Profil des laufenden Prozesses. | – | gewähltes Profil | – |

## `DeviceProfileSelector.Dmi`

```text
static interface DeviceProfileSelector.Dmi
```

Lesezugriff auf die DMI-Felder des Systems.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String read(String field)` | Liefert ein DMI-Feld. | `field`: Feldname, z. B. `board_vendor` oder `product_name` | Wert oder `null`, wenn nicht lesbar | – |
| `static DeviceProfileSelector.Dmi none()` | Liefert einen Zugriff ohne DMI-Daten. | – | Zugriff, der immer `null` liefert | – |
| `static DeviceProfileSelector.Dmi system()` | Liefert den Zugriff auf `/sys/class/dmi/id`; unter Systemen ohne dieses Verzeichnis ist jedes Feld leer. | – | Zugriff auf das Dateisystem | – |

## `DialogSpeechAnnouncement`

```text
final class DialogSpeechAnnouncement
```

Prototyp der Screenreader-Brücke für Dialogtext (`#5617`). Bereitet Sprecher und Text als Ansage für VoiceOver (`AXAnnouncementRequested`) und NVDA (UI-Automation-Live-Region) auf und übergibt das Ereignis an einen `SpeechSink`. Ein echtes Vorlesen unter VoiceOver oder NVDA ist damit nicht belegt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DialogSpeechAnnouncement(DialogSpeechAnnouncement.SpeechSink sink)` | Erzeugt die Brücke. | `sink`: nativer Sink | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DialogSpeechAnnouncement.SpeechEvent announce(DialogSpeechAnnouncement.Api api, String speaker, String text)` | Meldet einen Dialogtext als Ansage an die gewählte API. | `api`: Ziel-API<br>`speaker`: Sprecher oder `null` für Erzählertext<br>`text`: Dialogtext | das gemeldete Ereignis | `IllegalArgumentException`: wenn der Text leer ist |

## `DialogSpeechAnnouncement.Api`

```text
static final enum DialogSpeechAnnouncement.Api
```

Native Barrierefreiheits-API, die die Ansage empfängt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VOICEOVER` | macOS VoiceOver über NSAccessibility. |
| `NVDA` | Windows-Screenreader NVDA über UI Automation. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DialogSpeechAnnouncement.Api[] values()` | – | – | – | – |
| `static DialogSpeechAnnouncement.Api valueOf(String name)` | – | `name` | – | – |

## `DialogSpeechAnnouncement.SpeechEvent`

```text
static final record DialogSpeechAnnouncement.SpeechEvent
```

Ein an die native API gemeldetes Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `api` | `DialogSpeechAnnouncement.Api` | Ziel-API |
| `event` | `String` | Ereignisname im Vokabular der API |
| `attributes` | `Map<String, String>` | Ereignisattribute |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SpeechEvent(DialogSpeechAnnouncement.Api api, String event, Map<String, String> attributes)` | Kopiert die Attribute defensiv. | `api`<br>`event`<br>`attributes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `DialogSpeechAnnouncement.Api api()` | – | – | – | – |
| `String event()` | – | – | – | – |
| `Map<String, String> attributes()` | – | – | – | – |

## `DialogSpeechAnnouncement.SpeechSink`

```text
static interface DialogSpeechAnnouncement.SpeechSink
```

Austauschpunkt für die native Anbindung.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void post(DialogSpeechAnnouncement.SpeechEvent event)` | Übergibt ein Ereignis an die native API. | `event`: Ereignis | – | – |

## `DisplayBackend`

```text
interface DisplayBackend
```

Fensterseitige Operationen für den Anzeigemodus-Wechsel (`#5451`). Implementierungen müssen den GL-Kontext des Fensters bei jedem Wechsel erhalten (dasselbe native Fenster umkonfigurieren, nicht neu erzeugen).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<DisplayBackend.Monitor> monitors()` | Angeschlossene Monitore. | – | Monitore, Index 0 ist der primäre | – |
| `List<DisplayBackend.VideoMode> videoModes(int monitorIndex)` | Unterstützte Videomodi eines Monitors. | `monitorIndex`: Monitor-Index | Videomodi | – |
| `void applyWindowed(int x, int y, int width, int height)` | Wechselt in den Fenstermodus mit Rahmen. | `x`: linke Kante<br>`y`: obere Kante<br>`width`: Breite<br>`height`: Höhe | – | – |
| `void applyBorderless(DisplayBackend.Monitor monitor)` | Wechselt in randloses Vollbild (rahmenloses Fenster in Monitorgröße, keine Auflösungsänderung). | `monitor`: Zielmonitor | – | – |
| `void applyExclusive(DisplayBackend.Monitor monitor, DisplayBackend.VideoMode mode)` | Wechselt in exklusives Vollbild mit Videomodus. | `monitor`: Zielmonitor<br>`mode`: Videomodus | – | – |
| `int[] windowBounds()` | Aktuelle Fensterposition und -größe. | – | `{x, y, width, height}` | – |
| `long contextHandle()` | Identität des aktuellen GL-Kontexts des Fensters (z. B. natives Handle). | – | Kontextkennung, ungleich 0 solange der Kontext lebt | – |

## `DisplayBackend.Monitor`

```text
static final record DisplayBackend.Monitor
```

Ein angeschlossener Monitor.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `index` | `int` | Position in `monitors()` |
| `name` | `String` | Anzeigename |
| `x` | `int` | linke Kante im virtuellen Desktop |
| `y` | `int` | obere Kante im virtuellen Desktop |
| `width` | `int` | Breite des aktuellen Videomodus |
| `height` | `int` | Höhe des aktuellen Videomodus |
| `refreshHz` | `int` | Bildwiederholrate des aktuellen Videomodus |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Monitor(int index, String name, int x, int y, int width, int height, int refreshHz)` | – | `index`<br>`name`<br>`x`<br>`y`<br>`width`<br>`height`<br>`refreshHz` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int index()` | – | – | – | – |
| `String name()` | – | – | – | – |
| `int x()` | – | – | – | – |
| `int y()` | – | – | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int refreshHz()` | – | – | – | – |

## `DisplayBackend.VideoMode`

```text
static final record DisplayBackend.VideoMode
```

Ein Videomodus eines Monitors.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite in Pixeln |
| `height` | `int` | Höhe in Pixeln |
| `refreshHz` | `int` | Bildwiederholrate in Hz |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VideoMode(int width, int height, int refreshHz)` | – | `width`<br>`height`<br>`refreshHz` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |
| `int refreshHz()` | – | – | – | – |

## `DisplayModeController`

```text
final class DisplayModeController
```

Vereinheitlicht exklusives Vollbild, randloses Vollbild und Fenstermodus inklusive Monitorwahl und Auflösungswechsel (`#5451`). Die Betriebssystem-Unterschiede stecken im `DisplayBackend`; der Controller validiert Monitor und Videomodus, merkt sich die Fenstergeometrie für die Rückkehr in den Fenstermodus und stellt nach jedem Wechsel sicher, dass der GL-Kontext unverändert lebt (`contextHandle()` gleich geblieben), sonst `IllegalStateException`. Unterstützt das System keine Auflösungsänderung (z. B. Wayland), wird exklusives Vollbild zu randlosem Vollbild abgestuft (`exclusiveSupported()`). Nicht thread-sicher: nur vom Fenster-Thread aufrufen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DisplayModeController(DisplayBackend backend, boolean exclusiveSupported)` | Erzeugt den Controller für ein bestehendes Fenster im Fenstermodus. | `backend`: Fensteroperationen<br>`exclusiveSupported`: `true`, wenn das OS Auflösungswechsel erlaubt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DisplayModeController.Mode mode()` | Aktueller Modus. | – | Modus | – |
| `int monitorIndex()` | Index des Monitors im Vollbildmodus. | – | Monitor-Index | – |
| `boolean exclusiveSupported()` | Ob echtes exklusives Vollbild möglich ist. | – | `false`, wenn `setExclusive` zu randlosem Vollbild abgestuft wird | – |
| `long contextHandle()` | Kennung des GL-Kontexts, die über alle Wechsel gleich bleiben muss. | – | Kontextkennung | – |
| `DisplayModeController.Mode setWindowed()` | Wechselt in den Fenstermodus; die zuletzt gemerkte Geometrie wird wiederhergestellt. | – | neuer Modus | – |
| `DisplayModeController.Mode setWindowed(int width, int height)` | Wechselt in den Fenstermodus mit neuer Größe. | `width`: Breite<br>`height`: Höhe | neuer Modus | – |
| `DisplayModeController.Mode setBorderless(int monitor)` | Wechselt in randloses Vollbild auf dem gewählten Monitor. | `monitor`: Monitor-Index | neuer Modus | – |
| `DisplayModeController.Mode setExclusive(int monitor, DisplayBackend.VideoMode video)` | Wechselt in exklusives Vollbild mit Auflösungswechsel; ohne OS-Unterstützung zu randlosem Vollbild abgestuft. | `monitor`: Monitor-Index<br>`video`: gewünschter Videomodus (muss vom Monitor unterstützt werden) | tatsächlich aktiver Modus (`Mode#BORDERLESS` bei Abstufung) | – |

## `DisplayModeController.Mode`

```text
static final enum DisplayModeController.Mode
```

Aktiver Anzeigemodus.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WINDOWED` | Fenster mit Rahmen. |
| `BORDERLESS` | Rahmenloses Fenster in Monitorgröße. |
| `EXCLUSIVE` | Exklusives Vollbild mit eigenem Videomodus. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DisplayModeController.Mode[] values()` | – | – | – | – |
| `static DisplayModeController.Mode valueOf(String name)` | – | `name` | – | – |

## `DisplayScaleTracker`

```text
final class DisplayScaleTracker
```

Verfolgt die Content-Skalierung (DPI) des Fensters und skaliert Framebuffer, UI und Schriftrasterung neu, wenn das Fenster zwischen Retina- und Standardmonitoren verschoben wird (`#5430`). Der GLFW-Callback `glfwSetWindowContentScaleCallback` ruft `onContentScaleChanged(float, float)` auf (beliebiger Thread, nur Zwischenspeicherung). Der Render-Thread ruft zu Beginn jedes Frames `beginFrame()`: Liegt eine neue Skalierung vor, wird der `State` in genau diesem Aufruf umgestellt und alle `Listener` werden benachrichtigt — Framebuffer, UI-Skalierung und Glyphen-Raster ändern sich damit innerhalb eines Frames gemeinsam. Unschärfe entsteht, wenn ein Bild für die falsche Pixeldichte hochskaliert wird; deshalb sind Framebuffer (`round(logisch × Skalierung)`) und Schrift-Rasterpixel (`round(Basispixel × Skalierung)`) stets auf die physische Auflösung ausgelegt und `State#pixelExact()` prüft das. Gleichzeitige x/y-Skalierung wird wie im Glyphen-Atlas auf das Maximum vereinheitlicht; Änderungen unter `{@value #EPSILON}` werden ignoriert. Thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `EPSILON` | `float` | `0.01` | Mindestunterschied, ab dem eine Skalierungsänderung zählt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DisplayScaleTracker(int logicalWidth, int logicalHeight, float initialScale, int baseFontPixels)` | Erzeugt den Tracker. | `logicalWidth`: Fensterbreite (logisch)<br>`logicalHeight`: Fensterhöhe (logisch)<br>`initialScale`: Startskalierung<br>`baseFontPixels`: Schriftgröße der Basisschrift bei Skalierung 1,0 | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addListener(DisplayScaleTracker.Listener listener)` | Fügt einen Empfänger hinzu. | `listener`: Empfänger | – | – |
| `void onContentScaleChanged(float scaleX, float scaleY)` | Einstieg für den GLFW-Content-Scale-Callback (merkt nur vor; angewendet wird in `beginFrame()`). | `scaleX`: horizontale Skalierung<br>`scaleY`: vertikale Skalierung | – | – |
| `void onWindowSizeChanged(int logicalWidth, int logicalHeight)` | Einstieg für den Fenstergrößen-Callback (logische Größe). | `logicalWidth`: neue Breite<br>`logicalHeight`: neue Höhe | – | – |
| `DisplayScaleTracker.State beginFrame()` | Beginnt einen Frame und wendet eine vorgemerkte Änderung vollständig an. | – | Zustand dieses Frames | – |
| `DisplayScaleTracker.State state()` | Aktueller Zustand (ohne Frame zu beginnen). | – | Zustand | – |
| `long lastChangeLatencyFrames()` | Frames zwischen Eintreffen des Callbacks und Anwendung bei der letzten Änderung (1 = im nächsten Frame). | – | Latenz in Frames | – |

## `DisplayScaleTracker.Listener`

```text
static interface DisplayScaleTracker.Listener
```

Empfänger einer Umstellung (Framebuffer neu anlegen, UI-Layout und Glyphen-Atlas neu aufbauen).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onScaleChanged(DisplayScaleTracker.State previous, DisplayScaleTracker.State current)` | Wird innerhalb von `beginFrame()` aufgerufen. | `previous`: bisheriger Zustand<br>`current`: neuer Zustand | – | – |

## `DisplayScaleTracker.State`

```text
static final record DisplayScaleTracker.State
```

Konsistenter Skalierungszustand eines Frames.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `logicalWidth` | `int` | Fensterbreite in logischen Einheiten |
| `logicalHeight` | `int` | Fensterhöhe in logischen Einheiten |
| `scale` | `float` | Content-Skalierung (1,0 = Standard, 2,0 = Retina) |
| `framebufferWidth` | `int` | Framebuffer-Breite in Pixeln |
| `framebufferHeight` | `int` | Framebuffer-Höhe in Pixeln |
| `fontRasterPixels` | `int` | Rastergröße der Basisschrift in physischen Pixeln |
| `generation` | `long` | Zähler, der bei jeder Umstellung steigt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `State(int logicalWidth, int logicalHeight, float scale, int framebufferWidth, int framebufferHeight, int fontRasterPixels, long generation)` | – | `logicalWidth`<br>`logicalHeight`<br>`scale`<br>`framebufferWidth`<br>`framebufferHeight`<br>`fontRasterPixels`<br>`generation` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `float uiScale()` | UI-Skalierung (Faktor von logischen Einheiten auf Pixel). | – | Faktor | – |
| `boolean pixelExact()` | Gibt an, ob Framebuffer und Schrift 1:1 auf die physische Pixeldichte ausgelegt sind (keine Hochskalierung, damit unscharf). | – | `true` bei exakter Abbildung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int logicalWidth()` | – | – | – | – |
| `int logicalHeight()` | – | – | – | – |
| `float scale()` | – | – | – | – |
| `int framebufferWidth()` | – | – | – | – |
| `int framebufferHeight()` | – | – | – | – |
| `int fontRasterPixels()` | – | – | – | – |
| `long generation()` | – | – | – | – |

## `DriverVersionWarning`

```text
final class DriverVersionWarning
```

Warnung bei GPU-Treibern unterhalb eines bekannten Mindeststands mit Verweis auf Aktualisierungshinweise (`#5589`). Die Versionen werden segmentweise numerisch verglichen (`21.10.0` ist neuer als `21.9`). Die Mindeststände und Links liefert der Aufrufer. Nicht belegt: das Auslesen echter Windows-Treiberversionen; die Abnahme prüft die Entscheidung mit gemeldeten Mock-Treibern.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DriverVersionWarning(List<DriverVersionWarning.MinimumDriver> minimums)` | Erstellt die Prüfung. | `minimums`: bekannte Mindeststände | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<String> check(GpuDriverBlocklist.DriverInfo driver)` | Prüft einen gemeldeten Treiber gegen die Mindeststände. | `driver`: gemeldete Treiberdaten | Warntext mit Version und Link, wenn der Treiber unterhalb des Mindeststands liegt; sonst leer | – |

## `DriverVersionWarning.MinimumDriver`

```text
static final record DriverVersionWarning.MinimumDriver
```

Mindeststand für einen Hersteller und Renderer.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `vendorContains` | `String` | Teilzeichenkette des Herstellers |
| `rendererContains` | `String` | Teilzeichenkette des Renderers |
| `minimumVersion` | `String` | kleinste unbedenkliche Treiberversion, z. B. `31.0.101.2115` |
| `updateUrl` | `String` | Verweis auf den Aktualisierungshinweis |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MinimumDriver(String vendorContains, String rendererContains, String minimumVersion, String updateUrl)` | Prüft, dass alle Felder gesetzt und die Muster nicht leer sind. | `vendorContains`<br>`rendererContains`<br>`minimumVersion`<br>`updateUrl` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String vendorContains()` | – | – | – | – |
| `String rendererContains()` | – | – | – | – |
| `String minimumVersion()` | – | – | – | – |
| `String updateUrl()` | – | – | – | – |

## `DrivingState`

```text
final enum DrivingState
```

Fahrzustand eines Fahrzeugs (`#5605`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PARKED` | Fahrzeug steht im Parkzustand. |
| `DRIVING` | Fahrzeug fährt (oder ist fahrbereit). |
| `UNKNOWN` | Zustand unbekannt; wird wie Fahrt behandelt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DrivingState[] values()` | – | – | – | – |
| `static DrivingState valueOf(String name)` | – | `name` | – | – |

## `DualSenseReportCodec`

```text
final class DualSenseReportCodec
```

Kodierer für DualSense-HID-Output-Reports (`#2428`): USB (Report-ID `0x02`, 48 Byte) und Bluetooth (Report-ID `0x31`, 78 Byte mit CRC32-Trailer) für Rumble (Haptik), adaptive Trigger, Lightbar und Player-LEDs. Beide Reports tragen dieselbe 47 Byte lange „common“-Struktur; sie beginnt im USB-Report bei Byte 1, im Bluetooth-Report bei Byte 3 (Byte 1 = Sequenz in den oberen 4 Bit, Byte 2 = Tag `0x10`). Der Bluetooth-Trailer (Byte 74–77, Little Endian) ist das Standard-CRC32 (IEEE 802.3) über das Präfix-Byte `0xA2` gefolgt von den Report-Bytes 0–73. Die Feldbelegung folgt der öffentlich dokumentierten Struktur (Linux `hid-playstation`). Zustandslos und thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `USB_REPORT_ID` | `int` | `2` | Report-ID des USB-Output-Reports. |
| `USB_REPORT_SIZE` | `int` | `48` | Länge des USB-Output-Reports in Byte. |
| `BT_REPORT_ID` | `int` | `49` | Report-ID des Bluetooth-Output-Reports. |
| `BT_REPORT_SIZE` | `int` | `78` | Länge des Bluetooth-Output-Reports in Byte (inkl. 4 Byte CRC). |
| `BT_TAG` | `int` | `16` | Tag-Byte (Byte 2) des Bluetooth-Reports. |
| `BT_CRC_SEED` | `int` | `162` | Präfix-Byte des CRC32 für Output-Reports. |
| `COMMON_SIZE` | `int` | `47` | Länge der gemeinsamen Datenstruktur. |
| `TRIGGER_PARAMETERS` | `int` | `10` | Anzahl Parameterbytes eines Trigger-Effekts. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encodeUsb(DualSenseReportCodec.Output output)` | Kodiert den 48-Byte-USB-Output-Report (`0x02`). | `output`: gewünschter Zustand | Report inkl. Report-ID an Index 0 | – |
| `static byte[] encodeBluetooth(DualSenseReportCodec.Output output, int sequence)` | Kodiert den 78-Byte-Bluetooth-Output-Report (`0x31`) inklusive CRC32-Trailer. | `output`: gewünschter Zustand<br>`sequence`: Sequenznummer (nur die unteren 4 Bit zählen) | Report inkl. Report-ID an Index 0 und CRC an Byte 74–77 | – |
| `static int bluetoothCrc(byte[] report)` | Berechnet den CRC32 eines Bluetooth-Reports: Standard-CRC32 über `0xA2` gefolgt von den Bytes 0–73. | `report`: Bluetooth-Report (mindestens `{@value #BT_REPORT_SIZE}` Byte) | CRC32 als 32-Bit-Wert | – |
| `static boolean verifyBluetooth(byte[] report)` | Prüft Report-ID, Länge und CRC32-Trailer eines Bluetooth-Reports. | `report`: Report | `true`, wenn der Trailer zum Inhalt passt | – |

## `DualSenseReportCodec.Lightbar`

```text
static final record DualSenseReportCodec.Lightbar
```

Lightbar-Farbe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `red` | `int` | Rot, 0–255 |
| `green` | `int` | Grün, 0–255 |
| `blue` | `int` | Blau, 0–255 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Lightbar(int red, int green, int blue)` | Prüft den Wertebereich. | `red`: Rot<br>`green`: Grün<br>`blue`: Blau | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int red()` | – | – | – | – |
| `int green()` | – | – | – | – |
| `int blue()` | – | – | – | – |

## `DualSenseReportCodec.Output`

```text
static final record DualSenseReportCodec.Output
```

Gewünschter Ausgabezustand; nicht gesetzte (`null`) Teile werden vom Gerät nicht verändert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rumble` | `DualSenseReportCodec.Rumble` | Rumble oder `null` |
| `rightTrigger` | `DualSenseReportCodec.Trigger` | Effekt des rechten Triggers (R2) oder `null` |
| `leftTrigger` | `DualSenseReportCodec.Trigger` | Effekt des linken Triggers (L2) oder `null` |
| `lightbar` | `DualSenseReportCodec.Lightbar` | Lightbar-Farbe oder `null` |
| `playerLeds` | `Integer` | Player-LED-Maske (Bit 0–4) oder `null` |
| `micMuted` | `Boolean` | Stumm-LED des Mikrofons an oder aus, `null` = unverändert (`#2585`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Output(DualSenseReportCodec.Rumble rumble, DualSenseReportCodec.Trigger rightTrigger, DualSenseReportCodec.Trigger leftTrigger, DualSenseReportCodec.Lightbar lightbar, Integer playerLeds, Boolean micMuted)` | Prüft die LED-Maske. | `rumble`: Rumble<br>`rightTrigger`: rechter Trigger<br>`leftTrigger`: linker Trigger<br>`lightbar`: Lightbar<br>`playerLeds`: LED-Maske<br>`micMuted`: Stumm-LED | – |
| `Output(DualSenseReportCodec.Rumble rumble, DualSenseReportCodec.Trigger rightTrigger, DualSenseReportCodec.Trigger leftTrigger, DualSenseReportCodec.Lightbar lightbar, Integer playerLeds)` | Zustand ohne Stumm-LED. | `rumble`: Rumble<br>`rightTrigger`: rechter Trigger<br>`leftTrigger`: linker Trigger<br>`lightbar`: Lightbar<br>`playerLeds`: LED-Maske | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DualSenseReportCodec.Output withMicMuted(boolean value)` | Kopie mit Stumm-LED. | `value`: LED an oder aus | neuer Zustand | – |
| `static DualSenseReportCodec.Output none()` | Liefert einen Zustand ohne Änderungen. | – | leerer Zustand | – |
| `DualSenseReportCodec.Output withRumble(DualSenseReportCodec.Rumble value)` | Kopie mit Rumble. | `value`: Motorstärken | neuer Zustand | – |
| `DualSenseReportCodec.Output withRightTrigger(DualSenseReportCodec.Trigger value)` | Kopie mit Effekt für den rechten Trigger. | `value`: Effekt | neuer Zustand | – |
| `DualSenseReportCodec.Output withLeftTrigger(DualSenseReportCodec.Trigger value)` | Kopie mit Effekt für den linken Trigger. | `value`: Effekt | neuer Zustand | – |
| `DualSenseReportCodec.Output withLightbar(DualSenseReportCodec.Lightbar value)` | Kopie mit Lightbar-Farbe. | `value`: Farbe | neuer Zustand | – |
| `DualSenseReportCodec.Output withPlayerLeds(int mask)` | Kopie mit Player-LED-Maske. | `mask`: Maske (Bit 0–4) | neuer Zustand | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `DualSenseReportCodec.Rumble rumble()` | – | – | – | – |
| `DualSenseReportCodec.Trigger rightTrigger()` | – | – | – | – |
| `DualSenseReportCodec.Trigger leftTrigger()` | – | – | – | – |
| `DualSenseReportCodec.Lightbar lightbar()` | – | – | – | – |
| `Integer playerLeds()` | – | – | – | – |
| `Boolean micMuted()` | – | – | – | – |

## `DualSenseReportCodec.Rumble`

```text
static final record DualSenseReportCodec.Rumble
```

Motorstärken der Haptik (Rumble).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `left` | `int` | linker (großer) Motor, 0–255 |
| `right` | `int` | rechter (kleiner) Motor, 0–255 |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rumble(int left, int right)` | Prüft den Wertebereich. | `left`: linker Motor<br>`right`: rechter Motor | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int left()` | – | – | – | – |
| `int right()` | – | – | – | – |

## `DualSenseReportCodec.Trigger`

```text
static final record DualSenseReportCodec.Trigger
```

Effekt eines adaptiven Triggers: Modus plus zehn Parameterbytes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mode` | `int` | Effektmodus (z. B. `0x00` aus, `0x01` Widerstand, `0x02` Puls) |
| `parameters` | `byte[]` | bis zu zehn Parameterbytes (fehlende werden mit 0 aufgefüllt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Trigger(int mode, byte[] parameters)` | Prüft und kopiert die Parameter. | `mode`: Effektmodus<br>`parameters`: Parameterbytes | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DualSenseReportCodec.Trigger off()` | Liefert den ausgeschalteten Trigger. | – | Effekt „aus“ | – |
| `byte[] parameters()` | Liefert eine Kopie der Parameterbytes. | – | zehn Parameterbytes | – |
| `boolean equals(Object other)` | – | `other` | – | – |
| `int hashCode()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `int mode()` | – | – | – | – |

## `EInkImage`

```text
final record EInkImage
```

Graustufenbild eines E-Ink-Panels (`#5604`), zeilenweise von oben, je Pixel ein Byte (0 = schwarz).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `width` | `int` | Breite in Pixeln |
| `height` | `int` | Höhe in Pixeln |
| `gray` | `byte[]` | Grauwerte, Länge `width * height`; wird beim Erzeugen kopiert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EInkImage(int width, int height, byte[] gray)` | Prüft die Maße und kopiert die Daten. | `width`<br>`height`<br>`gray` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] gray()` | Liefert eine Kopie der Grauwerte. | – | Grauwerte | – |
| `int at(int x, int y)` | Liefert einen Grauwert. | `x`: Spalte<br>`y`: Zeile (von oben) | Wert 0–255 | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int width()` | – | – | – | – |
| `int height()` | – | – | – | – |

## `EInkPanelSimulator`

```text
final class EInkPanelSimulator
```

Vereinfachtes Panel-Modell eines E-Ink-Displays (`#5604`). Die schnelle Wellenform lässt einen Anteil `residual` des alten Bildes stehen (Ghosting); die löschende Wellenform treibt die Pixel erst in die Sättigung (schwarz, weiß) und setzt danach exakt den Zielwert. Kein Modell eines konkreten Gerätes.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EInkPanelSimulator(int width, int height, double residual)` | Erzeugt ein weißes Panel. | `width`: Breite<br>`height`: Höhe<br>`residual`: Rückstandsanteil der schnellen Wellenform, 0 bis unter 1 | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void drive(EInkImage target, int x, int y, int w, int h, EInkPanelSimulator.Waveform waveform)` | Steuert einen Ausschnitt an. | `target`: vollständiges Zielbild in Panelgröße<br>`x`: linke Kante<br>`y`: obere Kante<br>`w`: Breite (wird am Rand gekappt)<br>`h`: Höhe (wird am Rand gekappt)<br>`waveform`: Wellenform | – | – |
| `double maxGhost(EInkImage expected)` | Größte Abweichung zwischen Anzeige und Sollbild (Ghosting-Maß). | `expected`: Sollbild | maximale Grauwertdifferenz, 0 = artefaktfrei | – |

## `EInkPanelSimulator.Waveform`

```text
static final enum EInkPanelSimulator.Waveform
```

Ansteuerung eines Bereichs.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FAST` | Schnell, ohne Löschen; hinterlässt Geisterbilder. |
| `CLEARING` | Mit Löschphase; ohne Rückstände. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EInkPanelSimulator.Waveform[] values()` | – | – | – | – |
| `static EInkPanelSimulator.Waveform valueOf(String name)` | – | `name` | – | – |

## `EInkRefreshController`

```text
final class EInkRefreshController
```

Teil-Refresh-Steuerung für E-Ink (`#5604`): vergleicht das neue Bild kachelweise mit dem zuletzt gezeigten und steuert nur geänderte Kacheln an, und zwar löschend, damit keine Geisterbilder entstehen. Nach `fullRefreshInterval` Teil-Refreshes folgt vorsorglich ein Voll-Refresh (bei echten Panels nötig).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EInkRefreshController(EInkPanelSimulator panel, int fullRefreshInterval)` | Erzeugt die Steuerung. | `panel`: Panel<br>`fullRefreshInterval`: Teil-Refreshes bis zum nächsten Voll-Refresh, mindestens 1 | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long show(EInkImage image)` | Zeigt ein Bild an. | `image`: neues Bild in Panelgröße | Anzahl angesteuerter Pixel (0 bei unverändertem Bild) | – |

## `EInkRenderProfile`

```text
final record EInkRenderProfile
```

Renderprofil für E-Ink-Lesegeräte (`#5604`): wandelt ein RGBA-Bild der Engine in Graustufen mit geordnetem 4×4-Bayer-Dithering. Geordnetes Dithering ist ortsfest: unveränderte Bildbereiche ergeben unveränderte Ausgabepixel, sodass ein Teil-Refresh nur die wirklich geänderten Kacheln anfassen muss.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `levels` | `int` | Anzahl darstellbarer Graustufen (2 bis 256, typisch 16) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EInkRenderProfile(int levels)` | Prüft die Stufenzahl. | `levels` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `EInkImage convert(ByteBuffer rgba, int width, int height, boolean bottomUp)` | Wandelt RGBA-Pixel um. | `rgba`: RGBA-Daten ab Position 0, `width * height * 4` Bytes<br>`width`: Breite<br>`height`: Höhe<br>`bottomUp`: `true`, wenn die erste Zeile die unterste ist (`glReadPixels`) | Graustufenbild, oberste Zeile zuerst | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int levels()` | – | – | – | – |

## `EmergencySaveHook`

```text
final class EmergencySaveHook
```

Notsicherung beim Wechsel in den Hintergrund (`#5476`). Die Methode `onBackground()` kehrt erst zurück, wenn der Schnellspeicherstand vollständig auf dem Datenträger liegt. Ablauf: Bytes erzeugen, in eine Temp-Datei im Zielverzeichnis schreiben, `force(true)`, danach atomar per `ATOMIC_MOVE` über das Ziel verschieben. Liegt die Gesamtdauer über dem Zeitbudget, wird die Temp-Datei verworfen und der bisherige Stand bleibt unverändert. Ein Fehler wirkt genauso. Der Encoder ist bewusst ein Callback: Dieses Paket darf nur von `core` abhängen, der eigentliche Spielstand-Codec liegt in `state`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EmergencySaveHook(Path target, EmergencySaveHook.Encoder encoder, Duration budget, MonotonicClock clock)` | Erzeugt die Notsicherung. | `target`: Zieldatei des Schnellspeicherstands; das Verzeichnis muss beschreibbar sein<br>`encoder`: erzeugt die Bytes des Spielstands<br>`budget`: zulässige Gesamtdauer; muss positiv sein (z. B. das OS-Zeitbudget beim Hintergrundwechsel)<br>`clock`: monotone Uhr zur Zeitmessung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `EmergencySaveHook.Result onBackground()` | Führt die Notsicherung synchron aus. Ruft der Host dies beim Hintergrundwechsel auf, ist danach der Stand auf dem Datenträger, bevor das Betriebssystem den Prozess beenden darf. | – | Ausgang und gemessene Dauer; wirft keine Ausnahme | – |

## `EmergencySaveHook.Encoder`

```text
static interface EmergencySaveHook.Encoder
```

Erzeugt die Bytes des Schnellspeicherstands im Hintergrundmoment.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] encode()` | Kodiert den aktuellen Spielzustand. | – | vollständige Speicherdatei als Bytes | `IOException`: wenn die Kodierung fehlschlägt |

## `EmergencySaveHook.Outcome`

```text
static final enum EmergencySaveHook.Outcome
```

Ausgang einer Notsicherung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SAVED` | Neuer Stand liegt vollständig und atomar auf dem Ziel. |
| `OVERRUN` | Zeitbudget überschritten; der vorherige Stand blieb unverändert. |
| `FAILED` | Kodierung oder Schreiben fehlgeschlagen; der vorherige Stand blieb unverändert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EmergencySaveHook.Outcome[] values()` | – | – | – | – |
| `static EmergencySaveHook.Outcome valueOf(String name)` | – | `name` | – | – |

## `EmergencySaveHook.Result`

```text
static final record EmergencySaveHook.Result
```

Ergebnis eines Hintergrundwechsels.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `outcome` | `EmergencySaveHook.Outcome` | Ausgang der Notsicherung |
| `elapsedNanos` | `long` | gemessene Gesamtdauer in Nanosekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(EmergencySaveHook.Outcome outcome, long elapsedNanos)` | – | `outcome`<br>`elapsedNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `EmergencySaveHook.Outcome outcome()` | – | – | – | – |
| `long elapsedNanos()` | – | – | – | – |

## `EosNative`

```text
interface EosNative extends AutoCloseable
```

Java-Sicht auf die benötigte Teilmenge des Epic-Online-Services-SDK (`#2837`): Plattform-Lebenszyklus (`EOS_Initialize`/`EOS_Platform_Tick`), die Interface-Handles `EOS_HAchievements` und `EOS_HPlayerDataStorage` sowie deren Operationen. Handles sind opake, von `0` verschiedene `long`-Werte; `0` bedeutet „ungültig“. Implementierungen binden das SDK nativ (`EOSSDK-Win64-Shipping`, `libEOSSDK-Mac-Shipping.dylib`, `libEOSSDK-Linux-Shipping.so`); Tests nutzen Mock-Handles. Operationen dürfen `StoreSdkException` werfen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean initialize()` | Initialisiert das SDK und erzeugt die Plattform (`EOS_Initialize`, `EOS_Platform_Create`). | – | `true`, wenn bereit | – |
| `void tick()` | Treibt das SDK an (`EOS_Platform_Tick`). | – | – | – |
| `String productUserId()` | Liefert die Product-User-ID. | – | ID | – |
| `long achievementsHandle()` | Liefert das Achievements-Interface-Handle. | – | Handle oder `0` | – |
| `long storageHandle()` | Liefert das PlayerDataStorage-Interface-Handle. | – | Handle oder `0` | – |
| `void unlockAchievement(long achievements, String id)` | Schaltet ein Achievement frei. | `achievements`: Achievements-Handle<br>`id`: Achievement-ID | – | – |
| `boolean isUnlocked(long achievements, String id)` | Fragt ein Achievement ab. | `achievements`: Achievements-Handle<br>`id`: Achievement-ID | `true`, wenn freigeschaltet | – |
| `void writeFile(long storage, String name, byte[] data)` | Schreibt eine Datei in den Player-Data-Storage. | `storage`: Storage-Handle<br>`name`: Dateiname<br>`data`: Inhalt | – | – |
| `Optional<byte[]> readFile(long storage, String name)` | Liest eine Datei aus dem Player-Data-Storage. | `storage`: Storage-Handle<br>`name`: Dateiname | Inhalt oder leer | – |
| `void close()` | Gibt die Plattform frei (`EOS_Platform_Release`, `EOS_Shutdown`). | – | – | – |

## `EosStorefrontProvider`

```text
final class EosStorefrontProvider implements StoreSdkBridge, AutoCloseable
```

Epic-Online-Services-Adapter (`#2837`) für plattformübergreifende Cloud-Saves, Achievements und Player-Data-Storage über `EosNative`. Als `StoreSdkBridge` verhält er sich identisch zu den übrigen Store-Adaptern (Vertrag: `StoreSdkBridgeContract`); ein ungültiges Interface-Handle oder ein fehlender Native-Layer meldet `StoreSdkException` bzw. `initialize()` `false` und löst den Offline-Fallback aus. Cloud-Locks: Schreib- und Lesezugriffe auf denselben Slot werden über einen Lock je Dateiname serialisiert, sodass nebenläufige `cloudWrite`-Aufrufe nie zu gemischten Inhalten führen. Thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LIBRARY_CANDIDATES` | `List<String>` | – | Kandidaten für den SDK-Bibliotheksnamen (Windows, macOS, Linux). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EosStorefrontProvider(EosNative nativeSdk)` | Erzeugt den Adapter. | `nativeSdk`: Native-Layer oder `null`, wenn das SDK nicht ladbar ist (dann Offline-Fallback) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `StorefrontKind kind()` | – | – | – | – |
| `boolean initialize()` | – | – | – | – |
| `void pump()` | Treibt das SDK an (`EOS_Platform_Tick`); einmal pro Frame aufrufen. | – | – | – |
| `String userId()` | – | – | – | – |
| `void setAchievement(String storeAchievementId)` | – | `storeAchievementId` | – | – |
| `boolean achievement(String storeAchievementId)` | – | `storeAchievementId` | – | – |
| `void cloudWrite(String name, byte[] data)` | – | `name`<br>`data` | – | – |
| `Optional<byte[]> cloudRead(String name)` | – | `name` | – | – |
| `boolean overlayActive()` | – | – | – | – |
| `List<StorefrontService.WorkshopItem> subscribedItems()` | – | – | – | – |
| `StorefrontService.WorkshopItem publishItem(String title, byte[] content)` | – | `title`<br>`content` | – | – |
| `void close()` | – | – | – | – |

## `FfmSteamInputNative`

```text
final class FfmSteamInputNative implements SteamInputNative
```

`SteamInputNative` über die C-Flat-API der Steam-Bibliothek (`SteamAPI_ISteamInput_*`), dynamisch per FFM gebunden (`#2435`); es gibt keine harte Laufzeitabhängigkeit auf Steam. `loadDefault()` versucht `steam_api64`, `libsteam_api.dylib` und `libsteam_api.so` und liefert `Optional#empty()`, wenn keine Bibliothek ladbar ist oder ein benötigtes Symbol fehlt. `load(Function)` bindet an eine beliebige Symboltabelle (Tests, eigene Lader). Alle Aufrufe gehen über `ForeignFunctions` (reflektives FFM). Nicht thread-sicher; Steam Input gehört auf den Hauptthread.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LIBRARY_CANDIDATES` | `List<String>` | – | Kandidaten für den Bibliotheksnamen (Windows, macOS, Linux). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<SteamInputNative> loadDefault()` | Lädt die Steam-Bibliothek aus den Standardkandidaten. | – | Bindung oder leer, wenn Steam nicht vorhanden ist | – |
| `static Optional<SteamInputNative> load(Function<String, Optional<Object>> symbols)` | Bindet `ISteamInput` an eine Symboltabelle. | `symbols`: liefert zu einem Symbolnamen die Adresse (`MemorySegment`) oder leer | Bindung oder leer, wenn Accessor oder ein benötigtes Symbol fehlt | – |
| `boolean init()` | – | – | – | – |
| `void runFrame()` | – | – | – | – |
| `long actionSetHandle(String name)` | – | `name` | – | – |
| `void activateActionSet(long controller, long actionSet)` | – | `controller`<br>`actionSet` | – | – |
| `long digitalActionHandle(String name)` | – | `name` | – | – |
| `long analogActionHandle(String name)` | – | `name` | – | – |
| `SteamInputNative.DigitalActionData digitalActionData(long controller, long action)` | – | `controller`<br>`action` | – | – |
| `SteamInputNative.AnalogActionData analogActionData(long controller, long action)` | – | `controller`<br>`action` | – | – |
| `SteamInputNative.MotionData motionData(long controller)` | – | `controller` | – | – |
| `long[] connectedControllers()` | – | – | – | – |
| `void close()` | – | – | – | – |

## `FileDialog`

```text
interface FileDialog
```

Datei- und Ordnerauswahl über das Betriebssystem (`#5454`, `#5453`). Alle Methoden blockieren, bis der Nutzer auswählt oder abbricht, und gehören deshalb nicht auf den Render- oder Hauptthread. Ein Abbruch ist keine Ausnahme, sondern ein leeres Ergebnis.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<Path> openFile(String title, Path startDir, FileDialogFilter filter)` | Zeigt einen Öffnen-Dialog. | `title`: Titel<br>`startDir`: Startordner oder `null`<br>`filter`: Dateifilter oder `null` für alle Dateien | gewählte Datei oder leer bei Abbruch | `IOException`: wenn der Dialog nicht angezeigt werden konnte |
| `Optional<Path> saveFile(String title, Path startDir, FileDialogFilter filter)` | Zeigt einen Speichern-Dialog. | `title`: Titel<br>`startDir`: Startordner oder `null`<br>`filter`: Dateifilter oder `null` | Zieldatei oder leer bei Abbruch | `IOException`: wenn der Dialog nicht angezeigt werden konnte |
| `Optional<Path> chooseDirectory(String title, Path startDir)` | Zeigt einen Ordner-Dialog. | `title`: Titel<br>`startDir`: Startordner oder `null` | gewählter Ordner oder leer bei Abbruch | `IOException`: wenn der Dialog nicht angezeigt werden konnte |

## `FileDialogFilter`

```text
final record FileDialogFilter
```

Dateifilter für Öffnen- und Speichern-Dialoge (`#5454`, `#5453`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `description` | `String` | Beschreibung im Dialog, z. B. `vJava-Skripte` |
| `patterns` | `List<String>` | Glob-Muster der Form `*.endung` |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VJAVA` | `FileDialogFilter` | – | Filter für vJava-Skripte (`*.vjava`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FileDialogFilter(String description, List<String> patterns)` | Prüft die Angaben und kopiert die Muster. | `description`<br>`patterns` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> extensions()` | Liefert die Endungen ohne Stern und Punkt in Kleinbuchstaben. | – | z. B. `[vjava]` | – |
| `boolean accepts(String fileName)` | Prüft, ob ein Dateiname zum Filter passt (ohne Beachtung der Groß- und Kleinschreibung). | `fileName`: Dateiname | `true` bei Übereinstimmung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String description()` | – | – | – | – |
| `List<String> patterns()` | – | – | – | – |

## `FileDialogs`

```text
final class FileDialogs
```

Wählt den passenden `FileDialog` für die Laufumgebung (`#5453`, `#5454`). In einer Flatpak- oder Snap-Sandbox ist das XDG-Desktop-Portal der einzige erlaubte Weg zu Dateien außerhalb der Sandbox; sonst kommen die Dialoge des Betriebssystems zum Einsatz.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FileDialogs.Sandbox detectSandbox(Map<String, String> env, Predicate<Path> exists)` | Erkennt die Sandbox. | `env`: Umgebungsvariablen<br>`exists`: prüft, ob eine Datei existiert (z. B. `/.flatpak-info`) | Sandbox-Art | – |
| `static FileDialog forSandbox(FileDialogs.Sandbox sandbox)` | Liefert den Dialog für eine Umgebung. | `sandbox`: Sandbox-Art | Portal-Dialog in Flatpak und Snap, sonst der native Dialog des Systems | – |
| `static FileDialog forCurrentProcess()` | Liefert den Dialog für den laufenden Prozess. | – | passender Dialog | – |

## `FileDialogs.Sandbox`

```text
static final enum FileDialogs.Sandbox
```

Art der Sandbox des Prozesses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Keine Sandbox. |
| `FLATPAK` | Flatpak. |
| `SNAP` | Snap. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FileDialogs.Sandbox[] values()` | – | – | – | – |
| `static FileDialogs.Sandbox valueOf(String name)` | – | `name` | – | – |

## `FoldPostureListener`

```text
final class FoldPostureListener
```

Wertet Scharnierzustände faltbarer Geräte aus und ordnet Bühne und Textbox je Haltung an (`#5529`). Ein halb geöffnetes Gerät mit horizontalem Scharnier gilt als `Posture#TABLETOP`. Im Tabletop-Modus liegt die Textbox immer in der unteren Displayhälfte, die Bühne in der oberen. Die Scharnier-Eingabe entspricht dem Jetpack-WindowManager-`FoldingFeature` und wird hier als eigener Record übergeben. Nicht belegt: Die Abnahme verlangt die Prüfung im Tabletop-Emulator. Ohne Emulator prüft der Test nur die berechnete Anordnung für simulierte Scharniere.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FoldPostureListener()` | Erzeugt den Listener im Zustand `Posture#FLAT`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addListener(Consumer<FoldPostureListener.Posture> listener)` | Registriert einen Empfänger für Haltungswechsel. | `listener`: Empfänger, wird bei jedem Wechsel mit der neuen Haltung aufgerufen | – | – |
| `FoldPostureListener.Posture update(FoldPostureListener.Hinge hinge)` | Übernimmt einen neuen Scharnierzustand und benachrichtigt bei Änderung die Empfänger. | `hinge`: neuer Zustand | ermittelte Haltung | – |
| `FoldPostureListener.Posture current()` | Liefert die zuletzt ermittelte Haltung. | – | Haltung | – |
| `static FoldPostureListener.Posture postureOf(FoldPostureListener.Hinge hinge)` | Ermittelt die Haltung aus dem Scharnierzustand. | `hinge`: Scharnierzustand | Haltung | – |
| `static FoldPostureListener.Layout layout(FoldPostureListener.Posture posture, FoldPostureListener.Hinge hinge, int width, int height)` | Ordnet Bühne und Textbox für Haltung und Scharnier an. Im Tabletop-Modus beginnt die Textbox bei `max(Scharnier, Höhe / 2)`. Sie liegt damit immer in der unteren Displayhälfte, auch bei einem Scharnier nahe am oberen Rand. Im Buch-Modus teilen sich Bühne und Textbox die Breite. Flach liegt die Textbox am unteren Rand auf einem Viertel der Höhe. | `posture`: Haltung<br>`hinge`: Scharnierzustand (wird nur im Tabletop- und Buch-Modus genutzt)<br>`width`: Displaybreite, positiv<br>`height`: Displayhöhe, positiv | Anordnung | `IllegalArgumentException`: bei nicht positiver Größe |

## `FoldPostureListener.Bounds`

```text
static final record FoldPostureListener.Bounds
```

Rechteck in Display-Pixeln.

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
| `Bounds(int x, int y, int width, int height)` | – | `x`<br>`y`<br>`width`<br>`height` | – |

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

## `FoldPostureListener.Hinge`

```text
static final record FoldPostureListener.Hinge
```

Scharnierzustand.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `orientation` | `FoldPostureListener.Orientation` | Ausrichtung des Scharniers |
| `halfOpened` | `boolean` | `true` bei halb geöffnetem Gerät |
| `positionPx` | `int` | Lage des Scharniers in Pixeln, von oben bzw. links gezählt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hinge(FoldPostureListener.Orientation orientation, boolean halfOpened, int positionPx)` | Prüft, dass die Ausrichtung gesetzt ist. | `orientation`<br>`halfOpened`<br>`positionPx` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `FoldPostureListener.Orientation orientation()` | – | – | – | – |
| `boolean halfOpened()` | – | – | – | – |
| `int positionPx()` | – | – | – | – |

## `FoldPostureListener.Layout`

```text
static final record FoldPostureListener.Layout
```

Anordnung von Bühne und Textbox.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `stage` | `FoldPostureListener.Bounds` | Bereich der Bühne |
| `textBox` | `FoldPostureListener.Bounds` | Bereich der Textbox |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Layout(FoldPostureListener.Bounds stage, FoldPostureListener.Bounds textBox)` | – | `stage`<br>`textBox` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `FoldPostureListener.Bounds stage()` | – | – | – | – |
| `FoldPostureListener.Bounds textBox()` | – | – | – | – |

## `FoldPostureListener.Orientation`

```text
static final enum FoldPostureListener.Orientation
```

Ausrichtung des Scharniers.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HORIZONTAL` | Waagerechtes Scharnier (Tabletop). |
| `VERTICAL` | Senkrechtes Scharnier (Buch). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FoldPostureListener.Orientation[] values()` | – | – | – | – |
| `static FoldPostureListener.Orientation valueOf(String name)` | – | `name` | – | – |

## `FoldPostureListener.Posture`

```text
static final enum FoldPostureListener.Posture
```

Haltung des Geräts.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FLAT` | Flach oder nicht gefaltet. |
| `TABLETOP` | Halb geöffnet, waagerechtes Scharnier. |
| `BOOK` | Halb geöffnet, senkrechtes Scharnier. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FoldPostureListener.Posture[] values()` | – | – | – | – |
| `static FoldPostureListener.Posture valueOf(String name)` | – | `name` | – | – |

## `ForceFeedbackBackend`

```text
interface ForceFeedbackBackend extends AutoCloseable
```

SPI eines physischen Force-Feedback-Geräts (`#2440`): DirectInput (Windows), `evdev ff_effect` (Linux) oder ForceFeedback (macOS). Der `ForceFeedbackDriver` berechnet Kräfte und Hüllkurven; das Backend überträgt nur Handles und Kraftwerte. Headless-Referenz: `SimulatedForceFeedbackBackend`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Namen des Backends. | – | Name (z. B. `directinput`, `evdev`, `macos-ff`) | – |
| `boolean connected()` | Ob das Gerät noch angeschlossen ist. | – | `false` nach Disconnect | – |
| `long upload(ForceFeedbackEffect effect)` | Legt einen Effekt im Gerät an. | `effect`: Effekt | natives Handle | `IllegalStateException`: wenn das Gerät getrennt ist |
| `void setForce(long handle, double force)` | Setzt die aktuelle Kraft eines Effekts. | `handle`: natives Handle<br>`force`: Kraft in `[-1, 1]` | – | – |
| `void destroy(long handle)` | Gibt ein natives Handle frei. Darf bei getrenntem Gerät eine `RuntimeException` werfen. | `handle`: natives Handle | – | – |
| `void close()` | Schließt das Gerät. | – | – | – |

## `ForceFeedbackDriver`

```text
final class ForceFeedbackDriver implements AutoCloseable
```

Force-Feedback-Treiber (`#2440`): spielt `ForceFeedbackEffect`s auf einem `ForceFeedbackBackend` ab. Der Treiber verwaltet die Effektuhr, berechnet je Tick die Kraft jedes Effekts samt Hüllkurve (Attack, Sustain, Fade), klammert die Einzelkräfte und die Summe sicher auf `[-1.0, 1.0]` und gibt native Handles frei, sobald ein Effekt endet, gestoppt wird oder das Gerät getrennt wurde. Thread-sicher (alle Methoden synchronisiert).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ForceFeedbackDriver(ForceFeedbackBackend backend)` | Erzeugt den Treiber. | `backend`: Geräte-Backend | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long play(ForceFeedbackEffect effect)` | Startet einen Effekt. | `effect`: Effekt | Treiber-Handle (stabil, wird nie wiederverwendet) | `IllegalStateException`: wenn das Gerät getrennt ist |
| `boolean stop(long handle)` | Stoppt einen Effekt und gibt sein Handle frei. | `handle`: Treiber-Handle | `true`, wenn der Effekt noch lief | – |
| `boolean isActive(long handle)` | Ob ein Effekt noch läuft. | `handle`: Treiber-Handle | `true`, wenn aktiv | – |
| `int activeCount()` | Liefert die Anzahl laufender Effekte. | – | Anzahl | – |
| `void onDeviceDisconnected()` | Meldet den Verlust des Geräts (z. B. aus einem Hot-Plug-Callback): alle Handles werden freigegeben. | – | – | – |
| `double advance(long deltaMillis, double position, double velocity)` | Schreitet die Effektuhr voran, berechnet alle Kräfte und überträgt sie an das Gerät. Beendete Effekte werden entfernt. Ist das Gerät getrennt, werden alle Handles freigegeben. | `deltaMillis`: Zeitschritt in Millisekunden<br>`position`: Achsposition in `[-1, 1]`<br>`velocity`: Achsgeschwindigkeit | Gesamtkraft in `[-1.0, 1.0]` | – |
| `void close()` | – | – | – | – |

## `ForceFeedbackEffect`

```text
sealed interface ForceFeedbackEffect
```

Ein Force-Feedback-Effekt für Lenkräder und Joysticks (`#2440`): `ConstantForce`, `Spring`, `Damper`, `PeriodicSine` und `Ramp`. Jeder Effekt berechnet seine Kraft zum Zeitpunkt `t` (Millisekunden seit Start) normiert auf `[-1.0, 1.0]`; die `Envelope` (Attack, Sustain, Fade) skaliert die Stärke. Ungültige Werte (NaN, unendlich, außerhalb des Bereichs) werden niemals weitergegeben, sondern sicher geklammert.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `INFINITE` | `long` | `-1` | Dauer eines Effekts, der erst per `ForceFeedbackDriver#stop(long)` endet. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long durationMillis()` | Liefert die Effektdauer. | – | Millisekunden oder `INFINITE` | – |
| `ForceFeedbackEffect.Envelope envelope()` | Liefert die Hüllkurve. | – | Hüllkurve | – |
| `double rawForce(long elapsedMillis, double position, double velocity)` | Berechnet die Kraft ohne Hüllkurve. | `elapsedMillis`: Zeit seit Start<br>`position`: Achsposition in `[-1, 1]` (nur für Federn)<br>`velocity`: Achsgeschwindigkeit in Einheiten/s (nur für Dämpfer) | Rohkraft (kann außerhalb von `[-1, 1]` liegen) | – |
| `double force(long elapsedMillis, double position, double velocity)` | Berechnet die endgültige, geklammerte Kraft inklusive Hüllkurve. | `elapsedMillis`: Zeit seit Start<br>`position`: Achsposition<br>`velocity`: Achsgeschwindigkeit | Kraft in `[-1.0, 1.0]` (NaN wird zu `0`) | – |
| `static double clamp(double value)` | Klammert auf `[-1.0, 1.0]`; NaN wird zu `0`. | `value`: Wert | geklammerter Wert | – |
| `static double clampUnit(double value)` | – | `value` | – | – |

## `ForceFeedbackEffect.ConstantForce`

```text
static final record ForceFeedbackEffect.ConstantForce implements ForceFeedbackEffect
```

Konstante Kraft.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `level` | `double` | Stärke (wird beim Auswerten geklammert) |
| `durationMillis` | `long` | Dauer |
| `envelope` | `ForceFeedbackEffect.Envelope` | Hüllkurve |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ConstantForce(double level, long durationMillis, ForceFeedbackEffect.Envelope envelope)` | – | `level`<br>`durationMillis`<br>`envelope` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double rawForce(long elapsedMillis, double position, double velocity)` | – | `elapsedMillis`<br>`position`<br>`velocity` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double level()` | – | – | – | – |
| `long durationMillis()` | – | – | – | – |
| `ForceFeedbackEffect.Envelope envelope()` | – | – | – | – |

## `ForceFeedbackEffect.Damper`

```text
static final record ForceFeedbackEffect.Damper implements ForceFeedbackEffect
```

Dämpfung proportional zur Geschwindigkeit.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `coefficient` | `double` | Dämpfungskonstante |
| `durationMillis` | `long` | Dauer |
| `envelope` | `ForceFeedbackEffect.Envelope` | Hüllkurve |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Damper(double coefficient, long durationMillis, ForceFeedbackEffect.Envelope envelope)` | – | `coefficient`<br>`durationMillis`<br>`envelope` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double rawForce(long elapsedMillis, double position, double velocity)` | – | `elapsedMillis`<br>`position`<br>`velocity` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double coefficient()` | – | – | – | – |
| `long durationMillis()` | – | – | – | – |
| `ForceFeedbackEffect.Envelope envelope()` | – | – | – | – |

## `ForceFeedbackEffect.Envelope`

```text
static final record ForceFeedbackEffect.Envelope
```

Hüllkurve eines Effekts: Anstieg (Attack), Plateau (Sustain), Abfall (Fade).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `attackLevel` | `double` | Startstärke des Anstiegs in `[0, 1]` |
| `attackMillis` | `long` | Dauer des Anstiegs in Millisekunden (`0` = kein Anstieg) |
| `fadeLevel` | `double` | Endstärke des Abfalls in `[0, 1]` |
| `fadeMillis` | `long` | Dauer des Abfalls am Effektende in Millisekunden (`0` = kein Abfall) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NONE` | `ForceFeedbackEffect.Envelope` | – | Hüllkurve ohne Anstieg und Abfall. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Envelope(double attackLevel, long attackMillis, double fadeLevel, long fadeMillis)` | Klammert Pegel auf `[0, 1]` und negative Dauern auf `0`. | `attackLevel`: Startstärke<br>`attackMillis`: Anstiegsdauer<br>`fadeLevel`: Endstärke<br>`fadeMillis`: Abfalldauer | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double gain(long elapsedMillis, long durationMillis)` | Berechnet den Skalierungsfaktor der Hüllkurve. | `elapsedMillis`: Zeit seit Effektstart<br>`durationMillis`: Effektdauer oder `ForceFeedbackEffect#INFINITE` | Faktor in `[0, 1]` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double attackLevel()` | – | – | – | – |
| `long attackMillis()` | – | – | – | – |
| `double fadeLevel()` | – | – | – | – |
| `long fadeMillis()` | – | – | – | – |

## `ForceFeedbackEffect.PeriodicSine`

```text
static final record ForceFeedbackEffect.PeriodicSine implements ForceFeedbackEffect
```

Sinusschwingung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `magnitude` | `double` | Amplitude |
| `offset` | `double` | Gleichanteil |
| `phaseDegrees` | `double` | Startphase in Grad |
| `periodMillis` | `long` | Periodendauer (muss positiv sein, sonst Kraft `offset`) |
| `durationMillis` | `long` | Dauer |
| `envelope` | `ForceFeedbackEffect.Envelope` | Hüllkurve |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PeriodicSine(double magnitude, double offset, double phaseDegrees, long periodMillis, long durationMillis, ForceFeedbackEffect.Envelope envelope)` | – | `magnitude`<br>`offset`<br>`phaseDegrees`<br>`periodMillis`<br>`durationMillis`<br>`envelope` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double rawForce(long elapsedMillis, double position, double velocity)` | – | `elapsedMillis`<br>`position`<br>`velocity` | – | – |
| `double force(long elapsedMillis, double position, double velocity)` | – | `elapsedMillis`<br>`position`<br>`velocity` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double magnitude()` | – | – | – | – |
| `double offset()` | – | – | – | – |
| `double phaseDegrees()` | – | – | – | – |
| `long periodMillis()` | – | – | – | – |
| `long durationMillis()` | – | – | – | – |
| `ForceFeedbackEffect.Envelope envelope()` | – | – | – | – |

## `ForceFeedbackEffect.Ramp`

```text
static final record ForceFeedbackEffect.Ramp implements ForceFeedbackEffect
```

Linearer Verlauf von `start` nach `end` über die Effektdauer.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `start` | `double` | Stärke am Anfang |
| `end` | `double` | Stärke am Ende |
| `durationMillis` | `long` | Dauer (muss positiv sein) |
| `envelope` | `ForceFeedbackEffect.Envelope` | Hüllkurve |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Ramp(double start, double end, long durationMillis, ForceFeedbackEffect.Envelope envelope)` | – | `start`<br>`end`<br>`durationMillis`<br>`envelope` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double rawForce(long elapsedMillis, double position, double velocity)` | – | `elapsedMillis`<br>`position`<br>`velocity` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double start()` | – | – | – | – |
| `double end()` | – | – | – | – |
| `long durationMillis()` | – | – | – | – |
| `ForceFeedbackEffect.Envelope envelope()` | – | – | – | – |

## `ForceFeedbackEffect.Spring`

```text
static final record ForceFeedbackEffect.Spring implements ForceFeedbackEffect
```

Federkraft zur Mittelstellung, mit Totzone.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `coefficient` | `double` | Federkonstante (Kraft je Auslenkung) |
| `deadBand` | `double` | Totzone um die Mitte |
| `center` | `double` | Mittelstellung |
| `durationMillis` | `long` | Dauer |
| `envelope` | `ForceFeedbackEffect.Envelope` | Hüllkurve |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Spring(double coefficient, double deadBand, double center, long durationMillis, ForceFeedbackEffect.Envelope envelope)` | – | `coefficient`<br>`deadBand`<br>`center`<br>`durationMillis`<br>`envelope` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double rawForce(long elapsedMillis, double position, double velocity)` | – | `elapsedMillis`<br>`position`<br>`velocity` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double coefficient()` | – | – | – | – |
| `double deadBand()` | – | – | – | – |
| `double center()` | – | – | – | – |
| `long durationMillis()` | – | – | – | – |
| `ForceFeedbackEffect.Envelope envelope()` | – | – | – | – |

## `FramePacingJitter`

```text
final class FramePacingJitter
```

Misst den Frame-Abstands-Jitter über ein gleitendes Fenster von Anzeigezeitpunkten (`#5531`). Der Jitter ist die größte Abweichung eines Frame-Abstands vom mittleren Abstand im Fenster, in Millisekunden. Die Synchronisation über `CAMetalDisplayLink` gehört zur Metal-Anbindung und ist hier nicht enthalten; diese Klasse liefert nur die Messgröße. Nicht belegt: Die Abnahme verlangt einen Jitter unter 0,5 ms in einem Messlauf unter iOS und macOS. Dieser Messlauf und die Metal-Bindung fehlen, es gibt dafür keine Java-Bibliothek ohne Objective-C-Brücke.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FramePacingJitter(int windowSize)` | Erzeugt die Messung. | `windowSize`: Zahl der Abstände im Fenster, mindestens 2 | `IllegalArgumentException`: bei zu kleinem Fenster |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void frameShown(long timestampNanos)` | Registriert den Anzeigezeitpunkt eines Frames. | `timestampNanos`: Anzeigezeitpunkt in Nanosekunden, monoton steigend | – | – |
| `double jitterMillis()` | Liefert den Jitter im Fenster. | – | größte Abweichung vom mittleren Abstand in Millisekunden, 0 bei weniger als zwei Abständen | – |
| `boolean withinLimit(double limitMillis)` | Prüft, ob der Jitter unter der Grenze liegt. | `limitMillis`: Grenze in Millisekunden | `true`, wenn der Jitter kleiner als die Grenze ist | – |

## `FrameRateRequester`

```text
final class FrameRateRequester<T>
```

Gibt eine Bildratenvorgabe nur dann an das Plattform-Backend weiter, wenn sie sich gegenüber der letzten gesendeten Vorgabe ändert (`#5474`, `#5477`). Jeder Aufruf an `setFrameRate` oder `preferredFrameRateRange` kostet im Betriebssystem Zeit, deshalb wird nicht bei jedem Frame gesendet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FrameRateRequester(FrameRateRequester.Sink<T> sink)` | Erzeugt den Sender. | `sink`: Backend, das die Vorgabe übernimmt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean request(T value)` | Sendet die Vorgabe, wenn sie sich von der letzten gesendeten unterscheidet. | `value`: gewünschte Vorgabe | `true`, wenn das Backend aufgerufen wurde | – |
| `T last()` | Letzte tatsächlich gesendete Vorgabe. | – | letzte Vorgabe oder `null`, wenn noch nichts gesendet wurde | – |

## `FrameRateRequester.Sink`

```text
static interface FrameRateRequester.Sink<T>
```

Plattform-Backend, das die Vorgabe übernimmt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(T value)` | Übergibt die neue Vorgabe an das Betriebssystem. | `value`: neue Vorgabe | – | – |

## `GalaxyStorefrontProvider`

```text
final class GalaxyStorefrontProvider implements StoreSdkBridge, AutoCloseable
```

GOG-Galaxy-Adapter (`#2836`): Authentifizierung, Cloud-Save-Synchronisation und Errungenschaften über die Galaxy-Bibliothek (`Galaxy64.dll`, `libGalaxy64.so`, `libGalaxy64.dylib`) per Java-21-FFM. Fehlt die Bibliothek, lässt sich der Client nicht anmelden oder fehlt ein Symbol, liefert `initialize()` `false`; `StorefrontServices#select` schaltet dann sauber auf den lokalen `OfflineStorefrontService` zurück. Bindungsvertrag: Das GOG-Galaxy-SDK selbst hat nur eine C++-Schnittstelle. Dieser Adapter bindet daher eine C-Flat-Schicht mit den Symbolen `GalaxyFlat_Init(clientId, clientSecret)`, `GalaxyFlat_SignIn()`, `GalaxyFlat_ProcessData()`, `GalaxyFlat_UserId()`, `GalaxyFlat_SetAchievement(id)`, `GalaxyFlat_GetAchievement(id, bool*)`, `GalaxyFlat_CloudWrite(name, data, size)`, `GalaxyFlat_CloudSize(name)`, `GalaxyFlat_CloudRead(name, buffer, size)` und `GalaxyFlat_Shutdown()`, wie sie ein dünner C-Shim vor dem SDK exportieren muss. Der Workshop wird nicht unterstützt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LIBRARY_CANDIDATES` | `List<String>` | – | Kandidaten für den Bibliotheksnamen (Windows, Linux, macOS). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GalaxyStorefrontProvider loadDefault(String clientId, String clientSecret)` | Lädt die Galaxy-Bibliothek aus den Standardkandidaten. | `clientId`: Galaxy-Client-ID des Spiels<br>`clientSecret`: Galaxy-Client-Secret des Spiels | Adapter; `initialize()` liefert `false`, wenn keine Bibliothek ladbar ist | – |
| `static GalaxyStorefrontProvider load(List<String> candidates, String clientId, String clientSecret)` | Lädt die erste ladbare Bibliothek aus den Kandidaten. | `candidates`: Namen oder Pfade<br>`clientId`: Galaxy-Client-ID<br>`clientSecret`: Galaxy-Client-Secret | Adapter; `initialize()` liefert `false`, wenn keine Bibliothek ladbar ist | – |
| `StorefrontKind kind()` | – | – | – | – |
| `boolean initialize()` | – | – | – | – |
| `void pump()` | Verarbeitet ausstehende Galaxy-Ereignisse (einmal pro Frame). | – | – | `StoreSdkException`: wenn das SDK nicht initialisiert ist |
| `String userId()` | – | – | – | – |
| `void setAchievement(String storeAchievementId)` | – | `storeAchievementId` | – | – |
| `boolean achievement(String storeAchievementId)` | – | `storeAchievementId` | – | – |
| `void cloudWrite(String name, byte[] data)` | – | `name`<br>`data` | – | – |
| `Optional<byte[]> cloudRead(String name)` | – | `name` | – | – |
| `boolean overlayActive()` | – | – | – | – |
| `List<StorefrontService.WorkshopItem> subscribedItems()` | – | – | – | – |
| `StorefrontService.WorkshopItem publishItem(String title, byte[] content)` | – | `title`<br>`content` | – | – |
| `void close()` | Beendet das SDK (idempotent). | – | – | – |

## `GamescopeSession`

```text
final record GamescopeSession
```

Kooperation mit dem Compositor Gamescope (`#5555`): In einer Gamescope-Sitzung begrenzt allein der Compositor die Bildrate. Die Engine schaltet VSync ein, wodurch ihr eigener Software-Begrenzer entfällt. Gamescope gibt die Zielrate nicht als Umgebungsvariable weiter; sie wirkt über das Blockieren des Buffer-Swaps. HDR-Wunsch wird aus `DXVK_HDR` bzw. `ENABLE_HDR_WSI` gelesen; die Engine hat noch keine HDR-Ausgabe.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `active` | `boolean` | `true` in einer Gamescope-Sitzung |
| `hdrRequested` | `boolean` | `true`, wenn die Sitzung HDR anfordert |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GamescopeSession(boolean active, boolean hdrRequested)` | – | `active`<br>`hdrRequested` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GamescopeSession detect(Map<String, String> env)` | Liest die Sitzung aus der Umgebung. | `env`: Umgebungsvariablen | erkannte Sitzung | – |
| `EngineConfig apply(EngineConfig config)` | Passt die Konfiguration an, damit kein zweites Frame-Limit entsteht. | `config`: Engine-Konfiguration | Konfiguration mit VSync in einer Gamescope-Sitzung, sonst unverändert | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean active()` | – | – | – | – |
| `boolean hdrRequested()` | – | – | – | – |

## `GazeProvider`

```text
interface GazeProvider extends AutoCloseable
```

SPI für eine Blickverfolgungs-Quelle (`#2439`): Tobii Stream Engine, OpenXR `XR_EXT_eye_gaze_interaction` oder Webcam-Gaze. Native Adapter implementieren diese Schnittstelle; der `GazeTrackingService` wählt den besten verfügbaren Provider und glättet dessen Rohdaten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GazeProvider.Kind kind()` | Liefert die Art der Quelle. | – | Art | – |
| `boolean isAvailable()` | Gibt an, ob die Quelle benutzbar ist (Gerät/Laufzeit vorhanden). | – | `true`, wenn verfügbar | – |
| `Optional<GazeSample> poll()` | Holt den nächsten wartenden Rohmesspunkt, ohne zu blockieren. | – | Messpunkt oder leer, wenn aktuell keiner wartet | – |
| `void close()` | – | – | – | – |

## `GazeProvider.Kind`

```text
static final enum GazeProvider.Kind
```

Art der Quelle; die Reihenfolge der Konstanten ist die Auswahlpriorität (genauester Tracker zuerst).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TOBII_STREAM_ENGINE` | Tobii Stream Engine (dedizierter Infrarot-Tracker). |
| `OPENXR_EYE_GAZE` | OpenXR-Erweiterung `XR_EXT_eye_gaze_interaction` (Headset). |
| `WEBCAM` | Kamerabasierte Schätzung über eine Webcam. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GazeProvider.Kind[] values()` | – | – | – | – |
| `static GazeProvider.Kind valueOf(String name)` | – | `name` | – | – |

## `GazeSample`

```text
final record GazeSample
```

Ein Blickpunkt in Bildschirmpixeln.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `timestampNanos` | `long` | monotoner Zeitstempel in Nanosekunden |
| `x` | `double` | horizontale Position in Pixeln |
| `y` | `double` | vertikale Position in Pixeln |
| `valid` | `boolean` | `false`, wenn der Tracker den Blick verloren hat (Lidschlag, Gesicht nicht erkannt) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GazeSample(long timestampNanos, double x, double y, boolean valid)` | – | `timestampNanos`<br>`x`<br>`y`<br>`valid` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GazeSample of(long timestampNanos, double x, double y)` | Erstellt einen gültigen Messpunkt. | `timestampNanos`: Zeitstempel in Nanosekunden<br>`x`: horizontale Position in Pixeln<br>`y`: vertikale Position in Pixeln | gültiger Messpunkt | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long timestampNanos()` | – | – | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `boolean valid()` | – | – | – | – |

## `GazeSmoother`

```text
final class GazeSmoother
```

Glättung von Blickdaten (`#2439`): zwei `OneEuroFilter` (x/y) für Fixationen und langsame Verfolgung, plus Sakkadenerkennung. Ein reiner One-Euro-Filter mit der für ±25 px Rauschen nötigen niedrigen Grenzfrequenz bräuchte Sekunden, um einer Sakkade zu folgen. Daher gilt: liegen zwei aufeinanderfolgende Rohpunkte beide mindestens `saccadeThresholdPx / 2` und ihr Mittel mindestens `saccadeThresholdPx` vom Fixationsschwerpunkt entfernt und untereinander näher als das 1,5-Fache davon, wird der Filter sofort auf dieses Mittel gesetzt. Die Verzögerung beträgt damit einen Abtastabstand. Der Fixationsschwerpunkt ist der laufende Mittelwert der Rohpunkte seit der letzten Sakkade (auf 64 Punkte begrenzt); er konvergiert viel schneller als der stark glättende One-Euro-Ausgang und vermeidet so Fehlalarme in dessen Einschwingphase. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GazeSmoother()` | Erstellt einen Glätter mit `Config#DEFAULT`. | – | – |
| `GazeSmoother(GazeSmoother.Config config)` | Erstellt einen Glätter. | `config`: Parameter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GazeSample accept(GazeSample raw)` | Verarbeitet einen Rohpunkt. | `raw`: Rohpunkt (ungültige Punkte werden durchgereicht, ohne den Zustand zu ändern) | geglätteter Punkt mit dem Zeitstempel des Rohpunkts | – |
| `long saccadeCount()` | Liefert die Anzahl erkannter Sakkaden. | – | Zähler | – |

## `GazeSmoother.Config`

```text
static final record GazeSmoother.Config
```

Parameter der Glättung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `minCutoffHz` | `double` | One-Euro-Grenzfrequenz bei Stillstand |
| `beta` | `double` | One-Euro-Geschwindigkeitskoeffizient |
| `derivativeCutoffHz` | `double` | Grenzfrequenz der Geschwindigkeitsglättung |
| `saccadeThresholdPx` | `double` | Mindestabstand des Mittels zweier Rohpunkte, ab dem eine Sakkade gilt |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT` | `GazeSmoother.Config` | – | Standardwerte, abgestimmt auf Rauschen um σ = 25 px bei 90–250 Hz Abtastrate. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Config(double minCutoffHz, double beta, double derivativeCutoffHz, double saccadeThresholdPx)` | – | `minCutoffHz`<br>`beta`<br>`derivativeCutoffHz`<br>`saccadeThresholdPx` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double minCutoffHz()` | – | – | – | – |
| `double beta()` | – | – | – | – |
| `double derivativeCutoffHz()` | – | – | – | – |
| `double saccadeThresholdPx()` | – | – | – | – |

## `GazeTrackingService`

```text
final class GazeTrackingService implements AutoCloseable
```

Plattformunabhängige Brücke zur Blickverfolgung (`#2439`): verwaltet `GazeProvider` (Tobii Stream Engine, OpenXR `XR_EXT_eye_gaze_interaction`, Webcam), wählt den verfügbaren Provider mit der höchsten Priorität (Reihenfolge von `GazeProvider.Kind`, bei Gleichstand die frühere Registrierung) und glättet dessen Rohdaten über `GazeSmoother` (One-Euro-Filter mit Sakkadenerkennung). Fällt der aktive Provider aus, wird beim nächsten `update()` automatisch der nächstbeste gewählt und der Filter zurückgesetzt. Nicht thread-sicher; gedacht für den Hauptschleifen-Thread.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GazeTrackingService()` | Erstellt einen Dienst mit `GazeSmoother.Config#DEFAULT`. | – | – |
| `GazeTrackingService(GazeSmoother.Config config)` | Erstellt einen Dienst. | `config`: Glättungsparameter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(GazeProvider provider)` | Registriert einen Provider. | `provider`: Provider | – | – |
| `Optional<GazeProvider> activeProvider()` | Liefert den derzeit besten verfügbaren Provider. | – | Provider oder leer, wenn keiner verfügbar ist | – |
| `Optional<GazeSample> update()` | Holt alle wartenden Rohpunkte des aktiven Providers und gibt den zuletzt geglätteten Punkt zurück. | – | geglätteter Punkt oder leer, wenn kein Provider verfügbar ist oder nichts Neues vorliegt | – |
| `GazeSample process(GazeSample raw)` | Glättet einen einzelnen Rohpunkt, ohne einen Provider zu verwenden (Wiedergabe aufgezeichneter Daten). | `raw`: Rohpunkt | geglätteter Punkt | – |
| `Optional<GazeSample> latest()` | Liefert den zuletzt geglätteten Punkt. | – | Punkt oder leer | – |
| `long saccadeCount()` | Liefert die Anzahl der seit dem letzten Providerwechsel erkannten Sakkaden. | – | Anzahl | – |
| `void close()` | – | – | – | – |

## `GdkBridge`

```text
final class GdkBridge implements ConsolePlatformBridge
```

Xbox-GDK-Laufzeitbrücke (`#5523`): implementiert `ConsolePlatformBridge` über `GdkServices`. `requestSuspend()` sichert beim Annehmen den Spielzustand über `SuspendableState`; `resume()` stellt genau diesen Snapshot wieder her. Die Brücke ruft keine nativen GDK-Funktionen auf, sie kapselt nur den Java-seitigen Ablauf.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GdkBridge(GdkServices services, VirtualFileSystem storage, GdkBridge.SuspendableState state)` | Erzeugt die GDK-Brücke. | `services`: Dienste der GDK-Laufzeit<br>`storage`: Speicher unter `user://`<br>`state`: Spielzustand für Suspend/Resume | `IllegalArgumentException`: wenn die Nutzer-ID leer ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String userId()` | – | – | – | – |
| `VirtualFileSystem storage()` | – | – | – | – |
| `boolean requestSuspend()` | Nimmt eine Suspend-Anfrage an, sofern die GDK-Dienste dies erlauben, und sichert den Spielzustand. | – | `true`, wenn der Zustand gesichert und die Anfrage angenommen wurde | – |
| `void resume()` | Stellt den beim Suspend gesicherten Spielzustand wieder her und hebt den Suspend-Zustand auf. | – | – | `IllegalStateException`: wenn kein Suspend aktiv ist |
| `boolean confirm(String title, String message)` | Zeigt einen Systemdialog über die GDK-Dienste an. | `title`: Titel, nicht leer<br>`message`: anzuzeigender Text | `true`, wenn der Nutzer bestätigt hat | `IllegalArgumentException`: bei leerem Titel |

## `GdkBridge.SuspendableState`

```text
static interface GdkBridge.SuspendableState
```

Spielzustand, der beim Suspend gesichert und beim Resume wiederhergestellt wird.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] captureState()` | Serialisiert den vollständigen Spielzustand. | – | Snapshot des Zustands | – |
| `void restoreState(byte[] snapshot)` | Stellt einen zuvor gesicherten Zustand vollständig wieder her. | `snapshot`: Snapshot aus `captureState()` | – | – |

## `GdkServices`

```text
interface GdkServices
```

Dienste der Xbox-GDK-Laufzeit, die `GdkBridge` benötigt (`#5523`). Die native Anbindung an die GDK-Nutzer-, Connected-Storage- und Suspend-Dienste setzt Windows mit installiertem GDK voraus und liegt außerhalb dieses Repositories. Tests verwenden einen Simulator, der diese Schnittstelle erfüllt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String currentUserId()` | Kennung des angemeldeten GDK-Nutzers. | – | nicht leere Nutzer-ID | – |
| `boolean suspendAllowed()` | Fragt, ob das System jetzt suspendieren darf. | – | `true`, wenn Suspend erlaubt ist | – |
| `boolean confirm(String title, String message)` | Zeigt einen Systembestätigungsdialog an. | `title`: Titel, nicht leer<br>`message`: anzuzeigender Text | `true`, wenn der Nutzer bestätigt hat | – |

## `GlesLegacyPath`

```text
final record GlesLegacyPath
```

Notfall-Renderpfad für sehr alte Geräte mit OpenGL ES 2.x (`#5564`). Der Pfad schaltet Instancing, Uniform-Buffer-Objekte und Effekte ab. Die Auswahl erfolgt aus der Renderer-Versionszeichenkette, so wie `ArmBoardProfile` sie auswertet. Ob die Referenzszene auf einem echten GLES-2-Gerät fehlerfrei rendert, ist mit dieser Klasse nicht belegt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Pfadname: `legacy-gles2` oder `full` |
| `instancing` | `boolean` | Instanzierte Zeichnung erlaubt |
| `uniformBuffers` | `boolean` | Uniform-Buffer-Objekte erlaubt |
| `effects` | `boolean` | Nachbearbeitungseffekte erlaubt |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LEGACY` | `GlesLegacyPath` | – | Pfad für OpenGL ES 2.x: ohne Instancing, UBOs und Effekte. |
| `FULL` | `GlesLegacyPath` | – | Voller Pfad für alle übrigen Versionen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlesLegacyPath(String name, boolean instancing, boolean uniformBuffers, boolean effects)` | – | `name`<br>`instancing`<br>`uniformBuffers`<br>`effects` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GlesLegacyPath select(String rendererVersion)` | Wählt den Renderpfad aus der Versionszeichenkette. | `rendererVersion`: Versionszeichenkette, z. B. `OpenGL ES 2.0 Mesa`, oder `null` | `LEGACY` für OpenGL ES 2.x, sonst `FULL` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `boolean instancing()` | – | – | – | – |
| `boolean uniformBuffers()` | – | – | – | – |
| `boolean effects()` | – | – | – | – |

## `GlfwDisplayBackend`

```text
final class GlfwDisplayBackend implements DisplayBackend
```

GLFW-Implementierung von `DisplayBackend` (`#5451`): konfiguriert dasselbe GLFW-Fenster über `glfwSetWindowMonitor` um, sodass der GL-Kontext erhalten bleibt. Aufrufe nur auf dem Haupt-Thread, nach `glfwInit`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlfwDisplayBackend(long window)` | Erzeugt den Adapter für ein bestehendes Fenster. | `window`: GLFW-Fensterhandle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<DisplayBackend.Monitor> monitors()` | – | – | – | – |
| `List<DisplayBackend.VideoMode> videoModes(int monitorIndex)` | – | `monitorIndex` | – | – |
| `void applyWindowed(int x, int y, int width, int height)` | – | `x`<br>`y`<br>`width`<br>`height` | – | – |
| `void applyBorderless(DisplayBackend.Monitor monitor)` | – | `monitor` | – | – |
| `void applyExclusive(DisplayBackend.Monitor monitor, DisplayBackend.VideoMode mode)` | – | `monitor`<br>`mode` | – | – |
| `int[] windowBounds()` | – | – | – | – |
| `long contextHandle()` | – | – | – | – |

## `GlfwPlatformClipboard`

```text
final class GlfwPlatformClipboard implements PlatformClipboard
```

Echte System-Zwischenablage über GLFW (`#5504`). Setzt ein initialisiertes GLFW voraus und darf nur auf dem Haupt-Thread benutzt werden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlfwPlatformClipboard(long window)` | Erzeugt die Anbindung. | `window`: GLFW-Fensterhandle oder `0` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<String> getText()` | – | – | – | – |
| `void setText(String text)` | – | `text` | – | – |

## `GlfwPlatformSelector`

```text
final class GlfwPlatformSelector
```

Wählt das GLFW-Fensterbackend: unter Linux bevorzugt natives Wayland, sonst kontrollierter Rückfall auf XWayland bzw. X11 (`#5431`). Wayland wird nur gewählt, wenn die Sitzung eines anbietet (`WAYLAND_DISPLAY`), der Socket erreichbar ist und der Compositor alle von GLFW benötigten Protokolle (`REQUIRED_PROTOCOLS`) bereitstellt (Abfrage über `WaylandProbe`, standardmäßig `WaylandRegistryProbe`). Fehlt etwas, wird mit `DISPLAY` auf X11 zurückgefallen — in einer Wayland-Sitzung heißt das `Backend#XWAYLAND`, sonst `Backend#X11`. `Selection#logLine()` benennt das Backend eindeutig; `Selection#applyTo(BiConsumer)` setzt den Init-Hint `GLFW_PLATFORM` vor `glfwInit`. Unter macOS und Windows wird `COCOA` bzw. `WIN32` festgelegt. Zustandslos, thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GLFW_PLATFORM_HINT` | `int` | `327683` | GLFW-Init-Hint `GLFW_PLATFORM`. |
| `REQUIRED_PROTOCOLS` | `Set<String>` | – | Protokolle, die der GLFW-Wayland-Backend voraussetzt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlfwPlatformSelector(GlfwPlatformSelector.WaylandProbe probe, Consumer<String> log)` | Erzeugt den Selektor. | `probe`: Protokollabfrage<br>`log`: Protokollsenke | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GlfwPlatformSelector.Selection configureForCurrentProcess()` | Wählt das Backend für den laufenden Prozess, protokolliert es auf `System.err` und setzt unter Linux den GLFW-Init-Hint `GLFW_PLATFORM`. Muss vor dem ersten `glfwInit` aufgerufen werden. | – | gewählte Auswahl | – |
| `GlfwPlatformSelector.Selection select(String osName, Map<String, String> env)` | Wählt das Backend und protokolliert die Entscheidung. | `osName`: `os.name`<br>`env`: Umgebungsvariablen (`WAYLAND_DISPLAY`, `XDG_RUNTIME_DIR`, `DISPLAY`, `XDG_SESSION_TYPE`) | Auswahl | – |

## `GlfwPlatformSelector.Backend`

```text
static final enum GlfwPlatformSelector.Backend
```

Gewähltes Backend.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `WAYLAND` | Natives Wayland. |
| `XWAYLAND` | X11 über XWayland innerhalb einer Wayland-Sitzung (Rückfall). |
| `X11` | Natives X11 (z. B. unter Xvfb oder einer X11-Sitzung). |
| `COCOA` | macOS Cocoa. |
| `WIN32` | Windows Win32. |
| `NONE` | Kein Display erreichbar (headless). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GlfwPlatformSelector.Backend[] values()` | – | – | – | – |
| `static GlfwPlatformSelector.Backend valueOf(String name)` | – | `name` | – | – |
| `int glfwPlatform()` | Wert des GLFW-Plattform-Hints (`GLFW_PLATFORM_*`). | – | Konstante | – |
| `String label()` | Lesbare Bezeichnung. | – | Bezeichnung | – |

## `GlfwPlatformSelector.Selection`

```text
static final record GlfwPlatformSelector.Selection
```

Ergebnis der Auswahl.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `backend` | `GlfwPlatformSelector.Backend` | gewähltes Backend |
| `fallbackReason` | `String` | Grund des Rückfalls (leer, wenn nicht zurückgefallen wurde) |
| `missingProtocols` | `List<String>` | fehlende Wayland-Protokolle (leer, wenn alle vorhanden oder nicht geprüft) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Selection(GlfwPlatformSelector.Backend backend, String fallbackReason, List<String> missingProtocols)` | Kopiert die Liste. | `backend`: Backend<br>`fallbackReason`: Rückfallgrund<br>`missingProtocols`: fehlende Protokolle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean fellBack()` | Gibt an, ob von Wayland zurückgefallen wurde. | – | `true` bei Rückfall | – |
| `String logLine()` | Eindeutige Logzeile mit dem gewählten Backend. | – | Zeile | – |
| `void applyTo(BiConsumer<Integer, Integer> initHint)` | Setzt den Init-Hint vor `glfwInit`. | `initHint`: entspricht `GLFW.glfwInitHint(int, int)` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GlfwPlatformSelector.Backend backend()` | – | – | – | – |
| `String fallbackReason()` | – | – | – | – |
| `List<String> missingProtocols()` | – | – | – | – |

## `GlfwPlatformSelector.WaylandProbe`

```text
static interface GlfwPlatformSelector.WaylandProbe
```

Fragt die Protokolle eines Wayland-Compositors ab.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Set<String> globals(Path socket)` | Liefert die globalen Protokollnamen des Compositors. | `socket`: Pfad des Wayland-Sockets | Namen (z. B. `xdg_wm_base`) | `IOException`: wenn der Compositor nicht erreichbar ist |

## `GlfwPointerBridge`

```text
final class GlfwPointerBridge implements InputManager.RawPointerListener
```

Bindet die `PointerFrameStream`-Pipeline an die GLFW-Maus-Ereignisse des `InputManager`s an (P0-Welle 9b, Nachtrag zu `#2425`/`#2427`). Die Brücke ist ein reiner Zuhörer (`InputManager.RawPointerListener`): Die bestehende Maus-Auswertung des `InputManager`s bleibt unverändert, zusätzlich entsteht ein normalisierter Pointer-Strom. GLFW liefert Cursor-Positionen und Fenstergrößen in Fensterpunkten (`PointerFrameStream.Units#POINTS`); da beide in derselben Einheit vorliegen, kürzt sich der HiDPI-Faktor heraus und die Brücke rechnet mit Content-Scale 1. GLFW hat keine Touch-/Stift-Ereignisse, daher entsteht nur der Maus-Pointer (`HOVER`, `DOWN`, `MOVE`, `UP`). Pro Frame ruft `EngineApplication.stepOnce` nach dem Polling `InputManager#completeFrameInput()` auf; die Brücke holt dann den Frame aus dem Strom ab (`lastFrame()`), sodass sich nichts unbegrenzt aufstaut.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlfwPointerBridge(int logicalWidth, int logicalHeight)` | Erzeugt eine Brücke für eine logische Auflösung; die Fenstergröße entspricht anfangs der logischen. | `logicalWidth`: logische Breite<br>`logicalHeight`: logische Höhe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GlfwPointerBridge install(EngineAPI api)` | Installiert eine Brücke am `InputManager` der Engine und registriert sie als Dienst (`GlfwPointerBridge` und `PointerFrameStream`). Wird von `EngineApplication.initialize()` per Reflexion aufgerufen. | `api`: Engine-API | installierte Brücke | – |
| `void attach(InputManager input)` | Hängt die Brücke als `InputManager.RawPointerListener` an. | `input`: Ziel | – | – |
| `PointerFrameStream stream()` | Liefert den zugrunde liegenden Pointer-Strom. | – | Strom | – |
| `PointerFrameStream.PointerFrame lastFrame()` | Liefert den zuletzt abgeschlossenen Frame (nach `InputManager#completeFrameInput()`). | – | Frame | – |
| `void onCursor(double windowX, double windowY, int buttonMask, long timestampNanos)` | – | `windowX`<br>`windowY`<br>`buttonMask`<br>`timestampNanos` | – | – |
| `void onButton(int button, boolean pressed, double windowX, double windowY, int buttonMask, long timestampNanos)` | – | `button`<br>`pressed`<br>`windowX`<br>`windowY`<br>`buttonMask`<br>`timestampNanos` | – | – |
| `void onWindowSize(int windowWidth, int windowHeight)` | – | `windowWidth`<br>`windowHeight` | – | – |
| `void onFrameInputComplete()` | – | – | – | – |
