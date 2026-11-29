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

Nicht thread-sicher (Ausnahme: `BlackboardRegistry`). Noch keine Anbindung an ECS, `JobSystem`, Skriptbefehle oder
das NavMesh (ORCA kennt keine statischen Hindernisse).

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- Keine internen Paketabhängigkeiten (nur `java.base`).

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
| `GoapPlanner` | `final class` | A*-Planer vorwärts/rückwärts. |
| `GoapPlanner.Direction` | `enum` | `FORWARD`, `BACKWARD`. |
| `AgentKdTree` | `final class` | 2D-KD-Baum für k-nächste Nachbarn im Radius. |
| `OrcaSimulator` | `final class` | ORCA-Crowd-Solver (`addAgent`, `setGoal`, `setPreferredVelocity`, `step`). |

## Öffentliche API-Signaturen

### `BehaviorTreeProgram`
```java
public final class BehaviorTreeProgram
public static final int HEADER, OP_SEQUENCE, OP_SELECTOR, OP_PARALLEL, OP_INVERTER, OP_SUCCEEDER, OP_CONDITION, OP_ACTION
public static Builder builder()
public int[] code()
public int slotCount()
public int nodeCount()
// Builder: sequence(), selector(), parallel(int successThreshold), inverter(), succeeder(),
//          condition(int leafId), action(int leafId), end(), build()
```

### `BehaviorTreeRuntime`
```java
public BehaviorTreeRuntime(BehaviorTreeProgram program, int agentCount, BtLeafHandler handler)
public BtStatus tick(int agent)
public int tickAll()
public void reset(int agent)
public long nodeEvaluations()
public int agentCount()
```

### `BtLeafHandler`
```java
BtStatus execute(int agent, int leafId, boolean action)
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

## Architektur-Hinweise
- **Allokationsfreiheit**: `BehaviorTreeRuntime.tickAll` und `OrcaSimulator.step` allokieren nach dem Aufbau keine
  Objekte (geprüft per HotSpot-Thread-Allokationszähler). Blatt-Handler müssen das ebenfalls einhalten.
- **Determinismus**: Behavior-Tree und GOAP (Gleichstände über Erzeugungsreihenfolge) sind vollständig deterministisch;
  ORCA nutzt nur `double`-Grundrechenarten und `Math.sqrt` in fester Reihenfolge.
- **Zeitkriterien**: Tests messen den besten Durchlauf nach Warmup (BT, GOAP) bzw. den Mittelwert eines zweiten Laufs
  (ORCA).
