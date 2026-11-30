package de.swfdtf.net;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.SplittableRandom;
import java.util.zip.CRC32;

/**
 * Dauerhafte, offline-first Ereigniswarteschlange mit begrenzter Journal-Datei ({@code #5825}).
 *
 * <p>Jedes Ereignis erhält eine monoton steigende Sequenznummer und wird als CRC-gesicherter Datensatz an ein
 * Append-only-Journal angehängt. {@link #pump(long)} sendet unbestätigte Ereignisse gebündelt über den
 * {@link BatchSender}; erst nach erfolgreichem Versand wird ein Bestätigungsdatensatz ({@code ACK}) geschrieben, so
 * dass ein bestätigtes Ereignis nie erneut gesendet wird. Fehlgeschlagene Versuche werden mit exponentiellem Backoff
 * und „Full Jitter“ ({@code delay = random(0, min(max, base·2^n))}) wiederholt. Das Journal wird kompaktiert, sobald
 * bestätigte Datensätze die Hälfte belegen, und ist hart auf {@link Config#maxJournalBytes()} begrenzt: ein Ereignis,
 * das die Grenze überschreiten würde, wird abgelehnt ({@link #enqueue(byte[], long)} liefert {@code -1}).
 *
 * <p>Beim Öffnen wird das Journal wiedergegeben; ein abgerissener letzter Datensatz (CRC- oder Längenfehler nach
 * einem Absturz) wird abgeschnitten. Die Zeit ist virtuell ({@code nowMillis}), damit Tests 24 h Offline-Betrieb
 * deterministisch simulieren können. Die Klasse ist nicht thread-sicher.
 */
public final class DurableEventQueue implements AutoCloseable {

    /** Datensatztyp: Ereignis. */
    private static final byte TYPE_EVENT = 1;
    /** Datensatztyp: Bestätigung bis einschließlich Sequenz. */
    private static final byte TYPE_ACK = 2;
    /** Kopf: Typ (1) + Sequenz (8) + Länge (4). */
    private static final int HEADER_BYTES = 13;
    /** Fuß: CRC32 (4). */
    private static final int TRAILER_BYTES = 4;
    /** Mindestgröße des bestätigten Anteils, ab der kompaktiert wird. */
    private static final long MIN_COMPACT_BYTES = 64 * 1024;

    /**
     * SPI: liefert einen Stapel an die Gegenstelle aus.
     */
    @FunctionalInterface
    public interface BatchSender {
        /**
         * Sendet einen Stapel; kehrt nur bei vollständigem Erfolg normal zurück.
         *
         * @param batch Ereignisse in Sequenzreihenfolge
         * @throws IOException wenn der Versand fehlschlägt (z. B. offline)
         */
        void send(List<Entry> batch) throws IOException;
    }

    /**
     * Ein Ereignis der Warteschlange.
     *
     * @param sequence eindeutige, monoton steigende Sequenznummer (Idempotenz-Schlüssel)
     * @param payload Nutzdaten
     */
    public record Entry(long sequence, byte[] payload) {
    }

    /**
     * Konfiguration der Warteschlange.
     *
     * @param maxJournalBytes harte Obergrenze der Journal-Datei in Bytes
     * @param maxBatchSize maximale Ereignisse je Versand
     * @param baseDelayMillis Basisverzögerung des Backoffs
     * @param maxDelayMillis Obergrenze des Backoffs
     * @param syncOnWrite {@code true} = {@code force} nach jedem Schreiben
     */
    public record Config(long maxJournalBytes, int maxBatchSize, long baseDelayMillis, long maxDelayMillis,
                         boolean syncOnWrite) {

        /**
         * Validiert die Konfiguration.
         *
         * @throws IllegalArgumentException bei ungültigen Werten
         */
        public Config {
            if (maxJournalBytes < 1024 || maxBatchSize < 1 || baseDelayMillis < 1 || maxDelayMillis < baseDelayMillis) {
                throw new IllegalArgumentException("ungültige DurableEventQueue-Konfiguration");
            }
        }

        /**
         * Standardwerte: 5 MB Journal, 200 Ereignisse je Stapel, 1 s bis 5 min Backoff, Sync nach jedem Schreiben.
         *
         * @return Standardkonfiguration
         */
        public static Config defaults() {
            return new Config(5L * 1024 * 1024, 200, 1_000, 300_000, true);
        }
    }

