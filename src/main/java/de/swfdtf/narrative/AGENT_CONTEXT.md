# Package `de.swfdtf.narrative` — AGENT_CONTEXT

## Zweck des Pakets
Narrative Laufzeit- und Analyse-Bausteine (P0-Welle 12, `#4222`–`#4226`):

- **Story-Flowchart-IR (`#4222`)**: kanonischer, gerichteter Graph aus `SceneNode`, `MergeJoinNode` und `ChoiceEdge`
  mit `ConditionGuard` (Bedingungstext + `GuardExpr`-Baum). `StoryGraph.Builder` vergibt deterministische
  Topologie-IDs (Breitensuche ab sortierten Wurzeln, feste Kantenordnung) unabhängig von der Einfügereihenfolge;
  `StoryGraphCodec` serialisiert bitgenau. `StoryFlowchartExtractor` leitet den Graphen aus echten `.vjava`-Skripten
  ab (Labels, `jump`/`call`, Menüs inkl. Bedingungen und `timeout`, `if`/`match`, Ereignis-Auslöser, Fallthrough).
- **Beziehungs- & Vertrauensgraph (`#4223`)**: `RelationshipGraph` über `CharacterId`-Paare mit den Achsen
  `RelationAxis` (`AFFECTION`, `TRUST`, `RIVALRY`, `FEAR`), Festkomma-`long`-Werten und atomarem Delta-Log
  (`RelationDelta`, `Batch`), Save-Ticks und exaktem Rollback.
- **Bark-Query-Engine (`#4224`)**: `BarkQueryEngine` mit `BarkRule`/`BarkContext`; Best-Match über Ort, Wetter,
  Tageszeit, Gruppe und Flags; je Ort nach statischem Score vorsortierte Buckets und Bitmasken.
- **Stage-Director (`#4225`)**: `StageScriptParser` kompiliert `@stage name { cam …; pose …; light …; wait … }` in eine
  frame-diskrete `StageTimeline`; `StageDirector` spielt sie mit Festkomma-Zeit (Nanosekunden) deterministisch ab
  und liefert JOML-Kamera-/Posenmatrizen.
- **Timed Choices & Interrupts (`#4226`)**: `TimedChoiceScheduler` mit Tick-basierter Ganzzahl-Uhr, Zeitfaktor in
  Promille (Pause/Slow-Mo), vorplanbaren Ereignissen und `@onInterrupt`-Hooks; `TimedChoice` aus einer
  `ChoiceEdge.Kind.TIMEOUT`-Kante (`timeout(ms)`).

Der `@stage`-Block wird von `StageScriptParser` aus Quelltext geparst; `VJavaParser`/`ScriptRuntime` kennen ihn noch
nicht (keine Syntaxänderung an bestehenden Skripten). `TimedChoiceScheduler` ist noch nicht an
`ScriptRuntime`-Menüs gekoppelt.

P1-Welle 38 ergänzt: Codex-Unlock-Stufen je Save-Slot (`#4233`), Kamera-Rig (`#4238`), Blocking-Solver (`#4239`) und
Bark-Cooldown-LRU (`#4240`). Keine dieser Klassen ist bisher an `ScriptRuntime`, Renderer oder Studio angebunden.

