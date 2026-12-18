package de.swfdtf.tools;

import de.swfdtf.gameplay.EvidenceBoardGraph;
import de.swfdtf.gameplay.EvidenceBoardGraph.Claim;
import de.swfdtf.state.SimpleStateStore;

import java.util.ArrayList;
import java.util.List;

/**
 * Spielkern des Starter-Templates {@code DETECTIVE_BOARD} ({@code #3032}): ein Kriminalfall mit zehn sammelbaren
 * Beweisstücken, drei Verhörszenen (Aussagen mit Alibi) und einer Pinnwand, auf der Beweise gegen Aussagen geprüft
 * werden. Die Widerspruchsprüfung läuft über {@link EvidenceBoardGraph}.
 *
 * <p>Genau ein Beweisstück widerlegt das Alibi des Täters. Die übrigen Beweise stützen die Alibis oder betreffen
 * andere Merkmale. Der Bot prüft nur Paare aus Beweis und Aussage, die sich tatsächlich widersprechen, und klagt
 * danach die einzige widerlegte Person an.</p>
 */
public final class DetectiveBoardStarter {

    /** Anzahl sammelbarer Beweisstücke. */
    public static final int EVIDENCE_COUNT = 10;
    /** Glaubwürdigkeitsabzug für eine fehlgeschlagene Pinnwand-Prüfung. */
    public static final int PENALTY = 5;
    /** Name des Täters. */
    public static final String CULPRIT = "butler";
    /** Bezeichnung des Endes bei überführtem Täter. */
    public static final String ENDING_CONVICTION = "conviction";

    private static final long FROM = 10;
    private static final long TO = 20;
    private static final List<String> SUSPECTS = List.of("gardener", "butler", "cook");
    private static final List<String> ALIBIS = List.of("garden", "pantry", "kitchen");

    /**
     * Ergebnis der Ermittlung.
     *
     * @param accused      angeklagte Person oder {@code null}
     * @param solved       {@code true}, wenn der Täter überführt wurde
     * @param ending       Ending-Bezeichnung ({@link #ENDING_CONVICTION} oder {@code "open"})
     * @param presented    geprüfte Beweis-Aussage-Paare (nur echte Widersprüche)
     * @param credibility  Glaubwürdigkeit am Ende
     * @param labels       ausgelöste Hinweis-Labels in Reihenfolge
     */
    public record Result(String accused, boolean solved, String ending, int presented, int credibility,
                         List<String> labels) {

        /** Kopiert die Labelliste unveränderlich. */
        public Result {
            labels = List.copyOf(labels);
        }
    }

    /** Erzeugt den Spielkern. */
    public DetectiveBoardStarter() {
    }

    /**
     * Liefert die Ids der zehn sammelbaren Beweisstücke.
     *
     * @return Beweis-Ids in fester Reihenfolge
     */
    public List<String> evidenceIds() {
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < EVIDENCE_COUNT; i++) {
            ids.add("clue" + i);
        }
        return ids;
    }

    /**
     * Löst den Fall: prüft jede Aussage gegen jedes Beweisstück, das ihr widerspricht, und klagt die einzige
     * widerlegte Person an.
     *
     * @return Ergebnis der Ermittlung
     */
    public Result solve() {
        List<String> labels = new ArrayList<>();
        SimpleStateStore store = new SimpleStateStore();
        EvidenceBoardGraph board = new EvidenceBoardGraph(store, labels::add, PENALTY);
        defineCase(board);

        int presented = 0;
        for (String suspect : SUSPECTS) {
            for (String clue : evidenceIds()) {
                if (!board.isRefuted(suspect) && board.contradicts(clue, suspect)) {
                    board.presentEvidence(suspect, clue);
                    presented++;
                }
            }
        }

        List<String> refuted = new ArrayList<>();
        for (String suspect : SUSPECTS) {
            if (board.isRefuted(suspect)) {
                refuted.add(suspect);
            }
        }
        String accused = refuted.size() == 1 ? refuted.get(0) : null;
        boolean solved = CULPRIT.equals(accused);
        return new Result(accused, solved, solved ? ENDING_CONVICTION : "open", presented, board.credibility(),
                labels);
    }

    private void defineCase(EvidenceBoardGraph board) {
        for (int i = 0; i < SUSPECTS.size(); i++) {
            board.addStatement(SUSPECTS.get(i), "refuted_" + SUSPECTS.get(i),
                    new Claim(SUSPECTS.get(i), "location", ALIBIS.get(i), FROM, TO));
        }
        for (int i = 0; i < EVIDENCE_COUNT; i++) {
            board.addEvidence("clue" + i, evidenceClaim(i));
        }
    }

    private static Claim evidenceClaim(int index) {
        return switch (index) {
            case 0 -> new Claim("gardener", "location", "garden", FROM, TO);
            case 1 -> new Claim("cook", "location", "kitchen", FROM, TO);
            case 2 -> new Claim(CULPRIT, "location", "library", FROM, TO);
            default -> new Claim(SUSPECTS.get(index % SUSPECTS.size()), "item", "item" + index, FROM, TO);
        };
    }
}
