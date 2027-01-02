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

- **Vorlagen-Gameplay-Module (Kapitel 11, `#3052`, `#3053`, `#3055`–`#3059`, `#3061`–`#3069`)**:
  `RpgTurnBattleSystem` (`#3052`, Rundenkampf mit Angriff, Magie, Item, Flucht und Elementar-Multiplikatoren über
  `DamageTypeMatrix`) und `WorldInteractableMap` (`#3053`, Truhen-, Hebel-, Miniboss- und Trigger-Persistenz im
  `StateStore` je Map-ID und Koordinate) für `TOP_DOWN_RPG`; `TacticalMoveHistory` (`#3055`, Bewegungs-Undo mit
  bitgenauer AP-/Positions-/Kontrollzonen-Wiederherstellung, Sperre nach Angriff), `TacticalLineOfSight` (`#3056`,
  symmetrisches Bresenham-Raycasting ohne Eck-Tunneling, volle/halbe Deckung, +25 % Flankenschaden) und
  `TacticalUtilityAi` (`#3057`, deterministischer Utility-Zugplaner nach Schaden, Deckung, Heilung und Fokus-Feuer)
  für `TURN_TACTICS`; `BoardLinkController` (`#3058`, Ziehen, Färben und Beschriften von Fäden zwischen
  Indizien-Karten mit pixelgenauer Verankerung bei Zoom/Pan) und `AlibiTimelineValidator` (`#3059`, 08:00–24:00-
  Zeitachse mit Überschneidungs-Highlights und Erkennung widersprüchlicher Ortsangaben derselben Person zur selben
  Minute) für `DETECTIVE_BOARD`; `PlatformerAbilities` (`#3061`, Wall-Slide, Wall-Jump und 8-Wege-Air-Dash mit 150 ms
  ohne Schwerkraft und Cooldown), `OneWayTileCollider` (`#3062`, Einweg-Plattformen mit `vy > 0`-Prüfung,
  `Down + Jump` und zerbrechliche Blöcke) und `CombatJuiceController` (`#3063`, 50 ms Hitstop, Rückstoß, 1,0 s
  Blink-I-Frames) für `ACTION_PLATFORMER_2D`; `AdaptiveCoopCamera` (`#3064`, Shared-Camera mit Herauszoomen, weichem
  Auto-Split-Übergang und flackerfreier Hysterese), `CoopLobbyScreen` (`#3065`, „Press Start“-Beitritt, Charakterwahl
  und Bereit-Bestätigung für lokales Keyboard-Split und Gamepads) und `CoopNetSync` (`#3066`, Client-Side-Prediction
  mit Sequenznummern, Host-Reconciliation und gleitender Snapshot-Interpolation) für `COOP_LOCAL_ONLINE`;
  `DeckMapGenerator` (`#3067`, prozedurale kreuzungsfreie Pfadkarten mit Boss-Erreichbarkeit und Mindestabständen),
  `RelicEventBus` (`#3068`, deterministischer Relikt-Bus an `onCombatStart`/`onCardPlay`/`onTurnEnd`/`onShuffle` und
  Karten-Upgrades mit dynamischen Tooltips) sowie `EnemyIntentPredictor` (`#3069`, Echtzeit-Gegner-Intent-Vorschau
  inkl. `Weak`/`Strength`/`Vulnerable`) für `CARD_DECKBUILDER` (inkl. `Status.STRENGTH`, `setOnShuffle` und
  `applyStatus` in `CardCombatEngine`).

- **Buffs, Pools, Schaden, Status, Hitboxen (P1-Welle 40, Ziele `#4033`–`#4038`)**: `BuffManager` mit temporären
  `StatusModifier` (Sekunden oder Runden, `StackPolicy`, `DispelCategory`) über `StatContainer`-Quellen;
  `ResourcePools` (Schild vor HP, Overflow-Routing, bedingte Regeneration); `DamageTypeMatrix` (Schwäche 1,5×,
  Resistenz 0,5×, Immunität 0×, Absorption −1× mit Heilung bis MaxHP); `DamagePipeline` mit den Phasen
  `BASE_POWER` bis `FINAL_CLAMP` und `DamageBreakdown`; `StatusEffectBoard` (`Burn`, `Bleed`, `Stun`, `Sleep`,
  `Silence`, Hooks `onTurnStart` und `onDamageTaken`); `AttackFrameTimeline` mit `AttackFrameEvaluator` und
  `CollisionShape` (AABB und Kreis) gegen `Hurtbox`en.

