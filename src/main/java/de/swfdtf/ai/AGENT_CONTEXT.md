# Package `de.swfdtf.ai` — AGENT_CONTEXT

## Zweck des Pakets
Spiel-KI-Kern (P0-Welle 14, `#4422`, `#4423`, `#4425`, `#4427`); die NavMesh-Pipeline (`#4424`) liegt in
`de.swfdtf.world`, der hierarchische Seed-Generator (`#4426`) in `de.swfdtf.math`.

- **Behavior-Tree (`#4422`)**: `BehaviorTreeProgram` kompiliert einen Baum (Builder) in ein flaches `int[]`
  (je Knoten `[opcode, argument, size, slot]`, Kinder folgen vorwärts → zyklenfrei). `BehaviorTreeRuntime` wertet ihn
  für viele Agenten aus und hält den Fortsetzungsindex laufender Sequenzen/Selektoren in einem flachen `int[]`;
  ein Tick allokiert nichts. Blätter über `BtLeafHandler`, Ergebnis `BtStatus`.
- **Blackboard (`#4423`)**: `BlackboardRegistry` vergibt typisierte `BlackboardKey<T>`-Handles mit Heimat-Scope
  (`BlackboardScope`: `ENTITY` → `SQUAD` → `FACTION` → `GLOBAL`); `Blackboard` liest/schreibt in O(1) über ein nach
  Scope indiziertes Eltern-Array, prüft Typen zusätzlich zur Laufzeit, führt Dirty-Bitmasken und benachrichtigt
  `Blackboard.ChangeListener` nach Schlüssel-Bitmaske.
- **GOAP (`#4425`)**: `GoapPlanner` plant kostenoptimal per A* vorwärts oder rückwärts (Regression) über
  `GoapState` (Maske + Werte als `long`-Wörter; 1 Wort = 64-Bit, mehr Wörter = erweiterbar); zulässige, konsistente
  Heuristik; Ergebnis `GoapPlan` aus `GoapAction`s.
- **ORCA (`#4427`)**: `OrcaSimulator` (RVO2-Algorithmus ohne statische Hindernisse) mit `AgentKdTree`-Nachbarsuche,
  ORCA-Halbebenen und 2D-LP (LP1–LP3); Structure-of-Arrays, allokationsfreier Tick.

- **Composites und Dekoratoren (`#4429`, `#4430`)**: `Sequence`/`Selector` mit Gedächtnis, `ReactiveSequence`/
  `ReactiveSelector`, `Parallel` (`BtParallelPolicy`, fertige Kinder werden gemerkt); `Inverter`, `Repeater`,
  `Cooldown`, `Timeout`, `BlackboardCondition` (`BtAbortPolicy`), `ForceSuccess`. Abgebrochene laufende Aktionen
  erhalten `BtLeafHandler.abort`; Zeit kommt über `setTime`/`tick(agent, nowNanos)`. `LOWER_PRIORITY` wirkt auf
  direkte Kinder eines Selektors (mit Gedächtnis) beim Wechsel der Bedingung von falsch auf wahr.
- **Behavior-DSL (`#4428`)**: `behavior Name { ... }` in `.vjava`; `VJavaParser` legt den Block als
  `CoreDeclaration` (`behavior`) ab, `BehaviorDslCompiler` senkt ihn auf `BehaviorTreeProgram`
  (`KAG-AI-001` Kind-Kardinalität, `KAG-AI-002` sonstige Fehler). `ai` importiert `parser` nicht.
- **Live-Debugger (`#4431`)**: `BtDebugServer` (als `BtTracer`) und `BtDebugClient`, binär über Loopback-TCP.
  Noch nicht in die Studio-Oberfläche eingebaut.
- **Utility-AI (`#4432`)**: `UtilityScorer` (Rang, dann gewichtetes geometrisches Mittel der Kurvenantworten).
- **GOAP-Replanning (`#4433`)**: `GoapReplanMonitor` mit Hysterese.

- **Kapitel 18 (`#4452`–`#4460`)**: dynamische Plätze (`slot`, `BehaviorTreeRuntime.inject`), `BtWakeupQueue`,
  `BlackboardSnapshot`, Momentum in `UtilityScorer`, `UtilityNormalizer`, `GoapActionBuilder`, `GoapDslCompiler`
  (`goap_action`), `GoapGoalArbitrator`, `GoapTrace` (Anzeige: `de.swfdtf.tools.GoapPlanInspector`).