P1-Welle 39 ergänzt: Schwellenwert-Trigger (`#4241`), Countdown-Protokoll (`#4242`), Interrupt-Arbiter (`#4243`),
Kreuzverhör (`#4245`), Hot-Reload-Reconciler (`#4246`) und Fraktions-Reputation (`#4248`). `RelationshipGraph` meldet
dafür Transaktionen und Rollbacks an `ChangeListener`. Noch nicht an Studio, `ChoiceMenuScreen` oder Audio angebunden.

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.parser` (`VJavaAst`, `VJavaParser`, `ProjectScanner` in `StoryFlowchartExtractor`; `ScriptSession`,
  `ScriptRuntime` in `NarrativeHotReloadReconciler`)
- `de.swfdtf.math` (`Easing` in `StageTimeline`, `StageScriptParser`)
- Externe Bibliotheken: JOML (`Matrix4f`, `Vector3f`) in `StageDirector`.

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `StoryNode` | `sealed interface` | Knoten des Story-Flowchart-IR (`id`, `key`). |
| `SceneNode` | `record` | Szenenknoten: Label oder Unter-Szene (Options-/Zweigrumpf) mit Quelldatei/Zeile (`null`/0 für nicht definierte Ziele). |
| `MergeJoinNode` | `record` | Zusammenführung hinter `menu`/`if`/`match`. |
| `ChoiceEdge` | `record` | Gerichtete Kante (`from`, `to`, `kind`, `text`, `guard`, `lineNumber`); `timeoutMillis()` für `timeout(ms)`-Kanten. |
| `ChoiceEdge.Kind` | `enum` | `JUMP`, `CALL`, `CHOICE`, `BRANCH`, `TIMEOUT`, `EVENT`, `MERGE`, `FALLTHROUGH`. |
| `ConditionGuard` | `record` | Bedingung: Quelltext + `GuardExpr`; `parse(String)` (rekursiv-absteigend, Fallback `Raw`). |
| `GuardExpr` | `sealed interface` | Ausdrucksbaum: `Literal` (`LiteralKind`), `Ref`, `Unary`, `Binary`, `Call`, `Member`, `Index`, `Raw`; `print`. |
| `StoryGraph` | `final class` | Unveränderlicher Graph mit `nodes`, `edges`, `nodeByKey`, `outgoing`, `incoming`, `toBytes`. |
| `StoryGraph.Builder` | `final class` | `scene`, `merge`, `edge`, `hasNode`, `build` (deterministische Topologie-IDs). |
| `StoryGraphCodec` | `final class` | Kanonisches Binärformat `KSTG` v1 (`encode`, `decode`). |
| `ClueType` / `ClueNode` / `AlibiTag` / `ContradictionEdge` | `enum` / `record` | Ermittlungsbrett (`#4230`): Hinweisart, Knoten, Alibi-Zeitfenster (`conflictsWith`), ungerichteter Widerspruch. |
| `DeductionRule` | `record` | N-zu-1-Schlussregel mit Story-Flag (`#4230`, `#4231`). |
| `EvidenceBoard` | `final class` | `addClue`, `addContradiction`, `addRule` (weist Zyklen ab), `deductionOrder`, `contradicts` (`#4230`). |
| `DeductionSynthesizer` / `HintCode` | `final class` / `enum` | `discover`, `combine` (nur Erfolg setzt Flag per Callback), `failedAttempts` (`#4231`). |
| `StoryFlowchartExtractor` | `final class` | Ableitung aus `.vjava`: `fromDirectory`, `fromScripts`, `labelKey`. |
| `CharacterId` | `record` | Typsichere Charakterkennung. |
| `RelationAxis` | `enum` | `AFFECTION`, `TRUST`, `RIVALRY`, `FEAR`. |
| `RelationDelta` | `record` | Achsenänderung in Festkomma-Einheiten; `ofPoints`. |
| `RelationshipGraph` | `final class` | Property-Graph mit atomarem Delta-Log, Begrenzung, `markSaveTick`, `rollbackTo`, `rollbackToSave`, `snapshot`. |
| `RelationshipGraph.Edge` | `record` | Gerichtetes Charakterpaar. |
| `RelationshipGraph.Weights` | `record` | Achsenwerte einer Kante. |
| `RelationshipGraph.Batch` | `record` | Protokollierte Transaktion (tatsächlich angewandte Deltas). |
| `RelationshipGraph.Snapshot` | `record` | Unveränderlicher Zustand (Tick + sortierte Gewichte). |
| `BarkRule` | `record` | Bark-Regel (Priorität, Ort, Wetter, Zeitfenster, Gruppe, Flags); `specificity`, `score`, `timeMatches`, `any`. |
| `BarkContext` | `record` | Abfragekontext (Ort, Wetter, Minute, Gruppe, Flags). |
| `BarkQueryEngine` | `final class` | `register`, `query` (Best-Match), `queryLinear` (Referenz), `size`. |
| `BarkQueryEngine.BarkMatch` | `record` | Treffer (`rule`, `score`). |
| `StageScriptParser` | `final class` | Parser/Compiler für `@stage`-Regieblöcke (`parse(source, fps)`). |
| `StageTimeline` | `final class` | Frame-diskrete Spuren `cam`, `pose:<akteur>`, `light:<name>`; `sample`, `channels`, `defaultValues`. |
| `StageTimeline.Segment` | `record` | Interpolationssegment (Start-/End-Frame, Von/Nach, Easing). |
| `StageDirector` | `final class` | Deterministische Wiedergabe: `advance`, `seek`, `frame`, `finished`, `cameraView`, `cameraProjection`, `poseMatrix`, `light`, `actors`. |
| `TimedChoice` | `record` | Zeitbegrenzte Auswahl (`choiceId`, `timeoutMillis`, Fallback-Kante); `fromTimeoutEdge`. |
| `TimedChoiceScheduler` | `final class` | Tick-Scheduler: `open`, `select`, `tick`, `pause`/`resume`, `setTimeScalePermille`, `schedule*`, `onInterrupt`, `predictTimeoutTick`. |
| `TimedChoiceScheduler.Interjection` | `record` | Einfallende NPC-Replik (`speaker`, `line`, `durationTicks`). |
| `TimedChoiceScheduler.InterruptDecision` | `enum` | `IGNORE`, `SUSPEND_TIMER`, `CANCEL_CHOICE`. |
| `TimedChoiceScheduler.InterruptHook` | `interface` | `@onInterrupt`-Rückruf. |
| `TimedChoiceScheduler.Cause` | `enum` | `PLAYER`, `TIMEOUT`, `INTERRUPTED`. |
| `TimedChoiceScheduler.Resolution` | `record` | Auflösung (`choiceId`, `cause`, `edge`, `tick`). |
| `CodexUnlockStateMachine` | `final class` | Stufen `LOCKED`–`TWIST_REVEALED` je Save-Slot, monoton: `unlock`, `stage`, `snapshot`, `restore`. |
| `CodexUnlockStateMachine.Stage` | `enum` | `LOCKED`, `STUB`, `FULL`, `TWIST_REVEALED`. |
| `CameraRigController` | `final class` | `dolly`, `pan`, `zoom`, `shake`, `focusTarget`, `letterbox`, `advance`, `viewMatrix`, `projectionMatrix`. |
| `BlockingSolver` | `final class` | Bis zu 6 Figuren: `place`, `move` (Tausch bei Belegung), `remove`, `solve`. |
| `BlockingSolver.Slot` | `enum` | `LEFT_FAR` … `CENTER` … `RIGHT_FAR` (`scriptName`, `of`). |
| `BlockingSolver.Facing` | `enum` | `LEFT`, `RIGHT`. |
| `BlockingSolver.Placement` | `record` | Position, Breite, Skalierung, Z-Order, Spiegelung. |
| `BarkCooldownFilter` | `final class` | LRU-Sperre je Sprecher/Kategorie: `select`, `isLocked`, `advanceScene`. |
| `RelationshipGraph.ChangeListener` | `interface` | `onApplied(Batch)`, `onRolledBack(tick)`; `addChangeListener`. |
| `RelationshipThresholdBus` | `final class` | `onThresholdCrossed(charA, charB, axis, op, value, hysteresis, action)` (`#4241`). |
| `RelationshipThresholdBus.Op` / `Crossing` | `enum` / `record` | Vergleichsoperator und Ereignis. |
| `CountdownBinding` / `CountdownBinding.Renderer` | `final class` / `interface` | `bind`, `open`, `publish` (`#4242`). |
| `CountdownState` / `CountdownState.UrgencyPhase` | `record` / `enum` | `remainingRatio`, `urgencyPhase`, `defaultChoiceId`. |
| `InterruptPriorityArbiter` | `final class` | `request`, `finish`, `setStrategy`, `active`, `state` (`#4243`). |
| `InterruptPriorityArbiter.Priority` / `Strategy` / `State` / `Transition` | `enum` / `record` | Priorität, Abort/Pause/Duck, Zustandswechsel. |
| `CrossExaminationController` | `final class` | `next`, `press`, `present`, `apply` (`#4245`). |
| `CrossExaminationController.Action` / `State` / `Statement` | `enum` / `record` | Aktionen, Zustände, Aussage. |
| `NarrativeHotReloadReconciler` / `Result` | `final class` / `record` | `reconcile(session, updated)` erhält die Position (`#4246`). |
| `FactionReputationGraph` | `final class` | `addMember`, `link`, `value`; Propagation mit Dämpfung (`#4248`). |

