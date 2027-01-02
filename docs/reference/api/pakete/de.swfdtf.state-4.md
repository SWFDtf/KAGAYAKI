# `de.swfdtf.state`: RollbackAudioCrossfader bis SkeletonPoseSnapshot

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `RollbackAudioCrossfader`

```text
final class RollbackAudioCrossfader
```

Crossfades voice or music when the timeline jumps, with a Hann window shorter than 25 ms (`#2316`). Every output sample is a weighted mean of two earlier samples, so no jump can push it above the source peaks.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RollbackAudioCrossfader(int sampleRate, int millis)` | Creates a crossfader. | `sampleRate`: samples per second<br>`millis`: fade length, 1 to 24 | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static long sampleOffset(long tick, int ticksPerSecond, int sampleRate)` | Sample position that belongs to a logic tick. | `tick`: tick since the start of the voice or track<br>`ticksPerSecond`: logic rate<br>`sampleRate`: samples per second | sample index | – |
| `void jump(float[] samples, int offset)` | Continues at another place, also while an earlier fade still runs. | `samples`: mono samples of the target<br>`offset`: start index in them | – | – |
| `void render(float[] out)` | Produces the next samples; silence behind the end of the source. | `out`: receives the samples | – | – |

## `RollbackEventFilter`

```text
final class RollbackEventFilter
```

Rollback-sicherer Filter für Audio- und VFX-Ereignisse (`#5060`): verhindert, dass während einer Rollback-Resimulation bereits ausgelöste Sounds oder Effekte doppelt abgespielt werden, und storniert vorhergesagte Ereignisse sauber über den `Listener`, wenn sie nach einem Rollback im korrigierten Verlauf nicht mehr auftreten. Bestätigte Ticks werden über `confirmThrough(long)` aus dem aktiven Fenster entfernt, sodass der Speicherbedarf dauerhaft begrenzt bleibt. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RollbackEventFilter(RollbackEventFilter.Listener listener)` | Erzeugt einen Ereignisfilter mit dem angegebenen `Listener`. | `listener`: Auslöse- und Stornierungsempfänger | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void beginRollback(long targetTick)` | Beginnt eine Rollback-Resimulation ab `targetTick`. Alle bereits aktiven Ereignisse ab diesem Tick werden bis `endRollback(long)` auf Wiederauftreten geprüft. | `targetTick`: erster resimulierter Tick | – | `IllegalStateException`: wenn bereits eine Resimulation aktiv ist |
| `boolean emit(long tick, RollbackEventFilter.Kind kind, String eventId, int entityId)` | Meldet ein Ereignis während normaler Simulation oder Resimulation. Wurde dasselbe Ereignis am selben Tick bereits ausgelöst, wird es unterdrückt. | `tick`: Simulations-Tick<br>`kind`: Audio oder VFX<br>`eventId`: Ereignis-ID<br>`entityId`: Entitäts-ID | `true`, wenn das Ereignis neu ausgelöst wurde; `false`, wenn es als Duplikat unterdrückt wurde | – |
| `int endRollback(long currentTick)` | Beendet eine Rollback-Resimulation bis einschließlich `currentTick`. Alle zuvor ausgelösten Ereignisse im Bereich `[rollbackTargetTick, currentTick]` (sowie darüber hinaus), die während der Resimulation nicht erneut auftraten, werden über `Listener#onCancel(EventKey, long)` storniert. | `currentTick`: aktueller Tick am Ende der Resimulation | Anzahl stornierter Ereignisse | `IllegalStateException`: wenn keine Resimulation aktiv ist |
| `int confirmThrough(long confirmedTick)` | Entfernt bestätigte Ereignisse bis einschließlich `confirmedTick` aus dem aktiven Verfolgungsfenster. | `confirmedTick`: höchster endgültig bestätigter Tick | Anzahl bereinigter Einträge | – |
| `boolean isActive(RollbackEventFilter.EventKey key)` | Prüft, ob ein Ereignisschlüssel aktuell im unbestätigten Fenster aktiv ist. | `key`: Ereignisschlüssel | `true`, wenn aktiv | – |
| `boolean isResimulating()` | Gibt an, ob gerade eine Rollback-Resimulation läuft. | – | `true` während einer Resimulation | – |
| `int activeCount()` | Anzahl aktuell im Fenster gehaltener Ereignisse. | – | Anzahl | – |
| `long triggeredCount()` | Gesamtzahl tatsächlich ausgelöster Ereignisse. | – | Auslösezähler | – |
| `long suppressedDuplicates()` | Gesamtzahl unterdrückter Duplikate bei Resimulation. | – | Duplikatzähler | – |
| `long cancelledCount()` | Gesamtzahl stornierter fehlvorhergesagter Ereignisse. | – | Stornierungszähler | – |

## `RollbackEventFilter.EventKey`

```text
static final record RollbackEventFilter.EventKey
```

Eindeutiger Schlüssel eines Ereignisses an einem Simulations-Tick.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tick` | `long` | Simulations-Tick der Auslösung |
| `kind` | `RollbackEventFilter.Kind` | Art des Ereignisses (Audio oder VFX) |
| `eventId` | `String` | fachliche Kennung (z. B. `"hit_sound"`) |
| `entityId` | `int` | zugehörige Entitäts-ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EventKey(long tick, RollbackEventFilter.Kind kind, String eventId, int entityId)` | Validiert Nicht-Null der Pflichtfelder. | `tick`<br>`kind`<br>`eventId`<br>`entityId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long tick()` | – | – | – | – |
| `RollbackEventFilter.Kind kind()` | – | – | – | – |
| `String eventId()` | – | – | – | – |
| `int entityId()` | – | – | – | – |

## `RollbackEventFilter.Kind`

```text
static final enum RollbackEventFilter.Kind
```

Art eines rollback-gefilterten Ereignisses.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `AUDIO` | Akustisches Ereignis (Sound-Effekt, Trefferklang). |
| `VFX` | Visuelles Effekt-Ereignis (Partikel, Hit-Spark, Screen-Flash). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RollbackEventFilter.Kind[] values()` | – | – | – | – |
| `static RollbackEventFilter.Kind valueOf(String name)` | – | `name` | – | – |

## `RollbackEventFilter.Listener`

```text
static interface RollbackEventFilter.Listener
```

Empfänger für tatsächlich auszulösende bzw. zu stornierende Audio- und VFX-Ereignisse.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `long onTrigger(RollbackEventFilter.EventKey key)` | Löst ein Ereignis erstmals aus und gibt einen eindeutigen Handle (z. B. Voice- oder Effekt-ID) zurück. | `key`: Ereignisschlüssel | Handle für eine eventuelle spätere Stornierung | – |
| `void onCancel(RollbackEventFilter.EventKey key, long handle)` | Storniert ein zuvor vorhergesagtes Ereignis, das im korrigierten Verlauf nach einem Rollback entfällt. | `key`: Ereignisschlüssel<br>`handle`: Handle aus `onTrigger(EventKey)` | – | – |

## `RollbackPhysicsAdapter`

```text
final class RollbackPhysicsAdapter
```

Rollback-fähige deterministische 2D-Physik-Integration (`#5059`): kapselt Körper (Kreise und AABBs), Spatial-Hash-Broadphase (inklusive deterministisch sortierter Kandidatenpaare) sowie persistente Kontakte mit Warm-Start-Impuls-Cache in einem bitidentisch serialisierbaren Snapshot-Format (`KP2D`) mit direkter Anbindung an `RollbackStateRing`. Alle Berechnungen sind FMA-frei in fester Körper- und Paar-Reihenfolge formuliert. Nach `restoreFrom(ByteBuffer)` liefert jede Resimulation bitidentische Körper-, Broadphase- und Kontaktzustände. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAGIC` | `int` | `1263546948` | Binärmagie des Snapshot-Formats (`"KP2D"`). |
| `DEFAULT_SOLVER_ITERATIONS` | `int` | `6` | Standard-Iterationszahl des Sequential-Impulse-Lösers. |
| `DEFAULT_CELL_SIZE` | `double` | `2.0` | Standard-Zellgröße der Spatial-Hash-Broadphase. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RollbackPhysicsAdapter()` | Erzeugt einen Adapter mit Standard-Zellgröße (2,0 m) und 6 Solver-Iterationen. | – | – |
| `RollbackPhysicsAdapter(double cellSize, int solverIterations)` | Erzeugt einen Adapter mit konfigurierbarer Broadphase-Zellgröße und Solver-Iterationen. | `cellSize`: Zellgröße des Spatial-Hash-Gitters (`> 0`)<br>`solverIterations`: Anzahl Sequential-Impulse-Iterationen (`>= 1`) | `IllegalArgumentException`: bei ungültigen Parametern |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setGravity(double gx, double gy)` | Setzt die Schwerkraft. | `gx`: X-Komponente<br>`gy`: Y-Komponente | – | – |
| `int addCircle(double x, double y, double radius, double mass, double restitution, double friction)` | Fügt einen 2D-Kreiskörper hinzu. | `x`: Start-X<br>`y`: Start-Y<br>`radius`: Radius (`> 0`)<br>`mass`: Masse (`0` = statisch)<br>`restitution`: Elastizität `[0, 1]`<br>`friction`: Reibungskoeffizient `>= 0` | vergebene Körper-ID | – |
| `int addBox(double x, double y, double halfW, double halfH, double mass, double restitution, double friction)` | Fügt einen achsenparallelen 2D-Quader hinzu. | `x`: Start-X<br>`y`: Start-Y<br>`halfW`: halbe Breite (`> 0`)<br>`halfH`: halbe Höhe (`> 0`)<br>`mass`: Masse (`0` = statisch)<br>`restitution`: Elastizität `[0, 1]`<br>`friction`: Reibungskoeffizient `>= 0` | vergebene Körper-ID | – |
| `void applyImpulse(int bodyId, double ix, double iy)` | Wendet einen linearen Impuls auf einen dynamischen Körper an. | `bodyId`: Körper-ID<br>`ix`: Impuls X<br>`iy`: Impuls Y | – | – |
| `void step(double dt)` | Führt einen deterministischen 2D-Physikschritt aus (Gravity → Broadphase → Narrowphase → Warm-Start → Sequential-Impulse-Solver → Integration → Persistierung des Warm-Start-Caches). | `dt`: Zeitschritt in Sekunden (`> 0`) | – | – |
| `int serializedSize()` | Exakte Snapshot-Größe in Bytes für den aktuellen Zustand. | – | Byteanzahl | – |
| `void saveTo(ByteBuffer out)` | Serialisiert Körper, Broadphase-Paare, aktive Kontakte und Warm-Start-Cache bitgenau in `out`. | `out`: Zielpuffer (Big-Endian wird gesetzt) | – | – |
| `void restoreFrom(ByteBuffer in)` | Stellt Körper, Broadphase-Paare, Kontakte und Warm-Start-Cache bitgenau aus `in` wieder her. | `in`: Quellpuffer | – | `IllegalArgumentException`: bei ungültiger Magie oder beschädigten Daten |
| `void saveSnapshot(RollbackStateRing ring, long tick)` | Speichert den aktuellen Physikzustand für `tick` direkt in einen `RollbackStateRing`. | `ring`: Ziel-Ringpuffer<br>`tick`: Simulations-Tick | – | – |
| `boolean restoreSnapshot(RollbackStateRing ring, long tick)` | Stellt den Physikzustand für `tick` aus einem `RollbackStateRing` wieder her. | `ring`: Quell-Ringpuffer<br>`tick`: gewünschter Simulations-Tick | `true`, wenn der Tick im Ring vorhanden war und wiederhergestellt wurde | – |
| `byte[] snapshotBytes()` | Liefert die exakten kanonischen Snapshot-Bytes des aktuellen Zustands. | – | Snapshot-Bytes | – |
| `long stateHash()` | Deterministischer 64-Bit-Hash über den gesamten serialisierten Physikzustand (Körper, Broadphase, Kontakte). | – | 64-Bit-Prüfsumme | – |
| `int bodyCount()` | Anzahl Körper in der Welt. | – | Körperanzahl | – |
| `long stepCount()` | Anzahl abgeschlossener Simulationsschritte. | – | Schrittzähler | – |
| `int broadphasePairCount()` | Anzahl ermittelter Broadphase-Kandidatenpaare im letzten Schritt. | – | Paaranzahl | – |
| `int contactCount()` | Anzahl aktiver Kontakte im letzten Schritt. | – | Kontaktanzahl | – |
| `RollbackPhysicsAdapter.ContactState contact(int index)` | Liefert einen aktiven Kontakt nach Index. | `index`: Kontaktindex `[0, contactCount())` | Kontaktzustand | – |
| `double x(int bodyId)` | X-Position eines Körpers. | `bodyId`: Körper-ID | X | – |
| `double y(int bodyId)` | Y-Position eines Körpers. | `bodyId`: Körper-ID | Y | – |
| `double vx(int bodyId)` | X-Geschwindigkeit eines Körpers. | `bodyId`: Körper-ID | vx | – |
| `double vy(int bodyId)` | Y-Geschwindigkeit eines Körpers. | `bodyId`: Körper-ID | vy | – |

## `RollbackPhysicsAdapter.ContactState`

```text
static final record RollbackPhysicsAdapter.ContactState
```

Unveränderlicher Kontakt-Schnappschuss.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `bodyA` | `int` | erste Körper-ID (`< bodyB`) |
| `bodyB` | `int` | zweite Körper-ID |
| `nx` | `double` | Kontaktnormale X (von A nach B) |
| `ny` | `double` | Kontaktnormale Y (von A nach B) |
| `penetration` | `double` | Eindringtiefe (`>= 0`) |
| `normalImpulse` | `double` | akkumulierter Normalimpuls (Warm-Start) |
| `tangentImpulse` | `double` | akkumulierter Tangentialimpuls (Warm-Start) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ContactState(int bodyA, int bodyB, double nx, double ny, double penetration, double normalImpulse, double tangentImpulse)` | – | `bodyA`<br>`bodyB`<br>`nx`<br>`ny`<br>`penetration`<br>`normalImpulse`<br>`tangentImpulse` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int bodyA()` | – | – | – | – |
| `int bodyB()` | – | – | – | – |
| `double nx()` | – | – | – | – |
| `double ny()` | – | – | – | – |
| `double penetration()` | – | – | – | – |
| `double normalImpulse()` | – | – | – | – |
| `double tangentImpulse()` | – | – | – | – |

## `RollbackPhysicsAdapter.ShapeKind`

```text
static final enum RollbackPhysicsAdapter.ShapeKind
```

Körperform der 2D-Physik.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CIRCLE` | Kreis mit Radius in `halfW`. |
| `BOX` | Achsenparalleles Rechteck mit halber Breite `halfW` und halber Höhe `halfH`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static RollbackPhysicsAdapter.ShapeKind[] values()` | – | – | – | – |
| `static RollbackPhysicsAdapter.ShapeKind valueOf(String name)` | – | `name` | – | – |

## `RollbackStateRing`

```text
final class RollbackStateRing
```

Rollback-Snapshot-Ringpuffer (`#5024`): hält die serialisierten Spielzustände der letzten `N` Ticks in einem einzigen Off-Heap-Puffer (`ByteBuffer#allocateDirect(int)`). Jeder Zustand wird in Seiten fester Größe („Komponenten“) zerlegt; Seiten, die sich gegenüber dem vorherigen Snapshot nicht geändert haben, werden per Referenzzähler geteilt (Copy-on-Write) statt kopiert. Speichern und Laden arbeiten mit absoluten Bulk-Kopien und allokieren nach der Konstruktion nichts mehr. Wird ein Tick gespeichert, der kleiner oder gleich dem neuesten gespeicherten Tick ist (Resimulation nach einem Rollback), verwirft der Ring zuvor alle Snapshots ab diesem Tick. Ist der Ring voll, wird der älteste verdrängt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_PAGE_SIZE` | `int` | `4096` | Standard-Seitengröße in Bytes. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RollbackStateRing(int capacity, int maxStateBytes)` | Erzeugt einen Ring mit Standard-Seitengröße. | `capacity`: Anzahl gehaltener Ticks<br>`maxStateBytes`: maximale Zustandsgröße in Bytes | – |
| `RollbackStateRing(int capacity, int maxStateBytes, int pageSize)` | Erzeugt einen Ring. | `capacity`: Anzahl gehaltener Ticks (mindestens 1)<br>`maxStateBytes`: maximale Zustandsgröße in Bytes (mindestens 1)<br>`pageSize`: Seitengröße in Bytes (Vielfaches von 8) | `IllegalArgumentException`: bei ungültigen Parametern oder zu großem Pool |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void save(long tick, ByteBuffer state)` | Speichert den Zustand eines Ticks aus `[position, limit)` von `state`; die Position bleibt unverändert. | `tick`: Tick<br>`state`: Quellpuffer (heap oder direct) | – | `IllegalArgumentException`: wenn der Zustand größer als `maxStateBytes` ist |
| `int load(long tick, ByteBuffer dst)` | Lädt den Zustand eines Ticks an die aktuelle Position von `dst` und rückt diese um die Länge vor. | `tick`: Tick<br>`dst`: Zielpuffer mit ausreichend freiem Platz | Länge in Bytes oder `-1`, wenn der Tick nicht (mehr) gespeichert ist | – |
| `boolean contains(long tick)` | Prüft, ob ein Tick gespeichert ist. | `tick`: Tick | `true`, wenn vorhanden | – |
| `int length(long tick)` | Länge des gespeicherten Zustands eines Ticks. | `tick`: Tick | Länge oder `-1` | – |
| `long oldestTick()` | Ältester gespeicherter Tick. | – | Tick oder `Long#MIN_VALUE`, wenn leer | – |
| `long newestTick()` | Neuester gespeicherter Tick. | – | Tick oder `Long#MIN_VALUE`, wenn leer | – |
| `void clear()` | Verwirft alle Snapshots. | – | – | – |
| `int size()` | Anzahl gespeicherter Ticks. | – | Anzahl | – |
| `int capacity()` | Maximale Anzahl gespeicherter Ticks. | – | Kapazität | – |
| `int pageSize()` | Seitengröße in Bytes. | – | Seitengröße | – |
| `int freePages()` | Anzahl freier Seiten im Off-Heap-Pool. | – | freie Seiten | – |
| `int poolBytes()` | Gesamtgröße des Off-Heap-Pools in Bytes. | – | Bytes | – |
| `int lastSaveCopiedPages()` | Seiten, die beim letzten `save(long, ByteBuffer)` kopiert wurden. | – | kopierte Seiten | – |
| `long pagesCopied()` | Insgesamt kopierte Seiten. | – | Anzahl | – |
| `long pagesShared()` | Insgesamt per Copy-on-Write geteilte Seiten. | – | Anzahl | – |

