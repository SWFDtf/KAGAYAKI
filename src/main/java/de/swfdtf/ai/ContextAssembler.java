package de.swfdtf.ai;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Stellt Projektwissen für eine KI-Anfrage innerhalb eines Kontextbudgets priorisiert zusammen ({@code #6041}).
 *
 * <p>Die aktuelle Szene wird immer zuerst aufgenommen. Danach folgen vorangehende Szenen, Figurenbögen und Lore,
 * jeweils in der Reihenfolge ihrer Priorität, solange das geschätzte Token-Budget nicht überschritten wird.
 * Die Tokenschätzung ist {@code ceil(Zeichen / 4)}; sie ersetzt keinen echten Tokenizer des Zielmodells.</p>
 */
public final class ContextAssembler {

    /** Zeichen pro geschätztem Token. */
    private static final int CHARS_PER_TOKEN = 4;

    /** Trennzeichen zwischen zusammengestellten Abschnitten. */
    private static final String SEPARATOR = "\n\n";

    /**
     * Legt einen zustandslosen Zusammensteller an.
     */
    public ContextAssembler() {
        // Zustandslos: jede Zusammenstellung hängt nur von ihren Argumenten ab.
    }

    /**
     * Art eines Kontextabschnitts. Die Reihenfolge der Konstanten ist die Ausgabereihenfolge im Ergebnis.
     */
    public enum Kind {
        /** Lore-Eintrag, niedrigste Priorität. */
        LORE(4),
        /** Figurenbogen. */
        CHARACTER_ARC(3),
        /** Vorangehende Szene, Reihenfolge der Eingabe bestimmt die Nähe (erste = nächste Szene). */
        PRECEDING_SCENE(2),
        /** Aktuelle Szene, immer enthalten. */
        CURRENT_SCENE(1);

        private final int rank;

        Kind(int rank) {
            this.rank = rank;
        }

        /**
         * Liefert die Priorität, kleinere Zahlen werden zuerst aufgenommen.
         *
         * @return Rangzahl der Priorität
         */
        int rank() {
            return rank;
        }
    }

    /**
     * Ein Projektwissens-Abschnitt.
     *
     * @param id   eindeutige Kennung innerhalb einer Zusammenstellung
     * @param kind Art des Abschnitts
     * @param text Inhalt
     */
    public record Item(String id, Kind kind, String text) {

        /**
         * Prüft die Felder des Abschnitts.
         *
         * @param id   Kennung, darf nicht leer sein
         * @param kind Art, darf nicht {@code null} sein
         * @param text Inhalt, darf nicht {@code null} sein
         * @throws NullPointerException     wenn ein Feld {@code null} ist
         * @throws IllegalArgumentException wenn die Kennung leer ist
         */
        public Item {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(text, "text");
            if (id.isBlank()) {
                throw new IllegalArgumentException("Kontext-ID darf nicht leer sein");
            }
        }
    }

    /**
     * Ergebnis der Zusammenstellung.
     *
     * @param text                 zusammengestellter Kontext
     * @param estimatedTokens      geschätzte Tokenzahl von {@code text}, nie größer als das Budget
     * @param includedIds          aufgenommene Abschnitte in Ausgabereihenfolge
     * @param droppedIds           wegen des Budgets nicht aufgenommene Abschnitte
     * @param currentSceneTruncated {@code true}, wenn die aktuelle Szene allein größer als das Budget war
     */
    public record Result(String text, int estimatedTokens, List<String> includedIds, List<String> droppedIds,
                         boolean currentSceneTruncated) {
    }

    /**
     * Schätzt die Tokenzahl eines Textes.
     *
     * @param text Text, darf nicht {@code null} sein
     * @return {@code ceil(Zeichen / 4)}
     */
    public static int estimateTokens(String text) {
        return (text.length() + CHARS_PER_TOKEN - 1) / CHARS_PER_TOKEN;
    }

    /**
     * Stellt den Kontext zusammen.
     *
     * @param items       verfügbare Abschnitte, genau einer muss {@link Kind#CURRENT_SCENE} sein
     * @param tokenBudget maximale geschätzte Tokenzahl des Ergebnisses
     * @return Zusammenstellung, deren geschätzte Tokenzahl das Budget nie überschreitet
     * @throws IllegalArgumentException wenn das Budget nicht positiv ist, keine oder mehrere aktuelle Szenen
     *                                  vorliegen oder eine Kennung doppelt vorkommt
     */
    public Result assemble(List<Item> items, int tokenBudget) {
        Objects.requireNonNull(items, "items");
        if (tokenBudget < 1) {
            throw new IllegalArgumentException("Kontextbudget muss positiv sein: " + tokenBudget);
        }
        List<Item> currents = items.stream().filter(i -> i.kind() == Kind.CURRENT_SCENE).toList();
        if (currents.size() != 1) {
            throw new IllegalArgumentException("Genau eine aktuelle Szene erforderlich, gefunden: " + currents.size());
        }
        Set<String> seen = new HashSet<>();
        for (Item item : items) {
            if (!seen.add(item.id())) {
                throw new IllegalArgumentException("Doppelte Kontext-ID: " + item.id());
            }
        }

        Item current = currents.get(0);
        String currentText = current.text();
        boolean truncated = false;
        int maxChars = tokenBudget * CHARS_PER_TOKEN;
        if (currentText.length() > maxChars) {
            currentText = currentText.substring(0, maxChars);
            truncated = true;
        }

        List<Item> ordered = new ArrayList<>(items);
        ordered.removeIf(i -> i.kind() == Kind.CURRENT_SCENE);
        ordered.sort((a, b) -> Integer.compare(a.kind().rank(), b.kind().rank()));

        List<Item> chosen = new ArrayList<>();
        chosen.add(current);
        List<String> dropped = new ArrayList<>();
        String joined = currentText;
        for (Item candidate : ordered) {
            String trial = joinWith(candidate.text(), joined);
            if (estimateTokens(trial) <= tokenBudget) {
                joined = trial;
                chosen.add(candidate);
            } else {
                dropped.add(candidate.id());
            }
        }

        List<String> included = new ArrayList<>();
        for (Kind kind : Kind.values()) {
            for (Item item : chosen) {
                if (item.kind() == kind) {
                    included.add(item.id());
                }
            }
        }
        return new Result(joined, estimateTokens(joined), included, dropped, truncated);
    }

    /**
     * Hängt einen Abschnitt in Ausgabereihenfolge vor den bisherigen Text. Bei gleicher Art steht der neue
     * Abschnitt zwischen Trennzeichen davor; die aktuelle Szene bleibt am Ende.
     */
    private static String joinWith(String section, String rest) {
        return section + SEPARATOR + rest;
    }
}