Nicht thread-sicher (Ausnahme: `BlackboardRegistry`). Noch keine Anbindung an ECS, `JobSystem` oder Skriptbefehle.

- **KI-Anbieter-SPI (`#6022`, P0-Welle 26)**: `AiProvider` abstrahiert lokale und entfernte Sprach-, Bild- und
  Sprachmodelle mit Fähigkeitsabfrage (`AiCapability`); Referenzen `LocalMockAiProvider` (deterministisch, ohne
  Netzwerk) und `HttpAiProvider` (HTTP/JSON über `java.net.http`, immer `remote()`). `AiProviderRegistry` ist die
  einzige Zugangsstelle: vor jedem Aufruf prüft sie `AiProjectPolicy.permits` (Cloud nur bei `cloudAllowed` und
  namentlicher Freigabe) und bevorzugt lokale Anbieter; ohne Freigabe wird ein Cloud-Anbieter nie aufgerufen
  (`AiAccessDeniedException`).
- **Herkunftskennzeichnung (`#6025`, P0-Welle 26)**: `AiProvenance` speichert Anbieter, Modell, Version, Zeitpunkt
  und Bearbeitungsart (`AiEditKind`) als `ai.provenance.*`-Einstellungen in der `.vmeta` (`assets.AssetMeta`);
  `writeAsset` schreibt KI-Ergebnis + Sidecar in einem Schritt (bestehende Assets → `MODIFIED`, GUID bleibt).
  `C2paManifest` exportiert ein Ed25519-signiertes C2PA-JSON-Manifest (`c2pa.actions.v2`, `c2pa.hash.data`) und
  prüft es (Hash, Signatur, vertrauenswürdiger Schlüssel). Binäre JUMBF-/COSE-Einbettung mit X.509-Kette ist nicht
  enthalten.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.assets` (`AssetMeta`, `AssetGuid`, `ImportSettings`) in `AiProvenance` (P0-Welle 26).
- Externe Bibliotheken: `com.google.gson.*` (`HttpAiProvider`, `C2paManifest`); sonst nur `java.base`
  (`java.net.http`, `java.security` für Ed25519).

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `BtStatus` | `enum` | `SUCCESS`, `FAILURE`, `RUNNING`. |
| `BtLeafHandler` | `interface` | Ausführung von Bedingungs-/Aktionsblättern. |
| `BehaviorTreeProgram` | `final class` | Flacher Bytecode eines Behavior-Trees; Opcodes `OP_*`. |
| `BehaviorTreeProgram.Builder` | `final class` | Stapelbasierter Builder (`sequence`, `selector`, `parallel`, `inverter`, `succeeder`, `condition`, `action`, `end`, `build`). |
| `BehaviorTreeRuntime` | `final class` | Allokationsfreie Auswertung für viele Agenten (`tick`, `tickAll`, `reset`). |
| `BlackboardScope` | `enum` | `ENTITY`, `SQUAD`, `FACTION`, `GLOBAL`. |
| `BlackboardKey` | `final class` | Typisiertes Key-Handle (dichter Index, Typ, Scope, Vorgabe, Maskenbit). |
| `BlackboardRegistry` | `final class` | Definiert Schlüssel; wird beim ersten Blackboard versiegelt. |
| `Blackboard` | `final class` | Scope-Ebene mit O(1)-Zugriff, Vererbung, Dirty-Maske und Listenern. |
| `Blackboard.ChangeListener` | `interface` | Rückruf bei Wertänderung. |
| `GoapState` | `final class` | Teilbelegter Bit-Weltzustand (Maske + Werte, beliebig viele Wörter). |
| `GoapAction` | `record` | Aktion mit Kosten, Vorbedingungen, Effekten. |
| `GoapPlan` | `record` | Aktionsfolge, Gesamtkosten, expandierte Knoten. |
| `BlackboardSnapshot` | `final class` | Binäre Sicherung von ENTITY-/GLOBAL-Tafeln (`#4455`). |
| `BtWakeupQueue` | `final class` | Weckliste für schlafende Bäume (`#4454`). |
| `UtilityNormalizer` | `record` | Normalisierer mit Clamping (`#4457`). |
| `GoapActionBuilder` | `final class` | Fluenter Aufbau einer `GoapAction` (`#4458`). |
| `GoapDslCompiler` | `final class` | `goap_action`-Blöcke aus `.vjava` (`#4458`). |
| `GoapGoalArbitrator` | `final class` | Wählt das dringendste Ziel (`#4459`). |
| `GoapTrace` | `final class` | Suchprotokoll für den Plan-Debugger (`#4460`). |
| `CrowdDeadlockResolver` | `final class` | Löst Blockaden durch einseitiges Ausweichen (`#4468`). |
| `FormationController` | `final class` | Keil, Linie, Kolonne, Kreis samt Nachführen (`#4469`). |
| `LightLevel` | `final class` | Licht am Ziel verkürzt die Sicht (`#4470`). |
| `StealthProfile` | `record` | Ducken, Bewuchs, Kleidung (`#4471`). |
| `PortalSoundOcclusion` | `final class` | Schallweg durch offene Türen (`#4472`). |
| `AlertnessStateMachine` | `final class` | Wachsamkeitsstufen mit Ereignissen (`#4473`). |
| `SquadKnowledge` | `final class` | Meldungen per Ruf oder Funk mit Verzögerung (`#4474`). |
| `SmartObject` | `final class` | Reservierbare Plätze mit Teilbaum (`#4475`). |
| `RoleRoster` | `final class` | Ersatz für kritische Rollen ab dem Folgetag (`#4476`). |
| `GoapPlanner` | `final class` | A*-Planer vorwärts/rückwärts. |
| `GoapPlanner.Direction` | `enum` | `FORWARD`, `BACKWARD`. |
| `AgentKdTree` | `final class` | 2D-KD-Baum für k-nächste Nachbarn im Radius. |
| `OrcaSimulator` | `final class` | ORCA-Crowd-Solver (`addAgent`, `setGoal`, `setPreferredVelocity`, `step`). |
| `AiCapability` | `enum` | `TEXT_GENERATION`, `IMAGE_GENERATION`, `SPEECH_SYNTHESIS`, `SPEECH_RECOGNITION` (`#6022`). |
| `AiRequest` | `record` | Anfrage (Fähigkeit, Eingabe, sortierte Parameter) (`#6022`). |
| `AiResponse` | `record` | Antwort mit Anbieter, Modell, Version, MIME-Typ, Nutzdaten (`#6022`). |
| `AiProvider` | `interface` | SPI: `id`, `remote`, `capabilities`, `supports`, `generate` (`#6022`). |
| `LocalMockAiProvider` | `final class` | Lokaler deterministischer Referenz-Anbieter (Text, PPM-Bild, WAV, Transkript) (`#6022`). |
| `HttpAiProvider` | `final class` | Entfernter Anbieter über HTTP/JSON, injizierbarer `HttpClient` (`#6022`). |
| `AiProjectPolicy` | `record` | Projektfreigabe: Cloud nur bei `cloudAllowed` + namentlicher Freigabe; `LOCAL_ONLY` (`#6022`). |
| `AiProviderRegistry` | `final class` | Zugangsstelle mit Freigabeprüfung vor jedem Aufruf, Fähigkeitsabfrage, lokale Anbieter zuerst (`#6022`). |
| `AiAccessDeniedException` | `final class` | Kein freigegebener Anbieter (`#6022`). |
| `AiEditKind` | `enum` | `GENERATED`/`MODIFIED` mit C2PA-Aktion und IPTC-`digitalSourceType` (`#6025`). |
| `AiProvenance` | `record` | Herkunftsdaten in der `.vmeta` (`applyTo`, `from`, `recordFor`, `writeAsset`) (`#6025`). |
| `C2paManifest` (+ `Verification`) | `final class` / `record` | Export und Prüfung signierter C2PA-JSON-Manifeste (`#6025`). |
| `PromptTemplate` (+ `Version`, `Run`) | `final class` / `record` | Versionierte Prompt-Vorlage mit `{{name}}`-Platzhaltern und Modellbindung; Änderung erzeugt neue Version, Ergebnisse behalten ihre Version (`#6040`). |
| `ContextAssembler` (+ `Kind`, `Item`, `Result`) | `final class` / `enum` / `record` | Kontextzusammenstellung innerhalb des Token-Budgets; aktuelle Szene zuerst, Schätzung `ceil(Zeichen/4)` (`#6041`). |
| `AiUsageLedger` (+ `Budget`, `Usage`) | `final class` / `record` | Monatsbudget je Projekt (Tokens, Mikro-Kosten), Verbrauch je Funktion; ohne Budget keine Cloud-Anfrage (`#6042`). |
| `CloudRequestGuard` (+ `Approval`) | `final class` / `record` | Dekorator für Cloud-Anbieter: Freigabe mit Trainingsnutzung aus, Budgetprüfung, Protokoll je Anfrage (`#6042`, `#6044`). |
| `TransmissionLog` (+ `Entry`, `Outcome`) | `final class` / `record` / `enum` | Übertragungsprotokoll mit Anbieter und Datenumfang, auch für blockierte Anfragen (`#6044`). |
| `AiCreditsSection` | `final class` | Abspann-Zeilen KI-unterstützter Assets aus `.vmeta`-Sidecars eines Projekts (`#6043`). |
| `BtParallelPolicy` | `enum` | `REQUIRE_ONE`, `REQUIRE_ALL` (`#4429`). |
| `BtAbortPolicy` | `enum` | `NONE`, `SELF`, `LOWER_PRIORITY`, `BOTH` (`#4430`). |
| `BtBlackboardCondition` | `record` | Schlüssel + Prädikat des Bedingungs-Dekorators (`#4430`). |
| `BtTracer` | `interface` | Beobachter der Auswertung (`#4431`). |
| `BehaviorDslCompiler` (+ `Source`) | `final class` / `record` | `.vjava`-`behavior`-Blöcke → Bytecode (`#4428`). |
| `BtCompiledTree` (+ `Leaf`) | `record` | Übersetzter Baum mit Blatt-Tabelle (`#4428`). |
| `BtDiagnostic` | `record` | Fehlercode, Datei, Zeile (`#4428`). |
| `BtCompileException` | `final class` | Übersetzungsfehler mit Diagnosen (`#4428`). |
| `BtDebugServer` | `final class` | Engine-Seite des Debuggers: Deltas, Breakpoints (`#4431`). |
| `BtDebugClient` (+ `Event`, `Delta`, `Paused`, `Change`) | `final class` | Studio-Seite des Debuggers (`#4431`). |
| `BtDebugProtocol` | `final class` | Paketintern: Rahmenformat (`#4431`). |
| `UtilityCurve` (+ `Type`) | `record` / `enum` | `LINEAR`, `QUADRATIC`, `LOGISTIC`, `SINE` (`#4432`). |
| `UtilityAction` (+ `Consideration`) | `record` | Kandidat mit Rang, Gewicht, Considerations (`#4432`). |
| `UtilityScorer` | `final class` | Allokationsfreie Auswahl der besten Aktion (`#4432`). |
| `GoapReplanMonitor` (+ `Event`) | `final class` / `enum` | Replanning bei ungültigem oder teurem Plan (`#4433`). |
| `AiLodTier` | `enum` | `FULL` 60 Hz, `REDUCED` 15 Hz, `SPARSE` 2 Hz, `FROZEN` (`#4450`). |
| `AiLodBudgeter` (+ `TickHandler`) | `final class` | LOD nach Distanz, Sichtkegel, Quest; Frame-Budget, nahe Agenten immer (`#4450`). |
| `DialogueLine` | `record` | Textzeile eines `.vjava`-Skripts, ohne `parser`-Abhängigkeit (`#6036`–`#6039`). |
| `DialogDraftAssistant` (+ `Kind`) | `final class` | Umformulierungen/Fortsetzungen über `AiProviderRegistry` (`#6036`). |
| `DialogDraftProposal` | `final class` | Diff; schreibt erst bei `confirm()` (`#6036`). |
| `CharacterVoiceChecker` (+ `Deviation`) | `final class` | Regelbasierte Stilabweichung mit Begründung (`#6037`). |
| `ScriptProofreader` | `final class` | Regelbasiertes Lektorat mit Vorschlägen, ohne Wörterbuch (`#6038`). |
| `ProofreadFinding` (+ `Category`) | `record` | Fund mit Position und Vorschlag (`#6038`). |
| `TranslationGlossary` | `record` | Begriffe und Figurennamen (`#6039`). |
| `TranslationDraftAssistant` | `final class` | Platzhalterschutz für Glossarbegriffe (`#6039`). |
| `TranslationDraft` | `record` | Als `[ENTWURF]` markierter Entwurf (`#6039`). |
| `SightOccluder` | `interface` | Sichtlinien-Okklusion, von der Welt implementiert; `NONE` (`#4438`). |
| `SegmentBox` | `final class` | Paketintern: Segment-gegen-Box-Test nach dem Slab-Verfahren (`#4438`, `#4439`). |
| `AabbOccluder` | `final class` | Achsenparalleler Quader als Sichtokkluder (`#4438`). |
| `PerceptionSightSensor` (+ `Zone`, `Bone`, `Result`) | `final class` / `enum` / `record` | Zweistufiger Sichtcheck: Kegel (foveal/peripher), dann Kopf-, Becken- und Fuß-Raycasts (`#4438`). |
| `SoundClass` | `enum` | `FOOTSTEP`, `GUNSHOT`, `VOICE` mit Quellpegel und Reichweite (`#4439`). |
| `SoundMaterial` | `enum` | Wandmaterial mit Transmissionsverlust je Durchquerung (`#4439`). |
| `SoundOcclusion` | `interface` | Schalldämpfung entlang eines Pfades, von der Welt implementiert; `NONE` (`#4439`). |
| `AabbSoundOcclusion` | `final class` | Wände als Quader mit Material für die Schalldämpfung (`#4439`). |
| `PerceptionState` | `enum` | `UNAWARE`, `SUSPICIOUS`, `ALERT` (`#4439`). |
| `AuditorySensor` (+ `Hearing`) | `final class` / `record` | Schallausbreitung mit Reichweiten-Falloff und Wanddämpfung, Hörschwelle (`#4439`). |
| `EpisodicMemory` (+ `Mode`, `Pursuit`, `Trace`) | `final class` / `enum` / `record` | Abklingende Spuren mit Extrapolation; Umkehr unter Konfidenz 0,15 (`#4440`). |
| `Anchor` | `enum` | Ortsanker `HOME`, `WORK`, `TAVERN` des Tagesplans (`#4441`). |
| `DayPhase` | `enum` | Tag (06:00 bis unter 18:00) oder Nacht (`#4441`). |
| `DailySchedule` (+ `Entry`) | `final class` / `record` | 24-Stunden-Plan ohne Lücken, Anker je Startminute (`#4441`). |
| `DailyScheduler` (+ `Interrupt`, `Npc`) | `final class` / `enum` / `class` | Bewegung zwischen Ankern, Interrupts Alarm vor Sturm, Stillstandszähler (`#4441`). |
| `Disposition` | `enum` | `HOSTILE`, `NEUTRAL`, `ALLY` (`#4442`). |
| `FactionMatrix` | `final class` | Symmetrische und asymmetrische Fraktions-Dispositionen (`#4442`). |
| `SquadAttackCoordinator` (+ `AttackKind`, `Role`) | `final class` / `enum` | Token-Budget für Nah- und Fernkampf, Rollen Angriff, Flanke, Warten (`#4442`). |
| `WallSegment` | `record` | Wandsegment der Ebene für die Steuerung (`#4449`). |
| `SteeringController` | `final class` | Pfadfolge, Ankunftsbremse, RVO2 über `OrcaSimulator`, Wand-Gleitprojektion (`#4449`). |
| `StorySummarizer` (+ `Summary`, `SceneSummary`) | `final class` / `record` | Regelbasierte Kapitel- und Zweigzusammenfassung; Figuren nur bei `define … = Character(…)` und Sprechen oder `show`, Anzeigenamen, Erzähler ausgeschlossen (`#6045`). |
| `PlaceholderKind` | `enum` | `VOICE` (Fehler im Release-Build), `STORYBOARD_IMAGE` (Warnung) (`#6046`, `#6047`). |
| `PlaceholderMedia` | `final class` | Lokale Platzhalter-Sprachausgabe (WAV) und Storyboardbilder (PPM), Marke `ai.placeholder.*` im Sidecar (`#6046`, `#6047`). |
| `PlaceholderAudit` (+ `Finding`, `Severity`) | `final class` / `record` / `enum` | Verbliebene Platzhalter per SHA-256-Vergleich; wird vom `ExportPreFlightChecker` ausgewertet (`#6046`, `#6047`). |

