package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Deckbuilder-Kampf mit vier Kartenzonen und geordneter Effekt-Pipeline ({@code #3039}).
 *
 * <p>Invariante nach jedem Effekt: {@code draw + hand + discard + exhaust == deckSize}. Eine gespielte Karte
 * bleibt während ihrer Effekte in der Hand (und ist von Hand-Effekten ausgenommen) und wandert danach ab.
 * Erzeugte Karten erhöhen {@code deckSize} ausdrücklich. Schaden: bei {@code WEAK} des Angreifers × 3/4, dann
 * bei {@code VULNERABLE} des Ziels × 3/2 (abgerundet), zuerst gegen {@code BLOCK}. {@code POISON} wirkt zu
 * Zugbeginn am Block vorbei und sinkt um 1. {@code WEAK}/{@code VULNERABLE} sinken am Rundenende; vom Gegner
 * gerade erst auf den Spieler gelegte Stapel erst eine Runde später.</p>
 */
public final class CardCombatEngine {

    /** Energie je Spielerzug. */
    public static final int ENERGY_PER_TURN = 3;
    /** Karten je Zugbeginn. */
    public static final int DRAW_PER_TURN = 5;
    /** Größte Handgröße. */
    public static final int HAND_LIMIT = 10;

    /** Status-Effekte. */
    public enum Status {
        /** Fängt Schaden ab, verfällt zum eigenen Zugbeginn. */
        BLOCK,
        /** Erlittener Schaden × 3/2. */
        VULNERABLE,
        /** Ausgeteilter Schaden × 3/4. */
        WEAK,
        /** Schaden zu Zugbeginn. */
        POISON,
        /** Erhöht ausgeteilten Angriffsschaden additiv um die Stapelanzahl. */
        STRENGTH
    }

    /** Kampfseite. */
    public enum Side {
        /** Spieler. */
        PLAYER,
        /** Gegner. */
        ENEMY
    }

    /** Kartenzone. */
    public enum Pile {
        /** Nachziehstapel. */
        DRAW,
        /** Hand. */
        HAND,
        /** Ablage. */
        DISCARD,
        /** Aus dem Spiel. */
        EXHAUST
    }

    /** Ausgang. */
    public enum Outcome {
        /** Läuft. */
        ONGOING,
        /** Gegner besiegt. */
        WON,
        /** Spieler besiegt. */
        LOST
    }

    /** Karteneffekt. */
    public sealed interface Effect {
    }

    /**
     * Angriff.
     *
     * @param amount Grundschaden
     */
    public record Damage(int amount) implements Effect {
    }

    /**
     * Status auf eine Seite legen.
     *
     * @param side   Ziel
     * @param status Status
     * @param stacks Stapel
     */
    public record Apply(Side side, Status status, int stacks) implements Effect {
    }

    /**
     * Karten ziehen.
     *
     * @param count Anzahl
     */
    public record Draw(int count) implements Effect {
    }

    /**
     * Zufällige Handkarten ablegen.
     *
     * @param count Anzahl
     */
    public record Discard(int count) implements Effect {
    }

    /**
     * Zufällige Handkarten aus dem Spiel entfernen.
     *
     * @param count Anzahl
     */
    public record Exhaust(int count) implements Effect {
    }

    /**
     * Neue Karte in die Ablage erzeugen.
     *
     * @param card Karte
     */
    public record Create(Card card) implements Effect {
    }

    /**
     * Kartendefinition.
     *
     * @param id       ID
     * @param cost     Energiekosten
     * @param exhausts wird nach dem Spielen entfernt
     * @param effects  Effekte in Reihenfolge
     */
    public record Card(String id, int cost, boolean exhausts, List<Effect> effects) {
        /** Kopiert die Effekte. */
        public Card {
            Objects.requireNonNull(id, "id");
            if (cost < 0) {
                throw new IllegalArgumentException("cost < 0");
            }
            effects = List.copyOf(effects);
        }
    }

    private record Instance(int serial, Card card) {
    }

    private final SeededRandom random;
    private final Consumer<Effect> afterEffect;
    private final Map<Pile, List<Instance>> piles = new EnumMap<>(Pile.class);
    private final Map<Side, Map<Status, Integer>> statuses = new EnumMap<>(Side.class);
    private final Map<Side, Integer> hp = new EnumMap<>(Side.class);
    private final Set<Status> fresh = EnumSet.noneOf(Status.class);
    private Runnable onShuffle = () -> { };
    private int deckSize;
    private int serial;
    private int energy;

    /**
     * Startet einen Kampf und den ersten Spielerzug.
     *
     * @param deck        Deck (nicht leer)
     * @param playerHp    Lebenspunkte Spieler
     * @param enemyHp     Lebenspunkte Gegner
     * @param seed        Zufallsseed
     * @param afterEffect wird nach jedem angewandten Karteneffekt aufgerufen
     */
    public CardCombatEngine(List<Card> deck, int playerHp, int enemyHp, long seed, Consumer<Effect> afterEffect) {
        if (deck.isEmpty() || playerHp < 1 || enemyHp < 1) {
            throw new IllegalArgumentException("Deck und Lebenspunkte müssen positiv sein");
        }
        this.random = new SeededRandom(seed);
        this.afterEffect = Objects.requireNonNull(afterEffect, "afterEffect");
        for (Pile pile : Pile.values()) {
            piles.put(pile, new ArrayList<>());
        }
        for (Side side : Side.values()) {
            statuses.put(side, new EnumMap<>(Status.class));
        }
        hp.put(Side.PLAYER, playerHp);
        hp.put(Side.ENEMY, enemyHp);
        for (Card card : deck) {
            piles.get(Pile.DRAW).add(new Instance(serial++, card));
        }
        deckSize = deck.size();
        shuffle(piles.get(Pile.DRAW));
        startPlayerTurn();
    }

    /**
     * Spielt eine Handkarte.
     *
     * @param handIndex Position in der Hand
     * @return {@code false}, wenn Energie fehlt oder der Kampf vorbei ist
     */
    public boolean play(int handIndex) {
        Instance played = piles.get(Pile.HAND).get(handIndex);
        if (outcome() != Outcome.ONGOING || played.card().cost() > energy) {
            return false;
        }
        energy -= played.card().cost();
        for (Effect effect : played.card().effects()) {
            resolve(effect, played);
            afterEffect.accept(effect);
            if (outcome() != Outcome.ONGOING) {
                break;
            }
        }
        piles.get(Pile.HAND).remove(played);
        piles.get(played.card().exhausts() ? Pile.EXHAUST : Pile.DISCARD).add(played);
        return true;
    }

    /**
     * Beendet den Spielerzug: Hand ablegen, Gegnerzug (Block verfällt, Gift, Angriff, Statuswirkung),
     * Rundenende, neuer Spielerzug.
     *
     * @param enemyAttack Grundschaden des Gegnerangriffs ({@code >= 0})
     * @param enemyDebuff Status, den der Gegner auf den Spieler legt, oder {@code null}
     */
    public void endTurn(int enemyAttack, Apply enemyDebuff) {
        if (outcome() != Outcome.ONGOING) {
            return;
        }
        piles.get(Pile.DISCARD).addAll(piles.get(Pile.HAND));
        piles.get(Pile.HAND).clear();

        statuses.get(Side.ENEMY).remove(Status.BLOCK);
        poison(Side.ENEMY);
        if (outcome() != Outcome.ONGOING) {
            return;
        }
        if (enemyAttack > 0) {
            attack(Side.ENEMY, Side.PLAYER, enemyAttack);
        }
        if (enemyDebuff != null) {
            add(enemyDebuff.side(), enemyDebuff.status(), enemyDebuff.stacks());
            if (enemyDebuff.side() == Side.PLAYER) {
                fresh.add(enemyDebuff.status());
            }
        }
        if (outcome() != Outcome.ONGOING) {
            return;
        }
        for (Side side : Side.values()) {
            for (Status status : new Status[] {Status.VULNERABLE, Status.WEAK}) {
                if (side != Side.PLAYER || !fresh.contains(status)) {
                    statuses.get(side).computeIfPresent(status, (k, v) -> v > 1 ? v - 1 : null);
                }
            }
        }
        fresh.clear();
        startPlayerTurn();
    }

    /**
     * Anzahl Karten in einer Zone.
     *
     * @param pile Zone
     * @return Anzahl
     */
    public int count(Pile pile) {
        return piles.get(pile).size();
    }

    /**
     * Karten einer Zone.
     *
     * @param pile Zone
     * @return Karten in Reihenfolge
     */
    public List<Card> cards(Pile pile) {
        return piles.get(pile).stream().map(Instance::card).toList();
    }

    /**
     * Gesamtzahl der Karten im Kampf.
     *
     * @return Deckgröße
     */
    public int deckSize() {
        return deckSize;
    }

    /**
     * Verfügbare Energie.
     *
     * @return Energie
     */
    public int energy() {
        return energy;
    }

    /**
     * Lebenspunkte.
     *
     * @param side Seite
     * @return Lebenspunkte
     */
    public int hp(Side side) {
        return hp.get(side);
    }

    /**
     * Status-Stapel.
     *
     * @param side   Seite
     * @param status Status
     * @return Stapel
     */
    public int stacks(Side side, Status status) {
        return statuses.get(side).getOrDefault(status, 0);
    }

    /**
     * Registriert einen Rückruf, der bei jedem Mischen des Ablagestapels in den Nachziehstapel ausgelöst wird
     * (z. B. für {@link RelicEventBus.Hook#ON_SHUFFLE}).
     *
     * @param listener Rückruf (oder {@code null} zum Zurücksetzen)
     */
    public void setOnShuffle(Runnable listener) {
        this.onShuffle = listener != null ? listener : () -> { };
    }

    /**
     * Ändert einen Statuseffekt auf einer Kampfseite unmittelbar (z. B. für Relikte oder Gegner-Buffs).
     *
     * @param side   Zielseite
     * @param status Statuseffekt
     * @param delta  Stapeländerung (kann negativ sein; {@code <= 0} entfernt den Status)
     */
    public void applyStatus(Side side, Status status, int delta) {
        Objects.requireNonNull(side, "side");
        Objects.requireNonNull(status, "status");
        if (delta != 0) {
            add(side, status, delta);
        }
    }

    /**
     * Ausgang des Kampfs.
     *
     * @return Ausgang
     */
    public Outcome outcome() {
        if (hp.get(Side.PLAYER) <= 0) {
            return Outcome.LOST;
        }
        return hp.get(Side.ENEMY) <= 0 ? Outcome.WON : Outcome.ONGOING;
    }

    private void startPlayerTurn() {
        statuses.get(Side.PLAYER).remove(Status.BLOCK);
        energy = ENERGY_PER_TURN;
        poison(Side.PLAYER);
        if (outcome() == Outcome.ONGOING) {
            draw(DRAW_PER_TURN);
        }
    }

    private void resolve(Effect effect, Instance source) {
        switch (effect) {
            case Damage d -> attack(Side.PLAYER, Side.ENEMY, d.amount());
            case Apply a -> add(a.side(), a.status(), a.stacks());
            case Draw d -> draw(d.count());
            case Discard d -> move(d.count(), Pile.DISCARD, source);
            case Exhaust e -> move(e.count(), Pile.EXHAUST, source);
            case Create c -> {
                piles.get(Pile.DISCARD).add(new Instance(serial++, c.card()));
                deckSize++;
            }
        }
    }

    private void attack(Side from, Side to, int base) {
        long damage = Math.max(0L, (long) base + stacks(from, Status.STRENGTH));
        if (stacks(from, Status.WEAK) > 0) {
            damage = damage * 3 / 4;
        }
        if (stacks(to, Status.VULNERABLE) > 0) {
            damage = damage * 3 / 2;
        }
        int blocked = (int) Math.min(stacks(to, Status.BLOCK), damage);
        if (blocked > 0) {
            add(to, Status.BLOCK, -blocked);
        }
        hp.put(to, (int) Math.max(0, hp.get(to) - (damage - blocked)));
    }

    private void poison(Side side) {
        int stacks = stacks(side, Status.POISON);
        if (stacks > 0) {
            hp.put(side, Math.max(0, hp.get(side) - stacks));
            add(side, Status.POISON, -1);
        }
    }

    private void add(Side side, Status status, int delta) {
        statuses.get(side).merge(status, delta, (a, b) -> a + b > 0 ? a + b : null);
    }

    private void draw(int count) {
        List<Instance> drawPile = piles.get(Pile.DRAW);
        List<Instance> hand = piles.get(Pile.HAND);
        for (int i = 0; i < count && hand.size() < HAND_LIMIT; i++) {
            if (drawPile.isEmpty()) {
                if (piles.get(Pile.DISCARD).isEmpty()) {
                    return;
                }
                drawPile.addAll(piles.get(Pile.DISCARD));
                piles.get(Pile.DISCARD).clear();
                shuffle(drawPile);
                onShuffle.run();
            }
            hand.add(drawPile.remove(drawPile.size() - 1));
        }
    }

    private void move(int count, Pile target, Instance source) {
        List<Instance> candidates = new ArrayList<>(piles.get(Pile.HAND));
        candidates.remove(source);
        for (int i = 0; i < count && !candidates.isEmpty(); i++) {
            Instance card = candidates.remove(random.nextInt(candidates.size()));
            piles.get(Pile.HAND).remove(card);
            piles.get(target).add(card);
        }
    }

    private void shuffle(List<Instance> cards) {
        for (int i = cards.size() - 1; i > 0; i--) {
            Collections.swap(cards, i, random.nextInt(i + 1));
        }
    }
}
