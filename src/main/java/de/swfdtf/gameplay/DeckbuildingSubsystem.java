package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeSet;

/**
 * Deckbuilding-Modul ({@code #3024}, DSL-Modul {@code cards}): Nachziehstapel, Hand und Ablage mit
 * deterministischem Mischen (Fisher-Yates über {@link SeededRandom}) und Energie pro Zug. Befehle:
 * {@code play <karte>}, {@code end_turn}, {@code add <karte>} (Karte in die Ablage, z. B. als Belohnung).
 * Karten wirken auf einen Trainingsgegner; fällt dessen HP auf 0, erscheint ein neuer mit mehr HP.
 */
public final class DeckbuildingSubsystem extends AbstractGenreSubsystem {

    /** Kartenkatalog: Name → {Kosten, Schaden, Block, Ziehen}. */
    public static final Map<String, int[]> CARDS = Map.of(
            "strike", new int[] {1, 6, 0, 0},
            "defend", new int[] {1, 0, 5, 0},
            "bash", new int[] {2, 10, 0, 0},
            "insight", new int[] {0, 0, 0, 2});
    private static final int HAND_SIZE = 5;
    private static final int ENERGY = 3;

    private final List<String> drawPile = new ArrayList<>();
    private final List<String> hand = new ArrayList<>();
    private final List<String> discard = new ArrayList<>();
    private int energy;
    private int block;
    private int enemyHp;
    private int enemyLevel;
    private int turn;

    /** Erzeugt das Modul. */
    public DeckbuildingSubsystem() {
        super("deckbuilding", "cards");
    }

    @Override
    protected void onInitialize() {
        drawPile.clear();
        hand.clear();
        discard.clear();
        for (int i = 0; i < 4; i++) {
            drawPile.add("strike");
            drawPile.add("defend");
        }
        drawPile.add("bash");
        drawPile.add("insight");
        shuffle(drawPile);
        enemyLevel = 1;
        enemyHp = 30;
        turn = 1;
        startTurn();
    }

    @Override
    protected void onTick() {
        // Deckbuilding ist rein befehlsgesteuert; Ticks zählen nur die Bedenkzeit.
    }

    @Override
    protected String onExecute(String command, List<String> args) {
        switch (command) {
            case "play" -> {
                String card = stringArg(args, 0);
                int[] stats = CARDS.get(card);
                if (stats == null || !hand.contains(card)) {
                    return "rejected:not_in_hand";
                }
                if (stats[0] > energy) {
                    return "rejected:no_energy";
                }
                energy -= stats[0];
                hand.remove(card);
                discard.add(card);
                block += stats[2];
                draw(stats[3]);
                enemyHp -= stats[1];
                if (enemyHp <= 0) {
                    enemyLevel++;
                    enemyHp = 30 + 10 * (enemyLevel - 1);
                }
                return "ok";
            }
            case "end_turn" -> {
                discard.addAll(hand);
                hand.clear();
                turn++;
                startTurn();
                return "ok";
            }
            case "add" -> {
                String card = stringArg(args, 0);
                if (!CARDS.containsKey(card)) {
                    return "rejected:unknown_card";
                }
                discard.add(card);
                return "ok";
            }
            default -> throw new IllegalArgumentException("Unbekannter cards-Befehl: " + command);
        }
    }

    @Override
    protected List<List<String>> onSuggest() {
        List<List<String>> out = new ArrayList<>();
        for (String card : new TreeSet<>(hand)) {
            if (CARDS.get(card)[0] <= energy) {
                out.add(List.of("play", card));
            }
        }
        out.add(List.of("end_turn"));
        return out;
    }

    @Override
    protected void writeSnapshot(SortedMap<String, String> out) {
        out.put("draw", String.join(",", drawPile));
        out.put("hand", String.join(",", hand));
        out.put("discard", String.join(",", discard));
        out.put("energy", Integer.toString(energy));
        out.put("block", Integer.toString(block));
        out.put("enemy", enemyLevel + ":" + enemyHp);
        out.put("turn", Integer.toString(turn));
    }

    /**
     * Liefert die aktuelle Hand.
     *
     * @return unveränderliche Kopie der Hand
     */
    public List<String> hand() {
        return List.copyOf(hand);
    }

    /**
     * Liefert die Gesamtzahl der Karten (Stapel + Hand + Ablage).
     *
     * @return Kartenanzahl
     */
    public int deckSize() {
        return drawPile.size() + hand.size() + discard.size();
    }

    private void startTurn() {
        energy = ENERGY;
        block = 0;
        draw(HAND_SIZE);
    }

    private void draw(int count) {
        for (int i = 0; i < count; i++) {
            if (drawPile.isEmpty()) {
                if (discard.isEmpty()) {
                    return;
                }
                drawPile.addAll(discard);
                discard.clear();
                shuffle(drawPile);
            }
            hand.add(drawPile.remove(drawPile.size() - 1));
        }
    }

    private void shuffle(List<String> cards) {
        for (int i = cards.size() - 1; i > 0; i--) {
            int j = random().nextInt(i + 1);
            String tmp = cards.get(i);
            cards.set(i, cards.get(j));
            cards.set(j, tmp);
        }
    }
}