    private final Path journal;
    private final Config config;
    private final BatchSender sender;
    private final SplittableRandom random;
    private final ArrayDeque<Entry> pending = new ArrayDeque<>();
    private FileChannel channel;
    private long nextSequence = 1;
    private long ackedThrough;
    private long pendingBytes;
    private int failedAttempts;
    private long nextAttemptAtMillis;
    private long deliveredCount;
    private long rejectedCount;
    private long sendAttempts;
    private long compactions;
    private long maxObservedJournalBytes;

    private DurableEventQueue(Path journal, Config config, BatchSender sender, long seed) {
        this.journal = journal;
        this.config = config;
        this.sender = sender;
        this.random = new SplittableRandom(seed);
    }

    /**
     * Öffnet (oder erzeugt) eine Warteschlange und spielt ein vorhandenes Journal wieder ein.
     *
     * @param journal Pfad der Journal-Datei
     * @param config Konfiguration
     * @param sender Versand-SPI
     * @param seed Seed des Jitter-Zufalls
     * @return geöffnete Warteschlange
     * @throws IOException bei Dateifehlern
     */
    public static DurableEventQueue open(Path journal, Config config, BatchSender sender, long seed)
            throws IOException {
        DurableEventQueue queue = new DurableEventQueue(journal, config, sender, seed);
        Path parent = journal.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        queue.channel = FileChannel.open(journal, StandardOpenOption.CREATE, StandardOpenOption.READ,
                StandardOpenOption.WRITE);
        queue.replay();
        return queue;
    }

    /**
     * Hängt ein Ereignis dauerhaft an.
     *
     * @param payload Nutzdaten (werden kopiert)
     * @param nowMillis aktuelle (virtuelle) Zeit
     * @return vergebene Sequenznummer oder {@code -1}, wenn die Journal-Grenze überschritten würde
     * @throws IOException bei Schreibfehlern
     */
    public long enqueue(byte[] payload, long nowMillis) throws IOException {
        long recordBytes = (long) HEADER_BYTES + payload.length + TRAILER_BYTES;
        if (channel.size() + recordBytes > config.maxJournalBytes()) {
            maybeCompact(true);
            if (channel.size() + recordBytes > config.maxJournalBytes()) {
                rejectedCount++;
                return -1;
            }
        }
        long sequence = nextSequence++;
        byte[] copy = payload.clone();
        appendRecord(TYPE_EVENT, sequence, copy);
        pending.addLast(new Entry(sequence, copy));
        pendingBytes += recordBytes;
        return sequence;
    }

    /**
     * Versucht – sofern der Backoff es erlaubt – einen Stapel zu senden.
     *
     * @param nowMillis aktuelle (virtuelle) Zeit
     * @return Anzahl zugestellter Ereignisse (0 bei Backoff, leerer Warteschlange oder Fehler)
     * @throws IOException bei Journal-Schreibfehlern (nicht bei Versandfehlern)
     */
    public int pump(long nowMillis) throws IOException {
        if (pending.isEmpty() || nowMillis < nextAttemptAtMillis) {
            return 0;
        }
        List<Entry> batch = new ArrayList<>(Math.min(pending.size(), config.maxBatchSize()));
        Iterator<Entry> it = pending.iterator();
        while (it.hasNext() && batch.size() < config.maxBatchSize()) {
            batch.add(it.next());
        }
        sendAttempts++;
        try {
            sender.send(List.copyOf(batch));
        } catch (IOException | RuntimeException e) {
            failedAttempts++;
            nextAttemptAtMillis = nowMillis + backoffDelayMillis(failedAttempts);
            return 0;
        }
        long last = batch.get(batch.size() - 1).sequence();
        appendRecord(TYPE_ACK, last, new byte[0]);
        ackedThrough = last;
        for (int i = 0; i < batch.size(); i++) {
            Entry e = pending.removeFirst();
            pendingBytes -= (long) HEADER_BYTES + e.payload().length + TRAILER_BYTES;
        }
        deliveredCount += batch.size();
        failedAttempts = 0;
        nextAttemptAtMillis = nowMillis;
        maybeCompact(false);
        return batch.size();
    }

