package de.swfdtf.state;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Writes a {@link SaveMigrationStep} skeleton from two schema snapshots ({@code #2357}); only fields whose type
 * changed get a TODO.
 *
 * <p>Command line: {@code <old.schema> <new.schema> <fromVersion> <toVersion> <outDir>}.</p>
 */
public final class SchemaBackwardCompatGenerator {

    private SchemaBackwardCompatGenerator() {
    }

    /**
     * Builds the source file.
     *
     * @param before      old schema
     * @param after       new schema
     * @param fromVersion source version
     * @param toVersion   target version
     * @return Java source of the class {@link #className}
     */
    public static String generate(SchemaEvolutionValidator.Snapshot before, SchemaEvolutionValidator.Snapshot after,
                                  int fromVersion, int toVersion) {
        Map<String, String> old = new LinkedHashMap<>();
        before.fields().forEach(field -> old.put(field.name(), field.type()));
        StringBuilder notes = new StringBuilder();
        for (SchemaEvolutionValidator.FieldSpec field : after.fields()) {
            String previous = old.remove(field.name());
            if (previous == null) {
                notes.append("        // added: ").append(field.name()).append(" (").append(field.type()).append(")\n");
            } else if (!previous.equals(field.type())) {
                notes.append("        // TODO convert ").append(field.name()).append(": ").append(previous)
                        .append(" -> ").append(field.type()).append('\n');
            }
        }
        old.forEach((name, type) -> notes.append("        // removed: ").append(name).append(" (").append(type)
                .append(")\n"));
        String name = className(after, fromVersion, toVersion);
        return "import de.swfdtf.state.SaveMigrationStep;\n"
                + "import de.swfdtf.state.SaveSlotData;\n\n"
                + "public final class " + name + " implements SaveMigrationStep {\n"
                + "    @Override\n    public int fromVersion() {\n        return " + fromVersion + ";\n    }\n\n"
                + "    @Override\n    public int toVersion() {\n        return " + toVersion + ";\n    }\n\n"
                + "    @Override\n    public SaveSlotData migrate(SaveSlotData input) {\n"
                + notes
                + "        return input;\n    }\n}\n";
    }

    /**
     * Name of the generated class.
     *
     * @param after       new schema
     * @param fromVersion source version
     * @param toVersion   target version
     * @return simple class name
     */
    public static String className(SchemaEvolutionValidator.Snapshot after, int fromVersion, int toVersion) {
        String record = after.recordName().substring(after.recordName().lastIndexOf('.') + 1);
        return record.replaceAll("\\W", "") + "V" + fromVersion + "ToV" + toVersion;
    }

    /**
     * Command line without {@code System.exit}.
     *
     * @param args see class description
     * @param out  normal output
     * @param err  error output
     * @return 0 done, 1 error, 2 wrong usage
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        if (args.length != 5) {
            err.println("usage: <old.schema> <new.schema> <fromVersion> <toVersion> <outDir>");
            return 2;
        }
        try {
            var before = SchemaEvolutionValidator.Snapshot.parse(
                    Files.readString(Path.of(args[0]), StandardCharsets.UTF_8));
            var after = SchemaEvolutionValidator.Snapshot.parse(
                    Files.readString(Path.of(args[1]), StandardCharsets.UTF_8));
            int from = Integer.parseInt(args[2]);
            int to = Integer.parseInt(args[3]);
            Path file = Path.of(args[4]).resolve(className(after, from, to) + ".java");
            Files.writeString(file, generate(before, after, from, to), StandardCharsets.UTF_8);
            out.println(file);
            return 0;
        } catch (IOException | IllegalArgumentException e) {
            err.println(e.getMessage());
            return 1;
        }
    }

    /**
     * Process entry.
     *
     * @param args see {@link #run}
     */
    public static void main(String[] args) {
        System.exit(run(args, System.out, System.err));
    }
}
