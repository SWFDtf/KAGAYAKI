package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Frame-Scheduler auf Timeline-Semaphoren ({@code #4624}).
 *
 * <p>Ersetzt Fences pro Frame durch je eine monoton steigende {@link TimelineSemaphore} pro Queue: Frame {@code n}
 * signalisiert auf der Grafik-Queue den Wert {@code n}; bevor die CPU den Frame-Slot {@code n mod F} wieder
 * beschreibt, wartet sie auf {@code n − F} (F = Frames-in-Flight). Asynchrone Uploads laufen auf der Transfer-Queue
 * und signalisieren deren Timeline; ein Frame, der Uploads verbraucht, wartet in seinem {@link SubmitInfo2}
 * (Sync2-Stage-Mask {@link PipelineStage#VERTEX_INPUT} | {@link PipelineStage#FRAGMENT_SHADER}) auf den höchsten
 * Upload-Wert — ohne CPU-Blockade.</p>
 *
 * <p>Die Queues sind über die SPI {@link GpuQueue} angebunden ({@code vkQueueSubmit2}); mitgeliefert wird die
 * headless {@link SimulatedQueue}, die Submits in Reihenfolge auf einem eigenen Thread ausführt. Alle Zugriffe auf
 * Frame-Slots und Uploads werden dem {@link SynchronizationValidator} gemeldet.</p>
 */
public final class TimelineFrameScheduler implements AutoCloseable {

    /** Sync2-Pipeline-Stages ({@code VkPipelineStageFlagBits2}) als 64-Bit-Masken. */
    public enum PipelineStage {
        /** {@code TOP_OF_PIPE}. */
        TOP_OF_PIPE(0x1L),
        /** {@code DRAW_INDIRECT}. */
        DRAW_INDIRECT(0x2L),
        /** {@code VERTEX_INPUT}. */
        VERTEX_INPUT(0x4L),
        /** {@code VERTEX_SHADER}. */
        VERTEX_SHADER(0x8L),
        /** {@code FRAGMENT_SHADER}. */
        FRAGMENT_SHADER(0x80L),
        /** {@code COLOR_ATTACHMENT_OUTPUT}. */
        COLOR_ATTACHMENT_OUTPUT(0x400L),
        /** {@code COMPUTE_SHADER}. */
        COMPUTE_SHADER(0x800L),
        /** {@code ALL_COMMANDS}. */
        ALL_COMMANDS(0x10000L),
        /** {@code COPY} (Sync2-spezifisch). */
        COPY(0x100000000L);

        private final long mask;

        PipelineStage(long mask) {
            this.mask = mask;
        }

        /**
         * Bitmaske der Stage.
         *
         * @return Maske
         */
        public long mask() {
            return mask;
        }
    }

    /**
     * Semaphore-Operation eines Submits ({@code VkSemaphoreSubmitInfo}).
     *
     * @param semaphore Timeline-Semaphore
     * @param value     Wert
     * @param stageMask Sync2-Stage-Mask
     */
    public record SemaphoreSubmitInfo(TimelineSemaphore semaphore, long value, long stageMask) {
    }

    /**
     * Submit ({@code VkSubmitInfo2}).
     *
     * @param waits    Wartebedingungen
     * @param commands aufgezeichnete Befehle (headless als Callback)
     * @param signals  Signale nach Abschluss
     */
    public record SubmitInfo2(List<SemaphoreSubmitInfo> waits, Runnable commands, List<SemaphoreSubmitInfo> signals) {

        /**
         * Kopiert die Listen.
         *
         * @param waits    Wartebedingungen
         * @param commands Befehle
         * @param signals  Signale
         */
        public SubmitInfo2 {
            waits = List.copyOf(waits);
            Objects.requireNonNull(commands, "commands");
            signals = List.copyOf(signals);
        }
    }

    /** Queue-SPI ({@code vkQueueSubmit2}). */
    public interface GpuQueue extends AutoCloseable {

        /**
         * Name der Queue.
         *
         * @return Name
         */
        String name();

        /**
         * Reiht einen Submit ein; kehrt sofort zurück.
         *
         * @param submit Submit
         */
        void submit2(SubmitInfo2 submit);

        /** Arbeitet alle Submits ab und gibt die Queue frei. */
        @Override
        void close();
    }

    /** Headless Queue: führt Submits in Reihenfolge auf einem eigenen Daemon-Thread aus. */
    public static final class SimulatedQueue implements GpuQueue {
        private static final SubmitInfo2 POISON = new SubmitInfo2(List.of(), () -> { }, List.of());
        private final String name;
        private final LinkedBlockingQueue<SubmitInfo2> pending = new LinkedBlockingQueue<>();
        private final Thread worker;
        private volatile Throwable failure;

        /**
         * Startet die Queue.
         *
         * @param name Name
         */
        public SimulatedQueue(String name) {
            this.name = Objects.requireNonNull(name, "name");
            this.worker = new Thread(this::run, "vk-queue-" + name);
            worker.setDaemon(true);
            worker.start();
        }

        private void run() {
            while (true) {
                SubmitInfo2 submit;
                try {
                    submit = pending.take();
                } catch (InterruptedException e) {
                    return;
                }
                if (submit == POISON) {
                    return;
                }
                for (SemaphoreSubmitInfo w : submit.waits()) {
                    w.semaphore().await(w.value());
                }
                try {
                    submit.commands().run();
                } catch (RuntimeException | Error e) {
                    if (failure == null) {
                        failure = e;
                    }
                }
                for (SemaphoreSubmitInfo s : submit.signals()) {
                    s.semaphore().signal(s.value());
                }
            }
        }

        @Override
        public String name() {
            return name;
        }

        @Override
        public void submit2(SubmitInfo2 submit) {
            pending.add(Objects.requireNonNull(submit, "submit"));
        }

        /**
         * Erster in einem Submit aufgetretener Fehler.
         *
         * @return Fehler oder {@code null}
         */
        public Throwable failure() {
            return failure;
        }

        @Override
        public void close() {
            pending.add(POISON);
            try {
                worker.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    /**
     * Ein begonnener Frame.
     *
     * @param number       Frame-Nummer (ab 1)
     * @param slot         Frame-Slot {@code number mod framesInFlight}
     * @param slotResource Name der Slot-Ressourcen im Validator
     */
    public record Frame(long number, int slot, String slotResource) {
    }

    private static final long UPLOAD_WAIT_STAGES = PipelineStage.VERTEX_INPUT.mask()
            | PipelineStage.FRAGMENT_SHADER.mask();

    private final int framesInFlight;
    private final GpuQueue graphics;
    private final GpuQueue transfer;
    private final SynchronizationValidator validator;
    private final TimelineSemaphore graphicsTimeline = new TimelineSemaphore("graphics", 0);
    private final TimelineSemaphore transferTimeline = new TimelineSemaphore("transfer", 0);
    private final List<Long> uploadsForNextFrame = new ArrayList<>();
    private long frameNumber;
    private long uploadNumber;
    private long cpuWaits;
    private long maxFramesInFlight;
    private Frame open;

    /**
     * Erzeugt den Scheduler.
     *
     * @param framesInFlight Frames-in-Flight (1..8)
     * @param graphics       Grafik-Queue
     * @param transfer       Transfer-Queue (darf gleich {@code graphics} sein)
     * @param validator      Synchronization-Validator
     */
    public TimelineFrameScheduler(int framesInFlight, GpuQueue graphics, GpuQueue transfer,
                                  SynchronizationValidator validator) {
        if (framesInFlight < 1 || framesInFlight > 8) {
            throw new IllegalArgumentException("framesInFlight 1..8: " + framesInFlight);
        }
        this.framesInFlight = framesInFlight;
        this.graphics = Objects.requireNonNull(graphics, "graphics");
        this.transfer = Objects.requireNonNull(transfer, "transfer");
        this.validator = Objects.requireNonNull(validator, "validator");
    }

    /**
     * Beginnt Frame {@code n}: wartet (nur falls nötig) auf Timeline-Wert {@code n − F} und beschreibt danach den
     * Frame-Slot von der CPU aus.
     *
     * @return Frame
     * @throws IllegalStateException wenn der vorige Frame nicht abgeschickt wurde
     */
    public Frame beginFrame() {
        if (open != null) {
            throw new IllegalStateException("Frame " + open.number() + " wurde nicht abgeschickt");
        }
        long n = ++frameNumber;
        if (graphicsTimeline.await(n - framesInFlight)) {
            cpuWaits++;
        }
        int slot = (int) (n % framesInFlight);
        Frame frame = new Frame(n, slot, "frame-slot-" + slot);
        validator.hostWrite(frame.slotResource(), n);
        open = frame;
        return frame;
    }

    /**
     * Startet einen asynchronen Upload auf der Transfer-Queue; der nächste {@link #submitFrame} wartet GPU-seitig
     * darauf.
     *
     * @param copyCommands Kopierbefehle
     * @return Timeline-Wert des Uploads
     */
    public long uploadAsync(Runnable copyCommands) {
        Objects.requireNonNull(copyCommands, "copyCommands");
        long value = ++uploadNumber;
        String resource = "upload-" + value;
        transfer.submit2(new SubmitInfo2(List.of(), () -> {
            copyCommands.run();
            validator.deviceWrite(resource, value);
        }, List.of(new SemaphoreSubmitInfo(transferTimeline, value, PipelineStage.COPY.mask()))));
        uploadsForNextFrame.add(value);
        return value;
    }

    /**
     * Schickt den offenen Frame ab: wartet GPU-seitig auf seine Uploads und signalisiert Timeline-Wert {@code n}.
     *
     * @param frame    begonnener Frame
     * @param commands Frame-Befehle
     * @throws IllegalArgumentException wenn {@code frame} nicht der offene Frame ist
     */
    public void submitFrame(Frame frame, Runnable commands) {
        if (frame == null || !frame.equals(open)) {
            throw new IllegalArgumentException("Nicht der offene Frame: " + frame);
        }
        Objects.requireNonNull(commands, "commands");
        open = null;
        long[] uploads = new long[uploadsForNextFrame.size()];
        for (int i = 0; i < uploads.length; i++) {
            uploads[i] = uploadsForNextFrame.get(i);
        }
        uploadsForNextFrame.clear();
        List<SemaphoreSubmitInfo> waits = uploads.length == 0 ? List.of()
                : List.of(new SemaphoreSubmitInfo(transferTimeline, uploads[uploads.length - 1], UPLOAD_WAIT_STAGES));
        long n = frame.number();
        graphics.submit2(new SubmitInfo2(waits, () -> {
            validator.deviceReadBegin(frame.slotResource(), n);
            for (long u : uploads) {
                validator.deviceReadBegin("upload-" + u, u);
            }
            commands.run();
            for (long u : uploads) {
                validator.deviceReadEnd("upload-" + u, u);
                validator.forget("upload-" + u);
            }
            validator.deviceReadEnd(frame.slotResource(), n);
        }, List.of(new SemaphoreSubmitInfo(graphicsTimeline, n, PipelineStage.ALL_COMMANDS.mask()))));
        maxFramesInFlight = Math.max(maxFramesInFlight, n - graphicsTimeline.value());
    }

    /** Wartet, bis alle abgeschickten Frames und Uploads abgeschlossen sind. */
    public void waitIdle() {
        graphicsTimeline.await(open == null ? frameNumber : frameNumber - 1);
        transferTimeline.await(uploadNumber);
    }

    /**
     * Timeline der Grafik-Queue (Wert = zuletzt abgeschlossener Frame).
     *
     * @return Semaphore
     */
    public TimelineSemaphore graphicsTimeline() {
        return graphicsTimeline;
    }

    /**
     * Timeline der Transfer-Queue (Wert = zuletzt abgeschlossener Upload).
     *
     * @return Semaphore
     */
    public TimelineSemaphore transferTimeline() {
        return transferTimeline;
    }

    /**
     * Konfigurierte Frames-in-Flight.
     *
     * @return Anzahl
     */
    public int framesInFlight() {
        return framesInFlight;
    }

    /**
     * Anzahl der {@link #beginFrame()}-Aufrufe, bei denen die CPU tatsächlich warten musste.
     *
     * @return Anzahl
     */
    public long cpuWaits() {
        return cpuWaits;
    }

    /**
     * Höchste beobachtete Zahl gleichzeitig unfertiger Frames direkt nach einem Submit.
     *
     * @return Maximum
     */
    public long maxFramesInFlight() {
        return maxFramesInFlight;
    }

    /** Wartet auf Leerlauf; die Queues gehören dem Aufrufer. */
    @Override
    public void close() {
        waitIdle();
    }
}
