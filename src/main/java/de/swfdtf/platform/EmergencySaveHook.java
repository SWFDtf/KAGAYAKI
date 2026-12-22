package de.swfdtf.platform;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.time.Duration;
import java.util.Objects;

/**
 * Notsicherung beim Wechsel in den Hintergrund ({@code #5476}).
 *
 * <p>Die Methode {@link #onBackground()} kehrt erst zurück, wenn der Schnellspeicherstand vollständig auf dem
 * Datenträger liegt. Ablauf: Bytes erzeugen, in eine Temp-Datei im Zielverzeichnis schreiben, {@code force(true)},
 * danach atomar per {@code ATOMIC_MOVE} über das Ziel verschieben. Liegt die Gesamtdauer über dem Zeitbudget, wird
 * die Temp-Datei verworfen und der bisherige Stand bleibt unverändert. Ein Fehler wirkt genauso.</p>
 *
 * <p>Der Encoder ist bewusst ein Callback: Dieses Paket darf nur von {@code core} abhängen, der eigentliche
 * Spielstand-Codec liegt in {@code state}.</p>
 */
public final class EmergencySaveHook {

    /** Erzeugt die Bytes des Schnellspeicherstands im Hintergrundmoment. */
    @FunctionalInterface
    public interface Encoder {

        /**
         * Kodiert den aktuellen Spielzustand.
         *
         * @return vollständige Speicherdatei als Bytes
         * @throws IOException wenn die Kodierung fehlschlägt
         */
        byte[] encode() throws IOException;
    }

    /** Ausgang einer Notsicherung. */
    public enum Outcome {
        /** Neuer Stand liegt vollständig und atomar auf dem Ziel. */
        SAVED,
        /** Zeitbudget überschritten; der vorherige Stand blieb unverändert. */
        OVERRUN,
        /** Kodierung oder Schreiben fehlgeschlagen; der vorherige Stand blieb unverändert. */
        FAILED
    }

    /**
     * Ergebnis eines Hintergrundwechsels.
     *
     * @param outcome      Ausgang der Notsicherung
     * @param elapsedNanos gemessene Gesamtdauer in Nanosekunden
     */
    public record Result(Outcome outcome, long elapsedNanos) {
    }

    private final Path target;
    private final Encoder encoder;
    private final long budgetNanos;
    private final MonotonicClock clock;

    /**
     * Erzeugt die Notsicherung.
     *
     * @param target Zieldatei des Schnellspeicherstands; das Verzeichnis muss beschreibbar sein
     * @param encoder erzeugt die Bytes des Spielstands
     * @param budget zulässige Gesamtdauer; muss positiv sein (z. B. das OS-Zeitbudget beim Hintergrundwechsel)
     * @param clock monotone Uhr zur Zeitmessung
     */
    public EmergencySaveHook(Path target, Encoder encoder, Duration budget, MonotonicClock clock) {
        this.target = Objects.requireNonNull(target, "target").toAbsolutePath();
        this.encoder = Objects.requireNonNull(encoder, "encoder");
        Objects.requireNonNull(budget, "budget");
        if (budget.isNegative() || budget.isZero()) {
            throw new IllegalArgumentException("budget must be positive: " + budget);
        }
        this.budgetNanos = budget.toNanos();
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * Führt die Notsicherung synchron aus. Ruft der Host dies beim Hintergrundwechsel auf, ist danach der Stand
     * auf dem Datenträger, bevor das Betriebssystem den Prozess beenden darf.
     *
     * @return Ausgang und gemessene Dauer; wirft keine Ausnahme
     */
    public Result onBackground() {
        long start = clock.nanoTime();
        Path tempFile = null;
        try {
            byte[] bytes = encoder.encode();
            Path dir = target.getParent();
            Files.createDirectories(dir);
            tempFile = Files.createTempFile(dir, target.getFileName() + ".", ".tmp");
            try (FileChannel channel = FileChannel.open(tempFile,
                    StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING)) {
                ByteBuffer buffer = ByteBuffer.wrap(bytes);
                while (buffer.hasRemaining()) {
                    channel.write(buffer);
                }
                channel.force(true);
            }
            long elapsed = clock.nanoTime() - start;
            if (elapsed > budgetNanos) {
                return new Result(Outcome.OVERRUN, elapsed);
            }
            Files.move(tempFile, target, StandardCopyOption.ATOMIC_MOVE);
            tempFile = null;
            return new Result(Outcome.SAVED, clock.nanoTime() - start);
        } catch (IOException | RuntimeException ex) {
            return new Result(Outcome.FAILED, clock.nanoTime() - start);
        } finally {
            deleteQuietly(tempFile);
        }
    }

    private static void deleteQuietly(Path file) {
        if (file == null) {
            return;
        }
        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            // Temp-Datei bleibt im Zielverzeichnis liegen; der Stand selbst ist davon nicht betroffen.
        }
    }
}
