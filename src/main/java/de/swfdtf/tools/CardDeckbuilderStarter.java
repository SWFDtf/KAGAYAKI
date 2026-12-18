package de.swfdtf.tools;

import de.swfdtf.gameplay.CardCombatEngine;
import de.swfdtf.gameplay.CardCombatEngine.Apply;
import de.swfdtf.gameplay.CardCombatEngine.Card;
import de.swfdtf.gameplay.CardCombatEngine.Damage;
import de.swfdtf.gameplay.CardCombatEngine.Draw;
import de.swfdtf.gameplay.CardCombatEngine.Outcome;
import de.swfdtf.gameplay.CardCombatEngine.Side;
import de.swfdtf.gameplay.CardCombatEngine.Status;
import de.swfdtf.gameplay.SeededRandom;

import java.util.ArrayList;
import java.util.List;

/**
 * Spielkern des Starter-Templates {@code CARD_DECKBUILDER} ({@code #3038}): 18 Starter-Karten, ein Lauf aus drei
 * Gegner-Begegnungen, einer Pfad-Auswahl (Kampf oder Kartenshop) und einem Bosskampf. Jeder Kampf läuft über
 * {@link CardCombatEngine}; ein Zug ist nach {@link #MAX_TURNS_PER_COMBAT} Zügen zwangsweise beendet.
 */
public final class CardDeckbuilderStarter {

    /** Obergrenze der Züge je Kampf; verhindert hängende Züge. */
    public static final int MAX_TURNS_PER_COMBAT = 50;

    /** Startlebenspunkte des Helden über den ganzen Lauf. */
    public static final int START_HP = 30;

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
