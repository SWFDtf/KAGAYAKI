# Package `de.swfdtf.gameplay` — AGENT_CONTEXT

## Zweck des Pakets
Gameplay-Kernsysteme (P0-Welle 13, `#4022`–`#4025`, `#4027`); `#4026` (Quest-DAG) liegt in `de.swfdtf.state`.

- **Stat-Pipeline (`#4022`)**: `StatContainer` mit Basiswerten (konstant oder über `DerivedFormula` aus anderen Stats
  abgeleitet), vier `ModifierLayer`n (`FLAT`, `ADDITIVE_PERCENT`, `MULTIPLICATIVE_PERCENT`, `OVERRIDE`) in fester
  Reihenfolge, Dirty-Flag-Caching mit transitiver Invalidierung und Zyklenerkennung (`IllegalStateException`).
- **Items (`#4023`)**: statische `ItemDefinition` (ID, `ItemCategory`, MaxStack, Basisgewicht, Tags) strikt getrennt
  von der unveränderlichen `ItemInstance` (UUID, Anzahl, Haltbarkeit, NBT-artige `TagValue`-Daten); zentrale
  `ItemRegistry`; `ItemInstanceCodec` für JSON (Gson) und Binär (`KITM` v1), bitgenau, Definition per Registry.
- **Inventar (`#4024`)**: `InventoryContainer` mit `tryInsert`, `tryExtract`, `transferTo`, `splitStack` über
  `InventoryTransaction` (Arbeitskopie, `prepare`/`commit`/`rollback`, Zwei-Phasen-Commit über zwei Container);
  Referenz `SlotInventory` (Slots, Stapelgrenzen, Gewichtsgrenze, optimistische Versionsprüfung).
- **Combat (`#4025`)**: `CombatEngine`-State-Machine (`CombatPhase`) für `CombatMode.TURN_BASED`
  (Initiative-Queue) und `CombatMode.ATB` (Ganzzahl-Ticks, Leisten bis `ATB_THRESHOLD`) über denselben
  `ActionDispatcher`/`SkillAction`/`CombatContext`; Zufall je Aktion aus Seed + Akteur + Aktionsindex.
- **Ökonomie & RNG (`#4027`)**: `SeededRandom` (SplitMix64, benannte Teilströme), `TransactionLedger` für
  Händlerkäufe (`MerchantOffer`), Loot (`LootTable`) und Crafting (`Recipe`) mit `Wallet`, atomaren
  Inventar-Transaktionen, verkettetem `LedgerEntry`-Hash, `verify()` gegen Manipulation und kanonischem
  `snapshotBytes()` (`KST2`).
- **Genre-Kernel (`#3024`)**: `GenreSubsystem`-Vertrag mit Lebenszyklus (`GenreLifecycle`: `CREATED` → `RUNNING` →
  `DISPOSED`), Basisklasse `AbstractGenreSubsystem` und `GenreSubsystemRegistry` (Fabriken, Aktivierung, Skript-
  Einstieg `execute(id, befehl, args…)` für `@->{ ... }<<`-Blöcke, `tickAll`, kanonischer `snapshot`/`checksum`).
  Sieben Module: `GridTacticsSubsystem` (`grid`), `DeckbuildingSubsystem` (`cards`), `FarmingTickSubsystem`
  (`farming`), `EvidenceGraphSubsystem` (`evidence`), `CoopLobbySubsystem` (`netcode`), `PlatformerSubsystem`
  (`physics`), `RpgPartySubsystem` (`party`) – ohne Core-/Grafik-/LWJGL-Kopplung, rein deterministisch über
  `SeededRandom`. Die DSL-Modulnamen sind die Modulkennungen in `template.vjava.json` (`de.swfdtf.tools`).

