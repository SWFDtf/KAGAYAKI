package de.swfdtf.state;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Optional;

/**
 * Locally kept save counter for protected campaign modes ({@code #2285}): a save carrying a lower counter than the
 * highest one seen is an outdated copy. Not thread-safe.
 */
public final class AntiRollbackMonotonicCounter {

    /**
     * Outcome of a load check.
     *
     * @param accepted whether the save may be loaded
     * @param warning  message for the player if the save is outdated
     */
    public record Check(boolean accepted, Optional<String> warning) {
    }

    /** Largest plausible step ahead, far beyond the saves of any play-through. */
    public static final long MAX_JUMP = 1_000_000;

    private final Path file;
    private long highest;

    /**
     * Opens the counter.
     *
     * @param file counter file, kept outside the synced saves
     * @throws IOException if it cannot be read
     */
    public AntiRollbackMonotonicCounter(Path file) throws IOException {
        this.file = file;
        if (Files.exists(file)) {
            highest = Long.parseLong(Files.readString(file, StandardCharsets.UTF_8).strip());
        }
    }

    /**
     * Counter for the header of the next save; it is stored before it is handed out.
     *
     * @return new highest value
     * @throws IOException if it cannot be stored
     */
    public long next() throws IOException {
        store(Math.addExact(highest, 1));
        return highest;
    }

    /**
     * Checks the counter of a save about to be loaded.
     *
     * @param saveCounter counter from the save header
     * @param strict      whether outdated saves are refused
     * @return decision
     * @throws IOException if a newer counter cannot be stored
     */
    public Check check(long saveCounter, boolean strict) throws IOException {
        // A forged huge value must not become the new high-water mark. The counter itself has to come from
        // authenticated save data.
        if (saveCounter < 0 || saveCounter - highest > MAX_JUMP) {
            return new Check(false, Optional.of("Save counter " + saveCounter + " is implausible."));
        }
        if (saveCounter < highest) {
            String warning = "Save " + saveCounter + " is older than " + highest + ".";
            return new Check(!strict, Optional.of(warning));
        }
        store(saveCounter);
        return new Check(true, Optional.empty());
    }

    private void store(long value) throws IOException {
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temp, Long.toString(value), StandardCharsets.UTF_8);
        Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        highest = value;
    }
}
