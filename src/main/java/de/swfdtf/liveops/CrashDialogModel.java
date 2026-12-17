package de.swfdtf.liveops;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

/**
 * Zustandsmodell des Absturzdialogs mit Datenvorschau ({@code #5833}).
 *
 * <p>Der Dialog zeigt genau die Bytes, die beim Senden übertragen würden ({@link #previewText()}), ein optionales
 * Kommentarfeld und die Wahl {@link Choice#SEND} oder {@link Choice#DISCARD}. Ein Bericht wird nur bei
 * {@link Choice#SEND} über die Einwilligungs-Schranke übertragen; bei {@link Choice#DISCARD} findet kein
 * Netzwerkzugriff statt.
 */
public final class CrashDialogModel {

    /** Maximale Länge des Kommentars in Zeichen. */
    public static final int MAX_COMMENT_CHARS = 1000;

    /** Nutzerwahl im Absturzdialog. */
    public enum Choice {
        /** Bericht mit Kommentar senden. */
        SEND,
        /** Bericht verwerfen, nichts übertragen. */
        DISCARD
    }

    private final CrashReport report;
    private String comment = "";
    private boolean decided;

    /**
     * Erzeugt den Dialog für einen gesicherten Bericht.
     *
     * @param report Absturzbericht
     */
    public CrashDialogModel(CrashReport report) {
        this.report = report;
    }

    /**
     * Setzt den Kommentar; Steuerzeichen werden entfernt und der Text auf {@value #MAX_COMMENT_CHARS} Zeichen gekürzt.
     *
     * @param text Eingabe des Nutzers, {@code null} leert das Feld
     */
    public synchronized void setComment(String text) {
        String cleaned = text == null ? "" : text.replaceAll("\\p{Cntrl}", " ").strip();
        comment = cleaned.length() > MAX_COMMENT_CHARS ? cleaned.substring(0, MAX_COMMENT_CHARS) : cleaned;
    }

    /**
     * Aktueller Kommentar.
     *
     * @return Kommentar, leer ohne Eingabe
     */
    public synchronized String comment() {
        return comment;
    }

    /**
     * Die Nutzdaten, die beim Senden übertragen würden.
     *
     * @return kodierter Bericht inklusive Kommentar
     * @throws IOException bei Kodierungsfehlern
     */
    public synchronized byte[] payload() throws IOException {
        return report.encode(comment);
    }

    /**
     * Vorschau der zu sendenden Daten als Text (exakt die Übertragungsbytes).
     *
     * @return UTF-8-Text der Nutzdaten
     * @throws IOException bei Kodierungsfehlern
     */
    public synchronized String previewText() throws IOException {
        return new String(payload(), StandardCharsets.UTF_8);
    }

    /**
     * Führt die Nutzerwahl aus. Nur {@link Choice#SEND} erreicht den Transport.
     *
     * @param choice Nutzerwahl
     * @param gate Einwilligungs-Schranke für Absturzberichte
     * @return Antwort des Servers bei erfolgreichem Versand, leer bei {@link Choice#DISCARD} oder ohne Einwilligung
     * @throws IOException bei Transport- oder Kodierungsfehlern
     * @throws IllegalStateException wenn bereits entschieden wurde
     */
    public synchronized Optional<byte[]> choose(Choice choice, ConsentGatedTransport gate) throws IOException {
        if (decided) {
            throw new IllegalStateException("Absturzdialog wurde bereits entschieden");
        }
        decided = true;
        if (choice == Choice.DISCARD) {
            return Optional.empty();
        }
        return gate.exchange(new LiveOpsRequest(ConsentCategory.CRASH_REPORTS, "crash", payload()));
    }
}
