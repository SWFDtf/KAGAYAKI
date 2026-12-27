# `de.swfdtf.core`: MotionInputMatcher.ToleranceProfile bis PowerState.Snapshot

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `MotionInputMatcher.ToleranceProfile`

```text
static final record MotionInputMatcher.ToleranceProfile
```

Toleranzprofil für die Sequenzauswertung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `requireDiagonals` | `boolean` | ob Diagonalen (z. B. `3` in `236`) zwingend vorhanden sein müssen |
| `maxIntermediateNoise` | `int` | maximal erlaubte fremde Zwischenrichtungsticks |
| `defaultWindowNanos` | `long` | Standard-Zeitfenster in Nanosekunden |
| `buttonBufferNanos` | `long` | zulässiger Abstand zwischen letzter Richtung und Auslösetaste |
| `allowDiagonalCharge` | `boolean` | ob angrenzende Diagonalen (z. B. `1`/`7` bei `4`) mitladen |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `STRICT` | `MotionInputMatcher.ToleranceProfile` | – | Striktes Profil: exakte Diagonalen, kein Rauschen, 180-ms-Fenster. |
| `LENIENT` | `MotionInputMatcher.ToleranceProfile` | – | Großzügiges Profil: fehlende Diagonalen erlaubt, bis zu 2 Störticks, 220-ms-Fenster. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ToleranceProfile(boolean requireDiagonals, int maxIntermediateNoise, long defaultWindowNanos, long buttonBufferNanos, boolean allowDiagonalCharge)` | Validiert die Profilparameter. | `requireDiagonals`: Diagonalpflicht<br>`maxIntermediateNoise`: max. Rauschticks (`>= 0`)<br>`defaultWindowNanos`: Standardfenster in ns (`> 0`)<br>`buttonBufferNanos`: Tastenpuffer in ns (`>= 0`)<br>`allowDiagonalCharge`: Diagonal-Charge erlaubt | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean requireDiagonals()` | – | – | – | – |
| `int maxIntermediateNoise()` | – | – | – | – |
| `long defaultWindowNanos()` | – | – | – | – |
| `long buttonBufferNanos()` | – | – | – | – |
| `boolean allowDiagonalCharge()` | – | – | – | – |

## `MpscRingBuffer`

```text
final class MpscRingBuffer<E> extends MpscPad4<E> implements LockFreeRingBuffer<E>
```

Lock-freier Multi-Producer / Single-Consumer-Ringpuffer mit 128-Byte-Cache-Line-Padding (`#3433`). Beliebig viele Producer-Threads dürfen gleichzeitig `offer(Object)` aufrufen; genau ein Consumer-Thread darf `poll()`, `relaxedPoll()`, `peek()` oder `drain(Consumer, int)` aufrufen. Verwendet ausschließlich atomare `VarHandle`-CAS- und Acquire/Release-Operationen ohne jegliche `synchronized`-Blöcke.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MpscRingBuffer(int requestedCapacity)` | Erzeugt einen MPSC-Ringpuffer mit mindestens der gewünschten Kapazität (aufgerundet auf die nächste Zweierpotenz, mindestens 2). | `requestedCapacity`: Mindestkapazität (&gt;= 1) | `IllegalArgumentException`: wenn `requestedCapacity < 1` oder `> SpscRingBuffer.MAX_CAPACITY` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean offer(E element)` | `{@inheritDoc}` | `element` | – | – |
| `E poll()` | `{@inheritDoc}` | – | – | – |
| `E relaxedPoll()` | Nicht-spinnende Variante von `poll()`: liefert sofort `null`, falls der Puffer leer ist oder ein Producer seinen bereits reservierten Slot noch nicht sichtbar geschrieben hat. | – | ältestes Element oder `null` | – |
| `E peek()` | `{@inheritDoc}` | – | – | – |
| `int drain(Consumer<? super E> consumer, int limit)` | `{@inheritDoc}` | `consumer`<br>`limit` | – | – |
| `int capacity()` | `{@inheritDoc}` | – | – | – |
| `int size()` | `{@inheritDoc}` | – | – | – |
| `boolean isEmpty()` | `{@inheritDoc}` | – | – | – |

## `MultiClientLauncher`

```text
final class MultiClientLauncher implements AutoCloseable
```