    /**
     * Backoff-Verzögerung mit Full Jitter für den {@code attempt}-ten Fehlversuch.
     *
     * @param attempt Anzahl aufeinanderfolgender Fehlversuche (≥ 1)
     * @return Verzögerung in Millisekunden im Bereich {@code [1, min(max, base·2^(attempt-1))]}
     */
    long backoffDelayMillis(int attempt) {
        int shift = Math.min(Math.max(attempt - 1, 0), 30);
        long cap = Math.min(config.maxDelayMillis(), config.baseDelayMillis() << shift);
        return 1 + random.nextLong(cap);
    }

    /**
     * Obere Grenze (ohne Jitter) des Backoffs für einen Fehlversuch.
     *
     * @param attempt Anzahl aufeinanderfolgender Fehlversuche (≥ 1)
     * @return {@code min(max, base·2^(attempt-1))}
     */
    public long backoffCeilingMillis(int attempt) {
        int shift = Math.min(Math.max(attempt - 1, 0), 30);
        return Math.min(config.maxDelayMillis(), config.baseDelayMillis() << shift);
    }

    private void appendRecord(byte type, long sequence, byte[] payload) throws IOException {
        ByteBuffer buf = ByteBuffer.allocate(HEADER_BYTES + payload.length + TRAILER_BYTES);
        buf.put(type).putLong(sequence).putInt(payload.length).put(payload);
        CRC32 crc = new CRC32();
        crc.update(buf.array(), 0, HEADER_BYTES + payload.length);
        buf.putInt((int) crc.getValue());
        buf.flip();
        long pos = channel.size();
        while (buf.hasRemaining()) {
            pos += channel.write(buf, pos);
        }
        if (config.syncOnWrite()) {
            channel.force(false);
        }
        maxObservedJournalBytes = Math.max(maxObservedJournalBytes, channel.size());
    }

    private void replay() throws IOException {
        long size = channel.size();
        long pos = 0;
        List<Entry> events = new ArrayList<>();
        ByteBuffer header = ByteBuffer.allocate(HEADER_BYTES);
        while (pos + HEADER_BYTES + TRAILER_BYTES <= size) {
            header.clear();
            readFully(header, pos);
            header.flip();
            byte type = header.get();
            long sequence = header.getLong();
            int length = header.getInt();
            if ((type != TYPE_EVENT && type != TYPE_ACK) || length < 0
                    || pos + HEADER_BYTES + (long) length + TRAILER_BYTES > size) {
                break;
            }
            ByteBuffer body = ByteBuffer.allocate(length + TRAILER_BYTES);
            readFully(body, pos + HEADER_BYTES);
            body.flip();
            byte[] payload = new byte[length];
            body.get(payload);
            int storedCrc = body.getInt();
            CRC32 crc = new CRC32();
            crc.update(header.array(), 0, HEADER_BYTES);
            crc.update(payload);
            if ((int) crc.getValue() != storedCrc) {
                break;
            }
            if (type == TYPE_EVENT) {
                events.add(new Entry(sequence, payload));
                nextSequence = Math.max(nextSequence, sequence + 1);
            } else {
                ackedThrough = Math.max(ackedThrough, sequence);
            }
            pos += HEADER_BYTES + (long) length + TRAILER_BYTES;
        }
        if (pos < size) {
            channel.truncate(pos);
        }
        nextSequence = Math.max(nextSequence, ackedThrough + 1);
        for (Entry e : events) {
            if (e.sequence() > ackedThrough) {
                pending.addLast(e);
                pendingBytes += (long) HEADER_BYTES + e.payload().length + TRAILER_BYTES;
            }
        }
        maxObservedJournalBytes = channel.size();
        maybeCompact(false);
    }