## Öffentliche API-Signaturen

### `BehaviorTreeProgram`
```java
public final class BehaviorTreeProgram
public static final int HEADER, OP_SEQUENCE, OP_SELECTOR, OP_PARALLEL, OP_INVERTER, OP_SUCCEEDER, OP_CONDITION, OP_ACTION
public static Builder builder()
public int[] code()
public int slotCount()
public int nodeCount()
// Builder: sequence(), selector(), reactiveSequence(), reactiveSelector(), parallel(int|BtParallelPolicy),
//          inverter(), succeeder()/forceSuccess(), repeater(int), cooldown(int ms), timeout(int ms),
//          blackboardCondition(BtBlackboardCondition<?>, BtAbortPolicy), condition(int), action(int), end(), build()
```

### `BehaviorTreeRuntime`
```java
public BehaviorTreeRuntime(BehaviorTreeProgram program, int agentCount, BtLeafHandler handler)
public BtStatus tick(int agent); public BtStatus tick(int agent, long nowNanos); void setTime(long nowNanos)
public void bindBlackboards(IntFunction<Blackboard> source); public void setTracer(BtTracer tracer)
public int tickAll()
public void reset(int agent)
public long nodeEvaluations()
public int agentCount()
```

### `BtLeafHandler`
```java
BtStatus execute(int agent, int leafId, boolean action); default void abort(int agent, int leafId)
```