Multi-Instanz-Testmodus für das Studio (`#5050`). Startet einen Server und mehrere Clients als getrennte JVM-Prozesse , die jeweils ein `NetScriptBindings`-Skript ausführen. Der Server bindet einen freien Loopback-Port und meldet ihn per `{@value NetScriptBindings#HOSTED_PREFIX}`…; sobald diese Zeile erscheint, werden die Clients mit diesem Port gestartet und verbinden sich automatisch. Die Ausgaben aller Prozesse laufen in eine gemeinsame, zeitlich geordnete `SharedLogView` (Quelle `server`, `client-1`, …), die das Studio an seine Log-Konsole hängt. `launchLocalSession(int)` ist die Ein-Klick-Aktion (Studio-Palette `net.multiclient`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LOBBY_RESOURCE` | `String` | `"/de/swfdtf/core/netscript/multi_client_lobby.vjava"` | Klassenpfad-Ressource des eingebauten Lobby-Skripts. |
| `SERVER_SOURCE` | `String` | `"server"` | Quellname des Servers in der Log-Ansicht. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MultiClientLauncher()` | Erzeugt einen Launcher mit 30 s Skript-Zeitlimit je Instanz. | – | – |
| `MultiClientLauncher(Duration scriptTimeout)` | Erzeugt einen Launcher. | `scriptTimeout`: Zeitlimit, das jede Instanz für `join`/`await` erhält | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MultiClientLauncher.SharedLogView logView()` | Liefert die gemeinsame Log-Ansicht. | – | Log-Ansicht | – |
| `MultiClientLauncher.SharedLogView launchLocalSession(int clientCount)` | Ein-Klick-Aktion: startet einen Server und `clientCount` Clients mit dem eingebauten Lobby-Skript; alle Clients verbinden sich automatisch. | `clientCount`: Anzahl Clients (≥ 1) | gemeinsame Log-Ansicht | `IOException`: wenn Skript oder Prozesse nicht angelegt werden können |
| `MultiClientLauncher.SharedLogView launch(Path script, int clientCount, Map<String, String> extraParams)` | Startet Server und Clients für ein beliebiges Netz-Skript. Der Server erhält `role=host port=0`, jeder Client `role=client port=<server-port>`, alle zusätzlich `extraParams`. | `script`: Skriptdatei<br>`clientCount`: Anzahl Clients (≥ 1)<br>`extraParams`: weitere Skript-Parameter | gemeinsame Log-Ansicht | `IOException`: wenn der Server-Prozess nicht startet |
| `List<Process> processes()` | Liefert alle gestarteten Prozesse (Server zuerst). | – | Prozesse | – |
| `boolean awaitAll(Duration timeout)` | Wartet, bis alle gestarteten Prozesse beendet sind. | `timeout`: Zeitlimit | `true`, wenn alle beendet sind | `InterruptedException`: bei Unterbrechung |
| `void close()` | Beendet alle noch laufenden Instanzen. | – | – | – |

## `MultiClientLauncher.LogLine`

```text
static final record MultiClientLauncher.LogLine
```

Zeile der gemeinsamen Log-Ansicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `nanos` | `long` | Empfangszeitpunkt (`System#nanoTime()`) |
| `source` | `String` | Prozessquelle (`server`, `client-1`, …) |
| `text` | `String` | Ausgabezeile |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LogLine(long nanos, String source, String text)` | – | `nanos`<br>`source`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String format()` | Formatiert die Zeile als `[quelle] text`. | – | formatierte Zeile | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long nanos()` | – | – | – | – |
| `String source()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `MultiClientLauncher.SharedLogView`

```text
static final class MultiClientLauncher.SharedLogView
```

Thread-sichere, gemeinsame Log-Ansicht aller gestarteten Instanzen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SharedLogView()` | Erzeugt eine leere Ansicht. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void append(String source, String text)` | Hängt eine Zeile an und benachrichtigt Listener. | `source`: Quelle<br>`text`: Text | – | – |
| `void addListener(Consumer<MultiClientLauncher.LogLine> listener)` | Registriert einen Listener für neue Zeilen. | `listener`: Listener | – | – |
| `List<MultiClientLauncher.LogLine> lines()` | Liefert eine Momentaufnahme aller Zeilen in Empfangsreihenfolge. | – | Zeilen | – |
| `List<String> linesFrom(String source)` | Liefert die Zeilen einer Quelle. | `source`: Quelle | Texte | – |
| `boolean await(Predicate<MultiClientLauncher.LogLine> predicate, int count, Duration timeout)` | Wartet, bis `count` Zeilen das Prädikat erfüllen. | `predicate`: Prädikat<br>`count`: benötigte Anzahl<br>`timeout`: Zeitlimit | `true`, wenn erreicht | `InterruptedException`: bei Unterbrechung |

## `MultiTriggerInputNode`

```text
final class MultiTriggerInputNode
```

Deterministischer Tap-, Hold- und Double-Tap-Multiplexer pro Input-Kontext (`#2443`). Erlaubt es, einer Taste innerhalb eines benannten Input-Kontexts bis zu drei getrennte Aktionen (`ShortTap`, `Hold > 220 ms`, `DoubleTap < 260 ms`) zuzuordnen. Bei Loslassen vor der Hold-Schwelle wird der Hold-Pfad sauber abgebrochen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_HOLD_THRESHOLD_NANOS` | `long` | `220000000` | Standard-Hold-Schwelle: 220 ms (`elapsed > 220 ms`). |
| `DEFAULT_DOUBLE_TAP_WINDOW_NANOS` | `long` | `260000000` | Standard-Double-Tap-Fenster: 260 ms (`secondPress - firstPress < 260 ms`). |
| `DEFAULT_CONTEXT` | `String` | `"default"` | Standard-Kontextname für einfache Einzelkonfigurationen. |
| `DEFAULT_CONTROL` | `String` | `"default"` | Standard-Steuer-ID für Einzel-Tasten-Überladungen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MultiTriggerInputNode()` | Erzeugt einen leeren Multiplexer mit aktivem Standard-Kontext `"default"`. | – | – |
| `MultiTriggerInputNode(MultiTriggerInputNode.Binding defaultBinding)` | Erzeugt einen Multiplexer mit einer Standardbelegung für `"default"` / `"default"`. | `defaultBinding`: Standardbelegung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `MultiTriggerInputNode bind(String context, String controlId, MultiTriggerInputNode.Binding binding)` | Registriert eine Tastenbelegung für einen bestimmten Input-Kontext. | `context`: Kontextname<br>`controlId`: Steuer-ID<br>`binding`: Aktionsbelegung | dieser Multiplexer | – |
| `void setActiveContext(String context)` | Wechselt den aktiven Input-Kontext und setzt laufende Zustandsautomaten sauber auf `State#IDLE` zurück. | `context`: neuer Kontextname | – | – |
| `String activeContext()` | Aktiver Input-Kontext. | – | Kontextname | – |
| `void reset()` | Setzt die Zustände aller Steuer-Kanäle auf `State#IDLE` zurück. | – | – | – |
| `List<MultiTriggerInputNode.TriggerEvent> press(long timestampNanos)` | Verarbeitet einen Tastendruck auf `DEFAULT_CONTROL`. | `timestampNanos`: monotoner Zeitstempel in Nanosekunden | ausgelöste Ereignisse | – |
| `List<MultiTriggerInputNode.TriggerEvent> press(String controlId, long timestampNanos)` | Verarbeitet einen Tastendruck auf einer bestimmten Steuer-ID. | `controlId`: Steuer-ID<br>`timestampNanos`: monotoner Zeitstempel in Nanosekunden | ausgelöste Ereignisse | – |
| `List<MultiTriggerInputNode.TriggerEvent> release(long timestampNanos)` | Verarbeitet das Loslassen auf `DEFAULT_CONTROL`. | `timestampNanos`: monotoner Zeitstempel in Nanosekunden | ausgelöste Ereignisse | – |
| `List<MultiTriggerInputNode.TriggerEvent> release(String controlId, long timestampNanos)` | Verarbeitet das Loslassen auf einer bestimmten Steuer-ID. | `controlId`: Steuer-ID<br>`timestampNanos`: monotoner Zeitstempel in Nanosekunden | ausgelöste Ereignisse | – |
| `List<MultiTriggerInputNode.TriggerEvent> poll(long timestampNanos)` | Wertet zeitabhängige Übergänge (Hold-Schwelle und Double-Tap-Ablauf) für alle Kanäle aus. | `timestampNanos`: aktueller monotoner Zeitstempel in Nanosekunden | ausgelöste Ereignisse in Kanalreihenfolge | – |
| `MultiTriggerInputNode.State state()` | Zustand von `DEFAULT_CONTROL`. | – | Zustand | – |
| `MultiTriggerInputNode.State state(String controlId)` | Zustand einer bestimmten Steuer-ID. | `controlId`: Steuer-ID | Zustand | – |
| `boolean isHolding()` | Ob sich `DEFAULT_CONTROL` im `State#HOLDING` befindet. | – | `true` bei aktivem Hold | – |
| `boolean isHolding(String controlId)` | Ob sich eine Steuer-ID im `State#HOLDING` befindet. | `controlId`: Steuer-ID | `true` bei aktivem Hold | – |

## `MultiTriggerInputNode.Binding`

```text
static final record MultiTriggerInputNode.Binding
```

Aktionsbelegung für bis zu drei Auslösepfade einer Taste.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `shortTapAction` | `String` | Aktion für kurzes Tippen (oder `null`) |
| `holdAction` | `String` | Aktion für langes Halten (oder `null`) |
| `doubleTapAction` | `String` | Aktion für Doppeltipp (oder `null`) |
| `holdThresholdNanos` | `long` | Hold-Schwelle in Nanosekunden (`> 0`) |
| `doubleTapWindowNanos` | `long` | Double-Tap-Fenster in Nanosekunden (`> 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Binding(String shortTapAction, String holdAction, String doubleTapAction, long holdThresholdNanos, long doubleTapWindowNanos)` | Validiert Schwellwerte und Aktionen. | `shortTapAction`: ShortTap-Aktion<br>`holdAction`: Hold-Aktion<br>`doubleTapAction`: DoubleTap-Aktion<br>`holdThresholdNanos`: Hold-Schwelle in ns<br>`doubleTapWindowNanos`: DoubleTap-Fenster in ns | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MultiTriggerInputNode.Binding of(String shortTapAction, String holdAction, String doubleTapAction)` | Erzeugt eine Belegung mit Standard-Schwellen (220 ms Hold / 260 ms Double-Tap). | `shortTapAction`: ShortTap-Aktion (oder `null`)<br>`holdAction`: Hold-Aktion (oder `null`)<br>`doubleTapAction`: DoubleTap-Aktion (oder `null`) | Belegung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String shortTapAction()` | – | – | – | – |
| `String holdAction()` | – | – | – | – |
| `String doubleTapAction()` | – | – | – | – |
| `long holdThresholdNanos()` | – | – | – | – |
| `long doubleTapWindowNanos()` | – | – | – | – |

## `MultiTriggerInputNode.State`

```text
static final enum MultiTriggerInputNode.State
```

Zustand des deterministischen Zustandsautomaten pro Taste.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `IDLE` | Ruhezustand, Taste unbetätigt. |
| `PRESSED_FIRST` | Erster Druck aktiv, Warten auf Hold-Schwelle oder Loslassen. |
| `HOLDING` | Hold wurde ausgelöst, Taste wird noch gehalten. |
| `AWAITING_SECOND_TAP` | Erster Tap wurde losgelassen; warte auf zweiten Druck bis Fensterende. |
| `PRESSED_SECOND` | Zweiter Druck aktiv nach bereits ausgelöstem Double-Tap. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MultiTriggerInputNode.State[] values()` | – | – | – | – |
| `static MultiTriggerInputNode.State valueOf(String name)` | – | `name` | – | – |

## `MultiTriggerInputNode.TriggerEvent`

```text
static final record MultiTriggerInputNode.TriggerEvent
```

Ausgelöstes Multiplexer-Ereignis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `context` | `String` | aktiver Input-Kontext |
| `controlId` | `String` | Steuer-ID |
| `kind` | `MultiTriggerInputNode.TriggerKind` | ausgelöster Pfad |
| `action` | `String` | Aktionsname aus dem `Binding` |
| `timestampNanos` | `long` | Zeitstempel der Auslösung in Nanosekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TriggerEvent(String context, String controlId, MultiTriggerInputNode.TriggerKind kind, String action, long timestampNanos)` | – | `context`<br>`controlId`<br>`kind`<br>`action`<br>`timestampNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String context()` | – | – | – | – |
| `String controlId()` | – | – | – | – |
| `MultiTriggerInputNode.TriggerKind kind()` | – | – | – | – |
| `String action()` | – | – | – | – |
| `long timestampNanos()` | – | – | – | – |

## `MultiTriggerInputNode.TriggerKind`

```text
static final enum MultiTriggerInputNode.TriggerKind
```

Ausgelöster Aktionspfad.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SHORT_TAP` | Kurzes Tippen nach Ablauf/ohne Double-Tap-Fenster. |
| `HOLD` | Gehaltene Eingabe über die Hold-Schwelle hinaus. |
| `DOUBLE_TAP` | Zweiter Druck innerhalb des Double-Tap-Fensters. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MultiTriggerInputNode.TriggerKind[] values()` | – | – | – | – |
| `static MultiTriggerInputNode.TriggerKind valueOf(String name)` | – | `name` | – | – |

## `NativeGlRenderDevice`

```text
final class NativeGlRenderDevice implements RenderDevice
```

Echtes OpenGL-Backend des `RenderDevice` (`#3226`): führt einen `RenderCommandBuffer` auf der GPU in einem Offscreen-Framebuffer aus und liest das Ergebnis per `glReadPixels` in das `RenderTarget` zurück (GPU-Frame-Capture). Benötigt beim Erzeugen und bei jedem `submit` einen aktuellen OpenGL-3.3-Core-Kontext (oder neuer). Mischmodi: `RenderBlendMode#REPLACE` ohne Blending, vormultipliziertes Alpha `(ONE, ONE_MINUS_SRC_ALPHA)`, additiv `(ONE, ONE)` — identisch zur Semantik des `SoftwareRasterizer`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NativeGlRenderDevice()` | Erzeugt das Gerät im aktuellen GL-Kontext. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String backendName()` | – | – | – | – |
| `ShaderDialect shaderDialect()` | – | – | – | – |
| `int maxTextureSize()` | – | – | – | – |
| `boolean supportsRenderTargetFormat(RenderTargetFormat format)` | – | `format` | – | – |
| `void submit(RenderCommandBuffer commands, RenderTarget target)` | – | `commands`<br>`target` | – | – |
| `void dispose()` | Gibt Programm und Puffer frei (Kontext muss aktuell sein). | – | – | – |

## `NativeResourceLeakDetector`

```text
final class NativeResourceLeakDetector
```

Detektor für nicht freigegebene LWJGL-Native-Memory-Allokationen, Direct-`ByteBuffer` sowie OpenGL-/OpenAL-Handles (`#3234`). Kann über `beginScope(String)` / `endScope(Scope)` pro JUnit-Testlauf aktiviert werden, stellt instrumentierte Wrapper für `MemoryUtil` und `GL11`/`AL10` sowie einen `TrackingMemoryAllocator` bereit und protokolliert verbleibende Ressourcen beim Shutdown über `reportOnShutdown(EngineLogger)`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NativeResourceLeakDetector()` | Erzeugt eine isolierte Detektor-Instanz (z. B. für dedizierte Allocator-Tests). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NativeResourceLeakDetector global()` | Liefert die globale Detektor-Instanz für Engine- und JUnit-Integration. | – | globale Instanz | – |
| `void setGlobalTrackingEnabled(boolean enabled)` | Aktiviert oder deaktiviert die globale Erfassung auch außerhalb expliziter Test-Scopes. | `enabled`: `true` für dauerhafte Shutdown-Überwachung | – | – |
| `boolean isTrackingEnabled()` | Prüft, ob aktuell mindestens ein Scope aktiv ist oder globale Erfassung eingeschaltet wurde. | – | `true`, wenn Ressourcen verfolgt werden | – |
| `NativeResourceLeakDetector.Scope beginScope(String name)` | Öffnet einen neuen Überwachungs-Scope und aktiviert die Ressourcenverfolgung. | `name`: Name des Scopes (z. B. Testmethodenname) | geöffneter `Scope` | – |
| `NativeResourceLeakDetector.LeakReport endScope(NativeResourceLeakDetector.Scope scope)` | Beendet einen Scope, entfernt alle ihm zugeordneten Einträge aus dem aktiven Bestand und liefert den Bericht. | `scope`: zu schließender Scope | Bericht über alle noch offenen Ressourcen dieses Scopes | – |
| `ByteBuffer allocByteBuffer(int capacity, String label)` | Alloziert einen verfolgten nativen `ByteBuffer` über `MemoryUtil#memAlloc(int)`. | `capacity`: Größe in Bytes (`>= 0`)<br>`label`: Diagnosebezeichnung | direkt alloziierter `ByteBuffer` | – |
| `ByteBuffer callocByteBuffer(int num, int size, String label)` | Alloziert einen genullten, verfolgten nativen `ByteBuffer` über `MemoryUtil#memCalloc(int, int)`. | `num`: Elementanzahl<br>`size`: Elementgröße in Bytes<br>`label`: Diagnosebezeichnung | direkt alloziierter `ByteBuffer` | – |
| `void free(Buffer buffer)` | Trägt die Freigabe aus und gibt den Puffer über `MemoryUtil#memFree(Buffer)` frei. | `buffer`: freizugebender Direct-Buffer (darf `null` sein) | – | – |
| `void trackDirectBuffer(ByteBuffer buffer, String label)` | Registriert einen bereits alloziierten Direct-`ByteBuffer` zur Überwachung. | `buffer`: Direct-Buffer<br>`label`: Diagnosebezeichnung | – | – |
| `void releaseDirectBuffer(Buffer buffer)` | Markiert einen überwachten Direct-`Buffer` als freigegeben. | `buffer`: freigegebener Buffer | – | – |
| `int glGenTexture(String label)` | Erzeugt eine OpenGL-Textur via `GL11#glGenTextures()` und registriert deren ID. | `label`: Diagnosebezeichnung | erzeugte OpenGL-Textur-ID | – |
| `void glDeleteTexture(int textureId)` | Entfernt die Überwachung und löscht die OpenGL-Textur via `GL11#glDeleteTextures(int)`. | `textureId`: Textur-ID | – | – |
| `void trackGlTexture(int textureId, String label)` | Registriert eine OpenGL-Textur-ID zur Leak-Überwachung. | `textureId`: Textur-ID (`> 0`)<br>`label`: Diagnosebezeichnung | – | – |
| `void releaseGlTexture(int textureId)` | Markiert eine OpenGL-Textur-ID als freigegeben. | `textureId`: Textur-ID | – | – |
| `void trackGlHandle(String subType, int handle, String label)` | Registriert ein allgemeines OpenGL-Handle (z. B. VBO, VAO, FBO, Shader). | `subType`: Typbezeichnung<br>`handle`: GL-Objekt-ID (`> 0`)<br>`label`: Diagnosebezeichnung | – | – |
| `void releaseGlHandle(String subType, int handle)` | Markiert ein allgemeines OpenGL-Handle als freigegeben. | `subType`: Typbezeichnung<br>`handle`: GL-Objekt-ID | – | – |
| `int alGenBuffer(String label)` | Erzeugt einen OpenAL-Buffer via `AL10#alGenBuffers()` und registriert ihn. | `label`: Diagnosebezeichnung | OpenAL-Buffer-ID | – |
| `void alDeleteBuffer(int bufferId)` | Löscht einen OpenAL-Buffer via `AL10#alDeleteBuffers(int)` und gibt die Überwachung frei. | `bufferId`: OpenAL-Buffer-ID | – | – |
| `void trackAlBuffer(int bufferId, String label)` | Registriert ein OpenAL-Buffer-Handle. | `bufferId`: OpenAL-Buffer-ID<br>`label`: Diagnosebezeichnung | – | – |
| `void releaseAlBuffer(int bufferId)` | Markiert ein OpenAL-Buffer-Handle als freigegeben. | `bufferId`: OpenAL-Buffer-ID | – | – |
| `void trackAlSource(int sourceId, String label)` | Registriert ein OpenAL-Source-Handle. | `sourceId`: OpenAL-Source-ID<br>`label`: Diagnosebezeichnung | – | – |
| `void releaseAlSource(int sourceId)` | Markiert ein OpenAL-Source-Handle als freigegeben. | `sourceId`: OpenAL-Source-ID | – | – |
| `static List<NativeResourceLeakDetector.ResourceLeak> collectLwjglDebugAllocatorLeaks()` | Liest optional aktive LWJGL-DebugAllocator-Leaks per `MemoryUtil#memReport`, sofern `Configuration.DEBUG_MEMORY_ALLOCATOR` aktiv ist. | – | gefundene LWJGL-Debug-Leaks (leer, wenn Debug-Allocator deaktiviert) | – |
| `NativeResourceLeakDetector.LeakReport snapshotAllLeaks()` | Erzeugt einen Schnappschuss aller aktuell nicht freigegebenen Ressourcen dieses Detektors. | – | aktueller `LeakReport` | – |
| `NativeResourceLeakDetector.LeakReport reportOnShutdown(EngineLogger logger)` | Protokolliert alle verbliebenen Ressourcen beim Shutdown über `EngineLogger` und liefert den Bericht. | `logger`: Ziel-Logger (darf `null` sein, dann Ausgabe nur über Rückgabewert) | Shutdown-`LeakReport` | – |
| `Thread installShutdownHook(EngineLogger logger)` | Registriert einen JVM-Shutdown-Hook zur automatischen Protokollierung nicht freigegebener nativer Ressourcen. | `logger`: Logger für die Shutdown-Ausgabe | erzeugter Shutdown-Thread (noch registriert) | – |
| `void clearTrackedEntries()` | Leert alle internen Tracking-Einträge (nur für isolierte Test-Bereinigung). | – | – | – |

## `NativeResourceLeakDetector.LeakReport`

```text
static final record NativeResourceLeakDetector.LeakReport
```

Abschlussbericht eines Überwachungs-Scopes oder Shutdown-Checks.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `scopeName` | `String` | Name des geprüften Scopes |
| `leaks` | `List<NativeResourceLeakDetector.ResourceLeak>` | unveränderliche Liste aller nicht freigegebenen Ressourcen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LeakReport(String scopeName, List<NativeResourceLeakDetector.ResourceLeak> leaks)` | Normalisiert die Leak-Liste. | `scopeName`: Scope-Name<br>`leaks`: gefundene Leaks | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean hasLeaks()` | Prüft, ob mindestens ein Leak vorliegt. | – | `true` bei mindestens einer nicht freigegebenen Ressource | – |
| `int totalLeaks()` | Gesamtanzahl nicht freigegebener Ressourcen. | – | Leak-Anzahl | – |
| `long leakedByteBufferCount()` | Anzahl nicht freigegebener `ByteBuffer`/Native-Memory-Blöcke. | – | Anzahl geleakter Buffer | – |
| `long leakedGlTextureCount()` | Anzahl nicht freigegebener OpenGL-Textur-IDs. | – | Anzahl geleakter GL-Texturen | – |
| `long leakedGlHandleCount()` | Anzahl sonstiger nicht freigegebener OpenGL-Handles. | – | Anzahl geleakter GL-Handles | – |
| `long leakedAlHandleCount()` | Anzahl nicht freigegebener OpenAL-Handles. | – | Anzahl geleakter AL-Handles | – |
| `String formatReport()` | Erstellt einen mehrzeiligen Menschen-lesbaren Diagnosebericht. | – | Berichtstext | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String scopeName()` | – | – | – | – |
| `List<NativeResourceLeakDetector.ResourceLeak> leaks()` | – | – | – | – |

## `NativeResourceLeakDetector.ResourceKind`

```text
static final enum NativeResourceLeakDetector.ResourceKind
```

Kategorie einer überwachten nativen Ressource.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DIRECT_BYTE_BUFFER` | Nativer `ByteBuffer` oder über `MemoryUtil` allozierter Speicherblock. |
| `GL_TEXTURE` | OpenGL-2D-Textur-Handle (`glGenTextures`). |
| `GL_HANDLE` | Sonstiges OpenGL-Objekt-Handle (VBO, VAO, FBO, Shader, Query). |
| `AL_HANDLE` | OpenAL-Objekt-Handle (Buffer oder Source). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NativeResourceLeakDetector.ResourceKind[] values()` | – | – | – | – |
| `static NativeResourceLeakDetector.ResourceKind valueOf(String name)` | – | `name` | – | – |

## `NativeResourceLeakDetector.ResourceLeak`

```text
static final record NativeResourceLeakDetector.ResourceLeak
```

Datensatz einer nicht freigegebenen Ressource inklusive Allokations-Stacktrace.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `NativeResourceLeakDetector.ResourceKind` | Ressourcenkategorie |
| `subType` | `String` | Untertyp (z. B. `"ByteBuffer"`, `"GL_TEXTURE_2D"`, `"AL_SOURCE"`) |
| `handle` | `long` | nativer Zeiger bzw. GL-/AL-Objekt-ID |
| `bytes` | `long` | Größe in Bytes (`0` bei reinen GL-/AL-Handles) |
| `label` | `String` | optionale Diagnosebezeichnung |
| `threadName` | `String` | Name des allozierenden Threads |
| `stackTrace` | `List<String>` | gekürzter Allokations-Stacktrace |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ResourceLeak(NativeResourceLeakDetector.ResourceKind kind, String subType, long handle, long bytes, String label, String threadName, List<String> stackTrace)` | – | `kind`<br>`subType`<br>`handle`<br>`bytes`<br>`label`<br>`threadName`<br>`stackTrace` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String formatLine()` | Formatiert das Leak einzeilig inklusive erstem relevanten Stack-Frame. | – | Diagnosezeile | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `NativeResourceLeakDetector.ResourceKind kind()` | – | – | – | – |
| `String subType()` | – | – | – | – |
| `long handle()` | – | – | – | – |
| `long bytes()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `String threadName()` | – | – | – | – |
| `List<String> stackTrace()` | – | – | – | – |

## `NativeResourceLeakDetector.Scope`

```text
final class NativeResourceLeakDetector.Scope implements AutoCloseable
```

Geöffneter Überwachungs-Scope, der beim Schließen `endScope(Scope)` ausführt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Scope-Bezeichnung. | – | Name | – |
| `NativeResourceLeakDetector.LeakReport report()` | Liefert den beim Beenden erzeugten Bericht (oder den aktuellen Stand bei noch offenem Scope). | – | aktueller bzw. finaler `LeakReport` | – |
| `void close()` | – | – | – | – |

## `NativeResourceLeakDetector.TrackingMemoryAllocator`

```text
static final class NativeResourceLeakDetector.TrackingMemoryAllocator implements MemoryUtil.MemoryAllocator
```

Instrumentierter `MemoryUtil.MemoryAllocator`, der jede `malloc`/`calloc`/ `realloc`/`aligned_alloc`-Allokation im zugehörigen `NativeResourceLeakDetector` erfasst.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TrackingMemoryAllocator(NativeResourceLeakDetector detector)` | Erzeugt einen Tracking-Allocator auf Basis des Standard-LWJGL-Allocators. | `detector`: Ziel-Detektor | – |
| `TrackingMemoryAllocator(MemoryUtil.MemoryAllocator delegate, NativeResourceLeakDetector detector)` | Erzeugt einen Tracking-Allocator mit explizitem Ziel-Allocator. | `delegate`: zugrundeliegender Allocator<br>`detector`: Ziel-Detektor | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long getMalloc()` | – | – | – | – |
| `long getCalloc()` | – | – | – | – |
| `long getRealloc()` | – | – | – | – |
| `long getFree()` | – | – | – | – |
| `long getAlignedAlloc()` | – | – | – | – |
| `long getAlignedFree()` | – | – | – | – |
| `long malloc(long size)` | – | `size` | – | – |
| `long calloc(long num, long size)` | – | `num`<br>`size` | – | – |
| `long realloc(long ptr, long size)` | – | `ptr`<br>`size` | – | – |
| `void free(long ptr)` | – | `ptr` | – | – |
| `long aligned_alloc(long alignment, long size)` | – | `alignment`<br>`size` | – | – |
| `void aligned_free(long ptr)` | – | `ptr` | – | – |

## `NativeSlabAllocator`

```text
final class NativeSlabAllocator implements AutoCloseable
```

Größenklassen-basierter Off-Heap-Slab-Allocator für Puffer von `64 B` bis `4 MiB` (`#3439`). Eliminiert `malloc`-Fragmentierung und Heap-Allokationen auf dem Hot-Path durch: • 249 Größenklassen (8-Byte-Schritte bis 128 B, danach 16 Unterteilungen je Zweierpotenz-Oktave bis 4 MiB; mittlerer Klassen-Verschnitt ~2,0 %), • 8-MiB-DirectBuffer-Chunks , intern verwaltet über 4-KiB-Seitenläufe mit O(1)-Coalescing und 60-Bin-Segregated-Free-List (kleine/mittlere Klassen `<= 64 KiB` nutzen Multi-Slot-Slabs, große Klassen `> 64 KiB` direkt 4-KiB-alignierte Seitenläufe), • primitive `long`-Handles ohne Objektallokation pro `alloc(int)`/`free(long)` mit 26-Bit-Generation-Tag zur sofortigen Erkennung veralteter Handles und Double-Frees.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_ALLOCATION_BYTES` | `int` | `64` | Kleinste unterstützte Allokationsklasse (64 Byte). |
| `MAX_ALLOCATION_BYTES` | `int` | `4194304` | Größte unterstützte Allokationsklasse (4 MiB). |
| `SIZE_CLASS_COUNT` | `int` | `249` | Anzahl der Größenklassen von 64 B bis einschließlich 4 MiB. |
| `INVALID_HANDLE` | `long` | `0` | Ungültiges Handle (entspricht `null` / Fehlerfall). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NativeSlabAllocator ofConfined()` | Erzeugt einen thread-gebundenen Slab-Allocator ohne Lock-Overhead. | – | neuer `Mode#CONFINED`-Allocator | – |
| `static NativeSlabAllocator ofShared()` | Erzeugt einen thread-sicheren Slab-Allocator für den Zugriff durch mehrere Threads. | – | neuer `Mode#SHARED`-Allocator | – |
| `static int sizeClassFor(int requestedBytes)` | Bestimmt die Größenklassen-Nummer (`0 .. SIZE_CLASS_COUNT - 1`) in O(1). | `requestedBytes`: angeforderte Größe in `[1, MAX_ALLOCATION_BYTES]` | Klassenindex | `IllegalArgumentException`: wenn `requestedBytes <= 0` oder `> MAX_ALLOCATION_BYTES` |
| `static int classSize(int classIndex)` | Liefert die Blockgröße einer Größenklasse in Bytes. | `classIndex`: Klassenindex in `[0, SIZE_CLASS_COUNT - 1]` | Blockgröße in Bytes | – |
| `long alloc(int requestedBytes)` | Alloziert einen Off-Heap-Puffer für mindestens `requestedBytes` Bytes. | `requestedBytes`: gewünschte Nutzgröße in `[1, MAX_ALLOCATION_BYTES]` | primitives Allokations-Handle | `IllegalArgumentException`: bei ungültiger Größe<br>`IllegalStateException`: wenn der Allocator geschlossen ist oder ein Fremd-Thread auf einen `Mode#CONFINED`-Allocator zugreift |
| `void free(long handle)` | Gibt ein zuvor per `alloc(int)` erhaltenes Handle wieder frei. | `handle`: Allokations-Handle | – | `IllegalArgumentException`: bei ungültigem, veraltetem oder bereits freigegebenem Handle<br>`IllegalStateException`: wenn der Allocator geschlossen ist oder ein Fremd-Thread auf einen `Mode#CONFINED`-Allocator zugreift |
| `ByteBuffer slabBuffer(long handle)` | Liefert den zugrundeliegenden direkten `ByteBuffer` für dieses Handle (zur Null-Allokations-Nutzung zusammen mit `byteOffset(long)`). | `handle`: gültiges Allokations-Handle | zugrundeliegender direkter `ByteBuffer` in nativer Byte-Order | – |
| `int byteOffset(long handle)` | Liefert den Byte-Offset dieser Allokation innerhalb von `slabBuffer(long)`. | `handle`: gültiges Allokations-Handle | Byte-Offset (mindestens 8-Byte-aligniert, ab 1 KiB mindestens 64-Byte-aligniert) | – |
| `int requestedSize(long handle)` | Liefert die ursprünglich angeforderte Nutzgröße in Bytes. | `handle`: gültiges Allokations-Handle | angeforderte Größe | – |
| `int blockCapacity(long handle)` | Liefert die tatsächliche Klassen-Blockgröße dieses Handles in Bytes. | `handle`: gültiges Allokations-Handle | Blockkapazität in Bytes | – |
| `ByteBuffer slice(long handle)` | Erzeugt einen direkten `ByteBuffer`-Slice exakt über die angeforderte Nutzlänge des Handles. | `handle`: gültiges Allokations-Handle | Slice der Länge `requestedSize(long)` | – |
| `long liveRequestedBytes()` | Summe aller aktuell aktiv angeforderten Nutzbytes. | – | aktive Nutzbytes | – |
| `long liveAllocatedBytes()` | Summe der belegten Klassen-Blockgrößen aller aktiven Allokationen. | – | belegte Blockbytes | – |
| `long reservedBytes()` | Aktuell insgesamt vom OS/DirectBuffer-Pool reservierte Off-Heap-Bytes. | – | reservierte Bytes | – |
| `double internalOverheadRatio()` | Relativer interner Klassen-Verschnitt `(liveAllocatedBytes - liveRequestedBytes) / liveRequestedBytes`. | – | interner Overhead-Anteil (&gt;= 0) | – |
| `double totalOverheadRatio()` | Relativer Gesamt-Speicher-Overhead `(reservedBytes - liveRequestedBytes) / liveRequestedBytes`. | – | Gesamt-Overhead-Anteil (&gt;= 0) | – |
| `long peakLiveRequestedBytes()` | Höchststand der gleichzeitig aktiv angeforderten Nutzbytes über die Lebensdauer (bis `close()`). | – | maximal gleichzeitig belegte Nutzbytes | – |
| `double peakOverheadRatio()` | Relativer Speicher-Overhead bezogen auf den Höchststand der angeforderten Nutzbytes `(reservedBytes - peakLiveRequestedBytes) / peakLiveRequestedBytes`. | – | Spitzen-Overhead-Anteil (&gt;= 0) | – |
| `long liveAllocationCount()` | Anzahl aktuell aktiver Allokationen. | – | aktive Allokationen | – |
| `int activeSlabCount()` | Anzahl aktuell aktiver Multi-Slot-Slabs (`<= 64 KiB`). | – | aktive Slabs | – |
| `long totalAllocations()` | Gesamtzahl bisher durchgeführter `alloc(int)`-Aufrufe. | – | Allokationszähler | – |
| `long totalFrees()` | Gesamtzahl bisher durchgeführter `free(long)`-Aufrufe. | – | Freigabezähler | – |
| `long trimEmptySlabs()` | Gibt alle vollständig leeren Chunks im Warm-Cache sofort frei. | – | Anzahl freigegebener Bytes | – |
| `void close()` | Schließt den Allocator und verwirft alle internen Chunk- und Slab-Referenzen. | – | – | – |

## `NativeSlabAllocator.Mode`

```text
static final enum NativeSlabAllocator.Mode
```

Thread-Sicherheitsmodell des Allocators.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONFINED` | Nur für den erzeugenden Thread (ohne Lock-Overhead). |
| `SHARED` | Thread-sicher über internen `ReentrantLock`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NativeSlabAllocator.Mode[] values()` | – | – | – | – |
| `static NativeSlabAllocator.Mode valueOf(String name)` | – | `name` | – | – |

## `NetRole`

```text
final record NetRole
```

Netzwerk-Rollenmodell (`#5027`): einheitliche Abstraktion für Autorität, Besitz und Ausführungskontext eines Prozesses/Peers, sodass Gameplay-Code ausschließlich über `isServer()`, `hasAuthority(int)`, `isLocallyOwned(int)` und `shouldRun(Execution, int)` entscheidet – unabhängig davon, ob die Sitzung als Dedicated-Server, Listen-Server, Peer-to-Peer oder offline läuft. Regeln: • `Topology#DEDICATED_SERVER` / `Topology#LISTEN_SERVER`: Peer `SERVER_PEER` (0) ist der Server und besitzt die Autorität über alle Objekte; Clients (Peer ≥ 1) haben keine Autorität, steuern aber ihre eigenen Objekte (`isLocallyOwned(int)`). Ein Dedicated-Server hat keinen lokalen Spieler und keine Präsentation, ein Listen-Server beides. • `Topology#PEER_TO_PEER`: Jeder Peer hat die Autorität über seine eigenen Objekte; über unbesessene Objekte (`UNOWNED`) und Welt-Logik entscheidet der Sitzungs-Autoritäts-Peer (deterministisch der kleinste Peer-Index). `isServer()` ist nur auf diesem Peer `true`, damit „einmal pro Sitzung“-Logik genau einmal läuft. • `Topology#STANDALONE`: ein einziger Prozess, der alles darf.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `topology` | `NetRole.Topology` | Topologie der Sitzung |
| `localPeerId` | `int` | Index dieses Peers (`0` = Server bzw. Sitzungs-Autorität) |
| `authorityPeerId` | `int` | Peer mit Server-/Sitzungsautorität |
| `hasLocalPlayer` | `boolean` | ob auf diesem Peer ein Spieler sitzt (Input, Präsentation) |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SERVER_PEER` | `int` | `0` | Peer-Index des Servers bzw. der Sitzungs-Autorität. |
| `UNOWNED` | `int` | `-1` | Besitzer-Kennung für Objekte ohne Besitzer (Welt-Objekte). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NetRole(NetRole.Topology topology, int localPeerId, int authorityPeerId, boolean hasLocalPlayer)` | Validiert die Rolle. | `topology`<br>`localPeerId`<br>`authorityPeerId`<br>`hasLocalPlayer` | `IllegalArgumentException`: bei inkonsistenten Werten |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NetRole standalone()` | Offline-Rolle. | – | Rolle | – |
| `static NetRole dedicatedServer()` | Rolle eines Dedicated-Servers. | – | Rolle | – |
| `static NetRole dedicatedClient(int peerId)` | Rolle eines Clients an einem Dedicated-Server. | `peerId`: Client-Index (≥ 1) | Rolle | – |
| `static NetRole listenServerHost()` | Rolle des Hosts eines Listen-Servers. | – | Rolle | – |
| `static NetRole listenServerClient(int peerId)` | Rolle eines Clients an einem Listen-Server. | `peerId`: Client-Index (≥ 1) | Rolle | – |
| `static NetRole peer(int peerId)` | Rolle eines Peers in einer Peer-to-Peer-Sitzung; Sitzungs-Autorität ist Peer 0. | `peerId`: Peer-Index (≥ 0) | Rolle | – |
| `boolean isServer()` | Ob dieser Peer Server bzw. Sitzungs-Autorität ist (Welt-Logik läuft genau hier). | – | `true` auf Server, Listen-Host, P2P-Autoritäts-Peer und offline | – |
| `boolean isClient()` | Ob dieser Peer ein reiner Client ist. | – | `true`, wenn nicht `isServer()` | – |
| `boolean hasPresentation()` | Ob dieser Peer Grafik/Audio/UI darstellt. | – | `true` außer auf einem Dedicated-Server | – |
| `boolean isServerAuthoritative()` | Ob die Topologie autoritativ über einen Server läuft. | – | `true` bei Dedicated- und Listen-Server | – |
| `boolean hasAuthority(int ownerPeerId)` | Ob dieser Peer die Autorität über ein Objekt mit dem gegebenen Besitzer hat. | `ownerPeerId`: Besitzer-Peer oder `UNOWNED` | `true`, wenn Zustandsänderungen an dem Objekt hier verbindlich sind | – |
| `int authorityFor(int ownerPeerId)` | Peer, der die Autorität über ein Objekt mit dem gegebenen Besitzer hält (Adressat von Eingabe-Absichten). | `ownerPeerId`: Besitzer-Peer oder `UNOWNED` | Peer-Index der Autorität | – |
| `boolean isLocallyOwned(int ownerPeerId)` | Ob ein Objekt diesem Peer gehört (lokale Steuerung, Input-Erzeugung). | `ownerPeerId`: Besitzer-Peer oder `UNOWNED` | `true`, wenn der Besitzer dieser Peer ist | – |
| `boolean shouldRun(NetRole.Execution execution, int ownerPeerId)` | Entscheidet, ob ein Codeblock mit dem gegebenen Ausführungskontext für ein Objekt hier laufen soll. | `execution`: Ausführungskontext<br>`ownerPeerId`: Besitzer des betroffenen Objekts oder `UNOWNED` | `true`, wenn der Block auf diesem Peer ausgeführt wird | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `NetRole.Topology topology()` | – | – | – | – |
| `int localPeerId()` | – | – | – | – |
| `int authorityPeerId()` | – | – | – | – |
| `boolean hasLocalPlayer()` | – | – | – | – |

## `NetRole.Execution`

```text
static final enum NetRole.Execution
```

Ausführungskontext eines Codeblocks.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `EVERYWHERE` | Läuft überall. |
| `SERVER_ONLY` | Nur auf dem Server bzw. der Sitzungs-Autorität (genau einmal pro Sitzung). |
| `AUTHORITY` | Nur dort, wo die Autorität über das Objekt liegt. |
| `OWNER` | Nur beim Besitzer des Objekts (lokale Steuerung, Input). |
| `PRESENTATION` | Nur auf Peers mit Präsentation (Grafik, Audio, UI); nie auf einem Dedicated-Server. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NetRole.Execution[] values()` | – | – | – | – |
| `static NetRole.Execution valueOf(String name)` | – | `name` | – | – |

## `NetRole.Topology`

```text
static final enum NetRole.Topology
```

Topologie einer Netzwerksitzung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `STANDALONE` | Offline, ein Prozess. |
| `DEDICATED_SERVER` | Server ohne lokalen Spieler, Clients verbinden sich. |
| `LISTEN_SERVER` | Server mit lokalem Spieler (Host), weitere Clients verbinden sich. |
| `PEER_TO_PEER` | Gleichberechtigte Peers, Autorität je Besitz. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NetRole.Topology[] values()` | – | – | – | – |
| `static NetRole.Topology valueOf(String name)` | – | `name` | – | – |

## `NetScriptBindings`

```text
final class NetScriptBindings
```

Multiplayer-Skriptbefehle für `.vjava` (`#5049`). Ein Netz-Skript läuft vollständig ohne Java-Code: Es deklariert typisierte Parameter, server-autoritative `@replicated`-Variablen und RPCs, startet per `host`/`join` eine TCP-Sitzung und wartet mit `await` auf Lobby- oder Zustandsbedingungen. Die Syntax folgt vJava (Einrückungsblöcke mit `:`, `$`-Zuweisungen, `//`-Kommentare): param string role param int port &#64;replicated int ja = 0 rpc abstimmen(bool stimme): if stimme: $ ja = ja + 1 if role == "host": host port else: join "127.0.0.1", port await lobby.players == 2 rpc abstimmen(true) log "Ja-Stimmen: " + ja Befehle: `param <typ> <name>`, `@replicated <typ> <name> = <ausdruck>`, `default <name> = <ausdruck>` (lokal), `$ <name> = <ausdruck>`, `if/elif/else`, `rpc <name>(<typ> <p>, …):` (Definition), `rpc <name>(<args>)` (Aufruf), `host <port>`, `join <adresse>, <port>`, `await <bedingung>`, `log <ausdruck>`. Typen: `int`, `bool`, `string`. Lobby-Abfragen: `lobby.players`, `lobby.playerId`, `lobby.isHost`, `lobby.connected`; in RPC-Rümpfen zusätzlich `rpc.sender`. Typprüfung: `compile(String, String)` prüft statisch Zuweisungs-, Bedingungs- und RPC-Argumenttypen, unbekannte Namen und schreibgeschützte Ziele und meldet Fehler mit Zeilennummer als `NetScriptException`. Der Host prüft eingehende RPC-Argumente zur Laufzeit erneut gegen die Signatur. Semantik: RPCs laufen immer auf dem Host (Server-Autorität). Nur der Host schreibt `@replicated`-Variablen; jede Änderung wird an alle Clients gesendet. Wire-Format: UTF-8-Zeilen (`WELCOME`, `LOBBY`, `SET`, `RPC`, `ERR`) über TCP.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HOSTED_PREFIX` | `String` | `"HOSTED port="` | Log-Präfix, mit dem der Host seinen gebundenen Port meldet (`HOSTED port=1234`). |
| `DEFAULT_TIMEOUT` | `Duration` | – | Standard-Zeitlimit für `await`, `join` und das Warten des Hosts auf Client-Abmeldungen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NetScriptBindings.Script compile(String name, String source)` | Kompiliert und typprüft ein Netz-Skript. | `name`: Skriptname für Meldungen<br>`source`: Quelltext | ausführbares Skript | `NetScriptException`: bei Syntax- oder Typfehlern |
| `static void main(String[] args)` | Startet ein Netz-Skript als eigenständigen Prozess: `<skript.vjava> [key=value …] [--timeout=sek]`. Ausgaben gehen zeilenweise auf `System.out`. | `args`: Kommandozeile | – | `IOException`: wenn die Skriptdatei nicht lesbar ist |

## `NetScriptBindings.NetScriptException`

```text
static final class NetScriptBindings.NetScriptException extends RuntimeException
```

Typ- oder Laufzeitfehler eines Netz-Skripts mit Zeilennummer.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NetScriptException(int line, String message)` | Erzeugt einen Fehler. | `line`: 1-basierte Zeile (`0` = unbekannt)<br>`message`: Beschreibung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int line()` | Liefert die Zeilennummer. | – | 1-basierte Zeile | – |

## `NetScriptBindings.Options`

```text
static final record NetScriptBindings.Options
```

Laufzeitoptionen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `timeout` | `Duration` | Zeitlimit je `await`/`join` und für das Abmelden der Clients am Host-Ende |
| `log` | `Consumer<String>` | Senke für `log`-Ausgaben und Sitzungsmeldungen |
| `onHosted` | `IntConsumer` | Rückruf mit dem tatsächlich gebundenen Host-Port |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Options(Duration timeout, Consumer<String> log, IntConsumer onHosted)` | Normalisiert `null`-Werte. | `timeout`<br>`log`<br>`onHosted` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NetScriptBindings.Options defaults()` | Standardoptionen ohne Log-Senke. | – | Optionen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Duration timeout()` | – | – | – | – |
| `Consumer<String> log()` | – | – | – | – |
| `IntConsumer onHosted()` | – | – | – | – |

## `NetScriptBindings.RunResult`

```text
static final record NetScriptBindings.RunResult
```

Ergebnis eines Skriptlaufs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `replicated` | `Map<String, Object>` | Endstand aller `@replicated`-Variablen |
| `playerId` | `int` | eigene Spieler-ID (`0` = Host) |
| `host` | `boolean` | ob diese Instanz Host war |
| `log` | `List<String>` | alle `log`-Ausgaben in Reihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RunResult(Map<String, Object> replicated, int playerId, boolean host, List<String> log)` | Kopiert die Sammlungen unveränderlich. | `replicated`<br>`playerId`<br>`host`<br>`log` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, Object> replicated()` | – | – | – | – |
| `int playerId()` | – | – | – | – |
| `boolean host()` | – | – | – | – |
| `List<String> log()` | – | – | – | – |

## `NetScriptBindings.Script`

```text
static final class NetScriptBindings.Script
```

Kompiliertes, typgeprüftes Netz-Skript; jeder `run`-Aufruf ist eine eigene Netzwerk-Instanz.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Skriptnamen. | – | Name | – |
| `Map<String, NetScriptBindings.ValueType> parameterTypes()` | Liefert die deklarierten Parametertypen. | – | Parametername → Typ | – |
| `Map<String, List<NetScriptBindings.ValueType>> rpcSignatures()` | Liefert die RPC-Signaturen. | – | RPC-Name → Parametertypen | – |
| `NetScriptBindings.RunResult run(Map<String, String> paramValues, NetScriptBindings.Options options)` | Führt das Skript blockierend aus. | `paramValues`: Parameterwerte als Text (werden gegen die deklarierten Typen geprüft)<br>`options`: Laufzeitoptionen | Endstand | `NetScriptException`: bei Laufzeitfehlern, Zeitüberschreitung oder Typfehlern in Parametern |

## `NetScriptBindings.ValueType`

```text
static final enum NetScriptBindings.ValueType
```

Skript-Werttypen.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `INT` | Ganzzahl (`long`). |
| `BOOL` | Wahrheitswert. |
| `STRING` | Zeichenkette. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static NetScriptBindings.ValueType[] values()` | – | – | – | – |
| `static NetScriptBindings.ValueType valueOf(String name)` | – | `name` | – | – |

## `OffHeapBlockPool`

```text
final class OffHeapBlockPool implements AutoCloseable
```

Thread-sicherer Pool gleich großer, alignierter Off-Heap-Speicherblöcke (`#3426`, genutzt von den ECS-Archetype-Chunks aus `#3423`). Blöcke werden in Slabs (ein großer Direct-Buffer) reserviert und als alignierte Slices herausgegeben. Freigegebene Blöcke wandern zurück in eine Freiliste und werden wiederverwendet, sodass der reservierte Off-Heap-Speicher (RSS) nach der Aufwärmphase konstant bleibt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OffHeapBlockPool(int blockSize, int alignment, int blocksPerSlab)` | Erzeugt einen Pool. | `blockSize`: Blockgröße in Bytes (Vielfaches von `alignment`)<br>`alignment`: Alignment jedes Blocks (Zweierpotenz)<br>`blocksPerSlab`: Anzahl Blöcke pro Slab-Reservierung (mindestens 1) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ByteBuffer acquire()` | Entnimmt einen Block (reserviert bei Bedarf einen neuen Slab). Der Block ist genullt, hat Position 0, Limit = Kapazität = Blockgröße und native Byte-Order. | – | alignierter Off-Heap-Block | `IllegalStateException`: wenn der Pool geschlossen ist |
| `void release(ByteBuffer block)` | Gibt einen Block an den Pool zurück. | `block`: zuvor per `acquire()` erhaltener Block | – | `IllegalArgumentException`: wenn der Block nicht passt oder bereits freigegeben wurde |
| `int blockSize()` | Liefert die Blockgröße. | – | Blockgröße in Bytes | – |
| `int alignment()` | Liefert das Block-Alignment. | – | Alignment in Bytes | – |
| `long reservedBytes()` | Liefert den insgesamt reservierten Off-Heap-Speicher. | – | reservierte Bytes (inkl. Alignment-Verschnitt) | – |
| `int totalBlocks()` | Liefert die Anzahl aller jemals reservierten Blöcke. | – | Gesamtanzahl Blöcke | – |
| `int freeBlockCount()` | Liefert die Anzahl der aktuell freien Blöcke. | – | freie Blöcke | – |
| `void close()` | Schließt den Pool und verwirft die Freiliste; der native Speicher wird mit den Buffern freigegeben. | – | – | – |

## `PackageSignatureVerifier`

```text
final class PackageSignatureVerifier
```

Prüfung abgetrennter Ed25519-Signaturen für `.vpak`-Archive und Plugin-Module (`#3225`). Neben jeder signierten Datei liegt eine Signaturdatei `<datei>.sig`. Sie enthält ein Herausgeber-Zertifikat (öffentlicher Ed25519-Schlüssel, Ablaufdatum, signiert von einem Wurzelschlüssel des `TrustStore`) und eine Ed25519-Signatur des Herausgebers über ein Signatur-Manifest: SHA-256 des Kopfbereichs (die ersten `headerLength` Bytes), SHA-256 der gesamten Datei und die Dateilänge. Die Prüfung erfolgt vor dem Mounten bzw. Laden in dieser Reihenfolge: Zertifikat gegen den Trust-Store, Manifest-Signatur, dann der Kopfbereich — eine Abweichung dort führt sofort, ohne den Rest der Datei zu lesen oder irgendetwas zu extrahieren, zu einer `SecurityException` — und zuletzt der Hash über die gesamte Datei. Kryptographie ausschließlich über `java.security` (Ed25519 seit JDK 15).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SIGNATURE_SUFFIX` | `String` | `".sig"` | Dateiendung der abgetrennten Signatur. |
| `DEFAULT_HEADER_LENGTH` | `int` | `4096` | Standardlänge des gesondert gehashten Kopfbereichs in Bytes. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PackageSignatureVerifier(PackageSignatureVerifier.TrustStore trustStore, Clock clock)` | Erzeugt einen Verifier. | `trustStore`: vertrauenswürdige Wurzelschlüssel<br>`clock`: Uhr für die Ablaufprüfung der Zertifikate | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String keyId(PublicKey key)` | Schlüssel-ID: die ersten 16 Hex-Zeichen von SHA-256 des X.509-kodierten Schlüssels. | `key`: öffentlicher Schlüssel | Schlüssel-ID | – |
| `static Path signFile(Path file, int headerLength, PackageSignatureVerifier.PublisherCertificate certificate, PrivateKey publisherKey)` | Signiert eine Datei und schreibt `<datei>.sig`. | `file`: zu signierende Datei<br>`headerLength`: Länge des gesondert gehashten Kopfbereichs<br>`certificate`: Herausgeber-Zertifikat<br>`publisherKey`: privater Herausgeber-Schlüssel | Pfad der Signaturdatei | `IOException`: bei Dateifehlern<br>`GeneralSecurityException`: bei Kryptofehlern |
| `static byte[] sign(InputStream data, int headerLength, PackageSignatureVerifier.PublisherCertificate certificate, PrivateKey publisherKey)` | Erzeugt eine abgetrennte Signatur für einen Datenstrom. | `data`: Daten<br>`headerLength`: Länge des Kopfbereichs (`> 0`)<br>`certificate`: Herausgeber-Zertifikat<br>`publisherKey`: privater Herausgeber-Schlüssel | Signaturdatei-Inhalt | `IOException`: bei Lesefehlern<br>`GeneralSecurityException`: bei Kryptofehlern |
| `static Path signatureFileFor(Path file)` | Pfad der abgetrennten Signatur einer Datei. | `file`: Datei | `<datei>.sig` | – |
| `PackageSignatureVerifier.VerifiedPackage verifyFile(Path file)` | Prüft eine Datei gegen ihre abgetrennte Signatur `<datei>.sig`. | `file`: Datei | Prüfergebnis | `SecurityException`: wenn Signatur fehlt, ungültig ist oder die Datei manipuliert wurde |
| `PackageSignatureVerifier.VerifiedPackage verify(InputStream data, byte[] detachedSignature)` | Prüft einen Datenstrom gegen eine abgetrennte Signatur. Bei manipuliertem Kopfbereich wird nach dem Lesen der ersten `headerLength` Bytes abgebrochen. | `data`: Daten<br>`detachedSignature`: Inhalt der Signaturdatei | Prüfergebnis | `IOException`: bei Lesefehlern<br>`SecurityException`: bei ungültiger Signatur, unbekanntem Aussteller, abgelaufenem Zertifikat oder abweichenden Bytes |

## `PackageSignatureVerifier.PublisherCertificate`

```text
static final record PackageSignatureVerifier.PublisherCertificate
```

Herausgeber-Zertifikat: bindet einen Ed25519-Schlüssel an einen Namen, signiert von einem Wurzelschlüssel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `subject` | `String` | Herausgebername |
| `publicKey` | `byte[]` | X.509-kodierter öffentlicher Ed25519-Schlüssel des Herausgebers |
| `notAfter` | `long` | Ablaufzeitpunkt (Epoch-Sekunden) |
| `issuerKeyId` | `String` | Schlüssel-ID des ausstellenden Wurzelschlüssels |
| `signature` | `byte[]` | Ed25519-Signatur des Ausstellers über die übrigen Felder |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PublisherCertificate(String subject, byte[] publicKey, long notAfter, String issuerKeyId, byte[] signature)` | Kopiert die Byte-Felder. | `subject`: Herausgebername<br>`publicKey`: öffentlicher Schlüssel<br>`notAfter`: Ablaufzeitpunkt<br>`issuerKeyId`: Aussteller-ID<br>`signature`: Signatur | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PackageSignatureVerifier.PublisherCertificate issue(String subject, PublicKey publisherKey, Instant notAfter, PublicKey rootPublic, PrivateKey rootPrivate)` | Stellt ein Zertifikat mit einem Wurzelschlüssel aus. | `subject`: Herausgebername<br>`publisherKey`: öffentlicher Schlüssel des Herausgebers<br>`notAfter`: Ablaufzeitpunkt<br>`rootPublic`: öffentlicher Wurzelschlüssel<br>`rootPrivate`: privater Wurzelschlüssel | Zertifikat | `GeneralSecurityException`: bei Kryptofehlern |
| `byte[] publicKey()` | Öffentlicher Schlüssel als Kopie. | – | X.509-kodierter Schlüssel | – |
| `byte[] signature()` | Signatur als Kopie. | – | Signatur | – |
| `boolean equals(Object other)` | – | `other` | – | – |
| `int hashCode()` | – | – | – | – |
| `String toString()` | – | – | – | – |
| `String subject()` | – | – | – | – |
| `long notAfter()` | – | – | – | – |
| `String issuerKeyId()` | – | – | – | – |

## `PackageSignatureVerifier.TrustStore`

```text
static final class PackageSignatureVerifier.TrustStore
```

Vertrauenswürdige Ed25519-Wurzelschlüssel nach Schlüssel-ID.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TrustStore()` | Erzeugt einen leeren Trust-Store. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PackageSignatureVerifier.TrustStore addRoot(PublicKey rootKey)` | Nimmt einen Wurzelschlüssel auf. | `rootKey`: öffentlicher Ed25519-Schlüssel | dieser Trust-Store | – |
| `PublicKey root(String keyId)` | Sucht einen Wurzelschlüssel. | `keyId`: Schlüssel-ID (`keyId(PublicKey)`) | Schlüssel oder `null` | – |

## `PackageSignatureVerifier.VerifiedPackage`

```text
static final record PackageSignatureVerifier.VerifiedPackage
```

Ergebnis einer erfolgreichen Prüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `publisher` | `String` | Herausgebername aus dem Zertifikat |
| `fileSha256` | `String` | SHA-256 der Datei (hex) |
| `bytesRead` | `long` | gelesene Bytes |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `VerifiedPackage(String publisher, String fileSha256, long bytesRead)` | – | `publisher`<br>`fileSha256`<br>`bytesRead` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String publisher()` | – | – | – | – |
| `String fileSha256()` | – | – | – | – |
| `long bytesRead()` | – | – | – | – |

## `PathCanon`

```text
final class PathCanon
```

Kanonische Pfadnormalisierung (`#5433`). `canonical(String)` vereinheitlicht Trennzeichen (`\` → `/`), entfernt doppelte Trenner, `.`-Segmente und führende `/`, löst `..` auf (ohne die Wurzel zu verlassen) und normalisiert nach Unicode-NFC (macOS liefert Dateinamen als NFD). `findCaseCollisions(Collection)` meldet Pfade, die sich nur in Groß-/Kleinschreibung oder Unicode-Form unterscheiden – auf case-insensitiven Dateisystemen (macOS/Windows) überschreiben sie sich gegenseitig unbemerkt, auf Linux und in `.vpak`-Archiven sind es zwei verschiedene Dateien. Das Studio meldet solche Funde als Lint-Warnung `{@value #CASE_COLLISION}`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CASE_COLLISION` | `String` | `"CASE_COLLISION"` | Stabiler Diagnose-Code für Groß-/Kleinschreibungskollisionen. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String canonical(String path)` | Kanonisiert einen relativen Pfad. | `path`: Rohpfad | kanonischer Pfad (`/`-getrennt, NFC, ohne `.`/`..`, ohne führenden `/`) | `IllegalArgumentException`: wenn `..` die Wurzel verlassen würde |
| `static String caseKey(String path)` | Liefert den Vergleichsschlüssel für case-insensitive Dateisysteme (kanonisch, NFC, Unicode-Kleinschreibung). | `path`: Rohpfad | Schlüssel | – |
| `static List<PathCanon.CaseCollision> findCaseCollisions(Collection<String> paths)` | Sucht Kollisionen in einer Pfadmenge. | `paths`: Pfade (beliebige Trenner/Unicode-Form) | Kollisionsgruppen, sortiert nach Schlüssel | – |
| `static List<PathCanon.CaseCollision> scan(VfsSource source)` | Sucht Kollisionen in allen Dateien einer `VfsSource` (z. B. `.vpak`-Archiv). | `source`: Quelle | Kollisionsgruppen | `IOException`: bei Lesefehlern |
| `static List<PathCanon.CaseCollision> scan(Path root)` | Sucht Kollisionen in allen regulären Dateien unterhalb eines Verzeichnisses. | `root`: Wurzel | Kollisionsgruppen (Pfade relativ zur Wurzel) | `IOException`: bei Lesefehlern |

## `PathCanon.CaseCollision`

```text
static final record PathCanon.CaseCollision
```

Eine Gruppe kollidierender Pfade.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `directory` | `String` | kanonischer Elternordner (`""` = Wurzel) |
| `paths` | `List<String>` | die kollidierenden Pfade (Struktur vereinheitlicht, Unicode-Form erhalten, sortiert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CaseCollision(String directory, List<String> paths)` | Kopiert die Pfadliste unveränderlich. | `directory`<br>`paths` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String message()` | Menschenlesbare Meldung. | – | Meldung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String directory()` | – | – | – | – |
| `List<String> paths()` | – | – | – | – |

## `PieceTable`

```text
final class PieceTable
```

Unveränderlicher Piece-Table-Textpuffer (`#1224`) für den Studio-Editor. Der Text wird als Folge von Stücken (`piece`) über zwei Puffer beschrieben: den unveränderlichen Originalpuffer und einen nur angehängten Add-Puffer. Die Stücke liegen in einem persistenten Treap mit Teilbaum-Aggregaten (Länge, Zeilenumbrüche); jede Änderung (`insert`, `delete`) liefert eine neue Instanz in erwartet `O(log n)` und teilt alle unveränderten Knoten mit der Vorgängerversion. Damit sind alte Versionen (Undo-Schnappschüsse) kostenlos und bytegenau erhalten. Der Zeilenstart-Index entsteht aus den Aggregaten und den sortierten `'\n'`-Positionen je Puffer: `lineStart(int)` und `lineOfOffset(int)` laufen in `O(log n)`. Die Puffer werden zwischen allen Versionen einer Dokumentfamilie geteilt; Instanzen sind daher nicht thread-sicher.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PieceTable of(String text)` | Erzeugt einen Puffer mit `text` als Originalinhalt. | `text`: Anfangstext | neuer Puffer | – |
| `int length()` | Liefert die Textlänge in `char`s. | – | Länge | – |
| `int lineCount()` | Liefert die Zeilenanzahl (`'\n'`-Anzahl + 1). | – | Zeilenanzahl | – |
| `int pieceCount()` | Liefert die Anzahl der Stücke (Diagnose). | – | Stückzahl | – |
| `PieceTable insert(int offset, String text)` | Fügt `text` an `offset` ein. | `offset`: Einfügeposition `0..length()`<br>`text`: einzufügender Text | neue Version | `IndexOutOfBoundsException`: bei ungültigem Offset |
| `PieceTable delete(int offset, int length)` | Löscht `length` Zeichen ab `offset`. | `offset`: Startposition<br>`length`: Anzahl Zeichen | neue Version | `IndexOutOfBoundsException`: bei ungültigem Bereich |
| `char charAt(int offset)` | Liefert das Zeichen an `offset`. | `offset`: Position | Zeichen | – |
| `String substring(int start, int end)` | Liefert den Text im Bereich `[start, end)`. | `start`: Startposition<br>`end`: exklusives Ende | Teiltext | – |
| `String text()` | Liefert den gesamten Text. | – | Text | – |
| `int lineStart(int line)` | Liefert den Offset des Zeilenanfangs (0-basierte Zeile). | `line`: Zeile `0..lineCount()-1` | Offset des ersten Zeichens der Zeile | – |
| `int lineOfOffset(int offset)` | Liefert die 0-basierte Zeile, in der `offset` liegt. | `offset`: Position `0..length()` | Zeile | – |
| `String line(int line)` | Liefert den Inhalt einer Zeile ohne Zeilenumbruch. | `line`: 0-basierte Zeile | Zeileninhalt | – |

## `PieceTableEditor`

```text
final class PieceTableEditor
```

Editor-Dokument auf Basis von `PieceTable` mit gruppierten Edit-Transaktionen und Undo-Reduktion (`#1224`). Jede Transaktion merkt sich nur die unveränderlichen Versionen vor und nach der Änderung (strukturell geteilt), Undo/Redo sind daher `O(1)` und bytegenau. Explizite Transaktionen (`beginTransaction(String)`/`commitTransaction()`) bündeln beliebig viele Änderungen zu einem Undo-Schritt. Einzeländerungen außerhalb einer Transaktion werden reduziert: zusammenhängendes Tippen bzw. zusammenhängendes Rückwärtslöschen (Backspace) verschmilzt mit dem vorherigen Undo-Schritt, bis ein Zeilenumbruch eingefügt wird, die Richtung wechselt oder `MAX_COALESCED_EDITS` erreicht ist.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_COALESCED_EDITS` | `int` | `256` | Maximale Zahl von Einzeländerungen, die zu einem Undo-Schritt verschmolzen werden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PieceTableEditor(PieceTable initial)` | Erzeugt einen Editor mit unbegrenzter Undo-Tiefe. | `initial`: Anfangsversion | – |
| `PieceTableEditor(PieceTable initial, int maxUndo)` | Erzeugt einen Editor. | `initial`: Anfangsversion<br>`maxUndo`: maximale Zahl aufbewahrter Undo-Schritte (`>= 1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PieceTable current()` | Liefert die aktuelle Version. | – | Version | – |
| `void insert(int offset, String text)` | Fügt Text ein. | `offset`: Position<br>`text`: Text | – | – |
| `void delete(int offset, int length)` | Löscht Text. | `offset`: Startposition<br>`length`: Anzahl Zeichen | – | – |
| `void replace(int offset, int length, String text)` | Ersetzt einen Bereich als ein Undo-Schritt. | `offset`: Startposition<br>`length`: zu ersetzende Länge<br>`text`: neuer Text | – | – |
| `void beginTransaction(String label)` | Öffnet eine explizite Transaktion; alle folgenden Änderungen bilden einen Undo-Schritt. | `label`: Beschriftung | – | `IllegalStateException`: falls bereits eine Transaktion offen ist |
| `void commitTransaction()` | Schließt die offene Transaktion ab (leere Transaktionen werden verworfen). | – | – | `IllegalStateException`: ohne offene Transaktion |
| `void rollbackTransaction()` | Verwirft die offene Transaktion und stellt die Version vor ihrem Beginn wieder her. | – | – | `IllegalStateException`: ohne offene Transaktion |
| `void seal()` | Beendet die laufende Undo-Reduktion; die nächste Änderung beginnt einen neuen Undo-Schritt. | – | – | – |
| `boolean undo()` | Macht den letzten Undo-Schritt rückgängig. | – | `true`, falls etwas rückgängig gemacht wurde | – |
| `boolean redo()` | Wiederholt den zuletzt rückgängig gemachten Schritt. | – | `true`, falls etwas wiederholt wurde | – |
| `int undoDepth()` | Liefert die Zahl verfügbarer Undo-Schritte. | – | Undo-Tiefe | – |
| `int redoDepth()` | Liefert die Zahl verfügbarer Redo-Schritte. | – | Redo-Tiefe | – |

## `PieceTableEditor.Transaction`

```text
static final record PieceTableEditor.Transaction
```

Ein abgeschlossener Undo-Schritt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Beschriftung |
| `before` | `PieceTable` | Version vor der Transaktion |
| `after` | `PieceTable` | Version nach der Transaktion |
| `edits` | `int` | Anzahl enthaltener Einzeländerungen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Transaction(String label, PieceTable before, PieceTable after, int edits)` | – | `label`<br>`before`<br>`after`<br>`edits` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `PieceTable before()` | – | – | – | – |
| `PieceTable after()` | – | – | – | – |
| `int edits()` | – | – | – | – |

## `PipelineStateCache`

```text
final class PipelineStateCache
```

Persistenter Pipeline-Zustands-Cache je Gerät (`#5516`, API-neutraler Anteil): merkt sich die verwendeten Pipeline-Beschreibungen, damit ein späterer Start sie beim Laden vorwärmt statt beim ersten Effektaufruf. Die Datei liegt je Geräteschlüssel (SHA-256 der Gerätekennung) im Cache-Verzeichnis; beschädigte oder fremde Dateien werden verworfen. Den binären `VkPipelineCache` speichert `de.swfdtf.graphics.PipelineCacheStore`. Nicht thread-sicher.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PipelineStateCache open(Path directory, String deviceId)` | Öffnet den Cache eines Geräts. | `directory`: Cache-Verzeichnis<br>`deviceId`: Gerätekennung samt Treiberversion | Cache, leer bei fehlender oder beschädigter Datei | – |
| `void record(PipelineStateCache.Description description)` | Merkt eine Beschreibung (gleiche ID ersetzt). | `description`: Beschreibung | – | – |
| `List<PipelineStateCache.Description> descriptions()` | Alle Beschreibungen in Aufzeichnungsreihenfolge. | – | unveränderliche Liste | – |
| `int prewarm(Consumer<PipelineStateCache.Description> factory)` | Übergibt jede Beschreibung dem Erzeuger; aufzurufen während des Ladens. | `factory`: erzeugt und wärmt die Pipeline; wirft er, wird der Eintrag verworfen | Anzahl erfolgreich vorgewärmter Pipelines | – |
| `void save()` | Schreibt den Cache atomar. | – | – | `UncheckedIOException`: bei Schreibfehlern |

## `PipelineStateCache.Description`

```text
static final record PipelineStateCache.Description
```

Beschreibung einer Pipeline.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutiger Name |
| `stages` | `Map<String, String>` | Shader-Quellen oder Zustände je Stufen-Name (z. B. `vertex`, `fragment`, `blend`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Description(String id, Map<String, String> stages)` | Kopiert die Stufen unveränderlich. | `id`: Name<br>`stages`: Stufen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `Map<String, String> stages()` | – | – | – | – |

## `PlatformBlockFilter`

```text
final class PlatformBlockFilter
```

Plattformbedingte vJava-Blöcke `@platform(web, mobile) { … }` (`#5461`). Der Filter läuft als Quelltext-Vorverarbeitung vor Lexer und Java-Block-Compiler: Passt das Ziel zu einem der genannten Tags, wird der Block durch seinen Inhalt ersetzt (Klammern entfallen); sonst wird der gesamte Block entfernt. Entfernte Zeilen werden als Leerzeilen erhalten, damit Zeilennummern in Diagnosen stabil bleiben. Zeichenketten, Textblöcke und Kommentare werden beim Klammerabgleich übersprungen; verschachtelte `@platform`-Blöcke werden rekursiv aufgelöst. Tags je Ziel-ID (`<os>-<arch>`): `macos`/`linux`/`windows` → `desktop` plus das Betriebssystem; `web` → `web`; `android` → `mobile`, `android`; `ios` → `mobile`, `ios`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Set<String> tagsFor(String targetId)` | Ermittelt die Plattform-Tags einer Ziel-ID. | `targetId`: Ziel-ID, z. B. `web-wasm32` oder `android-arm64` | unveränderliche Menge kleingeschriebener Tags | `IllegalArgumentException`: bei leerer Ziel-ID |
| `static String filter(String source, String targetId)` | Wertet alle `@platform`-Blöcke für ein Ziel aus. | `source`: vJava-Quelltext (auch Java-Blockinhalt)<br>`targetId`: Ziel-ID, z. B. `web-wasm32` | Quelltext ohne `@platform`-Blöcke fremder Ziele | `IllegalArgumentException`: bei fehlender Tag-Liste, fehlendem Block oder unausgeglichenen Klammern |
| `static String filter(String source, Set<String> tags)` | Wertet alle `@platform`-Blöcke für eine Tag-Menge aus. | `source`: vJava-Quelltext<br>`tags`: aktive Tags (kleingeschrieben) | Quelltext ohne `@platform`-Blöcke fremder Ziele | `IllegalArgumentException`: bei fehlender Tag-Liste, fehlendem Block oder unausgeglichenen Klammern |

## `PlatformConfigMerger`

```text
final class PlatformConfigMerger
```

Berechnet die wirksamen Konfigurationswerte für ein Ziel (`#5484`). Plattformabschnitte wie `[platform.web]` überschreiben die Basiswerte; Schlüssel ohne Überschreibung bleiben unverändert. Die Klasse arbeitet auf bereits geparsten Abschnitten. Das Einlesen aus `kagayaki.toml` ist nicht Teil dieser Klasse.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, String> effective(Map<String, String> base, Map<String, Map<String, String>> sections, String platform)` | Liefert die Effektivwerte für eine Plattform. | `base`: Basiswerte aus dem Hauptabschnitt<br>`sections`: Plattformabschnitte, Schlüssel ist der Plattformname (z. B. `web`); darf leer sein<br>`platform`: Zielplattform, z. B. `desktop` oder `web` | neue, unveränderliche Sicht mit den Effektivwerten in Schlüsselreihenfolge der Basis | – |

## `PlatformDefaults`

```text
final record PlatformDefaults
```

Plattformabhängige Startwerte für Textgeschwindigkeit, Schriftgröße und Lautstärke (`#5593`). Sie gelten nur beim Erststart, also solange keine Einstellungsdatei existiert. Maßgeblich ist ein registrierter Dienst dieses Typs, sonst die Plattform eines registrierten `SafeAreaProvider`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `textSpeedCps` | `float` | Zeichen pro Sekunde |
| `uiTextScale` | `float` | globaler Schriftfaktor |
| `masterVolume` | `float` | Gesamtlautstärke in `[0, 1]` |
| `musicVolume` | `float` | Musiklautstärke in `[0, 1]` |
| `soundVolume` | `float` | Effektlautstärke in `[0, 1]` |
| `voiceVolume` | `float` | Sprachlautstärke in `[0, 1]` |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DESKTOP` | `PlatformDefaults` | – | Desktop: entspricht den bisherigen Engine-Standardwerten. |
| `MOBILE` | `PlatformDefaults` | – | Mobilgeräte: größere Schrift, ruhigeres Tempo, leisere Musik für kleine Lautsprecher. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlatformDefaults(float textSpeedCps, float uiTextScale, float masterVolume, float musicVolume, float soundVolume, float voiceVolume)` | – | `textSpeedCps`<br>`uiTextScale`<br>`masterVolume`<br>`musicVolume`<br>`soundVolume`<br>`voiceVolume` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlatformDefaults forPlatform(SafeAreaProvider.Platform platform)` | Wählt die Startwerte zur Plattform. | `platform`: Plattformfamilie | `MOBILE` für iOS und Android, sonst `DESKTOP` | – |
| `static Optional<PlatformDefaults> resolve(EngineAPI api)` | Ermittelt die Startwerte der laufenden Engine. | `api`: Engine-API | Startwerte oder leer, wenn weder Dienst noch Geräteprofil registriert ist | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `float textSpeedCps()` | – | – | – | – |
| `float uiTextScale()` | – | – | – | – |
| `float masterVolume()` | – | – | – | – |
| `float musicVolume()` | – | – | – | – |
| `float soundVolume()` | – | – | – | – |
| `float voiceVolume()` | – | – | – | – |

## `PlayerSlotInputRouter`

```text
final class PlayerSlotInputRouter
```

Lokaler Mehrspieler-Slot-Router für bis zu vier Spieler (`P1..P4`) (`#2441`). Ordnet physische Gamepads, geteilte Tastaturzonen und Touch-Profile dynamisch getrennten `InputContext`-Instanzen mit eigenem `InputActionStack` zu, unterstützt Hot-Swap-Lobbys und verhindert jegliches Cross-Talk zwischen Spielern.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_PLAYERS` | `int` | `4` | Maximal unterstützte Spieleranzahl. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlayerSlotInputRouter()` | Erzeugt einen neuen Router für bis zu vier lokale Spieler. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setJoinGamepadButton(int glfwGamepadButton)` | Legt die Gamepad-Join-Taste fest (Standard `GLFW#GLFW_GAMEPAD_BUTTON_START`). | `glfwGamepadButton`: GLFW-Gamepad-Tastencode | – | – |
| `void setHotSwapReclaimEnabled(boolean enabled)` | Aktiviert oder deaktiviert die Hot-Swap-Übernahme getrennter Slots durch neu beitretende Geräte. | `enabled`: `true` für Hot-Swap-Übernahme (Standard) | – | – |
| `void setDefaultActionSetSupplier(Supplier<InputActionSet> supplier)` | Setzt eine optionale Fabrik für das initiale `InputActionSet` neu beitretender Spieler. | `supplier`: Lieferant oder `null` | – | – |
| `PlayerSlotInputRouter registerKeyboardZone(PlayerSlotInputRouter.KeyboardZoneDevice zone)` | Registriert eine geteilte Tastaturzone für Lobby-Beitritte und Eingabe-Routing. | `zone`: Tastaturzone | dieser Router | – |
| `PlayerSlotInputRouter registerTouchProfile(PlayerSlotInputRouter.TouchProfileDevice profile)` | Registriert ein Touch-Profil für Lobby-Beitritte und Eingabe-Routing. | `profile`: Touch-Profil | dieser Router | – |
| `void setTouchControl(String profileId, String controlId, float value)` | Setzt einen virtuellen Touch-Steuerwert innerhalb eines isolierten Touch-Profils. | `profileId`: Profil-ID<br>`controlId`: Steuer-ID<br>`value`: Wert (`0..1` bzw. `-1..1`) | – | – |
| `void clearTouchControls(String profileId)` | Setzt alle Touch-Steuerwerte eines Profils auf Neutral zurück. | `profileId`: Profil-ID | – | – |
| `void addSlotChangeListener(PlayerSlotInputRouter.SlotChangeListener listener)` | Registriert einen Listener für Slot-Ereignisse. | `listener`: Listener | – | – |
| `List<PlayerSlotInputRouter.PlayerId> pollLobbyJoin(InputManager input)` | Prüft alle verbundenen Gamepads, registrierten Tastaturzonen und Touch-Profile auf frische Join-Signale und weist beitretenden Geräten freie (bzw. per Hot-Swap getrennte) Slots `P1..P4` zu. | `input`: aktueller `InputManager` | Liste neu zugewiesener oder übernommener `PlayerId`s in Beitrittsreihenfolge | – |
| `PlayerSlotInputRouter.InputContext assign(PlayerSlotInputRouter.PlayerId playerId, PlayerSlotInputRouter.DeviceSource device)` | Ordnet ein Gerät explizit einem Spieler-Slot zu und legt eine neue `InputContext`-Instanz an. | `playerId`: Ziel-Slot<br>`device`: Eingabequelle | angelegter oder aktualisierter `InputContext` | – |
| `boolean unassign(PlayerSlotInputRouter.PlayerId playerId)` | Gibt einen belegten Spieler-Slot frei. | `playerId`: Spieler-Slot | `true`, wenn der Slot belegt war | – |
| `boolean swapPlayers(PlayerSlotInputRouter.PlayerId a, PlayerSlotInputRouter.PlayerId b)` | Tauscht die gebundenen Eingabegeräte zweier Spieler-Slots. | `a`: erster Slot<br>`b`: zweiter Slot | `true`, wenn mindestens ein Slot belegt war und getauscht wurde | – |
| `void update(InputManager input)` | Aktualisiert Verbindungszustände und löst den `InputActionStack` jedes Spielers strikt isoliert auf. | `input`: aktueller `InputManager` | – | – |
| `Optional<PlayerSlotInputRouter.InputContext> context(PlayerSlotInputRouter.PlayerId playerId)` | Liefert den `InputContext` eines Spielers. | `playerId`: Spieler-Slot | Kontext oder leer | – |
| `Optional<PlayerSlotInputRouter.PlayerId> playerForDevice(PlayerSlotInputRouter.DeviceSource device)` | Sucht den Spieler-Slot eines bestimmten Geräts. | `device`: Eingabequelle | zugewiesener Spieler-Slot oder leer | – |
| `Map<PlayerSlotInputRouter.PlayerId, PlayerSlotInputRouter.InputContext> assignedContexts()` | Unveränderliche Sicht auf alle belegten Spieler-Slots. | – | Zuordnung `PlayerId` → `InputContext` | – |
| `int assignedCount()` | Anzahl aktuell belegter Spieler-Slots. | – | Anzahl `0..4` | – |

## `PlayerSlotInputRouter.DeviceSource`

```text
static sealed interface PlayerSlotInputRouter.DeviceSource
```

Physische oder logische Eingabequelle eines Spielers.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String deviceId()` | Eindeutige Geräte-Kennung. | – | Geräte-ID | – |

## `PlayerSlotInputRouter.GamepadDevice`

```text
static final record PlayerSlotInputRouter.GamepadDevice implements PlayerSlotInputRouter.DeviceSource
```

Physisches Gamepad auf einem GLFW-Joystick-Slot.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `joystickId` | `int` | Joystick-Slot (`0..``InputManager#MAX_JOYSTICKS``- 1`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GamepadDevice(int joystickId)` | Validiert den Joystick-Slot. | `joystickId`: Slot-Index | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String deviceId()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int joystickId()` | – | – | – | – |

## `PlayerSlotInputRouter.InputContext`

```text
static final class PlayerSlotInputRouter.InputContext
```

Isolierter Eingabekontext genau eines zugewiesenen Spielers (`P1..P4`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PlayerSlotInputRouter.PlayerId playerId()` | Zugehöriger Spieler-Slot. | – | Spieler-ID | – |
| `PlayerSlotInputRouter.DeviceSource device()` | Aktuell gebundene Eingabequelle. | – | Gerät | – |
| `boolean isConnected()` | Ob das gebundene Gerät derzeit aktiv verbunden ist. | – | `true`, wenn verbunden | – |
| `InputActionStack actionStack()` | Isolierter `InputActionStack` dieses Spielers. | – | Action-Stack | – |
| `void pushActionSet(InputActionSet set)` | Fügt diesem Spieler ein `InputActionSet` hinzu. | `set`: Action-Set | – | – |
| `InputActionSet popActionSet()` | Entfernt das oberste `InputActionSet` dieses Spielers. | – | entferntes Set | – |
| `void enableActionLayer(InputActionLayer layer)` | Aktiviert einen `InputActionLayer` ausschließlich für diesen Spieler. | `layer`: Action-Layer | – | – |
| `boolean disableActionLayer(String name)` | Deaktiviert einen `InputActionLayer` dieses Spielers. | `name`: Layer-Name | `true`, wenn aktiv war | – |
| `InputActionStack.Resolution lastResolution()` | Letztes Auflösungsergebnis dieses Spielers. | – | letzte `InputActionStack.Resolution` | – |
| `boolean isActionActive(String action)` | Ob eine Aktion dieses Spielers im letzten Update aktiv war. | `action`: Aktionsname | `true`, wenn aktiv | – |
| `boolean wasActionJustPressed(String action)` | Ob eine Aktion dieses Spielers im letzten Update frisch ausgelöst wurde. | `action`: Aktionsname | `true`, wenn gerade gedrückt | – |
| `float actionValue(String action)` | Aufgelöster Steuerwert einer Aktion dieses Spielers. | `action`: Aktionsname | Wert (0, wenn inaktiv/nicht definiert) | – |

## `PlayerSlotInputRouter.KeyboardZoneDevice`

```text
static final record PlayerSlotInputRouter.KeyboardZoneDevice implements PlayerSlotInputRouter.DeviceSource
```

Geteilte Tastaturzone mit eigener Join-Taste und isolierten Steuer-ID-Zuordnungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `zoneId` | `String` | eindeutige Zonen-ID (z. B. `"wasd"` oder `"arrows"`) |
| `joinKey` | `int` | GLFW-Tastencode zum Beitreten in der Lobby |
| `controlToGlfwKey` | `Map<String, Integer>` | Zuordnung Steuer-ID → GLFW-Tastencode |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KeyboardZoneDevice(String zoneId, int joinKey, Map<String, Integer> controlToGlfwKey)` | Validiert und kopiert die Tastenbelegung unveränderlich. | `zoneId`: Zonen-ID<br>`joinKey`: Join-Taste<br>`controlToGlfwKey`: Steuer-Zuordnung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String deviceId()` | – | – | – | – |
| `static PlayerSlotInputRouter.KeyboardZoneDevice wasdZone()` | Standard-WASD-Zone (Join per `Space`, Richtungen `W/A/S/D`, Bestätigen `F`). | – | WASD-Tastaturzone | – |
| `static PlayerSlotInputRouter.KeyboardZoneDevice arrowZone()` | Standard-Pfeiltasten-Zone (Join per `Enter`, Richtungen Pfeiltasten, Bestätigen `Right Shift`). | – | Pfeiltasten-Zone | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String zoneId()` | – | – | – | – |
| `int joinKey()` | – | – | – | – |
| `Map<String, Integer> controlToGlfwKey()` | – | – | – | – |

## `PlayerSlotInputRouter.PlayerId`

```text
static final enum PlayerSlotInputRouter.PlayerId
```

Spieler-Slot-Bezeichner (`P1..P4`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `P1` | Spieler 1 (`"Player1"`). |
| `P2` | Spieler 2 (`"Player2"`). |
| `P3` | Spieler 3 (`"Player3"`). |
| `P4` | Spieler 4 (`"Player4"`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlayerSlotInputRouter.PlayerId[] values()` | – | – | – | – |
| `static PlayerSlotInputRouter.PlayerId valueOf(String name)` | – | `name` | – | – |
| `int slotIndex()` | Nullbasierter Slot-Index `0..3`. | – | Slot-Index | – |
| `String displayName()` | Anzeigename (`"Player1"`..`"Player4"`). | – | Anzeigename | – |

## `PlayerSlotInputRouter.SlotChangeListener`

```text
static interface PlayerSlotInputRouter.SlotChangeListener
```

Listener für Slot-Zuweisungen, Trennungen und Hot-Swap-Ereignisse.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onSlotChanged(PlayerSlotInputRouter.SlotEvent event)` | Wird bei jeder Änderung einer Spieler-Zuordnung aufgerufen. | `event`: Ereignisdetails | – | – |

## `PlayerSlotInputRouter.SlotEvent`

```text
static final record PlayerSlotInputRouter.SlotEvent
```

Benachrichtigungsereignis bei Slot-Änderungen.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `PlayerSlotInputRouter.SlotEventKind` | Ereignisart |
| `playerId` | `PlayerSlotInputRouter.PlayerId` | betroffener Spieler-Slot |
| `device` | `PlayerSlotInputRouter.DeviceSource` | beteiligte Eingabequelle |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SlotEvent(PlayerSlotInputRouter.SlotEventKind kind, PlayerSlotInputRouter.PlayerId playerId, PlayerSlotInputRouter.DeviceSource device)` | – | `kind`<br>`playerId`<br>`device` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PlayerSlotInputRouter.SlotEventKind kind()` | – | – | – | – |
| `PlayerSlotInputRouter.PlayerId playerId()` | – | – | – | – |
| `PlayerSlotInputRouter.DeviceSource device()` | – | – | – | – |

## `PlayerSlotInputRouter.SlotEventKind`

```text
static final enum PlayerSlotInputRouter.SlotEventKind
```

Art eines Slot-Lebenszyklusereignisses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `JOINED` | Gerät ist einem freien Slot beigetreten. |
| `LEFT` | Slot wurde explizit freigegeben. |
| `DISCONNECTED` | Verbundenes Gerät wurde getrennt (Slot bleibt für Hot-Swap reserviert). |
| `RECONNECTED` | Getrenntes Gerät hat sich erneut verbunden. |
| `REASSIGNED` | Neues Gerät hat per Hot-Swap einen getrennten Slot übernommen. |
| `SWAPPED` | Zwei Spieler-Slots wurden getauscht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlayerSlotInputRouter.SlotEventKind[] values()` | – | – | – | – |
| `static PlayerSlotInputRouter.SlotEventKind valueOf(String name)` | – | `name` | – | – |

## `PlayerSlotInputRouter.TouchProfileDevice`

```text
static final record PlayerSlotInputRouter.TouchProfileDevice implements PlayerSlotInputRouter.DeviceSource
```

Virtuelles Touch-Profil (z. B. Splitscreen-Touch-Bereich auf Tablets).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `profileId` | `String` | eindeutige Profil-ID |
| `joinControl` | `String` | Steuer-ID, die in diesem Touch-Profil den Lobby-Beitritt auslöst |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TouchProfileDevice(String profileId, String joinControl)` | Validiert die Profil-Parameter. | `profileId`: Profil-ID<br>`joinControl`: Join-Steuer-ID | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String deviceId()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String profileId()` | – | – | – | – |
| `String joinControl()` | – | – | – | – |

## `PluginAndRuntimeLifecycleServices`

```text
final class PluginAndRuntimeLifecycleServices
```

Chapter 10 plugin sandboxing/manifest validation, fault-isolated plugin lifecycle events, custom DSL command delegation, forward-compatible plugin serializers, UI menu extension slots, rotating log persistence, clean background-thread/child-process shutdown coordination, and forward-compatible descriptor extension preservation (`#0785`, `#0796`, `#0797`, `#0806`, `#0814`, `#0822`, `#0824`, `#0831`, `#0833`, `#0839`).

## `PluginAndRuntimeLifecycleServices.PluginCommandHandler`

```text
static interface PluginAndRuntimeLifecycleServices.PluginCommandHandler
```

Extensible `.vjava` DSL command handler interface (no `I`-prefix) (`#0797`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String prefix()` | Returns registered lowercase command keyword/prefix. | – | command prefix (e.g. `"weather_fx"`) | – |
| `Optional<String> execute(String rawArgs)` | Executes plugin command with raw argument tail. | `rawArgs`: argument tail following command prefix | optional string outcome or feedback | – |

## `PluginAndRuntimeLifecycleServices.PluginCommandRouter`

```text
static final class PluginAndRuntimeLifecycleServices.PluginCommandRouter
```

Routes unknown plugin-prefixed DSL statements cleanly without modifying core parser (`#0797`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginCommandRouter()` | Creates an empty `PluginCommandRouter`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(PluginAndRuntimeLifecycleServices.PluginCommandHandler handler)` | Registers a plugin command handler by its prefix. | `handler`: command handler | – | – |
| `Optional<String> tryDispatch(String statementLine)` | Attempts to route a full command statement `"<prefix> <args>"` to a registered handler. | `statementLine`: raw command statement | result if a plugin handled the statement, empty if prefix unrecognized | – |

## `PluginAndRuntimeLifecycleServices.PluginLifecycleDispatcher`

```text
static final class PluginAndRuntimeLifecycleServices.PluginLifecycleDispatcher
```

Fault-isolated dispatcher invoking registered `PluginLifecycleListener`s safely (`#0796`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginLifecycleDispatcher(Consumer<String> faultReporter)` | Creates a `PluginLifecycleDispatcher` logging faults to `faultReporter`. | `faultReporter`: optional consumer receiving fault messages | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(PluginAndRuntimeLifecycleServices.PluginLifecycleListener listener)` | Registers a lifecycle listener. | `listener`: plugin listener | – | – |
| `void fireLoad(EngineAPI api)` | Dispatches `onLoad` safely across all registered listeners isolating exceptions. | `api`: engine API | – | – |
| `void fireSessionStart(EngineAPI api)` | Dispatches `onSessionStart` safely isolating plugin faults. | `api`: engine API | – | – |
| `void fireSceneChange(EngineAPI api, String sceneName)` | Dispatches `onSceneChange` safely isolating plugin faults. | `api`: engine API<br>`sceneName`: active label/scene name | – | – |
| `void fireDispose(EngineAPI api)` | Dispatches `onDispose` safely isolating plugin faults. | `api`: engine API | – | – |

## `PluginAndRuntimeLifecycleServices.PluginLifecycleListener`

```text
static interface PluginAndRuntimeLifecycleServices.PluginLifecycleListener
```

Structured plugin lifecycle listener interface (no `I`-prefix) (`#0796`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String pluginId()` | Returns owning plugin ID. | – | plugin identifier | – |
| `void onLoad(EngineAPI api)` | Invoked when plugin finishes loading. | `api`: engine API facade | – | – |
| `void onSessionStart(EngineAPI api)` | Invoked when a new play session starts. | `api`: engine API facade | – | – |
| `void onSceneChange(EngineAPI api, String sceneName)` | Invoked when active script label/scene changes. | `api`: engine API facade<br>`sceneName`: target scene or label name | – | – |
| `void onDispose(EngineAPI api)` | Invoked when engine shuts down or plugin is unloaded. | `api`: engine API facade | – | – |

## `PluginAndRuntimeLifecycleServices.PluginManifest`

```text
static final record PluginAndRuntimeLifecycleServices.PluginManifest
```

Parsed `plugin.json` capability and compatibility manifest (`#0785`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | unique plugin identifier |
| `displayName` | `String` | human-readable display title |
| `version` | `String` | plugin semantic version |
| `minEngineApiVersion` | `String` | minimum required engine API version (e.g. `"1.0.0"`) |
| `permissions` | `Set<PluginAndRuntimeLifecycleServices.PluginPermission>` | declared `PluginPermission`s |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginManifest(String id, String displayName, String version, String minEngineApiVersion, Set<PluginAndRuntimeLifecycleServices.PluginPermission> permissions)` | Defensively copies permissions set. | `id`<br>`displayName`<br>`version`<br>`minEngineApiVersion`<br>`permissions` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String displayName()` | – | – | – | – |
| `String version()` | – | – | – | – |
| `String minEngineApiVersion()` | – | – | – | – |
| `Set<PluginAndRuntimeLifecycleServices.PluginPermission> permissions()` | – | – | – | – |

## `PluginAndRuntimeLifecycleServices.PluginManifestValidator`

```text
static final class PluginAndRuntimeLifecycleServices.PluginManifestValidator
```

Parses and validates `plugin.json` compatibility against running engine API version (`#0785`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginManifestValidator()` | Creates a `PluginManifestValidator`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PluginAndRuntimeLifecycleServices.PluginManifest parseManifestJson(String jsonText)` | Parses JSON string into immutable `PluginManifest`. | `jsonText`: raw `plugin.json` UTF-8 content | validated `PluginManifest` | – |
| `static void assertCompatible(PluginAndRuntimeLifecycleServices.PluginManifest manifest, String currentEngineVersion)` | Validates that `currentEngineVersion` meets `manifest.minEngineApiVersion()` (`#0785`). | `manifest`: parsed plugin manifest<br>`currentEngineVersion`: active engine version string | – | `IllegalStateException`: if plugin requires a newer engine API version |

## `PluginAndRuntimeLifecycleServices.PluginPermission`

```text
static final enum PluginAndRuntimeLifecycleServices.PluginPermission
```

Declared capability permissions checked against `plugin.json` before loading (`#0785`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UI` | Allows contributing custom UI buttons/screens. |
| `AUDIO` | Allows registering or modifying audio cues/filters. |
| `STATE` | Allows registering state serializers or store hooks. |
| `FILESYSTEM` | Allows sandboxed reads from mod/plugin bundle files. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PluginAndRuntimeLifecycleServices.PluginPermission[] values()` | – | – | – | – |
| `static PluginAndRuntimeLifecycleServices.PluginPermission valueOf(String name)` | – | `name` | – | – |

## `PluginAndRuntimeLifecycleServices.PluginSerializerRegistry`

```text
static final class PluginAndRuntimeLifecycleServices.PluginSerializerRegistry
```

Registry preserving raw fallback maps cleanly if the owning plugin serializer is unloaded (`#0814`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginSerializerRegistry()` | Creates an empty `PluginSerializerRegistry`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(PluginAndRuntimeLifecycleServices.PluginTypeSerializer serializer)` | Registers a `PluginTypeSerializer`. | `serializer`: serializer instance | – | – |
| `void unregister(String typeTag)` | Unregisters a serializer by type tag (simulating plugin unload). | `typeTag`: type tag to remove | – | – |
| `Object deserializeOrFallback(String typeTag, Map<String, Object> payload)` | Deserializes tagged payload or falls back cleanly to immutable map copy if unloaded (`#0814`). | `typeTag`: registered type discriminator<br>`payload`: serialized fields map | deserialized domain object or defensive fallback map | – |

## `PluginAndRuntimeLifecycleServices.PluginTypeSerializer`

```text
static interface PluginAndRuntimeLifecycleServices.PluginTypeSerializer
```

Custom plugin type serializer interface (no `I`-prefix) (`#0814`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String typeTag()` | Returns unique type discriminator tag written inside saved payloads. | – | discriminator type tag | – |
| `Map<String, Object> serialize(Object instance)` | Serializes a custom plugin object into a plain JSON-safe map. | `instance`: custom object instance | string-keyed serialized property map | – |
| `Object deserialize(Map<String, Object> payload)` | Reconstructs object from serialized map. | `payload`: serialized property map | reconstructed instance | – |

## `PluginAndRuntimeLifecycleServices.PluginUiSlotRegistry`

```text
static final class PluginAndRuntimeLifecycleServices.PluginUiSlotRegistry
```

Priority-sorted menu button extension slot for plugins (`#0806`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginUiSlotRegistry()` | Creates an empty `PluginUiSlotRegistry`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerButton(PluginAndRuntimeLifecycleServices.PluginUiSlotRegistry.MenuButtonContribution contribution)` | Registers a custom button extension safely. | `contribution`: button contribution descriptor | – | – |
| `List<PluginAndRuntimeLifecycleServices.PluginUiSlotRegistry.MenuButtonContribution> getButtonsForSlot(String menuSlot)` | Returns priority-ordered button contributions matching `menuSlot`. | `menuSlot`: menu slot filter | sorted immutable list of `MenuButtonContribution`s | – |

## `PluginAndRuntimeLifecycleServices.PluginUiSlotRegistry.MenuButtonContribution`

```text
static final record PluginAndRuntimeLifecycleServices.PluginUiSlotRegistry.MenuButtonContribution
```

Menu slot contribution descriptor (`#0806`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pluginId` | `String` | originating plugin ID |
| `menuSlot` | `String` | target UI menu slot (e.g. `"MAIN_MENU"`, `"PAUSE_MENU"`) |
| `label` | `String` | button label text |
| `priority` | `int` | ascending display priority index |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MenuButtonContribution(String pluginId, String menuSlot, String label, int priority)` | – | `pluginId`<br>`menuSlot`<br>`label`<br>`priority` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String pluginId()` | – | – | – | – |
| `String menuSlot()` | – | – | – | – |
| `String label()` | – | – | – | – |
| `int priority()` | – | – | – | – |

## `PluginAndRuntimeLifecycleServices.ProjectExtensionsPreserver`

```text
static final class PluginAndRuntimeLifecycleServices.ProjectExtensionsPreserver
```

Preserves unknown forward-compatible extension fields in `project.vjava.json` across Studio saves (`#0831`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProjectExtensionsPreserver()` | Creates a `ProjectExtensionsPreserver`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String mergePreservingUnknownFields(String originalJson, Map<String, Object> updates)` | Saves updated descriptor fields on top of `originalJson`, keeping any unrecognized extension properties intact (`#0831`). | `originalJson`: existing `project.vjava.json` string<br>`updates`: map of updated standard properties | merged formatted JSON preserving unknown properties | – |

## `PluginAndRuntimeLifecycleServices.RotatingLogWriter`

```text
static final class PluginAndRuntimeLifecycleServices.RotatingLogWriter
```

Rolling log file writer capping size and file count (default 5 files x 5 MiB) (`#0833`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RotatingLogWriter(Path logsDir)` | Creates a `RotatingLogWriter` with 5 MiB cap and 5 files retention (`#0833`). | `logsDir`: directory containing `kagayaki.log` | – |
| `RotatingLogWriter(Path baseLogFile, long maxBytesPerFile, int maxRotatedFiles)` | Creates a `RotatingLogWriter` with configurable byte limit and retention count. | `baseLogFile`: primary log path<br>`maxBytesPerFile`: byte threshold before rotating<br>`maxRotatedFiles`: max archive count (`>= 1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void appendLine(String line)` | Appends `line` to the primary log, rotating `.1 .. .N` beforehand if needed. | `line`: log entry line | – | `IOException`: if file write or rotation fails |

## `PluginAndRuntimeLifecycleServices.ShutdownResourceCoordinator`

```text
static final class PluginAndRuntimeLifecycleServices.ShutdownResourceCoordinator
```

Tracks background executors and spawned OS child processes for guaranteed sub-second teardown on shutdown / `SIGTERM` (`#0824`, `#0839`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShutdownResourceCoordinator()` | Creates a `ShutdownResourceCoordinator`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerExecutor(ExecutorService executor)` | Registers a background `ExecutorService` for managed shutdown. | `executor`: executor to manage | – | – |
| `void registerChildProcess(Process process)` | Registers a spawned OS child `Process` (e.g. TTS subprocess) for cleanup (`#0839`). | `process`: subprocess handle | – | – |
| `boolean shutdownAll(long timeoutMillis)` | Terminates all registered child processes and stops background executors cleanly (`#0824`). | `timeoutMillis`: max grace time per executor | `true` if all executors terminated cleanly within budget | – |

## `PluginBytecodeVerifier`

```text
final class PluginBytecodeVerifier
```

Statischer Bytecode-Verifier für isolierte Plugins (`#2823`). Liest den Konstantenpool jeder `.class`-Datei eines Plugin-Moduls (eigener Parser nach JVMS §4.4, ohne ASM) und gleicht alle Klassen-, Methoden-, Feld- und Methoden-Handle-Referenzen mit einer Regeltabelle ab (z. B. `java/nio/file/Files` → `fs.read`, `java/net/Socket` → `net.http`). Jede Referenz, deren Capability das Manifest nicht gewährt, führt beim Laden zu einer `PluginSecurityException` — bevor eine einzige Plugin-Klasse definiert wird. Reflexive Zugriffe über Zeichenketten (z. B. `Class.forName("java.net.Socket")`) erkennt eine reine Konstantenpool-Analyse nicht; sie werden über die Klassenlader-Isolation und die Capability-Proxys der Host-Dienste begrenzt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<PluginBytecodeVerifier.Violation> scan(byte[] classBytes, Set<PluginCapability> granted)` | Analysiert eine Klassendatei und liefert alle Referenzen, die eine nicht gewährte Capability erfordern. | `classBytes`: Inhalt der `.class`-Datei<br>`granted`: gewährte Capabilities | Verstöße in Konstantenpool-Reihenfolge (leer, wenn zulässig) | `IOException`: wenn die Klassendatei beschädigt ist |
| `static void verifyClass(String pluginId, byte[] classBytes, Set<PluginCapability> granted)` | Prüft eine Klassendatei und wirft beim ersten Verstoß. | `pluginId`: Kennung des Plugins (für die Fehlermeldung)<br>`classBytes`: Inhalt der `.class`-Datei<br>`granted`: gewährte Capabilities | – | `IOException`: wenn die Klassendatei beschädigt ist<br>`PluginSecurityException`: wenn eine nicht gewährte Capability referenziert wird |
| `static int verifyModule(String pluginId, ModuleReference module, Set<PluginCapability> granted)` | Prüft alle Klassendateien eines Moduls (inklusive versionierter Einträge von Multi-Release-JARs). | `pluginId`: Kennung des Plugins<br>`module`: aufgelöste Modulreferenz<br>`granted`: gewährte Capabilities | Anzahl geprüfter Klassendateien | `IOException`: wenn das Modul nicht gelesen werden kann<br>`PluginSecurityException`: beim ersten Verstoß |

## `PluginBytecodeVerifier.Violation`

```text
static final record PluginBytecodeVerifier.Violation
```

Eine gefundene, nicht gewährte Referenz.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `className` | `String` | interne Name der verweisenden Klasse (z. B. `plugin/a/Main`) |
| `owner` | `String` | interner Name der referenzierten Klasse |
| `member` | `String` | Name des referenzierten Members oder `null` bei reiner Klassenreferenz |
| `capability` | `PluginCapability` | benötigte Capability |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Violation(String className, String owner, String member, PluginCapability capability)` | – | `className`<br>`owner`<br>`member`<br>`capability` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String describe()` | Liefert eine lesbare Beschreibung. | – | Beschreibung, z. B. `plugin/a/Main -> java/net/Socket.<init> erfordert net.http` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String className()` | – | – | – | – |
| `String owner()` | – | – | – | – |
| `String member()` | – | – | – | – |
| `PluginCapability capability()` | – | – | – | – |

## `PluginIpcEventBus`

```text
final class PluginIpcEventBus implements PluginEventBus
```

Core-vermittelter IPC-Ereignisbus zwischen Plugins in getrennten `ModuleLayer`s (`#2848`). Ablauf: `publish(Record)` kodiert das Ereignis in einen neutralen Wertbaum (`encode(Object)`: `Map`/`List`/`String`/Wrapper, keine Plugin-Klassen) und rekonstruiert es für jeden registrierten Empfänger mit dessen eigener Record-Klasse (`decode(Object, Class, Type)`). Thema ist der einfache Record-Name. Fehler einzelner Empfänger werden protokolliert und unterbrechen die Zustellung an die übrigen nicht. Die Zustellung erfolgt synchron im Thread des Senders. Voraussetzung für Plugins: Listener-Klasse und Ereignis-Record sind öffentlich und liegen in einem dem Host exportierten Paket (der `PluginModuleLayerLoader` exportiert das Einstiegspaket).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginIpcEventBus(EngineLogger logger)` | Erzeugt einen Bus. | `logger`: Log für Zustellfehler | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int subscribe(Object listener)` | – | `listener` | – | – |
| `int unsubscribe(Object listener)` | – | `listener` | – | – |
| `int publish(Record event)` | – | `event` | – | – |
| `int listenerCount()` | Anzahl registrierter Listener-Methoden. | – | Anzahl | – |
| `static Object encode(Object value)` | Kodiert einen Wert in den neutralen Wertbaum: Records → `Map` (Komponentenname → Wert, plus `@type` = einfacher Name), Enums → Name, Listen → `List`, Wrapper und `String` unverändert. | `value`: zu kodierender Wert | Wertbaum aus ausschließlich `java.lang`/`java.util`-Typen | `IllegalArgumentException`: bei nicht serialisierbaren Typen |
| `static Object decode(Object wire, Class<?> target, Type genericType)` | Rekonstruiert einen Wert aus dem Wertbaum im Zieltyp des Empfängers. | `wire`: Wertbaum aus `encode(Object)`<br>`target`: Zielklasse<br>`genericType`: generischer Zieltyp (für Listen-Elemente) | rekonstruierter Wert | `IllegalArgumentException`: wenn Wertbaum und Zieltyp nicht zusammenpassen |

## `PluginLoader`

```text
final class PluginLoader
```

Discovers, loads, and enables runtime `EnginePlugin` implementations from `plugins/*.jar` via `ServiceLoader` without crashing engine startup when individual plugin archives are malformed or fail to initialize.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<URLClassLoader> loadFromDirectory(Path pluginsDir, PluginRegistry registry, EngineLogger logger)` | Scans `pluginsDir` for `*.jar` archives, loads `EnginePlugin` services via `ServiceLoader`, and registers/enables them in `registry`. Corrupt JARs, missing service classes, or failing plugin hooks are logged as warnings and skipped safely so the engine keeps booting cleanly. | `pluginsDir`: directory scanned for plugin JARs (may be `null` or absent)<br>`registry`: target `PluginRegistry` (must not be `null`)<br>`logger`: logger for diagnostics and isolation warnings (must not be `null`) | list of opened `URLClassLoader` handles that should be closed on shutdown | – |

## `PluginModuleLayerLoader`

```text
final class PluginModuleLayerLoader implements AutoCloseable
```

Lädt Plugins isoliert in je einen eigenen `ModuleLayer` (`#2822`) und prüft sie vorher mit dem `PluginBytecodeVerifier` gegen ihre Manifest-Capabilities (`#2823`). Aufbau eines Plugin-Verzeichnisses: &lt;plugin&gt;/kagayaki-plugin.properties id, version, module, entry, capabilities &lt;plugin&gt;/modules/\*.jar Plugin-Modul plus eigene Bibliotheksmodule (z. B. com.google.gson) Klassenlader-Graph: Jede Schicht erhält einen eigenen Lader, dessen Eltern-Lader ausschließlich das Paket `{@value #API_PACKAGE}` des Hosts sichtbar macht; alles andere (`de.swfdtf.*`-Interna, die Gson-Version des Hosts) bleibt unsichtbar. Die Schicht hat nur die Boot-Schicht als Elternteil, sodass zwei Plugins gleichnamige Module in verschiedenen Versionen mitbringen können. Kanten: Das Plugin-Modul liest das API-Modul des Hosts (`Controller.addReads`), und das Einstiegspaket wird genau dem Host exportiert (`Controller.addExports`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MANIFEST_FILE` | `String` | `"kagayaki-plugin.properties"` | Dateiname des Plugin-Manifests. |
| `MODULES_DIR` | `String` | `"modules"` | Unterverzeichnis mit den Modul-JARs eines Plugins. |
| `API_PACKAGE` | `String` | `"de.swfdtf.core.api"` | Einziges Host-Paket, das Plugins sehen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginModuleLayerLoader(EngineLogger logger)` | Erzeugt einen Loader. | `logger`: Host-Log für Diagnose und `PluginContext#log(String)` | – |
| `PluginModuleLayerLoader(EngineLogger logger, PackageSignatureVerifier signatureVerifier)` | Erzeugt einen Loader, der vor dem Auflösen jedes Modul-JAR gegen seine abgetrennte Ed25519-Signatur (`<jar>.sig`) prüft (`#3225`). | `logger`: Host-Log<br>`signatureVerifier`: Signaturprüfer oder `null` (keine Signaturpflicht) | – |
| `PluginModuleLayerLoader(EngineLogger logger, PackageSignatureVerifier signatureVerifier, PluginTrustPolicy trustPolicy)` | Erzeugt einen Loader, der zusätzlich die Vertrauensstufen-Policy (`#2850`) vor allem anderen durchsetzt: Fordert ein Plugin eine Capability oberhalb seiner Signatur-Stufe an, wird es abgewiesen. | `logger`: Host-Log<br>`signatureVerifier`: Signaturprüfer oder `null` (keine Signaturpflicht)<br>`trustPolicy`: Vertrauensstufen-Policy oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `<T> void registerService(Class<T> type, T implementation)` | Registriert einen Host-Dienst, den Plugins über `PluginContext#service(Class)` als Capability-Proxy erhalten. | `type`: Dienst-Interface (Methoden ggf. mit `RequiresCapability` annotiert)<br>`implementation`: Implementierung | – | – |
| `List<PluginModuleLayerLoader.LoadedPlugin> loadAll(Path pluginsRoot)` | Lädt alle Plugin-Verzeichnisse (mit Manifest) unterhalb von `pluginsRoot` in alphabetischer Reihenfolge. | `pluginsRoot`: Wurzelverzeichnis | geladene Plugins | `IOException`: wenn ein Verzeichnis nicht gelesen werden kann |
| `PluginModuleLayerLoader.LoadedPlugin load(Path pluginDir)` | Lädt, verifiziert und startet ein Plugin in einer eigenen Modulschicht. | `pluginDir`: Plugin-Verzeichnis mit Manifest und `modules/` | geladenes Plugin | `IOException`: wenn Manifest oder Module nicht lesbar sind<br>`PluginSecurityException`: wenn der Bytecode nicht gewährte Capabilities nutzt oder die Vertrauensstufen-Policy verletzt ist<br>`SecurityException`: wenn Signaturen gefordert sind und ein Modul-JAR unsigniert oder manipuliert ist<br>`IllegalStateException`: wenn die Kennung bereits geladen ist oder die Einstiegsklasse ungültig ist |
| `PluginModuleLayerLoader.LoadedPlugin get(String id)` | Liefert ein geladenes Plugin. | `id`: Plugin-Kennung | Plugin oder `null` | – |
| `List<PluginModuleLayerLoader.LoadedPlugin> plugins()` | Liefert alle geladenen Plugins in Ladereihenfolge. | – | unveränderliche Liste | – |
| `void close()` | Stoppt alle Plugins in umgekehrter Ladereihenfolge; Fehler einzelner Plugins werden protokolliert. | – | – | – |

## `PluginModuleLayerLoader.LoadedPlugin`

```text
static final record PluginModuleLayerLoader.LoadedPlugin
```

Ein geladenes, gestartetes Plugin samt seiner Schicht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `manifest` | `PluginModuleLayerLoader.Manifest` | Manifest |
| `layer` | `ModuleLayer` | eigene Modulschicht |
| `module` | `Module` | Wurzelmodul in der Schicht |
| `plugin` | `IsolatedPlugin` | gestartete Plugin-Instanz |
| `verifiedClasses` | `int` | Anzahl vom Verifier geprüfter Klassendateien |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LoadedPlugin(PluginModuleLayerLoader.Manifest manifest, ModuleLayer layer, Module module, IsolatedPlugin plugin, int verifiedClasses)` | – | `manifest`<br>`layer`<br>`module`<br>`plugin`<br>`verifiedClasses` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `ClassLoader classLoader()` | Liefert den Klassenlader der Plugin-Schicht. | – | Klassenlader des Wurzelmoduls | – |
| `Class<?> loadVisibleClass(String className)` | Lädt eine Klasse aus Sicht des Plugins (z. B. dessen Gson-Version). | `className`: voll qualifizierter Klassenname | Klasse aus der Plugin-Schicht | `ClassNotFoundException`: wenn das Plugin die Klasse nicht sieht |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PluginModuleLayerLoader.Manifest manifest()` | – | – | – | – |
| `ModuleLayer layer()` | – | – | – | – |
| `Module module()` | – | – | – | – |
| `IsolatedPlugin plugin()` | – | – | – | – |
| `int verifiedClasses()` | – | – | – | – |

## `PluginModuleLayerLoader.Manifest`

```text
static final record PluginModuleLayerLoader.Manifest
```

Plugin-Manifest.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Plugin-Kennung |
| `version` | `String` | Plugin-Version |
| `module` | `String` | Name des Wurzelmoduls |
| `entryClass` | `String` | voll qualifizierter Name der `IsolatedPlugin`-Implementierung |
| `capabilities` | `Set<PluginCapability>` | gewährte Capabilities |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Manifest(String id, String version, String module, String entryClass, Set<PluginCapability> capabilities)` | Validiert und kopiert die Felder. | `id`: eindeutige Plugin-Kennung<br>`version`: Plugin-Version<br>`module`: Name des Wurzelmoduls<br>`entryClass`: Einstiegsklasse<br>`capabilities`: gewährte Capabilities | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PluginModuleLayerLoader.Manifest read(Path file)` | Liest ein Manifest im Properties-Format (`capabilities` kommagetrennt, z. B. `fs.read, net.http`). | `file`: Manifest-Datei | Manifest | `IOException`: wenn die Datei fehlt oder unvollständig ist |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String version()` | – | – | – | – |
| `String module()` | – | – | – | – |
| `String entryClass()` | – | – | – | – |
| `Set<PluginCapability> capabilities()` | – | – | – | – |

## `PluginQuotaWatchdog`

```text
final class PluginQuotaWatchdog implements AutoCloseable
```

Ressourcen-Quota-Wächter für Sandbox-Plugins (`#2839`): führt jeden Plugin-Tick (bzw. Event-Handler) auf einem eigenen Worker-Thread des Plugins aus, misst CPU-Zeit und Heap-Allokationen per `ThreadMXBean` (`com.sun.management`-Erweiterung, falls vorhanden) und suspendiert Plugins, die ihr Budget überschreiten. Der aufrufende Thread (Renderloop) wartet höchstens das CPU-Budget (Standard 16 ms) auf einen Tick. Läuft der Tick länger, wird der Worker unterbrochen (`Thread#interrupt()`), das Plugin `Status#SUSPENDED` und alle weiteren Ticks sofort übersprungen; der Renderloop blockiert also nie länger als ein Budget. Allokationsbudget: Ein Tick, dessen Thread mehr als das Heap-Budget allokiert, suspendiert das Plugin nach Tick-Ende. Einschränkung: Java 21 kann Threads nicht erzwungen beenden (`Thread.stop` wirft `UnsupportedOperationException`). Eine Schleife, die das Unterbrechungsflag ignoriert, rechnet auf dem verwaisten Daemon-Worker weiter (mit minimaler Priorität), blockiert aber weder den Renderloop noch andere Plugins.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_CPU_BUDGET_NANOS` | `long` | `16000000` | Standard-CPU-Budget pro Tick: 16 ms (ein 60-Hz-Frame). |
| `DEFAULT_HEAP_BUDGET_BYTES` | `long` | `8388608` | Standard-Allokationsbudget pro Tick: 8 MiB. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginQuotaWatchdog(EngineLogger logger)` | Erzeugt einen Wächter mit Standardbudgets (16 ms CPU, 8 MiB Allokation pro Tick). | `logger`: Log für Suspendierungen | – |
| `PluginQuotaWatchdog(EngineLogger logger, long cpuBudgetNanos, long heapBudgetBytes)` | Erzeugt einen Wächter. | `logger`: Log für Suspendierungen<br>`cpuBudgetNanos`: Zeitbudget pro Tick in ns (&gt; 0)<br>`heapBudgetBytes`: Allokationsbudget pro Tick in Bytes (&gt; 0) | `IllegalArgumentException`: bei nicht positiven Budgets |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PluginQuotaWatchdog.TickReport tick(String pluginId, Runnable handler)` | Führt einen Tick des Plugins unter Quota-Überwachung aus. Blockiert höchstens das CPU-Budget. | `pluginId`: Plugin-Kennung (Worker wird bei Bedarf angelegt)<br>`handler`: Tick- bzw. Event-Handler des Plugins | Messwerte und Ergebnis | – |
| `PluginQuotaWatchdog.Status status(String pluginId)` | Status eines Plugins (`Status#ACTIVE`, wenn es noch nie tickte). | `pluginId`: Plugin-Kennung | Status | – |
| `boolean awaitWorkerTermination(String pluginId, long timeoutMillis)` | Wartet, bis der Worker-Thread eines Plugins beendet ist (z. B. nach Unterbrechung). | `pluginId`: Plugin-Kennung<br>`timeoutMillis`: maximale Wartezeit in ms | `true`, wenn kein Worker (mehr) läuft | `InterruptedException`: wenn der Aufrufer unterbrochen wird |
| `void close()` | Unterbricht alle Worker. | – | – | – |

## `PluginQuotaWatchdog.Outcome`

```text
static final enum PluginQuotaWatchdog.Outcome
```

Ergebnis eines Ticks.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `COMPLETED` | Innerhalb aller Budgets beendet. |
| `CPU_BUDGET_EXCEEDED` | Zeitbudget überschritten; Worker unterbrochen, Plugin suspendiert. |
| `HEAP_BUDGET_EXCEEDED` | Allokationsbudget überschritten; Plugin suspendiert. |
| `FAILED` | Handler warf eine Ausnahme; Plugin suspendiert. |
| `SKIPPED_SUSPENDED` | Plugin ist suspendiert; Tick wurde nicht ausgeführt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PluginQuotaWatchdog.Outcome[] values()` | – | – | – | – |
| `static PluginQuotaWatchdog.Outcome valueOf(String name)` | – | `name` | – | – |

## `PluginQuotaWatchdog.Status`

```text
static final enum PluginQuotaWatchdog.Status
```

Zustand eines überwachten Plugins.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ACTIVE` | Tickt normal. |
| `SUSPENDED` | Wegen Budgetverletzung oder Fehler angehalten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PluginQuotaWatchdog.Status[] values()` | – | – | – | – |
| `static PluginQuotaWatchdog.Status valueOf(String name)` | – | `name` | – | – |

## `PluginQuotaWatchdog.TickReport`

```text
static final record PluginQuotaWatchdog.TickReport
```

Messwerte eines Ticks.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pluginId` | `String` | Plugin-Kennung |
| `outcome` | `PluginQuotaWatchdog.Outcome` | Ergebnis |
| `wallNanos` | `long` | Wartezeit des Aufrufers in ns |
| `cpuNanos` | `long` | CPU-Zeit des Workers in ns (`-1`, falls nicht messbar) |
| `allocatedBytes` | `long` | allokierte Bytes des Workers (`-1`, falls nicht messbar oder abgebrochen) |
| `error` | `Throwable` | Ausnahme des Handlers oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TickReport(String pluginId, PluginQuotaWatchdog.Outcome outcome, long wallNanos, long cpuNanos, long allocatedBytes, Throwable error)` | – | `pluginId`<br>`outcome`<br>`wallNanos`<br>`cpuNanos`<br>`allocatedBytes`<br>`error` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String pluginId()` | – | – | – | – |
| `PluginQuotaWatchdog.Outcome outcome()` | – | – | – | – |
| `long wallNanos()` | – | – | – | – |
| `long cpuNanos()` | – | – | – | – |
| `long allocatedBytes()` | – | – | – | – |
| `Throwable error()` | – | – | – | – |

## `PluginRegistry`

```text
final class PluginRegistry
```

Thread-safe registry managing `EnginePlugin` registration and enable/disable lifecycle callbacks against an `EngineAPI`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginRegistry(EngineAPI api)` | Creates a `PluginRegistry` bound to the given `EngineAPI`. | `api`: engine facade passed to plugin lifecycle hooks (must not be null) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(EnginePlugin plugin)` | Registers a plugin in disabled state. | `plugin`: plugin instance to register (must not be null; `EnginePlugin#id()` must be non-blank) | – | `IllegalStateException`: if a plugin with the same id is already registered<br>`IllegalArgumentException`: if the plugin id is blank |
| `boolean unregister(String id)` | Unregisters the plugin identified by `id`, disabling it first if currently enabled. | `id`: unique plugin identifier (must not be null or blank) | `true` if a plugin was removed, `false` if no plugin matched `id` | – |
| `void enable(String id)` | Enables the registered plugin with `id`, invoking `EnginePlugin#onEnable(EngineAPI)` if it was previously disabled. | `id`: unique plugin identifier (must not be null or blank) | – | `IllegalArgumentException`: if no plugin is registered with `id` |
| `void disable(String id)` | Disables the registered plugin with `id`, invoking `EnginePlugin#onDisable(EngineAPI)` if it was previously enabled. | `id`: unique plugin identifier (must not be null or blank) | – | `IllegalArgumentException`: if no plugin is registered with `id` |
| `boolean isEnabled(String id)` | Returns whether a plugin with `id` is currently registered and enabled. | `id`: unique plugin identifier (must not be null or blank) | `true` if registered and enabled | – |
| `Optional<EnginePlugin> findPlugin(String id)` | Looks up a registered plugin by its unique identifier. | `id`: unique plugin identifier (must not be null) | optional matching `EnginePlugin` | – |
| `List<EnginePlugin> listAll()` | Returns an unmodifiable snapshot of all registered plugins in registration order. | – | unmodifiable list of all registered plugins | – |
| `List<EnginePlugin> listEnabled()` | Returns an unmodifiable snapshot of all currently enabled plugins in registration order. | – | unmodifiable list of enabled plugins | – |

## `PluginTrustPolicy`

```text
final class PluginTrustPolicy
```

Signierte Plugin-Vertrauensstufen (`#2850`): bewertet die abgetrennten Ed25519-Signaturen (`<jar>.sig`, `PackageSignatureVerifier`) aller Modul-JARs eines Plugins und gibt gefährliche Capabilities nur ab einer Mindeststufe frei. Stufen: `TrustLevel#OFFICIAL_SIGNED`, wenn jedes JAR gegen den offiziellen Trust-Store gültig ist; `TrustLevel#COMMUNITY_SIGNED`, wenn jedes JAR mindestens gegen den Community-Trust-Store gültig ist; sonst `TrustLevel#UNSIGNED` (fehlende, abgelaufene oder ungültige Signatur). Standardregeln: `ffi.native` und `net.raw` erfordern `TrustLevel#OFFICIAL_SIGNED`; alle übrigen Capabilities sind auf jeder Stufe erlaubt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PluginTrustPolicy(PackageSignatureVerifier official, PackageSignatureVerifier community)` | Erzeugt eine Policy mit den Standardregeln (`ffi.native`, `net.raw` → offiziell signiert). | `official`: Prüfer mit den offiziellen Wurzelschlüsseln<br>`community`: Prüfer mit den Community-Wurzelschlüsseln oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PluginTrustPolicy require(PluginCapability capability, PluginTrustPolicy.TrustLevel minimum)` | Setzt die Mindeststufe für eine Capability. | `capability`: Capability<br>`minimum`: Mindeststufe | diese Policy | – |
| `PluginTrustPolicy.TrustLevel minimumLevel(PluginCapability capability)` | Mindeststufe einer Capability. | `capability`: Capability | Mindeststufe (`TrustLevel#UNSIGNED`, falls frei) | – |
| `PluginTrustPolicy.Decision evaluate(PluginModuleLayerLoader.Manifest manifest, Path pluginDir)` | Bewertet ein Plugin anhand seines Manifests und der Signaturen in `modules/`. | `manifest`: Plugin-Manifest<br>`pluginDir`: Plugin-Verzeichnis | Bewertung | `IOException`: wenn das Modulverzeichnis nicht lesbar ist |
| `PluginTrustPolicy.Decision enforce(PluginModuleLayerLoader.Manifest manifest, Path pluginDir)` | Bewertet ein Plugin und weist es bei Policy-Verletzungen ab. | `manifest`: Plugin-Manifest<br>`pluginDir`: Plugin-Verzeichnis | Bewertung eines zulässigen Plugins | `IOException`: wenn das Modulverzeichnis nicht lesbar ist<br>`PluginSecurityException`: bei der ersten Policy-Verletzung (Meldung nennt Stufe und Capability) |

## `PluginTrustPolicy.Decision`

```text
static final record PluginTrustPolicy.Decision
```

Bewertung eines Plugins.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `pluginId` | `String` | Plugin-Kennung |
| `level` | `PluginTrustPolicy.TrustLevel` | ermittelte Vertrauensstufe |
| `signers` | `List<String>` | Herausgeber je Modul-JAR (leer bei `TrustLevel#UNSIGNED`) |
| `violations` | `List<String>` | Policy-Verletzungen (leer = zulässig) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Decision(String pluginId, PluginTrustPolicy.TrustLevel level, List<String> signers, List<String> violations)` | Kopiert die Listen. | `pluginId`: Plugin-Kennung<br>`level`: Vertrauensstufe<br>`signers`: Herausgeber<br>`violations`: Verletzungen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean allowed()` | Ob das Plugin laut Policy geladen werden darf. | – | `true` ohne Verletzungen | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String pluginId()` | – | – | – | – |
| `PluginTrustPolicy.TrustLevel level()` | – | – | – | – |
| `List<String> signers()` | – | – | – | – |
| `List<String> violations()` | – | – | – | – |

## `PluginTrustPolicy.TrustLevel`

```text
static final enum PluginTrustPolicy.TrustLevel
```

Vertrauensstufe eines Plugins (aufsteigend geordnet).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNSIGNED` | Keine oder keine gültige Signatur. |
| `COMMUNITY_SIGNED` | Von einem Community-Herausgeber signiert. |
| `OFFICIAL_SIGNED` | Von einem offiziellen Herausgeber signiert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PluginTrustPolicy.TrustLevel[] values()` | – | – | – | – |
| `static PluginTrustPolicy.TrustLevel valueOf(String name)` | – | `name` | – | – |

## `PortableBinaryReader`

```text
final class PortableBinaryReader
```

Liest Datensätze im portablen Binärformat von `PortableBinaryWriter` (`#5448`). Der Konstruktor prüft Kennung, Formatversion und CRC-32; Feldzugriffe prüfen die verbleibende Länge. Jeder Formatfehler wird als `SaveCorruptionException` gemeldet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortableBinaryReader(byte[] data)` | Öffnet einen Datensatz und prüft Header und Prüfsumme. | `data`: vollständiges Byteabbild inklusive Trailer | `SaveCorruptionException`: bei falscher Kennung, unbekannter Formatversion, Kürzung oder CRC-Fehler |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int formatVersion()` | Liefert die Containerformat-Version. | – | Formatversion | – |
| `int schemaVersion()` | Liefert die Schemaversion der Nutzlast. | – | Schemaversion | – |
| `String schemaTag()` | Liefert die Schemakennung. | – | Tag | – |
| `int remaining()` | Liefert die noch ungelesenen Nutzlastbytes. | – | verbleibende Bytes vor dem Trailer | – |
| `int readU8()` | Liest ein vorzeichenloses Byte. | – | Wert `0..255` | `SaveCorruptionException`: bei Kürzung |
| `byte readI8()` | Liest ein vorzeichenbehaftetes Byte. | – | Wert | `SaveCorruptionException`: bei Kürzung |
| `boolean readBool()` | Liest einen Wahrheitswert. | – | Wert | `SaveCorruptionException`: bei Kürzung oder ungültigem Byte |
| `int readU16()` | Liest eine vorzeichenlose 16-Bit-Ganzzahl. | – | Wert `0..65535` | `SaveCorruptionException`: bei Kürzung |
| `short readI16()` | Liest eine vorzeichenbehaftete 16-Bit-Ganzzahl. | – | Wert | `SaveCorruptionException`: bei Kürzung |
| `long readU32()` | Liest eine vorzeichenlose 32-Bit-Ganzzahl. | – | Wert `0..4294967295` | `SaveCorruptionException`: bei Kürzung |
| `int readI32()` | Liest eine vorzeichenbehaftete 32-Bit-Ganzzahl. | – | Wert | `SaveCorruptionException`: bei Kürzung |
| `long readI64()` | Liest eine vorzeichenbehaftete 64-Bit-Ganzzahl. | – | Wert | `SaveCorruptionException`: bei Kürzung |
| `float readF32()` | Liest eine 32-Bit-Gleitkommazahl. | – | Wert | `SaveCorruptionException`: bei Kürzung |
| `double readF64()` | Liest eine 64-Bit-Gleitkommazahl. | – | Wert | `SaveCorruptionException`: bei Kürzung |
| `String readString()` | Liest eine UTF-8-Zeichenkette. | – | Zeichenkette | `SaveCorruptionException`: bei Kürzung |
| `byte[] readBytes()` | Liest ein längenpräfixiertes Bytefeld. | – | Bytes | `SaveCorruptionException`: bei Kürzung oder negativer Länge |

## `PortableBinaryWriter`

```text
final class PortableBinaryWriter
```

Portable Binärserialisierung für Spielstände und Caches (`#5448`). Das Layout ist unabhängig von Plattform, JVM und nativer Bytereihenfolge fest definiert: Header : "KPB1" (4 Byte ASCII) · u16 Formatversion · u16 Schemaversion · u16 Taglänge · Tag (UTF-8) Nutzlast: Felder in Schreibreihenfolge, jede Ganzzahl Little-Endian mit expliziter Breite Trailer: u32 CRC-32 (IEEE) über Header und Nutzlast Gleitkommazahlen werden als IEEE-754-Bitmuster geschrieben, `NaN` kanonisch (`Float#floatToIntBits(float)`/`Double#doubleToLongBits(double)`). Zeichenketten sind `u32 Länge + UTF-8`. Die Klasse nutzt bewusst weder `ByteBuffer` noch native Bytereihenfolge, Reflexion oder Dateisystem-APIs und kommt mit Java-8-Sprachmitteln aus, damit dieselbe Quelle unverändert auf x86\_64, ARM64 und in einem WebAssembly-Build (TeaVM) übersetzt werden kann. Gegenstück: `PortableBinaryReader`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAGIC` | `String` | `"KPB1"` | Magische Kennung am Dateianfang (`"KPB1"`). |
| `FORMAT_VERSION` | `int` | `1` | Version des Containerformats. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortableBinaryWriter(String schemaTag, int schemaVersion)` | Beginnt einen neuen Datensatz und schreibt den Versions-Header. | `schemaTag`: frei wählbare Schemakennung (z. B. `"save"`), höchstens 65535 UTF-8-Byte<br>`schemaVersion`: Version des Nutzlast-Schemas (`0..65535`) | `IllegalArgumentException`: bei zu langem Tag oder ungültiger Schemaversion |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PortableBinaryWriter writeU8(int value)` | Schreibt ein vorzeichenloses Byte. | `value`: Wert `0..255` | dieser Writer | `IllegalArgumentException`: außerhalb des Wertebereichs |
| `PortableBinaryWriter writeI8(byte value)` | Schreibt ein vorzeichenbehaftetes Byte. | `value`: Wert | dieser Writer | – |
| `PortableBinaryWriter writeBool(boolean value)` | Schreibt einen Wahrheitswert als ein Byte (`0`/`1`). | `value`: Wert | dieser Writer | – |
| `PortableBinaryWriter writeU16(int value)` | Schreibt eine vorzeichenlose 16-Bit-Ganzzahl (Little-Endian). | `value`: Wert `0..65535` | dieser Writer | `IllegalArgumentException`: außerhalb des Wertebereichs |
| `PortableBinaryWriter writeI16(short value)` | Schreibt eine vorzeichenbehaftete 16-Bit-Ganzzahl (Little-Endian). | `value`: Wert | dieser Writer | – |
| `PortableBinaryWriter writeU32(long value)` | Schreibt eine vorzeichenlose 32-Bit-Ganzzahl (Little-Endian). | `value`: Wert `0..4294967295` | dieser Writer | `IllegalArgumentException`: außerhalb des Wertebereichs |
| `PortableBinaryWriter writeI32(int value)` | Schreibt eine vorzeichenbehaftete 32-Bit-Ganzzahl (Little-Endian, Zweierkomplement). | `value`: Wert | dieser Writer | – |
| `PortableBinaryWriter writeI64(long value)` | Schreibt eine vorzeichenbehaftete 64-Bit-Ganzzahl (Little-Endian, Zweierkomplement). | `value`: Wert | dieser Writer | – |
| `PortableBinaryWriter writeF32(float value)` | Schreibt eine 32-Bit-Gleitkommazahl als IEEE-754-Bitmuster (`NaN` kanonisch). | `value`: Wert | dieser Writer | – |
| `PortableBinaryWriter writeF64(double value)` | Schreibt eine 64-Bit-Gleitkommazahl als IEEE-754-Bitmuster (`NaN` kanonisch). | `value`: Wert | dieser Writer | – |
| `PortableBinaryWriter writeString(String value)` | Schreibt eine Zeichenkette als `u32 Bytelänge + UTF-8`. | `value`: Zeichenkette | dieser Writer | – |
| `PortableBinaryWriter writeBytes(byte[] value)` | Schreibt ein Bytefeld als `u32 Länge + Rohbytes`. | `value`: Bytes | dieser Writer | – |
| `int size()` | Liefert die aktuelle Größe aus Header und Nutzlast (ohne Trailer). | – | Anzahl geschriebener Bytes | – |
| `byte[] toByteArray()` | Schließt den Datensatz mit der CRC-32 ab und liefert das vollständige Byteabbild. Der Writer bleibt unverändert; weitere Felder können angehängt werden. | – | Header, Nutzlast und Trailer | – |

## `PortraitLayout`

```text
final record PortraitLayout
```

Geometrie des Hochformat-VN-Layouts (`#5592`) in logischen Koordinaten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `stage` | `Rect2f` | Bereich der Bühne am oberen Rand (Seitenverhältnis des Querformats) |
| `textbox` | `Rect2f` | Bereich der Textbox am unteren Rand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PortraitLayout(Rect2f stage, Rect2f textbox)` | – | `stage`<br>`textbox` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PortraitLayout of(int landscapeWidth, int landscapeHeight)` | Berechnet das Layout zum Querformat-Canvas; der Hochformat-Canvas ist dessen Transponierte. | `landscapeWidth`: Breite des Querformat-Canvas<br>`landscapeHeight`: Höhe des Querformat-Canvas | Layout | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Rect2f stage()` | – | – | – | – |
| `Rect2f textbox()` | – | – | – | – |

## `PowerState`

```text
final class PowerState
```

Energiezustandsmodell (`#5445`). Wertet einen `Snapshot` (Netz-/Akkubetrieb, Energiesparmodus, Ladestand) aus und stellt Frame-Limit und Effektqualität ein: • Netzbetrieb ohne Energiesparmodus → Monitorrate, `EffectQuality#HIGH` • Netzbetrieb mit Energiesparmodus → `min(Monitorrate, 60)`, `EffectQuality#MEDIUM` • Akkubetrieb → `{@value #BATTERY_FRAME_LIMIT}` FPS, `EffectQuality#MEDIUM` • Akkubetrieb mit Energiesparmodus oder Ladestand ≤ `{@value #LOW_CHARGE_PERCENT}` % → `{@value #BATTERY_FRAME_LIMIT}` FPS, `EffectQuality#LOW` Änderungen werden an die Senken gemeldet, z. B. `FramePacer::setTargetFps`. Echte Erkennung liefert `systemProbe()` (macOS `pmset -g batt`/`pmset -g`, Linux `/sys/class/power_supply`); Tests speisen simulierte Zustände direkt über `update(Snapshot)` ein.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `BATTERY_FRAME_LIMIT` | `int` | `30` | Frame-Limit im Akkubetrieb. |
| `LOW_CHARGE_PERCENT` | `int` | `20` | Ladestand, ab dem im Akkubetrieb die Effektqualität auf `EffectQuality#LOW` fällt. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PowerState(int monitorRefreshHz, IntConsumer frameLimitSink, Consumer<PowerState.EffectQuality> qualitySink)` | Erzeugt das Modell im Netzbetrieb und meldet den Startzustand sofort an die Senken. | `monitorRefreshHz`: Monitorrate (&gt; 0)<br>`frameLimitSink`: Senke für das Frame-Limit (z. B. `FramePacer::setTargetFps`)<br>`qualitySink`: Senke für die Effektqualität | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void update(PowerState.Snapshot next)` | Übernimmt einen neuen Zustand und meldet geänderte Werte an die Senken. | `next`: neuer Zustand | – | – |
| `void poll(PowerState.Probe probe)` | Liest den Zustand aus einer Probe und übernimmt ihn. | `probe`: Probe | – | – |
| `int frameLimit()` | Liefert das aktuelle Frame-Limit. | – | FPS-Limit | – |
| `PowerState.EffectQuality effectQuality()` | Liefert die aktuelle Effektqualität. | – | Qualität | – |
| `PowerState.Snapshot snapshot()` | Liefert den zuletzt übernommenen Zustand. | – | Zustand | – |
| `int monitorRefreshHz()` | Liefert die Monitorrate. | – | Hz | – |
| `static PowerState.Snapshot parsePmset(String batt, String settings)` | Wertet die Ausgaben von `pmset -g batt` und `pmset -g` (macOS) aus. | `batt`: Ausgabe von `pmset -g batt`<br>`settings`: Ausgabe von `pmset -g` (`lowpowermode 1` = Energiesparmodus), darf leer sein | Zustand | – |
| `static PowerState.Snapshot parseLinuxSysfs(Path powerSupplyDir)` | Wertet `/sys/class/power_supply` (Linux) aus: ein Netzteil mit `online=1` bedeutet Netzbetrieb, sonst Akkubetrieb, sobald eine Batterie existiert. | `powerSupplyDir`: Verzeichnis `/sys/class/power_supply` (oder Testkopie) | Zustand | `IOException`: bei Lesefehlern |
| `static PowerState.Probe systemProbe()` | Liefert eine Probe für das Host-System (macOS per `pmset`, Linux per sysfs, sonst `UNKNOWN`). Fehler beim Abfragen ergeben `PowerSource#UNKNOWN` statt einer Ausnahme. | – | Probe | – |

## `PowerState.EffectQuality`

```text
static final enum PowerState.EffectQuality
```

Effektqualitätsstufe.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HIGH` | Volle Qualität. |
| `MEDIUM` | Reduzierte Partikel/Post-Effekte. |
| `LOW` | Minimal. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PowerState.EffectQuality[] values()` | – | – | – | – |
| `static PowerState.EffectQuality valueOf(String name)` | – | `name` | – | – |

## `PowerState.PowerSource`

```text
static final enum PowerState.PowerSource
```

Energiequelle.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AC` | Netzteil. |
| `BATTERY` | Akku. |
| `UNKNOWN` | Unbekannt (wird wie Netzbetrieb behandelt). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PowerState.PowerSource[] values()` | – | – | – | – |
| `static PowerState.PowerSource valueOf(String name)` | – | `name` | – | – |

## `PowerState.Probe`

```text
static interface PowerState.Probe
```

Quelle für Energiezustände.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PowerState.Snapshot sample()` | Liest den aktuellen Zustand. | – | Zustand | – |

## `PowerState.Snapshot`

```text
static final record PowerState.Snapshot
```

Gemessener Energiezustand.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `PowerState.PowerSource` | Energiequelle |
| `powerSaving` | `boolean` | ob der Energiesparmodus aktiv ist |
| `chargePercent` | `int` | Ladestand in Prozent (`-1` = unbekannt) |
| `charging` | `boolean` | ob der Akku gerade lädt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snapshot(PowerState.PowerSource source, boolean powerSaving, int chargePercent, boolean charging)` | Validiert die Quelle. | `source`<br>`powerSaving`<br>`chargePercent`<br>`charging` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PowerState.Snapshot mains()` | Netzbetrieb ohne Energiesparmodus. | – | Zustand | – |
| `static PowerState.Snapshot battery(int chargePercent)` | Akkubetrieb. | `chargePercent`: Ladestand | Zustand | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PowerState.PowerSource source()` | – | – | – | – |
| `boolean powerSaving()` | – | – | – | – |
| `int chargePercent()` | – | – | – | – |
| `boolean charging()` | – | – | – | – |
