package de.swfdtf.narrative;

import java.util.List;
import java.util.Objects;

/**
 * Kreuzverhör-Zustandsmaschine ({@code #4245}) über eine Aussagenfolge mit Loop-Wrap.
 *
 * <p>Ein Widerspruch gilt, wenn {@link EvidenceBoard#contradicts(String, String)} für den Hinweis der aktuellen
 * Aussage und den vorgelegten Beweis {@code true} liefert. Nach dem Nachhaken führt
 * {@link Action#NEXT_STATEMENT} zur folgenden Aussage.</p>
 */
public final class CrossExaminationController {

    /** Spieleraktion. */
    public enum Action {
        /** Nächste Aussage. */
        NEXT_STATEMENT,
        /** Zur Aussage nachhaken. */
        PRESS_STATEMENT,
        /** Beweis vorlegen. */
        PRESENT_EVIDENCE
    }

    /** Zustand. */
    public enum State {
        /** Aussage wird vorgetragen. */
        TESTIMONY,
        /** Nachfrage läuft. */
        PRESSING,
        /** Widerspruch aufgedeckt (Endzustand). */
        SOLVED
    }

    /**
     * Aussage.
     *
     * @param clueId        Hinweis der Aussage auf dem Ermittlungsbrett
     * @param text          Aussagetext
     * @param pressResponse Antwort beim Nachhaken
     */
    public record Statement(String clueId, String text, String pressResponse) {
        /** Prüft die Komponenten. */
        public Statement {
            Objects.requireNonNull(clueId, "clueId");
            Objects.requireNonNull(text, "text");
            Objects.requireNonNull(pressResponse, "pressResponse");
        }
    }

    private final EvidenceBoard board;
    private final List<Statement> statements;
    private State state = State.TESTIMONY;
    private int index;
    private int loops;
    private int failedAttempts;

    /**
     * Erzeugt ein Verhör.
     *
     * @param board      Ermittlungsbrett; alle Aussage-Hinweise müssen existieren
     * @param statements nicht leere Aussagenfolge
     */
    public CrossExaminationController(EvidenceBoard board, List<Statement> statements) {
        this.board = Objects.requireNonNull(board, "board");
        this.statements = List.copyOf(statements);
        if (this.statements.isEmpty()) {
            throw new IllegalArgumentException("keine Aussagen");
        }
        this.statements.forEach(s -> board.clue(s.clueId()));
    }

    /**
     * Geht zur nächsten Aussage; hinter der letzten beginnt die Schleife von vorn.
     *
     * @return neue Aussage
     */
    public Statement next() {
        requireUnsolved();
        state = State.TESTIMONY;
        index = (index + 1) % statements.size();
        if (index == 0) {
            loops++;
        }
        return current();
    }

    /**
     * Hakt bei der aktuellen Aussage nach.
     *
     * @return Antwort
     */
    public String press() {
        requireUnsolved();
        state = State.PRESSING;
        return current().pressResponse();
    }

    /**
     * Legt einen Beweis zur aktuellen Aussage vor.
     *
     * @param evidenceId Hinweis-ID des Beweises
     * @return {@code true}, wenn er der Aussage widerspricht
     */
    public boolean present(String evidenceId) {
        requireUnsolved();
        if (board.contradicts(current().clueId(), evidenceId)) {
            state = State.SOLVED;
            return true;
        }
        failedAttempts++;
        return false;
    }

    /**
     * Führt eine Aktion aus.
     *
     * @param action     Aktion
     * @param evidenceId Beweis, nur für {@link Action#PRESENT_EVIDENCE}
     * @return Zustand danach
     */
    public State apply(Action action, String evidenceId) {
        switch (action) {
            case NEXT_STATEMENT -> next();
            case PRESS_STATEMENT -> press();
            case PRESENT_EVIDENCE -> present(Objects.requireNonNull(evidenceId, "evidenceId"));
        }
        return state;
    }

    /**
     * Liefert die aktuelle Aussage.
     *
     * @return Aussage
     */
    public Statement current() {
        return statements.get(index);
    }

    /**
     * Liefert den Zustand.
     *
     * @return Zustand
     */
    public State state() {
        return state;
    }

    /**
     * Liefert den Index der aktuellen Aussage.
     *
     * @return Index ab 0
     */
    public int index() {
        return index;
    }

    /**
     * Liefert die Anzahl vollständiger Durchläufe.
     *
     * @return Schleifenzähler
     */
    public int loops() {
        return loops;
    }

    /**
     * Liefert die Zahl falscher Beweise.
     *
     * @return Fehlversuche
     */
    public int failedAttempts() {
        return failedAttempts;
    }

    private void requireUnsolved() {
        if (state == State.SOLVED) {
            throw new IllegalStateException("Kreuzverhör bereits gelöst");
        }
    }
}
