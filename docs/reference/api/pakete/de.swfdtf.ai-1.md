# `de.swfdtf.ai`: AabbOccluder bis UtilityAction

<!-- Erzeugt von ./gradlew generateApiReference. Nicht von Hand ändern. -->

[Alle Pakete](index.md)

## `AabbOccluder`

```text
final class AabbOccluder implements SightOccluder
```

Achsenparalleler Quader als Sichtokkluder (`#4438`), z. B. Wand oder halbhohe Deckung.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AabbOccluder(double minX, double minY, double minZ, double maxX, double maxY, double maxZ)` | Legt den Quader über seine Eckpunkte fest. | `minX`: Minimum x<br>`minY`: Minimum y<br>`minZ`: Minimum z<br>`maxX`: Maximum x<br>`maxY`: Maximum y<br>`maxZ`: Maximum z | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean blocks(double ox, double oy, double oz, double tx, double ty, double tz)` | `{@inheritDoc}` | `ox`<br>`oy`<br>`oz`<br>`tx`<br>`ty`<br>`tz` | – | – |

## `AabbSoundOcclusion`

```text
final class AabbSoundOcclusion implements SoundOcclusion
```

Wände als Quader mit Material für die Schalldämpfung (`#4439`). Jede Wand, die der Schallpfad durchquert, addiert ihren Materialverlust.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AabbSoundOcclusion()` | Legt eine leere Wandmenge an. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AabbSoundOcclusion addWall(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, SoundMaterial material)` | Fügt eine Wand hinzu. | `minX`: Minimum x<br>`minY`: Minimum y<br>`minZ`: Minimum z<br>`maxX`: Maximum x<br>`maxY`: Maximum y<br>`maxZ`: Maximum z<br>`material`: Material der Wand | diese Instanz zum Verketten | – |
| `double lossDb(double sx, double sy, double sz, double lx, double ly, double lz)` | `{@inheritDoc}` | `sx`<br>`sy`<br>`sz`<br>`lx`<br>`ly`<br>`lz` | – | – |

## `AgentKdTree`

```text
final class AgentKdTree
```

Array-basierter 2D-KD-Baum über Agentenpositionen für die ORCA-Nachbarschaftssuche (`#4427`). Aufbau teilt jeweils die längere Achse der Bounding-Box in der Mitte (wie RVO2); Abfragen liefern die nächsten Nachbarn innerhalb eines Radius aufsteigend nach Abstand. Nach dem ersten Aufbau allokationsfrei.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AgentKdTree()` | Erzeugt einen leeren Baum. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void build(double[] x, double[] y, int count)` | Baut den Baum neu auf. | `x`: x-Koordinaten<br>`y`: y-Koordinaten<br>`count`: Anzahl der Agenten | – | – |
| `int queryNeighbors(int agent, double rangeSq, int max, int[] outIndex, double[] outDistSq)` | Sucht die nächsten Nachbarn eines Agenten. | `agent`: Agentenindex (wird ausgelassen)<br>`rangeSq`: quadrierter Suchradius<br>`max`: maximale Anzahl Nachbarn<br>`outIndex`: Ausgabe Nachbarindizes (Länge &gt;= `max`)<br>`outDistSq`: Ausgabe quadrierte Abstände (Länge &gt;= `max`) | Anzahl gefundener Nachbarn, aufsteigend nach Abstand sortiert | – |

## `AiAccessDeniedException`

```text
final class AiAccessDeniedException extends RuntimeException
```