- **Genre-Laufzeitsysteme (P1-Welle 39)**: `RpgQuestTracker` (`#3029`, Zustand unter `rpgquest.*` im `StateStore`,
  Label-Hooks als `Consumer<String>`), `TacticalGridSolver` (`#3031`), `EvidenceBoardGraph` (`#3033`, Zustand unter
  `evidence.*`; unabhängig von `narrative.EvidenceBoard`), `PlatformerBody2D` (`#3035`),
  `CoopSplitScreenDirector` mit `Camera2D` (`#3037`, noch nicht an Renderer/Studio angebunden), `CardCombatEngine`
  (`#3039`).

Nicht thread-sicher (Ausnahme: `ItemRegistry`). Noch keine Anbindung an vJava-Skriptbefehle, ECS-Komponenten oder UI
(Genre-Module werden aus `@->{ }<<`-Blöcken über eine im State abgelegte `GenreSubsystemRegistry` angesprochen; ein
eigener DSL-Befehl existiert noch nicht).

## Abhängigkeiten zu anderen `de.swfdtf.*`-Paketen
- `de.swfdtf.state` (`KStateV2Codec` in `TransactionLedger`)
- `de.swfdtf.math` (`SplitMix64.mix64` als Finalisierer in `SeededRandom`)
- Externe Bibliotheken: Gson (`JsonObject`, `JsonParser`) in `ItemInstanceCodec`.

## Enthaltene Typen

