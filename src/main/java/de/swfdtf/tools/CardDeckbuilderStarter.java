package de.swfdtf.tools;

import de.swfdtf.audio.AudioDecoder;
import de.swfdtf.gameplay.CardCombatEngine;
import de.swfdtf.gameplay.CardCombatEngine.Apply;
import de.swfdtf.gameplay.CardCombatEngine.Card;
import de.swfdtf.gameplay.CardCombatEngine.Damage;
import de.swfdtf.gameplay.CardCombatEngine.Draw;
import de.swfdtf.gameplay.CardCombatEngine.Outcome;
import de.swfdtf.gameplay.CardCombatEngine.Side;
import de.swfdtf.gameplay.CardCombatEngine.Status;
import de.swfdtf.gameplay.DeckMapGenerator;
import de.swfdtf.gameplay.EnemyIntentPredictor;
import de.swfdtf.gameplay.RelicEventBus;
import de.swfdtf.gameplay.SeededRandom;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.state.StateStore;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Spielkern und Vorlagen-Generator des Starter-Templates {@code CARD_DECKBUILDER} ({@code #3038}, {@code #3067},
 * {@code #3068}, {@code #3069}): 18 Starter-Karten, ein Lauf aus drei Gegner-Begegnungen, prozeduraler
 * Pfadkarte ({@link DeckMapGenerator}), Kartenshop oder Rastroute mit Karten-Upgrade ({@link RelicEventBus}),
 * Gegner-Intent-Vorschau ({@link EnemyIntentPredictor}) und einem Bosskampf. Jeder Kampf läuft über
 * {@link CardCombatEngine}; ein Zug ist nach {@link #MAX_TURNS_PER_COMBAT} Zügen zwangsweise beendet.
 */
public final class CardDeckbuilderStarter {

    /** Obergrenze der Züge je Kampf; verhindert hängende Züge. */
    public static final int MAX_TURNS_PER_COMBAT = 50;

    /** Startlebenspunkte des Helden über den ganzen Lauf. */
    public static final int START_HP = 30;

    /** Startgold für den Kartenshop. */
    public static final int START_GOLD = 50;

    private static final int BG_WIDTH = 640;
    private static final int BG_HEIGHT = 360;
    private static final int SPRITE_SIZE = 64;
    private static final int AUDIO_RATE = 22_050;

    /** Knoten im Laufpfad. */
    public enum Node {
        /** Gegner-Begegnung. */
        ENCOUNTER,
        /** Pfad-Auswahl: Kartenshop oder direkt weiter zum nächsten Kampf. */
        PATH_CHOICE,
        /** Bosskampf am Ende des Laufs. */
        BOSS
    }

    /**
     * Ergebnis eines Laufs.
     *
     * @param outcome      {@link Outcome#WON} oder {@link Outcome#LOST}
     * @param combatsWon   gewonnene Kämpfe
     * @param turns        gespielte Züge über alle Kämpfe
     * @param heroHp       verbleibende Lebenspunkte des Helden
     * @param deckSize     Deckgröße am Ende
     */
    public record RunResult(Outcome outcome, int combatsWon, int turns, int heroHp, int deckSize) {
    }

    private static final List<Card> STARTER_DECK = List.of(
            strike(), strike(), strike(), strike(), strike(), strike(),
            defend(), defend(), defend(), defend(),
            new Card("draw", 1, false, List.of(new Draw(2))),
            new Card("vulnerable", 1, false, List.of(new Apply(Side.ENEMY, Status.VULNERABLE, 2))),
            new Card("poison", 2, false, List.of(new Apply(Side.ENEMY, Status.POISON, 3))),
            new Card("heavy_strike", 2, true, List.of(new Damage(9))),
            new Card("weaken", 1, false, List.of(new Apply(Side.ENEMY, Status.WEAK, 2))),
            new Card("double_strike", 2, false, List.of(new Damage(4), new Damage(4))),
            new Card("guard", 2, false, List.of(new Apply(Side.PLAYER, Status.BLOCK, 8))),
            new Card("insight", 0, true, List.of(new Draw(1))));

    private static final List<Card> SHOP_CARDS = List.of(
            new Card("heavy_strike", 2, true, List.of(new Damage(9))),
            new Card("guard", 2, false, List.of(new Apply(Side.PLAYER, Status.BLOCK, 8))));

    /** Gegner-Begegnungen: Lebenspunkte und Angriffsstärke je Zug. */
    private static final int[][] ENCOUNTERS = {{18, 4}, {24, 5}, {28, 6}};
    private static final int[] BOSS = {40, 8};

    /**
     * Erzeugt eine prozedurale Pfadkarte für einen {@code CARD_DECKBUILDER}-Lauf ({@code #3067}).
     *
     * @param seed Zufalls-Seed
     * @return generierte Pfadkarte
     */
    public static DeckMapGenerator.DeckMap generateRunMap(long seed) {
        return new DeckMapGenerator().generate(seed);
    }

    /**
     * Erzeugt den vorkonfigurierten {@link RelicEventBus} ({@code #3068}) mit Starter-Relikten an allen
     * Kampf-Haken ({@code onCombatStart}, {@code onCardPlay}, {@code onTurnEnd}, {@code onShuffle}) und allen
     * Karten-Upgrade-Regeln.
     *
     * @return konfigurierter Relikt-Bus
     */
    public static RelicEventBus createStarterRelicBus() {
        RelicEventBus bus = new RelicEventBus();
        bus.register(new RelicEventBus.Relic(
                "iron_brooch",
                "Eisenbrosche",
                "Gewährt zu Kampfbeginn +3 Block.",
                10,
                Map.of(RelicEventBus.Hook.ON_COMBAT_START, ctx -> ctx.addBlock(3))));
        bus.register(new RelicEventBus.Relic(
                "spark_charm",
                "Funkenamulett",
                "Protokolliert ausgespielte Karten und gewährt +1 Bonusschaden.",
                20,
                Map.of(RelicEventBus.Hook.ON_CARD_PLAY, ctx -> {
                    ctx.addBonusDamage(1);
                    if (ctx.playedCard() != null) {
                        ctx.log("gespielt:" + ctx.playedCard().id());
                    }
                })));
        bus.register(new RelicEventBus.Relic(
                "lantern_seal",
                "Laternensiegel",
                "Gewährt am Zugende +1 Block.",
                30,
                Map.of(RelicEventBus.Hook.ON_TURN_END, ctx -> ctx.addBlock(1))));
        bus.register(new RelicEventBus.Relic(
                "hourglass_coil",
                "Sanduhrspirale",
                "Gewährt beim Neumischen +1 Stärke.",
                40,
                Map.of(RelicEventBus.Hook.ON_SHUFFLE, ctx -> ctx.addStrength(1))));
        return bus;
    }

    /**
     * Erzeugt den {@link EnemyIntentPredictor} ({@code #3069}) für die aktuelle Begegnung oder den Bosskampf.
     *
     * @param encounterIndex Index der Begegnung ({@code 0..2})
     * @param isBoss         {@code true} für den Bosskampf
     * @return konfigurierter Intent-Predictor
     */
    public static EnemyIntentPredictor createEncounterIntentPredictor(int encounterIndex, boolean isBoss) {
        EnemyIntentPredictor predictor = new EnemyIntentPredictor();
        if (isBoss) {
            predictor.registerEnemy("card_golem", "Karten-Golem", List.of(
                    EnemyIntentPredictor.PlannedIntent.attack(BOSS[1]),
                    EnemyIntentPredictor.PlannedIntent.attackAndBlock(BOSS[1], 6),
                    EnemyIntentPredictor.PlannedIntent.attackAndDebuff(BOSS[1], Status.VULNERABLE, 1)));
            return predictor;
        }
        int clamped = Math.clamp(encounterIndex, 0, ENCOUNTERS.length - 1);
        int atk = ENCOUNTERS[clamped][1];
        String id = "encounter_" + (clamped + 1);
        String name = switch (clamped) {
            case 0 -> "Wachposten";
            case 1 -> "Plünderer";
            default -> "Klingenwächter";
        };
        predictor.registerEnemy(id, name, List.of(
                EnemyIntentPredictor.PlannedIntent.attack(atk),
                EnemyIntentPredictor.PlannedIntent.attackAndBlock(atk, 3)));
        return predictor;
    }

    /**
     * Schrittweise spielbare Run-Sitzung für {@code @->{ ... }<<}-Skriptblöcke mit Save/Load-sicherer
     * Serialisierung im {@link StateStore} ({@code #3038}).
     */
    public static final class RunSession {

        private final long runSeed;
        private final DeckMapGenerator.DeckMap runMap;
        private final RelicEventBus relicBus;
        private final List<Card> deck = new ArrayList<>();
        private final List<String> purchases = new ArrayList<>();
        private int heroHp;
        private int gold;
        private int encounterIndex;
        private int combatsWon;
        private int totalTurns;
        private boolean pathChosen;
        private boolean shopVisited;
        private Outcome outcome;
        private String currentNode;
        private boolean conservationVerified = true;
        private EnemyIntentPredictor.PredictedIntent lastPredictedIntent;
        private int relicTriggersCount;
        private int upgradedCardsCount;

        /**
         * Stellt eine Run-Sitzung aus dem {@link StateStore} wieder her oder beginnt einen neuen Lauf.
         *
         * @param state Spielzustand
         * @return wiederhergestellte oder neue Sitzung
         */
        public static RunSession fromState(StateStore state) {
            String encoded = state.getString("deck_state", "");
            if (encoded == null || encoded.isBlank()) {
                return new RunSession(3038L);
            }
            String[] parts = encoded.split(";", -1);
            if (parts.length < 11) {
                return new RunSession(3038L);
            }
            RunSession session = new RunSession(Long.parseLong(parts[0]));
            session.heroHp = Integer.parseInt(parts[1]);
            session.gold = Integer.parseInt(parts[2]);
            session.encounterIndex = Integer.parseInt(parts[3]);
            session.combatsWon = Integer.parseInt(parts[4]);
            session.totalTurns = Integer.parseInt(parts[5]);
            session.pathChosen = "1".equals(parts[6]);
            session.shopVisited = "1".equals(parts[7]);
            session.outcome = Outcome.valueOf(parts[8]);
            session.currentNode = parts[9];
            if (!parts[10].isBlank()) {
                for (String cardId : parts[10].split(",")) {
                    Card card = findShopCard(cardId);
                    if (card != null) {
                        session.deck.add(card);
                        session.purchases.add(card.id());
                    }
                }
            }
            if (parts.length >= 13) {
                session.relicTriggersCount = Math.max(0, Integer.parseInt(parts[11]));
                int upgrades = Math.max(0, Integer.parseInt(parts[12]));
                for (int i = 0; i < upgrades; i++) {
                    session.upgradeCardInDeck("strike");
                }
            }
            session.lastPredictedIntent = session.previewNextEnemyIntent();
            return session;
        }

        /**
         * Erzeugt einen neuen Deckbuilder-Lauf mit den 18 Starter-Karten, prozeduraler Pfadkarte ({@code #3067})
         * und Starter-Relikten ({@code #3068}).
         *
         * @param runSeed deterministischer Seed dieses Laufs
         */
        public RunSession(long runSeed) {
            this.runSeed = runSeed;
            this.runMap = generateRunMap(runSeed);
            this.relicBus = createStarterRelicBus();
            this.deck.addAll(STARTER_DECK);
            this.heroHp = START_HP;
            this.gold = START_GOLD;
            this.encounterIndex = 0;
            this.combatsWon = 0;
            this.totalTurns = 0;
            this.pathChosen = false;
            this.shopVisited = false;
            this.outcome = Outcome.ONGOING;
            this.currentNode = "ENCOUNTER_1";
            this.lastPredictedIntent = previewNextEnemyIntent();
        }

        /**
         * Kauft eine Karte aus dem Kartenshop und schließt die Pfad-Auswahl ab.
         *
         * @param cardId Karten-ID ({@code "heavy_strike"} oder {@code "guard"})
         * @param price  Goldkosten
         * @return {@code true}, wenn gekauft
         */
        public boolean buyShopCard(String cardId, int price) {
            pathChosen = true;
            shopVisited = true;
            currentNode = "ENCOUNTER_2";
            Card card = findShopCard(cardId);
            if (card == null || gold < price) {
                return false;
            }
            gold -= price;
            deck.add(card);
            purchases.add(card.id());
            return true;
        }

        /**
         * Verlässt den Kartenshop ohne Kauf.
         */
        public void leaveShop() {
            pathChosen = true;
            shopVisited = true;
            currentNode = "ENCOUNTER_2";
        }

        /**
         * Rastet auf der Alternativroute, heilt bis {@link #START_HP} und wertet eine {@code strike}-Karte im Deck
         * über {@link RelicEventBus#upgradeCard(Card)} auf ({@code #3068}).
         *
         * @param heal Heilmenge ({@code >= 0})
         */
        public void restAtCamp(int heal) {
            pathChosen = true;
            heroHp = Math.min(START_HP, heroHp + Math.max(0, heal));
            upgradeCardInDeck("strike");
            currentNode = "ENCOUNTER_2";
        }

        /**
         * Wertet die erste passende Karte im Deck über {@link RelicEventBus#upgradeCard(Card)} auf ({@code #3068}).
         *
         * @param cardId Karten-ID (z. B. {@code "strike"})
         * @return aufgewertete Kartenansicht samt aktualisiertem Tooltip oder {@code null}, wenn nicht im Deck
         */
        public RelicEventBus.UpgradedCardView upgradeCardInDeck(String cardId) {
            for (int i = 0; i < deck.size(); i++) {
                Card current = deck.get(i);
                if (current.id().equals(cardId)) {
                    RelicEventBus.UpgradedCardView upgraded = relicBus.upgradeCard(current);
                    deck.set(i, upgraded.card());
                    upgradedCardsCount++;
                    return upgraded;
                }
            }
            return null;
        }

        /**
         * Liefert die aktuelle Intent-Vorschau für den Gegner der nächsten Begegnung ({@code #3069}).
         *
         * @return berechnete Gegner-Intent-Vorschau
         */
        public EnemyIntentPredictor.PredictedIntent previewNextEnemyIntent() {
            boolean isBoss = encounterIndex >= ENCOUNTERS.length;
            EnemyIntentPredictor predictor = createEncounterIntentPredictor(encounterIndex, isBoss);
            String enemyId = isBoss ? "card_golem" : "encounter_" + (Math.clamp(encounterIndex, 0,
                    ENCOUNTERS.length - 1) + 1);
            return predictor.predict(enemyId, 0, 0, 0);
        }

        /**
         * Führt die aktuelle Begegnung (Begegnung 1 bis 3 oder Bosskampf) über {@link CardCombatEngine},
         * {@link RelicEventBus} ({@code #3068}) und {@link EnemyIntentPredictor} ({@code #3069}) aus.
         *
         * @param strategy Spielstrategie ({@code "AGGRESSIVE"}, {@code "DEFENSIVE"} oder {@code "BALANCED"})
         * @return Ausgang des Laufs nach diesem Kampf
         */
        public Outcome fightCurrentEncounter(String strategy) {
            if (outcome != Outcome.ONGOING) {
                return outcome;
            }
            boolean isBoss = encounterIndex >= ENCOUNTERS.length;
            int[] stats = isBoss ? BOSS : ENCOUNTERS[encounterIndex];
            String enemyId = isBoss ? "card_golem" : "encounter_" + (encounterIndex + 1);
            EnemyIntentPredictor predictor = createEncounterIntentPredictor(encounterIndex, isBoss);
            long combatSeed = SeededRandom.mix64(runSeed + 31L * (encounterIndex + 1) + totalTurns);
            CardCombatEngine engine = new CardCombatEngine(deck, Math.max(1, heroHp), stats[0], combatSeed, e -> { });
            int[] turnRef = {0};
            engine.setOnShuffle(() -> relicTriggersCount += relicBus.onShuffle(turnRef[0], engine)
                    .triggeredRelicIds().size());
            relicTriggersCount += relicBus.onCombatStart(engine).triggeredRelicIds().size();
            int turns = 0;
            while (engine.outcome() == Outcome.ONGOING) {
                if (turns >= MAX_TURNS_PER_COMBAT) {
                    throw new IllegalStateException("Zugobergrenze überschritten: " + MAX_TURNS_PER_COMBAT);
                }
                turnRef[0] = turns;
                relicTriggersCount += playTurn(engine, strategy, turns, relicBus);
                lastPredictedIntent = predictor.predict(enemyId, engine);
                int totalCards = engine.count(CardCombatEngine.Pile.DRAW)
                        + engine.count(CardCombatEngine.Pile.HAND)
                        + engine.count(CardCombatEngine.Pile.DISCARD)
                        + engine.count(CardCombatEngine.Pile.EXHAUST);
                if (totalCards != engine.deckSize()) {
                    conservationVerified = false;
                }
                relicTriggersCount += relicBus.onTurnEnd(turns, engine).triggeredRelicIds().size();
                engine.endTurn(stats[1], null);
                predictor.advanceAllTurns();
                turns++;
            }
            totalTurns += turns;
            heroHp = engine.hp(Side.PLAYER);
            if (engine.outcome() == Outcome.LOST) {
                outcome = Outcome.LOST;
                currentNode = "DEFEAT";
                return outcome;
            }
            combatsWon++;
            encounterIndex++;
            gold += isBoss ? 50 : 25;
            if (isBoss) {
                outcome = Outcome.WON;
                currentNode = "VICTORY";
            } else if (encounterIndex == 1 && !pathChosen) {
                currentNode = "PATH_CHOICE";
            } else if (encounterIndex < ENCOUNTERS.length) {
                currentNode = "ENCOUNTER_" + (encounterIndex + 1);
            } else {
                currentNode = "BOSS";
            }
            return outcome;
        }

        /**
         * Überträgt den Laufzustand in den {@link StateStore} und aktualisiert Bühnen-Sprites.
         *
         * @param state Spielzustand
         * @param scene Bühnencontroller (optional {@code null})
         */
        public void syncToStage(StateStore state, SceneController scene) {
            state.set("hero_hp", heroHp);
            state.set("gold", gold);
            state.set("deck_size", deck.size());
            state.set("encounter_index", encounterIndex);
            state.set("combats_won", combatsWon);
            state.set("total_turns", totalTurns);
            state.set("path_chosen", pathChosen);
            state.set("shop_visited", shopVisited);
            state.set("run_outcome", outcome.name());
            state.set("current_node", currentNode);
            state.set("conservation_ok", conservationVerified);
            state.set("map_floors", runMap.floors());
            state.set("map_nodes", runMap.nodes().size());
            state.set("relic_triggers", relicTriggersCount);
            state.set("upgraded_cards", upgradedCardsCount);
            state.set("enemy_intent", lastPredictedIntent != null
                    ? lastPredictedIntent.displayText()
                    : previewNextEnemyIntent().displayText());
            state.set("deck_state", encode());
            if (scene != null && outcome == Outcome.WON) {
                scene.hideSprite("boss_avatar", null);
            }
        }

        /**
         * Liefert den aktuellen Ausgang.
         *
         * @return Ausgang
         */
        public Outcome outcome() {
            return outcome;
        }

        /**
         * Liefert die Anzahl gewonnener Kämpfe.
         *
         * @return Siege
         */
        public int combatsWon() {
            return combatsWon;
        }

        /**
         * Liefert die gespielten Züge.
         *
         * @return Züge
         */
        public int totalTurns() {
            return totalTurns;
        }

        /**
         * Liefert die aktuellen Lebenspunkte.
         *
         * @return Lebenspunkte
         */
        public int heroHp() {
            return heroHp;
        }

        /**
         * Liefert das aktuelle Gold.
         *
         * @return Gold
         */
        public int gold() {
            return gold;
        }

        /**
         * Liefert die aktuelle Deckgröße.
         *
         * @return Karten im Deck
         */
        public int deckSize() {
            return deck.size();
        }

        /**
         * Liefert den aktuellen Knoten.
         *
         * @return Knotenname
         */
        public String currentNode() {
            return currentNode;
        }

        /**
         * Gibt an, ob der Kartenerhaltungssatz in jedem Zug gewahrt blieb.
         *
         * @return {@code true} bei gewahrter Invariante
         */
        public boolean conservationVerified() {
            return conservationVerified;
        }

        /**
         * Liefert die prozedurale Pfadkarte dieses Laufs ({@code #3067}).
         *
         * @return Pfadkarte
         */
        public DeckMapGenerator.DeckMap runMap() {
            return runMap;
        }

        /**
         * Liefert den aktiven {@link RelicEventBus} dieses Laufs ({@code #3068}).
         *
         * @return Relikt-Bus
         */
        public RelicEventBus relicBus() {
            return relicBus;
        }

        /**
         * Liefert die zuletzt berechnete Gegner-Intent-Vorschau ({@code #3069}).
         *
         * @return Intent-Vorschau
         */
        public EnemyIntentPredictor.PredictedIntent lastPredictedIntent() {
            return lastPredictedIntent;
        }

        /**
         * Liefert die Anzahl ausgelöster Relikt-Effekte in diesem Lauf.
         *
         * @return Auslösezähler
         */
        public int relicTriggersCount() {
            return relicTriggersCount;
        }

        /**
         * Liefert die Anzahl aufgewerteter Karten in diesem Lauf.
         *
         * @return Upgrade-Zähler
         */
        public int upgradedCardsCount() {
            return upgradedCardsCount;
        }

        /**
         * Liefert eine unveränderliche Kopie des aktuellen Decks.
         *
         * @return Deck
         */
        public List<Card> deck() {
            return List.copyOf(deck);
        }

        /**
         * Wandelt die Sitzung in ein {@link RunResult} um.
         *
         * @return Ergebnis
         */
        public RunResult toRunResult() {
            return new RunResult(outcome, combatsWon, totalTurns, heroHp, deck.size());
        }

        private String encode() {
            return runSeed + ";" + heroHp + ";" + gold + ";" + encounterIndex + ";" + combatsWon + ";"
                    + totalTurns + ";" + (pathChosen ? "1" : "0") + ";" + (shopVisited ? "1" : "0") + ";"
                    + outcome.name() + ";" + currentNode + ";" + String.join(",", purchases) + ";"
                    + relicTriggersCount + ";" + upgradedCardsCount;
        }

        private static int playTurn(CardCombatEngine engine, String strategy, int turn, RelicEventBus relicBus) {
            int triggers = 0;
            boolean played = true;
            while (played && engine.outcome() == Outcome.ONGOING) {
                played = false;
                List<Card> hand = engine.cards(CardCombatEngine.Pile.HAND);
                int chosen = pickCardIndex(hand, engine.energy(), strategy);
                if (chosen >= 0) {
                    Card card = hand.get(chosen);
                    if (engine.play(chosen)) {
                        triggers += relicBus.onCardPlay(turn, card, engine).triggeredRelicIds().size();
                        played = true;
                    }
                }
            }
            return triggers;
        }

        private static int pickCardIndex(List<Card> hand, int energy, String strategy) {
            int fallback = -1;
            for (int i = 0; i < hand.size(); i++) {
                Card card = hand.get(i);
                if (card.cost() > energy) {
                    continue;
                }
                if (fallback < 0) {
                    fallback = i;
                }
                if ("DEFENSIVE".equals(strategy) && isDefensive(card)) {
                    return i;
                }
                if ("AGGRESSIVE".equals(strategy) && isOffensive(card)) {
                    return i;
                }
            }
            return fallback;
        }

        private static boolean isDefensive(Card card) {
            String id = card.id();
            return id.startsWith("defend") || id.startsWith("guard") || id.startsWith("weaken");
        }

        private static boolean isOffensive(Card card) {
            String id = card.id();
            return id.startsWith("heavy_strike") || id.startsWith("double_strike")
                    || id.startsWith("strike") || id.startsWith("vulnerable") || id.startsWith("poison");
        }

        private static Card findShopCard(String id) {
            for (Card card : SHOP_CARDS) {
                if (card.id().equals(id)) {
                    return card;
                }
            }
            return null;
        }
    }

    /** Erzeugt den Spielkern. */
    public CardDeckbuilderStarter() {
    }

    /**
     * Liefert die 18 Starter-Karten.
     *
     * @return Startdeck
     */
    public List<Card> starterDeck() {
        return STARTER_DECK;
    }

    /**
     * Spielt einen kompletten Lauf bis Sieg oder Niederlage.
     *
     * @param seed Seed für Mischen und Pfad-Auswahl
     * @return Ergebnis des Laufs
     * @throws IllegalStateException wenn ein Kampf die Zugobergrenze überschreitet
     */
    public RunResult playRun(long seed) {
        SeededRandom random = new SeededRandom(seed);
        List<Card> deck = new ArrayList<>(STARTER_DECK);
        int heroHp = START_HP;
        int combatsWon = 0;
        int turns = 0;
        List<Node> path = List.of(Node.ENCOUNTER, Node.PATH_CHOICE, Node.ENCOUNTER, Node.ENCOUNTER, Node.BOSS);
        for (int index = 0; index < path.size(); index++) {
            Node node = path.get(index);
            if (node == Node.PATH_CHOICE) {
                // Pfad-Auswahl: Mit gleicher Chance führt der Pfad über den Shop (eine Karte) oder direkt weiter.
                if (random.nextInt(2) == 0) {
                    deck.add(SHOP_CARDS.get(random.nextInt(SHOP_CARDS.size())));
                }
                continue;
            }
            int[] stats = node == Node.BOSS ? BOSS : ENCOUNTERS[Math.min(combatsWon, ENCOUNTERS.length - 1)];
            CombatResult combat = fight(deck, heroHp, stats[0], stats[1], random.nextLong());
            turns += combat.turns();
            heroHp = combat.heroHp();
            if (combat.outcome() == Outcome.LOST) {
                return new RunResult(Outcome.LOST, combatsWon, turns, heroHp, deck.size());
            }
            combatsWon++;
        }
        return new RunResult(Outcome.WON, combatsWon, turns, heroHp, deck.size());
    }

    /**
     * Schreibt Skripte, Map-/HUD-Screens, englische Übersetzung und prozedurale Assets für {@code CARD_DECKBUILDER}.
     *
     * @param root  Projektwurzel
     * @param title Projekttitel
     * @throws IOException bei Schreibfehlern
     */
    static void write(Path root, String title) throws IOException {
        writeUtf8(root.resolve("main.vjava"), mainScript());
        writeUtf8(root.resolve("ui/screens.vjava"), screensScript(title.replace("\"", "'")));
        writeUtf8(root.resolve("tl/english/translations.vjava"), englishScript());
        TextureManager.writePng(root.resolve("assets/images/bg/bg_deck_map.png"),
                BG_WIDTH, BG_HEIGHT, renderMapBg());
        TextureManager.writePng(root.resolve("assets/images/bg/bg_card_shop.png"),
                BG_WIDTH, BG_HEIGHT, renderShopBg());
        TextureManager.writePng(root.resolve("assets/images/bg/bg_boss_arena.png"),
                BG_WIDTH, BG_HEIGHT, renderBossArenaBg());
        TextureManager.writePng(root.resolve("assets/images/ui/dialog_frame.png"),
                256, 96, renderDialogFrame(256, 96));
        writeAvatarSprite(root.resolve("assets/images/sprites/hero_avatar.png"), 0x58a6ff, 0xe6edf3);
        writeAvatarSprite(root.resolve("assets/images/sprites/enemy_avatar.png"), 0xf0883e, 0x30363d);
        writeAvatarSprite(root.resolve("assets/images/sprites/boss_avatar.png"), 0xd93838, 0xffd648);
        writeCardSprite(root.resolve("assets/images/sprites/card_panel.png"));
        writeTone(root.resolve("assets/audio/deck_theme.wav"), new double[] {196.0, 233.08, 293.66}, 1.2);
        writeTone(root.resolve("assets/audio/card_play.wav"), new double[] {440.0, 659.25}, 0.18);
        writeTone(root.resolve("assets/audio/victory.wav"), new double[] {523.25, 659.25, 783.99}, 0.45);
    }

    private static String mainScript() {
        return """
                // Datei: main.vjava (CARD_DECKBUILDER Starter-Template)
                :: Deckbuilder-Imports @->{
                    import de.swfdtf.tools.CardDeckbuilderStarter;
                }<<

                define herald = Character("Kartenchronist", color="#bc8cff")
                define merchant = Character("Kartenhändler", color="#d29922")
                define boss = Character("Karten-Golem", color="#f85149")

                default hero_hp = 30
                default gold = 50
                default deck_size = 18
                default encounter_index = 0
                default combats_won = 0
                default total_turns = 0
                default path_chosen = false
                default shop_visited = false
                default run_outcome = "ONGOING"
                default current_node = "ENCOUNTER_1"
                default conservation_ok = true
                default deck_state = ""
                default runs_completed = 0
                default runs_won = 0
                default runs_lost = 0
                default last_run_outcome = "ONGOING"
                default last_combats_won = 0
                default last_run_turns = 0
                default last_deck_size = 18
                default last_conservation_ok = true
                default shop_visits = 0

                image bg_deck_map = "assets/images/bg/bg_deck_map.png"
                image bg_card_shop = "assets/images/bg/bg_card_shop.png"
                image bg_boss_arena = "assets/images/bg/bg_boss_arena.png"
                image hero_avatar = "assets/images/sprites/hero_avatar.png"
                image enemy_avatar = "assets/images/sprites/enemy_avatar.png"
                image boss_avatar = "assets/images/sprites/boss_avatar.png"
                image card_panel = "assets/images/sprites/card_panel.png"

                label start:
                    scene bg_deck_map with dissolve(0.3)
                    play music "assets/audio/deck_theme.wav" loop
                    show hero_avatar
                    scale hero_avatar 0.14
                    move hero_avatar to 420 560
                    show enemy_avatar
                    scale enemy_avatar 0.14
                    move enemy_avatar to 1500 560
                    show card_panel
                    scale card_panel 0.14
                    move card_panel to 960 640
                    :: Neuen Deckbuilder-Lauf mit 18 Starter-Karten initialisieren @->{
                        int completed = state.getInt("runs_completed", 0);
                        CardDeckbuilderStarter.RunSession session =
                                new CardDeckbuilderStarter.RunSession(3038L + completed);
                        session.syncToStage(state, scene);
                    }<<
                    herald "Deckbuilder bereit: [deck_size] Starter-Karten, 3 Begegnungen, Pfadkarte, Shop und Boss."
                    jump map_hub

                label map_hub:
                    if run_outcome == "WON":
                        jump run_victory
                    elif run_outcome == "LOST":
                        jump run_defeat
                    elif encounter_index == 0:
                        menu:
                            "Begegnung 1 (Wachposten): Offensiv spielen" -> jump fight_aggressive
                            "Begegnung 1 (Wachposten): Defensiv spielen" -> jump fight_defensive
                    elif encounter_index == 1 && !path_chosen:
                        jump path_map
                    elif encounter_index == 1:
                        menu:
                            "Begegnung 2 (Plünderer): Ausgewogen spielen" -> jump fight_balanced
                            "Begegnung 2 (Plünderer): Defensiv spielen" -> jump fight_defensive
                    elif encounter_index == 2:
                        menu:
                            "Begegnung 3 (Klingenwächter): Offensiv spielen" -> jump fight_aggressive
                            "Begegnung 3 (Klingenwächter): Defensiv spielen" -> jump fight_defensive
                    else:
                        jump boss_encounter

                label path_map:
                    scene bg_deck_map with dissolve(0.2)
                    show hero_avatar
                    scale hero_avatar 0.14
                    move hero_avatar to 420 560
                    show card_panel
                    scale card_panel 0.14
                    move card_panel to 960 640
                    herald "Pfad-Auswahlkarte: Wähle den Weg über den Kartenshop oder die direkte Rastroute."
                    menu:
                        "Route West: Kartenshop besuchen" -> jump card_shop
                        "Route Ost: Direktpfad mit Rast (+5 HP)" -> jump rest_route

                label card_shop:
                    scene bg_card_shop with dissolve(0.2)
                    show hero_avatar
                    scale hero_avatar 0.14
                    move hero_avatar to 420 560
                    show card_panel
                    scale card_panel 0.14
                    move card_panel to 960 640
                    merchant "Willkommen im Kartenshop! Gold: [gold], Deck: [deck_size] Karten."
                    menu:
                        "Heavy Strike kaufen (9 Schaden, 25 Gold)" -> jump buy_heavy_strike
                        "Guard kaufen (8 Block, 25 Gold)" -> jump buy_guard
                        "Shop ohne Kauf verlassen" -> jump leave_shop

                label buy_heavy_strike:
                    :: Heavy Strike im Kartenshop kaufen @->{
                        CardDeckbuilderStarter.RunSession session =
                                CardDeckbuilderStarter.RunSession.fromState(state);
                        session.buyShopCard("heavy_strike", 25);
                        session.syncToStage(state, scene);
                    }<<
                    $ shop_visits = shop_visits + 1
                    play sound "assets/audio/card_play.wav"
                    merchant "Heavy Strike aufgenommen! Deckgröße jetzt [deck_size], Gold [gold]."
                    jump map_hub

                label buy_guard:
                    :: Guard im Kartenshop kaufen @->{
                        CardDeckbuilderStarter.RunSession session =
                                CardDeckbuilderStarter.RunSession.fromState(state);
                        session.buyShopCard("guard", 25);
                        session.syncToStage(state, scene);
                    }<<
                    $ shop_visits = shop_visits + 1
                    play sound "assets/audio/card_play.wav"
                    merchant "Guard aufgenommen! Deckgröße jetzt [deck_size], Gold [gold]."
                    jump map_hub

                label leave_shop:
                    :: Kartenshop ohne Kauf verlassen @->{
                        CardDeckbuilderStarter.RunSession session =
                                CardDeckbuilderStarter.RunSession.fromState(state);
                        session.leaveShop();
                        session.syncToStage(state, scene);
                    }<<
                    $ shop_visits = shop_visits + 1
                    merchant "Viel Erfolg auf dem weiteren Kartenpfad!"
                    jump map_hub

                label rest_route:
                    :: Rast auf der Ostroute @->{
                        CardDeckbuilderStarter.RunSession session =
                                CardDeckbuilderStarter.RunSession.fromState(state);
                        session.restAtCamp(5);
                        session.syncToStage(state, scene);
                    }<<
                    herald "Kurze Rast abgeschlossen. Lebenspunkte jetzt [hero_hp]."
                    jump map_hub

                label fight_aggressive:
                    :: Gegner-Begegnung offensiv über CardCombatEngine spielen @->{
                        CardDeckbuilderStarter.RunSession session =
                                CardDeckbuilderStarter.RunSession.fromState(state);
                        session.fightCurrentEncounter("AGGRESSIVE");
                        session.syncToStage(state, scene);
                    }<<
                    play sound "assets/audio/card_play.wav"
                    herald "Begegnung beendet: Siege [combats_won], HP [hero_hp], Züge [total_turns]."
                    jump map_hub

                label fight_defensive:
                    :: Gegner-Begegnung defensiv über CardCombatEngine spielen @->{
                        CardDeckbuilderStarter.RunSession session =
                                CardDeckbuilderStarter.RunSession.fromState(state);
                        session.fightCurrentEncounter("DEFENSIVE");
                        session.syncToStage(state, scene);
                    }<<
                    play sound "assets/audio/card_play.wav"
                    herald "Defensiver Kampf abgeschlossen: Siege [combats_won], HP [hero_hp], Züge [total_turns]."
                    jump map_hub

                label fight_balanced:
                    :: Gegner-Begegnung ausgewogen über CardCombatEngine spielen @->{
                        CardDeckbuilderStarter.RunSession session =
                                CardDeckbuilderStarter.RunSession.fromState(state);
                        session.fightCurrentEncounter("BALANCED");
                        session.syncToStage(state, scene);
                    }<<
                    play sound "assets/audio/card_play.wav"
                    herald "Ausgewogener Kampf abgeschlossen: Siege [combats_won], HP [hero_hp], Züge [total_turns]."
                    jump map_hub

                label boss_encounter:
                    scene bg_boss_arena with fade(0.3)
                    show hero_avatar
                    scale hero_avatar 0.14
                    move hero_avatar to 420 560
                    show boss_avatar
                    scale boss_avatar 0.18
                    move boss_avatar to 1500 520
                    boss "Der Karten-Golem versperrt den Gipfel! Dein Deck ([deck_size] Karten) wird geprüft."
                    menu:
                        "Bosskampf: Offensiv angreifen" -> jump boss_aggressive
                        "Bosskampf: Defensiv blocken" -> jump boss_defensive

                label boss_aggressive:
                    :: Bosskampf offensiv über CardCombatEngine spielen @->{
                        CardDeckbuilderStarter.RunSession session =
                                CardDeckbuilderStarter.RunSession.fromState(state);
                        session.fightCurrentEncounter("AGGRESSIVE");
                        session.syncToStage(state, scene);
                    }<<
                    play sound "assets/audio/card_play.wav"
                    jump map_hub

                label boss_defensive:
                    :: Bosskampf defensiv über CardCombatEngine spielen @->{
                        CardDeckbuilderStarter.RunSession session =
                                CardDeckbuilderStarter.RunSession.fromState(state);
                        session.fightCurrentEncounter("DEFENSIVE");
                        session.syncToStage(state, scene);
                    }<<
                    play sound "assets/audio/card_play.wav"
                    jump map_hub

                label run_victory:
                    $ runs_completed = runs_completed + 1
                    $ runs_won = runs_won + 1
                    $ last_run_outcome = "WON"
                    $ last_combats_won = combats_won
                    $ last_run_turns = total_turns
                    $ last_deck_size = deck_size
                    $ last_conservation_ok = conservation_ok
                    play sound "assets/audio/victory.wav"
                    herald "Run-Sieg! Alle [combats_won] Kämpfe in [total_turns] Zügen gewonnen (Deck: [deck_size])."
                    stop music fadeout 0.8
                    return

                label run_defeat:
                    $ runs_completed = runs_completed + 1
                    $ runs_lost = runs_lost + 1
                    $ last_run_outcome = "LOST"
                    $ last_combats_won = combats_won
                    $ last_run_turns = total_turns
                    $ last_deck_size = deck_size
                    $ last_conservation_ok = conservation_ok
                    herald "Niederlage nach [combats_won] Siegen und [total_turns] Zügen (Deck: [deck_size])."
                    stop music fadeout 0.8
                    return
                """;
    }

    private static String screensScript(String title) {
        return """
                // Datei: ui/screens.vjava (CARD_DECKBUILDER)
                screen deckbuilder_hud():
                    zorder 50
                    key "m" action "ShowMenu(\\"deck_map_screen\\")"
                    frame:
                        xalign 0.02
                        yalign 0.02
                        background "assets/images/ui/dialog_frame.png"
                        vbox:
                            spacing 6
                            text "%s" size 20
                            text "HP: [hero_hp] | Gold: [gold] | Deck: [deck_size]" size 16
                            text "Knoten: [current_node] | Siege: [combats_won]/4 | Züge: [total_turns]" size 15
                            textbutton "Pfadkarte (M)" action "ShowMenu(\\"deck_map_screen\\")"

                screen deck_map_screen():
                    modal true
                    zorder 420
                    frame:
                        xalign 0.5
                        yalign 0.5
                        background "assets/images/ui/dialog_frame.png"
                        vbox:
                            spacing 8
                            text "Pfad-Auswahlkarte" size 26
                            text "1: Wache -> Pfadwahl (Shop/Rast) -> 2: Plünderer -> 3: Wächter -> Boss" size 16
                            text "Aktuell: [current_node] | Siege: [combats_won]/4 | Deck: [deck_size]" size 18
                            textbutton "Schließen" action "Hide(\\"deck_map_screen\\")"
                """.formatted(title);
    }

    private static String englishScript() {
        return """
                // Datei: tl/english/translations.vjava (CARD_DECKBUILDER)
                translate english strings:
                    old "Deckbuilder bereit: [deck_size] Starter-Karten, 3 Begegnungen, Pfadkarte, Shop und Boss."
                    new "Deckbuilder ready: [deck_size] starter cards, 3 encounters, path map, shop, and boss."
                    old "Pfad-Auswahlkarte: Wähle den Weg über den Kartenshop oder die direkte Rastroute."
                    new "Path map: choose the route through the card shop or the direct camp route."
                    old "Willkommen im Kartenshop! Gold: [gold], Deck: [deck_size] Karten."
                    new "Welcome to the card shop! Gold: [gold], Deck: [deck_size] cards."
                    old "Heavy Strike aufgenommen! Deckgröße jetzt [deck_size], Gold [gold]."
                    new "Heavy Strike added! Deck size is now [deck_size], gold [gold]."
                    old "Guard aufgenommen! Deckgröße jetzt [deck_size], Gold [gold]."
                    new "Guard added! Deck size is now [deck_size], gold [gold]."
                    old "Viel Erfolg auf dem weiteren Kartenpfad!"
                    new "Good luck on the rest of the map path!"
                    old "Kurze Rast abgeschlossen. Lebenspunkte jetzt [hero_hp]."
                    new "Short rest completed. Hit points now [hero_hp]."
                    old "Begegnung beendet: Siege [combats_won], HP [hero_hp], Züge [total_turns]."
                    new "Encounter ended: wins [combats_won], HP [hero_hp], turns [total_turns]."
                    old "Defensiver Kampf abgeschlossen: Siege [combats_won], HP [hero_hp], Züge [total_turns]."
                    new "Defensive combat done: wins [combats_won], HP [hero_hp], turns [total_turns]."
                    old "Ausgewogener Kampf abgeschlossen: Siege [combats_won], HP [hero_hp], Züge [total_turns]."
                    new "Balanced combat done: wins [combats_won], HP [hero_hp], turns [total_turns]."
                    old "Der Karten-Golem versperrt den Gipfel! Dein Deck ([deck_size] Karten) wird geprüft."
                    new "The Card Golem blocks the summit! Your deck ([deck_size] cards) will be tested."
                    old "Run-Sieg! Alle [combats_won] Kämpfe in [total_turns] Zügen gewonnen (Deck: [deck_size])."
                    new "Run victory! Won all [combats_won] combats in [total_turns] turns (deck: [deck_size])."
                    old "Niederlage nach [combats_won] Siegen und [total_turns] Zügen (Deck: [deck_size])."
                    new "Defeat after [combats_won] wins and [total_turns] turns (deck: [deck_size])."
                """;
    }

    private static byte[] renderMapBg() {
        byte[] rgba = new byte[BG_WIDTH * BG_HEIGHT * 4];
        int[][] nodes = {{90, 180}, {210, 115}, {210, 245}, {340, 180}, {460, 180}, {565, 180}};
        int[] nodeColors = {0x58a6ff, 0xd29922, 0x3fb950, 0xf0883e, 0xf0883e, 0xd93838};
        for (int y = 0; y < BG_HEIGHT; y++) {
            for (int x = 0; x < BG_WIDTH; x++) {
                boolean border = x < 14 || y < 14 || x >= BG_WIDTH - 14 || y >= BG_HEIGHT - 14;
                boolean pathLine = Math.abs(y - 180) <= 2 && x >= 90 && x <= 565;
                int rgb = border ? 0x3b2c1e : pathLine ? 0x6e543b : ((x * 7 + y * 11) % 23 == 0 ? 0x262030 : 0x1e1a28);
                for (int i = 0; i < nodes.length; i++) {
                    int dx = x - nodes[i][0];
                    int dy = y - nodes[i][1];
                    if (dx * dx + dy * dy <= 22 * 22) {
                        rgb = dx * dx + dy * dy <= 14 * 14 ? nodeColors[i] : 0xe6edf3;
                    }
                }
                putPixel(rgba, BG_WIDTH, x, y, rgb, 255);
            }
        }
        return rgba;
    }

    private static byte[] renderShopBg() {
        byte[] rgba = new byte[BG_WIDTH * BG_HEIGHT * 4];
        for (int y = 0; y < BG_HEIGHT; y++) {
            for (int x = 0; x < BG_WIDTH; x++) {
                boolean table = y >= 220;
                boolean cardSlot = y >= 90 && y <= 185 && ((x >= 130 && x <= 230) || (x >= 410 && x <= 510));
                int rgb = table ? ((x / 20 & 1) == 0 ? 0x4d3424 : 0x422c1e)
                        : cardSlot ? 0x2e2942 : 0x1f1926;
                putPixel(rgba, BG_WIDTH, x, y, rgb, 255);
            }
        }
        return rgba;
    }

    private static byte[] renderBossArenaBg() {
        byte[] rgba = new byte[BG_WIDTH * BG_HEIGHT * 4];
        for (int y = 0; y < BG_HEIGHT; y++) {
            float t = y / (float) BG_HEIGHT;
            int base = ((int) (42 + 24 * t) << 16) | ((int) (12 + 8 * t) << 8) | (int) (24 + 18 * t);
            for (int x = 0; x < BG_WIDTH; x++) {
                boolean floor = y >= 265;
                int rgb = floor ? (((x / 32) & 1) == 0 ? 0x3b2430 : 0x2c1b24) : base;
                putPixel(rgba, BG_WIDTH, x, y, rgb, 255);
            }
        }
        return rgba;
    }

    private static void writeAvatarSprite(Path file, int fillRgb, int accentRgb) {
        byte[] rgba = new byte[SPRITE_SIZE * SPRITE_SIZE * 4];
        int cx = SPRITE_SIZE / 2;
        int cy = SPRITE_SIZE / 2;
        int r = SPRITE_SIZE / 2 - 4;
        for (int y = 0; y < SPRITE_SIZE; y++) {
            for (int x = 0; x < SPRITE_SIZE; x++) {
                int dx = x - cx;
                int dy = y - cy;
                int d2 = dx * dx + dy * dy;
                if (d2 <= r * r) {
                    putPixel(rgba, SPRITE_SIZE, x, y, d2 <= (r / 2) * (r / 2) ? accentRgb : fillRgb, 255);
                }
            }
        }
        TextureManager.writePng(file, SPRITE_SIZE, SPRITE_SIZE, rgba);
    }

    private static void writeCardSprite(Path file) {
        byte[] rgba = new byte[SPRITE_SIZE * SPRITE_SIZE * 4];
        for (int y = 4; y < SPRITE_SIZE - 4; y++) {
            for (int x = 12; x < SPRITE_SIZE - 12; x++) {
                boolean border = x < 16 || x >= SPRITE_SIZE - 16 || y < 8 || y >= SPRITE_SIZE - 8;
                boolean gem = Math.abs(x - SPRITE_SIZE / 2) + Math.abs(y - SPRITE_SIZE / 2) < 10;
                putPixel(rgba, SPRITE_SIZE, x, y, border ? 0xd29922 : gem ? 0xbc8cff : 0x222638, 255);
            }
        }
        TextureManager.writePng(file, SPRITE_SIZE, SPRITE_SIZE, rgba);
    }

    private static byte[] renderDialogFrame(int w, int h) {
        byte[] rgba = new byte[w * h * 4];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                boolean border = x < 2 || y < 2 || x >= w - 2 || y >= h - 2;
                putPixel(rgba, w, x, y, border ? 0xbc8cff : 0x161424, border ? 245 : 225);
            }
        }
        return rgba;
    }

    private static void putPixel(byte[] rgba, int width, int x, int y, int rgb, int a) {
        int idx = (y * width + x) * 4;
        rgba[idx] = (byte) ((rgb >> 16) & 0xFF);
        rgba[idx + 1] = (byte) ((rgb >> 8) & 0xFF);
        rgba[idx + 2] = (byte) (rgb & 0xFF);
        rgba[idx + 3] = (byte) a;
    }

    private static void writeTone(Path file, double[] freqs, double seconds) throws IOException {
        AudioDecoder.DecodedAudio audio = AudioDecoder.synthesizeChord(freqs, seconds, AUDIO_RATE, 0.24f);
        Files.createDirectories(file.getParent());
        Files.write(file, AudioDecoder.encodeWav(audio.pcm16(), audio.channels(), audio.sampleRate()));
    }

    private static void writeUtf8(Path file, String content) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    private record CombatResult(Outcome outcome, int turns, int heroHp) {
    }

    private static CombatResult fight(List<Card> deck, int heroHp, int enemyHp, int enemyAttack, long seed) {
        CardCombatEngine engine = new CardCombatEngine(deck, heroHp, enemyHp, seed, effect -> { });
        int turns = 0;
        while (engine.outcome() == Outcome.ONGOING) {
            if (turns >= MAX_TURNS_PER_COMBAT) {
                throw new IllegalStateException("Zugobergrenze überschritten: " + MAX_TURNS_PER_COMBAT);
            }
            playAll(engine);
            engine.endTurn(enemyAttack, null);
            turns++;
        }
        return new CombatResult(engine.outcome(), turns, engine.hp(Side.PLAYER));
    }

    private static void playAll(CardCombatEngine engine) {
        boolean played = true;
        while (played && engine.outcome() == Outcome.ONGOING) {
            played = false;
            for (int index = 0; index < engine.count(CardCombatEngine.Pile.HAND); index++) {
                if (engine.play(index)) {
                    played = true;
                    break;
                }
            }
        }
    }

    private static Card strike() {
        return new Card("strike", 1, false, List.of(new Damage(6)));
    }

    private static Card defend() {
        return new Card("defend", 1, false, List.of(new Apply(Side.PLAYER, Status.BLOCK, 5)));
    }
}
