package de.swfdtf.ai;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Regelbasierte, extraktive Zusammenfassungen von Kapiteln und Zweigen ({@code #6045}).
 *
 * <p>Eine Figur tritt in einer Szene auf, wenn sie spricht oder mit {@code show} eingeblendet wird. Figuren müssen
 * per {@code define id = Character("Anzeigename")} deklariert sein; Erzähler ({@code Character(None)}) und nicht
 * deklarierte Requisiten zählen nicht. Die Ausgabe nutzt Anzeigenamen. Eine Prosa-Zusammenfassung über ein
 * Sprachmodell ist nicht enthalten.
 */
public final class StorySummarizer {

    private static final String START_LABEL = "(Anfang)";

    private static final Pattern DEFINE = Pattern.compile(
            "^\\s*define\\s+([A-Za-z_]\\w*)\\s*=\\s*Character\\(\\s*(None|\"((?:[^\"\\\\]|\\\\.)*)\")");
    private static final Pattern SHOW = Pattern.compile("^\\s*show\\s+([A-Za-z_]\\w*)");
    private static final Pattern LABEL = Pattern.compile("^\\s*label\\s+([A-Za-z_]\\w*)\\s*:");

    private final Map<String, String> displayNames;

    /**
     * Erstellt einen Zusammenfasser.
     *
     * @param displayNames Kennung zu Anzeigename; {@code null} als Wert markiert einen Erzähler
     */
    public StorySummarizer(Map<String, String> displayNames) {
        this.displayNames = new HashMap<>(Objects.requireNonNull(displayNames, "displayNames"));
    }

    /**
     * Liest die Figurendefinitionen aus allen Skriptquellen eines Projekts.
     *
     * @param scriptSources Skripttexte (z. B. je {@code .vjava}-Datei)
     * @return Kennung zu Anzeigename; {@code null} für Erzähler
     */
    public static Map<String, String> characterDefinitions(List<String> scriptSources) {
        Map<String, String> result = new HashMap<>();
        for (String source : scriptSources) {
            for (String line : source.split("\n", -1)) {
                Matcher m = DEFINE.matcher(line);
                if (m.find()) {
                    result.put(m.group(1), m.group(2).equals("None") ? null : unescape(m.group(3)));
                }
            }
        }
        return result;
    }

    /**
     * Fasst ein Kapitel oder einen Zweig zusammen. Eine Szene beginnt bei jeder {@code label}-Zeile.
     *
     * @param title Titel des Kapitels oder Zweigs
     * @param script Skripttext des Kapitels oder Zweigs
     * @return Zusammenfassung mit Figurenliste je Szene
     */
    public Summary summarize(String title, String script) {
        Objects.requireNonNull(title, "title");
        Objects.requireNonNull(script, "script");
        List<SceneSummary> scenes = new ArrayList<>();
        TreeSet<String> all = new TreeSet<>();
        String label = START_LABEL;
        List<String> body = new ArrayList<>();
        for (String line : script.split("\n", -1)) {
            Matcher labelMatch = LABEL.matcher(line);
            if (labelMatch.find()) {
                addScene(label, body, scenes, all);
                label = labelMatch.group(1);
                body = new ArrayList<>();
            } else {
                body.add(line);
            }
        }
        addScene(label, body, scenes, all);
        List<String> characters = List.copyOf(all);
        String text = describe(title, characters, scenes);
        return new Summary(title, characters, scenes, text);
    }

    private void addScene(String label, List<String> body, List<SceneSummary> scenes, TreeSet<String> all) {
        if (body.stream().allMatch(String::isBlank)) {
            return;
        }
        String text = String.join("\n", body);
        TreeSet<String> names = new TreeSet<>();
        List<DialogueLine> lines = DialogueLine.parse(text);
        for (DialogueLine line : lines) {
            if (line.speaker().isEmpty()) {
                continue;
            }
            addIfCharacter(line.speaker(), names, false);
        }
        for (String line : body) {
            Matcher m = SHOW.matcher(line);
            if (m.find()) {
                addIfCharacter(m.group(1), names, true);
            }
        }
        all.addAll(names);
        scenes.add(new SceneSummary(label, List.copyOf(names), lines.size()));
    }

    /**
     * Übernimmt eine Figur. Gesprochene, nicht deklarierte Kennungen gelten als Figur; eingeblendete nur, wenn
     * deklariert. Erzähler werden in beiden Fällen übergangen.
     */
    private void addIfCharacter(String id, TreeSet<String> names, boolean requiresDeclaration) {
        if (displayNames.containsKey(id)) {
            String name = displayNames.get(id);
            if (name != null) {
                names.add(name);
            }
        } else if (!requiresDeclaration) {
            names.add(id);
        }
    }

    private static String describe(String title, List<String> characters, List<SceneSummary> scenes) {
        StringBuilder sb = new StringBuilder();
        sb.append("Kapitel „").append(title).append("“: ").append(scenes.size()).append(" Szenen. ");
        sb.append("Figuren: ").append(characters.isEmpty() ? "keine" : String.join(", ", characters)).append(". ");
        for (SceneSummary scene : scenes) {
            sb.append(scene.label()).append(" (")
                    .append(scene.characters().isEmpty() ? "keine Figuren" : String.join(", ", scene.characters()))
                    .append("); ");
        }
        return sb.toString().strip();
    }

    private static String unescape(String text) {
        return text.replaceAll("\\\\(.)", "$1");
    }

    /**
     * Zusammenfassung einer Szene.
     *
     * @param label Name der Szene (Marke) oder {@code (Anfang)} für Zeilen vor der ersten Marke
     * @param characters Anzeigenamen der auftretenden Figuren, sortiert
     * @param lineCount Anzahl der Dialogzeilen
     */
    public record SceneSummary(String label, List<String> characters, int lineCount) {

        /**
         * Erstellt die Szenenzusammenfassung und kopiert die Figurenliste.
         */
        public SceneSummary {
            Objects.requireNonNull(label, "label");
            characters = List.copyOf(characters);
        }
    }

    /**
     * Zusammenfassung eines Kapitels oder Zweigs.
     *
     * @param title Titel
     * @param characters Anzeigenamen aller auftretenden Figuren, sortiert
     * @param scenes Szenen in Quellreihenfolge
     * @param text lesbare Kurzfassung
     */
    public record Summary(String title, List<String> characters, List<SceneSummary> scenes, String text) {

        /**
         * Erstellt die Zusammenfassung und kopiert die Listen.
         */
        public Summary {
            Objects.requireNonNull(title, "title");
            characters = List.copyOf(characters);
            scenes = List.copyOf(scenes);
            Objects.requireNonNull(text, "text");
        }
    }
}