## Öffentliche API-Signaturen

### `StoryGraph`, `StoryGraphCodec`, `StoryFlowchartExtractor` (#4222)
```java
public sealed interface StoryNode permits SceneNode, MergeJoinNode { int id(); String key(); }
public record SceneNode(int id, String key, String label, String sourceFile, int lineNumber) implements StoryNode
public record MergeJoinNode(int id, String key, String ownerLabel) implements StoryNode
public record ChoiceEdge(int id, int from, int to, Kind kind, String text, ConditionGuard guard, int lineNumber) {
    public enum Kind { JUMP, CALL, CHOICE, BRANCH, TIMEOUT, EVENT, MERGE, FALLTHROUGH }
    public long timeoutMillis()
}
public record ConditionGuard(String source, GuardExpr ast) { public static ConditionGuard parse(String source) }
public sealed interface GuardExpr {
    enum LiteralKind { NUMBER, STRING, BOOLEAN, NULL }
    record Literal(LiteralKind kind, String text); record Ref(String name); record Unary(String op, GuardExpr operand)
    record Binary(String op, GuardExpr left, GuardExpr right); record Call(GuardExpr callee, List<GuardExpr> args)
    record Member(GuardExpr target, String name); record Index(GuardExpr target, GuardExpr index); record Raw(String source)
    static String print(GuardExpr expr)
}
public final class StoryGraph {
    public static Builder builder()
    public List<StoryNode> nodes(); public List<ChoiceEdge> edges(); public StoryNode node(int id)
    public Optional<StoryNode> nodeByKey(String key)
    public List<ChoiceEdge> outgoing(int nodeId); public List<ChoiceEdge> incoming(int nodeId)
    public byte[] toBytes()
    public static final class Builder {
        public Builder scene(String key, String label, String sourceFile, int lineNumber)
        public Builder merge(String key, String ownerLabel)
        public Builder edge(String fromKey, String toKey, ChoiceEdge.Kind kind, String text, ConditionGuard guard, int lineNumber)
        public boolean hasNode(String key)
        public StoryGraph build()
    }
}
public final class StoryGraphCodec {
    public static final int MAGIC; public static final int VERSION;
    public static byte[] encode(StoryGraph graph)
    public static StoryGraph decode(byte[] data)
}
public final class StoryFlowchartExtractor {
    public static StoryGraph fromDirectory(Path projectRoot)
    public static StoryGraph fromScripts(List<VJavaAst.ScriptFileAst> scripts)
    public static String labelKey(String label)
}
```