| Typ | Art | Beschreibung |
| :--- | :--- | :--- |
| `ModifierLayer` | `enum` | `FLAT`, `ADDITIVE_PERCENT`, `MULTIPLICATIVE_PERCENT`, `OVERRIDE`. |
| `StatModifier` | `record` | Modifier (`source`, `layer`, `value`). |
| `StatContainer` | `final class` | Stat-Pipeline: `defineBase`, `defineDerived`, `setBase`, `addModifier`, `removeModifier`, `removeModifiersFrom`, `get`, `isDirty`, `evaluationCount`, `applyLayers`. |
| `StatContainer.DerivedFormula` | `interface` | Formel abgeleiteter Basiswerte. |
| `ItemCategory` | `enum` | `WEAPON`, `ARMOR`, `CONSUMABLE`, `MATERIAL`, `QUEST`, `MISC`. |
| `ItemDefinition` | `record` | Statische Definition (ID, Typ, MaxStack, Basisgewicht, sortierte Tags). |
| `ItemInstance` | `final class` | Unveränderliche Instanz (UUID, Anzahl, Haltbarkeit, Daten); `withCount`, `withData`, `copyAs`, `stacksWith`. |
| `TagValue` | `sealed interface` | NBT-artige Werte: `BoolTag`, `IntTag`, `LongTag`, `DoubleTag`, `StringTag`, `ListTag`, `CompoundTag`. |
| `ItemRegistry` | `final class` | Zentrale Definitions-Registry (`register`, `get`, `contains`, `definitions`). |
| `ItemInstanceCodec` | `final class` | JSON- und Binär-Round-Trip (`toJson`/`fromJson`, `toBinary`/`fromBinary`). |
| `InventoryContainer` | `interface` | Inventar-Vertrag mit atomaren Komfortmethoden. |
| `InventoryTransaction` | `interface` | `insert`, `extract`, `split`, `prepare`, `commit`, `rollback`. |
| `SlotInventory` | `final class` | Slot-basiertes Referenzinventar mit Gewichtsgrenze. |
| `CombatPhase` | `enum` | `SETUP`, `TURN_OR_TICK`, `ACTION_RESOLVE`, `CHECK_VICTORY`, `CLEANUP`, `FINISHED`. |
| `CombatMode` | `enum` | `TURN_BASED`, `ATB`. |
| `Combatant` | `final class` | Teilnehmer mit `StatContainer`, Lebenspunkten, Statuseffekten. |
| `CombatAction` | `record` | Aktion (`actorId`, `skillId`, `targetId`, `actorActionIndex`). |
| `CombatEvent` | `record` | Protokolleintrag (Zeit, Schaden, Krit, Ziel-HP, Status); `withoutTime`. |
| `CombatContext` | `interface` | Sicht der Skill-Handler (`combatant`, `random`, `dealDamage`, `applyStatus`). |
| `SkillAction` | `interface` | Skill-Handler. |
| `ActionDispatcher` | `final class` | Skill-ID → Handler. |
| `CombatEngine` | `final class` | State-Machine (`step`, `run`); `Intent`, `ActionSelector`, `CombatResult`. |
| `SeededRandom` | `final class` | SplitMix64 (`nextLong`, `nextInt`, `nextIntInclusive`, `nextUuid`, `derive`, `mix64`, `state`). |
| `Wallet` | `final class` | Ganzzahlige Kontostände je Währung. |
| `LootTable` | `record` | Gewichtete Loot-Tabelle mit Münzanteil; `LootTable.Entry`. |
| `Recipe` | `record` | Crafting-Rezept mit Erfolgschance in Promille. |
| `MerchantOffer` | `record` | Händlerangebot. |
| `LedgerEntry` | `record` | Ledger-Eintrag mit Deltas und Kettenhash; `LedgerEntry.Kind`. |
| `TransactionLedger` | `final class` | Ökonomie-Bus: `grant`, `purchase`, `rollLoot`, `craft`, `verify`, `snapshotBytes`. |
| `GenreSubsystem` | `interface` | Genre-Zustandsmaschine (`id`, `dslModule`, `lifecycle`, `initialize`, `tick`, `execute`, `suggestedCommands`, `snapshot`, `dispose`). |
| `GenreLifecycle` | `enum` | `CREATED`, `RUNNING`, `DISPOSED`. |
| `AbstractGenreSubsystem` | `abstract class` | Lebenszyklus-Erzwingung, Tick-Zähler, modul-eigener `SeededRandom`-Teilstrom. |
| `GenreSubsystemRegistry` | `final class` | Registry der Genre-Module (`withDefaults`, `register`, `create`, `activate`, `execute`, `tickAll`, `snapshot`, `checksum`, `disposeAll`). |
| `GridTacticsSubsystem` | `final class` | 8×8-Grid-Taktik mit Spieler-/Gegnerzug (`move`, `attack`, `end_turn`, `reset`); `Phase`. |
| `DeckbuildingSubsystem` | `final class` | Nachziehstapel/Hand/Ablage, Energie, Fisher-Yates-Mischen (`play`, `end_turn`, `add`). |
| `FarmingTickSubsystem` | `final class` | Beete, Wachstum, Bewässerung, Tageswechsel alle 60 Ticks (`plant`, `water`, `harvest`). |
| `EvidenceGraphSubsystem` | `final class` | Hinweis-Graph mit erlaubten Kanten und BFS-Anklageprüfung (`collect`, `link`, `accuse`, `reset`); `Verdict`. |
| `CoopLobbySubsystem` | `final class` | Lobby `OPEN → COUNTDOWN → IN_GAME` (`join`, `leave`, `ready`, `finish`); `State`. |
| `PlatformerSubsystem` | `final class` | Festkomma-Platformer-Bewegung mit Schwerkraft, Sprung, Münzen (`move`, `jump`). |
| `RpgPartySubsystem` | `final class` | Gruppe mit XP/Stufen und tickweise ausgewürfelten Begegnungen (`encounter`, `rest`, `flee`). |
| `RpgQuestTracker` | `final class` | Quests mit Stufen, Zählzielen, Einmal-Belohnung (`register`, `accept`, `progress`, `fail`, `status`, `balance`); `Status`, `Quest`, `Stage`, `Objective`. |
| `TacticalGridSolver` | `final class` | A* (Oktil-Heuristik), Gelände, Hindernisse, Kontrollzonen (`findPath`, `movementRange`, `attackRange`, `stepCost`); `Cell`, `Path`. |
| `EvidenceBoardGraph` | `final class` | Gerichteter Indizien-Graph mit zeitgestempelten Behauptungen (`presentEvidence`, `contradicts`, `credibility`); `Claim`, `Verdict`, `Kind`, `Relation`. |
| `PlatformerBody2D` | `final class` | 60-Hz-Körper mit Coyote-Time, Jump-Buffer, variabler Sprunghöhe (`step`). |
| `Camera2D` | `final class` | Mittelpunkt und Zoom (`lookAt`, `setZoom`). |
| `CoopSplitScreenDirector` | `final class` | Zwei Viewports/Kameras und strikter Input-Router (`follow`, `viewport`, `assign`, `dispatch`, `actions`); `Player`, `Split`, `Profile`, `Viewport`, `Action`, `DeviceKind`. |
| `CardCombatEngine` | `final class` | Deckbuilder-Kampf mit vier Zonen und Status-Pipeline (`play`, `endTurn`); `Card`, `Effect` (`Damage`, `Apply`, `Draw`, `Discard`, `Exhaust`, `Create`), `Pile`, `Status`, `Side`, `Outcome`. |

