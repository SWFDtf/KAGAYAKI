package de.swfdtf.state;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;
import java.util.function.LongSupplier;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/**
 * Sync-Index für Save-Slots und Timeline-Äste mit signierten Lösch-Markierungen ({@code #2237}).
 *
 * <p>Jeder Eintrag trägt eine monoton steigende Revision. Ein Löschen erzeugt einen {@link TombstoneEntry} mit
 * der gelöschten Revision, Löschzeitpunkt, Ablaufzeit (TTL) und einer HMAC-SHA256-Signatur über alle Felder.
 * Beim Abgleich gilt je ID: höhere Revision gewinnt; ein Eintrag ist nur dann sichtbar, wenn seine Revision
 * größer als die gelöschte Revision eines gültigen Tombstones ist. Ein veralteter Eintrag eines Geräts, das
 * während des Löschens offline war, kann den Slot daher nicht wiederbeleben ("Zombie-Save"); ein nach dem
 * Löschen neu angelegter Slot (höhere Revision) dagegen schon. Tombstones mit ungültiger Signatur werden
 * verworfen; abgelaufene Tombstones werden per {@link #purgeExpired()} entfernt. Alle Methoden sind
 * {@code synchronized}.</p>
 */
public final class CloudSyncManifestLog {

    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();
    private static final String HMAC = "HmacSHA256";

    /** Art des synchronisierten Objekts. */
    public enum EntryKind {
        /** Save-Slot. */
        SLOT,
        /** Timeline-Ast. */
        BRANCH
    }

    /**
     * Lebender Katalogeintrag.
     *
     * @param id             Slot- oder Ast-ID
     * @param kind           Art
     * @param revision       Revision ({@code >= 1})
     * @param contentHashHex Inhaltsadresse des Saves
     * @param modifiedMillis Änderungszeitpunkt
     * @param deviceId       schreibendes Gerät
     */
    public record CatalogEntry(String id, EntryKind kind, long revision, String contentHashHex, long modifiedMillis,
                               String deviceId) {

        /**
         * Validiert den Eintrag.
         *
         * @param id             ID
         * @param kind           Art
         * @param revision       Revision
         * @param contentHashHex Inhaltsadresse
         * @param modifiedMillis Zeitpunkt
         * @param deviceId       Gerät
         */
        public CatalogEntry {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(contentHashHex, "contentHashHex");
            Objects.requireNonNull(deviceId, "deviceId");
            if (revision < 1) {
                throw new IllegalArgumentException("revision muss >= 1 sein: " + revision);
            }
        }
    }

    /**
     * Signierte Lösch-Markierung.
     *
     * @param id              gelöschte ID
     * @param kind            Art
     * @param deletedRevision höchste gelöschte Revision
     * @param deletedAtMillis Löschzeitpunkt
     * @param expiresAtMillis Ablaufzeitpunkt (TTL)
     * @param deviceId        löschendes Gerät
     * @param signatureHex    HMAC-SHA256 über alle übrigen Felder
     */
    public record TombstoneEntry(String id, EntryKind kind, long deletedRevision, long deletedAtMillis,
                                 long expiresAtMillis, String deviceId, String signatureHex) {

        /**
         * Validiert die Markierung.
         *
         * @param id              ID
         * @param kind            Art
         * @param deletedRevision Revision
         * @param deletedAtMillis Löschzeitpunkt
         * @param expiresAtMillis Ablaufzeitpunkt
         * @param deviceId        Gerät
         * @param signatureHex    Signatur
         */
        public TombstoneEntry {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(kind, "kind");
            Objects.requireNonNull(deviceId, "deviceId");
            Objects.requireNonNull(signatureHex, "signatureHex");
        }

        /**
         * Kanonische, signierte Bytes.
         *
         * @return UTF-8-Bytes aller Felder außer der Signatur
         */
        public byte[] signedBytes() {
            return ("KTOMB1|" + id.length() + ':' + id + '|' + kind + '|' + deletedRevision + '|' + deletedAtMillis
                    + '|' + expiresAtMillis + '|' + deviceId.length() + ':' + deviceId)
                    .getBytes(StandardCharsets.UTF_8);
        }
    }

    /**
     * Übertragbarer Zustand des Sync-Index.
     *
     * @param entries    lebende Einträge
     * @param tombstones Lösch-Markierungen
     */
    public record Snapshot(List<CatalogEntry> entries, List<TombstoneEntry> tombstones) {

