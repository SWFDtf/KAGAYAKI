# `de.swfdtf.state`: EpochReclaimer bis PersistentState

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `EpochReclaimer`

```text
final class EpochReclaimer
```

Epoch-Based Reclamation für verwaiste Copy-on-Write-Blöcke (`#2230`). Leser betreten mit `pin()` einen kritischen Abschnitt und veröffentlichen dabei die aktuelle globale Epoche. Schreiber hängen eine alte Version zuerst aus (z. B. per CAS) und übergeben deren Freigabe-Aktion an `retire(Runnable)`. Die globale Epoche rückt nur vor, wenn alle aktiven Leser die aktuelle Epoche beobachtet haben; ein in Epoche `e` zurückgezogener Block wird erst ab globaler Epoche `e + 2` freigegeben – dann kann kein Leser mehr eine Referenz darauf halten. Freigaben laufen inkrementell im Thread des Aufrufers (`tryLock`, kein Stop-the-World, Leser werden nie blockiert). Geeignet für `CowArena.Buffer`-Versionen (`Buffer::release`) und HAMT-Wurzeln (`PersistentStateTrie`). Die Klasse ist threadsicher; Guards sind pro Thread verschachtelbar.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EpochReclaimer()` | Erzeugt einen Reclaimer in Epoche 0. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `EpochReclaimer.Guard pin()` | Betritt einen kritischen Abschnitt; innerhalb dürfen veröffentlichte Versionen gelesen werden. | – | Guard | – |
| `void retire(Runnable reclaim)` | Übergibt die Freigabe eines bereits ausgehängten Blocks; sie läuft, sobald kein Leser ihn mehr sehen kann. | `reclaim`: Freigabe-Aktion (genau einmal ausgeführt) | – | – |
| `boolean tryAdvance()` | Versucht, die globale Epoche vorzurücken. | – | `true`, wenn vorgerückt wurde | – |
| `int reclaim()` | Rückt die Epoche wenn möglich vor und gibt alle sicher freigebbaren Blöcke frei (nicht blockierend). | – | Anzahl in diesem Aufruf freigegebener Blöcke | – |
| `int drain()` | Gibt in einer Ruhephase (keine aktiven Leser) alle ausstehenden Blöcke frei. | – | Anzahl freigegebener Blöcke | – |
| `long epoch()` | Liefert die aktuelle globale Epoche. | – | Epoche | – |
| `long retiredCount()` | Liefert die Anzahl bisher zurückgezogener Blöcke. | – | zurückgezogene Blöcke | – |
| `long reclaimedCount()` | Liefert die Anzahl bisher freigegebener Blöcke. | – | freigegebene Blöcke | – |
| `int pendingCount()` | Liefert die Anzahl zurückgezogener, noch nicht freigegebener Blöcke. | – | ausstehende Blöcke | – |

## `EpochReclaimer.Guard`

```text
final class EpochReclaimer.Guard implements AutoCloseable
```

Kritischer Leseabschnitt; per try-with-resources schließen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void close()` | Verlässt den kritischen Abschnitt. | – | – | – |

## `FactionReputationSystem`

```text
final class FactionReputationSystem
```

Fraktionsruf- und Gesinnungs-System (`#4048`): Ruf je Fraktion im Bereich `{@value #MIN}`..`{@value #MAX}`, diskrete `Tier`s, frei setzbare Schwellenwerte und eine Interferenz-Matrix. Eine Rufänderung bei Fraktion `A` wirkt mit dem Faktor `matrix[A][B]` (gerundet) direkt — nicht kaskadierend — auf jede Fraktion `B`; ein negativer Faktor modelliert Erzrivalen. Jeder Stufenwechsel meldet `ReputationTierChanged`, jedes Überschreiten eines Schwellenwerts `ReputationThresholdCrossed`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN` | `int` | `-1000` | Untergrenze des Rufs. |
| `MAX` | `int` | `1000` | Obergrenze des Rufs. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FactionReputationSystem()` | Erzeugt ein leeres Rufsystem ohne Fraktionen. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void registerFaction(String faction, int initial)` | Registriert eine Fraktion. | `faction`: Fraktion<br>`initial`: Startwert (wird auf den Bereich begrenzt) | – | – |
| `void setInterference(String source, String target, double factor)` | Setzt einen Eintrag der Interferenz-Matrix. | `source`: Fraktion, deren Ruf sich ändert<br>`target`: beeinflusste Fraktion (`!= source`)<br>`factor`: Faktor (z. B. `-0.5` für Erzrivalen) | – | – |
| `void addThreshold(String faction, int threshold)` | Fügt einen Schwellenwert hinzu. | `faction`: Fraktion<br>`threshold`: Schwellenwert | – | – |
| `void addListener(Consumer<FactionReputationSystem.ReputationEvent> listener)` | Registriert einen Listener. | `listener`: Listener | – | – |
| `int reputation(String faction)` | Liefert den Ruf. | `faction`: Fraktion | Rufwert | – |
| `FactionReputationSystem.Tier tier(String faction)` | Liefert die Stufe. | `faction`: Fraktion | Stufe | – |
| `void change(String faction, int delta)` | Ändert den Ruf einer Fraktion und wendet die Interferenz-Matrix auf alle beeinflussten Fraktionen an. | `faction`: Fraktion<br>`delta`: Änderung | – | – |

## `FactionReputationSystem.ReputationChanged`

```text
static final record FactionReputationSystem.ReputationChanged implements FactionReputationSystem.ReputationEvent
```

Rufwert geändert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `faction` | `String` | Fraktion |
| `from` | `int` | alter Wert |
| `to` | `int` | neuer Wert |
| `source` | `String` | auslösende Fraktion (`faction` selbst oder Interferenz-Quelle) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReputationChanged(String faction, int from, int to, String source)` | – | `faction`<br>`from`<br>`to`<br>`source` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String faction()` | – | – | – | – |
| `int from()` | – | – | – | – |
| `int to()` | – | – | – | – |
| `String source()` | – | – | – | – |

## `FactionReputationSystem.ReputationEvent`

```text
static sealed interface FactionReputationSystem.ReputationEvent
```

Ereignis des Rufsystems.

## `FactionReputationSystem.ReputationThresholdCrossed`

```text
static final record FactionReputationSystem.ReputationThresholdCrossed implements FactionReputationSystem.ReputationEvent
```

Schwellenwert überschritten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `faction` | `String` | Fraktion |
| `threshold` | `int` | Schwellenwert |
| `upward` | `boolean` | `true` beim Aufstieg (`< t` nach `>= t`) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReputationThresholdCrossed(String faction, int threshold, boolean upward)` | – | `faction`<br>`threshold`<br>`upward` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String faction()` | – | – | – | – |
| `int threshold()` | – | – | – | – |
| `boolean upward()` | – | – | – | – |

## `FactionReputationSystem.ReputationTierChanged`

```text
static final record FactionReputationSystem.ReputationTierChanged implements FactionReputationSystem.ReputationEvent
```

Stufenwechsel.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `faction` | `String` | Fraktion |
| `from` | `FactionReputationSystem.Tier` | alte Stufe |
| `to` | `FactionReputationSystem.Tier` | neue Stufe |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReputationTierChanged(String faction, FactionReputationSystem.Tier from, FactionReputationSystem.Tier to)` | – | `faction`<br>`from`<br>`to` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String faction()` | – | – | – | – |
| `FactionReputationSystem.Tier from()` | – | – | – | – |
| `FactionReputationSystem.Tier to()` | – | – | – | – |

## `FactionReputationSystem.Tier`

```text
static final enum FactionReputationSystem.Tier
```

Rufstufe mit inklusiver Untergrenze.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HOSTILE` | Feindselig: `-1000..-301`. |
| `NEUTRAL` | Neutral: `-300..299`. |
| `FRIENDLY` | Freundlich: `300..799`. |
| `EXALTED` | Ehrfürchtig: `800..1000`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FactionReputationSystem.Tier[] values()` | – | – | – | – |
| `static FactionReputationSystem.Tier valueOf(String name)` | – | `name` | – | – |
| `int lowerBound()` | Liefert die inklusive Untergrenze. | – | Untergrenze | – |
| `static FactionReputationSystem.Tier of(int value)` | Ordnet einen Rufwert seiner Stufe zu. | `value`: Rufwert | Stufe | – |

## `FieldId`

```text
@interface FieldId
```

Stabile Feldnummer einer `SaveRecord`-Komponente im Binärformat (`#2249`). Nummern dürfen nach dem Release nicht wiederverwendet werden; unbekannte Nummern werden beim Laden übersprungen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int value()` | Feldnummer (1 … 2^28 − 1). | – | Feldnummer | – |

## `FieldMergePolicy`

```text
final enum FieldMergePolicy
```

Deklarative Konfliktregel für eine Spielvariable beim Drei-Wege-Merge zweier Geräte (`#2236`). Angewendet wird die Regel nur bei echtem Konflikt (beide Seiten haben das Feld unterschiedlich geändert).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LWW` | Last-Writer-Wins: kausal neuere Vektoruhr, bei Nebenläufigkeit der spätere Zeitstempel. |
| `MAX` | Der höhere Wert gewinnt (Zahlen numerisch, sonst natürliche Ordnung). |
| `SET_UNION` | Vereinigung beider Mengen/Listen. |
| `COUNTER_SUM` | Zähler: Basis plus beide Zuwächse (`b + (l - b) + (r - b)`). |
| `PROMPT_USER` | Nicht automatisch auflösbar; der Nutzer entscheidet (siehe `ConflictQuarantineStore`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FieldMergePolicy[] values()` | – | – | – | – |
| `static FieldMergePolicy valueOf(String name)` | – | `name` | – | – |

## `FieldMergePolicyRegistry`

```text
final class FieldMergePolicyRegistry
```

Registry deklarativer Konfliktregeln je Variable (`#2236`). Regeln werden direkt (`register`), über `MergePolicy`-annotierte Java-Felder (`registerAnnotated`) oder aus vJava-Quelltext (`registerFromVJava`) registriert, z. B. `@MergePolicy(SET_UNION) default entdeckte_cgs = []`. Variablennamen werden ohne führendes `$` gespeichert. `merge` führt einen feldweisen Drei-Wege-Merge aus: Nicht-Konflikte wie im `ThreeWayMergeEngine`; echte Konflikte nach der registrierten Regel, Felder ohne Regel nach den Standardregeln des `ThreeWayMergeEngine`. `FieldMergePolicy#PROMPT_USER`-Konflikte bleiben unaufgelöst und werden in `PolicyMerge#promptConflicts()` gemeldet.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FieldMergePolicyRegistry()` | Erzeugt eine leere Registry. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FieldMergePolicyRegistry register(String variable, FieldMergePolicy policy)` | Registriert eine Regel für eine Variable. | `variable`: Variablenname (mit oder ohne `$`)<br>`policy`: Regel | diese Registry | – |
| `Optional<FieldMergePolicy> policy(String variable)` | Liefert die Regel einer Variable. | `variable`: Variablenname (mit oder ohne `$`) | Regel, falls registriert | – |
| `FieldMergePolicyRegistry registerAnnotated(Class<?> holder)` | Registriert alle `MergePolicy`-annotierten Felder einer Klasse (inklusive geerbter Felder). | `holder`: Klasse mit annotierten Feldern | diese Registry | – |
| `int registerFromVJava(String source)` | Liest `@MergePolicy(REGEL)`-Annotationen aus vJava-Quelltext. Die Annotation steht vor der Deklaration in derselben oder der nächsten Code-Zeile (`default`/`define`/`$name =`). | `source`: vJava-Quelltext | Anzahl registrierter Regeln | `IllegalArgumentException`: bei unbekannter Regel oder Annotation ohne Deklaration |
| `FieldMergePolicyRegistry.PolicyMerge merge(Map<String, ?> base, FieldMergePolicyRegistry.Side local, FieldMergePolicyRegistry.Side remote)` | Feldweiser Drei-Wege-Merge mit den registrierten Regeln. | `base`: gemeinsamer Vorgängerzustand (LCA)<br>`local`: lokale Seite<br>`remote`: entfernte Seite | Merge-Ergebnis | – |

## `FieldMergePolicyRegistry.PolicyDecision`

```text
static final record FieldMergePolicyRegistry.PolicyDecision
```

Entscheidung für ein Konfliktfeld.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `key` | `String` | Variablenname |
| `policy` | `FieldMergePolicy` | angewandte Regel (`null` = Standardregel des `ThreeWayMergeEngine`) |
| `value` | `Object` | Ergebniswert (`null`, wenn das Feld entfällt oder unaufgelöst ist) |
| `resolved` | `boolean` | `false` bei `FieldMergePolicy#PROMPT_USER` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PolicyDecision(String key, FieldMergePolicy policy, Object value, boolean resolved)` | – | `key`<br>`policy`<br>`value`<br>`resolved` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String key()` | – | – | – | – |
| `FieldMergePolicy policy()` | – | – | – | – |
| `Object value()` | – | – | – | – |
| `boolean resolved()` | – | – | – | – |

## `FieldMergePolicyRegistry.PolicyMerge`

```text
static final record FieldMergePolicyRegistry.PolicyMerge
```

Ergebnis eines Policy-Merges.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `state` | `Map<String, Object>` | zusammengeführter Zustand (sortiert); unaufgelöste Felder tragen vorläufig den lokalen Wert |
| `decisions` | `List<FieldMergePolicyRegistry.PolicyDecision>` | alle echten Konflikte samt Entscheidung |
| `promptConflicts` | `List<String>` | Felder mit unaufgelöstem `FieldMergePolicy#PROMPT_USER`-Konflikt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PolicyMerge(Map<String, Object> state, List<FieldMergePolicyRegistry.PolicyDecision> decisions, List<String> promptConflicts)` | Kopiert die Listen. | `state`: Zustand<br>`decisions`: Entscheidungen<br>`promptConflicts`: unaufgelöste Felder | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean needsUser()` | Ob eine Nutzerentscheidung nötig ist. | – | `true` bei mindestens einem `PROMPT_USER`-Konflikt | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, Object> state()` | – | – | – | – |
| `List<FieldMergePolicyRegistry.PolicyDecision> decisions()` | – | – | – | – |
| `List<String> promptConflicts()` | – | – | – | – |

## `FieldMergePolicyRegistry.Side`

```text
static final record FieldMergePolicyRegistry.Side
```

Eine Seite des Merges.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `state` | `Map<String, ?>` | Zustand |
| `clock` | `VectorClock` | Vektoruhr |
| `timestampMillis` | `long` | Wanduhr-Zeitstempel (nur für `FieldMergePolicy#LWW` bei Nebenläufigkeit) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Side(Map<String, ?> state, VectorClock clock, long timestampMillis)` | Validiert die Seite. | `state`: Zustand<br>`clock`: Vektoruhr<br>`timestampMillis`: Zeitstempel | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, ?> state()` | – | – | – | – |
| `VectorClock clock()` | – | – | – | – |
| `long timestampMillis()` | – | – | – | – |

## `FieldValidatorChain`

```text
final class FieldValidatorChain
```

Validierungsregeln eines Formularfelds (`#1858`). Synchrone Regeln laufen in Reihenfolge, die erste Meldung gewinnt; asynchrone Regeln starten erst, wenn alle synchronen bestanden sind. Solange eine aussteht, ist kein Submit möglich. Ergebnisse veralteter Eingaben werden verworfen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FieldValidatorChain()` | Erzeugt eine Kette ohne Regeln. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FieldValidatorChain rule(Function<String, String> rule)` | Fügt eine synchrone Regel an. | `rule`: liefert die Fehlermeldung oder `null` | `this` | – |
| `FieldValidatorChain asyncRule(Function<String, CompletionStage<String>> rule)` | Fügt eine asynchrone Regel an (z. B. eine Server- oder Dateiprüfung). | `rule`: liefert die spätere Fehlermeldung oder `null` | `this` | – |
| `FieldValidatorChain required(String message)` | Pflichtfeld. | `message`: Meldung | `this` | – |
| `FieldValidatorChain matches(String regex, String message)` | Regex über die gesamte Eingabe; leere Eingaben prüft nur `required`. | `regex`: Ausdruck<br>`message`: Meldung | `this` | – |
| `FieldValidatorChain range(double min, double max, String message)` | Zahlenbereich einschließlich der Grenzen; leere Eingaben prüft nur `required`. | `min`: Untergrenze<br>`max`: Obergrenze<br>`message`: Meldung | `this` | – |
| `FieldValidatorChain unique(Predicate<String> taken, String message)` | Eindeutigkeit. | `taken`: liefert `true`, wenn der Wert bereits vergeben ist<br>`message`: Meldung | `this` | – |
| `void validate(String input)` | Prüft eine neue Eingabe. | `input`: Eingabe | – | – |
| `String value()` | Zuletzt geprüfte Eingabe. | – | Eingabe oder `null` vor der ersten Prüfung bzw. nach neuen Regeln | – |
| `String errorMessage()` | Fehlermeldung der zuletzt geprüften Eingabe. | – | Meldung oder `null` | – |
| `boolean canSubmit()` | Ob die geprüfte Eingabe abgeschickt werden darf. | – | `true` ohne Fehler und ohne ausstehende Prüfung | – |