## Öffentliche API-Signaturen

### `StatContainer` (#4022)
```java
public enum ModifierLayer { FLAT, ADDITIVE_PERCENT, MULTIPLICATIVE_PERCENT, OVERRIDE }
public record StatModifier(String source, ModifierLayer layer, double value)
public final class StatContainer {
    public interface DerivedFormula { double compute(double[] inputs); }
    public void defineBase(String name, double base)
    public void setBase(String name, double base)
    public void defineDerived(String name, List<String> dependencies, DerivedFormula formula) // IllegalStateException bei Zyklus
    public void addModifier(String name, StatModifier modifier)
    public boolean removeModifier(String name, StatModifier modifier)
    public int removeModifiersFrom(String source)
    public double get(String name)
    public boolean has(String name) / boolean isDirty(String name) / long evaluationCount()
    public List<StatModifier> modifiers(String name)
    public static double applyLayers(double base, List<StatModifier> modifiers)
}
```

### `ItemDefinition`, `ItemInstance`, `ItemRegistry`, `ItemInstanceCodec` (#4023)
```java
public record ItemDefinition(String id, ItemCategory category, int maxStack, double baseWeight, Set<String> tags)
public final class ItemInstance {
    public ItemInstance(UUID uuid, ItemDefinition definition, int count, int durability, TagValue.CompoundTag data)
    public static ItemInstance of(UUID uuid, ItemDefinition definition, int count)
    public UUID uuid() / ItemDefinition definition() / int count() / int durability() / TagValue.CompoundTag data()
    public ItemInstance withCount(int n) / withDurability(int d) / withData(String key, TagValue v)
    public ItemInstance copyAs(UUID newUuid, int newCount)
    public boolean stacksWith(ItemInstance other)
}
public sealed interface TagValue { BoolTag, IntTag, LongTag, DoubleTag, StringTag, ListTag, CompoundTag; static of(...) }
public final class ItemRegistry {
    public ItemDefinition register(ItemDefinition d) / ItemDefinition get(String id) / boolean contains(String id)
}
public final class ItemInstanceCodec {
    public static String toJson(ItemInstance item) / ItemInstance fromJson(String json, ItemRegistry registry)
    public static byte[] toBinary(ItemInstance item) / ItemInstance fromBinary(byte[] data, ItemRegistry registry)
}
```

### `InventoryContainer`, `InventoryTransaction`, `SlotInventory` (#4024)
```java
public interface InventoryContainer {
    int slotCount(); ItemInstance slot(int index); long version(); InventoryTransaction begin();
    default List<ItemInstance> contents() / int count(String id) / long totalQuantity()
    default boolean tryInsert(ItemInstance stack)
    default List<ItemInstance> tryExtract(String definitionId, int count)
    default boolean splitStack(int slot, int amount)
    default boolean transferTo(InventoryContainer target, String definitionId, int count) // Zwei-Phasen-Commit
}
public interface InventoryTransaction extends AutoCloseable {
    boolean insert(ItemInstance stack); List<ItemInstance> extract(String id, int count); boolean split(int slot, int amount);
    boolean prepare(); void commit(); void rollback(); boolean isOpen();
}
public final class SlotInventory implements InventoryContainer {
    public SlotInventory(int slotCount, Supplier<UUID> idSource)
    public SlotInventory(int slotCount, double maxWeight, Supplier<UUID> idSource)
    public double weight()
}
```

