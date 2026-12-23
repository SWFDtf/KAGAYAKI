package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Kontinuitätsprüfer über Label-Kanten ({@code #1356}): meldet Tageszeit-Brüche, die ohne Übergangsszene direkt
 * über eine Sprungkante erfolgen, sowie Kleidungswechsel ohne Übergang. Tageszeiten bilden einen Kreis, daher ist
 * {@code NIGHT} direkt zu {@code DAWN} benachbart.
 */
public final class ContinuityChecker {

    /** Tageszeiten in Kreisreihenfolge. */
    public enum TimeOfDay {
        /** Morgendämmerung. */
        DAWN,
        /** Vormittag. */
        MORNING,
        /** Mittag. */
        NOON,
        /** Nachmittag. */
        AFTERNOON,
        /** Abend. */
        EVENING,
        /** Nacht. */
        NIGHT;

        /**
         * Zirkulärer Abstand zu einer anderen Tageszeit.
         *
         * @param other andere Tageszeit
         * @return Schritte entlang des Kreises
         */
        int distanceTo(TimeOfDay other) {
            int d = Math.abs(ordinal() - other.ordinal());
            return Math.min(d, values().length - d);
        }
    }

    /**
     * Zustand einer Szene.
     *
     * @param label  Labelname
     * @param time   Tageszeit der Szene
     * @param outfit Kleidungs-Kennung der Hauptfigur
     */
    public record SceneState(String label, TimeOfDay time, String outfit) {
        /** Prüft die Pflichtfelder. */
        public SceneState {
            Objects.requireNonNull(label, "label");
            Objects.requireNonNull(time, "time");
            Objects.requireNonNull(outfit, "outfit");
        }
    }

    /**
     * Gerichtete Sprungkante.
     *
     * @param from       Quelllabel
     * @param to         Ziellabel
     * @param transition {@code true}, wenn die Kante eine Übergangsszene (Blende, Zeitraffer) trägt
     */
    public record Edge(String from, String to, boolean transition) {
    }

    /**
     * Ein Kontinuitätsfehler.
     *
     * @param from    Quelllabel der betroffenen Kante
     * @param to      Ziellabel der betroffenen Kante
     * @param code    Fehlerkennung ({@code TIME_JUMP} oder {@code OUTFIT_CHANGE})
     * @param message menschenlesbare Beschreibung
     */
    public record Violation(String from, String to, String code, String message) {
    }

    private ContinuityChecker() {
    }

    /**
     * Prüft alle Kanten, deren Endpunkte bekannte Szenen sind.
     *
     * @param scenes Szenen je Labelname
     * @param edges  Sprungkanten
     * @return Verstöße in Kantenreihenfolge
     */
    public static List<Violation> check(Map<String, SceneState> scenes, List<Edge> edges) {
        Objects.requireNonNull(scenes, "scenes");
        List<Violation> violations = new ArrayList<>();
        for (Edge edge : Objects.requireNonNull(edges, "edges")) {
            SceneState from = scenes.get(edge.from());
            SceneState to = scenes.get(edge.to());
            if (from == null || to == null || edge.transition()) {
                continue;
            }
            if (from.time().distanceTo(to.time()) > 1) {
                violations.add(new Violation(edge.from(), edge.to(), "TIME_JUMP", "Tageszeit springt von "
                        + from.time() + " auf " + to.time() + " ohne Übergangsszene"));
            }
            if (!from.outfit().equals(to.outfit())) {
                violations.add(new Violation(edge.from(), edge.to(), "OUTFIT_CHANGE", "Kleidung wechselt von "
                        + from.outfit() + " auf " + to.outfit() + " ohne Übergangsszene"));
            }
        }
        return List.copyOf(violations);
    }
}
