package de.swfdtf.ai;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Versionierte Prompt-Vorlage mit Platzhaltern {@code {{name}}}, Modellbindung und Änderungsverlauf ({@code #6040}).
 *
 * <p>Jede Änderung über {@link #revise(String, String)} erzeugt eine neue, unveränderliche Version. Ergebnisse,
 * die über {@link #render(int, Map)} entstehen, tragen die Versionsnummer der Vorlage, mit der sie erzeugt wurden,
 * und bleiben dieser Version zugeordnet, auch wenn die Vorlage später geändert wird.</p>
 */
public final class PromptTemplate {

    private static final Pattern PLACEHOLDER = Pattern.compile("\\{\\{([A-Za-z][A-Za-z0-9_]*)}}");

    /**
     * Eine unveränderliche Version einer Vorlage.
     *
     * @param number       Versionsnummer, beginnend bei 1
     * @param body         Vorlagentext mit Platzhaltern
     * @param modelBinding Modell, an das diese Version gebunden ist
     */
    public record Version(int number, String body, String modelBinding) {

        /**
         * Prüft die Felder der Version.
         *
         * @param number       Versionsnummer, muss positiv sein
         * @param body         Vorlagentext, darf nicht {@code null} sein
         * @param modelBinding Modellbindung, darf nicht leer sein
         * @throws IllegalArgumentException wenn die Versionsnummer nicht positiv oder die Modellbindung leer ist
         * @throws NullPointerException     wenn {@code body} oder {@code modelBinding} {@code null} ist
         */
        public Version {
            if (number < 1) {
                throw new IllegalArgumentException("Versionsnummer muss positiv sein: " + number);
            }
            Objects.requireNonNull(body, "body");
            Objects.requireNonNull(modelBinding, "modelBinding");
            if (modelBinding.isBlank()) {
                throw new IllegalArgumentException("Modellbindung darf nicht leer sein");
            }
        }
    }

    /**
     * Ergebnis einer Vorlagen-Befüllung mit Zuordnung zu Vorlage, Version und Modell.
     *
     * @param templateId   Kennung der Vorlage
     * @param version      Versionsnummer, mit der das Ergebnis gerendert wurde
     * @param modelBinding Modellbindung dieser Version
     * @param text         gerenderter Prompt
     */
    public record Run(String templateId, int version, String modelBinding, String text) {
    }

    private final String id;
    private final List<Version> history = new ArrayList<>();

    /**
     * Legt eine Vorlage mit Version 1 an.
     *
     * @param id           Kennung der Vorlage, darf nicht leer sein
     * @param body         Vorlagentext der ersten Version
     * @param modelBinding Modell der ersten Version
     * @throws IllegalArgumentException wenn {@code id} leer ist
     */
    public PromptTemplate(String id, String body, String modelBinding) {
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("Vorlagen-ID darf nicht leer sein");
        }
        this.id = id;
        history.add(new Version(1, body, modelBinding));
    }

    /**
     * Liefert die Kennung der Vorlage.
     *
     * @return Vorlagen-ID
     */
    public String id() {
        return id;
    }

    /**
     * Ändert die Vorlage und legt eine neue Version an. Vorherige Versionen bleiben unverändert erhalten.
     *
     * @param body         neuer Vorlagentext
     * @param modelBinding Modell der neuen Version
     * @return Nummer der neuen Version
     * @throws IllegalArgumentException wenn die Modellbindung leer ist
     */
    public synchronized int revise(String body, String modelBinding) {
        int number = history.size() + 1;
        history.add(new Version(number, body, modelBinding));
        return number;
    }

    /**
     * Liefert die aktuelle Versionsnummer.
     *
     * @return höchste vorhandene Versionsnummer
     */
    public synchronized int currentVersion() {
        return history.size();
    }

    /**
     * Liefert den vollständigen Änderungsverlauf in Versionsreihenfolge.
     *
     * @return unveränderliche Liste aller Versionen
     */
    public synchronized List<Version> history() {
        return List.copyOf(history);
    }

    /**
     * Rendert eine bestimmte Version mit den angegebenen Werten.
     *
     * @param version Versionsnummer, die gerendert werden soll
     * @param values  Platzhalterwerte nach Name
     * @return Ergebnis mit Zuordnung zur gerenderten Version
     * @throws IllegalArgumentException wenn die Version nicht existiert oder ein Platzhalter keinen Wert hat
     */
    public synchronized Run render(int version, Map<String, String> values) {
        if (version < 1 || version > history.size()) {
            throw new IllegalArgumentException("Vorlage " + id + " hat keine Version " + version);
        }
        Version v = history.get(version - 1);
        Matcher matcher = PLACEHOLDER.matcher(v.body());
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            String name = matcher.group(1);
            String value = values.get(name);
            if (value == null) {
                throw new IllegalArgumentException("Platzhalter ohne Wert: " + name);
            }
            matcher.appendReplacement(out, Matcher.quoteReplacement(value));
        }
        matcher.appendTail(out);
        return new Run(id, v.number(), v.modelBinding(), out.toString());
    }

    /**
     * Rendert die aktuelle Version.
     *
     * @param values Platzhalterwerte nach Name
     * @return Ergebnis mit Zuordnung zur aktuellen Version
     * @throws IllegalArgumentException wenn ein Platzhalter keinen Wert hat
     */
    public synchronized Run renderCurrent(Map<String, String> values) {
        return render(history.size(), values);
    }
}