## `FixedStateFrame`

```text
final record FixedStateFrame
```

Rollback-kompatibler Byte-Snapshot eines festen Simulationsticks (`#1158`). Die Nutzlast besteht aus dem Tick und einer festen Folge von 64-Bit-Worten (Fixpunkt- oder IEEE-Bits für Bewegung, Physik und Coroutinen). Eine CRC32-Prüfsumme über die gesamte Nutzlast erlaubt den Vergleich zweier Läufe über einen einzigen Wert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `payload` | `byte[]` | kodierte Nutzlast (Tick gefolgt von den Worten, Big-Endian) |
| `crc32` | `long` | CRC32-Prüfsumme der Nutzlast |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FixedStateFrame(byte[] payload, long crc32)` | – | `payload`<br>`crc32` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static FixedStateFrame of(long tick, long... words)` | Erstellt einen Frame aus Tick und Zustandsworten und berechnet die Prüfsumme. | `tick`: Simulationstick<br>`words`: Zustandsworte | Frame mit gültiger Prüfsumme | – |
| `boolean isValid()` | Prüft, ob die gespeicherte Prüfsumme zur Nutzlast passt. | – | `true` bei unverfälschter Nutzlast | – |
| `long tick()` | Liefert den Simulationstick des Frames. | – | Tick | – |
| `long[] words()` | Liefert die Zustandsworte des Frames. | – | Kopie der Worte | – |
| `boolean equals(Object other)` | Vergleicht Nutzlast und Prüfsumme. | `other`: Vergleichsobjekt | `true`, wenn beide Frames identisch sind | – |
| `int hashCode()` | Berechnet einen Hash passend zu `equals(Object)`. | – | Hashwert | – |
| `final String toString()` | – | – | – | – |
| `byte[] payload()` | – | – | – | – |
| `long crc32()` | – | – | – | – |

## `FloatingPointStateSanitizer`

```text
final class FloatingPointStateSanitizer
```

Finds NaN and infinite numbers before a snapshot is written (`#2295`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Optional<String> firstNonFinite(Map<?, ?> state)` | Searches nested maps, lists and arrays. | `state`: variables | path of the first non-finite number, for example `hero.stats[2]` | – |
| `static void requireFinite(Map<?, ?> state)` | Rejects a state containing NaN or infinity. | `state`: variables | – | `IllegalStateException`: naming the variable path |

## `GalleryManager`

```text
class GalleryManager
```

Manages CG gallery entries (including multi-variation CG sets) and queries their persistent unlock status via `PersistentAccess`. Thread-safe across script execution and gallery UI rendering threads.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GalleryManager(PersistentAccess persistentAccess)` | Creates a `GalleryManager` backed by the specified persistent store. | `persistentAccess`: cross-save persistent storage implementation | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(GalleryManager.GalleryEntry entry)` | Registers or updates a CG gallery entry in declaration order. | `entry`: gallery entry definition to register | – | – |
| `boolean unlock(String id)` | Unlocks a CG gallery entry in `PersistentAccess`. | `id`: gallery entry identifier | `true` if newly unlocked, `false` if already unlocked or invalid | – |
| `boolean isUnlocked(String id)` | Returns whether the given CG gallery entry is unlocked in `PersistentAccess`. | `id`: gallery entry identifier | `true` if unlocked | – |
| `List<GalleryManager.GalleryEntry> getAllEntries()` | Returns an immutable list of all registered gallery entries in registration order. | – | all registered gallery entries | – |
| `List<GalleryManager.GalleryEntry> getUnlockedEntries()` | Returns an immutable list of all registered gallery entries that are currently unlocked. | – | unlocked gallery entries in registration order | – |
| `Optional<GalleryManager.GalleryEntry> getEntry(String id)` | Looks up a registered gallery entry by identifier. | `id`: gallery entry identifier | matching `GalleryEntry`, or `Optional#empty()` if not registered | – |
| `int getUnlockedCount()` | Counts how many registered gallery entries are currently unlocked. | – | unlocked registered CG count | – |
| `int getTotalCount()` | Returns the total number of registered CG gallery entries. | – | total registered CG count | – |

## `GalleryManager.GalleryEntry`

```text
static final record GalleryManager.GalleryEntry
```

Immutable definition of an unlockable CG gallery entry.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | unique gallery entry identifier (non-null, non-blank) |
| `title` | `String` | display title for the gallery browser |
| `category` | `String` | gallery tab or character category name |
| `thumbnailPath` | `String` | relative path to the gallery thumbnail image |
| `variationPaths` | `List<String>` | ordered list of full-resolution image paths (variations of this CG) |
| `description` | `String` | optional flavor text or scene caption |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GalleryEntry(String id, String title, String category, String thumbnailPath, List<String> variationPaths, String description)` | Validates and defensively copies gallery entry fields. | `id`<br>`title`<br>`category`<br>`thumbnailPath`<br>`variationPaths`<br>`description` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String title()` | – | – | – | – |
| `String category()` | – | – | – | – |
| `String thumbnailPath()` | – | – | – | – |
| `List<String> variationPaths()` | – | – | – | – |
| `String description()` | – | – | – | – |

## `GhostRecorder`

```text
final class GhostRecorder
```

Ring-Buffer-Ghost-Recorder für Time-Trial-Vergleiche (`#1111`): zeichnet Position, Rotation und Animationszustand in fester Taktung auf. Ältere Keyframes werden überschrieben. Beim Abspielen wird zwischen den Keyframes kubisch Hermite-interpoliert, die Tangenten stammen aus Catmull-Rom-Differenzen.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TICKS_PER_SECOND` | `int` | `60` | Aufnahmetakt in Ticks pro Sekunde. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GhostRecorder(int seconds)` | Erstellt einen Recorder für die angegebene Dauer. | `seconds`: Aufnahmedauer in Sekunden (mindestens eine) | `IllegalArgumentException`: bei Dauer kleiner eins |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void record(float x, float y, float rot, byte animState)` | Zeichnet den nächsten Keyframe auf. | `x`: X-Position<br>`y`: Y-Position<br>`rot`: Rotation in Radiant<br>`animState`: Animationszustand als Byte-Kennung | – | – |
| `long firstTick()` | Liefert den ältesten noch gespeicherten Tick. | – | erster verfügbarer Tick | – |
| `long lastTick()` | Liefert den neuesten gespeicherten Tick. | – | letzter verfügbarer Tick, `-1` wenn nichts aufgezeichnet wurde | – |
| `long memoryBytes()` | Liefert den Speicherbedarf des Ring-Buffers. | – | Bytes für alle Keyframes | – |
| `float[] sampleAt(double tick)` | Interpoliert Position und Rotation zu einem fraktionalen Tick. | `tick`: Tick, kann zwischen zwei Keyframes liegen; wird auf den gespeicherten Bereich geklemmt | `{x, y, rot}` | `IllegalStateException`: wenn nichts aufgezeichnet wurde |
| `byte animAt(long tick)` | Liefert den Animationszustand des letzten Keyframes an oder vor einem Tick. | `tick`: Tick | Animationskennung | `IllegalStateException`: wenn nichts aufgezeichnet wurde |

## `HistoryLog`

```text
final class HistoryLog
```

Capacity-bounded chronological dialogue history log supporting checkpoint correlation, rollback/jump-back truncation, and save/load snapshot restoration.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_MAX_ENTRIES` | `int` | `500` | Default maximum number of retained dialogue history entries. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HistoryLog()` | Creates a `HistoryLog` with `DEFAULT_MAX_ENTRIES` capacity. | – | – |
| `HistoryLog(int maxEntries)` | Creates a `HistoryLog` with the specified maximum capacity. | `maxEntries`: maximum retained entries (`> 0`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `HistoryLog.HistoryEntry append(long checkpointId, String lineId, String speakerName, String speakerColorHex, String text, String voicePath)` | Appends a new dialogue line to the history log at `Instant#now()`, evicting the oldest entry if capacity is reached. | `checkpointId`: checkpoint ID associated with this line<br>`lineId`: canonical dialogue line ID<br>`speakerName`: resolved speaker display name (nullable)<br>`speakerColorHex`: speaker hex color (nullable)<br>`text`: interpolated dialogue text<br>`voicePath`: associated voice clip path (nullable) | created `HistoryEntry` | – |
| `HistoryLog.HistoryEntry append(long checkpointId, String lineId, String speakerName, String speakerColorHex, String text, String voicePath, Instant timestamp)` | Appends a new dialogue line with an explicit timestamp, evicting the oldest entry if full. | `checkpointId`: checkpoint ID associated with this line<br>`lineId`: canonical dialogue line ID<br>`speakerName`: resolved speaker display name (nullable)<br>`speakerColorHex`: speaker hex color (nullable)<br>`text`: interpolated dialogue text<br>`voicePath`: associated voice clip path (nullable)<br>`timestamp`: entry timestamp (defaults to `Instant#now()` if `null`) | created `HistoryEntry` | – |
| `void append(HistoryLog.HistoryEntry entry)` | Appends a pre-constructed `HistoryEntry`, evicting the oldest entry if full. | `entry`: entry to append (must not be `null`) | – | – |
| `List<HistoryLog.HistoryEntry> getEntries()` | Returns an immutable chronological copy (oldest-to-newest) of all retained entries. | – | all history entries | – |
| `List<HistoryLog.HistoryEntry> getRecentEntries(int max)` | Returns up to `max` most recent entries in chronological order (oldest-to-newest). | `max`: maximum number of entries to return | immutable list of recent entries | – |
| `void truncateAfterCheckpoint(long checkpointId)` | Removes all history entries recorded after `checkpointId` (`entry.checkpointId() > checkpointId`) so jump-back and diverging branches never leave stale future dialogue lines in the backlog. | `checkpointId`: checkpoint boundary ID to retain up to | – | – |
| `void clear()` | Clears all retained history entries. | – | – | – |
| `List<HistoryLog.HistoryEntry> snapshot()` | Captures an immutable snapshot of all history entries for save slots or checkpoints. | – | immutable list of entries | – |
| `void restore(List<HistoryLog.HistoryEntry> entries)` | Replaces current log contents with `entries`, trimming oldest items if exceeding capacity. | `entries`: entries to restore (must not be `null`) | – | – |
| `int size()` | Returns the current number of retained history entries. | – | current number of retained history entries | – |
| `boolean isEmpty()` | Returns whether the log contains no entries. | – | `true` if the log contains no entries | – |
| `int getMaxEntries()` | Returns the configured maximum entry capacity. | – | configured maximum entry capacity | – |

## `HistoryLog.HistoryEntry`

```text
static final record HistoryLog.HistoryEntry
```

Immutable dialogue backlog entry linked to a deterministic `RevertableStateStore` checkpoint for jump-back navigation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entryId` | `long` | unique monotonically increasing history entry ID |
| `checkpointId` | `long` | associated `RevertableStateStore.Checkpoint#id()` |
| `lineId` | `String` | canonical line ID for read-tracking |
| `speakerName` | `String` | resolved display speaker name (nullable for narrator) |
| `speakerColorHex` | `String` | speaker hex color string (nullable) |
| `text` | `String` | interpolated dialogue text |
| `voicePath` | `String` | optional voice clip path (nullable) |
| `timestamp` | `Instant` | wall-clock timestamp when the line was presented |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HistoryEntry(long entryId, long checkpointId, String lineId, String speakerName, String speakerColorHex, String text, String voicePath, Instant timestamp)` | Initializes missing timestamp to current instant. | `entryId`<br>`checkpointId`<br>`lineId`<br>`speakerName`<br>`speakerColorHex`<br>`text`<br>`voicePath`<br>`timestamp` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long entryId()` | – | – | – | – |
| `long checkpointId()` | – | – | – | – |
| `String lineId()` | – | – | – | – |
| `String speakerName()` | – | – | – | – |
| `String speakerColorHex()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `String voicePath()` | – | – | – | – |
| `Instant timestamp()` | – | – | – | – |

## `Hkdf`

```text
final class Hkdf
```

HKDF mit HMAC-SHA256 nach RFC 5869 (Extract-and-Expand) zur Ableitung der Cross-Save-Schlüssel (`#2226`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] extract(byte[] salt, byte[] ikm)` | HKDF-Extract: `PRK = HMAC-SHA256(salt, ikm)`. | `salt`: optionaler Salt (`null` oder leer = 32 Null-Bytes)<br>`ikm`: Eingangs-Schlüsselmaterial | 32-Byte-Pseudozufallsschlüssel | – |
| `static byte[] expand(byte[] prk, byte[] info, int length)` | HKDF-Expand: erzeugt `length` Byte Ausgabe aus PRK und Kontext-Info. | `prk`: Pseudozufallsschlüssel (mindestens 32 Byte)<br>`info`: Kontext-Info (`null` = leer)<br>`length`: gewünschte Länge (1..8160) | Schlüsselmaterial | – |
| `static byte[] derive(byte[] salt, byte[] ikm, byte[] info, int length)` | Kombiniertes Extract-and-Expand. | `salt`: optionaler Salt<br>`ikm`: Eingangs-Schlüsselmaterial<br>`info`: Kontext-Info<br>`length`: gewünschte Länge | Schlüsselmaterial | – |

## `HotStateMigrator`

```text
final class HotStateMigrator
```

Hot-State-Preservation bei Live-Typ-Erweiterungen (`#1200`): Beim Wechsel eines `.vjava`-Structs auf ein neues Schema bleiben Felder mit gleichem Namen und Typ erhalten. Neue Felder erhalten ihren deklarierten Default, Felder mit geändertem Typ oder ohne Gegenstück werden verworfen und gemeldet.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static HotStateMigrator.Result extend(StructSchema previous, StructSchema next, Map<String, Object> current, Map<String, Object> defaults)` | Überträgt laufende Werte von einem Schema auf ein erweitertes Schema. | `previous`: bisheriges Schema<br>`next`: neues Schema<br>`current`: laufende Werte nach Feldname<br>`defaults`: Defaults für neu hinzukommende Felder nach Feldname | migrierte Werte mit Bericht | `IllegalArgumentException`: wenn ein neues Feld keinen Default besitzt |

## `HotStateMigrator.Result`

```text
static final record HotStateMigrator.Result
```

Ergebnis einer Migration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `values` | `Map<String, Object>` | Werte des neuen Schemas in dessen Feldreihenfolge |
| `added` | `List<String>` | Namen der mit Default befüllten Felder |
| `dropped` | `List<String>` | Namen der verworfenen Felder |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(Map<String, Object> values, List<String> added, List<String> dropped)` | – | `values`<br>`added`<br>`dropped` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, Object> values()` | – | – | – | – |
| `List<String> added()` | – | – | – | – |
| `List<String> dropped()` | – | – | – | – |

## `HybridLogicalClock`

```text
final class HybridLogicalClock
```

Hybrid logical clock (`#2272`): timestamps follow the wall clock but never go backwards behind anything already seen, so an event written after receiving another one always orders after it, even if the local clock is wrong. Thread-safe.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HybridLogicalClock(String node, LongSupplier wallClock)` | Creates the clock. | `node`: device id<br>`wallClock`: milliseconds since the epoch | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `HybridLogicalClock.Stamp now()` | Stamps a local event. | – | timestamp greater than all earlier ones of this clock | – |
| `HybridLogicalClock.Stamp observe(HybridLogicalClock.Stamp remote)` | Takes over a stamp received from another device. | `remote`: received stamp | local stamp ordered after `remote` | – |

## `HybridLogicalClock.Stamp`

```text
static final record HybridLogicalClock.Stamp implements Comparable<HybridLogicalClock.Stamp>
```

A timestamp.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `millis` | `long` | wall-clock component |
| `counter` | `int` | tie breaker within one millisecond |
| `node` | `String` | device id, last tie breaker |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Stamp(long millis, int counter, String node)` | – | `millis`<br>`counter`<br>`node` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int compareTo(HybridLogicalClock.Stamp other)` | – | `other` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long millis()` | – | – | – | – |
| `int counter()` | – | – | – | – |
| `String node()` | – | – | – | – |

## `IcuMessageFormatter`

```text
final class IcuMessageFormatter
```

Lightweight ICU MessageFormat evaluator supporting CLDR `plural` and `select` expressions across German, English, Polish, French, Spanish, and Japanese with safe degradation on malformed syntax.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String format(String template, String language, Function<String, Object> variableLookup)` | Expands any `{var, plural, ...}` and `{var, select, ...}` ICU blocks inside `template` using `language` rules and `variableLookup`. Plain style tags such as `{b}`, `{color=#58a6ff}`, `{w=0.4}`, and `[variable]` placeholders are preserved untouched for downstream rich-text parsing. | `template`: raw or localized message text (nullable)<br>`language`: active language identifier (nullable; defaults to `"deutsch"`)<br>`variableLookup`: callback resolving variable names to runtime values (nullable) | expanded string, or empty string if `template` is `null` | – |
| `static String resolvePluralCategory(double value, String language)` | Resolves the CLDR plural category (`one`, `few`, `many`, or `other`) for `value` in the configured `language`. | `value`: numeric quantity<br>`language`: language identifier (nullable) | CLDR plural category keyword | – |

## `InputMerkleProof`

```text
final class InputMerkleProof
```

Verifizierbare Hash-Kette und Merkle-Inklusionsbeweis für Speedrun-Eingaben (`#1220`). Jeder Eingabeframe wird mit `BLAKE3` zu einem Blatt gehasht; eine Kette verbindet die Blätter in Reihenfolge, ein Merkle-Baum erlaubt den Beweis, dass ein einzelner Frame zur Wurzel gehört. Blätter und innere Knoten sind domänengetrennt, und ein ungerades letztes Blatt wird ohne Duplizierung eine Ebene nach oben gereicht.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] leafDigest(long tick, long mask)` | Hasht einen Eingabeframe zu einem Blatt. | `tick`: Simulationstick des Frames<br>`mask`: Eingabemaske | 32-Byte-Blatt | – |
| `static byte[] chainNext(byte[] previous, byte[] leaf)` | Verkettet einen Blatt-Digest an den bisherigen Kettenwert. | `previous`: bisheriger Kettenwert (für den ersten Frame ein 32-Byte-Nullwert)<br>`leaf`: Blatt des neuen Frames | neuer Kettenwert | – |
| `static byte[] root(List<byte[]> leaves)` | Berechnet die Merkle-Wurzel einer Blattliste. | `leaves`: Blätter in Reihenfolge | Wurzelhash; bei leerer Liste der BLAKE3-Hash einer leeren Eingabe | – |
| `static InputMerkleProof.Proof prove(List<byte[]> leaves, int index)` | Erzeugt den Inklusionsbeweis für ein Blatt. | `leaves`: alle Blätter<br>`index`: Index des zu beweisenden Blatts | Beweis | `IndexOutOfBoundsException`: wenn der Index außerhalb liegt |
| `static boolean verify(byte[] leaf, InputMerkleProof.Proof proof, byte[] root)` | Prüft, ob ein Blatt mit einem Beweis zur erwarteten Wurzel führt. | `leaf`: Blatt<br>`proof`: Inklusionsbeweis<br>`root`: erwartete Wurzel | `true`, wenn der Beweis gültig ist | – |

## `InputMerkleProof.Proof`

```text
static final record InputMerkleProof.Proof
```

Inklusionsbeweis für ein Blatt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `index` | `int` | Index des Blatts |
| `steps` | `List<InputMerkleProof.Step>` | Schritte von unten nach oben |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Proof(int index, List<InputMerkleProof.Step> steps)` | – | `index`<br>`steps` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int index()` | – | – | – | – |
| `List<InputMerkleProof.Step> steps()` | – | – | – | – |

## `InputMerkleProof.Step`

```text
static final record InputMerkleProof.Step
```

Schritt eines Beweises: Geschwisterhash und ob es links vom Pfad liegt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sibling` | `byte[]` | Hash des Geschwisterknotens |
| `siblingOnLeft` | `boolean` | `true`, wenn das Geschwister links steht |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Step(byte[] sibling, boolean siblingOnLeft)` | – | `sibling`<br>`siblingOnLeft` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `byte[] sibling()` | – | – | – | – |
| `boolean siblingOnLeft()` | – | – | – | – |

## `InputTape`

```text
final class InputTape
```

Deterministisches Input-Tape für Bewegungstests (`#1051`): zeichnet Eingabebitmasken samt Tick-Index auf und spielt sie headless wieder ab. Gespeichert werden nur Änderungen (Run-Length: `(tick, mask)`-Paare in aufsteigender Tick-Reihenfolge); `maskAt(long)` liefert die für einen Tick gültige Maske per Binärsuche. Zusätzlich kann das Tape Bewegungs-Snapshots (Position/Velocity als rohe IEEE-754-Bits) zu ausgewählten Ticks aufnehmen (`recordSnapshot(long, float[])`); `replay(Simulation, long)` prüft beim Abspielen jeden Snapshot bitgenau und meldet die erste Abweichung. Binärformat `KTP1` (Little Endian): Magic, Version, Länge, Anzahl Masken-Läufe, Anzahl Snapshots, Snapshot-Breite, Läufe (`long tick, long mask`), Snapshots (`long tick, int[] bits`), CRC32C.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAGIC` | `int` | `1263816753` | Magic des Binärformats (`"KTP1"`). |
| `VERSION` | `int` | `1` | Formatversion. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InputTape(int snapshotWidth)` | Erzeugt ein leeres Tape. | `snapshotWidth`: Floats je Bewegungs-Snapshot (`>= 1`) | `IllegalArgumentException`: wenn `snapshotWidth < 1` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void record(long tick, long mask)` | Zeichnet die Eingabe des nächsten Ticks auf; Ticks müssen lückenlos ab 0 aufgezeichnet werden. | `tick`: Tick-Index (`== length()`)<br>`mask`: Eingabebitmaske | – | `IllegalArgumentException`: wenn `tick != length()` |
| `void recordSnapshot(long tick, float[] state)` | Nimmt einen Bewegungs-Snapshot nach dem Tick `tick` auf (rohe Float-Bits). | `tick`: Tick-Index (aufsteigend)<br>`state`: Zustand der Länge `snapshotWidth()` | – | `IllegalArgumentException`: bei falscher Länge oder nicht aufsteigendem Tick |
| `long maskAt(long tick)` | Liefert die für einen Tick gültige Eingabemaske. | `tick`: Tick-Index (`0..length()-1`) | Maske | `IndexOutOfBoundsException`: wenn der Tick nicht aufgezeichnet wurde |
| `long length()` | Liefert die Anzahl aufgezeichneter Ticks. | – | Länge | – |
| `int runCount()` | Liefert die Anzahl gespeicherter Masken-Läufe (Änderungen). | – | Läufe | – |
| `int snapshotCount()` | Liefert die Anzahl gespeicherter Snapshots. | – | Snapshots | – |
| `int snapshotWidth()` | Liefert die Snapshot-Breite. | – | Floats je Snapshot | – |
| `InputTape.ReplayResult replay(InputTape.Simulation simulation, long ticks)` | Spielt die ersten `ticks` Ticks headless ab und prüft alle Snapshots in diesem Bereich bitgenau. | `simulation`: frisch initialisierte Simulation<br>`ticks`: abzuspielende Ticks (`<= length()`) | Replay-Ergebnis | `IllegalArgumentException`: wenn `ticks > length()` |
| `byte[] toBytes()` | Serialisiert das Tape ins Binärformat `KTP1`. | – | Bytes | – |
| `static InputTape fromBytes(byte[] bytes)` | Liest ein Tape aus dem Binärformat `KTP1`. | `bytes`: Bytes | Tape | `IllegalArgumentException`: bei falschem Magic, Version, Länge oder Prüfsumme |