- **Farm, Raster, Ausrüstung, Stapel, Gewicht, Kurven (P1-Welle 40, Agent A, Ziele `#3041`, `#4028`–`#4032`)**:
  `FarmSimClock` (Tageszeit-Segmente, Ausdauer, Bewässerung je Tag, Regentage bewässern alle Felder; ungegossene
  Felder pausieren genau einen Tag; `FarmingTickSubsystem` bleibt unverändert); `GridInventory` (Rechteck-Packing mit
  Rotation, Verschieben und `findFirstFit`); `SlotInventory.merge` bzw. `InventoryContainer.mergeSlots` (Zusammenführen
  nur bei gleicher Definition, Haltbarkeit und Daten, bis `maxStack`); `EquipmentLoadout` (Slots mit Tag-Prüfung,
  Boni mit Herkunft `equip:<SLOT>:<uuid>`); `EncumbranceSystem` (`ENCUMBERED` über 75 %, `OVERBURDENED` strikt über
  100 % der Tragekapazität, Debuffs auf `MoveSpeed` und `Evasion`); `StatCurve` (Polynom, Exponential, Lookup-Tabelle
  über Level 1–99 als dichtes Array mit O(1)-Zugriff) und `StatCurveRegistry`.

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
| `AtbTimeline` | `final class` | ATB-Zeitleiste mit Vorschau der nächsten Züge und Haste/Slow-Neuberechnung (`add`, `setModifier`, `preview`, `next`); `Turn`, `TimeModifier`. |
| `TargetSelector` | `final class` | Zielauswahl mit Kegel-, Kreis-, Linien-, Reihen-, Spalten- und Einzelziel-Geometrie plus Freund-Feind-Filter (`select`); `Shape`, `Relation`, `Unit`, `Query`. |
| `RecipeRegistry` | `final class` | Crafting-Registry mit Tag-Platzhaltern (`#Tag`), Freischaltflags und atomarer Transaktion (`register`, `craft`); `Outcome`. |
| `LootRoller` | `final class` | Verschachtelte gewichtete Loot-Tabellen mit Garantie-, Flag-Filter- und Pity-Logik (`register`, `roll`); `Node`, `Kind`. |
| `MerchantSession` | `final class` | Händler mit Kauf, Verkauf und Rückkauf-Ringpuffer (`buy`, `sell`, `buyback`, `buybackEntries`); `Outcome`, `Sold`. |
| `TalentTree` | `final class` | Talent-DAG mit `ANY`/`ALL`-Vorgaben, Rang-Limits, Punktkosten und Respec (`add`, `canInvest`, `invest`, `respec`); `Node`, `Prerequisite`, `Requirement`. |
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
| `BuffManager` | `final class` | Buff-/Debuff-Manager über `StatContainer` mit Laufzeit, Stapelregeln und Dispel (`apply`, `tick`, `endRound`, `dispel`, `count`, `activeCount`). |
| `StatusModifier` | `record` | Temporärer Stat-Modifier (`id`, `stat`, `layer`, `value`, `duration`, `unit`, `tags`, `policy`). |
| `DurationUnit` | `enum` | `SECONDS`, `ROUNDS`. |
| `StackPolicy` | `enum` | `REFRESH`, `STACK_INTENSITY`, `INDEPENDENT`. |
| `DispelCategory` | `enum` | `MAGIC`, `POISON`, `CURSE`. |
| `ResourcePools` | `final class` | Pools mit Absorptionsreihenfolge, Overflow-Ziel und bedingter Regeneration (`define`, `damage`, `restore`, `tick`); `RegenRule`. |
| `DamageType` | `enum` | `PHYSICAL`, `FIRE`, `ICE`, `LIGHTNING`, `TRUE`. |
| `DamageTypeMatrix` | `final class` | Affinitäten je Ziel und Schadenstyp (`setAffinity`, `factor`, `applyToHp`); `Affinity`. |
| `DamageRequest` | `record` | Eingabe der Schadensformel. |
| `DamagePipeline` | `final class` | Erweiterbare Schadensformel mit Phasen `Phase` (`resolve`, `replace`); `PhaseFunction`. |
| `DamageBreakdown` | `record` | Protokoll aller Phasen (`Step`) und Endschaden. |
| `StatusKind` | `enum` | `BURN`, `BLEED`, `STUN`, `SLEEP`, `SILENCE`. |
| `StatusEffectBoard` | `final class` | Kampfzustände mit `onTurnStart` (DoT, Aktionssperre, Dauer) und `onDamageTaken` (Schlaf endet); `TurnStart`. |
| `AttackFrameTimeline` | `record` | Startup-, Active- und Recovery-Frames (`phaseAt`, `totalFrames`); `Phase`. |
| `AttackFrameEvaluator` | `final class` | Treffer je HitId und Ziel höchstens einmal, nur in Active (`evaluate`). |
| `AttackHit` | `record` | Treffer (`hitId`, `targetId`, `frame`). |
| `CollisionShape` | `sealed interface` | `Box` (AABB) und `Circle`; `overlaps`. |
| `Hurtbox` | `record` | Verwundbare Form eines Ziels. |
| `FarmSimClock` | `final class` | Zeit-, Wetter- und Pflanzenwachstums-Scheduler (`plant`, `water`, `advanceSegment`, `sleepNextDay`); `DayPart`, `Forecast`, `DayReport`. |
| `GridInventory` | `final class` | 2D-Grid mit Rechteck-Packing (`place`, `findFirstFit`, `tryAutoPlace`, `rotate`, `move`, `remove`, `at`); `Placement`, `Cell`. |
| `EquipmentLoadout` | `final class` | Ausrüstungs-Slots mit Tag-Validierung und Modifier-Bindung an den `StatContainer` (`equip`, `unequip`, `item`, `equippedItems`); `Slot`, `StatBonus`. |
| `EncumbranceSystem` | `final class` | Gewichtsstufen mit exklusiven Debuffs auf `MoveSpeed` und `Evasion` (`update`, `load`, `totalWeight`); `Load`, `Rules`. |
| `StatCurve` | `final class` | Polynom-, Exponential- und Lookup-Kurven über Level 1–99 als dichtes Array (`polynomial`, `exponential`, `lookupTable`, `valueAt`). |
| `StatCurveRegistry` | `final class` | Benannte Stat-Kurven (`register`, `contains`, `value`). |
| `RpgTurnBattleSystem` | `final class` | Rundenkampf für `TOP_DOWN_RPG` mit Angriff, Elementar-Magie (`DamageTypeMatrix`), Items und Fluchtchance (`#3052`); `Fighter`, `Spell`, `Item`, `DamagePreview`, `TurnResult`, `ActionKind`, `BattleOutcome`. |
| `WorldInteractableMap` | `final class` | Kachel-Trigger-, Truhen-, Hebel- und Miniboss-Persistenz im `StateStore` je Map-ID und Koordinate (`#3053`); `InteractableKind`, `TileKey`, `Interactable`, `TriggerResult`. |
| `TacticalMoveHistory` | `final class` | Bewegungs-Undo für `TURN_TACTICS` vor Angriffsaktionen mit bitgenauer Wiederherstellung von AP, Position und Kontrollzonen (`#3055`); `GridSnapshot`, `MoveEntry`, `UndoResult`. |
| `TacticalLineOfSight` | `final class` | Symmetrisches Bresenham-Raycasting ohne Eck-Tunneling, volle/halbe Deckung und +25 % Flankenschaden (`#3056`); `CoverType`, `Facing`, `ShotEvaluation`. |
| `TacticalUtilityAi` | `final class` | Deterministischer Utility-AI-Zugplaner nach Schadenserwartung, Deckung, Heilbedarf und Fokus-Feuer (`#3057`); `Weights`, `ActorState`, `TargetState`, `PlanAction`, `MovePlan`. |
| `PlatformerAbilities` | `final class` | Wall-Slide, Wall-Jump und 8-Wege-Air-Dash (150 ms schwerkraftfrei, Cooldown) für `ACTION_PLATFORMER_2D` (`#3061`); `Input`, `StepEvent`. |
| `OneWayTileCollider` | `final class` | Einweg-Plattformen (`vy > 0`, `Down + Jump`) und zerbrechliche Blöcke (`#3062`); `OneWayPlatform`, `BreakableBlockState`, `VerticalResolution`. |
| `CombatJuiceController` | `final class` | 50-ms-Hitstop, gerichteter Rückstoß und 1,0-s-Blink-Unverwundbarkeit mit Kontaktschaden-Ignorierung (`#3063`); `Config`, `HitResult`. |
| `BoardLinkController` | `final class` | Rote-Fäden-Verknüpfung auf dem Evidence-Board (`#3058`) mit Ziehen, Färben, Beschriften und pixelgenauer Ankerprojektion bei Zoom/Pan; `Point2D`, `BoardCard`, `BoardLink`, `ResolvedLink`, `DragPreview`. |
| `AlibiTimelineValidator` | `final class` | Alibi-Zeitachse 08:00–24:00 Uhr (`#3059`) mit normierten Überschneidungs-Highlights und Ortswiderspruchs-Erkennung pro Minute; `AlibiEntry`, `TimelineOverlap`, `TimelineHighlight`, `ValidationReport`. |
| `AdaptiveCoopCamera` | `final class` | Dynamische Shared-Camera mit weichem Auto-Split-Übergang und Hysterese-Band für `COOP_LOCAL_ONLINE` (`#3064`); `Mode`, `Config`, `FrameState`. |
| `CoopLobbyScreen` | `final class` | Koop-Lobby- und Geräte-Zuweisungs-Screen (`#3065`) für Keyboard-Split und Gamepads mit „Press Start“, Charakterwahl und Bereit-Bestätigung; `SlotPhase`, `InputSource`, `CharacterOption`, `PlayerSlotView`. |
| `CoopNetSync` | `final class` | Client-Side-Prediction, Host-Reconciliation und Snapshot-Interpolation für Online-Co-op (`#3066`); `InputCommand`, `PlayerState`, `WorldSnapshot`, `NetworkProfile`, `Position`, `SimulatedNetworkLink`, `AuthoritativeHost`, `PredictedClient`. |
| `DeckMapGenerator` | `final class` | Prozeduraler Node-Map-Generator für `CARD_DECKBUILDER` (`#3067`) mit Boss-Erreichbarkeit, Knotentyp-Regeln und euklidischem Mindestabstand; `NodeType`, `Config`, `MapNode`, `DeckMap`, `ValidationResult`. |
| `RelicEventBus` | `final class` | Deterministischer Relikt-Trigger-Bus (`onCombatStart`, `onCardPlay`, `onTurnEnd`, `onShuffle`) und Karten-Upgrade-System mit dynamischen Tooltips (`#3068`); `Hook`, `RelicHandler`, `Relic`, `RelicContext`, `CardUpgradeSpec`, `UpgradedCardView`. |
| `EnemyIntentPredictor` | `final class` | Echtzeit-Gegner-Intent-Vorschau im Deckbuilder (`#3069`) mit `Weak`-, `Strength`- und `Vulnerable`-Modifikatoren; `IntentType`, `PlannedIntent`, `PredictedIntent`. |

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

