package de.swfdtf.assets;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Transaktionale Import-Datenbank unter {@code .kagayaki/import.db} ({@code #5622}).
 *
 * <p>Verwaltet pro Quell-Asset GUID, Importer-ID/-Version, Einstellungs-Hash, Quell-Hash und erzeugte Artefakte
 * ({@link ImportRecord}). Statt H2-MVStore (neue Abhängigkeit) liegt ein eigener {@link DurableKvStore}
 * (Append-Log mit CRC32C-geschützten Transaktionsdatensätzen und atomaren Snapshots) darunter: Ein
 * {@link Batch} wird als genau ein Datensatz geschrieben und ist nach einem Absturz entweder vollständig oder gar
 * nicht vorhanden. Thread-sicher.</p>
 */
public final class ImportDatabase implements AutoCloseable {

    /** Pfad der Datenbank relativ zum Projektordner. */
    public static final String RELATIVE_PATH = ".kagayaki/import.db";

    private final DurableKvStore store;

    private ImportDatabase(DurableKvStore store) {
        this.store = store;
    }

    /**
     * Öffnet die Datenbank eines Projekts ({@code <projectRoot>/.kagayaki/import.db}).
     *
     * @param projectRoot Projektordner
     * @return geöffnete Datenbank
     * @throws IOException bei Ein-/Ausgabefehlern
     */
    public static ImportDatabase open(Path projectRoot) throws IOException {
        return openFile(projectRoot.resolve(RELATIVE_PATH));
    }

    /**
     * Öffnet eine Datenbank unter einem expliziten Dateipfad.
     *
     * @param dbFile Datenbankdatei
     * @return geöffnete Datenbank
     * @throws IOException bei Ein-/Ausgabefehlern
     */
    public static ImportDatabase openFile(Path dbFile) throws IOException {
        return new ImportDatabase(DurableKvStore.open(dbFile));
    }

    /**
     * Liest den Eintrag eines Assets.
     *
     * @param guid Asset-GUID
     * @return Eintrag, falls vorhanden
     */
    public Optional<ImportRecord> get(AssetGuid guid) {
        return store.get(guid.toString()).map(ImportRecord::decode);
    }

    /**
     * Liefert alle Einträge, nach GUID-Text sortiert.
     *
     * @return Einträge
     */
    public List<ImportRecord> records() {
        List<ImportRecord> out = new ArrayList<>();
        for (String key : store.keys()) {
            store.get(key).map(ImportRecord::decode).ifPresent(out::add);
        }
        return out;
    }

    /**
     * Liefert die Anzahl der Einträge.
     *
     * @return Anzahl
     */
    public int size() {
        return store.size();
    }

    /**
     * Startet einen transaktionalen Batch.
     *
     * @return Batch
     */
    public Batch begin() {
        return new Batch(store.begin());
    }

    /**
     * Kompaktiert die Datenbankdatei atomar.
     *
     * @throws IOException bei Ein-/Ausgabefehlern
     */
    public void compact() throws IOException {
        store.compact();
    }

    /**
     * Liefert die Anzahl beim Öffnen verworfener Bytes eines abgerissenen Batches.
     *
     * @return verworfene Bytes
     */
    public long discardedTailBytes() {
        return store.discardedTailBytes();
    }

    @Override
    public void close() throws IOException {
        store.close();
    }

    /** Atomarer Schreib-Batch über beliebig viele Einträge. */
    public static final class Batch {

        private final DurableKvStore.Transaction tx;

        private Batch(DurableKvStore.Transaction tx) {
            this.tx = tx;
        }

        /**
         * Setzt oder ersetzt einen Eintrag.
         *
         * @param record Eintrag
         * @return dieser Batch
         */
        public Batch put(ImportRecord record) {
            Objects.requireNonNull(record, "record");
            tx.put(record.guid().toString(), record.encode());
            return this;
        }

        /**
         * Entfernt einen Eintrag.
         *
         * @param guid Asset-GUID
         * @return dieser Batch
         */
        public Batch remove(AssetGuid guid) {
            tx.delete(guid.toString());
            return this;
        }

        /**
         * Liefert die Anzahl gepufferter Änderungen.
         *
         * @return Anzahl
         */
        public int size() {
            return tx.size();
        }

        /**
         * Schreibt den Batch atomar und dauerhaft.
         *
         * @throws IOException bei Ein-/Ausgabefehlern
         */
        public void commit() throws IOException {
            tx.commit();
        }

        /** Verwirft den Batch. */
        public void rollback() {
            tx.rollback();
        }
    }
}
