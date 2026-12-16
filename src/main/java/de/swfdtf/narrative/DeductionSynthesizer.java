package de.swfdtf.narrative;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Typisierter N-zu-1-Beweis-Synthesizer ({@code #4231}): prüft Kombinationen gegen die Regeln eines
 * {@link EvidenceBoard}. Nur ein Erfolg schaltet eine Erkenntnis frei und setzt ein Story-Flag; jeder Fehlversuch
 * wird lediglich protokolliert. Das Flag wird über einen Callback gesetzt, da {@code narrative} nicht von
 * {@code state} abhängt.
 */
public final class DeductionSynthesizer {

    /**
     * Ergebnis eines Versuchs.
     *
     * @param code       Hint-Code
     * @param conclusion Erkenntnis, nur bei {@link HintCode#SUCCESS}
     */
    public record Result(HintCode code, Optional<ClueNode> conclusion) {
    }

    /**
     * Protokollierter Fehlversuch.
     *
     * @param clueIds gewählte Hinweise
     * @param code    Hint-Code
     */
    public record FailedAttempt(List<String> clueIds, HintCode code) {
    }

    private final EvidenceBoard board;
    private final Consumer<String> storyFlagSetter;
    private final Set<String> discovered = new LinkedHashSet<>();
    private final List<FailedAttempt> failures = new ArrayList<>();

    /**
     * Erzeugt den Synthesizer.
     *
     * @param board           Ermittlungsbrett
     * @param storyFlagSetter setzt ein Story-Flag auf wahr
     */
    public DeductionSynthesizer(EvidenceBoard board, Consumer<String> storyFlagSetter) {
        this.board = Objects.requireNonNull(board, "board");
        this.storyFlagSetter = Objects.requireNonNull(storyFlagSetter, "storyFlagSetter");
    }

    /**
     * Markiert einen Hinweis als gefunden.
     *
     * @param clueId Hinweis-ID
     * @throws IllegalArgumentException bei unbekannter ID
     */
    public void discover(String clueId) {
        discovered.add(board.clue(clueId).id());
    }

    /**
     * Liefert die gefundenen und erschlossenen Hinweise.
     *
     * @return Kopie der IDs
     */
    public Set<String> discovered() {
        return Set.copyOf(discovered);
    }

    /**
     * Liefert das Protokoll der Fehlversuche.
     *
     * @return Kopie, ältester zuerst
     */
    public List<FailedAttempt> failedAttempts() {
        return List.copyOf(failures);
    }

    /**
     * Versucht, aus den gewählten Hinweisen eine Erkenntnis zu gewinnen.
     *
     * @param clueIds gewählte Hinweis-IDs (Reihenfolge und Duplikate sind unerheblich)
     * @return Ergebnis
     */
    public Result combine(Collection<String> clueIds) {
        List<String> chosen = List.copyOf(clueIds);
        Set<String> set = new LinkedHashSet<>(chosen);
        if (set.size() < 2) {
            return fail(chosen, HintCode.TOO_FEW);
        }
        if (!set.stream().allMatch(board::hasClue)) {
            return fail(chosen, HintCode.UNKNOWN_CLUE);
        }
        if (!discovered.containsAll(set)) {
            return fail(chosen, HintCode.NOT_DISCOVERED);
        }
        List<DeductionRule> rules = board.rules();
        for (DeductionRule rule : rules) {
            if (rule.inputs().equals(set)) {
                if (discovered.contains(rule.output())) {
                    return fail(chosen, HintCode.ALREADY_DEDUCED);
                }
                // Flag zuerst: wirft der Callback, bleibt auch das Brett unverändert.
                storyFlagSetter.accept(rule.storyFlag());
                discovered.add(rule.output());
                return new Result(HintCode.SUCCESS, Optional.of(board.clue(rule.output())));
            }
        }
        if (rules.stream().anyMatch(r -> r.inputs().containsAll(set))) {
            return fail(chosen, HintCode.INCOMPLETE);
        }
        if (rules.stream().anyMatch(r -> set.containsAll(r.inputs()))) {
            return fail(chosen, HintCode.SURPLUS);
        }
        return fail(chosen, HintCode.NO_MATCH);
    }

    private Result fail(List<String> chosen, HintCode code) {
        failures.add(new FailedAttempt(chosen, code));
        return new Result(code, Optional.empty());
    }
}