    private void readFully(ByteBuffer dst, long position) throws IOException {
        long pos = position;
        while (dst.hasRemaining()) {
            int n = channel.read(dst, pos);
            if (n < 0) {
                throw new IOException("unerwartetes Journal-Ende");
            }
            pos += n;
        }
    }

    private void maybeCompact(boolean force) throws IOException {
        long size = channel.size();
        long garbage = size - pendingBytes;
        boolean worthIt = garbage >= MIN_COMPACT_BYTES && garbage * 2 >= size;
        if (!(worthIt || (force && garbage > 0))) {
            return;
        }
        Path tmp = journal.resolveSibling(journal.getFileName() + ".compact");
        try (FileChannel out = FileChannel.open(tmp, StandardOpenOption.CREATE, StandardOpenOption.WRITE,
                StandardOpenOption.TRUNCATE_EXISTING)) {
            FileChannel previous = channel;
            channel = out;
            // ACK-Marke zuerst, damit nach Neustart keine Sequenznummer doppelt vergeben wird.
            appendRecord(TYPE_ACK, ackedThrough, new byte[0]);
            for (Entry e : pending) {
                appendRecord(TYPE_EVENT, e.sequence(), e.payload());
            }
            out.force(true);
            channel = previous;
        }
        channel.close();
        Files.move(tmp, journal, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        channel = FileChannel.open(journal, StandardOpenOption.READ, StandardOpenOption.WRITE);
        compactions++;
    }

    /**
     * Anzahl noch nicht zugestellter Ereignisse.
     *
     * @return ausstehende Ereignisse
     */
    public int pendingCount() {
        return pending.size();
    }

    /**
     * Aktuelle Größe der Journal-Datei.
     *
     * @return Bytes
     * @throws IOException bei Dateifehlern
     */
    public long journalSizeBytes() throws IOException {
        return channel.size();
    }

    /**
     * Größte je beobachtete Journal-Größe seit dem Öffnen.
     *
     * @return Bytes
     */
    public long maxObservedJournalBytes() {
        return maxObservedJournalBytes;
    }

    /**
     * Zeitpunkt, ab dem {@link #pump(long)} den nächsten Versand versucht.
     *
     * @return virtuelle Zeit in Millisekunden
     */
    public long nextAttemptAtMillis() {
        return nextAttemptAtMillis;
    }

    /**
     * Aufeinanderfolgende Fehlversuche seit dem letzten Erfolg.
     *
     * @return Fehlversuche
     */
    public int failedAttempts() {
        return failedAttempts;
    }

    /**
     * In dieser Sitzung zugestellte Ereignisse.
     *
     * @return Anzahl
     */
    public long deliveredCount() {
        return deliveredCount;
    }

    /**
     * Wegen der Journal-Grenze abgelehnte Ereignisse.
     *
     * @return Anzahl
     */
    public long rejectedCount() {
        return rejectedCount;
    }

    /**
     * Versandversuche (erfolgreich und fehlgeschlagen) in dieser Sitzung.
     *
     * @return Anzahl
     */
    public long sendAttempts() {
        return sendAttempts;
    }

    /**
     * Durchgeführte Kompaktierungen in dieser Sitzung.
     *
     * @return Anzahl
     */
    public long compactions() {
        return compactions;
    }

    /**
     * Höchste bestätigte Sequenznummer.
     *
     * @return Sequenz (0 = keine)
     */
    public long ackedThrough() {
        return ackedThrough;
    }

    /**
     * Schließt die Journal-Datei.
     *
     * @throws IOException bei Dateifehlern
     */
    @Override
    public void close() throws IOException {
        channel.close();
    }
}
