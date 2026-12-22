package de.swfdtf.platform;

import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Synchronisiert Spielstände mit einem {@link CloudSaveBackend} und löst Konflikte ({@code #5496}).
 *
 * <p>Pro Steckplatz merkt sich der Anbieter die Revision des letzten Abgleichs. Hat nur eine Seite seither geändert,
 * gewinnt diese Seite ohne Rückfrage. Haben beide Seiten geändert, wird der Nutzer über {@link ConflictDialog}
 * befragt. Der Zeitstempel bestimmt nur die Vorauswahl. Bis zur Entscheidung wird nichts überschrieben.</p>
 */
public final class CloudSaveProvider {

    /** Ergebnis eines Abgleichs. */
    public enum Outcome {
        /** Beide Seiten sind identisch oder unverändert. */
        UNCHANGED,
        /** Der lokale Stand wurde in die Cloud geschrieben. */
        UPLOADED,
        /** Der Cloud-Stand wurde übernommen. */
        DOWNLOADED,
        /** Nach einem Konflikt wurde der lokale Stand gewählt. */
        CONFLICT_RESOLVED_LOCAL,
        /** Nach einem Konflikt wurde der Cloud-Stand gewählt. */
        CONFLICT_RESOLVED_CLOUD
    }

    /** Auswahl im Konfliktdialog. */
    public enum Choice {
        /** Lokalen Stand behalten. */
        LOCAL,
        /** Cloud-Stand übernehmen. */
        CLOUD
    }

    /**
     * Ergebnis eines Abgleichs.
     *
     * @param outcome   Art des Ergebnisses
     * @param effective Stand, der danach auf beiden Seiten gilt
     */
    public record SyncResult(Outcome outcome, SaveVersion effective) {
    }

    /**
     * Daten für den Konfliktdialog: beide divergierenden Stände mit Vorschaubild und die Vorauswahl.
     *
     * @param slot        Steckplatzname
     * @param local       lokaler Stand
     * @param cloud       Cloud-Stand
     * @param preselected Vorauswahl (neuerer Stand)
     */
    public record ConflictRequest(String slot, SaveVersion local, SaveVersion cloud, Choice preselected) {
    }

    /** Nutzerdialog für divergierende Stände. Die Engine wartet asynchron auf die Auswahl. */
    @FunctionalInterface
    public interface ConflictDialog {

        /**
         * Zeigt die beiden Versionen und liefert die Auswahl.
         *
         * @param request beide Stände und Vorauswahl
         * @return spätere Auswahl des Nutzers
         */
        CompletableFuture<Choice> choose(ConflictRequest request);
    }

    private final CloudSaveBackend backend;
    private final ConflictDialog dialog;
    private final Map<String, String> lastSyncedRevision = new ConcurrentHashMap<>();

    /**
     * Erzeugt den Anbieter.
     *
     * @param backend Cloud-Speicher
     * @param dialog  Konfliktdialog
     */
    public CloudSaveProvider(CloudSaveBackend backend, ConflictDialog dialog) {
        this.backend = Objects.requireNonNull(backend, "backend");
        this.dialog = Objects.requireNonNull(dialog, "dialog");
    }

    /**
     * Gleicht den lokalen Stand eines Steckplatzes mit der Cloud ab.
     *
     * @param slot  Steckplatzname, nicht leer
     * @param local lokaler Stand
     * @return Ergebnis, das nach einem Konflikt erst mit der Nutzerwahl fertig ist
     */
    public CompletableFuture<SyncResult> sync(String slot, SaveVersion local) {
        Objects.requireNonNull(slot, "slot");
        Objects.requireNonNull(local, "local");
        if (slot.isBlank()) {
            throw new IllegalArgumentException("slot must not be blank");
        }
        String localRevision = local.revision();
        Optional<SaveVersion> cloudStand = backend.read(slot);
        if (cloudStand.isEmpty()) {
            backend.write(slot, local);
            remember(slot, localRevision);
            return done(Outcome.UPLOADED, local);
        }
        SaveVersion cloud = cloudStand.get();
        String cloudRevision = cloud.revision();
        String base = lastSyncedRevision.get(slot);
        if (cloudRevision.equals(localRevision)) {
            remember(slot, localRevision);
            return done(Outcome.UNCHANGED, local);
        }
        if (cloudRevision.equals(base)) {
            backend.write(slot, local);
            remember(slot, localRevision);
            return done(Outcome.UPLOADED, local);
        }
        if (localRevision.equals(base)) {
            remember(slot, cloudRevision);
            return done(Outcome.DOWNLOADED, cloud);
        }
        Choice preselected = cloud.modified().isAfter(local.modified()) ? Choice.CLOUD : Choice.LOCAL;
        return dialog.choose(new ConflictRequest(slot, local, cloud, preselected)).thenApply(choice -> {
            if (choice == Choice.LOCAL) {
                backend.write(slot, local);
                remember(slot, localRevision);
                return new SyncResult(Outcome.CONFLICT_RESOLVED_LOCAL, local);
            }
            remember(slot, cloudRevision);
            return new SyncResult(Outcome.CONFLICT_RESOLVED_CLOUD, cloud);
        });
    }

    private void remember(String slot, String revision) {
        lastSyncedRevision.put(slot, revision);
    }

    private static CompletableFuture<SyncResult> done(Outcome outcome, SaveVersion effective) {
        return CompletableFuture.completedFuture(new SyncResult(outcome, effective));
    }
}