## `Romanizer`

```text
final class Romanizer
```

Lesespur in lateinischer Schrift für Lernende (`#2767`): Kana nach Hepburn, Hangul Silbe für Silbe nach der Revidierten Romanisierung (ohne Lautangleichung). Wortgrenzen kommen aus den Leerzeichen des Skripts und der Interpunktion; Kanji bleiben stehen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static boolean applies(String text)` | Ob der Text Kana oder Hangul enthält. | `text`: Text | `true`, wenn es etwas zu umschreiben gibt | – |
| `static String romanize(String text)` | Umschreibt Kana und Hangul. | `text`: Dialogzeile | Lesespur; leer, wenn nichts umzuschreiben ist | – |

## `RouteCompletionCalculator`

```text
final class RouteCompletionCalculator
```

Completion of a story as the share of reachable choice edges that were taken (`#2269`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static double percent(Set<TimelineNode.ChoiceEdge> reachable, Set<TimelineNode.ChoiceEdge> visited)` | Discovery percentage with one decimal, rounded down, so 100.0 means nothing is missing. | `reachable`: every reachable choice edge of the project<br>`visited`: edges taken at least once; unknown edges are ignored | 0.0 to 100.0; 100.0 for a project without choices | – |

## `SaveBundleIntegrityScrubber`

```text
final class SaveBundleIntegrityScrubber
```