### `RelationshipGraph` (#4223)
```java
public record CharacterId(String value) implements Comparable<CharacterId> { public static CharacterId of(String value) }
public enum RelationAxis { AFFECTION, TRUST, RIVALRY, FEAR }
public record RelationDelta(CharacterId from, CharacterId to, RelationAxis axis, long amount) {
    public static RelationDelta ofPoints(CharacterId from, CharacterId to, RelationAxis axis, double points)
}
public final class RelationshipGraph {
    public static final long UNITS_PER_POINT, DEFAULT_MIN_UNITS, DEFAULT_MAX_UNITS;
    public record Edge(CharacterId from, CharacterId to) implements Comparable<Edge>
    public record Weights(long affection, long trust, long rivalry, long fear) { public long get(RelationAxis axis) }
    public record Batch(long tick, List<RelationDelta> applied)
    public record Snapshot(long tick, Map<Edge, Weights> weights)
    public RelationshipGraph()
    public RelationshipGraph(long minUnits, long maxUnits)
    public Batch apply(long tick, List<RelationDelta> deltas)
    public void markSaveTick(long tick)
    public int rollbackTo(long tick)
    public int rollbackToSave(long saveTick)
    public long value(CharacterId from, CharacterId to, RelationAxis axis)
    public double points(CharacterId from, CharacterId to, RelationAxis axis)
    public Map<CharacterId, Weights> outgoing(CharacterId from)
    public Snapshot snapshot(); public List<Batch> log(); public List<Long> saveTicks(); public long currentTick()
}
```

