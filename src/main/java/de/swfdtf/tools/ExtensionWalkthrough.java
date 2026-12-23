package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Onboarding-Rundgang für Editor-Erweiterungen ({@code #5378}): Projektanlage, Ausführen und Debuggen als
 * Schrittfolge. Jeder Schritt nennt einen Befehl, der im Repository existieren muss.
 *
 * <p>Der Rundgang ist als Daten modelliert. Ein VSCode-Walkthrough-Manifest oder ein IntelliJ-Tipp ist daraus
 * noch nicht erzeugt.</p>
 */
public final class ExtensionWalkthrough {

    /**
     * Ein Schritt des Rundgangs.
     *
     * @param id          eindeutige Kennung
     * @param title       Überschrift
     * @param instruction Anleitung in einem Satz
     * @param command     Befehl: {@code ./gradlew <task>} oder ein CLI-Flag wie {@code --create-template}
     */
    public record Step(String id, String title, String instruction, String command) {

        /**
         * Prüft, dass alle Felder gesetzt sind.
         *
         * @param id          Kennung
         * @param title       Überschrift
         * @param instruction Anleitung
         * @param command     Befehl
         */
        public Step {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(title, "title");
            Objects.requireNonNull(instruction, "instruction");
            Objects.requireNonNull(command, "command");
        }
    }

    private static final List<Step> STEPS = List.of(
            new Step("projekt", "Projekt anlegen",
                    "Studio starten und im Hauptmenü ein neues Projekt aus einer Vorlage erstellen.",
                    "./gradlew runStudio"),
            new Step("ausfuehren", "Spiel ausführen",
                    "Das Spiel im Standalone-Fenster starten, ohne das Studio zu öffnen.",
                    "./gradlew runStandalone"),
            new Step("pruefen", "Vorlagen prüfen",
                    "Alle offiziellen Vorlagen durch das Sechsstufen-Gate schicken.",
                    "./gradlew validateAllTemplates"),
            new Step("debuggen", "Debuggen",
                    "Im Studio mit Shift+I den Inspektor und mit Shift+C die Live-Java-Konsole öffnen.",
                    "./gradlew runStudio"));

    private ExtensionWalkthrough() {
    }

    /**
     * Liefert die Schritte in Reihenfolge.
     *
     * @return unveränderliche Liste
     */
    public static List<Step> steps() {
        return STEPS;
    }

    /**
     * Prüft, ob jeder Befehl im Repository auffindbar ist.
     *
     * @param gradleTasks Namen der Gradle-Tasks aus {@code build.gradle}
     * @param cliFlags    CLI-Flags aus {@code Main.java}, z. B. {@code --create-template}
     * @return Problemtexte je Schritt; leer, wenn der Rundgang vollständig durchlaufbar ist
     */
    public static List<String> unresolvedCommands(Set<String> gradleTasks, Set<String> cliFlags) {
        Objects.requireNonNull(gradleTasks, "gradleTasks");
        Objects.requireNonNull(cliFlags, "cliFlags");
        List<String> problems = new ArrayList<>();
        for (Step step : STEPS) {
            String command = step.command();
            if (command.startsWith("./gradlew ")) {
                String task = command.substring("./gradlew ".length()).trim();
                if (!gradleTasks.contains(task)) {
                    problems.add(step.id() + ": Gradle-Task fehlt: " + task);
                }
            } else if (!cliFlags.contains(command)) {
                problems.add(step.id() + ": Befehl unbekannt: " + command);
            }
        }
        return problems;
    }
}
