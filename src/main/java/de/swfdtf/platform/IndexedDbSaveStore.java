package de.swfdtf.platform;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Consumer;

/**
 * IndexedDB-Spielstandspeicher: persistiert Spielstände und Einstellungen im Browser transaktional und erkennt
 * Quota-Überschreitungen frühzeitig ({@code #5438}).
 *
 * <p>Spielstände liegen im Object-Store {@value #SAVES}, Einstellungen im Store {@value #SETTINGS}. Jeder
 * Schreibvorgang ist eine einzelne Transaktion (alles oder nichts). Vor dem Öffnen der Transaktion wird die
 * Speicherschätzung des Backends mit der Größe der neuen Daten verglichen: Würde die Quota überschritten, wird
 * nichts geschrieben und eine Spielmeldung abgesetzt ({@link Result#QUOTA_EXCEEDED}); ab
 * {@value #LOW_SPACE_PERCENT} % Belegung meldet {@link Result#SAVED_LOW_SPACE} eine Warnung. Meldet das Backend
 * erst beim Commit einen {@link QuotaExceededException}, wird derselbe Pfad genommen. Nicht thread-sicher je
 * Instanz; der Inhalt liegt im Backend und übersteht ein Neuladen der Seite.</p>
 */
public final class IndexedDbSaveStore {

    /** Object-Store der Spielstände. */
    public static final String SAVES = "saves";
    /** Object-Store der Einstellungen. */
    public static final String SETTINGS = "settings";
    /** Belegung in Prozent, ab der gewarnt wird. */
    public static final int LOW_SPACE_PERCENT = 90;

    private static final String SETTINGS_KEY = "settings";

    /** Ausgang eines Schreibvorgangs. */
    public enum Result {
        /** Gespeichert. */
        SAVED,
        /** Gespeichert, aber der Speicher wird knapp (Warnung wurde gemeldet). */
        SAVED_LOW_SPACE,
        /** Nichts gespeichert, weil die Quota überschritten würde (Meldung wurde abgesetzt). */
        QUOTA_EXCEEDED
    }

    private final IndexedDbBackend backend;
    private final Consumer<String> gameMessages;

    /**
     * Erzeugt den Speicher.
     *
     * @param backend      IndexedDB-Backend
     * @param gameMessages Senke für Spielmeldungen an den Spieler
     */
    public IndexedDbSaveStore(IndexedDbBackend backend, Consumer<String> gameMessages) {
        this.backend = Objects.requireNonNull(backend, "backend");
        this.gameMessages = Objects.requireNonNull(gameMessages, "gameMessages");
    }

    /**
     * Speichert einen Spielstand.
     *
     * @param slotId Slot-Kennung
     * @param data   serialisierter Spielstand
     * @return Ausgang
     * @throws IOException bei Backend-Fehlern außer Quota
     */
    public Result save(String slotId, byte[] data) throws IOException {
        return saveAll(Map.of(slotId, data));
    }

    /**
     * Speichert mehrere Spielstände in einer einzigen Transaktion.
     *
     * @param slots Slot-Kennung auf Daten
     * @return Ausgang
     * @throws IOException bei Backend-Fehlern außer Quota
     */
    public Result saveAll(Map<String, byte[]> slots) throws IOException {
        return write(SAVES, slots);
    }

    /**
     * Lädt einen Spielstand.
     *
     * @param slotId Slot-Kennung
     * @return Daten oder leer
     * @throws IOException bei Backend-Fehlern
     */
    public Optional<byte[]> load(String slotId) throws IOException {
        try (IndexedDbBackend.Transaction tx = backend.begin()) {
            return Optional.ofNullable(tx.get(SAVES, slotId));
        }
    }

    /**
     * Alle vorhandenen Slot-Kennungen.
     *
     * @return sortierte Kennungen
     * @throws IOException bei Backend-Fehlern
     */
    public List<String> slotIds() throws IOException {
        try (IndexedDbBackend.Transaction tx = backend.begin()) {
            return tx.keys(SAVES).stream().sorted().toList();
        }
    }

    /**
     * Löscht einen Spielstand.
     *
     * @param slotId Slot-Kennung
     * @throws IOException bei Backend-Fehlern
     */
    public void delete(String slotId) throws IOException {
        try (IndexedDbBackend.Transaction tx = backend.begin()) {
            tx.delete(SAVES, slotId);
            tx.commit();
        }
    }

    /**
     * Speichert die Einstellungen.
     *
     * @param settings serialisierte Einstellungen
     * @return Ausgang
     * @throws IOException bei Backend-Fehlern außer Quota
     */
    public Result saveSettings(byte[] settings) throws IOException {
        return write(SETTINGS, Map.of(SETTINGS_KEY, settings));
    }

    /**
     * Lädt die Einstellungen.
     *
     * @return Daten oder leer
     * @throws IOException bei Backend-Fehlern
     */
    public Optional<byte[]> loadSettings() throws IOException {
        try (IndexedDbBackend.Transaction tx = backend.begin()) {
            return Optional.ofNullable(tx.get(SETTINGS, SETTINGS_KEY));
        }
    }

    private Result write(String store, Map<String, byte[]> values) throws IOException {
        long pending = 0;
        for (Map.Entry<String, byte[]> e : values.entrySet()) {
            pending += e.getKey().length() + e.getValue().length;
        }
        IndexedDbBackend.StorageEstimate estimate = backend.estimate();
        long projected = estimate.usage() + pending;
        if (projected > estimate.quota()) {
            return quotaExceeded(projected, estimate.quota());
        }
        try (IndexedDbBackend.Transaction tx = backend.begin()) {
            for (Map.Entry<String, byte[]> e : values.entrySet()) {
                tx.put(store, e.getKey(), e.getValue());
            }
            tx.commit();
        } catch (QuotaExceededException ex) {
            return quotaExceeded(projected, estimate.quota());
        }
        if (projected * 100 >= estimate.quota() * LOW_SPACE_PERCENT) {
            gameMessages.accept("Speicher fast voll (" + projected * 100 / estimate.quota()
                    + " %): Bitte alte Spielstände löschen.");
            return Result.SAVED_LOW_SPACE;
        }
        return Result.SAVED;
    }

    private Result quotaExceeded(long projected, long quota) {
        gameMessages.accept("Speichern nicht möglich: Browser-Speicher voll (" + projected + " von " + quota
                + " Bytes). Bitte alte Spielstände löschen.");
        return Result.QUOTA_EXCEEDED;
    }
}