### `BarkQueryEngine` (#4224)
```java
public record BarkRule(String id, String line, int priority, String location, String weather, int fromMinute,
                       int toMinute, Set<String> requiredParty, Set<String> requiredFlags, Set<String> forbiddenFlags) {
    public static final int MINUTES_PER_DAY;
    public static BarkRule any(String id, String line, int priority)
    public boolean hasTimeWindow(); public boolean timeMatches(int minute); public int specificity(); public long score()
}
public record BarkContext(String location, String weather, int minuteOfDay, Set<String> party, Set<String> flags)
public final class BarkQueryEngine {
    public record BarkMatch(BarkRule rule, long score)
    public BarkQueryEngine()
    public void register(BarkRule rule)
    public int size()
    public Optional<BarkMatch> query(BarkContext ctx)
    public Optional<BarkMatch> query(BarkContext ctx, Predicate<BarkRule> accept)
    public Optional<BarkMatch> queryLinear(BarkContext ctx)
}
```

### `StageScriptParser`, `StageTimeline`, `StageDirector` (#4225)
```java
public final class StageScriptParser { public static StageTimeline parse(String source, int fps) }
public final class StageTimeline {
    public static final String CAMERA, POSE_PREFIX, LIGHT_PREFIX;
    public record Segment(int startFrame, int endFrame, float[] from, float[] to, Easing.EaseType ease)
    public String name(); public int fps(); public int totalFrames(); public Map<String, List<Segment>> tracks()
    public static int channels(String track); public static float[] defaultValues(String track)
    public float[] sample(String track, int frame, float[] out)
}
public final class StageDirector {
    public StageDirector(StageTimeline timeline)
    public int advance(double dtSeconds); public void seek(int target); public int frame(); public boolean finished()
    public StageTimeline timeline()
    public Matrix4f cameraView(Matrix4f dest); public Matrix4f cameraProjection(float aspect, Matrix4f dest)
    public Matrix4f poseMatrix(String actor, Matrix4f dest); public float[] light(String light)
    public List<String> actors()
}
```

### `TimedChoiceScheduler` (#4226)
```java
public record TimedChoice(String choiceId, long timeoutMillis, ChoiceEdge fallback) {
    public static TimedChoice fromTimeoutEdge(String choiceId, ChoiceEdge timeoutEdge)
}
public final class TimedChoiceScheduler {
    public static final int REAL_TIME_PERMILLE;
    public record Interjection(String speaker, String line, int durationTicks)
    public enum InterruptDecision { IGNORE, SUSPEND_TIMER, CANCEL_CHOICE }
    public interface InterruptHook { InterruptDecision onInterrupt(long tick, Interjection interjection, TimedChoice active); }
    public enum Cause { PLAYER, TIMEOUT, INTERRUPTED }
    public record Resolution(String choiceId, Cause cause, ChoiceEdge edge, long tick)
    public TimedChoiceScheduler(int ticksPerSecond)
    public void onInterrupt(InterruptHook hook)
    public void open(TimedChoice choice); public Resolution select(ChoiceEdge edge)
    public void pause(); public void resume(); public void setTimeScalePermille(int newPermille)
    public void scheduleTimeScale(long atTick, int newPermille); public void schedulePause(long atTick, boolean pauseFlag)
    public void scheduleInterrupt(long atTick, Interjection interjection)
    public Optional<Resolution> tick()
    public long predictTimeoutTick(); public long remainingMillis(); public long currentTick()
    public Optional<TimedChoice> active(); public List<Resolution> resolutions(); public int pendingEvents()
}
```

## Architekturentscheidungen (ADR)

- Paketgrenzen und Dokumentationspflicht: [ADR-0005](../../../../../../docs/adr/0005-paketgrenzen-kernpakete-v2-v3.md)
