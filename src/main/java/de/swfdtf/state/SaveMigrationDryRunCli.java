package de.swfdtf.state;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.ServiceLoader;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Tries the schema migration on a folder of player saves without changing any of them ({@code #2346}). Command line:
 * {@code migrate --dry-run <dir>}; the game's {@link SaveMigrationStep}s are found with {@link ServiceLoader}.
 */
public final class SaveMigrationDryRunCli {

    private SaveMigrationDryRunCli() {
    }

    /**
     * Command line without {@code System.exit}.
     *
     * @param args      see class description
     * @param migration registered migration steps
     * @param out       report: one line per broken save, then PASS and FAIL counts per schema version
     * @return 0 all pass, 1 at least one fails, 2 wrong usage
     */
    public static int run(String[] args, SaveMigrationService migration, PrintStream out) {
        if (args.length != 3 || !"migrate".equals(args[0]) || !"--dry-run".equals(args[1])) {
            out.println("usage: migrate --dry-run <dir>");
            return 2;
        }
        List<Path> saves = new ArrayList<>();
        try (DirectoryStream<Path> files = Files.newDirectoryStream(Path.of(args[2]), "*.ksav")) {
            files.forEach(saves::add);
        } catch (IOException e) {
            out.println(e.getMessage());
            return 2;
        }
        saves.sort(Comparator.naturalOrder());
        Map<String, int[]> matrix = new TreeMap<>();
        int failed = 0;
        for (Path save : saves) {
            String version = "unreadable";
            boolean pass = false;
            try {
                // Work on a copy: loading may repair or back up files.
                Path copy = Files.createTempDirectory("dryrun");
                try {
                    Files.copy(save, copy.resolve(save.getFileName()));
                    String name = save.getFileName().toString();
                    SaveSlotData slot = new SaveManager(copy)
                            .loadSlot(name.substring(0, name.length() - SaveManager.SAVE_EXTENSION.length()));
                    version = "v" + migration.detectVersion(slot);
                    migration.migrateToLatest(slot);
                    pass = true;
                } finally {
                    delete(copy);
                }
            } catch (IOException | RuntimeException e) {
                out.println(save.getFileName() + ": " + e.getMessage());
            }
            matrix.computeIfAbsent(version, key -> new int[2])[pass ? 0 : 1]++;
            failed += pass ? 0 : 1;
        }
        matrix.forEach((version, count) -> out.println(version + " PASS " + count[0] + " FAIL " + count[1]));
        return failed == 0 ? 0 : 1;
    }

    /**
     * Process entry.
     *
     * @param args see class description
     */
    public static void main(String[] args) {
        SaveMigrationService migration = new SaveMigrationService();
        ServiceLoader.load(SaveMigrationStep.class).forEach(migration::registerStep);
        System.exit(run(args, migration, System.out));
    }

    private static void delete(Path directory) throws IOException {
        try (Stream<Path> files = Files.walk(directory)) {
            for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
                Files.delete(file);
            }
        }
    }
}
