package de.swfdtf.state;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Hot-State-Preservation bei Live-Typ-Erweiterungen ({@code #1200}): Beim Wechsel eines {@code .vjava}-Structs auf ein
 * neues Schema bleiben Felder mit gleichem Namen und Typ erhalten. Neue Felder erhalten ihren deklarierten Default,
 * Felder mit geändertem Typ oder ohne Gegenstück werden verworfen und gemeldet.
 */
public final class HotStateMigrator {

    /**
     * Ergebnis einer Migration.
     *
     * @param values Werte des neuen Schemas in dessen Feldreihenfolge
     * @param added Namen der mit Default befüllten Felder
     * @param dropped Namen der verworfenen Felder
     */
    public record Result(Map<String, Object> values, List<String> added, List<String> dropped) {
    }

    private HotStateMigrator() {
    }

    /**
     * Überträgt laufende Werte von einem Schema auf ein erweitertes Schema.
     *
     * @param previous bisheriges Schema
     * @param next neues Schema
     * @param current laufende Werte nach Feldname
     * @param defaults Defaults für neu hinzukommende Felder nach Feldname
     * @return migrierte Werte mit Bericht
     * @throws IllegalArgumentException wenn ein neues Feld keinen Default besitzt
     */
    public static Result extend(StructSchema previous, StructSchema next, Map<String, Object> current,
            Map<String, Object> defaults) {
        Objects.requireNonNull(previous, "previous");
        Objects.requireNonNull(next, "next");
        Objects.requireNonNull(current, "current");
        Objects.requireNonNull(defaults, "defaults");

        Map<String, String> previousTypes = new HashMap<>();
        for (StructSchema.Field f : previous.fields()) {
            previousTypes.put(f.name(), f.type());
        }
        Map<String, Object> values = new LinkedHashMap<>();
        List<String> added = new ArrayList<>();
        List<String> dropped = new ArrayList<>();
        Map<String, String> nextNames = new HashMap<>();
        for (StructSchema.Field f : next.fields()) {
            nextNames.put(f.name(), f.type());
            boolean compatible = f.type().equals(previousTypes.get(f.name())) && current.containsKey(f.name());
            if (compatible) {
                values.put(f.name(), current.get(f.name()));
                continue;
            }
            if (!defaults.containsKey(f.name())) {
                throw new IllegalArgumentException("Neues Feld ohne Default: " + f.name());
            }
            values.put(f.name(), defaults.get(f.name()));
            added.add(f.name());
        }
        for (StructSchema.Field f : previous.fields()) {
            boolean kept = nextNames.containsKey(f.name()) && nextNames.get(f.name()).equals(f.type());
            if (!kept) {
                dropped.add(f.name());
            }
        }
        return new Result(values, List.copyOf(added), List.copyOf(dropped));
    }
}