## `InputTape.ReplayResult`

```text
static final record InputTape.ReplayResult
```

Ergebnis eines Replays.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `ticks` | `long` | abgespielte Ticks |
| `snapshots` | `int` | geprüfte Snapshots |
| `firstMismatch` | `long` | Tick des ersten abweichenden Snapshots oder `-1` |
| `finalState` | `float[]` | Bewegungszustand nach dem letzten Tick |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ReplayResult(long ticks, int snapshots, long firstMismatch, float[] finalState)` | – | `ticks`<br>`snapshots`<br>`firstMismatch`<br>`finalState` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean bitExact()` | Prüft auf exakte Bit-Gleichheit aller Snapshots. | – | `true`, wenn keine Abweichung auftrat | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long ticks()` | – | – | – | – |
| `int snapshots()` | – | – | – | – |
| `long firstMismatch()` | – | – | – | – |
| `float[] finalState()` | – | – | – | – |

## `InputTape.Simulation`

```text
static interface InputTape.Simulation
```

Headless-Simulation, die vom Tape gespeist wird.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void step(long tick, long mask)` | Simuliert einen festen Tick. | `tick`: Tick-Index<br>`mask`: Eingabebitmaske dieses Ticks | – | – |
| `void capture(float[] out)` | Schreibt den Bewegungszustand (z. B. `x, y, vx, vy`) in `out`. | `out`: Zielpuffer der Länge `InputTape#snapshotWidth()` | – | – |

## `InterestGrid`

```text
final class InterestGrid
```

Relevanz- und Interest-Management (`#5051`): Ein gleichmäßiges räumliches Gitter bestimmt pro Client (Betrachter mit Position, Radius und Sichtbarkeitsgruppen-Maske) die sichtbaren Entitäten. Unter einem Bandbreitenbudget wählt eine Prioritätsakkumulation je (Client, Entität) die zu sendenden Entitäten: Der Akkumulator wächst jeden Tick um `Priorität / (1 + Distanz / Zellgröße)`, gesendete Entitäten werden zurückgesetzt, daher verhungert keine relevante Entität.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InterestGrid(float cellSize)` | Erzeugt ein Gitter. | `cellSize`: Kantenlänge einer Zelle in Weltraumeinheiten | `IllegalArgumentException`: bei nicht positiver Zellgröße |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void put(int id, float x, float y, int groupMask, float priority, byte[] payload)` | Fügt eine Entität ein oder verschiebt/aktualisiert sie. | `id`: Entitäts-ID<br>`x`: Position X<br>`y`: Position Y<br>`groupMask`: Sichtbarkeitsgruppen<br>`priority`: Basispriorität (größer = häufiger)<br>`payload`: Nutzdaten | – | – |
| `void remove(int id)` | Entfernt eine Entität. | `id`: Entitäts-ID | – | – |
| `void setViewer(int clientId, float x, float y, float radius, int groupMask)` | Setzt oder aktualisiert den Betrachter eines Clients. | `clientId`: Client<br>`x`: Position X<br>`y`: Position Y<br>`radius`: Sichtradius<br>`groupMask`: sichtbare Gruppen (Bitmaske) | – | – |
| `void removeViewer(int clientId)` | Entfernt einen Client samt Akkumulatoren. | `clientId`: Client | – | – |
| `int[] relevant(int clientId)` | Relevante Entitäten eines Clients: innerhalb des Radius (Kreis) und mit gemeinsamer Sichtbarkeitsgruppe. | `clientId`: Client | aufsteigend sortierte Entitäts-IDs | `IllegalArgumentException`: bei unbekanntem Client |
| `InterestGrid.Selection select(int clientId, int budgetBytes)` | Wählt für einen Tick die zu sendenden Entitäten unter einem Byte-Budget (Prioritätsakkumulation). | `clientId`: Client<br>`budgetBytes`: Budget der serialisierten Aktualisierung in Bytes | Auswahl; gewählte Entitäten werden zurückgesetzt, übrige akkumulieren weiter | – |
| `byte[] encode(int[] entityIds)` | Serialisiert eine Aktualisierung (Anzahl, je Entität ID, Position und Nutzdaten). | `entityIds`: Entitäten | Bytes | – |
| `Map<Integer, InterestGrid.Entry> entries()` | Alle Entitäten in ID-Reihenfolge (zum Vergleich mit einem Brute-Force-Orakel). | – | Kopie der Einträge | – |
| `int size()` | Anzahl der Entitäten. | – | Anzahl | – |

## `InterestGrid.Entry`

```text
static final record InterestGrid.Entry
```

Zustand einer Entität im Gitter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Entitäts-ID |
| `x` | `float` | Position X |
| `y` | `float` | Position Y |
| `groupMask` | `int` | Sichtbarkeitsgruppen (Bitmaske) |
| `priority` | `float` | Basispriorität |
| `payload` | `byte[]` | Nutzdaten der Replikation |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(int id, float x, float y, int groupMask, float priority, byte[] payload)` | – | `id`<br>`x`<br>`y`<br>`groupMask`<br>`priority`<br>`payload` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `float x()` | – | – | – | – |
| `float y()` | – | – | – | – |
| `int groupMask()` | – | – | – | – |
| `float priority()` | – | – | – | – |
| `byte[] payload()` | – | – | – | – |

## `InterestGrid.Selection`

```text
static final record InterestGrid.Selection
```

Ergebnis einer Auswahl.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entityIds` | `int[]` | gewählte Entitäten (absteigend nach Akkumulator) |
| `bytes` | `int` | serialisierte Größe der Aktualisierung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Selection(int[] entityIds, int bytes)` | – | `entityIds`<br>`bytes` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int[] entityIds()` | – | – | – | – |
| `int bytes()` | – | – | – | – |

## `InterpolationBuffer`

```text
final class InterpolationBuffer
```