### `BlackboardRegistry`
```java
public <T> BlackboardKey<T> define(String name, Class<T> type, BlackboardScope scope)
public <T> BlackboardKey<T> define(String name, Class<T> type, BlackboardScope scope, T defaultValue)
public BlackboardKey<?> find(String name)
public List<BlackboardKey<?>> keys()
public int size()
```

### `BlackboardKey`
```java
public int id(); public String name(); public Class<T> type(); public BlackboardScope scope()
public T defaultValue(); public long maskBit()
```

### `Blackboard`
```java
public Blackboard(BlackboardRegistry registry, BlackboardScope scope, Blackboard parent)
public BlackboardScope scope()
public <T> T get(BlackboardKey<T> key)
public boolean contains(BlackboardKey<?> key)
public <T> void set(BlackboardKey<T> key, T value)
public void remove(BlackboardKey<?> key)
public void addListener(ChangeListener listener, BlackboardKey<?>... keys)
public boolean consumeChanged(BlackboardKey<?> key)
public long[] dirtyMask()
```

### `GoapState`
```java
public GoapState()
public GoapState set(int bit, boolean value)
public boolean isSet(int bit)
public boolean get(int bit)
public int words()
```

### `GoapPlanner`
```java
public GoapPlanner(List<GoapAction> actions)
public Optional<GoapPlan> plan(GoapState start, GoapState goal, Direction direction)
```