Wird geworfen, wenn kein freigegebener Anbieter eine Anfrage bedienen darf (`#6022`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AiAccessDeniedException(String message)` | Erzeugt die Ausnahme. | `message`: Meldung | – |

## `AiCapability`

```text
final enum AiCapability
```

Fähigkeiten, die ein `AiProvider` anbieten kann (`#6022`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `TEXT_GENERATION` | Text-/Sprachmodell (Dialogentwürfe, Übersetzungen …). |
| `IMAGE_GENERATION` | Bildmodell (Hintergründe, Sprite-Entwürfe …). |
| `SPEECH_SYNTHESIS` | Sprachsynthese (Text → Audio). |
| `SPEECH_RECOGNITION` | Spracherkennung (Audio → Text). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AiCapability[] values()` | – | – | – | – |
| `static AiCapability valueOf(String name)` | – | `name` | – | – |

## `AiCreditsSection`

```text
final class AiCreditsSection
```

Erzeugt den Abspann-Abschnitt, der KI-unterstützte Assets aus ihren Herkunftsdaten transparent benennt (`#6043`). Die Zeilen werden aus den `.vmeta`-Sidecars eines Projekts gelesen, nicht aus Angaben von Hand. Das Ergebnis ist nur die Textliste; die Einbindung als Abschnitt im Abspann (`ui.CreditsScreen`) liegt beim Aufrufer, weil das Paket `ai` nur von `assets` abhängen darf.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HEADING` | `String` | `"KI-Unterstützung"` | Überschrift des Abspann-Abschnitts. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<String> lines(Map<String, AssetMeta> assetsByPath)` | Erzeugt eine Abspann-Zeile je KI-Asset. | `assetsByPath`: Assets nach relativem Pfad; Einträge ohne Herkunftsdaten werden übersprungen | Zeilen in Reihenfolge der Pfade, leer wenn kein KI-Asset vorliegt | `NullPointerException`: wenn `assetsByPath` `null` ist |
| `static List<String> scanProject(Path projectRoot)` | Liest alle `.vmeta`-Sidecars eines Projekts und erzeugt daraus die Abspann-Zeilen. | `projectRoot`: Wurzelverzeichnis des Projekts | Abspann-Zeilen, leer wenn kein KI-Asset vorliegt | `IOException`: wenn das Projekt oder ein Sidecar nicht gelesen werden kann |

## `AiEditKind`

```text
final enum AiEditKind
```

Bearbeitungsart eines KI-Assets mit C2PA-Abbildung (`#6025`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `GENERATED` | Vollständig von einem Modell erzeugt. |
| `MODIFIED` | Bestehendes Asset durch ein Modell verändert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AiEditKind[] values()` | – | – | – | – |
| `static AiEditKind valueOf(String name)` | – | `name` | – | – |
| `String c2paAction()` | C2PA-Aktionsbezeichner. | – | z. B. `c2pa.created` | – |
| `String digitalSourceType()` | IPTC-`digitalSourceType` für C2PA. | – | IPTC-URI | – |

## `AiLodBudgeter`

```text
final class AiLodBudgeter
```

KI-LOD-Budgeter (`#4450`): wählt je Agent und Frame die Tick-Frequenz nach Kamera-Distanz, Sichtkegel und Quest-Relevanz und begrenzt die KI-Zeit je Frame. Stufen: quest-relevant oder näher als `nearRadius` → 60 Hz (auch hinter der Kamera); bis `midRadius` im Sichtkegel 15 Hz, außerhalb 2 Hz; bis `farRadius` im Sichtkegel 2 Hz; sonst eingefroren. Agenten der Stufe `AiLodTier#FULL` werden immer zuerst und ohne Budgetgrenze getickt, ihre Reaktionszeit hängt also nicht von der Zahl der übrigen Agenten ab. Die übrigen fälligen Ticks laufen nur, solange das Budget reicht; Verschobenes kommt im nächsten Frame in Umlaufreihenfolge zuerst an die Reihe (kein Verhungern). Reichen allein die nahen Agenten über das Budget hinaus, wird es überschritten. `update` allokiert nichts. Nicht thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AiLodBudgeter(int agentCount, float nearRadius, float midRadius, float farRadius, float viewHalfAngleDegrees, long budgetNanos, LongSupplier clock)` | Erzeugt den Budgeter. | `agentCount`: Zahl der Agenten<br>`nearRadius`: Radius voller Simulation<br>`midRadius`: Radius reduzierter Simulation<br>`farRadius`: Radius, hinter dem eingefroren wird<br>`viewHalfAngleDegrees`: halber Öffnungswinkel des Sichtkegels<br>`budgetNanos`: KI-Zeitbudget je Frame<br>`clock`: Nanosekunden-Uhr, etwa `System::nanoTime` | `IllegalArgumentException`: bei nicht aufsteigenden Radien oder nicht positivem Budget |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setPosition(int agent, float px, float py)` | Setzt die Position eines Agenten. | `agent`: Agentenindex<br>`px`: X<br>`py`: Y | – | – |
| `void setQuestRelevant(int agent, boolean relevant)` | Markiert einen Agenten als quest-relevant (immer 60 Hz). | `agent`: Agentenindex<br>`relevant`: Relevanz | – | – |
| `void setCamera(float px, float py, float lookX, float lookY)` | Setzt Kameraposition und Blickrichtung. | `px`: X<br>`py`: Y<br>`lookX`: Blickrichtung X<br>`lookY`: Blickrichtung Y | – | – |
| `int update(AiLodBudgeter.TickHandler handler)` | Verarbeitet ein Frame: klassifiziert alle Agenten und tickt die fälligen. | `handler`: KI-Tick | Zahl ausgeführter Ticks | – |
| `AiLodTier tier(int agent)` | Stufe eines Agenten im letzten Frame. | `agent`: Agentenindex | Stufe | – |
| `int deferredCount()` | Zahl der im letzten Frame wegen des Budgets verschobenen Ticks. | – | verschobene Ticks | – |

## `AiLodBudgeter.TickHandler`

```text
static interface AiLodBudgeter.TickHandler
```

Rückruf für den KI-Tick eines Agenten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void tick(int agent, int elapsedFrames)` | Führt die KI eines Agenten aus. | `agent`: Agentenindex<br>`elapsedFrames`: Frames seit dem letzten Tick dieses Agenten (mindestens 1) | – | – |

## `AiLodTier`

```text
final enum AiLodTier
```

Simulationsstufe eines Agenten (`#4450`) bei einer Bildrate von 60 Hz.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FULL` | 60 Hz: jedes Frame. |
| `REDUCED` | 15 Hz: jedes vierte Frame. |
| `SPARSE` | 2 Hz: jedes dreißigste Frame. |
| `FROZEN` | Eingefroren: kein Tick. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AiLodTier[] values()` | – | – | – | – |
| `static AiLodTier valueOf(String name)` | – | `name` | – | – |
| `int interval()` | Abstand zweier Ticks in Frames. | – | Intervall; `0` für `FROZEN` | – |

## `AiProjectPolicy`

```text
final record AiProjectPolicy
```

Projektfreigabe für KI-Anbieter (`#6022`): Cloud-Anbieter sind standardmäßig gesperrt und nur aktiv, wenn das Projekt Cloud-Nutzung ausdrücklich erlaubt und den Anbieter namentlich freigibt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `cloudAllowed` | `boolean` | ausdrückliche Projektfreigabe für entfernte Anbieter |
| `allowedRemoteProviders` | `Set<String>` | namentlich freigegebene entfernte Anbieter-IDs |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `LOCAL_ONLY` | `AiProjectPolicy` | – | Standard: nur lokale Anbieter. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AiProjectPolicy(boolean cloudAllowed, Set<String> allowedRemoteProviders)` | Prüft und kopiert die Komponenten. | `cloudAllowed`: ausdrückliche Projektfreigabe<br>`allowedRemoteProviders`: freigegebene entfernte Anbieter-IDs | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AiProjectPolicy allowCloud(String... providerIds)` | Erzeugt eine Freigabe für die genannten Cloud-Anbieter. | `providerIds`: freigegebene Anbieter-IDs | Richtlinie | – |
| `boolean permits(AiProvider provider)` | Prüft, ob ein Anbieter benutzt werden darf. | `provider`: Anbieter | `true` für lokale oder ausdrücklich freigegebene entfernte Anbieter | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean cloudAllowed()` | – | – | – | – |
| `Set<String> allowedRemoteProviders()` | – | – | – | – |

## `AiProvenance`

```text
final record AiProvenance
```

Herkunftsdaten eines KI-erzeugten oder -veränderten Assets (`#6025`). Gespeichert werden Anbieter, Modell, Version, Zeitpunkt und Bearbeitungsart als Einstellungen `ai.provenance.*` in der `.vmeta`-Sidecar (`AssetMeta`); vorhandene GUID, Importer-ID und übrige Einstellungen bleiben erhalten. Der C2PA-Export erfolgt über `C2paManifest`.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `providerId` | `String` | Anbieter-ID |
| `model` | `String` | Modellname |
| `modelVersion` | `String` | Modellversion |
| `timestamp` | `Instant` | Zeitpunkt der Erzeugung/Bearbeitung |
| `editKind` | `AiEditKind` | Bearbeitungsart |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `SETTING_PREFIX` | `String` | `"ai.provenance."` | Präfix der Einstellungsschlüssel in der `.vmeta`. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AiProvenance(String providerId, String model, String modelVersion, Instant timestamp, AiEditKind editKind)` | Prüft die Komponenten. | `providerId`: Anbieter-ID<br>`model`: Modellname<br>`modelVersion`: Modellversion<br>`timestamp`: Zeitpunkt<br>`editKind`: Bearbeitungsart | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AiProvenance of(AiResponse response, Instant timestamp, AiEditKind editKind)` | Leitet die Herkunft aus einer Anbieterantwort ab. | `response`: Antwort<br>`timestamp`: Zeitpunkt<br>`editKind`: Bearbeitungsart | Herkunftsdaten | – |
| `AssetMeta applyTo(AssetMeta meta)` | Überträgt die Herkunftsdaten in Asset-Metadaten. | `meta`: bestehende Metadaten | neue Metadaten mit `ai.provenance.*`-Einstellungen | – |
| `static Optional<AiProvenance> from(AssetMeta meta)` | Liest Herkunftsdaten aus Asset-Metadaten. | `meta`: Metadaten | Herkunft, falls vollständig vorhanden | – |
| `AssetMeta recordFor(Path asset, String importerId)` | Vermerkt die Herkunft in der Sidecar eines Assets; fehlt sie, wird sie mit neuer GUID angelegt. | `asset`: Asset-Datei<br>`importerId`: Importer-ID für eine neu angelegte Sidecar | geschriebene Metadaten | `IOException`: bei E/A-Fehlern |
| `static AiProvenance writeAsset(Path target, AiResponse response, Instant timestamp, String importerId)` | Schreibt ein KI-Ergebnis als Asset-Datei (atomar) samt Herkunfts-Sidecar. Bestehende Assets gelten als verändert (`AiEditKind#MODIFIED`), neue als erzeugt (`AiEditKind#GENERATED`). | `target`: Zieldatei<br>`response`: KI-Antwort<br>`timestamp`: Zeitpunkt<br>`importerId`: Importer-ID für eine neu angelegte Sidecar | Herkunftsdaten | `IOException`: bei E/A-Fehlern |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String providerId()` | – | – | – | – |
| `String model()` | – | – | – | – |
| `String modelVersion()` | – | – | – | – |
| `Instant timestamp()` | – | – | – | – |
| `AiEditKind editKind()` | – | – | – | – |

## `AiProvider`

```text
interface AiProvider
```

SPI für lokale und entfernte Sprach-, Bild- und Sprachmodelle (`#6022`). Aufrufer sprechen Anbieter nie direkt an, sondern über `AiProviderRegistry`, die entfernte Anbieter (`remote()`) nur nach ausdrücklicher Projektfreigabe (`AiProjectPolicy`) durchlässt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | Eindeutige Anbieter-ID. | – | ID | – |
| `boolean remote()` | Gibt an, ob Anfragen das Gerät verlassen (Cloud-Anbieter). | – | `true` für entfernte Anbieter | – |
| `Set<AiCapability> capabilities()` | Fähigkeitsabfrage. | – | angebotene Fähigkeiten | – |
| `boolean supports(AiCapability capability)` | Prüft eine einzelne Fähigkeit. | `capability`: Fähigkeit | `true`, wenn angeboten | – |
| `AiResponse generate(AiRequest request)` | Führt eine Anfrage aus. | `request`: Anfrage | Antwort | `IOException`: bei Transport- oder Modellfehlern<br>`IllegalArgumentException`: wenn die Fähigkeit nicht angeboten wird |

## `AiProviderRegistry`

```text
final class AiProviderRegistry
```

Einzige Zugangsstelle zu `AiProvider`n mit Fähigkeitsabfrage und Freigabeprüfung (`#6022`). Vor jedem Aufruf wird `AiProjectPolicy#permits(AiProvider)` geprüft; ein nicht freigegebener entfernter Anbieter wird nie aufgerufen, so dass ohne Projektfreigabe kein externer Request entsteht. Bei automatischer Auswahl werden lokale Anbieter bevorzugt. Thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AiProviderRegistry(AiProjectPolicy policy)` | Erzeugt eine Registry mit gegebener Projektfreigabe. | `policy`: Projektfreigabe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(AiProvider provider)` | Registriert einen Anbieter. | `provider`: Anbieter | – | `IllegalArgumentException`: bei doppelter ID |
| `void setPolicy(AiProjectPolicy newPolicy)` | Ersetzt die Projektfreigabe (z. B. nach Änderung der Projekteinstellungen). | `newPolicy`: neue Freigabe | – | – |
| `AiProjectPolicy policy()` | Aktuelle Projektfreigabe. | – | Freigabe | – |
| `Set<AiCapability> availableCapabilities()` | Vereinigung der Fähigkeiten aller freigegebenen Anbieter. | – | verfügbare Fähigkeiten | – |
| `List<AiProvider> providersFor(AiCapability capability)` | Freigegebene Anbieter einer Fähigkeit, lokale zuerst. | `capability`: Fähigkeit | Anbieter | – |
| `AiResponse generate(AiRequest request)` | Führt eine Anfrage beim ersten freigegebenen Anbieter mit passender Fähigkeit aus. | `request`: Anfrage | Antwort | `IOException`: bei Anbieterfehlern<br>`AiAccessDeniedException`: wenn kein freigegebener Anbieter die Fähigkeit bietet |
| `AiResponse generate(String providerId, AiRequest request)` | Führt eine Anfrage bei einem bestimmten Anbieter aus. | `providerId`: Anbieter-ID<br>`request`: Anfrage | Antwort | `IOException`: bei Anbieterfehlern<br>`AiAccessDeniedException`: wenn der Anbieter unbekannt oder nicht freigegeben ist<br>`IllegalArgumentException`: wenn der Anbieter die Fähigkeit nicht bietet |

## `AiRequest`

```text
final record AiRequest
```

Anfrage an einen `AiProvider` (`#6022`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `capability` | `AiCapability` | gewünschte Fähigkeit |
| `input` | `String` | Eingabe (Prompt bzw. Text) |
| `parameters` | `Map<String, String>` | zusätzliche Parameter (deterministisch sortiert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AiRequest(AiCapability capability, String input, Map<String, String> parameters)` | Prüft und kopiert die Komponenten. | `capability`: gewünschte Fähigkeit<br>`input`: Eingabe (Prompt bzw. Text)<br>`parameters`: zusätzliche Parameter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static AiRequest of(AiCapability capability, String input)` | Erzeugt eine Anfrage ohne Parameter. | `capability`: gewünschte Fähigkeit<br>`input`: Eingabe | Anfrage | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `AiCapability capability()` | – | – | – | – |
| `String input()` | – | – | – | – |
| `Map<String, String> parameters()` | – | – | – | – |

## `AiResponse`

```text
final record AiResponse
```

Antwort eines `AiProvider` inklusive der für die Herkunftskennzeichnung nötigen Modelldaten (`#6022`, `#6025`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `providerId` | `String` | ID des Anbieters |
| `model` | `String` | Modellname |
| `modelVersion` | `String` | Modellversion |
| `capability` | `AiCapability` | erfüllte Fähigkeit |
| `contentType` | `String` | MIME-Typ der Nutzdaten |
| `data` | `byte[]` | Nutzdaten (wird nicht kopiert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AiResponse(String providerId, String model, String modelVersion, AiCapability capability, String contentType, byte[] data)` | Prüft die Komponenten. | `providerId`: ID des Anbieters<br>`model`: Modellname<br>`modelVersion`: Modellversion<br>`capability`: erfüllte Fähigkeit<br>`contentType`: MIME-Typ der Nutzdaten<br>`data`: Nutzdaten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String text()` | Liefert die Nutzdaten als UTF-8-Text. | – | Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String providerId()` | – | – | – | – |
| `String model()` | – | – | – | – |
| `String modelVersion()` | – | – | – | – |
| `AiCapability capability()` | – | – | – | – |
| `String contentType()` | – | – | – | – |
| `byte[] data()` | – | – | – | – |

## `AiUsageLedger`

```text
final class AiUsageLedger
```

Token- und Kostenbudget pro Projekt und Monat mit Verbrauchsanzeige je Funktion (`#6042`). Ein Projekt ohne gesetztes Budget darf keine Cloud-Anfragen senden. Kosten werden in Mikro-Einheiten (1/1.000.000 der Währungseinheit) geführt und aus der Tokenzahl mit dem Tarif des Budgets berechnet, aufgerundet. Die Klasse ist thread-sicher und liest keine Systemuhr; der Monat wird vom Aufrufer übergeben.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AiUsageLedger()` | Legt ein leeres Buch ohne Budgets an. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setBudget(String projectId, AiUsageLedger.Budget budget)` | Setzt oder ersetzt das Budget eines Projekts. | `projectId`: Projektkennung, darf nicht leer sein<br>`budget`: neues Budget | – | `NullPointerException`: wenn ein Argument `null` ist<br>`IllegalArgumentException`: wenn die Projektkennung leer ist |
| `void requireCapacity(String projectId, YearMonth month, long estimatedTokens)` | Prüft, ob eine geschätzte Anfrage noch innerhalb des Monatsbudgets liegt. | `projectId`: Projektkennung<br>`month`: Abrechnungsmonat<br>`estimatedTokens`: geschätzte Tokens der Anfrage | – | `AiAccessDeniedException`: wenn kein Budget gesetzt ist oder das Budget überschritten würde |
| `AiUsageLedger.Usage record(String projectId, YearMonth month, String function, long tokens)` | Bucht einen Verbrauch auf das Projekt, den Monat und die Funktion. | `projectId`: Projektkennung<br>`month`: Abrechnungsmonat<br>`function`: Funktion, die den Verbrauch verursacht hat<br>`tokens`: verbrauchte Tokens | Gesamtverbrauch des Projekts im Monat nach der Buchung | `AiAccessDeniedException`: wenn kein Budget gesetzt ist<br>`IllegalArgumentException`: wenn `tokens` negativ ist |
| `AiUsageLedger.Usage usage(String projectId, YearMonth month)` | Liefert den Gesamtverbrauch eines Projekts im Monat. | `projectId`: Projektkennung<br>`month`: Abrechnungsmonat | Verbrauch, `Usage#ZERO` wenn noch nichts gebucht wurde | – |
| `Map<String, AiUsageLedger.Usage> usageByFunction(String projectId, YearMonth month)` | Liefert den Verbrauch je Funktion eines Projekts im Monat. | `projectId`: Projektkennung<br>`month`: Abrechnungsmonat | unveränderliche Sicht, sortiert nach Funktionsname | – |

## `AiUsageLedger.Budget`

```text
static final record AiUsageLedger.Budget
```

Budget eines Projekts je Monat.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `maxTokens` | `long` | maximale Tokenzahl je Monat |
| `maxCostMicros` | `long` | maximale Kosten je Monat in Mikro-Einheiten |
| `costPerThousandTokensMicros` | `long` | Tarif in Mikro-Einheiten je 1000 Tokens |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Budget(long maxTokens, long maxCostMicros, long costPerThousandTokensMicros)` | Prüft die Budgetwerte. | `maxTokens`: maximale Tokenzahl, nicht negativ<br>`maxCostMicros`: maximale Kosten, nicht negativ<br>`costPerThousandTokensMicros`: Tarif, nicht negativ | `IllegalArgumentException`: wenn ein Wert negativ ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long maxTokens()` | – | – | – | – |
| `long maxCostMicros()` | – | – | – | – |
| `long costPerThousandTokensMicros()` | – | – | – | – |

## `AiUsageLedger.Usage`

```text
static final record AiUsageLedger.Usage
```

Verbrauch in Tokens und Mikro-Kosten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `tokens` | `long` | verbrauchte Tokens |
| `costMicros` | `long` | verbrauchte Kosten in Mikro-Einheiten |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `ZERO` | `AiUsageLedger.Usage` | – | Leerer Verbrauch. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Usage(long tokens, long costMicros)` | – | `tokens`<br>`costMicros` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AiUsageLedger.Usage plus(AiUsageLedger.Usage other)` | Addiert zwei Verbräuche. | `other`: anderer Verbrauch, darf nicht `null` sein | Summe beider Verbräuche | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long tokens()` | – | – | – | – |
| `long costMicros()` | – | – | – | – |

## `Anchor`

```text
final enum Anchor
```

Ortsanker eines NPC-Tagesplans (`#4441`). Die Weltpositionen legt der Aufrufer fest.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HOME` | Wohnort, Ruhephase und Zufluchtsort bei Alarm. |
| `WORK` | Arbeitsplatz. |
| `TAVERN` | Wirtshaus, Zufluchtsort bei Sturm. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Anchor[] values()` | – | – | – | – |
| `static Anchor valueOf(String name)` | – | `name` | – | – |

## `AuditorySensor`

```text
final class AuditorySensor
```

Ereignisbasierte Schallausbreitung mit Reichweiten-Falloff und Materialdämpfung (`#4439`). Der Pegel am Hörer ist Quellpegel minus `20·log10(max(d, 1))` minus Wanddämpfung. Liegt er über der Hörschwelle, wird das Ereignis wahrgenommen: ein Schuss setzt `PerceptionState#ALERT`, andere Geräusche höchstens `PerceptionState#SUSPICIOUS`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `AuditorySensor(double thresholdDb, SoundOcclusion occlusion)` | Legt Hörschwelle und Dämpfungsquelle fest. | `thresholdDb`: Hörschwelle in dB am Hörer<br>`occlusion`: Wand-Dämpfung entlang des Schallpfades | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `AuditorySensor.Hearing hear(SoundClass soundClass, double sx, double sy, double sz, double lx, double ly, double lz, PerceptionState current)` | Prüft ein Schallereignis am Hörer. | `soundClass`: Klassifikation der Quelle<br>`sx`: Quelle x<br>`sy`: Quelle y<br>`sz`: Quelle z<br>`lx`: Hörer x<br>`ly`: Hörer y<br>`lz`: Hörer z<br>`current`: aktueller Wahrnehmungszustand des Hörers | Ergebnis mit Pegel und neuem Zustand | – |

## `AuditorySensor.Hearing`

```text
static final record AuditorySensor.Hearing
```

Ergebnis einer Hörprüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `audible` | `boolean` | `true`, wenn der Pegel die Hörschwelle erreicht |
| `intensityDb` | `double` | Pegel am Hörer in dB |
| `state` | `PerceptionState` | neuer Wahrnehmungszustand |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Hearing(boolean audible, double intensityDb, PerceptionState state)` | – | `audible`<br>`intensityDb`<br>`state` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean audible()` | – | – | – | – |
| `double intensityDb()` | – | – | – | – |
| `PerceptionState state()` | – | – | – | – |

## `BehaviorDslCompiler`

```text
final class BehaviorDslCompiler
```

Compiler der deklarativen Behavior-DSL aus `.vjava`-Skripten (`#4428`): Quelltext → AST → Bytecode von `BehaviorTreeProgram`. `behavior Guard(speed: 1.5) { reactive_selector { blackboard(key: alarm, equals: true, abort: lower_priority) { action attack(damage: 5) } cooldown(2s) { action patrol(speed: $speed) } subtree Idle(speed: 0.5) } }` Knoten: `sequence`, `selector`, `reactive_sequence`, `reactive_selector`, `parallel(require_one|require_all)`, `inverter`, `force_success`, `repeater(n)`, `cooldown(2s|500ms)`, `timeout(..)`, `blackboard(key:, equals:, abort:)`, `condition name(..)`, `action name(..)` und `subtree Name(..)` (wird eingesetzt), `slot Name` (zur Laufzeit belegbar).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BehaviorDslCompiler(BlackboardRegistry registry)` | Erzeugt einen Compiler. | `registry`: Registry zur Auflösung der Schlüssel von `blackboard(..)` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Map<String, BtCompiledTree> compile(List<BehaviorDslCompiler.Source> sources)` | Übersetzt alle Deklarationen; Unterbäume dürfen sich gegenseitig aufrufen (ohne Rekursion). | `sources`: Deklarationen | Bäume nach Namen in Quellreihenfolge | `BtCompileException`: bei Fehlern |

## `BehaviorDslCompiler.Source`

```text
static final record BehaviorDslCompiler.Source
```

Quelltext einer `behavior`-Deklaration.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | Quelltext ab `behavior` |
| `sourceFile` | `String` | Quelldatei |
| `line` | `int` | Startzeile (1-basiert) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Source(String text, String sourceFile, int line)` | – | `text`<br>`sourceFile`<br>`line` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int line()` | – | – | – | – |

## `BehaviorTreeProgram`

```text
final class BehaviorTreeProgram
```

Zu einem flachen `int`-Bytecode kompilierter Behavior-Tree (`#4422`). Jeder Knoten belegt vier Wörter `[opcode, argument, size, slot]`; Kinder folgen unmittelbar ihrem Elternknoten, `size` ist die Länge des gesamten Teilbaums. Sprünge zeigen daher nur vorwärts — der Baum ist per Konstruktion zyklenfrei.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `HEADER` | `int` | `4` | Wörter pro Knotenkopf. |
| `OP_SEQUENCE` | `int` | `1` | Sequenz: erstes nicht erfolgreiches Kind bestimmt das Ergebnis (mit Fortsetzungsspeicher). |
| `OP_SELECTOR` | `int` | `2` | Selektor: erstes nicht fehlschlagendes Kind bestimmt das Ergebnis (mit Fortsetzungsspeicher). |
| `OP_PARALLEL` | `int` | `3` | Parallel: Argument = Mindestanzahl erfolgreicher Kinder. |
| `OP_INVERTER` | `int` | `4` | Inverter (genau ein Kind). |
| `OP_SUCCEEDER` | `int` | `5` | Succeeder (genau ein Kind, `FAILURE` wird zu `SUCCESS`). |
| `OP_CONDITION` | `int` | `6` | Bedingungsblatt (Argument = Blatt-Kennung). |
| `OP_ACTION` | `int` | `7` | Aktionsblatt (Argument = Blatt-Kennung). |
| `OP_REACTIVE_SEQUENCE` | `int` | `8` | Reaktive Sequenz: prüft in jedem Tick ab dem ersten Kind (`#4429`). |
| `OP_REACTIVE_SELECTOR` | `int` | `9` | Reaktiver Selektor: prüft in jedem Tick ab dem ersten Kind (`#4429`). |
| `OP_REPEATER` | `int` | `10` | Repeater: Argument = Anzahl erfolgreicher Durchläufe, `0` = endlos (`#4430`). |
| `OP_COOLDOWN` | `int` | `11` | Cooldown: Argument = Sperrzeit in Millisekunden (`#4430`). |
| `OP_TIMEOUT` | `int` | `12` | Timeout: Argument = Höchstlaufzeit in Millisekunden (`#4430`). |
| `OP_BLACKBOARD_CONDITION` | `int` | `13` | Blackboard-Bedingung: Argument = `Tabellenindex * 4 + BtAbortPolicy.ordinal()` (`#4430`). |
| `OP_DYNAMIC_SLOT` | `int` | `14` | Dynamischer Teilbaum-Platz: Argument = Index in `slotNames()` (`#4453`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BehaviorTreeProgram.Builder builder()` | Startet einen Builder. | – | Builder | – |
| `int[] code()` | Kopie des Bytecodes. | – | Bytecode | – |
| `int slotCount()` | Anzahl der Fortsetzungsslots (Sequenzen und Selektoren). | – | Slotanzahl | – |
| `int nodeCount()` | Anzahl der Knoten. | – | Knotenanzahl | – |
| `List<String> slotNames()` | Namen der dynamischen Plätze. | – | Namen in Code-Reihenfolge der Indizes | – |
| `String toString()` | – | – | – | – |

## `BehaviorTreeProgram.Builder`

```text
static final class BehaviorTreeProgram.Builder
```

Stapelbasierter Builder; `end()` schließt den zuletzt geöffneten Verbundknoten.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `BehaviorTreeProgram.Builder sequence()` | Öffnet eine Sequenz. | – | dieser Builder | – |
| `BehaviorTreeProgram.Builder selector()` | Öffnet einen Selektor. | – | dieser Builder | – |
| `BehaviorTreeProgram.Builder parallel(int successThreshold)` | Öffnet einen Parallel-Knoten. | `successThreshold`: benötigte erfolgreiche Kinder | dieser Builder | – |
| `BehaviorTreeProgram.Builder inverter()` | Öffnet einen Inverter. | – | dieser Builder | – |
| `BehaviorTreeProgram.Builder succeeder()` | Öffnet einen Succeeder. | – | dieser Builder | – |
| `BehaviorTreeProgram.Builder reactiveSequence()` | Öffnet eine reaktive Sequenz. | – | dieser Builder | – |
| `BehaviorTreeProgram.Builder reactiveSelector()` | Öffnet einen reaktiven Selektor. | – | dieser Builder | – |
| `BehaviorTreeProgram.Builder parallel(BtParallelPolicy policy)` | Öffnet einen Parallel-Knoten mit Policy. | `policy`: Abschlussregel | dieser Builder | – |
| `BehaviorTreeProgram.Builder forceSuccess()` | Öffnet einen ForceSuccess-Dekorator (entspricht `succeeder()`). | – | dieser Builder | – |
| `BehaviorTreeProgram.Builder repeater(int times)` | Öffnet einen Repeater. | `times`: erfolgreiche Durchläufe bis `SUCCESS`, `0` = endlos | dieser Builder | – |
| `BehaviorTreeProgram.Builder cooldown(int millis)` | Öffnet einen Cooldown-Dekorator. | `millis`: Sperrzeit nach Abschluss oder Abbruch des Kindes | dieser Builder | – |
| `BehaviorTreeProgram.Builder timeout(int millis)` | Öffnet einen Timeout-Dekorator. | `millis`: Höchstlaufzeit | dieser Builder | – |
| `BehaviorTreeProgram.Builder blackboardCondition(BtBlackboardCondition<?> condition, BtAbortPolicy policy)` | Öffnet einen Blackboard-Bedingungs-Dekorator. | `condition`: Bedingung<br>`policy`: Abbruch-Policy | dieser Builder | – |
| `BehaviorTreeProgram.Builder dynamicSlot(String name)` | Fügt einen zur Laufzeit belegbaren Teilbaum-Platz ein (`#4453`). | `name`: eindeutiger Name | dieser Builder | – |
| `BehaviorTreeProgram.Builder condition(int leafId)` | Fügt eine Bedingung hinzu. | `leafId`: Blatt-Kennung | dieser Builder | – |
| `BehaviorTreeProgram.Builder action(int leafId)` | Fügt eine Aktion hinzu. | `leafId`: Blatt-Kennung | dieser Builder | – |
| `BehaviorTreeProgram.Builder end()` | Schließt den zuletzt geöffneten Verbundknoten. | – | dieser Builder | – |
| `BehaviorTreeProgram build()` | Kompiliert den Baum. | – | Programm | – |

## `BehaviorTreeRuntime`

```text
final class BehaviorTreeRuntime
```

Deterministische, allokationsfreie Behavior-Tree-Laufzeit für viele Agenten (`#4422`, `#4429`, `#4430`). Pro Agent und Sequenz/Selektor wird der Index des laufenden Kindes in einem flachen `int[]` gehalten, sodass `RUNNING`-Knoten im nächsten Tick dort fortgesetzt werden. Ein Tick allokiert keine Objekte.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BehaviorTreeRuntime(BehaviorTreeProgram program, int agentCount, BtLeafHandler handler)` | Erzeugt eine Laufzeit. | `program`: kompiliertes Programm<br>`agentCount`: Anzahl der Agenten<br>`handler`: Blatt-Ausführung | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void bindBlackboards(IntFunction<Blackboard> source)` | Verbindet die Blackboards der Agenten (nötig für Blackboard-Bedingungen). | `source`: Blackboard je Agentenindex | – | – |
| `void setTracer(BtTracer observer)` | Setzt oder entfernt den Beobachter (`#4431`). | `observer`: Beobachter oder `null` | – | – |
| `void setTime(long nowNanos)` | Setzt die Simulationszeit für `Cooldown` und `Timeout`. | `nowNanos`: monotone Zeit in Nanosekunden | – | – |
| `BtStatus tick(int agent)` | Wertet den Baum für einen Agenten einmal aus. | `agent`: Agentenindex | Ergebnis des Wurzelknotens | – |
| `BtStatus tick(int agent, long nowNanos)` | Setzt die Simulationszeit und wertet den Baum für einen Agenten aus. | `agent`: Agentenindex<br>`nowNanos`: monotone Zeit in Nanosekunden | Ergebnis des Wurzelknotens | – |
| `int tickAll()` | Wertet den Baum für alle Agenten in aufsteigender Reihenfolge aus. | – | Anzahl der Agenten mit Ergebnis `RUNNING` | – |
| `void reset(int agent)` | Setzt den Zustand eines Agenten zurück (ohne Abbruch-Rückrufe). | `agent`: Agentenindex | – | – |
| `void inject(int agent, String slot, BehaviorTreeProgram subtree, BtLeafHandler leaves)` | Belegt einen dynamischen Platz eines Agenten (`#4453`). Der Wechsel geschieht zu Beginn seines nächsten Ticks: Der alte Teilbaum wird abgebrochen, der übergeordnete Baum behält seinen Zustand. | `agent`: Agent<br>`slot`: Name des Platzes<br>`subtree`: neuer Teilbaum oder `null` zum Leeren (der Platz liefert dann `FAILURE`)<br>`leaves`: Blätter des Teilbaums; sie erhalten den Index dieses Agenten | – | – |
| `long nodeEvaluations()` | Gesamtzahl ausgewerteter Knoten seit Erzeugung. | – | Zähler | – |
| `int agentCount()` | Anzahl der Agenten. | – | Agentenanzahl | – |

## `Blackboard`

```text
final class Blackboard
```

Hierarchischer Key-Value-Speicher einer Scope-Ebene (`#4423`). Jedes Blackboard kennt seine Eltern (`ENTITY -> SQUAD -> FACTION -> GLOBAL`) über ein nach Scope indiziertes Array; ein Schlüssel wird immer im Blackboard seines Heimat-Scopes gelesen und geschrieben. Dadurch sind Lesen und Schreiben O(1): ein Array-Zugriff für die Ebene und einer für den Wert. Änderungen setzen Bits einer Dirty-Maske und benachrichtigen Listener, deren Bitmaske den Schlüssel enthält.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Blackboard(BlackboardRegistry registry, BlackboardScope scope, Blackboard parent)` | Erzeugt ein Blackboard. | `registry`: Registry (wird dabei versiegelt)<br>`scope`: Scope dieses Blackboards<br>`parent`: Eltern-Blackboard mit allgemeinerem Scope oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `BlackboardScope scope()` | Scope dieses Blackboards. | – | Scope | – |
| `<T> T get(BlackboardKey<T> key)` | Liest einen Wert (aus diesem oder einem geerbten Blackboard). | `key`: Schlüssel | Wert oder Vorgabewert | – |
| `boolean contains(BlackboardKey<?> key)` | Prüft, ob ein Wert explizit gesetzt ist. | `key`: Schlüssel | `true`, wenn gesetzt | – |
| `<T> void set(BlackboardKey<T> key, T value)` | Schreibt einen Wert in das Blackboard des Heimat-Scopes. Der Typ wird zur Laufzeit zusätzlich geprüft (Schutz gegen Raw-Type-Umgehung). | `key`: Schlüssel<br>`value`: Wert (`null` entfernt den Wert) | – | – |
| `void remove(BlackboardKey<?> key)` | Entfernt einen Wert. | `key`: Schlüssel | – | – |
| `void addListener(Blackboard.ChangeListener listener, BlackboardKey<?>... keys)` | Registriert einen Listener für alle Schlüssel der Maske (Schlüssel dieses Scopes). | `listener`: Listener<br>`keys`: beobachtete Schlüssel | – | – |
| `boolean consumeChanged(BlackboardKey<?> key)` | Prüft und löscht das Dirty-Bit eines Schlüssels (im Blackboard seines Heimat-Scopes). | `key`: Schlüssel | `true`, wenn seit der letzten Abfrage geändert | – |
| `long[] dirtyMask()` | Kopie der Dirty-Bitmaske dieses Blackboards. | – | Maskenwörter | – |

## `Blackboard.ChangeListener`

```text
static interface Blackboard.ChangeListener
```

Listener für Wertänderungen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void onChanged(Blackboard board, BlackboardKey<?> key)` | Wird nach einer Wertänderung aufgerufen. | `board`: Blackboard, in dem der Wert gespeichert ist<br>`key`: geänderter Schlüssel | – | – |

## `BlackboardKey`

```text
final class BlackboardKey<T>
```

Typisiertes, vorab registriertes Key-Handle der Blackboard-Registry (`#4423`). Der generische Typ sorgt zur Compile-Zeit für Typsicherheit; `id()` ist ein dichter Index, über den Zugriffe in O(1) erfolgen.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int id()` | Dichter Index innerhalb der Registry. | – | Index | – |
| `String name()` | Name des Schlüssels. | – | Name | – |
| `Class<T> type()` | Werttyp. | – | Klasse | – |
| `BlackboardScope scope()` | Heimat-Scope, in dem der Wert gespeichert wird. | – | Scope | – |
| `T defaultValue()` | Vorgabewert, solange kein Wert gesetzt ist. | – | Vorgabe (kann `null` sein) | – |
| `long maskBit()` | Bitmaske dieses Schlüssels für Change-Listener (Wortindex `id >>> 6`). | – | Bit innerhalb seines Maskenworts | – |
| `String toString()` | – | – | – | – |

## `BlackboardRegistry`

```text
final class BlackboardRegistry
```

Registry aller Blackboard-Schlüssel (`#4423`). Schlüssel werden einmalig (typisch als `static final`-Konstanten) definiert und erhalten dichte Indizes; Blackboards dimensionieren ihren Speicher danach.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BlackboardRegistry()` | Erzeugt eine leere Registry. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `<T> BlackboardKey<T> define(String name, Class<T> type, BlackboardScope scope)` | Definiert einen Schlüssel ohne Vorgabewert. | `name`: eindeutiger Name<br>`type`: Werttyp<br>`scope`: Heimat-Scope | Handle | – |
| `<T> BlackboardKey<T> define(String name, Class<T> type, BlackboardScope scope, T defaultValue)` | Definiert einen Schlüssel. | `name`: eindeutiger Name<br>`type`: Werttyp<br>`scope`: Heimat-Scope<br>`defaultValue`: Vorgabewert (oder `null`) | Handle | – |
| `BlackboardKey<?> find(String name)` | Sucht einen Schlüssel per Name. | `name`: Name | Handle oder `null` | – |
| `List<BlackboardKey<?>> keys()` | Alle Schlüssel in Index-Reihenfolge. | – | unveränderliche Liste | – |
| `int size()` | Anzahl der Schlüssel. | – | Anzahl | – |

## `BlackboardScope`

```text
final enum BlackboardScope
```

Gültigkeitsbereiche der Blackboard-Hierarchie vom spezifischsten zum allgemeinsten (`#4423`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ENTITY` | Einzelner Agent. |
| `SQUAD` | Trupp. |
| `FACTION` | Fraktion. |
| `GLOBAL` | Ganze Welt. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BlackboardScope[] values()` | – | – | – | – |
| `static BlackboardScope valueOf(String name)` | – | `name` | – | – |

## `BlackboardSnapshot`

```text
final class BlackboardSnapshot
```

Binäre Sicherung von `ENTITY`- und `GLOBAL`-Tafeln mit Typangabe (`#4455`), etwa als Segment eines `de.swfdtf.state.SegmentDirectoryContainer`. Unterstützt Boolean, Integer, Long, Float, Double, String und UUID.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static byte[] write(BlackboardRegistry registry, Blackboard... boards)` | Sichert die eigenen Werte jeder Tafel. | `registry`: Schlüssel<br>`boards`: `ENTITY`- oder `GLOBAL`-Tafeln | Bytes | – |
| `static void read(byte[] data, BlackboardRegistry registry, Blackboard... boards)` | Stellt die Tafeln wieder her; nicht gesicherte Schlüssel ihres Scopes werden gelöscht. | `data`: Bytes von `write`<br>`registry`: Schlüssel<br>`boards`: Tafeln in derselben Reihenfolge wie beim Sichern | – | `IOException`: wenn Daten, Reihenfolge oder Typen nicht passen |

## `BtAbortPolicy`

```text
final enum BtAbortPolicy
```

Abbruch-Policy eines Bedingungs-Dekorators (`#4430`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Die Bedingung wird nur beim Eintritt geprüft. |
| `SELF` | Wird die Bedingung falsch, bricht der eigene laufende Teilbaum ab. |
| `LOWER_PRIORITY` | Wird die Bedingung wahr, bricht ein laufender niederpriorer Geschwisterzweig eines Selektors ab. |
| `BOTH` | `SELF` und `LOWER_PRIORITY`. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BtAbortPolicy[] values()` | – | – | – | – |
| `static BtAbortPolicy valueOf(String name)` | – | `name` | – | – |

## `BtBlackboardCondition`

```text
final record BtBlackboardCondition<T>
```

Bedingung eines `BlackboardCondition`-Dekorators (`#4430`): Schlüssel plus Prädikat auf dessen Wert.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `key` | `BlackboardKey<T>` | beobachteter Schlüssel |
| `predicate` | `Predicate<? super T>` | Prädikat (erhält den Wert bzw. den Vorgabewert, ggf. `null`; soll nicht allokieren) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BtBlackboardCondition(BlackboardKey<T> key, Predicate<? super T> predicate)` | Prüft die Argumente. | `key`: Schlüssel<br>`predicate`: Prädikat | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static <T> BtBlackboardCondition<T> equalTo(BlackboardKey<T> key, T expected)` | Bedingung "Wert gleich Sollwert". | `key`: Schlüssel<br>`expected`: Sollwert | Bedingung | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `BlackboardKey<T> key()` | – | – | – | – |
| `Predicate<? super T> predicate()` | – | – | – | – |

## `BtCompiledTree`

```text
final record BtCompiledTree
```

Übersetzter Behavior-Tree (`#4428`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Baumname |
| `program` | `BehaviorTreeProgram` | Bytecode für `BehaviorTreeRuntime` |
| `leaves` | `List<BtCompiledTree.Leaf>` | Blätter; der Index ist die Blatt-Kennung im Bytecode |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BtCompiledTree(String name, BehaviorTreeProgram program, List<BtCompiledTree.Leaf> leaves)` | Kopiert die Blattliste. | `name`: Baumname<br>`program`: Bytecode<br>`leaves`: Blätter | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `BehaviorTreeProgram program()` | – | – | – | – |
| `List<BtCompiledTree.Leaf> leaves()` | – | – | – | – |

## `BtCompiledTree.Leaf`

```text
static final record BtCompiledTree.Leaf
```

Ein Bedingungs- oder Aktionsblatt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Blattname |
| `parameters` | `Map<String, Object>` | Parameter (`Long`, `Double`, `Boolean` oder `String`) |
| `action` | `boolean` | `true` für Aktionen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Leaf(String name, Map<String, Object> parameters, boolean action)` | Kopiert die Parameter. | `name`: Blattname<br>`parameters`: Parameter<br>`action`: `true` für Aktionen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `Map<String, Object> parameters()` | – | – | – | – |
| `boolean action()` | – | – | – | – |

## `BtCompileException`

```text
final class BtCompileException extends RuntimeException
```

Übersetzungsfehler der Behavior-DSL mit allen Diagnosen (`#4428`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<BtDiagnostic> diagnostics()` | Alle Diagnosen. | – | Diagnosen | – |

## `BtDebugClient`

```text
final class BtDebugClient implements AutoCloseable
```

Studio-Seite des Behavior-Tree-Live-Debuggers (`#4431`): empfängt Status-Deltas und Pausenmeldungen auf einem Lese-Thread und steuert Breakpoints. Befehle gehören zu einem einzigen Aufrufer-Thread.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BtDebugClient(int port)` | Verbindet sich mit einem lokalen `BtDebugServer`. | `port`: Port | `IOException`: wenn die Verbindung scheitert |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `BtDebugClient.Event poll(long timeoutMillis)` | Holt die nächste Meldung. | `timeoutMillis`: Höchstwartezeit | Meldung oder `null` bei Zeitablauf | `InterruptedException`: bei Unterbrechung |
| `void setBreakpoint(int node)` | Setzt einen Breakpoint und wartet auf die Bestätigung. | `node`: Knotenindex | – | `IOException`: wenn keine Bestätigung eintrifft<br>`InterruptedException`: bei Unterbrechung |
| `void clearBreakpoint(int node)` | Entfernt einen Breakpoint und wartet auf die Bestätigung. | `node`: Knotenindex | – | `IOException`: wenn keine Bestätigung eintrifft<br>`InterruptedException`: bei Unterbrechung |
| `void resume()` | Setzt einen angehaltenen Tick fort. | – | – | `IOException`: bei Verbindungsfehlern |
| `void close()` | – | – | – | `IOException` |

## `BtDebugClient.Change`

```text
static final record BtDebugClient.Change
```

Zustandsänderung eines Knotens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `node` | `int` | Knotenindex in Vorordnung |
| `status` | `BtStatus` | neues Ergebnis oder `null` bei Abbruch |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Change(int node, BtStatus status)` | – | `node`<br>`status` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int node()` | – | – | – | – |
| `BtStatus status()` | – | – | – | – |

## `BtDebugClient.Delta`

```text
static final record BtDebugClient.Delta implements BtDebugClient.Event
```

Änderungen seit der letzten Meldung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `agent` | `int` | Agentenindex |
| `tick` | `long` | Tick-Nummer des Servers |
| `tickNanos` | `long` | Dauer des Ticks (`0` vor einer Pause) |
| `changes` | `List<BtDebugClient.Change>` | geänderte Knoten |
| `sentNanos` | `long` | `System#nanoTime()` beim Senden |
| `receivedNanos` | `long` | `System#nanoTime()` beim Empfang (nur im selben Prozess vergleichbar) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Delta(int agent, long tick, long tickNanos, List<BtDebugClient.Change> changes, long sentNanos, long receivedNanos)` | – | `agent`<br>`tick`<br>`tickNanos`<br>`changes`<br>`sentNanos`<br>`receivedNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int agent()` | – | – | – | – |
| `long tick()` | – | – | – | – |
| `long tickNanos()` | – | – | – | – |
| `List<BtDebugClient.Change> changes()` | – | – | – | – |
| `long sentNanos()` | – | – | – | – |
| `long receivedNanos()` | – | – | – | – |

## `BtDebugClient.Event`

```text
static sealed interface BtDebugClient.Event
```

Meldung der Engine.

## `BtDebugClient.Paused`

```text
static final record BtDebugClient.Paused implements BtDebugClient.Event
```

Der Tick steht vor der Auswertung eines Knotens.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `agent` | `int` | Agentenindex |
| `node` | `int` | Knotenindex |
| `sentNanos` | `long` | Sendezeit |
| `receivedNanos` | `long` | Empfangszeit |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Paused(int agent, int node, long sentNanos, long receivedNanos)` | – | `agent`<br>`node`<br>`sentNanos`<br>`receivedNanos` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int agent()` | – | – | – | – |
| `int node()` | – | – | – | – |
| `long sentNanos()` | – | – | – | – |
| `long receivedNanos()` | – | – | – | – |

## `BtDebugServer`

```text
final class BtDebugServer implements BtTracer, AutoCloseable
```

Engine-Seite des Behavior-Tree-Live-Debuggers (`#4431`): lauscht nur auf Loopback, streamt je Tick die geänderten Knotenzustände samt Tick-Dauer und hält den Tick-Thread unmittelbar vor der Auswertung eines Knotens mit Breakpoint an, bis der Client fortsetzt oder die Verbindung endet. Wird als `BtTracer` an eine `BehaviorTreeRuntime` gehängt; die Tracer-Methoden gehören zu genau einem Tick-Thread. Genau ein Client.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BtDebugServer(int nodeCount, int port)` | Öffnet den Server. | `nodeCount`: Knotenzahl des Baums (höchstens 65535)<br>`port`: TCP-Port, `0` = beliebig | `IOException`: wenn der Port nicht geöffnet werden kann |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int port()` | Lokaler Port. | – | Port | – |
| `boolean awaitClient(long timeoutMillis)` | Wartet auf den ersten Client. | `timeoutMillis`: Höchstwartezeit | `true`, wenn verbunden | `InterruptedException`: bei Unterbrechung |
| `void beforeNode(int agent, int node)` | – | `agent`<br>`node` | – | – |
| `void afterNode(int agent, int node, BtStatus status)` | – | `agent`<br>`node`<br>`status` | – | – |
| `void aborted(int agent, int node)` | – | `agent`<br>`node` | – | – |
| `void tickFinished(int agent, long durationNanos)` | – | `agent`<br>`durationNanos` | – | – |
| `void close()` | – | – | – | `IOException` |

## `BtDiagnostic`

```text
final record BtDiagnostic
```

Fehlermeldung des Behavior-DSL-Compilers (`#4428`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `code` | `String` | Fehlercode (`KAG-AI-001`: ungültige Kind-Kardinalität, `KAG-AI-002`: sonstiger Fehler) |
| `sourceFile` | `String` | Quelldatei |
| `line` | `int` | Zeile (1-basiert) |
| `message` | `String` | Beschreibung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BtDiagnostic(String code, String sourceFile, int line, String message)` | – | `code`<br>`sourceFile`<br>`line`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String code()` | – | – | – | – |
| `String sourceFile()` | – | – | – | – |
| `int line()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `BtLeafHandler`

```text
interface BtLeafHandler
```

Ausführung von Blatt-Knoten (Bedingungen und Aktionen) eines Behavior-Trees (`#4422`). Implementierungen sollen pro Aufruf nicht allokieren, damit der Tick allokationsfrei bleibt.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `BtStatus execute(int agent, int leafId, boolean action)` | Führt ein Blatt für einen Agenten aus. | `agent`: Agentenindex<br>`leafId`: anwendungsdefinierte Blatt-Kennung<br>`action`: `true` für Aktionen, `false` für Bedingungen | Ergebnis (Bedingungen liefern nur `SUCCESS`/`FAILURE`) | – |
| `void abort(int agent, int leafId)` | Wird aufgerufen, wenn eine laufende Aktion abgebrochen wird (`#4429`); Vorgabe: nichts. | `agent`: Agentenindex<br>`leafId`: Blatt-Kennung der Aktion | – | – |

## `BtParallelPolicy`

```text
final enum BtParallelPolicy
```

Abschlussregel eines Parallel-Knotens (`#4429`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `REQUIRE_ONE` | Erfolg, sobald ein Kind erfolgreich ist; Fehlschlag erst, wenn alle Kinder fehlgeschlagen sind. |
| `REQUIRE_ALL` | Erfolg, wenn alle Kinder erfolgreich sind; Fehlschlag beim ersten fehlgeschlagenen Kind. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BtParallelPolicy[] values()` | – | – | – | – |
| `static BtParallelPolicy valueOf(String name)` | – | `name` | – | – |

## `BtStatus`

```text
final enum BtStatus
```

Ergebnis einer Behavior-Tree-Auswertung (`#4422`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SUCCESS` | Knoten erfolgreich abgeschlossen. |
| `FAILURE` | Knoten fehlgeschlagen. |
| `RUNNING` | Knoten läuft im nächsten Tick weiter. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static BtStatus[] values()` | – | – | – | – |
| `static BtStatus valueOf(String name)` | – | `name` | – | – |

## `BtTracer`

```text
interface BtTracer
```

Beobachter der Behavior-Tree-Auswertung (`#4431`). Knoten werden über ihren Index in Vorordnung benannt (Wurzel = 0). Ohne Beobachter entsteht kein Zusatzaufwand.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void beforeNode(int agent, int node)` | Wird unmittelbar vor der Auswertung eines Knotens aufgerufen; darf blockieren (Breakpoint). | `agent`: Agentenindex<br>`node`: Knotenindex | – | – |
| `void afterNode(int agent, int node, BtStatus status)` | Wird nach der Auswertung eines Knotens aufgerufen. | `agent`: Agentenindex<br>`node`: Knotenindex<br>`status`: Ergebnis | – | – |
| `void aborted(int agent, int node)` | Wird für jeden abgebrochenen laufenden Knoten aufgerufen. | `agent`: Agentenindex<br>`node`: Knotenindex | – | – |
| `void tickFinished(int agent, long durationNanos)` | Wird am Ende eines Ticks aufgerufen. | `agent`: Agentenindex<br>`durationNanos`: Dauer des Ticks | – | – |

## `BtWakeupQueue`

```text
final class BtWakeupQueue
```

Weckliste für schlafende Behavior-Trees (`#4454`): Statt jeden Agenten in jedem Tick abzufragen, wertet `tick(long)` nur die Geweckten aus. Wer nicht mehr läuft, schläft wieder ein.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `BtWakeupQueue(BehaviorTreeRuntime runtime)` | Alle Agenten schlafen zunächst. | `runtime`: Laufzeit der Bäume | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void wake(int agent)` | Weckt einen Agenten für den nächsten Tick. | `agent`: Agent | – | – |
| `void watch(int agent, Blackboard board, BlackboardKey<?>... keys)` | Weckt den Agenten, sobald sich einer der Schlüssel auf der Tafel ändert. | `agent`: Agent<br>`board`: Tafel, deren Scope die Schlüssel haben<br>`keys`: beobachtete Schlüssel | – | – |
| `void subscribe(int agent, String signal)` | Meldet den Agenten für ein benanntes Ereignis an. | `agent`: Agent<br>`signal`: Ereignisname | – | – |
| `void emit(String signal)` | Weckt alle, die auf das Ereignis warten. | `signal`: Ereignisname | – | – |
| `int tick(long nowNanos)` | Wertet die geweckten Agenten aus. Während des Ticks Geweckte kommen im nächsten an die Reihe. | `nowNanos`: Zeit | Anzahl ausgewerteter Agenten | – |

## `C2paManifest`

```text
final class C2paManifest
```

Export und Prüfung von C2PA-Manifesten für KI-Assets (`#6025`). Das Manifest folgt dem JSON-Manifest-Modell von C2PA 2.x: `claim_generator`, `title`, `format`, `instance_id` und die Assertions `c2pa.actions.v2` (Aktion `c2pa.created` bzw. `c2pa.edited` mit `digitalSourceType`, `softwareAgent` und Zeitpunkt) sowie `c2pa.hash.data` (SHA-256 der Asset-Bytes). Die Claim-Signatur ist Ed25519 über die kanonischen UTF-8-Bytes des Manifests ohne `signature`-Block. Die binäre JUMBF-/COSE-Einbettung mit X.509-Kette erfordert einen externen C2PA-Signierer und ist nicht Teil dieser Referenz.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `CLAIM_GENERATOR` | `String` | `"KAGAYAKI-AiProvenance/1.0"` | Kennung des Claim-Generators. |
| `ACTIONS_LABEL` | `String` | `"c2pa.actions.v2"` | Label der Aktions-Assertion. |
| `HASH_LABEL` | `String` | `"c2pa.hash.data"` | Label der Hash-Assertion. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static String export(byte[] assetBytes, String format, String title, AiProvenance provenance, KeyPair signer, String keyId)` | Erzeugt ein signiertes C2PA-Manifest. | `assetBytes`: Bytes des Assets<br>`format`: MIME-Typ des Assets<br>`title`: Titel (z. B. Dateiname)<br>`provenance`: Herkunftsdaten<br>`signer`: Ed25519-Schlüsselpaar<br>`keyId`: Schlüsselkennung | Manifest als JSON | `GeneralSecurityException`: bei Signaturfehlern |
| `static C2paManifest.Verification verify(String manifestJson, byte[] assetBytes, PublicKey trustedKey)` | Prüft ein Manifest gegen die Asset-Bytes und einen vertrauenswürdigen öffentlichen Schlüssel. | `manifestJson`: Manifest<br>`assetBytes`: Bytes des Assets<br>`trustedKey`: vertrauenswürdiger Ed25519-Schlüssel | Prüfergebnis | – |

## `C2paManifest.Verification`

```text
static final record C2paManifest.Verification
```

Prüfergebnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `valid` | `boolean` | `true`, wenn keine Probleme gefunden wurden |
| `problems` | `List<String>` | gefundene Probleme |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Verification(boolean valid, List<String> problems)` | Kopiert die Problemliste. | `valid`: Gültigkeit<br>`problems`: Probleme | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `boolean valid()` | – | – | – | – |
| `List<String> problems()` | – | – | – | – |

## `CharacterVoiceChecker`

```text
final class CharacterVoiceChecker
```

Prüfung der Figurenstimme (`#6037`): vergleicht neue Zeilen mit dem Stil der etablierten Zeilen einer Figur und begründet deutliche Abweichungen. Stilmessung ohne Sprachmodell: Umgangssprache, gehobene Wendungen, Anrede (du/Sie/Ihr), Ausrufe sowie Satz- und Wortlänge. Inhaltliche oder ironische Brüche ohne diese Merkmale werden nicht erkannt.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_BASELINE` | `int` | `5` | Mindestzahl etablierter Zeilen, unterhalb derer nicht geurteilt wird. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CharacterVoiceChecker(List<String> establishedLines)` | Erzeugt ein Stilprofil. | `establishedLines`: etablierte Zeilen der Figur | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<CharacterVoiceChecker.Deviation> checkNewLines(String established, String updated, String speaker)` | Prüft alle Zeilen eines Sprechers, die im neuen Skript hinzugekommen sind. | `established`: bisheriger Skripttext<br>`updated`: neuer Skripttext<br>`speaker`: Sprecher-Kennung | Abweichungen | – |
| `CharacterVoiceChecker.Deviation check(String line)` | Prüft eine neue Zeile. | `line`: Zeile | Abweichung oder `null`, wenn die Zeile passt oder das Profil zu klein ist | – |

## `CharacterVoiceChecker.Deviation`

```text
static final record CharacterVoiceChecker.Deviation
```

Deutliche Abweichung einer Zeile.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `line` | `String` | beanstandete Zeile |
| `score` | `double` | Stärke der Abweichung (ab 1,0 gemeldet) |
| `reasons` | `List<String>` | Begründungen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Deviation(String line, double score, List<String> reasons)` | – | `line`<br>`score`<br>`reasons` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String line()` | – | – | – | – |
| `double score()` | – | – | – | – |
| `List<String> reasons()` | – | – | – | – |

## `CloudRequestGuard`

```text
final class CloudRequestGuard implements AiProvider
```

Dekorator um einen Cloud-Anbieter, der Projektdaten nur mit Freigabe und deaktivierter Trainingsnutzung sendet, das Monatsbudget prüft und jede Übertragung protokolliert (`#6042`, `#6044`). Lokale Anbieter (`AiProvider#remote()` `== false`) werden unverändert durchgereicht und nicht protokolliert. Für Cloud-Anbieter gilt: Die Freigabe muss genau diesen Anbieter nennen und die Trainingsnutzung deaktivieren; danach wird das Budget geprüft. Jede Anfrage, auch eine blockierte, erzeugt einen Protokolleintrag.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `CloudRequestGuard(AiProvider delegate, CloudRequestGuard.Approval approval, String projectId, AiUsageLedger ledger, TransmissionLog log, Supplier<YearMonth> month)` | Legt den Dekorator an. | `delegate`: umschlossener Anbieter<br>`approval`: Freigabe des Projekts<br>`projectId`: Projektkennung<br>`ledger`: Budget- und Verbrauchsbuch<br>`log`: Übertragungsprotokoll<br>`month`: liefert den aktuellen Abrechnungsmonat | `NullPointerException`: wenn ein Argument `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | Liefert die Kennung des umschlossenen Anbieters. | – | Anbieterkennung | – |
| `boolean remote()` | Gibt an, ob der umschlossene Anbieter ein Cloud-Anbieter ist. | – | der Wert des umschlossenen Anbieters | – |
| `Set<AiCapability> capabilities()` | Liefert die Fähigkeiten des umschlossenen Anbieters. | – | unveränderliche Fähigkeitsmenge des Anbieters | – |
| `boolean supports(AiCapability capability)` | Fragt die Fähigkeit beim umschlossenen Anbieter ab. | `capability`: angefragte Fähigkeit | `true`, wenn der Anbieter die Fähigkeit unterstützt | – |
| `AiResponse generate(AiRequest request)` | Sendet die Anfrage, sofern der Anbieter ein Cloud-Anbieter ist, freigegeben und das Budget ausreichend ist. | `request`: Anfrage | Antwort des umschlossenen Anbieters | `IOException`: wenn der Anbieter die Anfrage nicht beantworten kann<br>`AiAccessDeniedException`: wenn die Anfrage nicht freigegeben oder das Budget erschöpft ist |

## `CloudRequestGuard.Approval`

```text
static final record CloudRequestGuard.Approval
```

Freigabe eines Cloud-Anbieters für das Projekt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `providerId` | `String` | freigegebener Anbieter |
| `trainingOptOut` | `boolean` | `true`, wenn der Anbieter die Nutzung der Daten zum Training deaktiviert hat |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Approval(String providerId, boolean trainingOptOut)` | Prüft die Freigabe. | `providerId`: Anbieterkennung, darf nicht `null` sein<br>`trainingOptOut`: Trainingsnutzung deaktiviert | `NullPointerException`: wenn `providerId` `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String providerId()` | – | – | – | – |
| `boolean trainingOptOut()` | – | – | – | – |

## `ContextAssembler`

```text
final class ContextAssembler
```

Stellt Projektwissen für eine KI-Anfrage innerhalb eines Kontextbudgets priorisiert zusammen (`#6041`). Die aktuelle Szene wird immer zuerst aufgenommen. Danach folgen vorangehende Szenen, Figurenbögen und Lore, jeweils in der Reihenfolge ihrer Priorität, solange das geschätzte Token-Budget nicht überschritten wird. Die Tokenschätzung ist `ceil(Zeichen / 4)`; sie ersetzt keinen echten Tokenizer des Zielmodells.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ContextAssembler()` | Legt einen zustandslosen Zusammensteller an. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static int estimateTokens(String text)` | Schätzt die Tokenzahl eines Textes. | `text`: Text, darf nicht `null` sein | `ceil(Zeichen / 4)` | – |
| `ContextAssembler.Result assemble(List<ContextAssembler.Item> items, int tokenBudget)` | Stellt den Kontext zusammen. | `items`: verfügbare Abschnitte, genau einer muss `Kind#CURRENT_SCENE` sein<br>`tokenBudget`: maximale geschätzte Tokenzahl des Ergebnisses | Zusammenstellung, deren geschätzte Tokenzahl das Budget nie überschreitet | `IllegalArgumentException`: wenn das Budget nicht positiv ist, keine oder mehrere aktuelle Szenen vorliegen oder eine Kennung doppelt vorkommt |

## `ContextAssembler.Item`

```text
static final record ContextAssembler.Item
```

Ein Projektwissens-Abschnitt.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `String` | eindeutige Kennung innerhalb einer Zusammenstellung |
| `kind` | `ContextAssembler.Kind` | Art des Abschnitts |
| `text` | `String` | Inhalt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Item(String id, ContextAssembler.Kind kind, String text)` | Prüft die Felder des Abschnitts. | `id`: Kennung, darf nicht leer sein<br>`kind`: Art, darf nicht `null` sein<br>`text`: Inhalt, darf nicht `null` sein | `NullPointerException`: wenn ein Feld `null` ist<br>`IllegalArgumentException`: wenn die Kennung leer ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String id()` | – | – | – | – |
| `ContextAssembler.Kind kind()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `ContextAssembler.Kind`

```text
static final enum ContextAssembler.Kind
```

Art eines Kontextabschnitts. Die Reihenfolge der Konstanten ist die Ausgabereihenfolge im Ergebnis.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `LORE` | Lore-Eintrag, niedrigste Priorität. |
| `CHARACTER_ARC` | Figurenbogen. |
| `PRECEDING_SCENE` | Vorangehende Szene, Reihenfolge der Eingabe bestimmt die Nähe (erste = nächste Szene). |
| `CURRENT_SCENE` | Aktuelle Szene, immer enthalten. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ContextAssembler.Kind[] values()` | – | – | – | – |
| `static ContextAssembler.Kind valueOf(String name)` | – | `name` | – | – |

## `ContextAssembler.Result`

```text
static final record ContextAssembler.Result
```

Ergebnis der Zusammenstellung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `text` | `String` | zusammengestellter Kontext |
| `estimatedTokens` | `int` | geschätzte Tokenzahl von `text`, nie größer als das Budget |
| `includedIds` | `List<String>` | aufgenommene Abschnitte in Ausgabereihenfolge |
| `droppedIds` | `List<String>` | wegen des Budgets nicht aufgenommene Abschnitte |
| `currentSceneTruncated` | `boolean` | `true`, wenn die aktuelle Szene allein größer als das Budget war |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(String text, int estimatedTokens, List<String> includedIds, List<String> droppedIds, boolean currentSceneTruncated)` | – | `text`<br>`estimatedTokens`<br>`includedIds`<br>`droppedIds`<br>`currentSceneTruncated` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String text()` | – | – | – | – |
| `int estimatedTokens()` | – | – | – | – |
| `List<String> includedIds()` | – | – | – | – |
| `List<String> droppedIds()` | – | – | – | – |
| `boolean currentSceneTruncated()` | – | – | – | – |

## `DailySchedule`

```text
final class DailySchedule
```

Uhrzeitbasierter 24-Stunden-Plan (`#4441`). Jeder Eintrag gilt ab seiner Startminute bis zum nächsten Eintrag; der letzte gilt bis Mitternacht. Die Lücke-Freiheit folgt daraus ohne Sonderfälle.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MINUTES_PER_DAY` | `int` | `1440` | Minuten je Tag. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DailySchedule(List<DailySchedule.Entry> entries)` | Legt den Plan fest. Der erste Eintrag muss um Mitternacht beginnen, die Startminuten müssen streng aufsteigen. | `entries`: Einträge in zeitlicher Reihenfolge | `IllegalArgumentException`: bei ungültiger Reihenfolge oder Startminute |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Anchor anchorAt(int minuteOfDay)` | Gibt den Anker zu einer Uhrzeit zurück. | `minuteOfDay`: Minute des Tages in `[0, 1440)` | aktiver Zielanker | – |

## `DailySchedule.Entry`

```text
static final record DailySchedule.Entry
```

Ein Plan-Eintrag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `startMinute` | `int` | Startminute des Tages in `[0, 1440)` |
| `anchor` | `Anchor` | Zielanker ab dieser Minute |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(int startMinute, Anchor anchor)` | – | `startMinute`<br>`anchor` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int startMinute()` | – | – | – | – |
| `Anchor anchor()` | – | – | – | – |

## `DailyScheduler`

```text
final class DailyScheduler
```

Bewegt NPCs gemäß `DailySchedule` zwischen Ortsankern (`#4441`). Aktive Interrupts überschreiben den Plan nach Priorität: `Interrupt#ALARM` vor `Interrupt#STORM`. Ein Zeitschritt bewegt jeden NPC höchstens um `speed · dt`; innerhalb des Ankerradius gilt der NPC als angekommen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DailyScheduler(DailySchedule schedule, double[][] anchorPositions, double speedPerMinute, double arrivalRadius)` | Legt Plan, Ankerpositionen und Bewegung fest. | `schedule`: Tagesplan<br>`anchorPositions`: Position je Anker, indiziert nach `Anchor#ordinal()`, je `{x, y}`<br>`speedPerMinute`: Bewegungsgeschwindigkeit in Metern je In-Game-Minute<br>`arrivalRadius`: Ankunftsradius in Metern | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `DailyScheduler.Npc addNpc(double x, double y)` | Fügt einen NPC an einer Startposition hinzu; sein Ziel ist der Plananker zur Startminute `0`. | `x`: Startposition x<br>`y`: Startposition y | der neue NPC | – |
| `void setInterrupt(DailyScheduler.Interrupt interrupt, boolean on)` | Aktiviert oder beendet einen Interrupt. | `interrupt`: Interrupt<br>`on`: `true` zum Aktivieren | – | – |
| `List<DailyScheduler.Npc> npcs()` | Gibt die NPCs in Hinzufüge-Reihenfolge zurück. | – | unveränderliche Liste | – |
| `void step(int minuteOfDay, double dtMinutes)` | Führt einen Zeitschritt aus: Ziel nach Interrupt oder Plan bestimmen, dann bewegen. | `minuteOfDay`: aktuelle Minute des Tages in `[0, 1440)`<br>`dtMinutes`: Schrittweite in In-Game-Minuten | – | – |

## `DailyScheduler.Interrupt`

```text
static final enum DailyScheduler.Interrupt
```

Interrupt mit fester Priorität; eine kleinere Ordinalzahl gewinnt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ALARM` | Alarm: alle Bewohner suchen Schutz im Wohnhaus. |
| `STORM` | Sturm: Schutz im Wirtshaus. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DailyScheduler.Interrupt[] values()` | – | – | – | – |
| `static DailyScheduler.Interrupt valueOf(String name)` | – | `name` | – | – |

## `DailyScheduler.Npc`

```text
static final class DailyScheduler.Npc
```

Ein NPC mit Zustand und Fortschrittszähler.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int id()` | Gibt die NPC-ID zurück. | – | ID | – |
| `double x()` | Gibt die aktuelle x-Position zurück. | – | x | – |
| `double y()` | Gibt die aktuelle y-Position zurück. | – | y | – |
| `Anchor target()` | Gibt den aktuellen Zielanker zurück. | – | Anker | – |
| `int stalledTicks()` | Gibt die Anzahl aufeinanderfolgender Schritte ohne Fortschritt zurück. | – | Schritte | – |
| `int peakStalledTicks()` | Gibt die längste bisher beobachtete Stillstandsphase zurück. | – | Schritte | – |

## `DayPhase`

```text
final enum DayPhase
```

Tag- oder Nachtphase einer In-Game-Uhrzeit (`#4441`). Tag liegt im Intervall 06:00 bis unter 18:00.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `DAY` | Tag: 06:00 bis unter 18:00. |
| `NIGHT` | Nacht: 18:00 bis unter 06:00. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DayPhase[] values()` | – | – | – | – |
| `static DayPhase valueOf(String name)` | – | `name` | – | – |
| `static DayPhase at(int minuteOfDay)` | Ermittelt die Phase zu einer Uhrzeit. | `minuteOfDay`: Minute des Tages in `[0, 1440)` | Tag oder Nacht | – |

## `DialogDraftAssistant`

```text
final class DialogDraftAssistant
```

Dialog-Entwurfsassistent (`#6036`): schlägt für eine markierte Zeile Umformulierungen oder Fortsetzungen vor. Vorschläge schreiben nichts; erst `DialogDraftProposal#confirm()` ändert die Datei. Die Texte liefert ein `AiProvider` (eine Variante je Antwortzeile).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DialogDraftAssistant(AiProviderRegistry registry)` | Erzeugt den Assistenten. | `registry`: Zugang zu den Anbietern | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<DialogDraftProposal> propose(Path file, int lineNumber, DialogDraftAssistant.Kind kind)` | Holt Vorschläge für eine Zeile. | `file`: Skriptdatei<br>`lineNumber`: markierte Zeile ab 1<br>`kind`: Art des Vorschlags | höchstens drei Vorschläge | `IOException`: bei Lese- oder Anbieterfehlern<br>`IllegalArgumentException`: wenn die Zeile keine Dialogzeile ist |

## `DialogDraftAssistant.Kind`

```text
static final enum DialogDraftAssistant.Kind
```

Art des Vorschlags.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ALTERNATIVE` | Ersetzt die markierte Zeile. |
| `CONTINUATION` | Fügt nach der markierten Zeile eine neue Zeile derselben Figur ein. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static DialogDraftAssistant.Kind[] values()` | – | – | – | – |
| `static DialogDraftAssistant.Kind valueOf(String name)` | – | `name` | – | – |

## `DialogDraftProposal`

```text
final class DialogDraftProposal
```

Vorschlag des Dialog-Entwurfsassistenten als Diff (`#6036`). Nur `confirm()` ändert die Datei.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Path file()` | Zieldatei. | – | Pfad | – |
| `List<String> diff()` | Diff-Zeilen: Kopf `@@ … @@`, dann `"- "`, `"+ "` oder `" "` je Zeile. | – | Diff | – |
| `boolean applied()` | Ob der Vorschlag übernommen wurde. | – | `true` nach `confirm()` | – |
| `void confirm()` | Ausdrückliche Bestätigung des Autors: schreibt die Änderung. | – | – | `IOException`: bei Schreibfehlern oder wenn die Datei seit dem Vorschlag geändert wurde<br>`IllegalStateException`: bei doppelter Bestätigung |

## `DialogueLine`

```text
final record DialogueLine
```

Dialog-, Erzähler- oder Auswahlzeile eines `.vjava`-Skripts (`#6036`–`#6039`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `line` | `int` | Zeilennummer ab 1 |
| `speaker` | `String` | Sprecher-Kennung oder leer (Erzähler/Auswahl) |
| `text` | `String` | Text zwischen den Anführungszeichen (unverändert, mit Tags) |
| `column` | `int` | Spalte des ersten Textzeichens in der Quellzeile (ab 0) |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `DialogueLine(int line, String speaker, String text, int column)` | – | `line`<br>`speaker`<br>`text`<br>`column` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<DialogueLine> parse(String script)` | Liest alle Textzeilen eines Skripts. | `script`: Skripttext | Zeilen in Quellreihenfolge | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int line()` | – | – | – | – |
| `String speaker()` | – | – | – | – |
| `String text()` | – | – | – | – |
| `int column()` | – | – | – | – |

## `Disposition`

```text
final enum Disposition
```

Haltung einer Fraktion gegenüber einer anderen (`#4442`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HOSTILE` | Feindlich: Angriffe sind erlaubt. |
| `NEUTRAL` | Neutral: keine Angriffe, keine Hilfe. |
| `ALLY` | Verbündet: Hilfe und kein Angriff. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Disposition[] values()` | – | – | – | – |
| `static Disposition valueOf(String name)` | – | `name` | – | – |

## `EpisodicMemory`

```text
final class EpisodicMemory
```

Episodisches Gedächtnis je Akteur (`#4440`). Eine Spur hält letzte Position, Geschwindigkeit und Zeitpunkt der Sichtung. Die Konfidenz klingt exponentiell mit `DECAY_SEC` ab; unterhalb von `MIN_CONFIDENCE` verfolgt der Agent nicht mehr, sondern kehrt zu seinem Ausgangspunkt zurück.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `DECAY_SEC` | `double` | `10.0` | Abklingkonstante der Konfidenz in Sekunden. |
| `MIN_CONFIDENCE` | `double` | `0.15` | Schwelle, unter der die Spur verworfen und umgekehrt wird. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `EpisodicMemory()` | Legt ein leeres Gedächtnis an. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void observe(int actorId, EpisodicMemory.Trace trace)` | Speichert eine frische Sichtung und setzt die Konfidenz auf 1. | `actorId`: Akteur-ID<br>`trace`: Spur der Sichtung | – | – |
| `double confidence(int actorId, double nowSec)` | Gibt die Konfidenz zum Zeitpunkt `nowSec` zurück. | `actorId`: Akteur-ID<br>`nowSec`: aktuelle Zeit in Sekunden | Konfidenz zwischen 0 und 1; 0 ohne Spur | – |
| `EpisodicMemory.Pursuit pursuit(int actorId, double nowSec, double homeX, double homeY, double homeZ)` | Berechnet den Steuerbefehl: Verfolgung der extrapolierten Position, solange die Konfidenz ausreicht, danach Rückkehr zum Ausgangspunkt. Eine abgelaufene Spur wird dabei verworfen. | `actorId`: Akteur-ID<br>`nowSec`: aktuelle Zeit in Sekunden<br>`homeX`: Ausgangspunkt x<br>`homeY`: Ausgangspunkt y<br>`homeZ`: Ausgangspunkt z | Befehl mit Modus und Zielpunkt | – |

## `EpisodicMemory.Mode`

```text
static final enum EpisodicMemory.Mode
```

Verfolgungsmodus eines Agenten.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `PURSUE` | Extrapolierte Position verfolgen. |
| `RETURN` | Zum Ausgangspunkt zurückkehren. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static EpisodicMemory.Mode[] values()` | – | – | – | – |
| `static EpisodicMemory.Mode valueOf(String name)` | – | `name` | – | – |

## `EpisodicMemory.Pursuit`

```text
static final record EpisodicMemory.Pursuit
```

Steuerbefehl aus dem Gedächtnis.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `mode` | `EpisodicMemory.Mode` | Verfolgung oder Rückkehr |
| `targetX` | `double` | Zielpunkt x |
| `targetY` | `double` | Zielpunkt y |
| `targetZ` | `double` | Zielpunkt z |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Pursuit(EpisodicMemory.Mode mode, double targetX, double targetY, double targetZ)` | – | `mode`<br>`targetX`<br>`targetY`<br>`targetZ` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `EpisodicMemory.Mode mode()` | – | – | – | – |
| `double targetX()` | – | – | – | – |
| `double targetY()` | – | – | – | – |
| `double targetZ()` | – | – | – | – |

## `EpisodicMemory.Trace`

```text
static final record EpisodicMemory.Trace
```

Spur eines wahrgenommenen Akteurs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `x` | `double` | letzte Position x |
| `y` | `double` | letzte Position y |
| `z` | `double` | letzte Position z |
| `vx` | `double` | Geschwindigkeit x |
| `vy` | `double` | Geschwindigkeit y |
| `vz` | `double` | Geschwindigkeit z |
| `lastSeenSec` | `double` | Zeitpunkt der letzten Sichtung in Sekunden |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Trace(double x, double y, double z, double vx, double vy, double vz, double lastSeenSec)` | – | `x`<br>`y`<br>`z`<br>`vx`<br>`vy`<br>`vz`<br>`lastSeenSec` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `double x()` | – | – | – | – |
| `double y()` | – | – | – | – |
| `double z()` | – | – | – | – |
| `double vx()` | – | – | – | – |
| `double vy()` | – | – | – | – |
| `double vz()` | – | – | – | – |
| `double lastSeenSec()` | – | – | – | – |

## `FactionMatrix`

```text
final class FactionMatrix
```

Fraktions-Dispositionsmatrix (`#4442`). Jede Richtung `von → zu` ist unabhängig festlegbar; eine symmetrische Beziehung setzt beide Richtungen. Standard ist `Disposition#NEUTRAL`, die eigene Fraktion ist `Disposition#ALLY`.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `FactionMatrix(int factionCount)` | Legt eine Matrix für die angegebene Anzahl Fraktionen an. | `factionCount`: Anzahl Fraktionen, mindestens 1 | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void setDirected(int from, int to, Disposition disposition)` | Setzt die Haltung einer einzelnen Richtung (asymmetrisch). | `from`: Fraktion, die die Haltung hat<br>`to`: Zielfraktion<br>`disposition`: Haltung | – | – |
| `void setSymmetric(int a, int b, Disposition disposition)` | Setzt die Haltung in beide Richtungen (symmetrisch). | `a`: erste Fraktion<br>`b`: zweite Fraktion<br>`disposition`: Haltung | – | – |
| `Disposition disposition(int from, int to)` | Gibt die Haltung der Richtung `from → to` zurück. | `from`: Fraktion, die die Haltung hat<br>`to`: Zielfraktion | Haltung | – |

## `GoapAction`

```text
final record GoapAction
```

GOAP-Aktion mit Vorbedingungen, Effekten und positiven Ganzzahlkosten (`#4425`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `cost` | `int` | Kosten (&gt; 0) |
| `preconditions` | `GoapState` | Vorbedingungen |
| `effects` | `GoapState` | Effekte |
| `check` | `Predicate<GoapState>` | Prozedural-Check (`#4458`) oder `null` |
| `dynamicCost` | `ToIntFunction<GoapState>` | Kosten-Callback oder `null` |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GoapAction(String name, int cost, GoapState preconditions, GoapState effects)` | Aktion ohne Prozedural-Check und Kosten-Callback. | `name`: Name<br>`cost`: Kosten `> 0`<br>`preconditions`: Vorbedingungen<br>`effects`: Wirkungen | – |
| `GoapAction(String name, int cost, GoapState preconditions, GoapState effects, Predicate<GoapState> check, ToIntFunction<GoapState> dynamicCost)` | Validiert die Aktion. | `name`: Name<br>`cost`: Kosten (&gt; 0)<br>`preconditions`: Vorbedingungen<br>`effects`: Effekte<br>`check`: Prozedural-Check oder `null`<br>`dynamicCost`: Kosten-Callback oder `null` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GoapActionBuilder builder(String name)` | Fluenter Aufbau (`#4458`). | `name`: Name der Aktion | Builder | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int cost()` | – | – | – | – |
| `GoapState preconditions()` | – | – | – | – |
| `GoapState effects()` | – | – | – | – |
| `Predicate<GoapState> check()` | – | – | – | – |
| `ToIntFunction<GoapState> dynamicCost()` | – | – | – | – |

## `GoapActionBuilder`

```text
final class GoapActionBuilder
```

Fluenter Aufbau einer `GoapAction` (`#4458`).

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GoapActionBuilder require(int bit, boolean value)` | Symbolische Vorbedingung. | `bit`: Fakt<br>`value`: verlangter Wert | dieser Builder | – |
| `GoapActionBuilder effect(int bit, boolean value)` | Wirkung. | `bit`: Fakt<br>`value`: neuer Wert | dieser Builder | – |
| `GoapActionBuilder cost(int value)` | Grundkosten; sie sind zugleich die Untergrenze für den Kosten-Callback. | `value`: Kosten `> 0` | dieser Builder | – |
| `GoapActionBuilder dynamicCost(ToIntFunction<GoapState> callback)` | Kosten-Callback; Werte unter den Grundkosten werden angehoben, damit die A\*-Heuristik zulässig bleibt. | `callback`: Kosten im Zustand der Suche | dieser Builder | – |
| `GoapActionBuilder check(Predicate<GoapState> predicate)` | Prozedurale Vorbedingung (etwa Sichtlinie); sie wird schon bei der Expansion geprüft. | `predicate`: Prüfung gegen den Zustand der Suche | dieser Builder | – |
| `GoapAction build()` | Baut die Aktion. | – | Aktion | – |

## `GoapDslCompiler`

```text
final class GoapDslCompiler
```

Übersetzt `goap_action`-Blöcke aus `.vjava` in `GoapAction`s (`#4458`). `goap_action Shoot(cost: 2) { require armed; require not targetDead check hasLineOfSight effect targetDead }` Fakten bekommen in der Reihenfolge ihres ersten Auftretens ein Bit. `check` und `cost` verweisen auf Java-Funktionen, die dem Compiler beim Erzeugen übergeben werden.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GoapDslCompiler(Map<String, Predicate<GoapState>> checks, Map<String, ToIntFunction<GoapState>> costs)` | Compiler mit den von Skripten nutzbaren Funktionen. | `checks`: Prozedural-Checks nach Namen<br>`costs`: Kosten-Callbacks nach Namen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int fact(String name)` | Bit eines Fakts; unbekannte Namen erhalten das nächste freie. | `name`: Faktname | Bit | – |
| `List<GoapAction> compile(List<BehaviorDslCompiler.Source> sources)` | Übersetzt alle Blöcke. | `sources`: Blöcke | Aktionen in Quellreihenfolge | `BtCompileException`: bei Syntax- oder Namensfehlern |

## `GoapGoalArbitrator`

```text
final class GoapGoalArbitrator<C>
```

Wählt vor der Planersuche das dringendste Ziel (`#4459`).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GoapGoalArbitrator(List<GoapGoalArbitrator.Goal<C>> goals)` | Legt die Ziele fest; bei gleicher Relevanz gewinnt das zuerst genannte. | `goals`: Ziele | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<GoapGoalArbitrator.Goal<C>> select(C context)` | Relevantestes aktives Ziel. | `context`: Kontext | Ziel, falls eines aktiv ist | – |
| `Optional<GoapGoalArbitrator.Choice<C>> plan(C context, GoapState world, GoapPlanner planner)` | Plant für das relevanteste Ziel; ist es unerreichbar, kommt das nächste an die Reihe. | `context`: Kontext<br>`world`: Weltzustand<br>`planner`: Planer | Ziel und Plan | – |

## `GoapGoalArbitrator.Choice`

```text
static final record GoapGoalArbitrator.Choice<C>
```

Gewähltes Ziel mit Plan.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `goal` | `GoapGoalArbitrator.Goal<C>` | Ziel |
| `plan` | `GoapPlan` | Plan dorthin |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Choice(GoapGoalArbitrator.Goal<C> goal, GoapPlan plan)` | – | `goal`<br>`plan` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `GoapGoalArbitrator.Goal<C> goal()` | – | – | – | – |
| `GoapPlan plan()` | – | – | – | – |

## `GoapGoalArbitrator.Goal`

```text
static final record GoapGoalArbitrator.Goal<C>
```

Ein Ziel mit dynamischer Relevanz.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `state` | `GoapState` | Zielzustand |
| `relevance` | `ToDoubleFunction<C>` | Relevanz im Kontext; `<= 0` heißt inaktiv |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Goal(String name, GoapState state, ToDoubleFunction<C> relevance)` | Prüft die Bestandteile. | `name`<br>`state`<br>`relevance` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `GoapState state()` | – | – | – | – |
| `ToDoubleFunction<C> relevance()` | – | – | – | – |

## `GoapPlan`

```text
final record GoapPlan
```

Ergebnis einer GOAP-Planung (`#4425`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `actions` | `List<GoapAction>` | Aktionen in Ausführungsreihenfolge (leer, wenn das Ziel schon erfüllt ist) |
| `cost` | `int` | Gesamtkosten |
| `expanded` | `int` | Anzahl expandierter Suchknoten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GoapPlan(List<GoapAction> actions, int cost, int expanded)` | Kopiert die Aktionsliste defensiv. | `actions`: Aktionen<br>`cost`: Gesamtkosten<br>`expanded`: expandierte Knoten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `List<GoapAction> actions()` | – | – | – | – |
| `int cost()` | – | – | – | – |
| `int expanded()` | – | – | – | – |

## `GoapPlanner`

```text
final class GoapPlanner
```

Kostenoptimaler GOAP-Planer per A\* über Bit-Weltzustände (`#4425`). `Direction#FORWARD` sucht vom Start über anwendbare Aktionen, `Direction#BACKWARD` regressiert das Ziel über relevante Aktionen bis zu einer vom Start erfüllten Bedingungsmenge. Die Heuristik `ceil(offeneBits / maxEffektBits) · minKosten` ist zulässig und konsistent; Pläne sind damit kostenminimal. Gleichstände werden deterministisch über die Erzeugungsreihenfolge aufgelöst.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GoapPlanner(List<GoapAction> actions)` | Erzeugt einen Planer. | `actions`: verfügbare Aktionen | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Optional<GoapPlan> plan(GoapState start, GoapState goal, GoapPlanner.Direction direction)` | Plant vom Start- zum Zielzustand. | `start`: Startzustand (unbelegte Bits gelten als `false`)<br>`goal`: Zielbedingungen<br>`direction`: Suchrichtung | kostenminimaler Plan oder leer, wenn unerreichbar | – |
| `Optional<GoapPlan> plan(GoapState start, GoapState goal, GoapPlanner.Direction direction, GoapTrace trace)` | Wie `plan(GoapState, GoapState, Direction)`, protokolliert aber die Suche (`#4460`). | `start`: Weltzustand<br>`goal`: Ziel<br>`direction`: Suchrichtung<br>`trace`: leeres Protokoll oder `null` | günstigster Plan, falls es einen gibt | – |

## `GoapPlanner.Direction`

```text
static final enum GoapPlanner.Direction
```

Suchrichtung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FORWARD` | Vorwärtssuche vom Startzustand. |
| `BACKWARD` | Rückwärtssuche (Regression) vom Ziel. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GoapPlanner.Direction[] values()` | – | – | – | – |
| `static GoapPlanner.Direction valueOf(String name)` | – | `name` | – | – |

## `GoapReplanMonitor`

```text
final class GoapReplanMonitor
```

Überwacht einen laufenden GOAP-Plan (`#4433`). In jedem `tick` wird der Restplan gegen den aktuellen Weltzustand simuliert: verletzt er eine Vorbedingung oder erreicht er das Ziel nicht mehr, wird sofort im selben Tick neu geplant. Zusätzlich wird im Abstand `checkInterval` nach einem günstigeren Alternativpfad gesucht; gewechselt wird erst, wenn er mehr als `hysteresis` günstiger ist (gegen Plan-Flackern).

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GoapReplanMonitor(GoapPlanner planner, GoapState goal, int hysteresis, int checkInterval)` | Erzeugt einen Monitor. | `planner`: Planer<br>`goal`: Ziel<br>`hysteresis`: Mindestersparnis, die übertroffen werden muss (`>= 0`)<br>`checkInterval`: Ticks zwischen zwei Alternativsuchen (`>= 1`) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GoapReplanMonitor.Event tick(GoapState world)` | Gleicht den Plan mit dem Weltzustand ab. Erledigte Kopf-Aktionen (alle Effekte erfüllt) werden entfernt. | `world`: aktueller Weltzustand (unbelegte Bits gelten als `false`) | was passiert ist | – |
| `Optional<GoapAction> current()` | Die aktuell auszuführende Aktion. | – | Aktion oder leer | – |
| `List<GoapAction> remaining()` | Restplan in Ausführungsreihenfolge. | – | Aktionen | – |

## `GoapReplanMonitor.Event`

```text
static final enum GoapReplanMonitor.Event
```

Ergebnis eines Ticks.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `KEPT` | Plan unverändert (ggf. um erledigte Aktionen gekürzt). |
| `PLANNED` | Erstmals geplant. |
| `INVALIDATED` | Neu geplant, weil der Plan ungültig wurde. |
| `CHEAPER` | Auf einen günstigeren Alternativpfad gewechselt. |
| `DONE` | Ziel erfüllt. |
| `NO_PLAN` | Kein Plan möglich. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static GoapReplanMonitor.Event[] values()` | – | – | – | – |
| `static GoapReplanMonitor.Event valueOf(String name)` | – | `name` | – | – |

## `GoapState`

```text
final class GoapState
```

Teilweise belegter GOAP-Weltzustand über beliebig viele Bits (`#4425`): eine Maske der belegten Bits und deren Werte, jeweils als `long`-Wörter (ein Wort = 64-Bit-Fastpath, mehr Wörter = erweiterbares BitSet). Dient als Startzustand, Ziel, Vorbedingung und Effekt.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GoapState()` | Erzeugt einen leeren Zustand. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `GoapState set(int bit, boolean value)` | Belegt ein Bit. | `bit`: Bitindex (&gt;= 0)<br>`value`: Wert | dieser Zustand | – |
| `boolean isSet(int bit)` | Prüft, ob ein Bit belegt ist. | `bit`: Bitindex | `true`, wenn belegt | – |
| `boolean get(int bit)` | Wert eines Bits (`false`, wenn unbelegt). | `bit`: Bitindex | Wert | – |
| `int words()` | Anzahl der Maskenwörter. | – | Wortanzahl | – |

## `GoapTrace`

```text
final class GoapTrace
```

Protokoll einer GOAP-Suche für den Plan-Debugger (`#4460`). Ein Protokoll gehört zu genau einer Suche.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `GoapTrace()` | Leeres Protokoll. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<GoapTrace.Node> nodes()` | Alle erzeugten Knoten. | – | Knoten, Index = Nummer | – |
| `List<GoapTrace.Rejection> rejections()` | Alle verworfenen Pfade. | – | Verwerfungen | – |
| `List<Integer> path()` | Knoten des gewählten Minimalpfads von der Wurzel zum Ziel; leer, wenn kein Plan gefunden wurde. | – | Knotennummern | – |

## `GoapTrace.Node`

```text
static final record GoapTrace.Node
```

Erzeugter Suchknoten.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `id` | `int` | Nummer, `0` = Wurzel |
| `parent` | `int` | Nummer des Vorgängers, `-1` bei der Wurzel |
| `action` | `String` | Aktion, die zum Knoten führt, leer bei der Wurzel |
| `g` | `int` | Kosten bis hier |
| `h` | `int` | geschätzte Restkosten |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Node(int id, int parent, String action, int g, int h)` | – | `id`<br>`parent`<br>`action`<br>`g`<br>`h` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int f()` | Bewertung `g + h`. | – | f | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int id()` | – | – | – | – |
| `int parent()` | – | – | – | – |
| `String action()` | – | – | – | – |
| `int g()` | – | – | – | – |
| `int h()` | – | – | – | – |

## `GoapTrace.Rejection`

```text
static final record GoapTrace.Rejection
```

Verworfener Pfad.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `parent` | `int` | Knoten, an dem die Aktion verworfen wurde |
| `action` | `String` | Aktion |
| `missing` | `List<Integer>` | Nummern der unerfüllten oder widersprüchlichen Fakten, leer beim Prozedural-Check |
| `procedural` | `boolean` | `true`, wenn der Prozedural-Check abgelehnt hat |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Rejection(int parent, String action, List<Integer> missing, boolean procedural)` | Kopiert die Liste. | `parent`<br>`action`<br>`missing`<br>`procedural` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int parent()` | – | – | – | – |
| `String action()` | – | – | – | – |
| `List<Integer> missing()` | – | – | – | – |
| `boolean procedural()` | – | – | – | – |

## `HttpAiProvider`

```text
final class HttpAiProvider implements AiProvider
```

Entfernter Anbieter über HTTP/JSON (`#6022`); gilt immer als Cloud-Anbieter (`remote()`). Protokoll: `POST` an den Endpunkt mit `{"model", "capability", "input", "parameters"}`; die Antwort liefert die Nutzdaten im Body, den MIME-Typ im `Content-Type` und die Modellversion im Header `X-Model-Version`. Konkrete Cloud-APIs werden über eigene Adapter oder ein vorgeschaltetes Gateway angebunden.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MODEL_VERSION_HEADER` | `String` | `"X-Model-Version"` | Header mit der Modellversion. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `HttpAiProvider(String id, URI endpoint, String model, Set<AiCapability> capabilities, HttpClient client)` | Erzeugt den Anbieter. | `id`: Anbieter-ID<br>`endpoint`: HTTP-Endpunkt<br>`model`: Modellname<br>`capabilities`: angebotene Fähigkeiten<br>`client`: HTTP-Client (injizierbar für Tests) | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | – | – | – | – |
| `boolean remote()` | – | – | – | – |
| `Set<AiCapability> capabilities()` | – | – | – | – |
| `AiResponse generate(AiRequest request)` | – | `request` | – | `IOException` |

## `LocalMockAiProvider`

```text
final class LocalMockAiProvider implements AiProvider
```

Lokaler, deterministischer Referenz-Anbieter ohne Netzwerkzugriff (`#6022`). Text: reproduzierbare Antwort aus der Eingabe; Bild: 8×8-PPM (`image/x-portable-pixmap`), dessen Farben aus dem SHA-256 des Prompts stammen; Sprachsynthese: 16-Bit-Mono-WAV mit einem Sinuston; Spracherkennung: normalisiertes Transkript der Eingabe. Dient als headless Stand-in für lokale Modelle (z. B. llama.cpp).

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MODEL` | `String` | `"kagayaki-local-mock"` | Modellname der Antworten. |
| `MODEL_VERSION` | `String` | `"1.0.0"` | Modellversion der Antworten. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `LocalMockAiProvider(String id)` | Erzeugt einen Anbieter mit allen Fähigkeiten. | `id`: Anbieter-ID | – |
| `LocalMockAiProvider(String id, Set<AiCapability> capabilities)` | Erzeugt einen Anbieter mit ausgewählten Fähigkeiten. | `id`: Anbieter-ID<br>`capabilities`: angebotene Fähigkeiten | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | – | – | – | – |
| `boolean remote()` | – | – | – | – |
| `Set<AiCapability> capabilities()` | – | – | – | – |
| `long requestCount()` | Anzahl bisher bearbeiteter Anfragen. | – | Zähler | – |
| `AiResponse generate(AiRequest request)` | – | `request` | – | – |

## `OrcaSimulator`

```text
final class OrcaSimulator
```

Optimal-Reciprocal-Collision-Avoidance-Crowd-Solver in 2D (RVO2-Algorithmus, `#4427`). Pro Tick werden die Nachbarn über einen `AgentKdTree` bestimmt, je Nachbar eine ORCA-Halbebene im Geschwindigkeitsraum gebildet und die Wunschgeschwindigkeit per inkrementellem 2D-Linear-Programming (LP1–LP3) projiziert. Datenhaltung als Structure-of-Arrays; ein Tick allokiert nach dem Hinzufügen der Agenten keine Objekte.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `OrcaSimulator(double timeStep, double neighborDist, int maxNeighbors, double timeHorizon)` | Erzeugt einen Simulator. | `timeStep`: Zeitschritt in Sekunden<br>`neighborDist`: Suchradius der Nachbarn<br>`maxNeighbors`: maximale Nachbarn pro Agent<br>`timeHorizon`: Zeithorizont der Vermeidung in Sekunden | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `int addAgent(double px, double py, double r, double vMax)` | Fügt einen Agenten hinzu. | `px`: Startposition x<br>`py`: Startposition y<br>`r`: Radius<br>`vMax`: Höchstgeschwindigkeit | Agentenindex | – |
| `void setGoal(int agent, double gx, double gy)` | Setzt ein Ziel; die Wunschgeschwindigkeit zeigt dann mit Höchstgeschwindigkeit darauf. | `agent`: Agentenindex<br>`gx`: Ziel x<br>`gy`: Ziel y | – | – |
| `void setPreferredVelocity(int agent, double pvx, double pvy)` | Setzt die Wunschgeschwindigkeit direkt (hebt ein Ziel auf). | `agent`: Agentenindex<br>`pvx`: Wunschgeschwindigkeit x<br>`pvy`: Wunschgeschwindigkeit y | – | – |
| `void step()` | Führt einen Simulationsschritt aus. | – | – | – |
| `int agentCount()` | Anzahl der Agenten. | – | Agentenanzahl | – |
| `double x(int agent)` | Position x. | `agent`: Agentenindex | x | – |
| `double y(int agent)` | Position y. | `agent`: Agentenindex | y | – |
| `double velocityX(int agent)` | Geschwindigkeit x. | `agent`: Agentenindex | vx | – |
| `double velocityY(int agent)` | Geschwindigkeit y. | `agent`: Agentenindex | vy | – |
| `double radius(int agent)` | Radius. | `agent`: Agentenindex | Radius | – |

## `PerceptionSightSensor`

```text
final class PerceptionSightSensor
```

Zweistufiger Sichtcheck (`#4438`). Stufe 1 prüft Distanz und Winkel im Sichtkegel mit fovealer und peripherer Zone; nur darin wird Stufe 2 ausgeführt: je ein Raycast vom Auge zu Kopf, Becken und Füßen. Das Ziel gilt als erkannt, sobald mindestens ein Knochen eine freie Sichtlinie hat; der Knochen wird zurückgegeben.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PerceptionSightSensor(double fovealHalfAngleDeg, double peripheralHalfAngleDeg, double maxRange)` | Legt Kegelgrößen und Reichweite fest. | `fovealHalfAngleDeg`: halber Öffnungswinkel der fovealen Zone in Grad<br>`peripheralHalfAngleDeg`: halber Öffnungswinkel des gesamten Kegels in Grad<br>`maxRange`: maximale Sichtweite in Metern | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `PerceptionSightSensor.Result evaluate(double ex, double ey, double ez, double fwdX, double fwdY, double fwdZ, double[] bones, SightOccluder occluders)` | Prüft die Sicht vom Auge auf ein Ziel. | `ex`: Auge x<br>`ey`: Auge y<br>`ez`: Auge z<br>`fwdX`: Blickrichtung x (wird normiert)<br>`fwdY`: Blickrichtung y<br>`fwdZ`: Blickrichtung z<br>`bones`: Knochenpunkte des Ziels, je drei Werte in der Reihenfolge von `Bone`<br>`occluders`: Welt-Okkluder für die Raycasts | Ergebnis mit Zone, sichtbarem Knochen und Raycast-Anzahl | – |

## `PerceptionSightSensor.Bone`

```text
static final enum PerceptionSightSensor.Bone
```

Knochenpunkte des Ziels in der Raycast-Reihenfolge.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `HEAD` | Kopf, zuerst geprüft. |
| `PELVIS` | Becken. |
| `FEET` | Füße. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PerceptionSightSensor.Bone[] values()` | – | – | – | – |
| `static PerceptionSightSensor.Bone valueOf(String name)` | – | `name` | – | – |

## `PerceptionSightSensor.Result`

```text
static final record PerceptionSightSensor.Result
```

Ergebnis einer Sichtprüfung.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `zone` | `PerceptionSightSensor.Zone` | Zone, in der das Ziel liegt (`Zone#NONE` außerhalb des Kegels) |
| `visibleBone` | `PerceptionSightSensor.Bone` | Knochen mit freier Sichtlinie, `null` wenn verdeckt |
| `raycasts` | `int` | Anzahl ausgeführter Okklusions-Raycasts |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Result(PerceptionSightSensor.Zone zone, PerceptionSightSensor.Bone visibleBone, int raycasts)` | – | `zone`<br>`visibleBone`<br>`raycasts` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean detected()` | Gibt an, ob das Ziel erkannt wurde. | – | `true`, wenn mindestens ein Knochen sichtbar ist | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `PerceptionSightSensor.Zone zone()` | – | – | – | – |
| `PerceptionSightSensor.Bone visibleBone()` | – | – | – | – |
| `int raycasts()` | – | – | – | – |

## `PerceptionSightSensor.Zone`

```text
static final enum PerceptionSightSensor.Zone
```

Zone im Sichtkegel, in der das Ziel liegt.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `NONE` | Außerhalb des Kegels: keine Stufe 2. |
| `FOVEAL` | Im fovealen Kegel. |
| `PERIPHERAL` | Im peripheren Kegel. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PerceptionSightSensor.Zone[] values()` | – | – | – | – |
| `static PerceptionSightSensor.Zone valueOf(String name)` | – | `name` | – | – |

## `PerceptionState`

```text
final enum PerceptionState
```

Wahrnehmungszustand eines Agenten, aufsteigend nach Dringlichkeit (`#4439`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `UNAWARE` | Nichts Auffälliges wahrgenommen. |
| `SUSPICIOUS` | Verdacht durch leises Geräusch. |
| `ALERT` | Alarm, z. B. durch einen Schuss. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PerceptionState[] values()` | – | – | – | – |
| `static PerceptionState valueOf(String name)` | – | `name` | – | – |

## `PlaceholderAudit`

```text
final class PlaceholderAudit
```

Findet verbliebene KI-Platzhalter in einem Projekt (`#6046`, `#6047`). Ein Platzhalter gilt als ersetzt, sobald sich seine Datei seit der Erzeugung ändert (SHA-256 weicht vom Sidecar-Wert ab) oder die Datei fehlt. Verbliebene Platzhaltersprache ist ein `Severity#ERROR`, verbliebene Platzhalterbilder eine `Severity#WARNING`.

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static List<PlaceholderAudit.Finding> scan(Path projectRoot)` | Durchsucht ein Projektverzeichnis nach Sidecars mit Platzhaltermarke und prüft, ob die Datei unverändert ist. | `projectRoot`: Projektwurzel, muss existieren | verbliebene Platzhalter in Pfadreihenfolge | `IOException`: bei E/A-Fehlern oder beschädigten Sidecars |

## `PlaceholderAudit.Finding`

```text
static final record PlaceholderAudit.Finding
```

Ein verbliebener Platzhalter.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `asset` | `Path` | Platzhalterdatei |
| `kind` | `PlaceholderKind` | Art des Platzhalters |
| `severity` | `PlaceholderAudit.Severity` | Schweregrad |
| `message` | `String` | menschenlesbare Meldung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Finding(Path asset, PlaceholderKind kind, PlaceholderAudit.Severity severity, String message)` | Erstellt den Fund. | `asset`<br>`kind`<br>`severity`<br>`message` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Path asset()` | – | – | – | – |
| `PlaceholderKind kind()` | – | – | – | – |
| `PlaceholderAudit.Severity severity()` | – | – | – | – |
| `String message()` | – | – | – | – |

## `PlaceholderAudit.Severity`

```text
static final enum PlaceholderAudit.Severity
```

Schweregrad eines Fundes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ERROR` | Blockiert den Release-Build. |
| `WARNING` | Meldet den Fund, blockiert den Release-Build nicht. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlaceholderAudit.Severity[] values()` | – | – | – | – |
| `static PlaceholderAudit.Severity valueOf(String name)` | – | `name` | – | – |

## `PlaceholderKind`

```text
final enum PlaceholderKind
```

Art eines KI-erzeugten Platzhalters (`#6046`, `#6047`).

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `VOICE` | Platzhalter-Sprachausgabe; verbleibt sie im Release-Build, ist das ein Fehler (`#6046`). |
| `STORYBOARD_IMAGE` | Storyboard-Platzhalterbild; verbleibt es im Release-Build, ist das eine Warnung (`#6047`). |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static PlaceholderKind[] values()` | – | – | – | – |
| `static PlaceholderKind valueOf(String name)` | – | `name` | – | – |

## `PlaceholderMedia`

```text
final class PlaceholderMedia
```

Erzeugt lokale Platzhalter-Sprachausgabe und Storyboardbilder (`#6046`, `#6047`) und kennzeichnet sie im Sidecar (`.vmeta`) als Platzhalter. Nur lokale Anbieter werden verwendet; entfernte Anbieter werden übergangen. Das Sidecar speichert die Art (`KIND_SETTING`) und den SHA-256 der Datei zum Erzeugungszeitpunkt (`HASH_SETTING`). Ändert sich die Datei danach, gilt sie als ersetzt; siehe `PlaceholderAudit`.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `KIND_SETTING` | `String` | `"ai.placeholder.kind"` | Sidecar-Schlüssel für die Platzhalterart (`PlaceholderKind#name()`). |
| `HASH_SETTING` | `String` | `"ai.placeholder.sha256"` | Sidecar-Schlüssel für den SHA-256 der Datei zum Erzeugungszeitpunkt (hexadezimal). |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PlaceholderMedia(AiProviderRegistry registry)` | Erstellt den Erzeuger. | `registry`: Anbieterregistrierung mit mindestens einem lokalen Anbieter je Fähigkeit | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `Path generateVoice(Path target, String text, String voice, Instant timestamp)` | Erzeugt eine Platzhalter-Sprachausgabe als WAV-Datei. | `target`: Zieldatei; das übergeordnete Verzeichnis muss existieren<br>`text`: zu sprechender Text<br>`voice`: Stimmenkennung, vom Anbieter ausgewertet<br>`timestamp`: Erzeugungszeitpunkt | die geschriebene Zieldatei | `IOException`: bei E/A-Fehlern oder Anbieterfehlern<br>`AiAccessDeniedException`: wenn kein lokaler Sprachsynthese-Anbieter freigegeben ist |
| `Path generateStoryboardImage(Path target, String sceneSketch, Instant timestamp)` | Erzeugt ein grobes Storyboardbild als PPM-Datei. | `target`: Zieldatei; das übergeordnete Verzeichnis muss existieren<br>`sceneSketch`: Beschreibung der Szene, aus der das Bild entsteht<br>`timestamp`: Erzeugungszeitpunkt | die geschriebene Zieldatei | `IOException`: bei E/A-Fehlern oder Anbieterfehlern<br>`AiAccessDeniedException`: wenn kein lokaler Bildanbieter freigegeben ist |

## `PromptTemplate`

```text
final class PromptTemplate
```

Versionierte Prompt-Vorlage mit Platzhaltern `{{name}}`, Modellbindung und Änderungsverlauf (`#6040`). Jede Änderung über `revise(String, String)` erzeugt eine neue, unveränderliche Version. Ergebnisse, die über `render(int, Map)` entstehen, tragen die Versionsnummer der Vorlage, mit der sie erzeugt wurden, und bleiben dieser Version zugeordnet, auch wenn die Vorlage später geändert wird.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `PromptTemplate(String id, String body, String modelBinding)` | Legt eine Vorlage mit Version 1 an. | `id`: Kennung der Vorlage, darf nicht leer sein<br>`body`: Vorlagentext der ersten Version<br>`modelBinding`: Modell der ersten Version | `IllegalArgumentException`: wenn `id` leer ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String id()` | Liefert die Kennung der Vorlage. | – | Vorlagen-ID | – |
| `int revise(String body, String modelBinding)` | Ändert die Vorlage und legt eine neue Version an. Vorherige Versionen bleiben unverändert erhalten. | `body`: neuer Vorlagentext<br>`modelBinding`: Modell der neuen Version | Nummer der neuen Version | `IllegalArgumentException`: wenn die Modellbindung leer ist |
| `int currentVersion()` | Liefert die aktuelle Versionsnummer. | – | höchste vorhandene Versionsnummer | – |
| `List<PromptTemplate.Version> history()` | Liefert den vollständigen Änderungsverlauf in Versionsreihenfolge. | – | unveränderliche Liste aller Versionen | – |
| `PromptTemplate.Run render(int version, Map<String, String> values)` | Rendert eine bestimmte Version mit den angegebenen Werten. | `version`: Versionsnummer, die gerendert werden soll<br>`values`: Platzhalterwerte nach Name | Ergebnis mit Zuordnung zur gerenderten Version | `IllegalArgumentException`: wenn die Version nicht existiert oder ein Platzhalter keinen Wert hat |
| `PromptTemplate.Run renderCurrent(Map<String, String> values)` | Rendert die aktuelle Version. | `values`: Platzhalterwerte nach Name | Ergebnis mit Zuordnung zur aktuellen Version | `IllegalArgumentException`: wenn ein Platzhalter keinen Wert hat |

## `PromptTemplate.Run`

```text
static final record PromptTemplate.Run
```

Ergebnis einer Vorlagen-Befüllung mit Zuordnung zu Vorlage, Version und Modell.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `templateId` | `String` | Kennung der Vorlage |
| `version` | `int` | Versionsnummer, mit der das Ergebnis gerendert wurde |
| `modelBinding` | `String` | Modellbindung dieser Version |
| `text` | `String` | gerenderter Prompt |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Run(String templateId, int version, String modelBinding, String text)` | – | `templateId`<br>`version`<br>`modelBinding`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String templateId()` | – | – | – | – |
| `int version()` | – | – | – | – |
| `String modelBinding()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `PromptTemplate.Version`

```text
static final record PromptTemplate.Version
```

Eine unveränderliche Version einer Vorlage.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `number` | `int` | Versionsnummer, beginnend bei 1 |
| `body` | `String` | Vorlagentext mit Platzhaltern |
| `modelBinding` | `String` | Modell, an das diese Version gebunden ist |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Version(int number, String body, String modelBinding)` | Prüft die Felder der Version. | `number`: Versionsnummer, muss positiv sein<br>`body`: Vorlagentext, darf nicht `null` sein<br>`modelBinding`: Modellbindung, darf nicht leer sein | `IllegalArgumentException`: wenn die Versionsnummer nicht positiv oder die Modellbindung leer ist<br>`NullPointerException`: wenn `body` oder `modelBinding` `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int number()` | – | – | – | – |
| `String body()` | – | – | – | – |
| `String modelBinding()` | – | – | – | – |

## `ProofreadFinding`

```text
final record ProofreadFinding
```

Fund des Lektorats (`#6038`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `line` | `int` | Zeilennummer ab 1 |
| `column` | `int` | Spalte in der Quellzeile (ab 0) |
| `length` | `int` | Länge des beanstandeten Abschnitts |
| `category` | `ProofreadFinding.Category` | Art des Fundes |
| `message` | `String` | Begründung |
| `suggestion` | `String` | Ersatztext oder `null`, wenn nur ein Hinweis möglich ist |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ProofreadFinding(int line, int column, int length, ProofreadFinding.Category category, String message, String suggestion)` | – | `line`<br>`column`<br>`length`<br>`category`<br>`message`<br>`suggestion` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `int line()` | – | – | – | – |
| `int column()` | – | – | – | – |
| `int length()` | – | – | – | – |
| `ProofreadFinding.Category category()` | – | – | – | – |
| `String message()` | – | – | – | – |
| `String suggestion()` | – | – | – | – |

## `ProofreadFinding.Category`

```text
static final enum ProofreadFinding.Category
```

Art eines Fundes.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SPELLING` | Rechtschreibung. |
| `GRAMMAR` | Grammatik und Kommasetzung. |
| `TYPOGRAPHY` | Zeichensetzung, Leerzeichen, Großschreibung. |
| `REPETITION` | Wortwiederholung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static ProofreadFinding.Category[] values()` | – | – | – | – |
| `static ProofreadFinding.Category valueOf(String name)` | – | `name` | – | – |

## `ScriptProofreader`

```text
final class ScriptProofreader
```

Offline-Lektorat für deutsche Skripttexte (`#6038`): häufige Fehlschreibungen, typische Grammatikfehler, Zeichensetzung und Wortwiederholungen, jeweils mit annehmbarem Korrekturvorschlag. Regelbasiert, ohne Wörterbuch und ohne Sprachmodell: beliebige Tippfehler außerhalb der Regelliste werden nicht erkannt. Textmarken (`{…}`, `[…]`) werden übersprungen.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `ScriptProofreader()` | Erzeugt das Lektorat. | – | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `List<ProofreadFinding> check(String script)` | Prüft alle Textzeilen eines Skripts. | `script`: Skripttext | Funde, nach Zeile und Spalte sortiert | – |
| `String apply(String script, ProofreadFinding finding)` | Übernimmt den Vorschlag eines Fundes. | `script`: Skripttext, auf dem der Fund ermittelt wurde<br>`finding`: Fund mit Vorschlag | geänderter Skripttext | `IllegalArgumentException`: wenn der Fund keinen Vorschlag hat |

## `SightOccluder`

```text
interface SightOccluder
```

Okklusionsabfrage für Sichtlinien (`#4438`). Die Welt (z. B. Collider aus `physics`) implementiert diese Schnittstelle, damit `ai` keine Geometrie-Abhängigkeit erhält.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NONE` | `SightOccluder` | – | Okkluder ohne Geometrie: keine Sichtlinie wird blockiert. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `boolean blocks(double ox, double oy, double oz, double tx, double ty, double tz)` | Prüft, ob das Liniensegment von Ursprung zu Ziel an einem Hindernis hängen bleibt. | `ox`: Ursprung x<br>`oy`: Ursprung y<br>`oz`: Ursprung z<br>`tx`: Ziel x<br>`ty`: Ziel y<br>`tz`: Ziel z | `true`, wenn die Sichtlinie blockiert ist | – |

## `SoundClass`

```text
final enum SoundClass
```

Klassifikation akustischer Ereignisse (`#4439`) mit Quellpegel bei 1 m und maximaler Hörreichweite.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `FOOTSTEP` | Schrittgeräusch: leise, kurze Reichweite. |
| `GUNSHOT` | Schuss: laut, große Reichweite, löst Alarm aus. |
| `VOICE` | Stimme: mittlerer Pegel und Reichweite. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SoundClass[] values()` | – | – | – | – |
| `static SoundClass valueOf(String name)` | – | `name` | – | – |
| `double sourceDbAtOneMeter()` | Gibt den Quellpegel bei 1 m zurück. | – | Pegel in dB | – |
| `double maxRange()` | Gibt die maximale Hörreichweite zurück. | – | Reichweite in Metern | – |

## `SoundMaterial`

```text
final enum SoundMaterial
```

Material einer Wand mit Transmissionsverlust (`#4439`). Der Wert ist die Dämpfung in dB je Durchquerung.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `CONCRETE` | Beton: dichte Wand, hohe Dämpfung. |
| `BRICK` | Ziegel. |
| `WOOD` | Holz: geringe Dämpfung. |
| `GLASS` | Glas: kaum Dämpfung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SoundMaterial[] values()` | – | – | – | – |
| `static SoundMaterial valueOf(String name)` | – | `name` | – | – |
| `double transmissionLossDb()` | Gibt den Transmissionsverlust je Durchquerung zurück. | – | Dämpfung in dB | – |

## `SoundOcclusion`

```text
interface SoundOcclusion
```

Summe der Schalldämpfung entlang eines Schallpfades (`#4439`). Die Welt implementiert diese Schnittstelle, `ai` bleibt geometrie-frei.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `NONE` | `SoundOcclusion` | – | Keine Wände: keine Dämpfung. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double lossDb(double sx, double sy, double sz, double lx, double ly, double lz)` | Berechnet den Verlust entlang des Pfades von Quelle zu Hörer. | `sx`: Quelle x<br>`sy`: Quelle y<br>`sz`: Quelle z<br>`lx`: Hörer x<br>`ly`: Hörer y<br>`lz`: Hörer z | Dämpfung in dB (nicht negativ) | – |

## `SquadAttackCoordinator`

```text
final class SquadAttackCoordinator
```

Token-Budget für gleichzeitige Angriffe einer Gruppe (`#4442`). Je Angriffsart gibt es eine feste Zahl Tokens. Ein Gegner, der ein Token erhält, greift an; alle anderen weichen auf eine Flank- oder Wartposition aus. Freie Tokens werden beim nächsten `assign` vergeben, sobald ein Angreifer mit `release` fertig ist.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SquadAttackCoordinator(int meleeTokens, int rangedTokens)` | Legt die Token-Anzahl je Angriffsart fest. | `meleeTokens`: gleichzeitige Nahkampfangriffe<br>`rangedTokens`: gleichzeitige Fernkampfangriffe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `void register(int enemyId)` | Nimmt einen Gegner in die Gruppe auf; seine Platzierung richtet sich nach der Aufnahmereihenfolge. | `enemyId`: Gegner-ID | – | – |
| `SquadAttackCoordinator.Role assign(int enemyId, SquadAttackCoordinator.AttackKind kind)` | Bestimmt die Rolle eines Gegners für diesen Schritt. Hält er bereits ein Token, bleibt er im Angriff. Sonst erhält er ein freies Token oder weicht auf eine Flank- oder Wartposition aus. | `enemyId`: Gegner-ID; muss vorher mit `register` aufgenommen sein<br>`kind`: gewünschte Angriffsart | die neue Rolle | `IllegalArgumentException`: bei unbekanntem Gegner |
| `void release(int enemyId)` | Gibt das Token eines Gegners frei, etwa nach Ende oder Tod seines Angriffs. | `enemyId`: Gegner-ID | – | – |
| `int count(SquadAttackCoordinator.AttackKind kind)` | Zählt die aktuellen Angreifer einer Art. | `kind`: Angriffsart | Anzahl belegter Tokens | – |
| `double[] position(int enemyId)` | Gibt die zugewiesene Position eines Gegners zurück: Angreifer nahe am Ziel, Flanker im mittleren Ring, Wartende im äußeren Ring. Der Ring liegt im Winkel seines Platzes um den Ursprung. | `enemyId`: Gegner-ID | `{x, y}` um den Ursprung der Gruppe | `IllegalArgumentException`: bei unbekanntem Gegner |

## `SquadAttackCoordinator.AttackKind`

```text
static final enum SquadAttackCoordinator.AttackKind
```

Angriffsart, für die ein Token benötigt wird.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `MELEE` | Nahkampf. |
| `RANGED` | Fernkampf. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SquadAttackCoordinator.AttackKind[] values()` | – | – | – | – |
| `static SquadAttackCoordinator.AttackKind valueOf(String name)` | – | `name` | – | – |

## `SquadAttackCoordinator.Role`

```text
static final enum SquadAttackCoordinator.Role
```

Rolle eines Gegners im aktuellen Moment.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `ATTACK` | Hält ein Token und greift an. |
| `FLANK` | Weicht seitlich auf eine Flankenposition aus. |
| `WAIT` | Wartet auf einer äußeren Position. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static SquadAttackCoordinator.Role[] values()` | – | – | – | – |
| `static SquadAttackCoordinator.Role valueOf(String name)` | – | `name` | – | – |

## `SteeringController`

```text
final class SteeringController
```

Kombinierter Bewegungsregler für einen Agenten (`#4449`). Pro Schritt: • Pfadfolge: Richtung zum nächsten Wegpunkt einer vom Aufrufer gelieferten Polylinie (z. B. NavMesh); • Ankunftsbremse: Geschwindigkeit fällt linear mit der Reststrecke im Bremsradius, mindestens `MIN_SPEED`; • RVO2-Ausweichung über `OrcaSimulator`, nur wenn Nachbarn übergeben werden; • Wand-Gleitprojektion: Die Position wird auf den Abstand `agentRadius` zu jedem Wandsegment gesetzt, und nur die Geschwindigkeit in Richtung der Wand wird entfernt. Der Agent stoppt, sobald er höchstens `stopTolerance` vom Endpunkt entfernt ist. Wegpunkte gelten ab `waypointRadius` als erreicht.

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MIN_SPEED` | `double` | `0.1` | Mindestgeschwindigkeit der Ankunftsbremse in m/s, damit der Agent das Ziel erreicht. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SteeringController(double startX, double startY, double[][] waypoints, List<WallSegment> walls, double maxSpeed, double agentRadius, double slowRadius)` | Legt Start, Pfad, Wände und Bewegungsparameter fest. | `startX`: Startposition x<br>`startY`: Startposition y<br>`waypoints`: Pfad als `{x, y}`-Liste, mindestens zwei Punkte<br>`walls`: Wandsegmente<br>`maxSpeed`: Höchstgeschwindigkeit in m/s<br>`agentRadius`: Agentenradius in Metern<br>`slowRadius`: Radius der Ankunftsbremse in Metern | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `double x()` | Gibt die aktuelle x-Position zurück. | – | x | – |
| `double y()` | Gibt die aktuelle y-Position zurück. | – | y | – |
| `double vx()` | Gibt die aktuelle Geschwindigkeit in x zurück. | – | vx | – |
| `double vy()` | Gibt die aktuelle Geschwindigkeit in y zurück. | – | vy | – |
| `boolean arrived()` | Gibt an, ob der Endpunkt erreicht ist. | – | `true` nach Ankunft | – |
| `double remainingPathLength()` | Berechnet die Reststrecke entlang der Polylinie ab der aktuellen Position. | – | Länge in Metern | – |
| `void step(double dt, double[][] neighbours)` | Führt einen Steuerschritt aus. | `dt`: Schrittweite in Sekunden<br>`neighbours`: Nachbarn als `{x, y, vx, vy, radius}`; leer ohne RVO2-Ausweichung | – | – |

## `StorySummarizer`

```text
final class StorySummarizer
```

Regelbasierte, extraktive Zusammenfassungen von Kapiteln und Zweigen (`#6045`). Eine Figur tritt in einer Szene auf, wenn sie spricht oder mit `show` eingeblendet wird. Figuren müssen per `define id = Character("Anzeigename")` deklariert sein; Erzähler (`Character(None)`) und nicht deklarierte Requisiten zählen nicht. Die Ausgabe nutzt Anzeigenamen. Eine Prosa-Zusammenfassung über ein Sprachmodell ist nicht enthalten.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `StorySummarizer(Map<String, String> displayNames)` | Erstellt einen Zusammenfasser. | `displayNames`: Kennung zu Anzeigename; `null` als Wert markiert einen Erzähler | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static Map<String, String> characterDefinitions(List<String> scriptSources)` | Liest die Figurendefinitionen aus allen Skriptquellen eines Projekts. | `scriptSources`: Skripttexte (z. B. je `.vjava`-Datei) | Kennung zu Anzeigename; `null` für Erzähler | – |
| `StorySummarizer.Summary summarize(String title, String script)` | Fasst ein Kapitel oder einen Zweig zusammen. Eine Szene beginnt bei jeder `label`-Zeile. | `title`: Titel des Kapitels oder Zweigs<br>`script`: Skripttext des Kapitels oder Zweigs | Zusammenfassung mit Figurenliste je Szene | – |

## `StorySummarizer.SceneSummary`

```text
static final record StorySummarizer.SceneSummary
```

Zusammenfassung einer Szene.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `label` | `String` | Name der Szene (Marke) oder `(Anfang)` für Zeilen vor der ersten Marke |
| `characters` | `List<String>` | Anzeigenamen der auftretenden Figuren, sortiert |
| `lineCount` | `int` | Anzahl der Dialogzeilen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `SceneSummary(String label, List<String> characters, int lineCount)` | Erstellt die Szenenzusammenfassung und kopiert die Figurenliste. | `label`<br>`characters`<br>`lineCount` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String label()` | – | – | – | – |
| `List<String> characters()` | – | – | – | – |
| `int lineCount()` | – | – | – | – |

## `StorySummarizer.Summary`

```text
static final record StorySummarizer.Summary
```

Zusammenfassung eines Kapitels oder Zweigs.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `title` | `String` | Titel |
| `characters` | `List<String>` | Anzeigenamen aller auftretenden Figuren, sortiert |
| `scenes` | `List<StorySummarizer.SceneSummary>` | Szenen in Quellreihenfolge |
| `text` | `String` | lesbare Kurzfassung |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Summary(String title, List<String> characters, List<StorySummarizer.SceneSummary> scenes, String text)` | Erstellt die Zusammenfassung und kopiert die Listen. | `title`<br>`characters`<br>`scenes`<br>`text` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String title()` | – | – | – | – |
| `List<String> characters()` | – | – | – | – |
| `List<StorySummarizer.SceneSummary> scenes()` | – | – | – | – |
| `String text()` | – | – | – | – |

## `TranslationDraft`

```text
final record TranslationDraft
```

Unbestätigter Übersetzungsentwurf (`#6039`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `source` | `String` | Quelltext |
| `translation` | `String` | Entwurfstext |
| `language` | `String` | Zielsprache |
| `providerId` | `String` | Anbieter |
| `model` | `String` | Modell |

**Felder und Konstanten**

| Name | Typ | Wert | Beschreibung |
| :--- | :--- | :--- | :--- |
| `MARKER` | `String` | `"[ENTWURF]"` | Kennzeichnung jedes Entwurfs. |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslationDraft(String source, String translation, String language, String providerId, String model)` | – | `source`<br>`translation`<br>`language`<br>`providerId`<br>`model` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `String marked()` | Darstellung mit Entwurfskennzeichnung. | – | markierter Text | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String source()` | – | – | – | – |
| `String translation()` | – | – | – | – |
| `String language()` | – | – | – | – |
| `String providerId()` | – | – | – | – |
| `String model()` | – | – | – | – |

## `TranslationDraftAssistant`

```text
final class TranslationDraftAssistant
```

Glossargestützte Übersetzungsentwürfe (`#6039`). Glossarbegriffe und Figurennamen werden vor der Anfrage durch Platzhalter ersetzt und danach durch die vorgegebene Übersetzung. Geht ein Platzhalter im Modell verloren, wird einmal neu angefragt und sonst kein Entwurf geliefert. Die Übersetzungsgüte selbst hängt vom angeschlossenen `AiProvider` ab.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslationDraftAssistant(AiProviderRegistry registry)` | Erzeugt den Assistenten. | `registry`: Zugang zu den Anbietern | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TranslationDraft draft(String source, String language, TranslationGlossary glossary)` | Erzeugt einen Entwurf. | `source`: Quelltext<br>`language`: Zielsprache<br>`glossary`: Projektglossar | Entwurf | `IOException`: bei Anbieterfehlern oder wenn das Modell Glossarbegriffe verliert |

## `TranslationGlossary`

```text
final record TranslationGlossary
```

Projektglossar: Quellbegriff → vorgegebene Übersetzung (`#6039`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `terms` | `Map<String, String>` | Begriffe; gebeugte Formen mit Umlautwechsel als eigene Einträge führen |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TranslationGlossary(Map<String, String> terms)` | Kopiert die Begriffe. | `terms`: Begriffe | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TranslationGlossary withCharacterNames(String script)` | Ergänzt die Figurennamen aus `Character("…")`-Definitionen; vorhandene Einträge haben Vorrang, neue Namen bleiben unübersetzt. | `script`: Skripttext mit Definitionen | erweitertes Glossar | – |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `Map<String, String> terms()` | – | – | – | – |

## `TransmissionLog`

```text
final class TransmissionLog
```

Protokoll jeder Anfrage an einen Cloud-Anbieter mit Anbieter und Datenumfang (`#6044`). Erfasst werden gesendete, fehlgeschlagene und blockierte Anfragen, damit auch abgelehnte Versuche nachvollziehbar bleiben. Lokale Anbieter erzeugen keinen Eintrag, da ihre Verarbeitung keine Übertragung ist. Die Klasse ist thread-sicher.

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `TransmissionLog()` | Legt ein Protokoll mit der Systemuhr in UTC an. | – | – |
| `TransmissionLog(Clock clock)` | Legt ein Protokoll mit einer bestimmten Uhr an. | `clock`: Uhr für die Zeitstempel, darf nicht `null` sein | `NullPointerException`: wenn `clock` `null` ist |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `TransmissionLog.Entry record(String projectId, String providerId, String capability, String dataScope, TransmissionLog.Outcome outcome)` | Hängt einen Eintrag an das Protokoll an. | `projectId`: Projektkennung<br>`providerId`: Anbieterkennung<br>`capability`: angefragte Fähigkeit<br>`dataScope`: Datenumfang der Anfrage<br>`outcome`: Ergebnis der Anfrage | der angehängte Eintrag | `NullPointerException`: wenn ein Argument `null` ist |
| `List<TransmissionLog.Entry> entries()` | Liefert alle Einträge in Reihenfolge der Entstehung. | – | unveränderliche Kopie des Protokolls | – |

## `TransmissionLog.Entry`

```text
static final record TransmissionLog.Entry
```

Ein Protokolleintrag.

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `sequence` | `long` | laufende Nummer ab 1 |
| `at` | `Instant` | Zeitpunkt laut Uhr des Protokolls |
| `projectId` | `String` | Projekt, dessen Daten betroffen sind |
| `providerId` | `String` | Anbieter der Anfrage |
| `capability` | `String` | angefragte Fähigkeit |
| `dataScope` | `String` | Beschreibung des Datenumfangs (Zeichenzahl der Eingabe, Parameternamen) |
| `outcome` | `TransmissionLog.Outcome` | Ergebnis der Anfrage |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `Entry(long sequence, Instant at, String projectId, String providerId, String capability, String dataScope, TransmissionLog.Outcome outcome)` | – | `sequence`<br>`at`<br>`projectId`<br>`providerId`<br>`capability`<br>`dataScope`<br>`outcome` | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `long sequence()` | – | – | – | – |
| `Instant at()` | – | – | – | – |
| `String projectId()` | – | – | – | – |
| `String providerId()` | – | – | – | – |
| `String capability()` | – | – | – | – |
| `String dataScope()` | – | – | – | – |
| `TransmissionLog.Outcome outcome()` | – | – | – | – |

## `TransmissionLog.Outcome`

```text
static final enum TransmissionLog.Outcome
```

Ergebnis einer protokollierten Anfrage.

**Werte**

| Wert | Bedeutung |
| :--- | :--- |
| `SENT` | Anfrage gesendet und beantwortet. |
| `FAILED` | Anfrage gesendet, Anbieter lieferte keine Antwort. |
| `BLOCKED_NOT_APPROVED` | Nicht gesendet: Anbieter nicht freigegeben oder Trainingsnutzung nicht deaktiviert. |
| `BLOCKED_BUDGET` | Nicht gesendet: Monatsbudget erschöpft. |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `static TransmissionLog.Outcome[] values()` | – | – | – | – |
| `static TransmissionLog.Outcome valueOf(String name)` | – | `name` | – | – |

## `UtilityAction`

```text
final record UtilityAction
```

Kandidaten-Aktion der Utility-AI (`#4432`).

**Komponenten**

| Name | Typ | Beschreibung |
| :--- | :--- | :--- |
| `name` | `String` | Name |
| `rank` | `int` | Prioritätsklasse (erste Bewertungsstufe: höherer Rang mit Score `> 0` gewinnt) |
| `weight` | `double` | Gewicht des Scores (`> 0`) |
| `considerations` | `List<UtilityAction.Consideration>` | Considerations |

**Konstruktoren**

| Signatur | Beschreibung | Argumente | Exceptions |
| :--- | :--- | :--- | :--- |
| `UtilityAction(String name, int rank, double weight, List<UtilityAction.Consideration> considerations)` | Prüft die Parameter. | `name`: Name<br>`rank`: Rang<br>`weight`: Gewicht<br>`considerations`: Considerations | – |

**Methoden**

| Signatur | Beschreibung | Argumente | Rückgabe | Exceptions |
| :--- | :--- | :--- | :--- | :--- |
| `final String toString()` | – | – | – | – |
| `final int hashCode()` | – | – | – | – |
| `final boolean equals(Object o)` | – | `o` | – | – |
| `String name()` | – | – | – | – |
| `int rank()` | – | – | – | – |
| `double weight()` | – | – | – | – |
| `List<UtilityAction.Consideration> considerations()` | – | – | – | – |