### `FarmSimClock`, `GridInventory`, `EquipmentLoadout`, `EncumbranceSystem`, `StatCurve`, `StatCurveRegistry` (#3041, #4028–#4032)
```java
public final class FarmSimClock {
    public FarmSimClock(int plots, Forecast forecast)
    public boolean plant(int plot, int ripeAfterDays) / boolean water(int plot) / DayPart advanceSegment()
    public DayReport sleepNextDay() / int day() / DayPart dayPart() / int stamina() / boolean rainToday()
    public int growth(int plot) / boolean isMoist(int plot) / boolean isRipe(int plot)
}
public final class GridInventory {
    public GridInventory(int columns, int rows)
    public boolean place(UUID id, int x, int y, int width, int height) / boolean tryAutoPlace(UUID id, int width, int height)
    public Optional<Cell> findFirstFit(int width, int height) / boolean rotate(UUID id) / boolean move(UUID id, int x, int y)
    public boolean remove(UUID id) / Optional<Placement> placement(UUID id) / Optional<UUID> at(int x, int y)
}
public final class EquipmentLoadout {
    public EquipmentLoadout(StatContainer stats, Function<ItemInstance, List<StatBonus>> resolver)
    public boolean equip(Slot slot, ItemInstance item) / Optional<ItemInstance> unequip(Slot slot)
    public Optional<ItemInstance> item(Slot slot) / List<ItemInstance> equippedItems()
}
public final class EncumbranceSystem {
    public EncumbranceSystem(StatContainer stats, Rules rules)
    public static double totalWeight(InventoryContainer inventory, EquipmentLoadout loadout)
    public Load update(double totalWeight) / Load load()
}
public final class StatCurve {
    public static StatCurve polynomial(double... coefficients) / exponential(double scale, double rate, double offset)
    public static StatCurve lookupTable(Map<Integer, Double> keyframes) / double valueAt(int level)
}
public final class StatCurveRegistry {
    public void register(String id, StatCurve curve) / boolean contains(String id) / double value(String id, int level)
}
```

### Erweiterungen für Stapel (#4030)
```java
public interface InventoryTransaction { default boolean merge(int from, int to) }  // Standard: UnsupportedOperationException
public interface InventoryContainer { default boolean mergeSlots(int from, int to) }
```

## Architekturentscheidungen (ADR)

- Paketgrenzen und Dokumentationspflicht: [ADR-0005](../../../../../../docs/adr/0005-paketgrenzen-kernpakete-v2-v3.md)
