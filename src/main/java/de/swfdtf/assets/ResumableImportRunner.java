package de.swfdtf.assets;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.BooleanSupplier;

/**
 * Abbrechbarer und fortsetzbarer Batch-Import mit persistenter Fortschrittsdatei ({@code #5687}).
 *
 * <p>Jedes erfolgreich importierte Asset wird unmittelbar atomar in einer Fortschrittsdatei vermerkt. Wird der
 * Lauf über {@code isCancelled} abgebrochen, überspringt der nächste Lauf alle bereits erledigten GUIDs und
 * importiert ausschließlich die verbleibenden Assets. Nach vollständigem Abschluss wird die Fortschrittsdatei
 * wieder entfernt.</p>
 */
public final class ResumableImportRunner {

    /** Standardpfad der Fortschrittsdatei relativ zum Projektordner. */
    public static final String DEFAULT_CHECKPOINT_PATH = ".kagayaki/import.progress";

    private static final String HEADER = "# KAGAYAKI resumable import v1";

    /**
     * Ergebnis eines abbrechbaren Importlaufs.
     *
     * @param completedThisRun in diesem Lauf neu importierte Assets
     * @param skippedAlreadyDone aus dem Checkpoint übernommene, übersprungene Assets
     * @param remainingAssets noch unerledigte Assets (leer bei vollständigem Abschluss)
     * @param cancelled {@code true}, wenn der Lauf vorzeitig abgebrochen wurde
     */
    public record RunReport(
            List<AssetGuid> completedThisRun,
            List<AssetGuid> skippedAlreadyDone,
            List<AssetGuid> remainingAssets,
            boolean cancelled
    ) {

        /**
         * Kopiert alle Listen unveränderlich.
         *
         * @param completedThisRun in diesem Lauf erledigte Assets
         * @param skippedAlreadyDone bereits zuvor erledigte Assets
         * @param remainingAssets offene Assets
         * @param cancelled Abbruchmarke
         */
        public RunReport {
            completedThisRun = List.copyOf(Objects.requireNonNull(completedThisRun, "completedThisRun"));
            skippedAlreadyDone = List.copyOf(Objects.requireNonNull(skippedAlreadyDone, "skippedAlreadyDone"));
            remainingAssets = List.copyOf(Objects.requireNonNull(remainingAssets, "remainingAssets"));
        }

        /**
         * Prüft, ob alle Aufträge abgeschlossen sind.
         *
         * @return {@code true}, wenn kein offenes Asset verbleibt
         */
        public boolean isComplete() {
            return !cancelled && remainingAssets.isEmpty();
        }
    }

    private final Path checkpointFile;
    private final AtomicArtifactWriter writer;

    /**
     * Erzeugt einen Runner mit dem Standard-Checkpoint {@value #DEFAULT_CHECKPOINT_PATH} im Projektordner.
     *
     * @param projectRoot Projektordner
     * @throws IOException wenn das Staging-Verzeichnis nicht angelegt werden kann
     */
    public ResumableImportRunner(Path projectRoot) throws IOException {
        this(Objects.requireNonNull(projectRoot, "projectRoot").resolve(DEFAULT_CHECKPOINT_PATH), false);
    }

    private ResumableImportRunner(Path checkpointFile, boolean unused) throws IOException {
        this.checkpointFile = Objects.requireNonNull(checkpointFile, "checkpointFile");
        Path parent = checkpointFile.getParent() == null ? Path.of(".") : checkpointFile.getParent();
        Files.createDirectories(parent);
        this.writer = new AtomicArtifactWriter(parent.resolve(".tmp"));
    }

    /**
     * Erzeugt einen Runner mit explizitem Checkpoint-Pfad.
     *
     * @param checkpointFile Pfad der Fortschrittsdatei
     * @return neuer Runner
     * @throws IOException wenn das Staging-Verzeichnis nicht angelegt werden kann
     */
    public static ResumableImportRunner forCheckpoint(Path checkpointFile) throws IOException {
        return new ResumableImportRunner(checkpointFile, true);
    }

    /**
     * Führt die übergebenen Importaufträge schrittweise über {@code pipeline} aus und prüft vor jedem Auftrag
     * {@code isCancelled}.
     *
     * @param pipeline Import-Pipeline
     * @param guids zu importierende Assets in gewünschter Reihenfolge
     * @param isCancelled Abbruchbedingung (wird vor jedem einzelnen Asset abgefragt)
     * @return Laufbericht
     * @throws IOException bei Lese-/Schreib- oder Datenbankfehlern
     */
    public RunReport run(AssetImportPipeline pipeline, Collection<AssetGuid> guids, BooleanSupplier isCancelled)
            throws IOException {
        Objects.requireNonNull(pipeline, "pipeline");
        Objects.requireNonNull(guids, "guids");
        Objects.requireNonNull(isCancelled, "isCancelled");

        Set<AssetGuid> done = loadCheckpoint();
        List<AssetGuid> completedThisRun = new ArrayList<>();
        List<AssetGuid> skipped = new ArrayList<>();
        List<AssetGuid> remaining = new ArrayList<>();
        boolean cancelled = false;

        for (AssetGuid guid : guids) {
            if (done.contains(guid)) {
                skipped.add(guid);
                continue;
            }
            if (cancelled || isCancelled.getAsBoolean()) {
                cancelled = true;
                remaining.add(guid);
                continue;
            }
            pipeline.reimportChanged(List.of(guid));
            done.add(guid);
            completedThisRun.add(guid);
            saveCheckpoint(done);
        }

        if (!cancelled) {
            Files.deleteIfExists(checkpointFile);
        }
        return new RunReport(completedThisRun, skipped, remaining, cancelled);
    }

    /**
     * Löscht eine eventuell vorhandene Fortschrittsdatei.
     *
     * @throws IOException bei Dateisystemfehlern
     */
    public void clearCheckpoint() throws IOException {
        Files.deleteIfExists(checkpointFile);
    }

    /**
     * Liefert die aktuell im Checkpoint gespeicherten GUIDs.
     *
     * @return unveränderliche Menge erledigter GUIDs
     * @throws IOException bei Lesefehlern
     */
    public Set<AssetGuid> completedInCheckpoint() throws IOException {
        return Set.copyOf(loadCheckpoint());
    }

    /**
     * Pfad der Fortschrittsdatei.
     *
     * @return Pfad
     */
    public Path checkpointFile() {
        return checkpointFile;
    }

    private Set<AssetGuid> loadCheckpoint() throws IOException {
        Set<AssetGuid> done = new LinkedHashSet<>();
        if (!Files.isRegularFile(checkpointFile)) {
            return done;
        }
        List<String> lines = Files.readAllLines(checkpointFile, StandardCharsets.UTF_8);
        if (lines.isEmpty() || !HEADER.equals(lines.get(0))) {
            return done;
        }
        for (String line : lines.subList(1, lines.size())) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty()) {
                done.add(AssetGuid.parse(trimmed));
            }
        }
        return done;
    }

    private void saveCheckpoint(Set<AssetGuid> done) throws IOException {
        StringBuilder sb = new StringBuilder(HEADER).append('\n');
        for (AssetGuid guid : done) {
            sb.append(guid).append('\n');
        }
        writer.write(checkpointFile, sb.toString().getBytes(StandardCharsets.UTF_8));
    }
}