Checks stored chunk files against their BLAKE3 hashes and restores damaged ones (`#2352`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SaveBundleIntegrityScrubber.Restorer backupFiles()` | The default source: the file next to it with the suffix `.bak`. | – | restorer | – |
| `static SaveBundleIntegrityScrubber.Report scrub(Map<Path, ContentHash> expected, SaveBundleIntegrityScrubber.Restorer restorer)` | Verifies all files. Run from an idle thread. | `expected`: hash per file<br>`restorer`: source of good copies | report | `IOException`: on write errors |

## `SaveBundleIntegrityScrubber.Report`

```text
static final record SaveBundleIntegrityScrubber.Report
```

Result of one pass.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `restored` | `List<Path>` | files repaired |
| `lost` | `List<Path>` | damaged or missing files without a good copy |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(List<Path> restored, List<Path> lost)` | – | `restored`<br>`lost` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<Path> restored()` | – | – | – | – |
| `List<Path> lost()` | – | – | – | – |

## `SaveBundleIntegrityScrubber.Restorer`

```text
static interface SaveBundleIntegrityScrubber.Restorer
```

Source of a good copy, for example the `.bak` file or the cloud.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] fetch(Path file)` | Fetches a copy. | `file`: damaged file | content, or `null` if none is available | `IOException`: on read errors |

## `SaveInspectorDecryptionCli`

```text
final class SaveInspectorDecryptionCli
```

Decrypts a `SealedSaveEnvelope` for bug analysis (`#2287`). Usage: `decrypt --key-file <file> [--format json] <save>`. The key file holds a `RecoveryKeyCode`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `USAGE` | `int` | `64` | Wrong arguments (`EX_USAGE`). |
| `DATA_ERROR` | `int` | `65` | Manipulated or unreadable data (`EX_DATAERR`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int run(String[] args, PrintStream out, PrintStream err)` | Command line without `System.exit`. | `args`: arguments<br>`out`: JSON output<br>`err`: error output | exit code | – |
| `static void main(String[] args)` | Process entry. | `args`: see `run` | – | – |

## `SaveManager`

```text
final class SaveManager
```

Tier 2 save/load manager persisting `SaveSlotData` as atomic GZIP-compressed JSON files (`saves/<slotId>.ksav`) with embedded LWJGL-STB PNG thumbnails and reflective custom `@->{ ... }<<` class serialization via `SaveValueCodec`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SAVE_EXTENSION` | `String` | `".ksav"` | File extension for KAGAYAKI save slot files. |
| `BACKUP_EXTENSION` | `String` | `".bak"` | Backup suffix appended to save slot files when creating safety backups on overwrite. |
| `QUICK_SAVE_SLOT` | `String` | `"quick"` | Reserved slot ID for Quick-Save / Quick-Load. |
| `AUTO_SAVE_PREFIX` | `String` | `"auto_"` | Prefix for rotating Auto-Save slots (`auto_1`..`auto_3`). |
| `DEFAULT_AUTO_SAVE_SLOTS` | `int` | `3` | Number of rotating Auto-Save slots maintained by `autoSave(SaveSlotData)`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveManager(Path savesDir)` | Creates a `SaveManager` targeting `savesDir` with `{@value #DEFAULT_AUTO_SAVE_SLOTS}` rotating auto-save slots. | `savesDir`: directory storing `.ksav` files (must not be `null`) | – |
| `SaveManager(Path savesDir, int autoSaveSlotCount)` | Creates a `SaveManager` targeting `savesDir` with a configurable number of rotating auto-save slots. | `savesDir`: directory storing `.ksav` files (must not be `null`)<br>`autoSaveSlotCount`: number of rotating auto-save slots (`>= 1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encodeRgbaToPng(int width, int height, byte[] rgbaBytes)` | Encodes tightly packed top-to-bottom straight RGBA8 pixel bytes into an in-memory PNG byte array using LWJGL `STBImageWrite#stbi_write_png_to_func` (without temporary files or `java.awt`). | `width`: image width in pixels (`> 0`)<br>`height`: image height in pixels (`> 0`)<br>`rgbaBytes`: tightly packed RGBA8 pixels (`4 * width * height` bytes) | encoded PNG bytes | – |
| `static byte[] encodeRgbaToPng(int width, int height, byte[] rgbaBytes, boolean flipVertically)` | Encodes tightly packed RGBA8 pixel bytes into an in-memory PNG byte array using LWJGL `STBImageWrite#stbi_write_png_to_func`, optionally flipping rows vertically (useful for bottom-up OpenGL pixel buffers). | `width`: image width in pixels (`> 0`)<br>`height`: image height in pixels (`> 0`)<br>`rgbaBytes`: tightly packed RGBA8 pixels (`4 * width * height` bytes)<br>`flipVertically`: `true` to flip image vertically during encoding | encoded PNG bytes | – |
| `static String slotIdForPage(int pageIndex, int slotIndexInPage, int slotsPerPage)` | Computes the canonical 1-based slot identifier for a paginated slot grid (e.g., page `0`, index `0` with `6` slots/page returns `"slot_1"`). | `pageIndex`: 0-based page index (`>= 0`)<br>`slotIndexInPage`: 0-based index within the page (`0 <= idx < slotsPerPage`)<br>`slotsPerPage`: number of slots per page (`> 0`) | canonical slot ID (`"slot_<n>"`) | – |
| `void saveSlot(String slotId, String customName, SaveSlotData data)` | Saves `data` to `savesDir/<slotId>.ksav` atomically, updating slot ID and custom name in the persisted `SaveMetadata`. | `slotId`: target slot identifier (must not be `null` or contain path separators)<br>`customName`: optional custom save name overriding metadata name (may be `null`)<br>`data`: save slot payload (must not be `null`) | – | `IOException`: if serialization or atomic file writing fails |
| `void saveSlot(String slotId, SaveSlotData data)` | Saves `data` to `savesDir/<slotId>.ksav`, preserving any existing custom name in `data.metadata()`. | `slotId`: target slot identifier<br>`data`: save slot payload | – | `IOException`: if writing fails |
| `SaveSlotData loadSlot(String slotId)` | Loads a full `SaveSlotData` snapshot from `savesDir/<slotId>.ksav` using the default context/application classloader. | `slotId`: slot identifier | loaded `SaveSlotData` | `IOException`: if the slot does not exist, is corrupt, or custom class reconstruction fails |
| `SaveSlotData loadSlot(String slotId, ClassLoader optionalUserClassLoader)` | Loads a full `SaveSlotData` snapshot from `savesDir/<slotId>.ksav`, resolving custom `@->{ ... }<<` `VJavaUserTypes` classes via `optionalUserClassLoader`. | `slotId`: slot identifier<br>`optionalUserClassLoader`: optional classloader containing compiled user types (nullable) | loaded `SaveSlotData` | `IOException`: if the slot does not exist, is corrupt, or custom class reconstruction fails |
| `Optional<SaveSlotData.SaveMetadata> readSlotMetadata(String slotId)` | Reads only the `SaveMetadata` header (including PNG thumbnail bytes) for `slotId`, avoiding deserialization of custom variable classes. | `slotId`: slot identifier | metadata if the slot exists, or `Optional#empty()` if missing | `IOException`: if the slot file exists but is corrupt or unreadable |
| `List<SaveSlotData.SavedMod> readSlotActiveMods(String slotId)` | Liest ausschließlich die im Spielstand gespeicherte Mod-Liste ohne Deserialisierung von Benutzerklassen (`#5850`). | `slotId`: Slot-Kennung | gespeicherte Mods (leer, wenn der Slot nicht existiert oder keine Liste enthält) | `IOException`: bei Lesefehlern |
| `List<SaveSlotData.SaveMetadata> listPageSlots(int pageIndex, int slotsPerPage)` | Lists metadata for existing 1-based slots on `pageIndex` (e.g., page `0` with `6` slots checks `slot_1`..`slot_6` in ascending order). | `pageIndex`: 0-based page index (`>= 0`)<br>`slotsPerPage`: number of slots per page (`> 0`) | immutable list of metadata for existing slots on that page | `IOException`: if an existing slot file on that page is corrupt or unreadable |
| `void quickSave(SaveSlotData data)` | Saves to the dedicated Quick-Save slot (`"quick"`). | `data`: save slot payload | – | `IOException`: if saving fails |
| `SaveSlotData quickLoad(ClassLoader optionalUserClassLoader)` | Loads the Quick-Save slot (`"quick"`) using `optionalUserClassLoader`. | `optionalUserClassLoader`: optional classloader for custom user types (nullable) | loaded `SaveSlotData` | `IOException`: if the quick-save does not exist or cannot be loaded |
| `SaveSlotData quickLoad()` | Loads the Quick-Save slot (`"quick"`) using the default classloader. | – | loaded `SaveSlotData` | `IOException`: if the quick-save does not exist or cannot be loaded |
| `String autoSave(SaveSlotData data)` | Saves to rotating Auto-Save slots (`"auto_1"`..`"auto_<count>"`) and returns the chosen slot identifier. | `data`: save slot payload | slot identifier written (e.g., `"auto_1"`) | `IOException`: if saving fails |
| `boolean deleteSlot(String slotId)` | Deletes a save slot file if it exists. | `slotId`: slot identifier | `true` if the slot existed and was deleted, `false` if it did not exist | `IOException`: if deletion fails |
| `boolean slotExists(String slotId)` | Checks whether a save slot file currently exists on disk. | `slotId`: slot identifier | `true` if `savesDir/<slotId>.ksav` exists as a regular file | – |
| `Path getSavesDir()` | Returns the normalized saves directory path. | – | normalized saves directory path | – |
| `int getAutoSaveSlotCount()` | Returns the configured rotating auto-save slot count. | – | configured rotating auto-save slot count | – |

## `SaveMigrationDryRunCli`

```text
final class SaveMigrationDryRunCli
```

Tries the schema migration on a folder of player saves without changing any of them (`#2346`). Command line: `migrate --dry-run <dir>`; the game's `SaveMigrationStep`s are found with `ServiceLoader`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int run(String[] args, SaveMigrationService migration, PrintStream out)` | Command line without `System.exit`. | `args`: see class description<br>`migration`: registered migration steps<br>`out`: report: one line per broken save, then PASS and FAIL counts per schema version | 0 all pass, 1 at least one fails, 2 wrong usage | – |
| `static void main(String[] args)` | Process entry. | `args`: see class description | – | – |

## `SaveMigrationService`

```text
final class SaveMigrationService
```

Orchestrates ordered, validated schema migrations across `SaveMigrationStep`s for `SaveSlotData` snapshots, tracking version and migration trail metadata cleanly.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_BASE_VERSION` | `int` | `1` | Default base version assumed for unversioned `SaveSlotData` snapshots. |
| `VERSION_VARIABLE_KEY` | `String` | `"__saveVersion"` | Variable key storing the integer save schema version inside `SaveSlotData#variables()`. |
| `MIGRATION_TRAIL_KEY` | `String` | `"__migrationTrail"` | Variable key storing the ordered list of executed migration transitions (e.g., `"1->2"`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveMigrationService()` | Creates a `SaveMigrationService` with `DEFAULT_BASE_VERSION`. | – | – |
| `SaveMigrationService(int baseVersion)` | Creates a `SaveMigrationService` with a custom base version for unversioned saves. | `baseVersion`: default schema version when none is explicitly embedded (`>= 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SaveMigrationService registerStep(SaveMigrationStep step)` | Registers a `SaveMigrationStep` into the migration pipeline. | `step`: migration step to register (must not be `null`) | this service for fluent registration | – |
| `SaveMigrationService registerSteps(Collection<? extends SaveMigrationStep> steps)` | Registers all provided `SaveMigrationStep` instances. | `steps`: collection of steps to register (must not be `null`) | this service for fluent registration | – |
| `void validateChain()` | Validates that all registered migration steps form a gap-free contiguous chain. | – | – | `IllegalStateException`: if a gap or discontinuity exists between registered steps |
| `boolean isChainValid()` | Returns whether the currently registered steps form a valid contiguous chain. | – | `true` if valid, `false` if broken | – |
| `int getTargetVersion()` | Returns the latest target version reachable by this migration pipeline. | – | highest `toVersion()` among registered steps, or base version if none are registered | – |
| `List<SaveMigrationStep> getSteps()` | Returns an unmodifiable list of registered steps sorted by `fromVersion()` ascending. | – | immutable sorted list of migration steps | – |
| `int detectVersion(SaveSlotData input)` | Detects the schema version of `input` from `VERSION_VARIABLE_KEY`, numeric `SaveMetadata#gameVersion()`, or falls back to this service's base version. | `input`: save slot snapshot (must not be `null`) | detected save schema version | – |
| `static SaveSlotData withVersion(SaveSlotData input, int version)` | Returns a copy of `input` tagged with `VERSION_VARIABLE_KEY` set to `version`. | `input`: source save slot snapshot (must not be `null`)<br>`version`: schema version (`>= 0`) | updated copy of `SaveSlotData` | – |
| `SaveSlotData migrateToLatest(SaveSlotData input)` | Migrates `input` sequentially through all applicable `SaveMigrationStep`s up to `getTargetVersion()`, recording the updated version and migration trail cleanly without mutating `input`. | `input`: source save slot snapshot (must not be `null`) | migrated `SaveSlotData` at `getTargetVersion()` | `IllegalStateException`: if the migration chain is invalid, `input` has a newer version than `getTargetVersion()`, or no path exists from `input`'s version |

## `SaveMigrationStep`

```text
interface SaveMigrationStep
```

Single deterministic version-to-version migration step transforming a `SaveSlotData` snapshot from `fromVersion()` to `toVersion()`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int fromVersion()` | Returns the source save schema version accepted by this migration step. | – | source version (`>= 0`) | – |
| `int toVersion()` | Returns the target save schema version produced by this migration step. | – | target version (`> fromVersion()`) | – |
| `SaveSlotData migrate(SaveSlotData input)` | Migrates `input` from `fromVersion()` to `toVersion()` without mutating the caller's original state unexpectedly. | `input`: source save slot snapshot | migrated `SaveSlotData` | – |

## `SaveModCompatibility`

```text
final class SaveModCompatibility
```

Vergleicht die im Spielstand gespeicherte Mod-Liste mit den aktuell aktiven Mods (`#5850`). Liefert verständliche Warnungen mit Anzeigenamen; der Spielstand selbst wird nicht verändert. Ohne gespeicherte Mod-Liste (ältere Spielstände) wird nichts geprüft.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> warnings(List<SaveSlotData.SavedMod> saved, List<SaveSlotData.SavedMod> active)` | Prüft fehlende, abweichende und zusätzlich aktive Mods. | `saved`: Mod-Liste aus dem Spielstand<br>`active`: aktuell aktive Mods mit Version und Anzeigename | Warnungen in stabiler Reihenfolge (leer = kompatibel oder keine Liste gespeichert) | – |

## `SaveRecord`

```text
@interface SaveRecord
```

Markiert einen Java-Record als Save-Datentyp (`#2249`). `SchemaRegistryCompiler` erzeugt dafür zur Compile-Zeit einen reflektionsfreien `BinaryCodec`-Adapter `<Name>BinaryCodec` im selben Paket; jede Komponente braucht eine `FieldId`.

## `SaveRepository`

```text
interface SaveRepository
```

Storage SPI interface (without `I`-prefix) encapsulating raw save-slot byte persistence for filesystem, in-memory test, and sandboxed web/portable deployments (`#0571`, `#0587`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `VALID_SLOT_ID` | `Pattern` | – | Validation regex preventing path traversal outside the save root. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String validateSlotId(String slotId)` | Validates a slot identifier, rejecting `null`, blanks, path separators, and `..` traversal sequences (`#0571`). | `slotId`: candidate slot identifier | validated slot identifier | – |
| `void write(String slotId, byte[] bytes)` | Persists encoded save bytes atomically for `slotId`, rotating previous bytes into backup storage when supported. | `slotId`: validated slot identifier<br>`bytes`: encoded payload bytes | – | `IOException`: if persistence fails |
| `Optional<byte[]> read(String slotId)` | Reads primary payload bytes for `slotId`. | `slotId`: validated slot identifier | payload bytes if present | `IOException`: if reading fails |
| `Optional<byte[]> readBackup(String slotId)` | Reads backup (`.bak`) bytes for `slotId` when primary recovery is required. | `slotId`: validated slot identifier | backup payload bytes if present | `IOException`: if reading fails |
| `boolean exists(String slotId)` | Returns whether a primary save payload exists for `slotId`. | `slotId`: validated slot identifier | `true` if the slot exists | `IOException`: if probing storage fails |
| `boolean delete(String slotId)` | Deletes primary (and optionally backup) payload for `slotId`. | `slotId`: validated slot identifier | `true` if an entry was removed | `IOException`: if deletion fails |
| `List<String> listSlotIds()` | Lists all valid stored slot identifiers. | – | list of slot identifiers | `IOException`: if listing storage fails |

## `SaveRepository.FileSaveRepository`

```text
static final class SaveRepository.FileSaveRepository implements SaveRepository
```

Atomic local-disk `SaveRepository` using temp+fsync+atomic move, per-slot write locks (`#0588`), `.bak` rotation, and orphaned `.tmp` cleanup (`#0535`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FileSaveRepository(Path rootDir)` | Creates a `FileSaveRepository` rooted at `rootDir`. | `rootDir`: directory storing `.ksav` and `.bak` files | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int cleanupOrphanedTempFiles(Path savesDir)` | Deletes orphaned `.tmp` fragments in `savesDir` while keeping valid save, JSON, and `.bak` files untouched (`#0535`). | `savesDir`: saves directory to sweep | count of removed orphaned `.tmp` files | `IOException`: if directory iteration fails |
| `void write(String slotId, byte[] bytes)` | – | `slotId`<br>`bytes` | – | `IOException` |
| `Optional<byte[]> read(String slotId)` | – | `slotId` | – | `IOException` |
| `Optional<byte[]> readBackup(String slotId)` | – | `slotId` | – | `IOException` |
| `boolean exists(String slotId)` | – | `slotId` | – | – |
| `boolean delete(String slotId)` | – | `slotId` | – | `IOException` |
| `List<String> listSlotIds()` | – | – | – | `IOException` |

## `SaveRepository.InMemorySaveRepository`

```text
static final class SaveRepository.InMemorySaveRepository implements SaveRepository
```

Pure RAM `SaveRepository` implementation for fast zero-I/O unit tests and sandboxes (`#0587`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InMemorySaveRepository()` | Creates an empty `InMemorySaveRepository`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void write(String slotId, byte[] bytes)` | – | `slotId`<br>`bytes` | – | – |
| `Optional<byte[]> read(String slotId)` | – | `slotId` | – | – |
| `Optional<byte[]> readBackup(String slotId)` | – | `slotId` | – | – |
| `boolean exists(String slotId)` | – | `slotId` | – | – |
| `boolean delete(String slotId)` | – | `slotId` | – | – |
| `List<String> listSlotIds()` | – | – | – | – |

## `SaveRunArchiver`

```text
final class SaveRunArchiver
```

Moves a finished run into a compressed `.varchive` and brings it back on demand (`#2387`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void archive(Path run, Path archive)` | Packs the files of a run and removes the originals once the archive is complete. | `run`: directory with the files of one run, no subdirectories<br>`archive`: target file | – | `IOException`: on file errors |
| `static void restore(Path archive, Path run)` | Unpacks an archive; it stays in place. | `archive`: `.varchive`<br>`run`: target directory | – | `IOException`: on file errors or an entry that is not a plain file name |

## `SaveSizeAnomalyGuard`

```text
final class SaveSizeAnomalyGuard
```

Warns about runaway state growth while there is still memory left (`#2340`).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CODE` | `String` | `"KSTATE042"` | Diagnostic code of the warnings. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveSizeAnomalyGuard(int maxKeys, int maxElements, long maxBytes)` | Creates a guard. | `maxKeys`: allowed number of keys<br>`maxElements`: allowed entries per list or map<br>`maxBytes`: allowed encoded size | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<String> check(Map<String, ?> state, long encodedBytes)` | Checks the state of one save tick. Costs one look per key. | `state`: live state<br>`encodedBytes`: size of the last encoded payload | warnings, empty if within limits | – |

## `SaveSlotBadges`

```text
final class SaveSlotBadges
```

Player badges such as stickers, route icons or a favourite star, stored in the authenticated metadata of a `SealedSaveEnvelope`, so that they travel with the file (`#2391`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encode(Set<String> badges)` | Encodes badges. | `badges`: badge ids without line breaks | metadata bytes | – |
| `static Set<String> peek(byte[] file)` | Reads the badges of a sealed file without the key. Only `SealedSaveEnvelope#open` proves them unchanged. | `file`: sealed save | badge ids | `SealedSaveEnvelope.OpenException`: if the file is damaged |

## `SaveSlotData`

```text
final record SaveSlotData
```

Immutable save-slot model persisted as GZIP-compressed JSON (`.ksav`) by `SaveManager`. Stores slot metadata (including PNG thumbnail bytes), deep variable state, decoupled script execution coordinates/stage snapshot, dialogue history entries, and optional voice playback bookmark offset without importing `de.swfdtf.parser`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `metadata` | `SaveSlotData.SaveMetadata` | save-slot header metadata and optional PNG thumbnail |
| `variables` | `Map<String, Object>` | saved `StateStore` variable map |
| `scriptPosition` | `SaveSlotData.SavedScriptPosition` | saved script execution coordinates and `SceneController.StageSnapshot` |
| `historyEntries` | `List<HistoryLog.HistoryEntry>` | saved dialogue backlog entries |
| `voiceBookmark` | `SaveSlotData.SavedVoiceBookmark` | optional active voice bookmark state (nullable) |
| `activeMods` | `List<SaveSlotData.SavedMod>` | Mods, die beim Speichern aktiv waren (nullable, `#5850`) |
| `journal` | `String` | Notizblock des Spielers als JSON, leer wenn keiner (`#1972`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveSlotData(SaveSlotData.SaveMetadata metadata, Map<String, Object> variables, SaveSlotData.SavedScriptPosition scriptPosition, List<HistoryLog.HistoryEntry> historyEntries, SaveSlotData.SavedVoiceBookmark voiceBookmark)` | Konstruktor ohne Mod-Liste (vor `#5850` gespeicherte Daten). | `metadata`: save-slot header metadata<br>`variables`: saved variable map<br>`scriptPosition`: saved script execution coordinates<br>`historyEntries`: saved dialogue history entries<br>`voiceBookmark`: optional active voice bookmark state (nullable) | – |
| `SaveSlotData(SaveSlotData.SaveMetadata metadata, Map<String, Object> variables, SaveSlotData.SavedScriptPosition scriptPosition, List<HistoryLog.HistoryEntry> historyEntries, SaveSlotData.SavedVoiceBookmark voiceBookmark, List<SaveSlotData.SavedMod> activeMods)` | Snapshot ohne Notizblock. | `metadata`: Kopfdaten<br>`variables`: Spielvariablen<br>`scriptPosition`: Skriptstand<br>`historyEntries`: Verlauf<br>`voiceBookmark`: Sprachaufnahme<br>`activeMods`: aktive Mods | – |
| `SaveSlotData(SaveSlotData.SaveMetadata metadata, Map<String, Object> variables, SaveSlotData.SavedScriptPosition scriptPosition, List<HistoryLog.HistoryEntry> historyEntries)` | Backwards-compatible 4-argument constructor without a voice bookmark. | `metadata`: save-slot header metadata<br>`variables`: saved variable map<br>`scriptPosition`: saved script execution coordinates<br>`historyEntries`: saved dialogue history entries | – |
| `SaveSlotData(SaveSlotData.SaveMetadata metadata, Map<String, Object> variables, SaveSlotData.SavedScriptPosition scriptPosition, List<HistoryLog.HistoryEntry> historyEntries, SaveSlotData.SavedVoiceBookmark voiceBookmark, List<SaveSlotData.SavedMod> activeMods, String journal)` | Defensively normalizes variable, history and mod collections. | `metadata`<br>`variables`<br>`scriptPosition`<br>`historyEntries`<br>`voiceBookmark`<br>`activeMods`<br>`journal` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SaveSlotData withMetadata(SaveSlotData.SaveMetadata updatedMetadata)` | Returns a copy of this save slot with replaced `SaveMetadata`. | `updatedMetadata`: replacement metadata | updated `SaveSlotData` | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SaveSlotData.SaveMetadata metadata()` | – | – | – | – |
| `Map<String, Object> variables()` | – | – | – | – |
| `SaveSlotData.SavedScriptPosition scriptPosition()` | – | – | – | – |
| `List<HistoryLog.HistoryEntry> historyEntries()` | – | – | – | – |
| `SaveSlotData.SavedVoiceBookmark voiceBookmark()` | – | – | – | – |
| `List<SaveSlotData.SavedMod> activeMods()` | – | – | – | – |
| `String journal()` | – | – | – | – |

## `SaveSlotData.SavedMod`

```text
static final record SaveSlotData.SavedMod
```

Mod, der beim Speichern aktiv war (`#5850`). Der Anzeigename steht im Spielstand, damit eine Warnung auch dann einen lesbaren Namen nennen kann, wenn der Mod nicht mehr installiert ist.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | Mod-ID |
| `version` | `String` | Version, z. B. `1.2.0` |
| `name` | `String` | Anzeigename aus dem Manifest |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedMod(String id, String version, String name)` | – | `id`<br>`version`<br>`name` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String version()` | – | – | – | – |
| `String name()` | – | – | – | – |

## `SaveSlotData.SavedScriptPosition`

```text
static final record SaveSlotData.SavedScriptPosition
```

Serializable script execution state descriptor decoupled from `ScriptRuntime`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `currentLabel` | `String` | active script label name |
| `statementIndex` | `int` | active statement index within the current block/label |
| `callStack` | `List<SaveSlotData.SavedStackFrame>` | immutable list of call/block frames |
| `statusName` | `String` | runtime status name (e.g., `"WAITING_DIALOGUE"`) |
| `activeSpeakerId` | `String` | active speaker ID (nullable) |
| `activeSpeakerName` | `String` | resolved active speaker name (nullable) |
| `activeDialogueText` | `String` | active dialogue line text (nullable) |
| `nvlMode` | `boolean` | whether NVL cumulative mode is active |
| `nvlLines` | `List<String>` | accumulated NVL lines |
| `activeVoicePath` | `String` | pending or active voice clip path (nullable) |
| `stageSnapshot` | `SceneController.StageSnapshot` | visual stage snapshot (background and active sprites) |
| `stage3d` | `Stage3DSnapshot` | 3D stage state, `null` in saves without 3D |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedScriptPosition(String currentLabel, int statementIndex, List<SaveSlotData.SavedStackFrame> callStack, String statusName, String activeSpeakerId, String activeSpeakerName, String activeDialogueText, boolean nvlMode, List<String> nvlLines, String activeVoicePath, SceneController.StageSnapshot stageSnapshot)` | Position without 3D stage state. | `currentLabel`: see record component<br>`statementIndex`: see record component<br>`callStack`: see record component<br>`statusName`: see record component<br>`activeSpeakerId`: see record component<br>`activeSpeakerName`: see record component<br>`activeDialogueText`: see record component<br>`nvlMode`: see record component<br>`nvlLines`: see record component<br>`activeVoicePath`: see record component<br>`stageSnapshot`: see record component | – |
| `SavedScriptPosition(String currentLabel, int statementIndex, List<SaveSlotData.SavedStackFrame> callStack, String statusName, String activeSpeakerId, String activeSpeakerName, String activeDialogueText, boolean nvlMode, List<String> nvlLines, String activeVoicePath, SceneController.StageSnapshot stageSnapshot, Stage3DSnapshot stage3d)` | Defensively copies call stack and NVL line lists. | `currentLabel`<br>`statementIndex`<br>`callStack`<br>`statusName`<br>`activeSpeakerId`<br>`activeSpeakerName`<br>`activeDialogueText`<br>`nvlMode`<br>`nvlLines`<br>`activeVoicePath`<br>`stageSnapshot`<br>`stage3d` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String currentLabel()` | – | – | – | – |
| `int statementIndex()` | – | – | – | – |
| `List<SaveSlotData.SavedStackFrame> callStack()` | – | – | – | – |
| `String statusName()` | – | – | – | – |
| `String activeSpeakerId()` | – | – | – | – |
| `String activeSpeakerName()` | – | – | – | – |
| `String activeDialogueText()` | – | – | – | – |
| `boolean nvlMode()` | – | – | – | – |
| `List<String> nvlLines()` | – | – | – | – |
| `String activeVoicePath()` | – | – | – | – |
| `SceneController.StageSnapshot stageSnapshot()` | – | – | – | – |
| `Stage3DSnapshot stage3d()` | – | – | – | – |

## `SaveSlotData.SavedStackFrame`

```text
static final record SaveSlotData.SavedStackFrame
```

Serializable call-stack or nested-block frame descriptor decoupled from AST statement objects.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `labelName` | `String` | enclosing label name |
| `statementIndex` | `int` | resume statement index within that label/block |
| `isCallBoundary` | `boolean` | `true` for subroutine `call` frames, `false` for nested blocks |
| `block` | `Integer` | welcher Kind-Block der Blockanweisung betreten wurde (`null` bei Aufrufen und alten Spielständen) |
| `loopRemaining` | `Integer` | restliche `repeat`-Durchläufe (`null` ohne Schleife) |
| `loopIterations` | `Integer` | bisherige Schleifendurchläufe (`null` ohne Schleife) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedStackFrame(String labelName, int statementIndex, boolean isCallBoundary)` | Frame ohne Block- und Schleifenangaben. | `labelName`: enclosing label name<br>`statementIndex`: resume statement index<br>`isCallBoundary`: whether this is a `call` frame | – |
| `SavedStackFrame(String labelName, int statementIndex, boolean isCallBoundary, Integer block, Integer loopRemaining, Integer loopIterations)` | – | `labelName`<br>`statementIndex`<br>`isCallBoundary`<br>`block`<br>`loopRemaining`<br>`loopIterations` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String labelName()` | – | – | – | – |
| `int statementIndex()` | – | – | – | – |
| `boolean isCallBoundary()` | – | – | – | – |
| `Integer block()` | – | – | – | – |
| `Integer loopRemaining()` | – | – | – | – |
| `Integer loopIterations()` | – | – | – | – |

## `SaveSlotData.SavedVoiceBookmark`

```text
static final record SaveSlotData.SavedVoiceBookmark
```

Serializable active voice playback bookmark stored in a save slot for monologue resume.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `assetPath` | `String` | voice audio asset path |
| `offsetSeconds` | `double` | playback offset in seconds (`>= 0`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SavedVoiceBookmark(String assetPath, double offsetSeconds)` | Normalizes non-finite or negative offsets cleanly. | `assetPath`<br>`offsetSeconds` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String assetPath()` | – | – | – | – |
| `double offsetSeconds()` | – | – | – | – |

## `SaveSlotData.SaveMetadata`

```text
static final record SaveSlotData.SaveMetadata
```

Lightweight save-slot header metadata stored alongside the full state so save/load grids can render previews and PNG thumbnails without deserializing full game state or custom classes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `slotId` | `String` | canonical slot identifier (e.g., `"slot_1"`, `"quick"`, `"auto_1"`) |
| `customName` | `String` | player-defined or auto-generated slot title (nullable) |
| `savedAt` | `Instant` | UTC timestamp when saved |
| `currentLabel` | `String` | active `.vjava` label at save time (nullable) |
| `dialoguePreview` | `String` | snippet of current dialogue or scene description (nullable) |
| `playtimeSeconds` | `double` | accumulated session playtime in seconds |
| `gameVersion` | `String` | game version string from project metadata |
| `thumbnailWidth` | `int` | PNG thumbnail width in pixels (`0` if absent) |
| `thumbnailHeight` | `int` | PNG thumbnail height in pixels (`0` if absent) |
| `thumbnailPng` | `byte[]` | encoded PNG bytes (defensively copied; empty array if absent) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveMetadata(String slotId, String customName, Instant savedAt, String currentLabel, String dialoguePreview, double playtimeSeconds, String gameVersion, int thumbnailWidth, int thumbnailHeight, byte[] thumbnailPng)` | Defensively copies thumbnail PNG bytes. | `slotId`<br>`customName`<br>`savedAt`<br>`currentLabel`<br>`dialoguePreview`<br>`playtimeSeconds`<br>`gameVersion`<br>`thumbnailWidth`<br>`thumbnailHeight`<br>`thumbnailPng` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] thumbnailPng()` | Returns a defensive copy of the encoded PNG thumbnail bytes. | – | copy of PNG thumbnail bytes | – |
| `boolean equals(Object obj)` | – | `obj` | – | – |
| `int hashCode()` | – | – | – | – |
| `final String toString()` | – | – | – | – |
| `String slotId()` | – | – | – | – |
| `String customName()` | – | – | – | – |
| `Instant savedAt()` | – | – | – | – |
| `String currentLabel()` | – | – | – | – |
| `String dialoguePreview()` | – | – | – | – |
| `double playtimeSeconds()` | – | – | – | – |
| `String gameVersion()` | – | – | – | – |
| `int thumbnailWidth()` | – | – | – | – |
| `int thumbnailHeight()` | – | – | – | – |

## `SaveSlotQueryService`

```text
final class SaveSlotQueryService
```

Query, search, sorting, and tagging service built on top of `SaveManager`. Safely scans `.ksav` files in `SaveManager#getSavesDir()` and loads them via `SaveManager#loadSlot(String)`, skipping corrupt or concurrently removed slot files.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveSlotQueryService(SaveManager saveManager)` | Creates a query service backed by `saveManager`. | `saveManager`: save manager instance (must not be `null`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addTag(String slotId, String tag)` | Associates a tag with `slotId`. | `slotId`: save slot identifier (must not be `null` or blank)<br>`tag`: tag label (must not be `null` or blank) | – | – |
| `void removeTag(String slotId, String tag)` | Removes a tag from `slotId` if present. | `slotId`: save slot identifier (must not be `null` or blank)<br>`tag`: tag label to remove (must not be `null` or blank) | – | – |
| `Set<String> getTags(String slotId)` | Returns an unmodifiable set of tags associated with `slotId`. | `slotId`: save slot identifier (must not be `null` or blank) | immutable set of tags (empty if none exist) | – |
| `List<SaveSlotData> search(String query)` | Searches all available save slots case-insensitively across slot ID, script label, caption/title/dialogue preview, and assigned tags. | `query`: search query string (must not be `null`; blank returns all slots newest-first) | unmodifiable list of matching `SaveSlotData` sorted newest-first | – |
| `List<SaveSlotData> filterByTag(String tag)` | Returns all available save slots carrying `tag` (case-insensitive match), sorted newest-first. | `tag`: tag name to filter by (must not be `null`) | unmodifiable list of matching `SaveSlotData` | – |
| `List<SaveSlotData> filterByLabel(String currentLabel)` | Returns all available save slots whose active script label equals `currentLabel`, sorted newest-first. | `currentLabel`: script label name (must not be `null`) | unmodifiable list of matching `SaveSlotData` | – |
| `List<SaveSlotData> listSortedByNewest()` | Lists all safely loadable save slots ordered from newest to oldest `savedAt` timestamp. | – | unmodifiable list of `SaveSlotData` sorted newest-first | – |
| `List<SaveSlotData> listSortedByPlaytime()` | Lists all safely loadable save slots ordered by accumulated playtime descending. | – | unmodifiable list of `SaveSlotData` sorted by playtime descending | – |
| `Optional<SaveSlotData> findLatestSlot()` | Returns the most recently saved slot if at least one valid slot exists. | – | newest `SaveSlotData` wrapped in `Optional`, or `Optional#empty()` if none exist | – |

## `SaveSlotStressFuzzCli`

```text
final class SaveSlotStressFuzzCli
```

Feeds damaged save images to `KStateV2Codec`; only `CorruptSaveHeaderException` may come out (`#2394`). Command line: `[inputs] [seed]`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] damage(byte[] valid, Random random)` | Damages one image. Half of the results get valid checksums again, so that the parser itself is reached. | `valid`: intact image<br>`random`: source | damaged copy | – |
| `static int run(String[] args, PrintStream out)` | Command line without `System.exit`. | `args`: number of inputs and seed, both optional<br>`out`: report | 0 if only controlled exceptions occurred, else 1 | – |
| `static void main(String[] args)` | Process entry. | `args`: see `run` | – | – |

## `SaveValueCodec`

```text
final class SaveValueCodec
```

Type-preserving JSON codec for KAGAYAKI persistence and save slots. Cleanly encodes and decodes primitives, boxed numbers (preserving exact Java types such as `Integer` vs `Long` vs `Float` vs `Double`), `String`, `Enum`, `List`, `RevertableList`, `Map`, `RevertableMap`, `Set`, primitive/object arrays, `Transform2D`, `ColorMatrix4f`, `Rect2f`, and arbitrary custom Java objects (including `@->{ ... }<<` `VJavaUserTypes` classes) via reflective `__vjavaClass` serialization and constructor/field reconstruction.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `KEY_VJAVA_CLASS` | `String` | `"__vjavaClass"` | JSON discriminator field for custom Java and `VJavaUserTypes` classes. |
| `KEY_FIELDS` | `String` | `"fields"` | JSON payload field holding serialized reflective object fields. |
| `KEY_KTYPE` | `String` | `"__ktype"` | JSON discriminator field for strongly typed built-in wrappers, arrays, and collections. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void registerProjectType(Class<?> type, SaveValueCodec.ProjectTypes types)` | Meldet eine Projektklasse an. | `type`: Klasse<br>`types`: Zustaendiger | – | – |
| `static ClassLoader projectLoader(ClassLoader parent, SaveValueCodec.ProjectTypes types)` | Klassenlader fuer `decode`, der Projektobjekte wiederherstellen kann. | `parent`: Klassenlader fuer alles andere<br>`types`: Projektklassen | Klassenlader | – |
| `static boolean isProjectValue(Object value)` | Ob der Wert zu einer angemeldeten Projektklasse gehoert. | `value`: Wert | ob Projektobjekt | – |
| `static Gson createGson(boolean prettyPrinting)` | Creates a configured `Gson` instance with lossless adapters for `Instant`, `byte[]` (Base64), `ColorMatrix4f`, and `Transform2D` (including `NaN` alignments). | `prettyPrinting`: `true` for indented JSON, `false` for compact JSON | configured `Gson` instance | – |
| `static JsonElement encode(Object value)` | Encodes an arbitrary Java value into a type-preserving `JsonElement`. | `value`: source value (may be `null`) | encoded `JsonElement` | – |
| `static JsonObject encodeMap(Map<String, ?> map)` | Encodes a string-keyed variable map into a `JsonObject`. | `map`: source map (must not be `null`) | encoded `JsonObject` | – |
| `static Object decode(JsonElement element, ClassLoader optionalUserClassLoader)` | Decodes a `JsonElement` produced by `encode(Object)` back into Java objects, resolving custom `__vjavaClass` types with `optionalUserClassLoader`. | `element`: JSON element (may be `null`)<br>`optionalUserClassLoader`: optional classloader holding compiled `VJavaUserTypes` (nullable) | decoded Java value | – |
| `static Map<String, Object> decodeMap(JsonObject obj, ClassLoader optionalUserClassLoader)` | Decodes a top-level `JsonObject` variable map encoded via `encodeMap(Map)`. | `obj`: source JSON object (nullable)<br>`optionalUserClassLoader`: optional user classloader (nullable) | mutable `LinkedHashMap` of decoded variables | – |

## `SaveValueCodec.ProjectTypes`

```text
static interface SaveValueCodec.ProjectTypes
```

Klassen eines Projekts (`.java`-Dateien). Sie werden nicht per Reflexion serialisiert und nur ueber den Klassenlader wiederhergestellt, der genau diese Klassen kennt; die Namensliste oben bleibt unveraendert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String typeName(Class<?> type)` | Name, unter dem `type` gespeichert wird. | `type`: Klasse eines Werts | Binaername oder `null`, wenn die Klasse nicht zum Projekt gehoert | – |
| `Map<String, Object> saveState(Object value)` | Zustand eines Projektobjekts. | `value`: Objekt | Feldname und Wert | – |
| `Object restore(String typeName, Map<String, Object> state)` | Baut ein Objekt wieder auf. | `typeName`: gespeicherter Name<br>`state`: Feldname und Wert | neues Objekt | – |
| `Object restoreEnum(String typeName, String constant)` | Enum-Konstante des Projekts. | `typeName`: gespeicherter Name<br>`constant`: Konstantenname | Konstante | – |
| `Object copy(Object value)` | Kopie fuer einen Rollback-Punkt. | `value`: Projektobjekt | Kopie | – |
| `boolean sameState(Object a, Object b)` | Ob zwei Projektobjekte denselben gespeicherten Zustand haben. | `a`: erstes<br>`b`: zweites | ob gleich | – |

## `SaveWorkflowServices`

```text
final class SaveWorkflowServices
```

High-level save integrity, portable \`.vsave\` packaging, cloud-sync merging, multi-profile isolation, quick-save rings, trash/undo recovery, telemetry, and migration batch validation services (`#0520`–`#0595`, excluding P3 `#0530`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String formatWasdArenaBadge(String arenaLabel, float x, float y)` | Formats descriptive WASD arena save metadata subtitles showing current coordinates (`#1003`). | `arenaLabel`: optional arena label (nullable)<br>`x`: player X coordinate<br>`y`: player Y coordinate | formatted save badge string | – |

## `SaveWorkflowServices.CloudSyncAndProfileManager`

```text
static final class SaveWorkflowServices.CloudSyncAndProfileManager
```

Multi-profile isolation, OS save root resolution, cloud-sync persistent conflict resolution, New-Game+, label compatibility fallback, content-hash read tracking, episode import, codex timeline, chapter stats JSON, opt-in telemetry, and bonus scene unlocks (`#0527`, `#0528`, `#0529`, `#0531`, `#0536`, `#0548`, `#0558`, `#0564`, `#0565`, `#0574`, `#0585`, `#0591`, `#0593`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CloudSyncAndProfileManager()` | Creates a `CloudSyncAndProfileManager`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Path resolveProfileDirectory(Path baseSavesDir, String profileId)` | Resolves isolated per-player save directory `<baseSavesDir>/<profile>/` (`#0529`). | `baseSavesDir`: root saves directory<br>`profileId`: player profile identifier | normalized profile save directory path | – |
| `static Path resolvePlatformSaveDirectory(String appName, boolean portableMode, Path installDir, boolean installDirWritable, Path userHome, String osName)` | Resolves OS-appropriate save directory falling back from portable `installDir/saves` to user home AppData / Application Support / XDG when read-only (`#0536`). | `appName`: application folder name<br>`portableMode`: whether portable mode is preferred when writable<br>`installDir`: installation directory<br>`installDirWritable`: whether `installDir` is writable<br>`userHome`: user home path<br>`osName`: target OS name (`System.getProperty("os.name")`) | resolved save directory path | – |
| `static SaveWorkflowServices.CloudSyncAndProfileManager.CloudMergeResult mergePersistentSnapshots(SaveWorkflowServices.CloudSyncAndProfileManager.PersistentMergeInput local, SaveWorkflowServices.CloudSyncAndProfileManager.PersistentMergeInput remote)` | Resolves cloud-sync conflict via union merge of persistent unlocks and newest-wins for save slot (`#0531`). | `local`: local device persistent state<br>`remote`: remote cloud persistent state | conflict-free `CloudMergeResult` | – |
| `static void resetRunKeepPersistent(StateStore runStore, PersistentAccess persistent, Set<String> carryOverKeys)` | Resets run-local variables cleanly for New-Game+ while preserving carried-over keys and keeping cross-save `PersistentAccess` meta-data completely intact (`#0528`). | `runStore`: active run state store<br>`persistent`: persistent meta store<br>`carryOverKeys`: variable keys retained into New-Game+ | – | – |
| `static SaveWorkflowServices.CloudSyncAndProfileManager.LabelResolution resolveLabelCompatibility(String savedLabel, String chapterStartFallback, Set<String> availableLabels, Map<String, String> renameAliases)` | Resolves a saved label safely against renamed aliases or chapter fallback (`#0527`). | `savedLabel`: label recorded in save<br>`chapterStartFallback`: fallback chapter start label<br>`availableLabels`: valid labels in current script build<br>`renameAliases`: map of deprecated label name to new label name | `LabelResolution` without throwing on missing label | – |
| `static String computeContentLineId(String label, String sentenceText)` | Generates a content-hash line ID invariant to line insertions above in a label (`#0548`). | `label`: enclosing label name<br>`sentenceText`: dialogue sentence text | deterministic content-hash read identifier | – |
| `static boolean shouldStopSkipAtLine(PreferencesState prefs, PersistentAccess persistent, String contentLineId)` | Evaluates whether skip mode should stop at `contentLineId` (`#0564`). | `prefs`: player preferences<br>`persistent`: persistent read-line store<br>`contentLineId`: current line ID | `true` when skip must stop because line is unread and skipUnread is disabled | – |
| `static Map<String, Object> importPreviousEpisodeSave(SaveRepository previousRepo, String slotId, Set<String> allowedExportKeys, StateStore targetStore)` | Imports allowlisted state variables from a completed prior episode save (`#0558`). | `previousRepo`: prior episode save repository<br>`slotId`: source slot ID<br>`allowedExportKeys`: allowlisted keys permitted to transfer<br>`targetStore`: target episode state store | map of imported key/value pairs | `IOException`: if slot does not exist or cannot be decoded |
| `static double calculateDiscoveryPercent(Set<String> visitedLabels, Set<String> allStoryLabels)` | Computes overall chapter discovery percentage in `[0.0, 100.0]` (`#0574`). | `visitedLabels`: visited story labels<br>`allStoryLabels`: all story labels in project | percentage from `0.0` to `100.0` | – |
| `static String exportChapterStatsJson(Map<String, Double> chapterDurationsSec, Set<String> visitedLabels, Set<String> allStoryLabels)` | Exports chapter duration and discovery analytics as stable JSON (`#0591`). | `chapterDurationsSec`: elapsed seconds per chapter<br>`visitedLabels`: visited story labels<br>`allStoryLabels`: all story labels | formatted UTF-8 JSON report | – |

## `SaveWorkflowServices.CloudSyncAndProfileManager.BetaDecisionTelemetry`

```text
static final class SaveWorkflowServices.CloudSyncAndProfileManager.BetaDecisionTelemetry
```

Opt-in local-only betatest decision telemetry collecting zero network requests (`#0585`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BetaDecisionTelemetry()` | Creates a `BetaDecisionTelemetry` instance with opt-in disabled by default. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setOptInEnabled(boolean optInEnabled)` | Enables or disables local anonymous decision logging. | `optInEnabled`: `true` only after explicit player consent | – | – |
| `boolean isOptInEnabled()` | Returns whether telemetry opt-in is enabled. | – | `true` when enabled | – |
| `void recordDecision(String label, String option)` | Records a decision step locally only when opted in. | `label`: choice menu label<br>`option`: chosen option index or caption | – | – |
| `String exportLocalJson()` | Exports locally collected choice sequence as UTF-8 JSON without making any network calls. | – | local telemetry JSON string | – |

## `SaveWorkflowServices.CloudSyncAndProfileManager.BonusSceneUnlockRegistry`

```text
static final class SaveWorkflowServices.CloudSyncAndProfileManager.BonusSceneUnlockRegistry
```

Unlocks and queries post-ending bonus scenes persistently across runs (`#0593`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BonusSceneUnlockRegistry(PersistentAccess persistentAccess)` | Creates a `BonusSceneUnlockRegistry` backed by `persistentAccess`. | `persistentAccess`: persistent storage | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void unlockBonusScene(String bonusSceneId)` | Persistently unlocks `bonusSceneId`. | `bonusSceneId`: bonus scene identifier | – | – |
| `boolean isBonusSceneUnlocked(String bonusSceneId)` | Returns whether `bonusSceneId` was unlocked across any prior run. | `bonusSceneId`: bonus scene identifier | `true` if unlocked | – |

## `SaveWorkflowServices.CloudSyncAndProfileManager.CloudMergeResult`

```text
static final record SaveWorkflowServices.CloudSyncAndProfileManager.CloudMergeResult
```

Result of merging two conflicting device/cloud states (`#0531`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mergedReadLines` | `Set<String>` | union of read lines |
| `mergedEndings` | `Set<String>` | union of endings |
| `mergedCgs` | `Set<String>` | union of CGs |
| `mergedTracks` | `Set<String>` | union of music tracks |
| `mergedAchievements` | `Set<String>` | union of achievements |
| `winningLatestSlot` | `Optional<SaveSlotData>` | newer save slot by timestamp (remote wins on exact tie) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CloudMergeResult(Set<String> mergedReadLines, Set<String> mergedEndings, Set<String> mergedCgs, Set<String> mergedTracks, Set<String> mergedAchievements, Optional<SaveSlotData> winningLatestSlot)` | – | `mergedReadLines`<br>`mergedEndings`<br>`mergedCgs`<br>`mergedTracks`<br>`mergedAchievements`<br>`winningLatestSlot` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Set<String> mergedReadLines()` | – | – | – | – |
| `Set<String> mergedEndings()` | – | – | – | – |
| `Set<String> mergedCgs()` | – | – | – | – |
| `Set<String> mergedTracks()` | – | – | – | – |
| `Set<String> mergedAchievements()` | – | – | – | – |
| `Optional<SaveSlotData> winningLatestSlot()` | – | – | – | – |

## `SaveWorkflowServices.CloudSyncAndProfileManager.CodexUnlockRecord`

```text
static final record SaveWorkflowServices.CloudSyncAndProfileManager.CodexUnlockRecord
```

Codex glossary unlock event entry (`#0565`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entryId` | `String` | codex entry ID |
| `chapterId` | `String` | chapter/label where unlocked |
| `unlockedAt` | `Instant` | UTC unlock timestamp |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CodexUnlockRecord(String entryId, String chapterId, Instant unlockedAt)` | – | `entryId`<br>`chapterId`<br>`unlockedAt` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String entryId()` | – | – | – | – |
| `String chapterId()` | – | – | – | – |
| `Instant unlockedAt()` | – | – | – | – |

## `SaveWorkflowServices.CloudSyncAndProfileManager.CodexUnlockTimeline`

```text
static final class SaveWorkflowServices.CloudSyncAndProfileManager.CodexUnlockTimeline
```

Tracks codex unlock chronology and chapter provenance (`#0565`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CodexUnlockTimeline()` | Creates an empty `CodexUnlockTimeline`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void recordUnlock(String entryId, String chapterId, Instant unlockedAt)` | Records unlock if not already present in timeline. | `entryId`: codex entry ID<br>`chapterId`: chapter where unlocked<br>`unlockedAt`: UTC timestamp | – | – |
| `List<SaveWorkflowServices.CloudSyncAndProfileManager.CodexUnlockRecord> listChronological()` | Returns timeline records sorted chronologically. | – | immutable chronological list | – |
| `List<SaveWorkflowServices.CloudSyncAndProfileManager.CodexUnlockRecord> listAlphabetical()` | Returns timeline records sorted alphabetically by entry ID. | – | immutable alphabetical list | – |

## `SaveWorkflowServices.CloudSyncAndProfileManager.LabelResolution`

```text
static final record SaveWorkflowServices.CloudSyncAndProfileManager.LabelResolution
```

Outcome of resolving a possibly renamed or removed label on save load (`#0527`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `targetLabel` | `String` | resolved valid target label |
| `usedFallback` | `boolean` | `true` if fallback alias or chapter start was selected |
| `notice` | `String` | optional player-facing notice message |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LabelResolution(String targetLabel, boolean usedFallback, String notice)` | – | `targetLabel`<br>`usedFallback`<br>`notice` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String targetLabel()` | – | – | – | – |
| `boolean usedFallback()` | – | – | – | – |
| `String notice()` | – | – | – | – |

## `SaveWorkflowServices.CloudSyncAndProfileManager.PersistentMergeInput`

```text
static final record SaveWorkflowServices.CloudSyncAndProfileManager.PersistentMergeInput
```

Snapshot payload used during cloud-sync merge (`#0531`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `updatedAt` | `Instant` | UTC modification timestamp |
| `readLines` | `Set<String>` | unlocked read line IDs |
| `endings` | `Set<String>` | unlocked endings |
| `cgs` | `Set<String>` | unlocked gallery CG IDs |
| `tracks` | `Set<String>` | unlocked music track IDs |
| `achievements` | `Set<String>` | unlocked achievement IDs |
| `latestSlot` | `Optional<SaveSlotData>` | newest save slot metadata/payload (optional) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PersistentMergeInput(Instant updatedAt, Set<String> readLines, Set<String> endings, Set<String> cgs, Set<String> tracks, Set<String> achievements, Optional<SaveSlotData> latestSlot)` | Defensively copies sets. | `updatedAt`<br>`readLines`<br>`endings`<br>`cgs`<br>`tracks`<br>`achievements`<br>`latestSlot` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Instant updatedAt()` | – | – | – | – |
| `Set<String> readLines()` | – | – | – | – |
| `Set<String> endings()` | – | – | – | – |
| `Set<String> cgs()` | – | – | – | – |
| `Set<String> tracks()` | – | – | – | – |
| `Set<String> achievements()` | – | – | – | – |
| `Optional<SaveSlotData> latestSlot()` | – | – | – | – |

## `SaveWorkflowServices.SaveIntegrityAndCodec`

```text
static final class SaveWorkflowServices.SaveIntegrityAndCodec
```

Save integrity signing/verification, GZIP/UTF-8 auto-detection, \`.vsave\` transport packaging, persistent auto-repair, and reflective snapshot diffing (`#0520`, `#0521`, `#0534`, `#0556`, `#0562`, `#0569`, `#0583`, `#0589`, `#0592`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveIntegrityAndCodec()` | Creates a `SaveIntegrityAndCodec`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String computeHmacSha256Hex(byte[] payload, byte[] secret)` | Computes lowercase hex HMAC-SHA256 for `payload` using `secret`. | `payload`: payload bytes<br>`secret`: HMAC key bytes | 64-character hex digest | – |
| `static String wrapSignedJson(String utf8Json, String secret)` | Wraps raw UTF-8 JSON inside an integrity envelope containing an HMAC-SHA256 signature (`#0520`). | `utf8Json`: valid JSON string<br>`secret`: integrity secret passphrase | signed JSON envelope string | – |
| `static String verifyAndUnwrapSignedJson(String signedEnvelope, String secret)` | Validates JSON structural completeness and HMAC-SHA256 signature, rejecting truncated or tampered save payloads before object deserialization (`#0520`). | `signedEnvelope`: signed JSON string<br>`secret`: expected integrity secret | verified inner JSON string | `IOException`: if JSON is truncated, malformed, or HMAC verification fails |
| `static JsonElement validateNonTruncatedJson(String rawJson)` | Validates that JSON text parses completely and is not truncated. | `rawJson`: candidate JSON text | parsed root `JsonElement` | – |
| `static byte[] encodeJsonPayload(Object value, boolean compressGzip, boolean prettyPrint)` | Serializes an arbitrary object/JSON payload to UTF-8 bytes, optionally pretty-printed (`#0569`) and GZIP-compressed (`#0534`, `#0592`). | `value`: object or already-built `JsonElement`<br>`compressGzip`: `true` to GZIP-compress bytes<br>`prettyPrint`: `true` for readable indented JSON | UTF-8 JSON bytes or GZIP bytes | `IOException`: if GZIP compression fails |
| `static String decodeAutoDetectGzipOrJson(byte[] rawBytes)` | Auto-detects GZIP magic header (`0x1F 0x8B`) vs plain UTF-8 JSON object (`0x7B`) and decodes cleanly into a UTF-8 JSON string (`#0534`, `#0592`). | `rawBytes`: raw save bytes | decoded UTF-8 JSON string | `IOException`: if bytes are empty, truncated, or neither valid GZIP nor valid JSON |
| `static byte[] exportVsavePackage(SaveSlotData slot, String projectId)` | Exports a `SaveSlotData` into a portable `.vsave` ZIP bundle including embedded PNG thumbnail and `projectId` manifest (`#0521`). | `slot`: save slot snapshot<br>`projectId`: originating project ID | portable `.vsave` ZIP bytes | `IOException`: if ZIP packaging fails |
| `static SaveWorkflowServices.SaveIntegrityAndCodec.ImportedVsaveResult importVsavePackage(byte[] vsaveBytes, String expectedProjectId, SaveRepository repository, String targetSlotId)` | Validates `expectedProjectId` compatibility and imports a portable `.vsave` ZIP bundle into `repository` under `targetSlotId` (`#0521`). | `vsaveBytes`: portable `.vsave` archive bytes<br>`expectedProjectId`: target project ID that must match the manifest<br>`repository`: target save repository (nullable to decode without writing)<br>`targetSlotId`: target slot ID when importing into `repository` | imported `ImportedVsaveResult` | `IOException`: if package is corrupt or project IDs mismatch |
| `static SaveWorkflowServices.SaveIntegrityAndCodec.PersistentRepairReport repairPersistentJsonIfCorrupt(Path persistentJsonFile)` | Checks `persistentJsonFile`; if empty or syntactically corrupt, moves it to `<name>.corrupt` and recreates a clean JSON file with warning (`#0562`). | `persistentJsonFile`: path to persistent JSON file | `PersistentRepairReport` | `IOException`: if filesystem operations fail |
| `static String resolveSafeShowPosition(String transformName, Set<String> validTransforms)` | Resolves old removed/unknown transform names safely to `"center"` (`#0556`). | `transformName`: saved transform name (nullable)<br>`validTransforms`: known valid transform names | valid transform name or `"center"` | – |
| `static List<String> previewMissingMods(Collection<String> requiredMods, Set<String> installedMods)` | Returns sorted list of mod/plugin IDs required by a save that are missing locally (`#0583`). | `requiredMods`: required mod IDs recorded in save<br>`installedMods`: currently installed mod IDs | immutable sorted list of missing mod IDs | – |
| `static Optional<String> diffSnapshots(Object expected, Object actual)` | Compares two snapshots recursively and returns the first differing field path and values if unequal (`#0589`). | `expected`: expected snapshot object<br>`actual`: actual snapshot object | descriptive mismatch message if unequal, or `Optional#empty()` when identical | – |
| `static void assertSnapshotsEqual(Object expected, Object actual)` | Assertion helper failing with the exact differing field path when snapshots diverge (`#0589`). | `expected`: expected snapshot object<br>`actual`: actual snapshot object | – | `AssertionError`: if any field differs |
| `static String encodeSealedSecret(String secretId, String value)` | Encodes a signed obfuscated secret token deterministically without external keys (`#0557`). | `secretId`: secret identifier<br>`value`: secret value | portable signed token | – |
| `static Optional<Map.Entry<String, String>> decodeSealedSecret(String token)` | Verifies and decodes a sealed secret token created by `encodeSealedSecret` (`#0557`). | `token`: signed sealed token | `Map.entry(secretId, value)` if valid | – |

## `SaveWorkflowServices.SaveIntegrityAndCodec.ImportedVsaveResult`

```text
static final record SaveWorkflowServices.SaveIntegrityAndCodec.ImportedVsaveResult
```

Result returned by `importVsavePackage`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `slotData` | `SaveSlotData` | imported `SaveSlotData` |
| `projectId` | `String` | embedded project identifier from the package manifest |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ImportedVsaveResult(SaveSlotData slotData, String projectId)` | – | `slotData`<br>`projectId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `SaveSlotData slotData()` | – | – | – | – |
| `String projectId()` | – | – | – | – |

## `SaveWorkflowServices.SaveIntegrityAndCodec.PersistentRepairReport`

```text
static final record SaveWorkflowServices.SaveIntegrityAndCodec.PersistentRepairReport
```

Report returned by persistent file auto-repair (`#0562`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `repaired` | `boolean` | `true` if corrupt/empty file was repaired |
| `backupPath` | `Optional<Path>` | path to `.corrupt` backup if created (nullable) |
| `warningMessage` | `String` | diagnostic user-facing warning message |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PersistentRepairReport(boolean repaired, Optional<Path> backupPath, String warningMessage)` | – | `repaired`<br>`backupPath`<br>`warningMessage` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean repaired()` | – | – | – | – |
| `Optional<Path> backupPath()` | – | – | – | – |
| `String warningMessage()` | – | – | – | – |

## `SaveWorkflowServices.SaveWorkflowController`

```text
static final class SaveWorkflowServices.SaveWorkflowController
```

Save/load UX workflow controller handling async background saving, timed-choice/hook preconditions, quick-save ring buffers, pre-choice slots, quit autosaves, trash undo recovery, clock-driven indicators, deterministic PRNG seeds, batch checkpoint QA, and default-variable documentation (`#0526`, `#0537`–`#0542`, `#0545`–`#0547`, `#0561`, `#0563`, `#0567`, `#0568`, `#0570`, `#0572`, `#0575`, `#0576`, `#0579`, `#0580`, `#0586`, `#0588`, `#0590`, `#0594`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveWorkflowController(SaveRepository repository, Clock clock)` | Creates a synchronous `SaveWorkflowController` using `Runnable::run`. | `repository`: backing save repository<br>`clock`: injected clock for deterministic testing (`#0567`) | – |
| `SaveWorkflowController(SaveRepository repository, Clock clock, Executor ioExecutor)` | Creates a `SaveWorkflowController` with configurable async I/O executor (`#0546`). | `repository`: backing save repository<br>`clock`: injected clock<br>`ioExecutor`: background executor for non-blocking disk/storage writes | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setSavePrecondition(BooleanSupplier precondition, Supplier<String> denyReason)` | Configures a custom save precondition hook (e.g. disabling save during real-time minigames) (`#0539`). | `precondition`: supplier returning `true` when saving is permitted<br>`denyReason`: supplier returning explanation shown when denied | – | – |
| `void setAllowSaveInTimedChoice(boolean allowSaveInTimedChoice)` | Sets whether saving is allowed while a timed `menu` choice is active (`#0575`). | `allowSaveInTimedChoice`: `true` to allow saving during timed choices | – | – |
| `SaveWorkflowServices.SaveWorkflowController.SaveOutcome saveSlot(String slotId, SaveSlotData snapshot, boolean inTimedChoice, boolean studioCheatUsed)` | Saves an immutable snapshot to `slotId`, checking preconditions, timed-choice rules, developer taint marking (`#0545`), per-slot write lock (`#0588`), and async dispatch (`#0546`), while activating the non-blocking 0.8 s save indicator (`#0579`). | `slotId`: target slot ID<br>`snapshot`: immutable save slot snapshot<br>`inTimedChoice`: whether a timed `menu` choice is active<br>`studioCheatUsed`: whether studio warp/cheats were used in this run | `SaveOutcome` | – |
| `SaveWorkflowServices.SaveWorkflowController.SaveOutcome quickSaveRing(SaveSlotData snapshot)` | Saves into a rotating 3-slot quick-save ring (`quick-1..quick-3`) where `quick-1` is always the newest snapshot (`#0538`). | `snapshot`: current state snapshot | completed `SaveOutcome` for `quick-1` | `IOException`: if ring rotation fails |
| `Optional<SaveSlotData> quickLoadLatest()` | Loads the latest quick-save slot (`quick-1`) (`#0538`). | – | loaded `SaveSlotData` if present | `IOException`: if decoding fails |
| `SaveWorkflowServices.SaveWorkflowController.SaveOutcome savePreChoice(SaveSlotData snapshot)` | Saves automatic branch backup slot `last_choice` right before presenting choices (`#0590`). | `snapshot`: current pre-choice snapshot | `SaveOutcome` | – |
| `SaveWorkflowServices.SaveWorkflowController.SaveOutcome autosaveOnQuit(PreferencesState prefs, SaveSlotData snapshot)` | Executes automatic save on normal quit when `PreferencesState#isAutosaveOnQuit()` is true (`#0526`). | `prefs`: user preferences<br>`snapshot`: closing state snapshot | `SaveOutcome` | – |
| `SaveSlotData updateSlotNote(String slotId, String noteText)` | Updates the custom player note on an existing save slot without modifying state (`#0541`). | `slotId`: existing slot ID<br>`noteText`: updated player note | updated `SaveSlotData` | `IOException`: if slot missing or write fails |
| `boolean deleteSlot(String slotId, boolean confirmed)` | Deletes `slotId` into the session trash bin when `confirmed == true` (`#0542`, `#0568`). | `slotId`: target slot ID<br>`confirmed`: whether deletion was explicitly confirmed | `true` if deleted and placed in undo trash | `IOException`: if storage error occurs |
| `Optional<String> undoLastDelete()` | Restores the most recently deleted save slot (including thumbnail and metadata) (`#0542`). | – | restored slot ID if trash had an entry | `IOException`: if write fails |
| `boolean isSaveIndicatorVisible()` | Returns whether non-blocking \`"Speichert…"\` HUD badge is visible at current clock instant (`#0579`). | – | `true` within 0.8 s after last save | – |
| `static boolean shouldConfirmBeforeLoad(boolean inActiveGameplay, boolean hasUnsavedProgress)` | Returns whether loading requires a confirmation dialog to protect unsaved progress (`#0547`). | `inActiveGameplay`: `false` on main menu, `true` during gameplay<br>`hasUnsavedProgress`: `true` if unstored steps exist since last save | `true` when prompt should be shown | – |
| `static boolean shouldConfirmBeforeNewGame(boolean hasUnsavedProgress)` | Returns whether starting a New Game requires a confirmation reminder (`#0572`). | `hasUnsavedProgress`: `true` when current run has unsaved steps | `true` when reminder prompt should be shown | – |
| `List<SaveSlotData.SaveMetadata> listMetadataPage(String chapterFilter, String sortMode, int pageIndex, int pageSize)` | Lists paginated metadata filtered by optional chapter label and sorted by `sortMode` (`"LAST_SAVED"` or `"SLOT_NUMBER"`) (`#0561`, `#0580`, `#0594`). | `chapterFilter`: optional label/chapter filter (null or blank means all chapters)<br>`sortMode`: sort mode (`"LAST_SAVED"` or `"SLOT_NUMBER"`)<br>`pageIndex`: 0-based page index<br>`pageSize`: items per page (clamped `[6, 100]`) | immutable list of matching `SaveMetadata` | `IOException`: if repository inspection fails |
| `List<SaveWorkflowServices.SaveWorkflowController.BatchCheckpointResult> batchValidateCheckpoints(List<String> slotIds, SaveMigrationService migrationService, int targetVersion)` | Loads and migrates a list of QA checkpoints sequentially, producing PASS/FAIL reports (`#0570`). | `slotIds`: checkpoint slot IDs to test<br>`migrationService`: configured migration service<br>`targetVersion`: target save schema version | list of `BatchCheckpointResult` | – |
| `static String exportDefaultVariablesMarkdown(List<SaveWorkflowServices.SaveWorkflowController.DefaultVariableDoc> declarations)` | Exports markdown table documenting project `default` variables for co-authors (`#0576`). | `declarations`: declared default variable docs | formatted Markdown table string | – |
| `static double nextDeterministicRandom(StateStore store)` | Stores/restores deterministic PRNG seed in `StateStore` to keep RNG reproducible across QuickSave/QuickLoad (`#0540`). | `store`: state store | next deterministic random double in `[0, 1)` with updated seed saved | – |
| `static SaveSlotData syncVoiceBookmark(SaveSlotData slot, SaveSlotData.SavedVoiceBookmark bookmark, boolean trackEnded)` | Synchronizes active voice bookmark metadata into save state and clears on track end (`#0586`). | `slot`: current save slot<br>`bookmark`: active bookmark or `null` to clear<br>`trackEnded`: whether the voice clip finished playing | updated `SaveSlotData` | – |
| `Optional<SaveSlotData> loadSlot(String slotId)` | Loads and decodes `slotId` cleanly from `SaveRepository`. | `slotId`: validated slot ID | decoded `SaveSlotData` if present | `IOException`: if file cannot be decoded |

## `SaveWorkflowServices.SaveWorkflowController.BatchCheckpointResult`

```text
static final record SaveWorkflowServices.SaveWorkflowController.BatchCheckpointResult
```

Single-slot report entry from QA batch checkpoint validation (`#0570`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `slotId` | `String` | slot identifier |
| `passed` | `boolean` | `true` when load + migration succeeded |
| `sourceVersion` | `int` | original schema version |
| `targetVersion` | `int` | migrated schema version |
| `migrationTrail` | `List<String>` | applied migration steps |
| `errorMessage` | `String` | error description when `passed == false` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BatchCheckpointResult(String slotId, boolean passed, int sourceVersion, int targetVersion, List<String> migrationTrail, String errorMessage)` | Defensively copies migration trail. | `slotId`<br>`passed`<br>`sourceVersion`<br>`targetVersion`<br>`migrationTrail`<br>`errorMessage` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String slotId()` | – | – | – | – |
| `boolean passed()` | – | – | – | – |
| `int sourceVersion()` | – | – | – | – |
| `int targetVersion()` | – | – | – | – |
| `List<String> migrationTrail()` | – | – | – | – |
| `String errorMessage()` | – | – | – | – |

## `SaveWorkflowServices.SaveWorkflowController.DefaultVariableDoc`

```text
static final record SaveWorkflowServices.SaveWorkflowController.DefaultVariableDoc
```

Variable documentation metadata extracted from project `default` declarations (`#0576`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | variable name |
| `typeName` | `String` | declared/inferred type name |
| `defaultValue` | `String` | initial default value literal |
| `description` | `String` | author note |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DefaultVariableDoc(String name, String typeName, String defaultValue, String description)` | – | `name`<br>`typeName`<br>`defaultValue`<br>`description` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String typeName()` | – | – | – | – |
| `String defaultValue()` | – | – | – | – |
| `String description()` | – | – | – | – |

## `SaveWorkflowServices.SaveWorkflowController.PlaytimeAccumulator`

```text
static final class SaveWorkflowServices.SaveWorkflowController.PlaytimeAccumulator
```

Active session playtime accumulator continuing accurately across save/load timestamps (`#0537`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlaytimeAccumulator(Clock clock)` | Creates a `PlaytimeAccumulator` driven by `clock`. | `clock`: injected clock source | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void resumeFromSave(double loadedPlaytimeSeconds)` | Resumes playtime counting from `loadedPlaytimeSeconds` saved in a loaded slot. | `loadedPlaytimeSeconds`: accumulated playtime seconds from save metadata | – | – |
| `double getTotalPlaytimeSeconds()` | Returns total accumulated active playtime in seconds. | – | total playtime seconds | – |

## `SaveWorkflowServices.SaveWorkflowController.SaveOutcome`

```text
static final record SaveWorkflowServices.SaveWorkflowController.SaveOutcome
```

Result of attempting a save operation through precondition checks (`#0539`, `#0575`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `saved` | `boolean` | `true` if save succeeded or was dispatched |
| `slotId` | `String` | target slot identifier |
| `message` | `String` | toast / denial reason message |
| `writeFuture` | `CompletableFuture<Void>` | completion future for async disk flush (`#0546`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SaveOutcome(boolean saved, String slotId, String message, CompletableFuture<Void> writeFuture)` | – | `saved`<br>`slotId`<br>`message`<br>`writeFuture` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean saved()` | – | – | – | – |
| `String slotId()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `CompletableFuture<Void> writeFuture()` | – | – | – | – |

## `SaveWorkflowServices.SessionResetCoordinator`

```text
static final class SaveWorkflowServices.SessionResetCoordinator
```

Resets active session variables, WASD motion controllers, and audio state cleanly when returning to the title screen so repeated runs behave identically (`#1012`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SessionResetCoordinator()` | Creates a `SessionResetCoordinator`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void resetToTitle(StateStore store, Runnable clearMotionAndAudio)` | Clears transient campaign state and runs optional subsystem cleanup (`#1012`). | `store`: campaign state store (must not be `null`)<br>`clearMotionAndAudio`: optional motion/tween/audio reset hook (nullable) | – | – |

## `SchemaBackwardCompatGenerator`

```text
final class SchemaBackwardCompatGenerator
```

Writes a `SaveMigrationStep` skeleton from two schema snapshots (`#2357`); only fields whose type changed get a TODO. Command line: `<old.schema> <new.schema> <fromVersion> <toVersion> <outDir>`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String generate(SchemaEvolutionValidator.Snapshot before, SchemaEvolutionValidator.Snapshot after, int fromVersion, int toVersion)` | Builds the source file. | `before`: old schema<br>`after`: new schema<br>`fromVersion`: source version<br>`toVersion`: target version | Java source of the class `className` | – |
| `static String className(SchemaEvolutionValidator.Snapshot after, int fromVersion, int toVersion)` | Name of the generated class. | `after`: new schema<br>`fromVersion`: source version<br>`toVersion`: target version | simple class name | – |
| `static int run(String[] args, PrintStream out, PrintStream err)` | Command line without `System.exit`. | `args`: see class description<br>`out`: normal output<br>`err`: error output | 0 done, 1 error, 2 wrong usage | – |
| `static void main(String[] args)` | Process entry. | `args`: see `run` | – | – |

## `SchemaCanonicalFingerprint`

```text
final class SchemaCanonicalFingerprint
```

SHA-256 over field id, type and nullability of a `SaveRecord`, independent of layout, comments, methods and declaration order (`#2347`). For annotation processors, because `FieldId` is gone at run time. Primitive components are not nullable, all others are.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String of(TypeElement record)` | Fingerprint of a record as seen by the compiler. | `record`: annotated record | 64 hex digits | `IllegalArgumentException`: if a component has no or a duplicate field id |

## `SchemaDocMarkdownPublisher`

```text
final class SchemaDocMarkdownPublisher
```

Markdown reference of `SaveRecord` types for modding wikis: field ids, types and default values, sorted by name and id (`#2390`). For annotation processors, like `SchemaCanonicalFingerprint`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String render(String version, Collection<? extends TypeElement> records)` | Renders the reference. | `version`: version of the game or mod API<br>`records`: annotated records | Markdown | – |

## `SchemaEvolutionValidator`

```text
final class SchemaEvolutionValidator
```

Build-Prüfung der Schema-Evolution von `SaveRecord`-Typen gegen historische Snapshots (`#2250`). Gradle-Task `verifySaveSchema` ruft `main(String[])` auf; Exit-Code `1` bei Verstößen bricht den Build ab. Gefunden werden `@SaveRecord`-Records über ihre Klassendateien (die Annotation hat `CLASS`-Retention, daher Konstantenpool-Suche nach `Lde/swfdtf/state/SaveRecord;`); die Felder liefern die Record-Komponenten (`Optional<…>` = optional, sonst Pflichtfeld). Snapshots (`<FQCN>[.<Suffix>].schema`) nennen Record, `Compatibility` und Felder; jeder Snapshot eines Records wird geprüft. Regeln: (1) Ein im Snapshot vorhandenes Pflichtfeld darf nur mit `DeprecatedField`-Fallback entfernt werden (in jedem Modus — ältere Leser bzw. Spielstände verlören es sonst still); (2) ein neues Pflichtfeld bricht `Compatibility#BACKWARD` und `Compatibility#FULL` (alte Spielstände haben es nicht); (3) Typänderungen sind immer unzulässig; (4) ein `@DeprecatedField` für ein noch vorhandenes Feld ist widersprüchlich.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SchemaEvolutionValidator.Snapshot snapshotOf(Class<?> recordType, SchemaEvolutionValidator.Compatibility compatibility)` | Erzeugt den aktuellen Snapshot eines Records. | `recordType`: Record-Klasse<br>`compatibility`: Modus | Snapshot | – |
| `static List<String> validate(SchemaEvolutionValidator.Snapshot historic, Class<?> recordType)` | Prüft einen Record gegen einen historischen Snapshot. | `historic`: Snapshot<br>`recordType`: aktueller Record | Verstöße (leer = kompatibel) | – |
| `static List<String> discover(Path classesDir)` | Findet alle `@SaveRecord`-Klassen eines Klassenverzeichnisses. | `classesDir`: Klassenverzeichnis | voll qualifizierte Klassennamen (sortiert) | `IOException`: bei E/A-Fehlern |
| `static int run(String[] args, PrintStream out, PrintStream err)` | Führt die Prüfung aus. Argumente: `--snapshots <dir>`, beliebig viele `--classes <dir>` (Suche nach `@SaveRecord`) und/oder `--record <FQCN>`, optional `--update` (Snapshots `<FQCN>.schema` neu schreiben statt prüfen). | `args`: Argumente<br>`out`: Ausgabe<br>`err`: Fehlerausgabe | `0` kompatibel, `1` Verstöße, `2` Aufruf-/Ladefehler | – |
| `static void main(String[] args)` | Einstieg für den Gradle-Task `verifySaveSchema`; beendet die JVM bei Verstößen mit Exit-Code `1`. | `args`: siehe `run(String[], PrintStream, PrintStream)` | – | – |

## `SchemaEvolutionValidator.Compatibility`

```text
static final enum SchemaEvolutionValidator.Compatibility
```

Kompatibilitätsmodus eines Snapshots.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `BACKWARD` | Neuer Code liest alte Spielstände. |
| `FORWARD` | Alter Code liest neue Spielstände. |
| `FULL` | Beides. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SchemaEvolutionValidator.Compatibility[] values()` | – | – | – | – |
| `static SchemaEvolutionValidator.Compatibility valueOf(String name)` | – | `name` | – | – |

## `SchemaEvolutionValidator.FieldSpec`

```text
static final record SchemaEvolutionValidator.FieldSpec
```

Feld eines Schemas.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `type` | `String` | generischer Java-Typ |
| `required` | `boolean` | Pflichtfeld |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FieldSpec(String name, String type, boolean required)` | – | `name`<br>`type`<br>`required` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `String type()` | – | – | – | – |
| `boolean required()` | – | – | – | – |

## `SchemaEvolutionValidator.Snapshot`

```text
static final record SchemaEvolutionValidator.Snapshot
```

Schema-Snapshot.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `recordName` | `String` | voll qualifizierter Record-Name |
| `compatibility` | `SchemaEvolutionValidator.Compatibility` | Modus |
| `fields` | `List<SchemaEvolutionValidator.FieldSpec>` | Felder in Deklarationsreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snapshot(String recordName, SchemaEvolutionValidator.Compatibility compatibility, List<SchemaEvolutionValidator.FieldSpec> fields)` | Kopiert die Felder. | `recordName`<br>`compatibility`<br>`fields` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SchemaEvolutionValidator.Snapshot parse(String text)` | Parst die Textform (`record`, `compatibility`, `field <name> <typ> required\|optional`). | `text`: Text | Snapshot | `IllegalArgumentException`: bei Syntaxfehlern |
| `String format()` | Liefert die Textform. | – | Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String recordName()` | – | – | – | – |
| `SchemaEvolutionValidator.Compatibility compatibility()` | – | – | – | – |
| `List<SchemaEvolutionValidator.FieldSpec> fields()` | – | – | – | – |

## `SchemaMigrationChain`

```text
final class SchemaMigrationChain
```

Picks the shortest path over registered migration steps and applies it in memory (`#2303`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SchemaMigrationChain()` | Creates an empty chain. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SchemaMigrationChain register(int from, int to, UnaryOperator<Map<String, Object>> transform)` | Registers a step. | `from`: source version<br>`to`: target version, greater than `from`<br>`transform`: rewrites the fields; untouched fields stay | this chain | – |
| `List<Integer> path(int from, int to)` | Versions passed on the shortest way. | `from`: version of the save<br>`to`: wanted version | versions including both ends | – |
| `Map<String, Object> migrate(Map<String, Object> fields, int from, int to)` | Migrates a save. | `fields`: fields of the save; not modified<br>`from`: version of the save<br>`to`: wanted version | migrated fields | – |

## `SchemaMigrationFuzzHarness`

```text
final class SchemaMigrationFuzzHarness
```

Generates random but valid old saves, including missing optional fields, and runs them through the migration chain to the newest schema (`#2318`). Field types: int, long, boolean, String.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> run(SchemaMigrationChain chain, SortedMap<Integer, SchemaEvolutionValidator.Snapshot> schemas, int saves, long seed)` | Fuzzes every version below the newest. | `chain`: migrations<br>`schemas`: schema per version<br>`saves`: number of generated saves<br>`seed`: seed | one line per broken save, empty if all migrate cleanly | – |

## `SchemaRegistryCompiler`

```text
final class SchemaRegistryCompiler extends AbstractProcessor
```

Annotation-Prozessor (`#2249`): erzeugt zur Compile-Zeit für jeden `SaveRecord`-Record einen reflektionsfreien `BinaryCodec`-Adapter `<Name>BinaryCodec` (Singleton `INSTANCE`) im selben Paket. Der Adapter ruft Accessoren und den kanonischen Konstruktor direkt auf – kein `java.lang.reflect`, kein `ObjectInputStream`, keine `MethodHandle`s; GraalVM Native Image braucht daher keine Reflection-Konfiguration. Zum Abschluss schreibt der Prozessor eine leere `{@value #REFLECT_CONFIG_RESOURCE}` und den Index `{@value #INDEX_RESOURCE}` (`Record=Codec` je Zeile). Unterstützte Komponententypen: alle Primitive, `String`, `byte[]` und andere `@SaveRecord`-Records. Aktivierung: `javac -processor de.swfdtf.state.SchemaRegistryCompiler`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SAVE_RECORD_ANNOTATION` | `String` | `"de.swfdtf.state.SaveRecord"` | Voll qualifizierter Name von `SaveRecord`. |
| `REFLECT_CONFIG_RESOURCE` | `String` | `"META-INF/native-image/de.swfdtf/save-records/reflect-config.json"` | Native-Image-Reflection-Konfiguration (immer leeres Array). |
| `INDEX_RESOURCE` | `String` | `"META-INF/kagayaki/save-records.idx"` | Index der erzeugten Codecs. |
| `CODEC_SUFFIX` | `String` | `"BinaryCodec"` | Suffix der erzeugten Codec-Klassen. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SchemaRegistryCompiler()` | Erzeugt den Prozessor (Aufruf durch `javac`). | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SourceVersion getSupportedSourceVersion()` | – | – | – | – |
| `boolean process(Set<? extends TypeElement> annotations, RoundEnvironment roundEnv)` | – | `annotations`<br>`roundEnv` | – | – |
| `static String codecSimpleName(String qualifiedRecordName, String packageName)` | Name der Codec-Klasse eines Records ohne Paket (verschachtelte Records: `Outer_InnerBinaryCodec`). | `qualifiedRecordName`: voll qualifizierter Record-Name<br>`packageName`: Paketname (`""` für das Standardpaket) | einfacher Klassenname des Codecs | – |

## `SchemaRegistryDiffLinter`

```text
final class SchemaRegistryDiffLinter extends AbstractProcessor
```

Build check of `SaveRecord` classes against a ledger of all field ids ever released (`#2307`). Option `-Akagayaki.schemaLedger=<file>` with one line `<record> <id> <type>` per field, and `<record> <id> removed <type>` for a field that was dropped on purpose. `KSCHEMA001` duplicate id, `KSCHEMA002` type of a field changed, `KSCHEMA003` removed id used again with another type, `KSCHEMA004` field gone without a `removed` line, `KSCHEMA005` ledger unreadable.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SchemaRegistryDiffLinter()` | Creates the processor. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean process(Set<? extends TypeElement> annotations, RoundEnvironment round)` | – | `annotations`<br>`round` | – | – |
| `static List<String> compare(String record, Map<Integer, String> fields, List<String> ledger)` | Compares one record with the ledger. | `record`: qualified record name<br>`fields`: type by field id as compiled now<br>`ledger`: ledger lines | problems | – |
| `Set<String> getSupportedAnnotationTypes()` | – | – | – | – |
| `Set<String> getSupportedOptions()` | – | – | – | – |
| `SourceVersion getSupportedSourceVersion()` | – | – | – | – |

## `ScriptContinuation`

```text
final record ScriptContinuation
```

Serialisierbare Coroutine-Continuations für Save/Load &amp; Rollback (`#1038`). Ein AST- und interpreterunabhängiger Schnappschuss aller laufenden `async`-Skripte eines Schedulers: je Coroutine Funktionsname, Zustand, Instruktionszeiger (Index des nächsten Ops der State-Machine), nächste Quellzeile, lokale Slots sowie die Warte-Beziehungen (`waiter`/`child`) — zusammen der gesamte asynchrone Ausführungsstack. Der Schnappschuss ist binär (`toBytes()`, Format `KCNT1`) und als JSON (`toJson()`) kodierbar; beide Formate sind verlustfrei (Gleitkommazahlen als rohe IEEE-754-Bits). Erlaubte Slot-Werte: `null`, `Boolean`, `Long`, `Double`, `String`, `UNIT`, `AdtValue` (Records/Enum-Varianten) und `CoroutineRef` (Verweis auf eine Coroutine desselben Schnappschusses). Erzeugt und angewendet wird der Schnappschuss im Paket `de.swfdtf.parser` (`CoroutineScheduler.capture()/restore(...)`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tick` | `long` | Tick-Zähler des Schedulers |
| `coroutines` | `List<ScriptContinuation.CoroutineState>` | alle erreichbaren Coroutines (IDs = Listenindex) |
| `active` | `List<Integer>` | IDs der registrierten Coroutines in Scheduler-Reihenfolge |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAGIC` | `int` | `1262702164` | Magic des Binärformats (`"KCNT"`). |
| `VERSION` | `int` | `1` | Formatversion. |
| `UNIT` | `Object` | – | Platzhalter für den vJava-Wert `Unit`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScriptContinuation(long tick, List<ScriptContinuation.CoroutineState> coroutines, List<Integer> active)` | Kopiert die Listen. | `tick`: Tick<br>`coroutines`: Coroutines<br>`active`: aktive IDs | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] toBytes()` | Kodiert den Schnappschuss binär (`KCNT1`, Big Endian). | – | Bytes | – |
| `static ScriptContinuation fromBytes(byte[] data)` | Dekodiert einen binären Schnappschuss. | `data`: Bytes aus `toBytes()` | Schnappschuss | `IllegalArgumentException`: bei falschem Format |
| `String toJson()` | Kodiert den Schnappschuss als JSON (Gleitkommazahlen zusätzlich als rohe Bits, verlustfrei). | – | JSON-Text | – |
| `static ScriptContinuation fromJson(String json)` | Dekodiert einen JSON-Schnappschuss. | `json`: JSON aus `toJson()` | Schnappschuss | `IllegalArgumentException`: bei falschem Format |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long tick()` | – | – | – | – |
| `List<ScriptContinuation.CoroutineState> coroutines()` | – | – | – | – |
| `List<Integer> active()` | – | – | – | – |

## `ScriptContinuation.AdtValue`

```text
static final record ScriptContinuation.AdtValue
```

Interpreterunabhängiger Record/Enum-Wert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `kind` | `String` | Art (z. B. `RECORD`, `ENUM_VARIANT`) |
| `typeName` | `String` | Typname |
| `ctorName` | `String` | Konstruktor-/Variantenname |
| `fieldNames` | `List<String>` | Feldnamen |
| `values` | `List<Object>` | Feldwerte (gleiche Regeln wie Slots) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AdtValue(String kind, String typeName, String ctorName, List<String> fieldNames, List<Object> values)` | Validiert den Wert. | `kind`: Art<br>`typeName`: Typ<br>`ctorName`: Konstruktor<br>`fieldNames`: Felder<br>`values`: Werte | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String kind()` | – | – | – | – |
| `String typeName()` | – | – | – | – |
| `String ctorName()` | – | – | – | – |
| `List<String> fieldNames()` | – | – | – | – |
| `List<Object> values()` | – | – | – | – |

## `ScriptContinuation.CoroutineRef`

```text
static final record ScriptContinuation.CoroutineRef
```

Verweis auf eine Coroutine desselben Schnappschusses.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Coroutine-ID (Index in `ScriptContinuation#coroutines()`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CoroutineRef(int id)` | – | `id` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |

## `ScriptContinuation.CoroutineState`

```text
static final record ScriptContinuation.CoroutineState
```

Zustand einer Coroutine.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `function` | `String` | qualifizierter Funktionsname (`modul::name`) |
| `state` | `int` | Zustandscode der State-Machine (interpreterdefiniert) |
| `programCounter` | `int` | Index des nächsten Ops |
| `line` | `int` | Quellzeile des nächsten Ops (`0` = unbekannt) |
| `sleepRemaining` | `double` | verbleibende Schlafzeit in Sekunden |
| `awaitPending` | `boolean` | `true`, wenn das Ergebnis eines `await` beim Fortsetzen zu speichern ist |
| `waiterId` | `int` | ID der auf diese Coroutine wartenden Coroutine oder `-1` |
| `childId` | `int` | ID der erwarteten Kind-Coroutine oder `-1` |
| `registered` | `boolean` | beim Scheduler registriert |
| `result` | `Object` | Rückgabewert (nur bei beendeten Coroutines) |
| `slots` | `List<Object>` | lokale Slots des Frames |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CoroutineState(String function, int state, int programCounter, int line, double sleepRemaining, boolean awaitPending, int waiterId, int childId, boolean registered, Object result, List<Object> slots)` | Validiert und kopiert die Slots (`null`-Werte erlaubt). | `function`: Funktion<br>`state`: Zustand<br>`programCounter`: Programmzähler<br>`line`: Zeile<br>`sleepRemaining`: Schlafzeit<br>`awaitPending`: wartendes Await-Ergebnis<br>`waiterId`: Wartender<br>`childId`: Kind<br>`registered`: registriert<br>`result`: Ergebnis<br>`slots`: Slots | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String function()` | – | – | – | – |
| `int state()` | – | – | – | – |
| `int programCounter()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `double sleepRemaining()` | – | – | – | – |
| `boolean awaitPending()` | – | – | – | – |
| `int waiterId()` | – | – | – | – |
| `int childId()` | – | – | – | – |
| `boolean registered()` | – | – | – | – |
| `Object result()` | – | – | – | – |
| `List<Object> slots()` | – | – | – | – |

## `SealedSaveEnvelope`

```text
final class SealedSaveEnvelope
```

Encrypted save with a readable, authenticated metadata preamble (`#2283`) and precise failure codes (`#2284`). Layout: magic, key id, length of the `CrossSaveCipher` envelope, CRC32C of these twelve bytes, then the envelope. The metadata is the envelope header: readable without key, covered by the AEAD tag.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] seal(int keyId, byte[] key, byte[] metadata, byte[] payload)` | Encrypts a save. | `keyId`: id of the key<br>`key`: secret<br>`metadata`: readable metadata<br>`payload`: secret content | file bytes | – |
| `static byte[] peekMetadata(byte[] file)` | Reads the metadata without a key. It is only trustworthy after `open`. | `file`: file bytes | metadata | `SealedSaveEnvelope.OpenException`<br>`OpenException`: if the preamble or length is damaged |
| `static CrossSaveCipher.Opened open(byte[] file, int keyId, byte[] key)` | Decrypts a save. | `file`: file bytes<br>`keyId`: id of the given key<br>`key`: secret | metadata and payload | `SealedSaveEnvelope.OpenException`<br>`OpenException`: with the failure code |

## `SealedSaveEnvelope.Failure`

```text
static final enum SealedSaveEnvelope.Failure
```

Why a save could not be opened.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HEADER_CORRUPT` | Preamble damaged or foreign. |
| `AEAD_TAG_MISMATCH` | Content or metadata changed. |
| `TRUNCATED_STREAM` | File ends early. |
| `WRONG_KEY_ID` | Sealed with another key. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SealedSaveEnvelope.Failure[] values()` | – | – | – | – |
| `static SealedSaveEnvelope.Failure valueOf(String name)` | – | `name` | – | – |

## `SealedSaveEnvelope.OpenException`

```text
static final class SealedSaveEnvelope.OpenException extends Exception
```

Failure with its code.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SealedSaveEnvelope.Failure failure()` | The code. | – | failure | – |

## `SeasonalEventTimeLockFlag`

```text
final class SeasonalEventTimeLockFlag
```

Unlocks a timed bonus only from a server-signed token; the local clock is never read (`#2367`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SeasonalEventTimeLockFlag.Token sign(PrivateKey key, String eventId, Instant opens, Instant closes, Instant serverTime)` | Server side: issues a token. | `key`: server key<br>`eventId`: event<br>`opens`: start<br>`closes`: end<br>`serverTime`: now on the server | signed token | `InvalidKeyException`: for a foreign key type |
| `static boolean unlocked(PublicKey serverKey, String eventId, SeasonalEventTimeLockFlag.Token token)` | Game side. | `serverKey`: trusted key<br>`eventId`: event the scene belongs to<br>`token`: stored token, may be `null` | `true` if the token is genuine and was issued inside its window | – |

## `SeasonalEventTimeLockFlag.Token`

```text
static final record SeasonalEventTimeLockFlag.Token
```

Server statement.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `eventId` | `String` | event |
| `opens` | `Instant` | start of the window |
| `closes` | `Instant` | end of the window |
| `serverTime` | `Instant` | server time when signing |
| `signature` | `byte[]` | Ed25519 over the other fields |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Token(String eventId, Instant opens, Instant closes, Instant serverTime, byte[] signature)` | – | `eventId`<br>`opens`<br>`closes`<br>`serverTime`<br>`signature` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String eventId()` | – | – | – | – |
| `Instant opens()` | – | – | – | – |
| `Instant closes()` | – | – | – | – |
| `Instant serverTime()` | – | – | – | – |
| `byte[] signature()` | – | – | – | – |

## `SegmentDirectoryContainer`

```text
final class SegmentDirectoryContainer
```

Save file made of typed segments with a directory at a fixed place at the end (`#2305`). Each segment has its own SHA-256, so it can be verified alone, and damage to an optional segment does not cost the save (`#2308`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] write(Map<String, byte[]> segments)` | Builds a file. | `segments`: four-letter type to payload, for example `STAT` | file bytes: payloads, directory, entry count, magic | – |
| `static SegmentDirectoryContainer open(byte[] data)` | Reads the directory without touching the payloads. | `data`: file bytes | container | `IllegalArgumentException`: if the directory is missing or inconsistent |
| `Optional<byte[]> segment(String type)` | Reads one verified segment. | `type`: four-letter type | payload, empty if the segment is missing or damaged | – |
| `byte[] thumbnail()` | The thumbnail for the save list (`#2308`). | – | `THMB` segment, or a grey placeholder image if it is missing or damaged | – |
| `byte[] require(String type)` | Reads a segment the game cannot do without. | `type`: four-letter type | payload | `IllegalStateException`: if it is missing or damaged |

## `SegmentedAeadStream`

```text
final class SegmentedAeadStream
```

Segmentierte AEAD-Verschlüsselung großer Save-Streams (`#2242`, STREAM-Konstruktion). Der Klartext wird in 64-KiB-Chunks zerlegt. Jeder Chunk erhält einen eigenen Schlüssel (`HKDF-SHA256(Master, Stream-Salt, "KAGAYAKI/segaead/v1" | Index)`, Rekeying je Chunk) und wird mit ChaCha20-Poly1305 versiegelt; das AAD enthält den fortlaufenden Chunk-Index (64 Bit) und das Last-Chunk-Flag. Vertauschte, fehlende oder abgeschnittene Chunks scheitern daher beim ersten betroffenen Chunk mit `StreamTamperException`, bevor dessen Klartext ausgeliefert wird. Format: `"KSEG" | Version 1 | 32-Byte-Salt | Chunk*`; jeder Chunk ist `Klartextlänge + 16` Bytes, alle außer dem letzten haben exakt 64 KiB Klartext; der letzte darf leer sein.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CHUNK_SIZE` | `int` | `65536` | Klartextgröße eines Chunks. |
| `TAG_LENGTH` | `int` | `16` | Länge des Poly1305-Tags. |
| `HEADER_LENGTH` | `int` | `37` | Länge des Stream-Headers. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OutputStream encrypting(OutputStream sink, byte[] masterKey)` | Öffnet einen verschlüsselnden Stream; `OutputStream#close()` schreibt den letzten Chunk. | `sink`: Ziel (wird beim Schließen mitgeschlossen)<br>`masterKey`: 32-Byte-Schlüssel | verschlüsselnder Stream | `IOException`: beim Schreiben des Headers |
| `static InputStream decrypting(InputStream source, byte[] masterKey)` | Öffnet einen entschlüsselnden Stream. | `source`: Quelle (wird beim Schließen mitgeschlossen)<br>`masterKey`: 32-Byte-Schlüssel | entschlüsselnder Stream; Lesefehler durch Manipulation als `StreamTamperException` | – |

## `SelectiveSlotSyncFilter`

```text
final class SelectiveSlotSyncFilter
```

Decides which save slots may be synced: no developer-tainted, ephemeral or glob-excluded ones (`#2281`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SelectiveSlotSyncFilter(List<String> excludeGlobs)` | Creates a filter. | `excludeGlobs`: patterns on the slot id with `*` and `?`, for example `debug-*` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean mayUpload(String slotId, Map<String, ?> variables)` | Tests a slot. | `slotId`: slot id<br>`variables`: slot variables | `true` if the slot may be uploaded | – |

## `SessionState`

```text
final class SessionState
```

Tier 1 transient runtime session state (never written directly to save files as-is). Tracks the current play session start timestamp, accumulated active playtime in seconds, active save slot identifier, most recent auto-save timestamp, and transient boolean flags.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SessionState()` | Creates a new `SessionState` starting at `Instant#now()` with zero playtime. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void updatePlaytime(double dt)` | Advances accumulated playtime by `dt` seconds when `dt` is finite and positive. | `dt`: elapsed frame delta in seconds | – | – |
| `void setFlag(String key, boolean value)` | Sets or clears a transient boolean session flag. | `key`: flag identifier (must not be `null`)<br>`value`: boolean flag value | – | – |
| `boolean getFlag(String key)` | Returns the boolean value of `key`, or `false` if unset. | `key`: flag identifier (must not be `null`) | flag value or `false` | – |
| `boolean getFlag(String key, boolean defaultValue)` | Returns the boolean value of `key`, or `defaultValue` if unset. | `key`: flag identifier (must not be `null`)<br>`defaultValue`: fallback value | stored flag value or `defaultValue` | – |
| `boolean hasFlag(String key)` | Returns whether `key` is present in session flags. | `key`: flag identifier (must not be `null`) | `true` if set | – |
| `Boolean removeFlag(String key)` | Removes a single transient flag if present. | `key`: flag identifier (must not be `null`) | previous flag value or `null` | – |
| `Map<String, Boolean> getSessionFlags()` | Returns an immutable snapshot of all transient session flags. | – | unmodifiable copy of session flags | – |
| `Instant getSessionStartTime()` | Returns the session start timestamp. | – | timestamp when the current session started or was reset | – |
| `void setSessionStartTime(Instant sessionStartTime)` | Sets the session start timestamp. | `sessionStartTime`: session start timestamp (must not be `null`) | – | – |
| `double getPlaytimeSeconds()` | Returns the accumulated playtime in seconds. | – | accumulated playtime in seconds | – |
| `void setPlaytimeSeconds(double playtimeSeconds)` | Sets accumulated playtime in seconds (for example when loading a save slot). | `playtimeSeconds`: playtime in seconds (`>= 0` and finite) | – | – |
| `String getActiveSaveSlotId()` | Returns the currently active save slot identifier. | – | identifier of the currently active save slot, or `null` if unsaved | – |
| `void setActiveSaveSlotId(String activeSaveSlotId)` | Updates the currently active save slot identifier. | `activeSaveSlotId`: save slot identifier (nullable) | – | – |
| `Instant getLastAutoSaveTime()` | Returns the timestamp of the most recent auto-save. | – | timestamp of the most recent auto-save, or `null` if none in this session | – |
| `void setLastAutoSaveTime(Instant lastAutoSaveTime)` | Updates the most recent auto-save timestamp. | `lastAutoSaveTime`: timestamp of last auto-save (nullable) | – | – |
| `void markAutoSaved()` | Records `Instant#now()` as the most recent auto-save time. | – | – | – |
| `void reset()` | Resets all session timers, active slot reference, and flags for a fresh game session. | – | – | – |

## `ShadowSimulationDesyncDetector`

```text
final class ShadowSimulationDesyncDetector<I>
```

Debug check that runs every tick a second time on an isolated clone and compares both states right away (`#2323`). Values have to be the immutable types of `KStateV2Codec`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ShadowSimulationDesyncDetector(Map<String, ?> initial, BiConsumer<Map<String, Object>, I> step)` | Starts both copies from the same state. | `initial`: start state<br>`step`: simulation of one tick | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `OptionalLong tick(I input)` | Advances one tick. | `input`: input of the tick | number of this tick if the copies now differ, otherwise empty | – |
| `Map<String, Object> state()` | State of the main copy. | – | copy | – |

## `ShamirSecretSharing`

```text
final class ShamirSecretSharing
```

Splits a key into `n` fragments over GF(256), any `k` of which restore it (`#2321`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<ShamirSecretSharing.Share> split(byte[] secret, int k, int n, Random random)` | Splits a secret. | `secret`: secret<br>`k`: fragments needed, at least 2<br>`n`: fragments created, at most 255<br>`random`: coefficient source; use `java.security.SecureRandom` outside tests | fragments | – |
| `static byte[] combine(List<ShamirSecretSharing.Share> shares)` | Restores the secret from at least `k` different fragments. Fewer give a wrong result. | `shares`: fragments | secret | – |

## `ShamirSecretSharing.Share`

```text
static final record ShamirSecretSharing.Share
```

One fragment.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `int` | point, 1 to 255 |
| `data` | `byte[]` | one byte per secret byte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Share(int x, byte[] data)` | – | `x`<br>`data` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int x()` | – | – | – | – |
| `byte[] data()` | – | – | – | – |

## `SiblingChoicePreview`

```text
final class SiblingChoicePreview
```

Tooltip lines for a branch point in the flowchart: seen options in plain text, others masked (`#2267`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> lines(BranchingTimelineStore timeline, ContentHash node, String menuId, List<String> options, String mask)` | Lists the options of a menu at one node. | `timeline`: store holding the visited branches<br>`node`: branch point<br>`menuId`: menu shown there<br>`options`: all option texts of the menu<br>`mask`: text for options never taken, for example `"???"` | one line per option, in menu order | – |

## `SignalBinding`

```text
final class SignalBinding
```

Bindung eines `SignalNode` an eine Senke, typischerweise eine `UiNode`-Eigenschaft (`#1824`). Zählt ihre Aufrufe, damit gezielte Aktualisierung prüfbar ist.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SignalNode source()` | Liefert den gebundenen Knoten. | – | Quelle | – |
| `long invocations()` | Liefert die Anzahl der Aufrufe (inkl. des initialen Abgleichs). | – | Aufrufe | – |
| `boolean isDisposed()` | Liefert, ob die Bindung gelöst wurde. | – | `true` nach `dispose()` | – |
| `void dispose()` | Löst die Bindung. | – | – | – |

## `SignalBinding.Sink`

```text
static interface SignalBinding.Sink
```

Empfänger von Wertänderungen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onSignal(SignalNode node)` | Wird mit dem geänderten Knoten aufgerufen. | `node`: Knoten (Wert über `SignalNode#getDouble()`/`SignalNode#getValue()`) | – | – |

## `SignalGraph`

```text
final class SignalGraph
```

Gerichteter azyklischer Abhängigkeitsgraph für reaktives Data-Binding (`#1824`). Knoten werden in Erzeugungsreihenfolge registriert; da ein `ComputedSignal` nur bereits existierende Knoten als Abhängigkeiten annimmt, ist der Graph per Konstruktion azyklisch und die Registrierungsreihenfolge eine topologische Ordnung. Ändert sich eine Quelle, landet sie in einer Min-Heap-Warteschlange (Schlüssel: topologischer Index). Beim Abarbeiten wird jeder Knoten höchstens einmal neu berechnet; nur bei tatsächlicher Wertänderung werden seine Bindings benachrichtigt und seine direkten Abhängigen eingereiht (gezielte Dirty-Propagation, glitch-frei). Warteschlange und Eingabepuffer sind vorab allokiert: im Steady-State entstehen keine Heap-Allokationen. Nicht thread-sicher; gedacht für den Update-Thread der Engine.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SignalGraph()` | Erzeugt einen leeren Graphen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `UiSignal signal(String name, double initial)` | Erzeugt ein Quell-Signal. | `name`: Name<br>`initial`: Startwert | Signal | – |
| `UiSignal signalOf(String name, Object initial)` | Erzeugt ein Quell-Signal mit Objektwert. | `name`: Name<br>`initial`: Startwert oder `null` | Signal | – |
| `ComputedSignal computed(String name, ComputedSignal.Computation computation, SignalNode... dependencies)` | Erzeugt ein abgeleitetes Signal. | `name`: Name<br>`computation`: Berechnung<br>`dependencies`: Abhängigkeiten (müssen zu diesem Graphen gehören) | abgeleitetes Signal | `IllegalArgumentException`: bei Knoten eines fremden Graphen |
| `void batch(Runnable changes)` | Führt mehrere Änderungen gebündelt aus; propagiert wird erst am Ende (jeder Knoten höchstens einmal). | `changes`: Änderungen | – | – |
| `int size()` | Liefert die Anzahl der Knoten. | – | Knotenanzahl | – |
| `long propagations()` | Liefert die Anzahl verarbeiteter Knoten-Neuberechnungen seit Erzeugung. | – | Propagationsschritte | – |

## `SignalNode`

```text
abstract class SignalNode
```

Knoten im reaktiven Signal-Graphen (`#1824`): Basis von `UiSignal` (Quelle) und `ComputedSignal` (abgeleitet). Ein Knoten kennt seine direkten Abhängigen und Bindings; Änderungen werden von `SignalGraph` in topologischer Reihenfolge und nur entlang tatsächlich geänderter Werte propagiert.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Liefert den Diagnosenamen (bei Store-Signalen der Pfad). | – | Name | – |
| `SignalGraph graph()` | Liefert den Graphen. | – | Graph | – |
| `double getDouble()` | Liefert den numerischen Wert (`NaN`, falls der Objektwert keine Zahl/kein Boolean ist). | – | Wert | – |
| `Object getValue()` | Liefert den Objektwert (bei `ComputedSignal` immer `null`). | – | Objektwert | – |
| `int dependentCount()` | Liefert die Anzahl direkter Abhängiger. | – | Anzahl | – |
| `int bindingCount()` | Liefert die Anzahl aktiver Bindings. | – | Anzahl | – |
| `SignalBinding bind(SignalBinding.Sink sink)` | Bindet eine Senke (z. B. eine `UiNode`-Eigenschaft) an diesen Knoten; sie wird sofort einmal mit dem aktuellen Wert und danach bei jeder tatsächlichen Wertänderung aufgerufen. | `sink`: Senke | Binding-Handle | – |
| `String toString()` | – | – | – | – |

## `SignalStateStore`

```text
final class SignalStateStore implements StateStore
```

`StateStore`-Dekorator, der einzelne State-Pfade als `UiSignal` in einem `SignalGraph` veröffentlicht (`#1824`, MVVM-Data-Binding). Schreibzugriffe über `set(String, Object)` gehen an den Delegate und aktualisieren – falls für den Pfad ein Signal existiert – genau dieses Signal; die Propagation erreicht nur die davon abhängigen `ComputedSignal`s und Bindings. Pfad-Lookup und Propagation sind im Steady-State allokationsfrei (vorausgesetzt, der Delegate alloziert beim Überschreiben eines vorhandenen Schlüssels nicht, wie `SimpleStateStore`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SignalStateStore(StateStore delegate)` | Erzeugt den Dekorator mit eigenem Graphen. | `delegate`: dekorierter Store | – |
| `SignalStateStore(StateStore delegate, SignalGraph graph)` | Erzeugt den Dekorator auf einem vorhandenen Graphen. | `delegate`: dekorierter Store<br>`graph`: Signal-Graph | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `SignalGraph graph()` | Liefert den Signal-Graphen. | – | Graph | – |
| `StateStore delegate()` | Liefert den dekorierten Store. | – | Delegate | – |
| `UiSignal signal(String path)` | Liefert (und erzeugt beim ersten Zugriff) das Signal eines State-Pfades. | `path`: State-Pfad, z. B. `"player.hp"` | Signal mit dem aktuellen Wert | – |
| `Set<String> observedPaths()` | Liefert die Pfade, für die Signale existieren. | – | beobachtete Pfade | – |
| `void set(String key, Object value)` | – | `key`<br>`value` | – | – |
| `Object get(String key)` | – | `key` | – | – |
| `Object getOrDefault(String key, Object defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `String getString(String key, String defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `int getInt(String key, int defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `double getDouble(String key, double defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `boolean getBoolean(String key, boolean defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `boolean has(String key)` | – | `key` | – | – |
| `Object remove(String key)` | – | `key` | – | – |
| `Set<String> keys()` | – | – | – | – |
| `Map<String, Object> snapshotMap()` | – | – | – | – |
| `void restoreMap(Map<String, Object> snapshot)` | – | `snapshot` | – | – |
| `void blockRollback()` | – | – | – | – |
| `boolean isRollbackBlocked()` | – | – | – | – |
| `void clear()` | – | – | – | – |

## `SimplePersistentAccess`

```text
class SimplePersistentAccess implements PersistentAccess
```

In-memory implementation of `PersistentAccess` used by M3 runtime and unit tests before disk-backed M4 `PersistentState` is wired in.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimplePersistentAccess()` | Creates a new empty in-memory `SimplePersistentAccess` store. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void set(String key, Object value)` | – | `key`<br>`value` | – | – |
| `Object get(String key)` | – | `key` | – | – |
| `Object getOrDefault(String key, Object defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `boolean has(String key)` | – | `key` | – | – |
| `void markLineRead(String lineId)` | – | `lineId` | – | – |
| `boolean isLineRead(String lineId)` | – | `lineId` | – | – |
| `void unlockCg(String cgId)` | – | `cgId` | – | – |
| `boolean isCgUnlocked(String cgId)` | – | `cgId` | – | – |
| `void unlockTrack(String trackId)` | – | `trackId` | – | – |
| `boolean isTrackUnlocked(String trackId)` | – | `trackId` | – | – |
| `void unlockEnding(String endingId)` | – | `endingId` | – | – |
| `boolean isEndingUnlocked(String endingId)` | – | `endingId` | – | – |
| `void unlockAchievement(String achievementId)` | – | `achievementId` | – | – |
| `boolean isAchievementUnlocked(String achievementId)` | – | `achievementId` | – | – |
| `Set<String> getUnlockedCgs()` | – | – | – | – |
| `Set<String> getUnlockedTracks()` | – | – | – | – |
| `Set<String> getUnlockedEndings()` | – | – | – | – |
| `Set<String> getUnlockedAchievements()` | – | – | – | – |
| `Set<String> getReadLines()` | Returns an immutable copy of all read dialogue line identifiers (`#2225`). | – | immutable copy of all read dialogue line identifiers | – |
| `Map<String, Object> getDataSnapshot()` | Returns an immutable copy of all custom persistent key-value pairs (`#2225`). | – | immutable copy of all custom persistent key-value pairs | – |

## `SimpleStateStore`

```text
class SimpleStateStore implements StateStore
```

Lightweight thread-safe in-memory `StateStore` implementation used during M3 script execution and standalone unit tests prior to attaching full M4 `RevertableStateStore`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SimpleStateStore()` | Creates a new empty in-memory `SimpleStateStore`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void set(String key, Object value)` | – | `key`<br>`value` | – | – |
| `Object get(String key)` | – | `key` | – | – |
| `Object getOrDefault(String key, Object defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `String getString(String key, String defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `int getInt(String key, int defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `double getDouble(String key, double defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `boolean getBoolean(String key, boolean defaultValue)` | – | `key`<br>`defaultValue` | – | – |
| `boolean has(String key)` | – | `key` | – | – |
| `Object remove(String key)` | – | `key` | – | – |
| `Set<String> keys()` | – | – | – | – |
| `Map<String, Object> snapshotMap()` | – | – | – | – |
| `void restoreMap(Map<String, Object> snapshot)` | – | `snapshot` | – | – |
| `void blockRollback()` | – | – | – | – |
| `boolean isRollbackBlocked()` | – | – | – | – |
| `void resetRollbackBlock()` | Resets the rollback-blocked flag (used when starting a new session or test). | – | – | – |
| `void clear()` | – | – | – | – |

## `SkeletonPoseSnapshot`

```text
final record SkeletonPoseSnapshot
```

Momentaufnahme einer Skelett-Pose für das Savegame (`#1107`): lokale Knochenwinkel, aktive IK-Ziele mit Gewicht und die Geschwindigkeiten der Spring-Bones. Alle Gleitkommawerte werden als rohe IEEE-754-Bits kodiert, damit eine Wiederherstellung bitgenau ist.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tick` | `long` | Simulationstick der Aufnahme |
| `localAngles` | `float[]` | lokale Knochenwinkel in Radiant |
| `ikTargets` | `SkeletonPoseSnapshot.IkTarget[]` | aktive IK-Ziele |
| `springVelocities` | `float[]` | Geschwindigkeiten der Spring-Bones |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAGIC` | `int` | `1263555377` | Format-Magic des Binärformats (`"KPS1"`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SkeletonPoseSnapshot(long tick, float[] localAngles, SkeletonPoseSnapshot.IkTarget[] ikTargets, float[] springVelocities)` | Validiert die Momentaufnahme und kopiert die Arrays. | `tick`: Simulationstick<br>`localAngles`: lokale Knochenwinkel<br>`ikTargets`: aktive IK-Ziele<br>`springVelocities`: Spring-Bone-Geschwindigkeiten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean sameBits(SkeletonPoseSnapshot other)` | Prüft bitgenaue Gleichheit aller Komponenten (auch `NaN` und `-0.0` werden unterschieden). | `other`: Vergleichsobjekt | `true`, wenn alle Werte identische Bits besitzen | – |
| `byte[] encode()` | Kodiert die Momentaufnahme in ein Big-Endian-Binärformat. | – | kodierte Bytes | – |
| `static SkeletonPoseSnapshot decode(byte[] data)` | Dekodiert eine mit `encode()` erzeugte Momentaufnahme. | `data`: kodierte Bytes | wiederhergestellte Momentaufnahme | `IllegalArgumentException`: bei falschem Magic |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long tick()` | – | – | – | – |
| `float[] localAngles()` | – | – | – | – |
| `SkeletonPoseSnapshot.IkTarget[] ikTargets()` | – | – | – | – |
| `float[] springVelocities()` | – | – | – | – |