### `GoapAction` / `GoapPlan`
```java
public record GoapAction(String name, int cost, GoapState preconditions, GoapState effects)
public record GoapPlan(List<GoapAction> actions, int cost, int expanded)
```

### `BehaviorDslCompiler` / Debugger / Utility / Replanning
```java
public BehaviorDslCompiler(BlackboardRegistry registry)
public Map<String, BtCompiledTree> compile(List<Source> sources)      // Source(text, sourceFile, line)
public BtDebugServer(int nodeCount, int port); int port(); boolean awaitClient(long millis)
public BtDebugClient(int port); Event poll(long millis); void setBreakpoint(int node); void resume()
public UtilityScorer(List<UtilityAction> actions); int select(double[] inputs); double score(int a, double[] in)
public GoapReplanMonitor(GoapPlanner planner, GoapState goal, int hysteresis, int checkInterval)
public Event tick(GoapState world); Optional<GoapAction> current(); List<GoapAction> remaining()
```

### `AgentKdTree`
```java
public void build(double[] x, double[] y, int count)
public int queryNeighbors(int agent, double rangeSq, int max, int[] outIndex, double[] outDistSq)
```

### `OrcaSimulator`
```java
public OrcaSimulator(double timeStep, double neighborDist, int maxNeighbors, double timeHorizon)
public int addAgent(double px, double py, double r, double vMax)
public void setGoal(int agent, double gx, double gy)
public void setPreferredVelocity(int agent, double pvx, double pvy)
public void step()
public int agentCount()
public double x(int agent); public double y(int agent)
public double velocityX(int agent); public double velocityY(int agent); public double radius(int agent)
```