Snapshot-Interpolation für Fremd-Entitäten (`#5038`): rendert eine entfernte Größe (Vektor aus `double`) mit adaptivem Interpolationsverzug zwischen zwei Snapshots und extrapoliert bei Lücken. Der Verzug passt sich an Snapshot-Intervall und gemessenen Ankunfts-Jitter an (`2 × Intervall + 4 × Jitter`), sodass ein einzelner verlorener Snapshot überbrückt wird. Die Renderzeit läuft stetig (Anpassung höchstens `{@value #MAX_SLEW}` je Frame-Zeit), Verzugsänderungen erzeugen also keine Sprünge. Bei Datenmangel wird mit der letzten Geschwindigkeit höchstens `MAX_EXTRAPOLATION_SECONDS` extrapoliert; beim Wechsel zurück zur Interpolation wird eine entstandene Abweichung über wenige Frames ausgeblendet. Zeiten sind Sekunden; `sample` muss mit nicht abnehmender lokaler Zeit aufgerufen werden. Nicht thread-sicher.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_SLEW` | `double` | `0.05` | Maximaler relativer Anteil, um den die Renderzeit je Frame von der Echtzeit abweichen darf. |
| `MAX_EXTRAPOLATION_SECONDS` | `double` | `0.25` | Maximale Extrapolationsdauer in Sekunden; danach wird der letzte Wert gehalten. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InterpolationBuffer(int dimensions, double initialInterval)` | Erzeugt den Puffer. | `dimensions`: Anzahl der Werte je Snapshot<br>`initialInterval`: erwartetes Snapshot-Intervall in Sekunden (z. B. 0,05 bei 20 Hz) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void add(double serverTime, double receiveTime, double[] values)` | Nimmt einen empfangenen Snapshot auf; doppelte und ältere Zeitstempel innerhalb des Verlaufs werden ersetzt bzw. einsortiert. | `serverTime`: Zeitstempel des Servers in Sekunden<br>`receiveTime`: lokale Empfangszeit in Sekunden<br>`values`: Werte (Länge = Dimensionen) | – | – |
| `double currentDelay()` | Aktueller adaptiver Interpolationsverzug. | – | Verzug in Sekunden | – |
| `boolean isExtrapolating()` | Gibt an, ob der letzte `sample`-Aufruf extrapoliert hat. | – | `true` bei Extrapolation | – |
| `long extrapolatedFrames()` | Anzahl der Frames, in denen extrapoliert wurde. | – | Frame-Zähler | – |
| `double[] sample(double localTime)` | Berechnet den darzustellenden Wert für die lokale Zeit. | `localTime`: lokale Zeit in Sekunden (nicht abnehmend) | darzustellende Werte oder `null`, solange noch kein Snapshot vorliegt | – |

## `KeyDerivationVault`

```text
final class KeyDerivationVault implements AutoCloseable
```

Lokaler Schlüsseltresor (`#2240`): leitet Master-Schlüssel per `Argon2id` aus einer Passphrase ab oder bindet sie an den Plattform-Schlüsselbund (macOS Keychain, Windows DPAPI, Linux Secret Service). Ableitungen laufen immer auf dem eigenen Worker-Thread `{@value #WORKER_THREAD_NAME}`, nie auf dem Render-Thread; `deriveBlocking(char[], byte[])` verweigert den mit `bindRenderThread(Thread)` registrierten Thread. Im Headless-CI (`CI`, `GITHUB_ACTIONS`, `KAGAYAKI_TEST_KEYRING`) oder ohne verfügbaren OS-Schlüsselbund wählt `detectKeyring` den flüchtigen `TestKeyring`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DEFAULT_PARAMS` | `Argon2id.Params` | – | Standardkosten laut Ziel: `t=3, m=65536 KiB, p=1`, 32-Byte-Schlüssel. |
| `SERVICE` | `String` | `"KAGAYAKI"` | Dienstname im Schlüsselbund. |
| `WORKER_THREAD_NAME` | `String` | `"kagayaki-kdf"` | Name des Ableitungs-Threads. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KeyDerivationVault(KeyDerivationVault.Keyring keyring, Argon2id.Params params)` | Erzeugt einen Tresor. | `keyring`: Schlüsselbund-Backend<br>`params`: Argon2id-Kosten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KeyDerivationVault createDefault()` | Tresor mit `DEFAULT_PARAMS` und automatisch gewähltem Schlüsselbund der laufenden Umgebung. | – | Tresor | – |
| `static KeyDerivationVault.Keyring detectKeyring(Map<String, String> env, String osName, Predicate<String> commandAvailable)` | Wählt das Schlüsselbund-Backend: Headless-CI → `TestKeyring`; sonst der OS-Schlüsselbund, sofern das Werkzeug (und unter Linux eine D-Bus-Sitzung) verfügbar ist; andernfalls ebenfalls `TestKeyring`. | `env`: Umgebungsvariablen<br>`osName`: Wert von `os.name`<br>`commandAvailable`: prüft, ob ein Kommando im `PATH` liegt | gewähltes Backend | – |
| `KeyDerivationVault.Keyring keyring()` | Aktives Schlüsselbund-Backend. | – | Backend | – |
| `Argon2id.Params params()` | Argon2id-Kosten dieses Tresors. | – | Parameter | – |
| `void bindRenderThread(Thread thread)` | Registriert den Render-Thread, auf dem keine Ableitung laufen darf. | `thread`: Render-Thread | – | – |
| `CompletableFuture<byte[]> deriveFromPassphrase(char[] passphrase, byte[] salt)` | Leitet asynchron auf dem Worker-Thread einen Schlüssel aus einer Passphrase ab. Die Passphrase wird kopiert; der Aufrufer darf sein Array danach löschen. | `passphrase`: Passphrase<br>`salt`: Salt (≥ 8 Bytes) | Zukunft mit dem 32-Byte-Schlüssel (bzw. `params.tagLength()`) | – |
| `byte[] deriveBlocking(char[] passphrase, byte[] salt)` | Synchrone Ableitung für Worker-/Lade-Threads. | `passphrase`: Passphrase<br>`salt`: Salt | Schlüssel | `IllegalStateException`: auf dem registrierten Render-Thread |
| `CompletableFuture<byte[]> platformMasterKey(String account)` | Lädt asynchron den plattformgebundenen Master-Schlüssel eines Kontos aus dem Schlüsselbund oder legt einen neuen 32-Byte-Zufallsschlüssel an. | `account`: Konto (z. B. Profil-ID) | Zukunft mit dem Master-Schlüssel | – |
| `void close()` | Beendet den Worker-Thread. | – | – | – |

## `KeyDerivationVault.Keyring`

```text
static interface KeyDerivationVault.Keyring
```

Speicher für Master-Schlüssel.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String name()` | Name des Backends (Diagnose). | – | Backend-Name | – |
| `boolean isTestKeyring()` | Ob es sich um den flüchtigen Test-Schlüsselbund handelt. | – | `true` für `TestKeyring` | – |
| `Optional<byte[]> load(String service, String account)` | Lädt ein Geheimnis. | `service`: Dienst<br>`account`: Konto | Geheimnis, falls vorhanden | `IOException`: bei Backend-Fehlern |
| `void store(String service, String account, byte[] secret)` | Speichert (oder ersetzt) ein Geheimnis. | `service`: Dienst<br>`account`: Konto<br>`secret`: Geheimnis | – | `IOException`: bei Backend-Fehlern |

## `KeyDerivationVault.OsKeyring`

```text
static final class KeyDerivationVault.OsKeyring implements KeyDerivationVault.Keyring
```

Schlüsselbund des Betriebssystems über dessen Kommandozeilenwerkzeug. Geheimnisse werden Base64-kodiert übertragen; unter macOS steht das Geheimnis kurz in der Argumentliste von `security`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OsKeyring(KeyDerivationVault.Platform platform, Path dpapiDirectory)` | Erzeugt das Backend. | `platform`: Plattform<br>`dpapiDirectory`: Ablageverzeichnis der DPAPI-Blobs (nur Windows, sonst ignoriert) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `KeyDerivationVault.Platform platform()` | Plattform dieses Backends. | – | Plattform | – |
| `String name()` | – | – | – | – |
| `List<String> loadCommand(String service, String account)` | Kommandozeile zum Lesen eines Geheimnisses. | `service`: Dienst<br>`account`: Konto | Kommando und Argumente | – |
| `List<String> storeCommand(String service, String account, String secretBase64)` | Kommandozeile zum Speichern eines Geheimnisses (unter Linux/Windows kommt das Geheimnis über stdin). | `service`: Dienst<br>`account`: Konto<br>`secretBase64`: Base64-Geheimnis (nur macOS in der Argumentliste) | Kommando und Argumente | – |
| `Optional<byte[]> load(String service, String account)` | – | `service`<br>`account` | – | `IOException` |
| `void store(String service, String account, byte[] secret)` | – | `service`<br>`account`<br>`secret` | – | `IOException` |

## `KeyDerivationVault.Platform`

```text
static final enum KeyDerivationVault.Platform
```

Unterstützte Plattform-Schlüsselbunde.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MACOS` | macOS Keychain über `security`. |
| `WINDOWS` | Windows DPAPI (`CurrentUser`) über PowerShell, Blob im Benutzerprofil. |
| `LINUX` | Linux Secret Service über `secret-tool`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KeyDerivationVault.Platform[] values()` | – | – | – | – |
| `static KeyDerivationVault.Platform valueOf(String name)` | – | `name` | – | – |

## `KeyDerivationVault.TestKeyring`

```text
static final class KeyDerivationVault.TestKeyring implements KeyDerivationVault.Keyring
```

Flüchtiger In-Memory-Schlüsselbund für Headless-CI und Tests.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TestKeyring(String reason)` | Erzeugt einen leeren Test-Schlüsselbund. | `reason`: Grund der Auswahl (Diagnose) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String reason()` | Grund, aus dem dieser Schlüsselbund gewählt wurde. | – | Grund | – |
| `String name()` | – | – | – | – |
| `boolean isTestKeyring()` | – | – | – | – |
| `Optional<byte[]> load(String service, String account)` | – | `service`<br>`account` | – | – |
| `void store(String service, String account, byte[] secret)` | – | `service`<br>`account`<br>`secret` | – | – |

## `KeyedListReconciler`

```text
final class KeyedListReconciler<T, K, N>
```

Schlüsselbasierter Listen-Reconciler (`#1857`): gleicht eine Liste mit ihren Knoten ab. Knoten mit bekanntem Schlüssel bleiben dieselbe Instanz (Fokus und Animation bleiben erhalten); die längste aufsteigende Teilfolge der alten Positionen bleibt stehen, nur der Rest wird verschoben.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KeyedListReconciler(Function<? super T, ? extends K> key, Function<? super T, ? extends N> factory, BiConsumer<? super N, ? super T> updater)` | Erzeugt den Reconciler. | `key`: Schlüssel eines Elements<br>`factory`: erzeugt den Knoten eines neuen Elements<br>`updater`: aktualisiert den Knoten eines vorhandenen Elements | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<N> reconcile(List<? extends T> items, KeyedListReconciler.Host<N> host)` | Gleicht den Host mit `items` ab. | `items`: neue Liste<br>`host`: Container mit dem Stand des letzten Aufrufs | Knoten in neuer Reihenfolge | `IllegalArgumentException`: bei doppeltem Schlüssel |

## `KeyedListReconciler.Host`

```text
static interface KeyedListReconciler.Host<N>
```

Container, der die Änderungen ausführt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void insertBefore(N node, N before)` | Fügt einen neuen Knoten ein oder verschiebt einen vorhandenen. | `node`: Knoten<br>`before`: Nachfolger oder `null` für das Ende | – | – |
| `void remove(N node)` | Entfernt einen Knoten. | `node`: Knoten | – | – |

## `KeyedSaveContainer`

```text
final class KeyedSaveContainer
```

Verschlüsselter Save-Container mit `keyId` im Header (`#2243`), damit mehrere Schlüsselversionen gleichzeitig aktiv sein können. Format: `"KRSV" | Version 1 | int keyId | 12-Byte-Nonce | ChaCha20-Poly1305(Klartext)`; der komplette Header ist AAD, eine geänderte `keyId` scheitert daher an der Authentifizierung.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HEADER_LENGTH` | `int` | `21` | Headerlänge in Bytes. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] seal(int keyId, byte[] key, byte[] plaintext, SecureRandom random)` | Versiegelt einen Klartext. | `keyId`: Schlüsselversion<br>`key`: 32-Byte-Schlüssel dieser Version<br>`plaintext`: Klartext<br>`random`: Zufallsquelle für die Nonce | Container | `GeneralSecurityException`: bei Kryptofehlern |
| `static int keyId(byte[] container)` | Liest die Schlüsselversion aus dem Header. | `container`: Container | `keyId` | `GeneralSecurityException`: bei fehlendem oder fremdem Header |
| `static byte[] open(byte[] container, IntFunction<byte[]> keys)` | Öffnet einen Container mit dem Schlüssel seiner `keyId`. | `container`: Container<br>`keys`: liefert den Schlüssel zu einer `keyId` oder `null` | Klartext | `GeneralSecurityException`: bei unbekannter Version, falschem Schlüssel oder Manipulation |

## `KeyframeIntervalPolicy`

```text
final class KeyframeIntervalPolicy
```

Keyframe with binary deltas that starts a new keyframe by itself (`#2252`): when more than `{@value #MAX_DEPTH}` deltas would follow one base, or together they exceed half of its size. Every delta refers to the keyframe, so reading any save costs one delta however long the chain is. Not thread-safe.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAX_DEPTH` | `int` | `32` | Longest allowed delta chain. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KeyframeIntervalPolicy()` | Creates an empty chain. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void append(byte[] snapshot)` | Appends a save. | `snapshot`: serialized state | – | – |
| `byte[] read()` | Rebuilds the newest save from the keyframe and its delta. | – | serialized state | – |
| `int depth()` | Deltas after the current keyframe. | – | chain length | – |
| `int keyframes()` | Keyframes started so far. | – | count | – |

## `KeyRotationMigrator`

```text
final class KeyRotationMigrator
```

Unterbrechungssichere Umschlüsselung von Bestands-Saves (`#2243`). Jeder Slot ist ein `KeyedSaveContainer`. Die Rotation arbeitet je Slot per Copy-Verify-Swap: Klartext mit dem alten Schlüssel öffnen, mit dem neuen in `<slot>.rot.tmp` versiegeln und `fsync`en, die Temp-Datei zurücklesen und gegen den Klartext prüfen, dann per atomarem `rename` über den Slot legen. Ein Abbruch an beliebiger Stelle lässt den Slot daher entweder unverändert (alter Schlüssel) oder vollständig umgeschlüsselt (neuer Schlüssel); halbe Temp-Dateien werden beim nächsten Lauf entfernt. Solange alte `keyId`s aktiv bleiben, ist jeder Slot lesbar.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `TEMP_SUFFIX` | `String` | `".rot.tmp"` | Suffix der Temp-Datei während des Umschlüsselns. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KeyRotationMigrator(Map<Integer, byte[]> activeKeys, SecureRandom random)` | Erzeugt einen Migrator. | `activeKeys`: aktive Schlüssel je `keyId` (alte und neue Version)<br>`random`: Zufallsquelle für Nonces | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] read(Path slot)` | Liest einen Slot mit dem Schlüssel seiner Header-`keyId`. | `slot`: Slot-Datei | Klartext | `IOException`: bei Lesefehlern<br>`GeneralSecurityException`: bei unbekannter `keyId` oder Manipulation |
| `void write(Path slot, int keyId, byte[] plaintext)` | Schreibt einen Slot atomar mit der angegebenen Schlüsselversion. | `slot`: Slot-Datei<br>`keyId`: Schlüsselversion<br>`plaintext`: Klartext | – | `IOException`: bei Schreibfehlern<br>`GeneralSecurityException`: bei unbekannter `keyId` |
| `KeyRotationMigrator.Report rotate(List<Path> slots, int newKeyId)` | Schlüsselt alle Slots auf `newKeyId` um. | `slots`: Slot-Dateien<br>`newKeyId`: Ziel-Schlüsselversion | Bericht | `IOException`: bei Ein-/Ausgabefehlern<br>`GeneralSecurityException`: bei unbekannten Schlüsseln oder fehlgeschlagener Verifikation |
| `KeyRotationMigrator.Report rotate(List<Path> slots, int newKeyId, KeyRotationMigrator.ProgressHook hook)` | Schlüsselt alle Slots auf `newKeyId` um und meldet jede Phase an `hook`. | `slots`: Slot-Dateien<br>`newKeyId`: Ziel-Schlüsselversion<br>`hook`: Fortschritts-/Fehlerinjektions-Rückruf | Bericht | `IOException`: bei Ein-/Ausgabefehlern oder Abbruch durch `hook`<br>`GeneralSecurityException`: bei unbekannten Schlüsseln oder fehlgeschlagener Verifikation |
| `static Path tempFile(Path slot)` | Pfad der Temp-Datei eines Slots. | `slot`: Slot-Datei | `<slot>.rot.tmp` | – |

## `KeyRotationMigrator.Phase`

```text
static final enum KeyRotationMigrator.Phase
```

Phase innerhalb eines Slots (für Fortschritt und Fehlerinjektion).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `READ` | Slot gelesen und mit dem alten Schlüssel geöffnet. |
| `TEMP_WRITTEN` | Neuer Container in die Temp-Datei geschrieben und synchronisiert. |
| `VERIFIED` | Temp-Datei zurückgelesen und verifiziert. |
| `SWAPPED` | Temp-Datei atomar über den Slot gelegt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static KeyRotationMigrator.Phase[] values()` | – | – | – | – |
| `static KeyRotationMigrator.Phase valueOf(String name)` | – | `name` | – | – |

## `KeyRotationMigrator.ProgressHook`

```text
static interface KeyRotationMigrator.ProgressHook
```

Rückruf nach jeder Phase; eine Ausnahme bricht die Rotation ab.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void after(int slotIndex, Path slot, KeyRotationMigrator.Phase phase)` | Wird nach Abschluss einer Phase aufgerufen. | `slotIndex`: Index des Slots in der Rotationsliste<br>`slot`: Slot-Datei<br>`phase`: abgeschlossene Phase | – | `IOException`: bricht die Rotation ab |

## `KeyRotationMigrator.Report`

```text
static final record KeyRotationMigrator.Report
```

Ergebnis einer Rotation.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `rotated` | `int` | umgeschlüsselte Slots |
| `alreadyCurrent` | `int` | Slots, die schon die Ziel-`keyId` trugen |
| `staleTempFilesRemoved` | `int` | entfernte Reste eines abgebrochenen Laufs |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Report(int rotated, int alreadyCurrent, int staleTempFilesRemoved)` | – | `rotated`<br>`alreadyCurrent`<br>`staleTempFilesRemoved` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int rotated()` | – | – | – | – |
| `int alreadyCurrent()` | – | – | – | – |
| `int staleTempFilesRemoved()` | – | – | – | – |

## `KStateV2Codec`

```text
final class KStateV2Codec
```

