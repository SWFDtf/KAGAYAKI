package de.swfdtf.state;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.SortedMap;

/**
 * Generates random but valid old saves, including missing optional fields, and runs them through the migration
 * chain to the newest schema ({@code #2318}). Field types: int, long, boolean, String.
 */
public final class SchemaMigrationFuzzHarness {

    private SchemaMigrationFuzzHarness() {
    }

    /**
     * Fuzzes every version below the newest.
     *
     * @param chain   migrations
     * @param schemas schema per version
     * @param saves   number of generated saves
     * @param seed    seed
     * @return one line per broken save, empty if all migrate cleanly
     */
    public static List<String> run(SchemaMigrationChain chain,
                                   SortedMap<Integer, SchemaEvolutionValidator.Snapshot> schemas,
                                   int saves, long seed) {
        Random random = new Random(seed);
        int newest = schemas.lastKey();
        List<Integer> versions = new ArrayList<>(schemas.headMap(newest).keySet());
        List<String> failures = new ArrayList<>();
        for (int i = 0; i < saves && !versions.isEmpty(); i++) {
            int from = versions.get(random.nextInt(versions.size()));
            Map<String, Object> save = new LinkedHashMap<>();
            for (SchemaEvolutionValidator.FieldSpec field : schemas.get(from).fields()) {
                if (field.required() || random.nextBoolean()) {
                    save.put(field.name(), value(field.type(), random));
                }
            }
            try {
                Map<String, Object> migrated = chain.migrate(save, from, newest);
                for (SchemaEvolutionValidator.FieldSpec field : schemas.get(newest).fields()) {
                    Object value = migrated.get(field.name());
                    if (value == null && field.required()) {
                        failures.add("v" + from + " " + save + ": required " + field.name() + " missing");
                    } else if (value != null && value.getClass() != value(field.type(), random).getClass()) {
                        failures.add("v" + from + " " + save + ": wrong type in " + field.name());
                    }
                }
            } catch (RuntimeException e) {
                failures.add("v" + from + " " + save + ": " + e);
            }
        }
        return failures;
    }

    private static Object value(String type, Random random) {
        return switch (type) {
            case "int", "java.lang.Integer" -> random.nextBoolean() ? random.nextInt() : Integer.MIN_VALUE;
            case "long", "java.lang.Long" -> random.nextBoolean() ? random.nextLong() : Long.MAX_VALUE;
            case "boolean", "java.lang.Boolean" -> random.nextBoolean();
            case "String", "java.lang.String" -> random.nextBoolean() ? "" : "ä" + random.nextInt(1000);
            default -> throw new IllegalArgumentException("unsupported field type: " + type);
        };
    }
}
