package de.swfdtf.state;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Writes a save in an older schema and names what gets lost ({@code #2397}). */
public final class CrossSaveDowngradeExport {

    /**
     * Result.
     *
     * @param state    state limited to the older schema
     * @param warnings one line per field that is dropped or no longer fits
     */
    public record Result(Map<String, Object> state, List<String> warnings) {
    }

    private CrossSaveDowngradeExport() {
    }

    /**
     * Reduces a state.
     *
     * @param state  current state
     * @param newer  current schema
     * @param older  target schema
     * @return reduced state with warnings
     * @throws IllegalArgumentException if a field the target requires is missing or has another type
     */
    public static Result export(Map<String, Object> state, SchemaEvolutionValidator.Snapshot newer,
                                SchemaEvolutionValidator.Snapshot older) {
        Map<String, String> currentTypes = new LinkedHashMap<>();
        newer.fields().forEach(field -> currentTypes.put(field.name(), field.type()));
        Map<String, Object> reduced = new LinkedHashMap<>();
        for (SchemaEvolutionValidator.FieldSpec field : older.fields()) {
            boolean fits = field.type().equals(currentTypes.get(field.name())) && state.containsKey(field.name());
            if (fits) {
                reduced.put(field.name(), state.get(field.name()));
            } else if (field.required()) {
                throw new IllegalArgumentException("cannot downgrade: required field " + field.name());
            }
        }
        List<String> warnings = new ArrayList<>();
        state.keySet().stream().filter(name -> !reduced.containsKey(name)).sorted()
                .forEach(name -> warnings.add("field '" + name + "' is not part of the older version and is lost"));
        return new Result(reduced, warnings);
    }
}