### `AiProvider` / `AiRequest` / `AiResponse` / `AiCapability`
```java
public interface AiProvider {
    String id(); boolean remote(); Set<AiCapability> capabilities(); default boolean supports(AiCapability c)
    AiResponse generate(AiRequest request) throws IOException
}
public record AiRequest(AiCapability capability, String input, Map<String, String> parameters)
public static AiRequest of(AiCapability capability, String input)
public record AiResponse(String providerId, String model, String modelVersion, AiCapability capability,
                         String contentType, byte[] data)          // text()
```

### `LocalMockAiProvider` / `HttpAiProvider`
```java
public LocalMockAiProvider(String id); LocalMockAiProvider(String id, Set<AiCapability> capabilities)
public long requestCount()                                         // MODEL, MODEL_VERSION
public HttpAiProvider(String id, URI endpoint, String model, Set<AiCapability> capabilities, HttpClient client)
// MODEL_VERSION_HEADER = "X-Model-Version"
```

### `AiProjectPolicy` / `AiProviderRegistry` / `AiAccessDeniedException`
```java
public record AiProjectPolicy(boolean cloudAllowed, Set<String> allowedRemoteProviders)
public static final AiProjectPolicy LOCAL_ONLY; public static AiProjectPolicy allowCloud(String... ids)
public boolean permits(AiProvider provider)
public AiProviderRegistry(AiProjectPolicy policy)
public void register(AiProvider p); void setPolicy(AiProjectPolicy p); AiProjectPolicy policy()
public Set<AiCapability> availableCapabilities(); List<AiProvider> providersFor(AiCapability c)
public AiResponse generate(AiRequest r) throws IOException
public AiResponse generate(String providerId, AiRequest r) throws IOException
public AiAccessDeniedException(String message)
```