Binäres `KStateV2`-Containerformat für Produktions-Snapshots (`#2222`). Layout (alle Ganzzahlen Little-Endian, Gesamtlänge ein Vielfaches von 64 Byte): Header (64 Byte): 0 "KST2" Magic 4 u16 formatVersion = 2 6 u16 flags = 0 8 u64 schemaFingerprint FNV-1a-64 über sortierte Schlüssel + Werttypen (oder vom Aufrufer) 16 u32 entryCount 20 u32 payloadLength 24 u32 payloadCrc32c 28 32 Byte reserviert = 0 60 u32 headerCrc32c CRC32C über die Bytes 0..59 Payload (ab Offset 64): je Eintrag LEB128-Schlüssellänge, UTF-8-Schlüssel, Typ-Tag, Wert (Ganzzahlen als ZigZag-LEB128, Gleitkomma als IEEE-754-Bits, Strings/Bytes mit LEB128-Länge), danach Null-Padding auf 64-Byte-Grenze. Schlüssel werden sortiert geschrieben, wodurch die Kodierung deterministisch ist (Voraussetzung für die Payload-Deduplizierung im `MerkleTimelineDag`). Hinweis: Das Ziel nennt `MemorySegment`; `java.lang.foreign` ist in Java 21 Preview-API, daher arbeitet die Referenz-Implementierung auf einem 64-Byte-alignierten `byte[]`-Layout mit identischem Header. Unterstützte Werttypen: `null`, `Boolean`, `Integer`, `Long`, `Float`, `Double`, `String` und `byte[]`. Instanzen sind nicht thread-sicher (wiederverwendeter Schreibpuffer).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HEADER_SIZE` | `int` | `64` | Header-Länge und Alignment in Byte. |
| `FORMAT_VERSION` | `int` | `2` | Formatversion im Header. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KStateV2Codec()` | Erzeugt einen Codec mit leerem Schreibpuffer. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] encode(Map<String, ?> state)` | Kodiert einen State mit automatisch berechnetem Schema-Fingerprint. | `state`: Schlüssel-Wert-Paare | 64-Byte-aligniertes `KST2`-Abbild | – |
| `byte[] encode(Map<String, ?> state, long schemaFingerprint)` | Kodiert einen State mit vorgegebenem Schema-Fingerprint. | `state`: Schlüssel-Wert-Paare<br>`schemaFingerprint`: Fingerprint des Aufrufer-Schemas | 64-Byte-aligniertes `KST2`-Abbild | – |
| `KStateV2Codec.Snapshot decode(byte[] data)` | Dekodiert und validiert ein `KST2`-Abbild. | `data`: Abbild | Fingerprint und Werte | `CorruptSaveHeaderException`: bei manipuliertem Header, falschen Längen oder Prüfsummen |
| `static byte[] leb128(long value)` | Kodiert einen vorzeichenlosen Wert als LEB128. | `value`: Wert (als vorzeichenlos interpretiert) | LEB128-Bytes | – |

## `KStateV2Codec.Snapshot`

```text
static final record KStateV2Codec.Snapshot
```

Ergebnis einer Dekodierung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `schemaFingerprint` | `long` | Schema-Fingerprint aus dem Header |
| `values` | `Map<String, Object>` | Werte in sortierter Schlüsselreihenfolge |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Snapshot(long schemaFingerprint, Map<String, Object> values)` | – | `schemaFingerprint`<br>`values` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long schemaFingerprint()` | – | – | – | – |
| `Map<String, Object> values()` | – | – | – | – |

## `LegacyV1SaveUpgrader`

```text
final class LegacyV1SaveUpgrader
```

Upgrades JSON saves of KAGAYAKI 1.x into `KStateV2` files (`#2311`). The original stays as `<name>.json.v1.bak`. Scalar variables become one typed key each, everything structured is kept as JSON text.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<Path> upgrade(Path savesDir)` | Upgrades every legacy save in a directory. Other JSON files are left alone. | `savesDir`: save directory | written `.kstate` files | `IOException`: if a legacy save cannot be read or written |
| `static JsonObject restore(byte[] image)` | Restores the JSON document of an upgraded save. | `image`: `KStateV2` bytes | same document as the legacy file | – |

## `LocalizationAdvancedServices`

```text
final class LocalizationAdvancedServices
```

Chapter 9 localization resolution services: regional locale fallback chains, culture-specific date/number formatting, drop-in `tl/<lang>/` language packs, localized asset swaps, idempotent context-annotated key extraction, deterministic hash IDs, Windows-1252/BOM decode recovery, glossary consistency checking, pronoun macros, and localized metadata lookups (`#0696`, `#0697`, `#0700`, `#0702`, `#0704`, `#0708`, `#0710`, `#0712`, `#0715`, `#0719`, `#0725`, `#0727`, `#0734`, `#0737`, `#0741`, `#0743`, `#0745`, `#0748`, `#0750`, `#0755`, `#0758`, `#0760`, `#0763`).

## `LocalizationAdvancedServices.DropInLanguagePackManager`

```text
static final class LocalizationAdvancedServices.DropInLanguagePackManager
```

