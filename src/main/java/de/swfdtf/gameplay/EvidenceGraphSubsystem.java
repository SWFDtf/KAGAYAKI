package de.swfdtf.gameplay;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Evidence-Graph-Modul ({@code #3024}, DSL-Modul {@code evidence}) für Detektiv-Vorlagen: gesammelte Hinweise
 * werden zu einem ungerichteten Graphen verknüpft; eine Anklage ist nur korrekt, wenn der Tatort-Hinweis über
 * gültige Verknüpfungen mit dem Motiv des Verdächtigen verbunden ist. Befehle: {@code collect <hinweis>},
 * {@code link <a> <b>} (nur erlaubte Kanten), {@code accuse <verdächtiger>}, {@code reset}.
 */
public final class EvidenceGraphSubsystem extends AbstractGenreSubsystem {

    /** Zustand der Ermittlung. */
    public enum Verdict {
        /** Ermittlung läuft. */
        INVESTIGATING,
        /** Richtiger Täter überführt. */
        SOLVED,
        /** Falsche Anklage. */
        WRONG_ACCUSATION
    }

    /** Erlaubte (logisch zusammenhängende) Kanten. */
    private static final Set<String> VALID_LINKS = Set.of(
            "crime_scene|footprint", "footprint|boots", "boots|gardener",
            "crime_scene|letter", "letter|debt", "debt|butler", "crime_scene|poison");
    /** Verdächtige → Motiv-Knoten. */
    private static final Map<String, String> MOTIVES = Map.of("gardener", "gardener", "butler", "butler");
    private static final List<String> CLUES = List.of(
            "boots", "butler", "crime_scene", "debt", "footprint", "gardener", "letter", "poison");

    private final Set<String> collected = new TreeSet<>();
    private final Map<String, Set<String>> edges = new TreeMap<>();
    private String culprit;
    private Verdict verdict;
    private int wrongAccusations;

    /** Erzeugt das Modul. */
    public EvidenceGraphSubsystem() {
        super("evidence_graph", "evidence");
    }

    @Override
    protected void onInitialize() {
        collected.clear();
        edges.clear();
        culprit = random().nextInt(2) == 0 ? "gardener" : "butler";
        verdict = Verdict.INVESTIGATING;
    }

    @Override
    protected void onTick() {
        // Ermittlung ist rein befehlsgesteuert.
    }

    @Override
    protected String onExecute(String command, List<String> args) {
        switch (command) {
            case "collect" -> {
                String clue = stringArg(args, 0);
                if (!CLUES.contains(clue)) {
                    return "rejected:unknown_clue";
                }
                return collected.add(clue) ? "ok" : "rejected:duplicate";
            }
            case "link" -> {
                String a = stringArg(args, 0);
                String b = stringArg(args, 1);
                if (!collected.contains(a) || !collected.contains(b) || !isValidLink(a, b)) {
                    return "rejected:invalid_link";
                }
                edges.computeIfAbsent(a, k -> new TreeSet<>()).add(b);
                edges.computeIfAbsent(b, k -> new TreeSet<>()).add(a);
                return "ok";
            }
            case "accuse" -> {
                String suspect = stringArg(args, 0);
                if (verdict != Verdict.INVESTIGATING || !MOTIVES.containsKey(suspect)) {
                    return "rejected:invalid_accusation";
                }
                if (suspect.equals(culprit) && connected("crime_scene", MOTIVES.get(suspect))) {
                    verdict = Verdict.SOLVED;
                    return "solved";
                }
                wrongAccusations++;
                verdict = Verdict.WRONG_ACCUSATION;
                return "wrong";
            }
            case "reset" -> {
                onInitialize();
                return "ok";
            }
            default -> throw new IllegalArgumentException("Unbekannter evidence-Befehl: " + command);
        }
    }

    @Override
    protected List<List<String>> onSuggest() {
        List<List<String>> out = new ArrayList<>();
        if (verdict != Verdict.INVESTIGATING) {
            out.add(List.of("reset"));
            return out;
        }
        for (String clue : CLUES) {
            if (!collected.contains(clue)) {
                out.add(List.of("collect", clue));
            }
        }
        for (String link : new TreeSet<>(VALID_LINKS)) {
            String[] ab = link.split("\\|");
            if (collected.contains(ab[0]) && collected.contains(ab[1])
                    && !edges.getOrDefault(ab[0], Set.of()).contains(ab[1])) {
                out.add(List.of("link", ab[0], ab[1]));
            }
        }
        out.add(List.of("accuse", "butler"));
        out.add(List.of("accuse", "gardener"));
        return out;
    }

    @Override
    protected void writeSnapshot(SortedMap<String, String> out) {
        out.put("collected", String.join(",", collected));
        out.put("edges", edges.toString());
        out.put("verdict", verdict.name());
        out.put("wrong", Integer.toString(wrongAccusations));
    }

    /**
     * Liefert den Ermittlungsstand.
     *
     * @return Urteil
     */
    public Verdict verdict() {
        return verdict;
    }

    /**
     * Prüft per Breitensuche, ob zwei Hinweise über Verknüpfungen verbunden sind.
     *
     * @param from Start-Hinweis
     * @param to   Ziel-Hinweis
     * @return {@code true}, wenn ein Pfad existiert
     */
    public boolean connected(String from, String to) {
        Set<String> seen = new TreeSet<>();
        Deque<String> queue = new ArrayDeque<>();
        queue.add(from);
        while (!queue.isEmpty()) {
            String node = queue.poll();
            if (node.equals(to)) {
                return true;
            }
            if (seen.add(node)) {
                queue.addAll(edges.getOrDefault(node, Set.of()));
            }
        }
        return false;
    }

    private static boolean isValidLink(String a, String b) {
        return VALID_LINKS.contains(a + "|" + b) || VALID_LINKS.contains(b + "|" + a);
    }
}