### `AiProvenance` / `AiEditKind` / `C2paManifest`
```java
public record AiProvenance(String providerId, String model, String modelVersion, Instant timestamp,
                           AiEditKind editKind)                     // SETTING_PREFIX = "ai.provenance."
public static AiProvenance of(AiResponse response, Instant timestamp, AiEditKind editKind)
public AssetMeta applyTo(AssetMeta meta); static Optional<AiProvenance> from(AssetMeta meta)
public AssetMeta recordFor(Path asset, String importerId) throws IOException
public static AiProvenance writeAsset(Path target, AiResponse response, Instant timestamp, String importerId)
public enum AiEditKind { GENERATED, MODIFIED; String c2paAction(); String digitalSourceType() }
public static String export(byte[] assetBytes, String format, String title, AiProvenance provenance,
                            KeyPair signer, String keyId) throws GeneralSecurityException
public static Verification verify(String manifestJson, byte[] assetBytes, PublicKey trustedKey)
public record Verification(boolean valid, List<String> problems)
```

### `PromptTemplate` / `ContextAssembler` / `AiUsageLedger` / `CloudRequestGuard` / `TransmissionLog` / `AiCreditsSection`
```java
public PromptTemplate(String id, String body, String modelBinding); int revise(String body, String modelBinding)
public Run render(int version, Map<String, String> values); Run renderCurrent(Map<String, String> values)
public Result assemble(List<Item> items, int tokenBudget)  // genau eine CURRENT_SCENE
public void setBudget(String projectId, Budget budget); void requireCapacity(String projectId, YearMonth month, long tokens)
public Usage record(String projectId, YearMonth month, String function, long tokens)
public CloudRequestGuard(AiProvider delegate, Approval approval, String projectId, AiUsageLedger ledger,
                         TransmissionLog log, Supplier<YearMonth> month)
public Entry record(String projectId, String providerId, String capability, String dataScope, Outcome outcome)
public static List<String> lines(Map<String, AssetMeta> assetsByPath); static List<String> scanProject(Path root)
```

## Architektur-Hinweise
- **Allokationsfreiheit**: `BehaviorTreeRuntime.tickAll` und `OrcaSimulator.step` allokieren nach dem Aufbau keine
  Objekte (geprüft per HotSpot-Thread-Allokationszähler). Blatt-Handler müssen das ebenfalls einhalten.
- **Determinismus**: Behavior-Tree und GOAP (Gleichstände über Erzeugungsreihenfolge) sind vollständig deterministisch;
  ORCA nutzt nur `double`-Grundrechenarten und `Math.sqrt` in fester Reihenfolge.
- **Zeitkriterien**: Tests messen den besten Durchlauf nach Warmup (BT, GOAP) bzw. den Mittelwert eines zweiten Laufs
  (ORCA).

## Architekturentscheidungen (ADR)

- Paketgrenzen und Dokumentationspflicht: [ADR-0005](../../../../../../docs/adr/0005-paketgrenzen-kernpakete-v2-v3.md)