        /**
         * Kopiert die Listen.
         *
         * @param entries    Einträge
         * @param tombstones Tombstones
         */
        public Snapshot {
            entries = entries == null ? List.of() : List.copyOf(entries);
            tombstones = tombstones == null ? List.of() : List.copyOf(tombstones);
        }
    }

    /**
     * Ergebnis eines Abgleichs.
     *
     * @param adoptedEntries     übernommene Einträge
     * @param adoptedTombstones  übernommene Tombstones
     * @param suppressedEntries  durch Tombstones unterdrückte (veraltete) Einträge
     * @param rejectedTombstones wegen ungültiger Signatur oder Ablauf verworfene Tombstones
     */
    public record SyncResult(int adoptedEntries, int adoptedTombstones, int suppressedEntries,
                             int rejectedTombstones) {
    }

    private final String deviceId;
    private final byte[] signingKey;
    private final long ttlMillis;
    private final LongSupplier clock;
    private final Map<String, CatalogEntry> entries = new TreeMap<>();
    private final Map<String, TombstoneEntry> tombstones = new TreeMap<>();

    /**
     * Erzeugt einen leeren Sync-Index.
     *
     * @param deviceId   eigenes Gerät
     * @param signingKey gemeinsamer HMAC-Schlüssel aller Geräte eines Kontos (mindestens 16 Byte)
     * @param ttl        Lebensdauer von Tombstones
     * @param clock      Zeitquelle in Millisekunden
     */
    public CloudSyncManifestLog(String deviceId, byte[] signingKey, Duration ttl, LongSupplier clock) {
        this.deviceId = Objects.requireNonNull(deviceId, "deviceId");
        if (signingKey.length < 16) {
            throw new IllegalArgumentException("Signaturschlüssel zu kurz");
        }
        this.signingKey = signingKey.clone();
        this.ttlMillis = ttl.toMillis();
        if (ttlMillis <= 0) {
            throw new IllegalArgumentException("TTL muss positiv sein");
        }
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * Legt einen Eintrag an oder aktualisiert ihn (neue Revision, schlägt auch einen vorhandenen Tombstone).
     *
     * @param id             ID
     * @param kind           Art
     * @param contentHashHex Inhaltsadresse
     * @return neuer Eintrag
     */
    public synchronized CatalogEntry put(String id, EntryKind kind, String contentHashHex) {
        long revision = 0;
        CatalogEntry old = entries.get(id);
        if (old != null) {
            revision = old.revision();
        }
        TombstoneEntry tomb = tombstones.get(id);
        if (tomb != null) {
            revision = Math.max(revision, tomb.deletedRevision());
        }
        CatalogEntry entry = new CatalogEntry(id, kind, revision + 1, contentHashHex, clock.getAsLong(), deviceId);
        entries.put(id, entry);
        return entry;
    }

    /**
     * Löscht einen Eintrag und protokolliert einen signierten Tombstone.
     *
     * @param id ID
     * @return Tombstone, falls der Eintrag existierte
     */
    public synchronized Optional<TombstoneEntry> delete(String id) {
        CatalogEntry entry = entries.remove(id);
        if (entry == null) {
            return Optional.empty();
        }
        long now = clock.getAsLong();
        TombstoneEntry unsigned = new TombstoneEntry(id, entry.kind(), entry.revision(), now, now + ttlMillis,
                deviceId, "");
        TombstoneEntry tomb = new TombstoneEntry(id, entry.kind(), entry.revision(), now, now + ttlMillis, deviceId,
                HexFormat.of().formatHex(sign(unsigned.signedBytes())));
        tombstones.put(id, tomb);
        return Optional.of(tomb);
    }

    /**
     * Sichtbarer Katalog (lebende Einträge, sortiert nach ID).
     *
     * @return Einträge
     */
    public synchronized List<CatalogEntry> catalog() {
        return List.copyOf(entries.values());
    }

    /**
     * Prüft, ob eine ID im Katalog sichtbar ist.
     *
     * @param id ID
     * @return {@code true}, wenn lebend
     */
    public synchronized boolean contains(String id) {
        return entries.containsKey(id);
    }

    /**
     * Aktuelle Tombstones (sortiert nach ID).
     *
     * @return Tombstones
     */
    public synchronized List<TombstoneEntry> tombstones() {
        return List.copyOf(tombstones.values());
    }

    /**
     * Prüft die Signatur eines Tombstones mit dem eigenen Schlüssel.
     *
     * @param tomb Tombstone
     * @return {@code true}, wenn gültig signiert
     */
    public boolean verify(TombstoneEntry tomb) {
        byte[] expected = sign(tomb.signedBytes());
        byte[] actual;
        try {
            actual = HexFormat.of().parseHex(tomb.signatureHex());
        } catch (IllegalArgumentException e) {
            return false;
        }
        return MessageDigest.isEqual(expected, actual);
    }

    /**
     * Exportiert den Sync-Index.
     *
     * @return Schnappschuss
     */
    public synchronized Snapshot snapshot() {
        return new Snapshot(new ArrayList<>(entries.values()), new ArrayList<>(tombstones.values()));
    }

    /**
     * Übernimmt den Stand eines anderen Index (Pull).
     *
     * @param remote entfernter Schnappschuss
     * @return Abgleichsstatistik
     */
    public synchronized SyncResult mergeFrom(Snapshot remote) {
        long now = clock.getAsLong();
        int adoptedTombstones = 0;
        int rejected = 0;
        for (TombstoneEntry tomb : remote.tombstones()) {
            if (tomb.expiresAtMillis() <= now || !verify(tomb)) {
                rejected++;
                continue;
            }
            TombstoneEntry mine = tombstones.get(tomb.id());
            if (mine == null || TOMBSTONE_ORDER.compare(tomb, mine) > 0) {
                tombstones.put(tomb.id(), tomb);
                adoptedTombstones++;
            }
        }
        int adoptedEntries = 0;
        for (CatalogEntry entry : remote.entries()) {
            CatalogEntry mine = entries.get(entry.id());
            if (mine == null || ENTRY_ORDER.compare(entry, mine) > 0) {
                entries.put(entry.id(), entry);
                adoptedEntries++;
            }
        }
        int suppressed = 0;
        for (TombstoneEntry tomb : tombstones.values()) {
            CatalogEntry entry = entries.get(tomb.id());
            if (entry != null && entry.revision() <= tomb.deletedRevision()) {
                entries.remove(tomb.id());
                suppressed++;
            }
        }
        return new SyncResult(adoptedEntries, adoptedTombstones, suppressed, rejected);
    }

    /**
     * Bidirektionaler Abgleich (z. B. Gerät ↔ Cloud nach Reconnect).
     *
     * @param other Gegenstelle
     * @return Statistik der Übernahme in diesen Index
     */
    public SyncResult syncWith(CloudSyncManifestLog other) {
        SyncResult pulled = mergeFrom(other.snapshot());
        other.mergeFrom(snapshot());
        return pulled;
    }

    /**
     * Entfernt abgelaufene Tombstones.
     *
     * @return Anzahl entfernter Tombstones
     */
    public synchronized int purgeExpired() {
        long now = clock.getAsLong();
        int before = tombstones.size();
        tombstones.values().removeIf(t -> t.expiresAtMillis() <= now);
        return before - tombstones.size();
    }

    /**
     * Serialisiert den Sync-Index als JSON.
     *
     * @return JSON
     */
    public String toJson() {
        return GSON.toJson(snapshot());
    }

    /**
     * Liest einen JSON-Schnappschuss.
     *
     * @param json JSON aus {@link #toJson()}
     * @return Schnappschuss
     */
    public static Snapshot snapshotFromJson(String json) {
        Snapshot raw = GSON.fromJson(json, Snapshot.class);
        return new Snapshot(raw.entries(), raw.tombstones());
    }

    private byte[] sign(byte[] data) {
        try {
            Mac mac = Mac.getInstance(HMAC);
            mac.init(new SecretKeySpec(signingKey, HMAC));
            return mac.doFinal(data);
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HMAC-SHA256 nicht verfügbar", e);
        }
    }

    private static final Comparator<CatalogEntry> ENTRY_ORDER = Comparator
            .comparingLong(CatalogEntry::revision)
            .thenComparingLong(CatalogEntry::modifiedMillis)
            .thenComparing(CatalogEntry::deviceId)
            .thenComparing(CatalogEntry::contentHashHex);

    private static final Comparator<TombstoneEntry> TOMBSTONE_ORDER = Comparator
            .comparingLong(TombstoneEntry::deletedRevision)
            .thenComparingLong(TombstoneEntry::deletedAtMillis)
            .thenComparing(TombstoneEntry::deviceId);
}
