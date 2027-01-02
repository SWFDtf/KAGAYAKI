package de.swfdtf.state;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Checks stored chunk files against their BLAKE3 hashes and restores damaged ones ({@code #2352}). */
public final class SaveBundleIntegrityScrubber {

    /** Source of a good copy, for example the {@code .bak} file or the cloud. */
    public interface Restorer {

        /**
         * Fetches a copy.
         *
         * @param file damaged file
         * @return content, or {@code null} if none is available
         * @throws IOException on read errors
         */
        byte[] fetch(Path file) throws IOException;
    }

    /**
     * Result of one pass.
     *
     * @param restored files repaired
     * @param lost     damaged or missing files without a good copy
     */
    public record Report(List<Path> restored, List<Path> lost) {
    }

    private SaveBundleIntegrityScrubber() {
    }

    /**
     * The default source: the file next to it with the suffix {@code .bak}.
     *
     * @return restorer
     */
    public static Restorer backupFiles() {
        return file -> {
            Path backup = file.resolveSibling(file.getFileName() + ".bak");
            return Files.exists(backup) ? Files.readAllBytes(backup) : null;
        };
    }

    /**
     * Verifies all files. Run from an idle thread.
     *
     * @param expected hash per file
     * @param restorer source of good copies
     * @return report
     * @throws IOException on write errors
     */
    public static Report scrub(Map<Path, ContentHash> expected, Restorer restorer) throws IOException {
        Report report = new Report(new ArrayList<>(), new ArrayList<>());
        for (Map.Entry<Path, ContentHash> entry : new TreeMap<>(expected).entrySet()) {
            Path file = entry.getKey();
            if (Files.exists(file) && ContentHash.of(Files.readAllBytes(file)).equals(entry.getValue())) {
                continue;
            }
            byte[] copy = restorer.fetch(file);
            if (copy == null || !ContentHash.of(copy).equals(entry.getValue())) {
                report.lost().add(file);
                continue;
            }
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            Files.write(temp, copy);
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            report.restored().add(file);
        }
        return report;
    }
}
