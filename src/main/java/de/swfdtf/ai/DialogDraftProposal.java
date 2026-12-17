package de.swfdtf.ai;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;

/**
 * Vorschlag des Dialog-Entwurfsassistenten als Diff ({@code #6036}). Nur {@link #confirm()} ändert die Datei.
 */
public final class DialogDraftProposal {

    private final Path file;
    private final String before;
    private final String after;
    private final List<String> diff;
    private boolean applied;

    DialogDraftProposal(Path file, String before, String after, List<String> diff) {
        this.file = file;
        this.before = before;
        this.after = after;
        this.diff = List.copyOf(diff);
    }

    /**
     * Zieldatei.
     *
     * @return Pfad
     */
    public Path file() {
        return file;
    }

    /**
     * Diff-Zeilen: Kopf {@code @@ … @@}, dann {@code "- "}, {@code "+ "} oder {@code "  "} je Zeile.
     *
     * @return Diff
     */
    public List<String> diff() {
        return diff;
    }

    /**
     * Ob der Vorschlag übernommen wurde.
     *
     * @return {@code true} nach {@link #confirm()}
     */
    public boolean applied() {
        return applied;
    }

    /**
     * Ausdrückliche Bestätigung des Autors: schreibt die Änderung.
     *
     * @throws IOException bei Schreibfehlern oder wenn die Datei seit dem Vorschlag geändert wurde
     * @throws IllegalStateException bei doppelter Bestätigung
     */
    public void confirm() throws IOException {
        if (applied) {
            throw new IllegalStateException("Vorschlag bereits übernommen");
        }
        if (!Files.readString(file, StandardCharsets.UTF_8).equals(before)) {
            throw new IOException("Datei wurde seit dem Vorschlag geändert: " + file);
        }
        Path temp = Files.createTempFile(file.toAbsolutePath().getParent(), ".draft", ".tmp");
        try {
            Files.writeString(temp, after, StandardCharsets.UTF_8);
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
        applied = true;
    }
}