### `CombatEngine` (#4025)
```java
public final class CombatEngine {
    public static final long ATB_THRESHOLD = 1000;
    public record Intent(String skillId, String targetId) {}
    public interface ActionSelector { Intent choose(CombatContext context, Combatant actor); }
    public record CombatResult(int winningTeam, List<CombatEvent> events, Map<String, Long> finalHp,
                               Map<String, SortedSet<String>> statuses, int actions) {}
    public CombatEngine(CombatMode mode, long seed, ActionDispatcher dispatcher, ActionSelector selector,
                        List<Combatant> participants)
    public CombatPhase step() / CombatResult run(int maxActions) / CombatPhase phase() / long time()
}
public interface SkillAction { void resolve(CombatContext context, CombatAction action); }
public interface CombatContext {
    Combatant combatant(String id); List<Combatant> combatants(); SeededRandom random(CombatAction action);
    void dealDamage(CombatAction action, Combatant target, long amount, boolean critical);
    void applyStatus(CombatAction action, Combatant target, String status);
}
public final class ActionDispatcher { public ActionDispatcher register(String skillId, SkillAction h); public void dispatch(...) }
public final class Combatant { public Combatant(String id, int team, long maxHp, double attack, double defense, double speed) }
```

### `TransactionLedger`, `SeededRandom` (#4027)
```java
public final class SeededRandom {
    public SeededRandom(long seed)
    public static SeededRandom derive(long seed, String label)
    public static long mix64(long z)
    public long nextLong() / int nextInt(int bound) / int nextIntInclusive(int min, int max) / UUID nextUuid()
    public long state() / long draws()
}
public final class TransactionLedger {
    public TransactionLedger(long seed, ItemRegistry registry, int slotCount)
    public LedgerEntry grant(String currency, long amount, String reason)
    public LedgerEntry purchase(MerchantOffer offer)
    public LedgerEntry rollLoot(LootTable table)
    public LedgerEntry craft(Recipe recipe)
    public boolean verify()
    public byte[] snapshotBytes()
    public Wallet wallet() / SlotInventory inventory() / List<LedgerEntry> entries() / long headHash()
}
```

### Genre-Kernel (#3024)
```java
public enum GenreLifecycle { CREATED, RUNNING, DISPOSED }
public interface GenreSubsystem {
    String id(); String dslModule(); GenreLifecycle lifecycle();
    void initialize(long seed); void tick(); String execute(String command, List<String> args);
    List<List<String>> suggestedCommands(); SortedMap<String, String> snapshot(); void dispose();
}
public abstract class AbstractGenreSubsystem implements GenreSubsystem {
    protected AbstractGenreSubsystem(String id, String dslModule)
    protected final long ticks() / SeededRandom random()
    protected abstract void onInitialize() / onTick() / String onExecute(...) / List<List<String>> onSuggest()
    protected abstract void writeSnapshot(SortedMap<String, String> out)
}
public final class GenreSubsystemRegistry {
    public static GenreSubsystemRegistry withDefaults()      // 7 Module
    public void register(Supplier<? extends GenreSubsystem> factory)
    public SortedSet<String> ids() / SortedMap<String, String> dslModules() / Optional<String> idForModule(String m)
    public GenreSubsystem create(String id) / GenreSubsystem activate(String id, long seed)
    public Optional<GenreSubsystem> active(String id) / Collection<GenreSubsystem> activeSubsystems()
    public String execute(String id, String command, String... args)
    public void tickAll() / SortedMap<String, String> snapshot() / String checksum() / void disposeAll()
}
```
