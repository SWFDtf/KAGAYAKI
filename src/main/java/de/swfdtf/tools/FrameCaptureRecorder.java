package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Zeichnet einen Frame als {@link FrameCapture} auf ({@code #4645}): Pässe, Draws, Dispatches und
 * Attachment-Snapshots über einen {@link AttachmentReader}.
 *
 * <p>Aufrufreihenfolge: {@link #beginFrame(String)}, je Pass {@link #beginPass}, dazwischen
 * {@link #recordDraw}/{@link #recordDispatch}, {@link #endPass()}, am Ende {@link #endFrame()}. Am Pass-Ende wird
 * jedes Attachment zurückgelesen; mit {@code drawSnapshotInterval > 0} zusätzlich nach jedem n-ten Befehl. Der
 * Recorder ist nicht thread-sicher und gehört zum Render-Thread (Rücklesen braucht dort den GL-Kontext).</p>
 */
public final class FrameCaptureRecorder {

    /** Liest den aktuellen Inhalt eines Attachments zurück. */
    @FunctionalInterface
    public interface AttachmentReader {

        /**
         * Liest ein Attachment.
         *
         * @param desc Beschreibung (Name, Format, Größe)
         * @return rohe Pixelbytes in {@code desc.format()}, Länge {@code desc.byteSize()}
         */
        byte[] read(FrameCapture.AttachmentDesc desc);
    }

    private final int drawSnapshotInterval;
    private String frameLabel;
    private long startNanos;
    private final List<FrameCapture.Pass> passes = new ArrayList<>();
    private String passName;
    private List<FrameCapture.AttachmentDesc> attachments;
    private AttachmentReader reader;
    private List<FrameCapture.Command> commands;
    private int commandIndex;
    private int sinceSnapshot;

    /**
     * Erzeugt einen Recorder.
     *
     * @param drawSnapshotInterval {@code 0}: Snapshots nur am Pass-Ende; {@code n > 0}: zusätzlich nach jedem
     *                             n-ten Befehl
     */
    public FrameCaptureRecorder(int drawSnapshotInterval) {
        if (drawSnapshotInterval < 0) {
            throw new IllegalArgumentException("drawSnapshotInterval < 0");
        }
        this.drawSnapshotInterval = drawSnapshotInterval;
    }

    /**
     * Beginnt einen Frame.
     *
     * @param label Name
     */
    public void beginFrame(String label) {
        if (frameLabel != null) {
            throw new IllegalStateException("Frame läuft bereits");
        }
        frameLabel = Objects.requireNonNull(label, "label");
        startNanos = System.nanoTime();
        passes.clear();
        commandIndex = 0;
    }

    /**
     * Beginnt einen Pass.
     *
     * @param name Name
     * @param passAttachments Attachments (leer bei Compute-Pässen)
     * @param attachmentReader Leser für die Attachments
     */
    public void beginPass(String name, List<FrameCapture.AttachmentDesc> passAttachments,
                          AttachmentReader attachmentReader) {
        requireFrame();
        if (passName != null) {
            throw new IllegalStateException("Pass läuft bereits");
        }
        passName = Objects.requireNonNull(name, "name");
        attachments = List.copyOf(passAttachments);
        reader = Objects.requireNonNull(attachmentReader, "attachmentReader");
        commands = new ArrayList<>();
        sinceSnapshot = 0;
    }

    /**
     * Zeichnet einen Draw auf.
     *
     * @param label Beschriftung
     * @param vertexCount Vertexzahl
     * @param instanceCount Instanzzahl
     * @param boundResources Namen der gebundenen Ressourcen
     */
    public void recordDraw(String label, long vertexCount, int instanceCount, List<String> boundResources) {
        record(FrameCapture.CommandKind.DRAW, label, vertexCount, instanceCount, boundResources);
    }

    /**
     * Zeichnet einen Dispatch auf.
     *
     * @param label Beschriftung
     * @param groupsX Work-Groups in X
     * @param groupsY Work-Groups in Y
     * @param groupsZ Work-Groups in Z
     * @param boundResources Namen der gebundenen Ressourcen
     */
    public void recordDispatch(String label, int groupsX, int groupsY, int groupsZ, List<String> boundResources) {
        record(FrameCapture.CommandKind.DISPATCH, label, (long) groupsX * groupsY * groupsZ, 1, boundResources);
    }

    private void record(FrameCapture.CommandKind kind, String label, long count, int instances,
                        List<String> bound) {
        if (passName == null) {
            throw new IllegalStateException("Kein Pass geöffnet");
        }
        sinceSnapshot++;
        List<FrameCapture.Snapshot> snapshots = List.of();
        if (drawSnapshotInterval > 0 && sinceSnapshot >= drawSnapshotInterval) {
            snapshots = readAll();
            sinceSnapshot = 0;
        }
        commands.add(new FrameCapture.Command(commandIndex++, kind, label, count, instances, bound, snapshots));
    }

    /** Beendet den Pass und liest alle Attachments zurück. */
    public void endPass() {
        if (passName == null) {
            throw new IllegalStateException("Kein Pass geöffnet");
        }
        List<FrameCapture.Snapshot> end = readAll();
        passes.add(new FrameCapture.Pass(passes.size(), passName, attachments, commands, end));
        passName = null;
    }

    /**
     * Beendet den Frame.
     *
     * @return das fertige Capture
     */
    public FrameCapture endFrame() {
        requireFrame();
        if (passName != null) {
            throw new IllegalStateException("Pass noch offen");
        }
        FrameCapture capture = new FrameCapture(frameLabel, passes, System.nanoTime() - startNanos);
        frameLabel = null;
        passes.clear();
        return capture;
    }

    private List<FrameCapture.Snapshot> readAll() {
        List<FrameCapture.Snapshot> out = new ArrayList<>();
        for (FrameCapture.AttachmentDesc desc : attachments) {
            out.add(new FrameCapture.Snapshot(desc, reader.read(desc)));
        }
        return out;
    }

    private void requireFrame() {
        if (frameLabel == null) {
            throw new IllegalStateException("Kein Frame geöffnet");
        }
    }
}