Scans drop-in fan translation folders `tl/<lang>/`, validates `tl_version` hints, resolves localized image swaps (`assets/images/tl/<lang>/...`), and performs zero-loss live reloads (`#0700`, `#0702`, `#0743`, `#0755`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DropInLanguagePackManager()` | Creates a `DropInLanguagePackManager`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<LocalizationAdvancedServices.DropInLanguagePackManager.LanguagePackInfo> scanDropInLanguagePacks(Path projectRoot, String engineVersion)` | Scans `projectRoot/tl/` for external fan translation folders (`#0700`, `#0755`). | `projectRoot`: project directory<br>`engineVersion`: current engine version prefix (e.g. `"1.0"`) | list of discovered `LanguagePackInfo` entries | `IOException`: if directory scanning fails |
| `static String resolveLocalizedImageAsset(Path projectRoot, String language, String relativeImage)` | Resolves localized image asset override under `assets/images/tl/<lang>/<relPath>` falling back cleanly to base `assets/images/<relPath>` if missing (`#0702`). | `projectRoot`: project directory<br>`language`: active language<br>`relativeImage`: relative image path under `assets/images/` | relative asset path pointing to localized swap or base asset | – |

## `LocalizationAdvancedServices.DropInLanguagePackManager.LanguagePackInfo`

```text
static final record LocalizationAdvancedServices.DropInLanguagePackManager.LanguagePackInfo
```

Discovery report for a drop-in language directory (`#0700`, `#0755`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `language` | `String` | directory language name |
| `versionTag` | `String` | declared `tl_version` string |
| `versionWarning` | `String` | optional warning if pack targets an older engine release |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LanguagePackInfo(String language, String versionTag, String versionWarning)` | – | `language`<br>`versionTag`<br>`versionWarning` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String language()` | – | – | – | – |
| `String versionTag()` | – | – | – | – |
| `String versionWarning()` | – | – | – | – |

## `LocalizationAdvancedServices.RegionalLocaleResolver`

```text
static final class LocalizationAdvancedServices.RegionalLocaleResolver
```

Resolves regional language tag fallback chains (`de_AT -> de -> default`), suggests initial OS language at first boot, and formats dates/numbers strictly using explicit game `Locale` rather than OS defaults (`#0697`, `#0719`, `#0734`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `RegionalLocaleResolver()` | Creates a `RegionalLocaleResolver`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Locale toJavaLocale(String languageCode)` | Maps KAGAYAKI language code to Java `Locale`. | `languageCode`: game language code (e.g. `"deutsch"`, `"de_AT"`, `"en_GB"`) | matching `Locale` | – |
| `static String resolveBestLanguageMatch(String requestedTag, Set<String> availableLanguages, String fallbackDefault)` | Resolves most specific translation candidate along chain `region_code -> lang -> default` (`#0734`). | `requestedTag`: requested language tag (e.g. `"de_AT"`)<br>`availableLanguages`: languages with loaded translation bundles<br>`fallbackDefault`: project fallback default | best matching language identifier | – |
| `static String suggestFirstLaunchLanguage(Locale osLocale, Set<String> available, String defaultLang)` | Suggests first-boot language given OS system locale and project default (`#0719`). | `osLocale`: detected OS system locale<br>`available`: available project languages<br>`defaultLang`: default base language code | suggested startup language identifier | – |
| `static String formatTimestamp(Instant instant, String languageCode, ZoneId zoneId)` | Formats an instant strictly according to the explicit active game language (`#0697`). | `instant`: UTC timestamp<br>`languageCode`: game language identifier<br>`zoneId`: display time zone | localized date/time string | – |

## `LocalizationAdvancedServices.TranslationKeyAndMacroServices`

```text
static final class LocalizationAdvancedServices.TranslationKeyAndMacroServices
```

Provides deterministic hash IDs for duplicate phrases across scenes, idempotent context extraction, obsolete entry pruning, BOM/Windows-1252 encoding recovery, arbitrary-order variable templates, undefined placeholder checks, pronoun macros, and localized metadata lookups.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslationKeyAndMacroServices()` | Creates a `TranslationKeyAndMacroServices` helper. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String generateDeterministicLineId(String label, int sequence, String sourceText)` | Generates collision-free ID combining label, sequence ordinal, and SHA-256 text hash (`#0737`). | `label`: script label name<br>`sequence`: statement ordinal within label<br>`sourceText`: original line text | unique deterministic translation entry ID | – |
| `static List<TranslationEntry> mergeIdempotentEntries(Map<String, String> existingById, List<LocalizationAdvancedServices.TranslationKeyAndMacroServices.ExtractedSourceEntry> discoveredSources)` | Merges discovered project lines with existing translations idempotently without duplicating existing entries, preserving speaker/label translator context (`#0696`). | `existingById`: existing translations keyed by ID<br>`discoveredSources`: extracted source statements | merged ordered list of `TranslationEntry` | – |
| `static List<String> findObsoleteTranslationKeys(Set<String> existingIds, Set<String> activeIds)` | Identifies orphaned translation IDs whose source lines no longer exist (`#0712`). | `existingIds`: existing keys inside `tl/<lang>/`<br>`activeIds`: current active source keys | list of obsolete translation keys safe to archive/prune | – |
| `static String decodeTranslationBytesSafely(byte[] rawBytes)` | Decodes translation bytes gracefully: strips UTF-8 BOM if present, validates UTF-8 strictly, and falls back cleanly to Windows-1252 when a translator saved ANSI bytes (`#0745`). | `rawBytes`: file bytes | clean decoded UTF-8 string | – |
| `static String interpolateTemplate(String template, Map<String, Object> variables)` | Interpolates `[var]` placeholders regardless of target-language word ordering (`#0715`) and checks for undefined placeholder names (`#0741`). | `template`: localized template string<br>`variables`: state variable map | interpolated output string | – |
| `static List<String> findUndefinedPlaceholders(String translatedText, Set<String> validKeys)` | Lists placeholder variable names appearing in translated text that do not exist in `validKeys` (`#0741`). | `translatedText`: candidate translation text<br>`validKeys`: known state variable keys | list of undefined placeholder variable names | – |
| `static String applyPronounMacros(String text, String pronounProfile)` | Applies pronoun/honorific macro substitutions from `$pronoun` profile (`#0763`). | `text`: localized sentence containing `[subj]`, `[obj]`, `[poss]`<br>`pronounProfile`: `"he"`, `"she"`, or `"they"` | resolved text with grammatical pronouns | – |
| `static String resolveReadTrackingKey(String lineId, String activeLanguage, boolean sharedAcrossLanguages)` | Computes canonical seen-line tracking key respecting `PreferencesState` cross-language sharing (`#0760`). | `lineId`: stable dialogue line ID<br>`activeLanguage`: active language code<br>`sharedAcrossLanguages`: whether read history carries across languages | canonical persistent key | – |
| `static List<LocalizationAdvancedServices.TranslationKeyAndMacroServices.GlossaryViolation> auditGlossaryAndBrandNames(List<TranslationEntry> entries, Map<String, String> mandatoryTerms, Set<String> protectedBrandNames)` | Audits glossary term consistency (e.g. `Zauberspiegel -> Magic Mirror`) and brand name stopwords (`KAGAYAKI`, `Schneewittchen`, `Lena`) across translations (`#0727`, `#0758`). | `entries`: target language translation entries<br>`mandatoryTerms`: map of source term to required target translation<br>`protectedBrandNames`: brand names that must remain untranslated/unaltered | immutable list of `GlossaryViolation` warnings | – |

## `LocalizationAdvancedServices.TranslationKeyAndMacroServices.ExtractedSourceEntry`

```text
static final record LocalizationAdvancedServices.TranslationKeyAndMacroServices.ExtractedSourceEntry
```

Source entry used during idempotent translation export (`#0696`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | canonical entry ID |
| `sourceText` | `String` | original dialogue/UI text |
| `speakerId` | `String` | optional speaking character ID |
| `labelName` | `String` | enclosing script label name |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ExtractedSourceEntry(String id, String sourceText, String speakerId, String labelName)` | – | `id`<br>`sourceText`<br>`speakerId`<br>`labelName` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `String sourceText()` | – | – | – | – |
| `String speakerId()` | – | – | – | – |
| `String labelName()` | – | – | – | – |

## `LocalizationAdvancedServices.TranslationKeyAndMacroServices.GlossaryViolation`

```text
static final record LocalizationAdvancedServices.TranslationKeyAndMacroServices.GlossaryViolation
```

Glossary consistency violation (`#0727`, `#0758`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entryId` | `String` | failing translation entry ID |
| `term` | `String` | expected source term or protected brand stopword |
| `expectedTarget` | `String` | expected translated term |
| `message` | `String` | diagnostic LQA warning |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GlossaryViolation(String entryId, String term, String expectedTarget, String message)` | – | `entryId`<br>`term`<br>`expectedTarget`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String entryId()` | – | – | – | – |
| `String term()` | – | – | – | – |
| `String expectedTarget()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `LocalizationAdvancedServices.TranslationKeyAndMacroServices.LocalizedMetadataRegistry`

```text
static final class LocalizationAdvancedServices.TranslationKeyAndMacroServices.LocalizedMetadataRegistry
```

Multi-language metadata lookup supporting character names (`#0708`), multi-line codex entries &amp; language-specific search tags (`#0704`, `#0710`, `#0750`), chapter titles in saves (`#0725`), and localized About/Credits formatting (`#0748`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LocalizedMetadataRegistry()` | Creates an empty `LocalizedMetadataRegistry`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(String language, String key, String text)` | Registers a localized metadata string (e.g. `char.snow`, `chapter.1`, `codex.mirror`). | `language`: language code<br>`key`: metadata key<br>`text`: localized text (supports multi-line paragraphs) | – | – |
| `void registerCodexTags(String language, String codexId, List<String> tags)` | Registers language-specific codex search tags / synonyms (`#0750`). | `language`: language code<br>`codexId`: codex entry ID<br>`tags`: synonym search tags | – | – |
| `String resolve(String language, String key, String defaultValue)` | Resolves localized character name, chapter title, or multi-line codex text with fallback (`#0704`, `#0708`, `#0725`). | `language`: active language<br>`key`: metadata key<br>`defaultValue`: fallback text | translated string or `defaultValue` | – |
| `List<String> searchCodexIds(String language, String query)` | Searches codex titles, descriptions, and per-language synonym tags (`#0710`, `#0750`). | `language`: active language<br>`query`: search query string | matching codex IDs | – |
| `String formatAboutScreenText(String language, String engineVersion)` | Builds localized About/Credits text always embedding engine version (`#0748`). | `language`: active language<br>`engineVersion`: engine version string | formatted localized About text | – |

## `LocalizationManager`

```text
class LocalizationManager
```

Manages live runtime language switching, AST-free `TranslationBlock` / `TranslationEntry` indexing and lookup, and `tl/<lang>/` localized asset resolution. Thread-safe for concurrent access across script execution, UI screen layout, and asset loading. Language switching notifies registered listeners immediately without requiring an engine restart.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LocalizationManager()` | Creates a `LocalizationManager` initialized to the KAGAYAKI default language (`"deutsch"`). | – | – |
| `LocalizationManager(String defaultLanguage)` | Creates a `LocalizationManager` with an explicit default language identifier. | `defaultLanguage`: initial default language identifier (defaults to `"deutsch"` if null or blank) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setLanguage(String language)` | Switches the active runtime language immediately and notifies registered listeners if the language changed. | `language`: target language identifier (must not be null or blank) | – | `NullPointerException`: if `language` is `null`<br>`IllegalArgumentException`: if `language` is blank |
| `String getCurrentLanguage()` | Returns the currently active language identifier. | – | current language identifier | – |
| `String getDefaultLanguage()` | Returns the configured project default language identifier. | – | default language identifier | – |
| `void addLanguageChangeListener(Consumer<String> listener)` | Registers a listener notified whenever `setLanguage(String)` switches to a new language. | `listener`: consumer receiving the newly active language identifier | – | `NullPointerException`: if `listener` is `null` |
| `void removeLanguageChangeListener(Consumer<String> listener)` | Unregisters a previously added language change listener. | `listener`: listener to remove | – | – |
| `void indexTranslationBlocks(String projectDefaultLanguage, Collection<LocalizationManager.TranslationBlock> blocks)` | Indexes all `TranslationBlock` entries by both `(language, id)` and `(language, sourceText)`. Replaces any previously indexed project translations while preserving manually registered translations via `registerTranslation(String, String, String)` or `registerTranslation(String, TranslationEntry)`. Empty translation values (such as unedited template stubs) are skipped so dialogue and UI fall back cleanly to their original text. | `projectDefaultLanguage`: optional project default language identifier (nullable/blank to keep current)<br>`blocks`: collection of `TranslationBlock` entries to index | – | `NullPointerException`: if `blocks` is `null` |
| `void indexTranslations(String projectDefaultLanguage, Map<String, List<TranslationEntry>> entriesByLanguage)` | Indexes translation entries grouped by language identifier. Groups entries per language by `TranslationEntry#id()` into `TranslationBlock` instances and delegates to `indexTranslationBlocks(String, Collection)`. | `projectDefaultLanguage`: optional project default language identifier (nullable/blank to keep current)<br>`entriesByLanguage`: mapping from language identifier to ordered `TranslationEntry` list | – | `NullPointerException`: if `entriesByLanguage` is `null` |
| `void registerTranslation(String language, String keyOrOriginal, String translatedText)` | Registers or overrides a single translation entry for the specified language. | `language`: target language identifier<br>`keyOrOriginal`: dialogue line ID, UI key, or original source text<br>`translatedText`: translated text (passing `null` or empty string removes the override) | – | `NullPointerException`: if `language` or `keyOrOriginal` is `null`<br>`IllegalArgumentException`: if `language` is blank |
| `void registerTranslation(String language, TranslationEntry entry)` | Registers or removes a manual translation override from an AST-free `TranslationEntry`. Registers under `TranslationEntry#id()` (when non-blank and not `"strings"`) and `TranslationEntry#sourceText()` (when non-null). Passing a `null` or empty `TranslationEntry#translatedText()` removes matching overrides without polluting `getAvailableLanguages()`. | `language`: target language identifier (must not be null or blank)<br>`entry`: translation entry describing key/source and target text (must not be null) | – | `NullPointerException`: if `language` or `entry` is `null`<br>`IllegalArgumentException`: if `language` is blank |
| `String translateDialogue(String lineId, String originalText)` | Translates a dialogue line for the active language. Performs a fast O(1) fallback to `originalText` when the default language is active and no override translations have been registered for it. Otherwise checks registered and project-indexed translations by trimmed `lineId` first, then by `originalText`. | `lineId`: canonical dialogue line identifier (nullable)<br>`originalText`: original script dialogue text | translated text for the active language, or `originalText` if unavailable | – |
| `String translateDialogueTo(String language, String lineId, String originalText)` | Translates a dialogue line for any language, independent of the active one (`#2080`). | `language`: target language<br>`lineId`: canonical dialogue line identifier (nullable)<br>`originalText`: original script dialogue text | translated text, or `originalText` if unavailable | – |
| `String translateUi(String key, String fallbackText)` | Translates a UI string or menu label for the active language. Checks registered and project-indexed translations by `key` first, then by `fallbackText`, before falling back to `fallbackText`. | `key`: UI translation key or source string (nullable)<br>`fallbackText`: default text returned when no translation is registered | translated UI text, or `fallbackText` | – |
| `String resolveLocalizedAsset(Path projectRoot, String assetPath)` | Resolves a localized asset path under `tl/<lang>/` if a matching file exists on disk, otherwise returning the original `assetPath`. For example, given `"assets/images/title.png"` and active language `"en"`, checks `tl/en/assets/images/title.png` and `tl/en/images/title.png` in order before falling back to `"assets/images/title.png"`. | `projectRoot`: project root directory containing `assets/` and optional `tl/`<br>`assetPath`: relative original asset path | resolved localized relative path if present, otherwise original `assetPath` | – |
| `Set<String> getAvailableLanguages()` | Returns an immutable ordered set of all available languages (default language plus any languages discovered in indexed `TranslationBlock`s or manual registrations). | – | immutable set of language identifiers | – |

## `LocalizationManager.TranslationBlock`

```text
static final record LocalizationManager.TranslationBlock
```

AST-free translation block grouping entries for a language and optional block identifier.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `language` | `String` | target language identifier (must not be `null`) |
| `id` | `String` | block identifier (e.g., dialogue block ID or `"strings"`, nullable) |
| `entries` | `List<TranslationEntry>` | ordered list of translation entries in this block |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslationBlock(String language, String id, List<TranslationEntry> entries)` | Validates non-null `language` and defensively copies `entries`. | `language`<br>`id`<br>`entries` | `NullPointerException`: if `language` is `null` |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String language()` | – | – | – | – |
| `String id()` | – | – | – | – |
| `List<TranslationEntry> entries()` | – | – | – | – |

## `LwwElementSet`

```text
final class LwwElementSet<K, V>
```

Last-Writer-Wins-Element-Set für Multi-User-Co-Editing von `$`-Variablen (`#1221`). Jeder Eintrag trägt einen Zeitstempel aus Lamport-Zähler und Replik-Kennung; der größere Stempel gewinnt, Löschungen sind Grabsteine mit ebenfalls einem Stempel. Lokale Änderungen werden als Delta gesammelt und können an andere Repliken übertragen werden; das Einspielen ist idempotent und unabhängig von der Reihenfolge.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LwwElementSet(String replica)` | Erstellt ein leeres Set für eine Replik. | `replica`: eindeutige Replik-Kennung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void put(K key, V value)` | Setzt einen Wert lokal. | `key`: Schlüssel<br>`value`: Wert (nicht `null`) | – | – |
| `void remove(K key)` | Entfernt einen Schlüssel lokal (Grabstein). | `key`: Schlüssel | – | – |
| `Optional<V> get(K key)` | Liest den aktuellen Wert eines Schlüssels. | `key`: Schlüssel | Wert oder leer bei fehlendem Eintrag oder Grabstein | – |
| `List<LwwElementSet.Change<K, V>> drainChanges()` | Liefert alle lokal seit dem letzten Aufruf geschriebenen Änderungen und leert das Delta. | – | Änderungen in Schreibreihenfolge | – |
| `void apply(List<LwwElementSet.Change<K, V>> changes)` | Spielt Änderungen einer anderen Replik ein. Ein Eintrag wird nur überschrieben, wenn sein Stempel größer ist. | `changes`: Änderungen | – | – |
| `Map<K, V> view()` | Liefert alle sichtbaren Einträge (ohne Grabsteine). | – | unveränderliche Sicht auf Schlüssel und Werte | – |

## `LwwElementSet.Change`

```text
static final record LwwElementSet.Change<K, V>
```

Änderung eines Schlüssels für den Austausch zwischen Repliken.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `key` | `K` | Schlüssel |
| `entry` | `LwwElementSet.Entry<V>` | neuer Zustand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Change(K key, LwwElementSet.Entry<V> entry)` | – | `key`<br>`entry` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `K key()` | – | – | – | – |
| `LwwElementSet.Entry<V> entry()` | – | – | – | – |

## `LwwElementSet.Entry`

```text
static final record LwwElementSet.Entry<V>
```

Zustand eines Schlüssels; `value` ist `null` bei einem Grabstein.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `value` | `V` | Wert oder `null` |
| `stamp` | `LwwElementSet.Stamp` | Zeitstempel der letzten Änderung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(V value, LwwElementSet.Stamp stamp)` | – | `value`<br>`stamp` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `V value()` | – | – | – | – |
| `LwwElementSet.Stamp stamp()` | – | – | – | – |

## `LwwElementSet.Stamp`

```text
static final record LwwElementSet.Stamp implements Comparable<LwwElementSet.Stamp>
```

Zeitstempel eines Eintrags: Lamport-Zähler, bei Gleichstand Replik-Kennung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `counter` | `long` | Lamport-Zähler |
| `replica` | `String` | Replik-Kennung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Stamp(long counter, String replica)` | – | `counter`<br>`replica` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int compareTo(LwwElementSet.Stamp other)` | – | `other` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long counter()` | – | – | – | – |
| `String replica()` | – | – | – | – |

## `MergePolicy`

```text
@interface MergePolicy
```

Deklariert die Konfliktregel eines Zustandsfelds (`#2236`), Java-Gegenstück zur vJava-Zeile `@MergePolicy(SET_UNION) default entdeckte_cgs = ...`. Registrierung über `FieldMergePolicyRegistry#registerAnnotated(Class)`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `FieldMergePolicy value()` | Konfliktregel. | – | Regel | – |
| `String variable() default ""` | Variablenname; leer bedeutet Feldname. | – | Variablenname (mit oder ohne `$`) | – |

## `MerkleSyncClient`

```text
final class MerkleSyncClient
```

Inkrementelles Merkle-Sync-Protokoll für Save-Archive in Chunks von höchstens 64 KiB (`#2238`). Ein Save wird inhaltsdefiniert (Gear-Rolling-Hash, 16–64 KiB) in Chunks zerlegt; jeder Chunk ist per `BLAKE3` adressiert, die Merkle-Wurzel ist der Hash über alle Chunk-Hashes. Ein Upload läuft in vier Schritten: (1) Wurzelvergleich – identisch ⇒ nichts zu tun; (2) Aushandeln der fehlenden Chunk-Hashes; (3) Übertragung nur der fehlenden Chunks, wobei ein geänderter Chunk als Binär-Delta (Copy/Literal-Ops auf 32-Byte-Blockbasis) gegen einen Vorgänger-Chunk gesendet wird, den die Cloud nachweislich besitzt (Wurzel entspricht dem letzten eigenen Sync); (4) Commit des neuen Manifests. Die Cloud rekonstruiert jeden Delta-Chunk und prüft seinen Hash. Inhaltsdefinierte Schnitte sorgen dafür, dass Einfügungen nur benachbarte Chunks verändern.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_CHUNK` | `int` | `16384` | Minimale Chunkgröße. |
| `MAX_CHUNK` | `int` | `65536` | Maximale Chunkgröße (Transfer-Einheit). |
| `DELTA_BLOCK` | `int` | `32` | Blockgröße der Delta-Kodierung. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MerkleSyncClient(MerkleSyncClient.CloudEndpoint cloud)` | Erzeugt einen Client. | `cloud`: Gegenstelle | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static MerkleSyncClient.Manifest manifest(String saveName, byte[] data)` | Zerlegt Daten inhaltsdefiniert in Chunks von `MIN_CHUNK` bis `MAX_CHUNK` Byte. | `saveName`: Save-Name<br>`data`: Save-Bytes | Manifest | – |
| `MerkleSyncClient.UploadReport upload(String saveName, byte[] save)` | Lädt einen Save inkrementell hoch. | `saveName`: Save-Name<br>`save`: vollständige Save-Bytes | Upload-Statistik | – |
| `static byte[] encodeDelta(byte[] base, byte[] target)` | Kodiert `target` als Copy/Literal-Delta gegen `base`. | `base`: Basis-Bytes<br>`target`: Ziel-Bytes | Delta | – |
| `static byte[] applyDelta(byte[] base, byte[] delta)` | Wendet ein Delta auf eine Basis an. | `base`: Basis-Bytes<br>`delta`: Delta aus `encodeDelta` | rekonstruierte Ziel-Bytes | – |

## `MerkleSyncClient.ChunkRef`

```text
static final record MerkleSyncClient.ChunkRef
```

Referenz auf einen Chunk im Save.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `hash` | `ContentHash` | Inhaltsadresse |
| `offset` | `long` | Startposition |
| `length` | `int` | Länge in Byte |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ChunkRef(ContentHash hash, long offset, int length)` | – | `hash`<br>`offset`<br>`length` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `ContentHash hash()` | – | – | – | – |
| `long offset()` | – | – | – | – |
| `int length()` | – | – | – | – |

## `MerkleSyncClient.CloudEndpoint`

```text
static interface MerkleSyncClient.CloudEndpoint
```

Cloud-Gegenstelle des Protokolls.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<ContentHash> root(String saveName)` | Aktuelle Wurzel eines Saves. | `saveName`: Save-Name | Wurzel, falls vorhanden | – |
| `Set<ContentHash> missing(List<ContentHash> hashes)` | Aushandlung: welche der Hashes fehlen in der Cloud. | `hashes`: angebotene Chunk-Hashes | fehlende Hashes | – |
| `void putChunk(ContentHash hash, byte[] data)` | Speichert einen vollständigen Chunk. | `hash`: Inhaltsadresse<br>`data`: Chunk-Bytes | – | – |
| `void putDelta(ContentHash hash, ContentHash base, byte[] delta)` | Speichert einen Chunk als Delta gegen einen vorhandenen Basis-Chunk. | `hash`: Inhaltsadresse des Ziel-Chunks<br>`base`: vorhandener Basis-Chunk<br>`delta`: Delta-Bytes (`encodeDelta`) | – | – |
| `void commit(MerkleSyncClient.Manifest manifest)` | Übernimmt ein Manifest, dessen Chunks vollständig vorliegen. | `manifest`: Manifest | – | – |

## `MerkleSyncClient.InMemoryCloud`

```text
static final class MerkleSyncClient.InMemoryCloud implements MerkleSyncClient.CloudEndpoint
```

In-Memory-Cloud (Referenz-Server und Testgegenstelle). Alle Methoden sind `synchronized`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `InMemoryCloud()` | Erzeugt eine leere Cloud. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<ContentHash> root(String saveName)` | – | `saveName` | – | – |
| `Set<ContentHash> missing(List<ContentHash> hashes)` | – | `hashes` | – | – |
| `void putChunk(ContentHash hash, byte[] data)` | – | `hash`<br>`data` | – | – |
| `void putDelta(ContentHash hash, ContentHash base, byte[] delta)` | – | `hash`<br>`base`<br>`delta` | – | – |
| `void commit(MerkleSyncClient.Manifest manifest)` | – | `manifest` | – | – |
| `byte[] download(String saveName)` | Setzt einen Save aus den gespeicherten Chunks zusammen. | `saveName`: Save-Name | Save-Bytes | – |
| `long receivedPayloadBytes()` | Summe aller empfangenen Nutzdaten. | – | Bytes | – |

## `MerkleSyncClient.Manifest`

```text
static final record MerkleSyncClient.Manifest
```

Chunk-Manifest eines Saves.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `saveName` | `String` | Save-Name |
| `root` | `ContentHash` | Merkle-Wurzel |
| `chunks` | `List<MerkleSyncClient.ChunkRef>` | Chunks in Reihenfolge |
| `totalBytes` | `long` | Gesamtgröße |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Manifest(String saveName, ContentHash root, List<MerkleSyncClient.ChunkRef> chunks, long totalBytes)` | Kopiert die Chunk-Liste. | `saveName`: Save-Name<br>`root`: Wurzel<br>`chunks`: Chunks<br>`totalBytes`: Größe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String saveName()` | – | – | – | – |
| `ContentHash root()` | – | – | – | – |
| `List<MerkleSyncClient.ChunkRef> chunks()` | – | – | – | – |
| `long totalBytes()` | – | – | – | – |

## `MerkleSyncClient.UploadReport`

```text
static final record MerkleSyncClient.UploadReport
```

Statistik eines Uploads.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `totalChunks` | `int` | Chunks des Saves |
| `uploadedChunks` | `int` | übertragene Chunks |
| `deltaChunks` | `int` | davon als Delta übertragen |
| `payloadBytes` | `long` | hochgeladene Nutzdaten (Chunk- und Delta-Bytes) |
| `protocolBytes` | `long` | Protokoll-Overhead (Hash-Aushandlung, Manifest) in beide Richtungen |
| `root` | `ContentHash` | neue Merkle-Wurzel |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UploadReport(int totalChunks, int uploadedChunks, int deltaChunks, long payloadBytes, long protocolBytes, ContentHash root)` | – | `totalChunks`<br>`uploadedChunks`<br>`deltaChunks`<br>`payloadBytes`<br>`protocolBytes`<br>`root` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int totalChunks()` | – | – | – | – |
| `int uploadedChunks()` | – | – | – | – |
| `int deltaChunks()` | – | – | – | – |
| `long payloadBytes()` | – | – | – | – |
| `long protocolBytes()` | – | – | – | – |
| `ContentHash root()` | – | – | – | – |

## `MerkleTimelineDag`

```text
final class MerkleTimelineDag
```

Inhaltsadressierter Merkle-DAG für verzweigte Timeline-Save-Bäume (`#2224`). Jeder Story-Checkpoint ist ein unveränderlicher `TimelineNode`; Spielzustände werden als Payload unter ihrem `BLAKE3`-Hash genau einmal gespeichert. Konvergieren zwei Äste in einen identischen Zustand, teilen sich ihre Knoten automatisch denselben Payload. Zwei DAGs lassen sich per `importFrom(MerkleTimelineDag)` verlustfrei vereinigen (Grundlage des `ThreeWayMergeEngine`). Alle Methoden sind `synchronized`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MerkleTimelineDag()` | Erzeugt einen leeren DAG. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TimelineNode commit(byte[] payload, List<ContentHash> parents, TimelineNode.ChoiceEdge edge)` | Speichert einen Checkpoint mit beliebigem Payload. | `payload`: Zustands-Bytes (werden kopiert und dedupliziert)<br>`parents`: vorhandene Eltern-Knoten<br>`edge`: Choice-Kante | gespeicherter (oder bereits vorhandener, inhaltsgleicher) Knoten | – |
| `TimelineNode commitState(Map<String, ?> state, List<ContentHash> parents, TimelineNode.ChoiceEdge edge)` | Kodiert einen State deterministisch per `KStateV2Codec` und speichert ihn als Checkpoint. | `state`: Spielzustand<br>`parents`: vorhandene Eltern-Knoten<br>`edge`: Choice-Kante | gespeicherter Knoten | – |
| `Optional<TimelineNode> node(ContentHash id)` | Liefert einen Knoten. | `id`: Knoten-ID | Knoten, falls vorhanden | – |
| `Optional<byte[]> payload(ContentHash payloadHash)` | Liefert eine Kopie eines Payloads. | `payloadHash`: Payload-Hash | Payload-Bytes, falls vorhanden | – |
| `Map<String, Object> state(ContentHash nodeId)` | Dekodiert den Zustand eines Knotens (Payload muss im `KST2`-Format vorliegen). | `nodeId`: Knoten-ID | Zustand in sortierter Schlüsselreihenfolge | – |
| `int nodeCount()` | Anzahl gespeicherter Knoten. | – | Knotenzahl | – |
| `int payloadCount()` | Anzahl eindeutiger Payloads (nach Deduplizierung). | – | Payload-Zahl | – |
| `int generation(ContentHash nodeId)` | Generation eines Knotens (Wurzel = 0, sonst längster Pfad zur Wurzel). | `nodeId`: Knoten-ID | Generation | – |
| `Set<ContentHash> ancestors(ContentHash nodeId)` | Liefert alle Vorfahren inklusive des Knotens selbst. | `nodeId`: Knoten-ID | unveränderliche Vorfahrenmenge | – |
| `Optional<ContentHash> lowestCommonAncestor(ContentHash a, ContentHash b)` | Bestimmt den niedrigsten gemeinsamen Vorfahren (`LCA`) zweier Knoten. Bei mehreren besten gemeinsamen Vorfahren (Criss-Cross-Merges) gewinnt deterministisch die höchste Generation, danach der kleinste Hash. | `a`: erster Knoten<br>`b`: zweiter Knoten | LCA, falls die Knoten eine gemeinsame Historie haben | – |
| `int importFrom(MerkleTimelineDag other)` | Übernimmt alle Knoten und Payloads eines anderen DAGs (inhaltsadressierte Vereinigung). | `other`: Quell-DAG | Anzahl neu übernommener Knoten | – |
| `boolean verify()` | Prüft alle Payload- und Knoten-Hashes erneut. | – | `true`, wenn der DAG integer ist | – |
| `List<TimelineNode> nodesInTopologicalOrder()` | Liefert alle Knoten in Einfügereihenfolge; Eltern stehen stets vor ihren Kindern (topologisch sortiert). | – | unveränderliche Knotenliste | – |

## `Migrate`

```text
@interface Migrate
```

Markiert einen Migrations-Hook für ein versioniertes Struct/Enum (`#1039`), Gegenstück zu `@migrate(from=1, to=2)`. Die annotierte Methode hat die Signatur `Map<String, Object> name(Map<String, Object> fields)`: Sie erhält die Felder einer Instanz im Schema `from()` (veränderbare Kopie) und liefert die Felder im Schema `to()`. Registrierung über `StructSchemaRegistry#registerMigrations(Object)`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String type()` | Name des Structs/Enums. | – | Typname | – |
| `int from()` | Quellversion. | – | Version, aus der migriert wird | – |
| `int to()` | Zielversion. | – | Version, in die migriert wird (`> from`) | – |

## `MinigamePhysicsSnapshotAdapter`

```text
final class MinigamePhysicsSnapshotAdapter
```

Writes JOML values of a minigame into a state buffer and reads them back into existing objects, bit exact and without allocations (`#2331`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static void write(ByteBuffer out, Vector2f v)` | Writes a vector, 8 bytes. | `out`: buffer<br>`v`: value | – | – |
| `static void write(ByteBuffer out, Vector3f v)` | Writes a vector, 12 bytes. | `out`: buffer<br>`v`: value | – | – |
| `static void write(ByteBuffer out, Quaternionf q)` | Writes a rotation, 16 bytes. | `out`: buffer<br>`q`: value | – | – |
| `static void write(ByteBuffer out, Matrix4f m)` | Writes a matrix, 64 bytes in column major order. | `out`: buffer<br>`m`: value | – | – |
| `static void read(ByteBuffer in, Vector2f target)` | Reads a vector. | `in`: buffer<br>`target`: receives the value | – | – |
| `static void read(ByteBuffer in, Vector3f target)` | Reads a vector. | `in`: buffer<br>`target`: receives the value | – | – |
| `static void read(ByteBuffer in, Quaternionf target)` | Reads a rotation. | `in`: buffer<br>`target`: receives the value | – | – |
| `static void read(ByteBuffer in, Matrix4f target)` | Reads a matrix. | `in`: buffer<br>`target`: receives the value | – | – |

## `ModPayloadNamespaces`

```text
final class ModPayloadNamespaces
```

Separate save namespaces per mod, with an optional signature per payload (`#2290`). A mod only receives its `Namespace`; that handle has no access to core variables or other mods. This separates data, it is no sandbox for Java code.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModPayloadNamespaces()` | Creates an empty set. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void requireSignature(String modId, PublicKey key)` | Requires signed writes for a mod. | `modId`: mod id<br>`key`: its Ed25519 key | – | – |
| `ModPayloadNamespaces.Namespace namespace(String modId)` | Handle for one mod. | `modId`: mod id, not blank | namespace | – |

## `ModPayloadNamespaces.Namespace`

```text
final class ModPayloadNamespaces.Namespace
```

Access to one mod segment.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void put(String name, byte[] value, byte[] signature)` | Stores a value. | `name`: variable name<br>`value`: bytes<br>`signature`: signature over `signedBytes`, or `null` for unsigned mods | – | – |
| `byte[] signedBytes(String name, byte[] value)` | The bytes a mod signs. | `name`: variable name<br>`value`: bytes | length-prefixed mod id, name and value | – |
| `Optional<byte[]> get(String name)` | Reads a value. | `name`: variable name | copy of the value | – |

## `ModuleStateScopes`

```text
final class ModuleStateScopes
```

Isolierte State-Namespaces pro Modul (`#1110`): globale Kampagnenvariablen liegen im Namespace `GLOBAL`, kapitel- oder minispielspezifischer Zustand in eigenen Namespaces. `resetScope(String)` löscht ausschließlich den genannten Namespace.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `GLOBAL` | `String` | `"main"` | Name des globalen Hauptstory-Namespace; er kann nicht zurückgesetzt werden. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ModuleStateScopes()` | Erstellt einen leeren Speicher ohne Namespaces. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void set(String scope, String key, Object value)` | Schreibt einen Wert in einen Namespace. | `scope`: Namespace-Name (`[a-z][a-z0-9_]*`)<br>`key`: Schlüssel<br>`value`: Wert (nicht `null`) | – | – |
| `Optional<Object> get(String scope, String key)` | Liest einen Wert aus einem Namespace. | `scope`: Namespace-Name<br>`key`: Schlüssel | Wert oder leer | – |
| `void remove(String scope, String key)` | Entfernt einen Schlüssel aus einem Namespace. | `scope`: Namespace-Name<br>`key`: Schlüssel | – | – |
| `void resetScope(String scope)` | Setzt einen Namespace zurück und entfernt alle seine Schlüssel. Andere Namespaces bleiben unverändert. | `scope`: Namespace-Name | – | `IllegalArgumentException`: wenn der Hauptstory-Namespace (`GLOBAL`) gemeint ist |
| `Set<String> keys(String scope)` | Liefert die Schlüssel eines Namespace, sortiert. | `scope`: Namespace-Name | Schlüsselmenge (leer, falls unbekannt) | – |
| `Set<String> scopes()` | Liefert alle Namespaces mit mindestens einem Schlüssel, sortiert. | – | Namespace-Namen | – |

## `MoveCommandLog`

```text
final class MoveCommandLog
```

Event-sourced Befehlslog für 2D-Bewegungen in Puzzles (`#1109`): pro Spielzug werden nur die tatsächlich geänderten Positionen als Delta gespeichert. `undo()` setzt die Deltas in umgekehrter Reihenfolge zurück.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MoveCommandLog(int[] xs, int[] ys)` | Erstellt den Log über einer Startbelegung; die Arrays werden übernommen. | `xs`: X-Positionen aller Entitäten<br>`ys`: Y-Positionen aller Entitäten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void move(int entity, int dx, int dy)` | Verschiebt eine Entität um einen Schritt innerhalb des aktuellen Zugs. | `entity`: Index der Entität<br>`dx`: Verschiebung in X<br>`dy`: Verschiebung in Y | – | – |
| `void endTurn()` | Schließt den aktuellen Zug ab; leere Züge werden nicht gespeichert. | – | – | – |
| `boolean undo()` | Macht den letzten abgeschlossenen Zug rückgängig. | – | `true`, wenn ein Zug zurückgenommen wurde | – |
| `int turnCount()` | Liefert die Anzahl abgeschlossener, rücknehmbarer Züge. | – | Zuganzahl | – |
| `int x(int entity)` | Liefert die aktuelle X-Position einer Entität. | `entity`: Index der Entität | X-Position | – |
| `int y(int entity)` | Liefert die aktuelle Y-Position einer Entität. | `entity`: Index der Entität | Y-Position | – |

## `MoveCommandLog.Delta`

```text
static final record MoveCommandLog.Delta
```

Änderung der Position einer Entität in einem Zug.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `entity` | `int` | Index der Entität (Block oder Spieler) |
| `fromX` | `int` | X-Position vor dem Zug |
| `fromY` | `int` | Y-Position vor dem Zug |
| `toX` | `int` | X-Position nach dem Zug |
| `toY` | `int` | Y-Position nach dem Zug |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Delta(int entity, int fromX, int fromY, int toX, int toY)` | – | `entity`<br>`fromX`<br>`fromY`<br>`toX`<br>`toY` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int entity()` | – | – | – | – |
| `int fromX()` | – | – | – | – |
| `int fromY()` | – | – | – | – |
| `int toX()` | – | – | – | – |
| `int toY()` | – | – | – | – |

## `MultiCurrencyPrecisionLedger`

```text
final class MultiCurrencyPrecisionLedger
```

Append-only booking log for several currencies with exact amounts (`#2382`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MultiCurrencyPrecisionLedger()` | Creates an empty ledger. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void book(String currency, BigDecimal amount, String reason)` | Appends a booking. | `currency`: currency<br>`amount`: signed change<br>`reason`: reason id | – | – |
| `BigDecimal balance(String currency)` | Running balance. | `currency`: currency | balance | – |
| `BigDecimal recompute(String currency)` | Balance recomputed from the log. | `currency`: currency | sum of all bookings | – |
| `List<MultiCurrencyPrecisionLedger.Entry> entries()` | The log. | – | unmodifiable copy | – |

## `MultiCurrencyPrecisionLedger.Entry`

```text
static final record MultiCurrencyPrecisionLedger.Entry
```

One booking.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `currency` | `String` | currency or resource |
| `amount` | `BigDecimal` | signed change |
| `reason` | `String` | reason id |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(String currency, BigDecimal amount, String reason)` | Validates the parts. | `currency`<br>`amount`<br>`reason` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String currency()` | – | – | – | – |
| `BigDecimal amount()` | – | – | – | – |
| `String reason()` | – | – | – | – |

## `MultiTenantProfileKeyring`

```text
final class MultiTenantProfileKeyring
```

Separate salt and key per local player profile below one save directory (`#2343`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MultiTenantProfileKeyring(Path root, Argon2id.Params params)` | Opens the keyring. | `root`: save directory<br>`params`: cost of the key derivation | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] key(String profile, String password)` | Derives the key of a profile and creates its salt on first use. Nothing secret is stored. | `profile`: plain profile name<br>`password`: secret of this profile | 32 byte key | `IOException`: on file errors |

## `MultiValueRegister`

```text
final class MultiValueRegister<V>
```

Register that keeps both values after concurrent writes until one write has seen them (`#2320`). A map of slots to registers gives a CRDT map.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `MultiValueRegister()` | Creates an empty register. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void set(String device, V value)` | Writes a value that supersedes everything currently visible here. | `device`: writing device<br>`value`: value | – | – |
| `void merge(MultiValueRegister<V> other)` | Takes over the state of another replica. | `other`: other replica | – | – |
| `List<V> values()` | Current values; more than one means an unresolved conflict. | – | values | – |

## `NavPath`

```text
final class NavPath
```

Geschlossener Wegpunktpfad eines NPC mit Bogenlängen-Parametrisierung (`#1108`). Die Position wird über die zurückgelegte Bogenlänge bestimmt, nicht über den Wegpunktindex, sodass der Fortschritt über Szenenwechsel hinweg eindeutig bleibt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NavPath(float[] xs, float[] ys)` | Erstellt einen geschlossenen Pfad aus mindestens zwei Wegpunkten. | `xs`: X-Koordinaten der Wegpunkte<br>`ys`: Y-Koordinaten der Wegpunkte (gleiche Länge wie `xs`) | `IllegalArgumentException`: bei weniger als zwei Punkten oder ungleichen Arrays |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double length()` | Liefert die Gesamtlänge des geschlossenen Pfads. | – | Länge in Pixeln | – |
| `float[] pointAt(double arcLength)` | Liefert die Position bei einer Bogenlänge; Werte außerhalb werden modulo der Pfadlänge abgebildet. | `arcLength`: zurückgelegte Bogenlänge | Position als `{x, y}` | – |

## `NetEntityRegistry`

```text
final class NetEntityRegistry
```

Netzwerk-Entitäts-Spawning und -IDs (`#5048`): Jede Autorität (Peer) vergibt netzwerkweit eindeutige 64-Bit-IDs (`peerId << 32 | laufende Nummer`), spawnt Entitäten mit einer Prefab-Referenz und einem initialen Zustand als Bytes und serialisiert Spawn und Despawn als Nachrichten. Empfänger wenden die Nachrichten mit `apply(byte[])` an und erhalten damit identische IDs, Prefabs und Zustände.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NetEntityRegistry(int peerId, Set<String> knownPrefabs)` | Erzeugt eine Registry. | `peerId`: eindeutige Peer-Kennung dieser Autorität (Teil jeder vergebenen ID)<br>`knownPrefabs`: zulässige Prefab-Referenzen (leer = keine Prüfung) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `NetEntityRegistry.NetEntity spawn(String prefab, byte[] initialState)` | Spawnt lokal eine Entität mit neuer eindeutiger ID. | `prefab`: Prefab-Referenz<br>`initialState`: initialer Zustand | die neue Entität | `IllegalArgumentException`: bei unbekanntem Prefab |
| `boolean despawn(long id)` | Entfernt eine Entität lokal. | `id`: ID | `true`, wenn sie existierte | – |
| `static byte[] encodeSpawn(NetEntityRegistry.NetEntity entity)` | Serialisiert die Spawn-Nachricht einer Entität. | `entity`: Entität | Nachricht | – |
| `static byte[] encodeDespawn(long id)` | Serialisiert die Despawn-Nachricht einer Entität. | `id`: ID | Nachricht | – |
| `void apply(byte[] message)` | Wendet eine empfangene Spawn- oder Despawn-Nachricht an. Ein wiederholter identischer Spawn ist idempotent. | `message`: Nachricht | – | `IllegalArgumentException`: bei unbekanntem Nachrichtentyp, Prefab oder widersprüchlicher ID |
| `List<byte[]> snapshotMessages()` | Spawn-Nachrichten aller lebenden Entitäten in ID-Reihenfolge (für späte Beitritte). | – | Nachrichten | – |
| `NetEntityRegistry.NetEntity get(long id)` | Eine Entität nachschlagen. | `id`: ID | Entität oder `null` | – |
| `Map<Long, NetEntityRegistry.NetEntity> entities()` | Alle lebenden Entitäten in aufsteigender ID-Reihenfolge. | – | Kopie als unveränderliche Map | – |
| `int size()` | Anzahl lebender Entitäten. | – | Anzahl | – |

## `NetEntityRegistry.NetEntity`

```text
static final record NetEntityRegistry.NetEntity
```

Eine synchronisierte Entität.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `long` | netzwerkweit eindeutige ID |
| `prefab` | `String` | Prefab-Referenz |
| `initialState` | `byte[]` | initialer Zustand (defensiv kopiert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NetEntity(long id, String prefab, byte[] initialState)` | Kopiert den Zustand. | `id`: ID<br>`prefab`: Prefab<br>`initialState`: Zustand | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `byte[] initialState()` | Liefert eine Kopie des initialen Zustands. | – | Kopie des Zustands | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long id()` | – | – | – | – |
| `String prefab()` | – | – | – | – |

## `NpcNavProgress`

```text
final record NpcNavProgress
```

Persistierter Patrouillenfortschritt eines NPC (`#1108`): Wegpunktindex, Bogenlänge und verbleibende Pausenzeit.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `npcId` | `long` | stabile NPC-Kennung |
| `waypointIndex` | `int` | Index des zuletzt passierten Wegpunkts |
| `arcLength` | `double` | zurückgelegte Bogenlänge auf dem `NavPath` |
| `pauseRemaining` | `int` | verbleibende Pausenzeit in Ticks |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MAGIC` | `int` | `1263423537` | Format-Magic des Binärformats (`"KNP1"`). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `NpcNavProgress(long npcId, int waypointIndex, double arcLength, int pauseRemaining)` | – | `npcId`<br>`waypointIndex`<br>`arcLength`<br>`pauseRemaining` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] encodeAll(List<NpcNavProgress> progress)` | Kodiert eine Liste von Fortschritten. | `progress`: Fortschritte aller NPCs einer Szene | kodierte Bytes (Magic, Anzahl, je Eintrag fester Satz) | – |
| `static List<NpcNavProgress> decodeAll(byte[] data)` | Dekodiert eine mit `encodeAll(List)` erzeugte Liste. | `data`: kodierte Bytes | Fortschritte in gespeicherter Reihenfolge | `IllegalArgumentException`: bei falschem Magic |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long npcId()` | – | – | – | – |
| `int waypointIndex()` | – | – | – | – |
| `double arcLength()` | – | – | – | – |
| `int pauseRemaining()` | – | – | – | – |

## `ObjectiveTrigger`

```text
sealed interface ObjectiveTrigger
```

Reaktive Bindung eines Quest-Ziels an ein Eingangsereignis des `QuestEventBus` (`#4043`). Ein Trigger liefert je passendem Ereignis das Fortschritts-Inkrement (`0` = passt nicht). Dieselben Trigger dienen als Fehlschlag-Auslöser (`QuestDefinition.Objective#failTrigger()`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Class<? extends QuestEvent> eventType()` | Liefert den gebundenen Ereignistyp. | – | Ereignistyp | – |
| `int increment(QuestEvent event)` | Liefert das Inkrement für ein Ereignis. | `event`: Ereignis | Inkrement (`0`, wenn das Ereignis nicht passt) | – |

## `ObjectiveTrigger.DialogueFlagObjective`

```text
static final record ObjectiveTrigger.DialogueFlagObjective implements ObjectiveTrigger
```

Erfüllt, wenn ein Dialog-Flag auf `true` gesetzt wird.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `flag` | `String` | Flag-Name |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DialogueFlagObjective(String flag)` | Prüft die Komponenten. | `flag` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Class<? extends QuestEvent> eventType()` | – | – | – | – |
| `int increment(QuestEvent event)` | – | `event` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String flag()` | – | – | – | – |

## `ObjectiveTrigger.ItemObjective`

```text
static final record ObjectiveTrigger.ItemObjective implements ObjectiveTrigger
```

Zählt erhaltene Gegenstände.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `itemId` | `String` | Gegenstands-ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ItemObjective(String itemId)` | Prüft die Komponenten. | `itemId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Class<? extends QuestEvent> eventType()` | – | – | – | – |
| `int increment(QuestEvent event)` | – | `event` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String itemId()` | – | – | – | – |

## `ObjectiveTrigger.KillObjective`

```text
static final record ObjectiveTrigger.KillObjective implements ObjectiveTrigger
```

Zählt besiegte Entitäten, deren Typ oder ID `target` entspricht.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `target` | `String` | Entitätstyp oder -ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `KillObjective(String target)` | Prüft die Komponenten. | `target` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Class<? extends QuestEvent> eventType()` | – | – | – | – |
| `int increment(QuestEvent event)` | – | `event` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String target()` | – | – | – | – |

## `ObjectiveTrigger.LocationObjective`

```text
static final record ObjectiveTrigger.LocationObjective implements ObjectiveTrigger
```

Erfüllt beim Betreten eines Ortes.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `locationId` | `String` | Orts-ID |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LocationObjective(String locationId)` | Prüft die Komponenten. | `locationId` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Class<? extends QuestEvent> eventType()` | – | – | – | – |
| `int increment(QuestEvent event)` | – | `event` | – | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String locationId()` | – | – | – | – |

## `ObservableFilteredList`

```text
final class ObservableFilteredList<K, E> extends AbstractList<E>
```

Gefilterte und sortierte Sicht auf eine Liste (`#1860`). Eine Einzeländerung findet alte und neue Position per binärer Suche (`O(log n)` Vergleiche) statt neu zu sortieren. Elemente sind unveränderlich zu behandeln: Änderungen kommen als neue Instanz mit gleichem Schlüssel.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObservableFilteredList(Function<? super E, ? extends K> key, Predicate<? super E> filter, Comparator<? super E> comparator)` | Erzeugt eine leere Sicht. | `key`: stabiler Schlüssel eines Elements<br>`filter`: Prädikat<br>`comparator`: Sortierung; Gleichstände behalten die Einfügereihenfolge | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void addListener(ObservableFilteredList.Listener listener)` | Registriert einen Beobachter. | `listener`: Beobachter | – | – |
| `void upsert(E item)` | Fügt ein Element ein oder ersetzt das mit gleichem Schlüssel. | `item`: Element | – | – |
| `void removeKey(K itemKey)` | Entfernt ein Element. | `itemKey`: Schlüssel | – | – |
| `void sync(Collection<? extends E> source)` | Gleicht mit dem Stand der Quellliste ab; nur geänderte Elemente werden umsortiert. | `source`: Quellliste | – | – |
| `void sync(StateStore store, String path, Class<E> type)` | Gleicht mit einer Liste im `StateStore` ab; fehlt sie, wird die Sicht leer. | `store`: Variablen<br>`path`: Name der Listen-Variable<br>`type`: Elementtyp | – | – |
| `E get(int index)` | – | `index` | – | – |
| `int size()` | – | – | – | – |

## `ObservableFilteredList.Listener`

```text
static interface ObservableFilteredList.Listener
```

Beobachter einzelner Änderungen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void changed(int oldIndex, int newIndex)` | Ein Element hat die Sicht verlassen, betreten oder die Position gewechselt. | `oldIndex`: alte Position oder `-1`<br>`newIndex`: neue Position oder `-1` | – | – |

## `ObservedRemoveSet`

```text
final class ObservedRemoveSet<E>
```

Observed-remove set for cloud sync of collections (`#2273`). A remove only cancels the additions it has seen, so merging is commutative, associative and idempotent. Not thread-safe.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ObservedRemoveSet()` | Creates an empty set. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void add(E element)` | Adds an element. | `element`: element | – | – |
| `void remove(E element)` | Removes the additions of an element known here. | `element`: element | – | – |
| `void merge(ObservedRemoveSet<E> other)` | Takes over the state of another replica. | `other`: replica | – | – |
| `Set<E> elements()` | Present elements. | – | copy | – |

## `OfflineSyncOutboxQueue`

```text
final class OfflineSyncOutboxQueue implements AutoCloseable
```

Persistent outbox for sync operations with idempotency keys and jittered exponential backoff (`#2276`). Operations are journalled in a `WriteAheadSaveLog` and removed once the endpoint accepted them. A lost acknowledgement leads to a second send with the same key; the endpoint has to ignore known keys.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static OfflineSyncOutboxQueue open(Path file, DoubleSupplier random)` | Opens the outbox and restores unsent operations. | `file`: journal file<br>`random`: jitter source in `[0, 1)` | outbox | `IOException`: on file errors |
| `String enqueue(byte[] payload)` | Stores an operation durably. | `payload`: operation | its idempotency key | `IOException`: on file errors |
| `int flush(OfflineSyncOutboxQueue.Endpoint endpoint, long nowMillis)` | Sends pending operations in order unless a backoff is running. | `endpoint`: receiver<br>`nowMillis`: current time | number of operations acknowledged | `IOException`: if the journal cannot be written |
| `int size()` | Number of unsent operations. | – | count | – |
| `long nextAttemptMillis()` | Earliest time of the next attempt. | – | time in milliseconds, 0 if none is scheduled | – |
| `void close()` | – | – | – | `IOException` |

## `OfflineSyncOutboxQueue.Endpoint`

```text
static interface OfflineSyncOutboxQueue.Endpoint
```

Receiving side.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void apply(String key, byte[] payload)` | Applies one operation; must ignore a key it has already applied. | `key`: idempotency key<br>`payload`: operation | – | `IOException`: if unreachable or the answer got lost |

## `PersistentAccess`

```text
interface PersistentAccess
```

Contract for global cross-save persistent storage exposed as `persistent` inside `@->{ ... }<<` Java script blocks. Stores custom persistent variables, seen dialogue line hashes (for unread/read Skip), unlocked CG gallery entries, music tracks, reached story endings, and unlocked achievements.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void set(String key, Object value)` | Stores a global persistent variable. | `key`: property key<br>`value`: property value | – | – |
| `Object get(String key)` | Retrieves a global persistent variable or `null`. | `key`: property key | stored value or `null` | – |
| `Object getOrDefault(String key, Object defaultValue)` | Retrieves a global persistent variable or `defaultValue`. | `key`: property key<br>`defaultValue`: fallback value | stored or fallback value | – |
| `boolean has(String key)` | Returns whether `key` is defined in persistent storage. | `key`: property key | `true` if present | – |
| `void markLineRead(String lineId)` | Marks a dialogue line identifier as read across all save files. | `lineId`: canonical line identifier | – | – |
| `boolean isLineRead(String lineId)` | Returns whether a dialogue line identifier was previously read. | `lineId`: canonical line identifier | `true` if read | – |
| `void unlockCg(String cgId)` | Unlocks a CG gallery entry by ID. | `cgId`: CG identifier | – | – |
| `boolean isCgUnlocked(String cgId)` | Returns whether a CG gallery entry is unlocked. | `cgId`: CG identifier | `true` if unlocked | – |
| `void unlockTrack(String trackId)` | Unlocks a music room track by ID/path. | `trackId`: track identifier | – | – |
| `boolean isTrackUnlocked(String trackId)` | Returns whether a music room track is unlocked. | `trackId`: track identifier | `true` if unlocked | – |
| `void unlockEnding(String endingId)` | Records a reached story ending by ID. | `endingId`: ending identifier | – | – |
| `boolean isEndingUnlocked(String endingId)` | Returns whether a story ending has been reached. | `endingId`: ending identifier | `true` if reached | – |
| `void unlockAchievement(String achievementId)` | Unlocks an achievement by ID. | `achievementId`: achievement identifier | – | – |
| `boolean isAchievementUnlocked(String achievementId)` | Returns whether an achievement is unlocked. | `achievementId`: achievement identifier | `true` if unlocked | – |
| `Set<String> getUnlockedCgs()` | Returns an immutable view of unlocked CG IDs. | – | immutable view of unlocked CG IDs | – |
| `Set<String> getUnlockedTracks()` | Returns an immutable view of unlocked track IDs. | – | immutable view of unlocked track IDs | – |
| `Set<String> getUnlockedEndings()` | Returns an immutable view of unlocked ending IDs. | – | immutable view of unlocked ending IDs | – |
| `Set<String> getUnlockedAchievements()` | Returns an immutable view of unlocked achievement IDs. | – | immutable view of unlocked achievement IDs | – |

## `PersistentRedBlackTree`

```text
final class PersistentRedBlackTree<K extends Comparable<? super K>, V>
```

Immutable sorted map as left-leaning red-black tree with path copying (`#2313`). Reads allocate nothing.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static <K extends Comparable<? super K>, V> PersistentRedBlackTree<K, V> empty()` | The empty map. | – | empty map | – |
| `int size()` | Number of entries. | – | size | – |
| `V get(K key)` | Looks a key up. | `key`: key | value or `null` | – |
| `PersistentRedBlackTree<K, V> put(K key, V value)` | Adds or replaces an entry. | `key`: key<br>`value`: value | new map | – |
| `PersistentRedBlackTree<K, V> remove(K key)` | Removes a key. | `key`: key | new map, or this one if the key is absent | – |
| `void forRange(K from, K to, BiConsumer<? super K, ? super V> action)` | Visits the entries from `from` (inclusive) to `to` (exclusive) in order. | `from`: lower bound<br>`to`: upper bound<br>`action`: receiver | – | – |

## `PersistentState`

```text
final class PersistentState implements PersistentAccess
```

Tier 3 cross-save persistent storage implementing `PersistentAccess` and backed by GZIP-compressed JSON at `saves/persistent.dat`. Persists global custom properties, read dialogue line IDs, unlocked CGs, music room tracks, reached endings, and unlocked achievements atomically across save slots and game sessions.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `FILE_NAME` | `String` | `"persistent.dat"` | Standard persistent storage file name inside the saves directory. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PersistentState()` | Creates an empty `PersistentState`. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PersistentState load(Path savesDir)` | Loads persistent data from `savesDir/persistent.dat`, returning a fresh instance if the file does not exist yet. | `savesDir`: saves directory path (must not be `null`) | loaded or fresh `PersistentState` | `IOException`: if the file exists but cannot be read, decompressed, or parsed |
| `static PersistentState load(Path savesDir, ClassLoader optionalUserClassLoader)` | Loads persistent data from `savesDir/persistent.dat` with an optional user classloader for custom serialized classes, returning a fresh instance if the file does not exist yet. | `savesDir`: saves directory path (must not be `null`)<br>`optionalUserClassLoader`: optional classloader for `__vjavaClass` objects (nullable) | loaded or fresh `PersistentState` | `IOException`: if the file exists but cannot be read, decompressed, or parsed |
| `void bindSavesDir(Path savesDir)` | Binds this `PersistentState` to `savesDir` so critical unlocks and flags flush immediately to disk without requiring an explicit save call. | `savesDir`: saves directory path (nullable to disable auto-flush) | – | – |
| `Path getBoundSavesDir()` | Returns the bound saves directory used for immediate unlock flushing, if any. | – | bound saves directory path, or `null` | – |
| `void save(Path savesDir)` | Atomically writes all persistent data as GZIP-compressed JSON to `savesDir/persistent.dat`. | `savesDir`: saves directory path (must not be `null`) | – | `IOException`: if creating directories or writing/moving the file fails |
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
| `Set<String> getReadLines()` | Returns an immutable view of all read dialogue line identifiers. | – | immutable view of all read dialogue line identifiers | – |
| `Map<String, Object> getDataSnapshot()` | Returns an immutable copy of all custom persistent key-value pairs. | – | immutable copy of all custom persistent key-value pairs | – |
| `void clear()` | Clears all stored persistent variables, read line records, and unlocks in memory. | – | – | – |
