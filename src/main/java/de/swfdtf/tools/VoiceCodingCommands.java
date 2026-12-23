package de.swfdtf.tools;

import de.swfdtf.parser.LanguageEdition;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParseException;

import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sprachbefehle zum Navigieren im vJava-Quelltext ({@code #5420}).
 *
 * <p>Die Klasse wertet bereits erkannten Text eines Sprachbefehls aus; die Spracherkennung selbst ist nicht
 * enthalten. Unterstützt wird der Befehl {@code gehe zu Label <Name>}, der die Zeile der Label-Definition
 * liefert. Die Definition wird über den echten vJava-Parser ermittelt, nicht über Textsuche. Das Schreiben von
 * Code per Sprache ist noch nicht umgesetzt.</p>
 */
public final class VoiceCodingCommands {

    private static final Pattern GO_TO_LABEL = Pattern.compile(
            "^\\s*gehe\\s+zu\\s+label\\s+([\\p{L}_][\\p{L}\\p{N}_]*)\\s*[.!?]?\\s*$", Pattern.CASE_INSENSITIVE);

    /** Ergebnis-Status eines Sprachbefehls. */
    public enum Status {
        /** Der Befehl ist erkannt und das Label wurde gefunden. */
        JUMPED,
        /** Der Befehl ist erkannt, aber das Label existiert nicht in der Datei. */
        LABEL_NOT_FOUND,
        /** Die Datei konnte nicht geparst werden, daher gibt es keine Sprungziele. */
        PARSE_FAILED,
        /** Der Text entspricht keinem unterstützten Befehl. */
        NOT_RECOGNIZED
    }

    /**
     * Ergebnis der Befehlsauswertung.
     *
     * @param status  Ausgang des Befehls
     * @param label   Name des Labels, leer wenn kein Label erkannt wurde
     * @param line    1-basierte Zeile der Label-Definition, 0 wenn nicht gesprungen wurde
     * @param message menschenlesbare Rückmeldung für den Nutzer
     */
    public record Result(Status status, String label, int line, String message) {
    }

    private VoiceCodingCommands() {
    }

    /**
     * Liest den Label-Namen aus einem erkannten Befehl {@code gehe zu Label <Name>}.
     *
     * @param utterance erkannter Text des Sprachbefehls
     * @return Label-Name in der geschriebenen Schreibweise oder leer, wenn der Befehl nicht passt
     */
    public static Optional<String> parseGoToLabel(String utterance) {
        Objects.requireNonNull(utterance, "utterance must not be null");
        Matcher matcher = GO_TO_LABEL.matcher(utterance);
        return matcher.matches() ? Optional.of(matcher.group(1)) : Optional.empty();
    }

    /**
     * Führt einen erkannten Sprachbefehl gegen einen Quelltext aus.
     *
     * @param utterance erkannter Text des Sprachbefehls
     * @param filePath  logischer Pfad der Datei, für Parsefehler und Zeilenangaben
     * @param source    Quelltext der Datei
     * @return Ergebnis mit Status, Zeile und Rückmeldung
     */
    public static Result execute(String utterance, Path filePath, String source) {
        Objects.requireNonNull(filePath, "filePath must not be null");
        Objects.requireNonNull(source, "source must not be null");
        Optional<String> label = parseGoToLabel(utterance);
        if (label.isEmpty()) {
            return new Result(Status.NOT_RECOGNIZED, "", 0, "Befehl nicht erkannt: \"" + utterance.trim() + "\"");
        }
        VJavaAst.ScriptFileAst script;
        try {
            script = LanguageEdition.parse(filePath, source);
        } catch (VJavaParseException parseFailure) {
            return new Result(Status.PARSE_FAILED, label.get(), 0,
                    "Datei konnte nicht geparst werden: " + parseFailure.getMessage());
        }
        for (VJavaAst.LabelNode node : script.labels()) {
            if (node.name().equals(label.get())) {
                return new Result(Status.JUMPED, node.name(), node.lineNumber(),
                        "Springt zu Label " + node.name() + " in Zeile " + node.lineNumber() + ".");
            }
        }
        return new Result(Status.LABEL_NOT_FOUND, label.get(), 0,
                "Label " + label.get() + " ist in dieser Datei nicht definiert.");
    }
}
