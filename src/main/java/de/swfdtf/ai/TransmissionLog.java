package de.swfdtf.ai;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Protokoll jeder Anfrage an einen Cloud-Anbieter mit Anbieter und Datenumfang ({@code #6044}).
 *
 * <p>Erfasst werden gesendete, fehlgeschlagene und blockierte Anfragen, damit auch abgelehnte Versuche nachvollziehbar
 * bleiben. Lokale Anbieter erzeugen keinen Eintrag, da ihre Verarbeitung keine Übertragung ist. Die Klasse ist
 * thread-sicher.</p>
 */
public final class TransmissionLog {

    /** Ergebnis einer protokollierten Anfrage. */
    public enum Outcome {
        /** Anfrage gesendet und beantwortet. */
        SENT,
        /** Anfrage gesendet, Anbieter lieferte keine Antwort. */
        FAILED,
        /** Nicht gesendet: Anbieter nicht freigegeben oder Trainingsnutzung nicht deaktiviert. */
        BLOCKED_NOT_APPROVED,
        /** Nicht gesendet: Monatsbudget erschöpft. */
        BLOCKED_BUDGET
    }

    /**
     * Ein Protokolleintrag.
     *
     * @param sequence  laufende Nummer ab 1
     * @param at        Zeitpunkt laut Uhr des Protokolls
     * @param projectId Projekt, dessen Daten betroffen sind
     * @param providerId Anbieter der Anfrage
     * @param capability angefragte Fähigkeit
     * @param dataScope Beschreibung des Datenumfangs (Zeichenzahl der Eingabe, Parameternamen)
     * @param outcome   Ergebnis der Anfrage
     */
    public record Entry(long sequence, Instant at, String projectId, String providerId, String capability,
                        String dataScope, Outcome outcome) {
    }

    private final Clock clock;
    private final List<Entry> entries = new ArrayList<>();

    /**
     * Legt ein Protokoll mit der Systemuhr in UTC an.
     */
    public TransmissionLog() {
        this(Clock.systemUTC());
    }

    /**
     * Legt ein Protokoll mit einer bestimmten Uhr an.
     *
     * @param clock Uhr für die Zeitstempel, darf nicht {@code null} sein
     * @throws NullPointerException wenn {@code clock} {@code null} ist
     */
    public TransmissionLog(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * Hängt einen Eintrag an das Protokoll an.
     *
     * @param projectId  Projektkennung
     * @param providerId Anbieterkennung
     * @param capability angefragte Fähigkeit
     * @param dataScope  Datenumfang der Anfrage
     * @param outcome    Ergebnis der Anfrage
     * @return der angehängte Eintrag
     * @throws NullPointerException wenn ein Argument {@code null} ist
     */
    public synchronized Entry record(String projectId, String providerId, String capability, String dataScope,
                                     Outcome outcome) {
        Objects.requireNonNull(projectId, "projectId");
        Objects.requireNonNull(providerId, "providerId");
        Objects.requireNonNull(capability, "capability");
        Objects.requireNonNull(dataScope, "dataScope");
        Objects.requireNonNull(outcome, "outcome");
        Entry entry = new Entry(entries.size() + 1L, Instant.now(clock), projectId, providerId, capability,
                dataScope, outcome);
        entries.add(entry);
        return entry;
    }

    /**
     * Liefert alle Einträge in Reihenfolge der Entstehung.
     *
     * @return unveränderliche Kopie des Protokolls
     */
    public synchronized List<Entry> entries() {
        return List.copyOf(entries);
    }
}
