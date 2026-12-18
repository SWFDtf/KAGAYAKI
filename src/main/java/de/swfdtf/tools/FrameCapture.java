package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Aufgezeichneter GPU-Frame ({@code #4645}): geordnete Liste aller Pässe mit ihren Draws und Dispatches sowie
 * Ressourcen-Snapshots (Attachments am Pass-Ende, optional nach einzelnen Draws).
 *
 * <p>Ein Capture ist unveränderlich und enthält die rohen Rücklesebytes der Attachments im jeweiligen
 * {@link AttachmentFormat}; die Dekodierung zur Anzeige übernimmt {@link #decode(Snapshot)}.</p>
 */
public final class FrameCapture {

    /** Art eines Befehls im Pass. */
    public enum CommandKind {
        /** Zeichenaufruf. */
        DRAW,
        /** Compute-Dispatch. */
        DISPATCH
    }

    /**
     * Beschreibung eines Attachments.
     *
     * @param name Name im Pass (z. B. {@code albedo})
     * @param format Pixelformat
     * @param width Breite
     * @param height Höhe
     */
    public record AttachmentDesc(String name, AttachmentFormat format, int width, int height) {

        /** Prüft die Angaben. */
        public AttachmentDesc {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(format, "format");
            if (width <= 0 || height <= 0) {
                throw new IllegalArgumentException("Attachmentgröße muss > 0 sein");
            }
        }

        /**
         * Liefert die erwartete Bytezahl eines Snapshots.
         *
         * @return Bytes
         */
        public int byteSize() {
            return Math.multiplyExact(Math.multiplyExact(width, height), format.bytesPerPixel());
        }
    }

    /**
     * Rohdaten eines Attachments zu einem Zeitpunkt.
     *
     * @param desc Beschreibung
     * @param data rohe Pixelbytes (Zeile 0 zuerst, wie zurückgelesen)
     */
    public record Snapshot(AttachmentDesc desc, byte[] data) {

        /** Prüft die Datenlänge und kopiert die Bytes. */
        public Snapshot {
            Objects.requireNonNull(desc, "desc");
            if (data.length != desc.byteSize()) {
                throw new IllegalArgumentException("Snapshot " + desc.name() + ": " + data.length + " Bytes, erwartet "
                        + desc.byteSize());
            }
            data = data.clone();
        }

        /**
         * Liefert eine Kopie der Pixelbytes.
         *
         * @return Kopie
         */
        @Override
        public byte[] data() {
            return data.clone();
        }
    }

    /**
     * Ein Draw oder Dispatch.
     *
     * @param index laufende Nummer im Frame (über alle Pässe)
     * @param kind Art
     * @param label Beschriftung
     * @param count Vertexzahl (Draw) bzw. Gesamtzahl der Work-Groups (Dispatch)
     * @param instances Instanzzahl (Draw) bzw. {@code 1}
     * @param boundResources Namen der gebundenen Ressourcen
     * @param snapshots Attachment-Snapshots direkt nach diesem Befehl (leer, wenn nicht aufgezeichnet)
     */
    public record Command(int index, CommandKind kind, String label, long count, int instances,
                          List<String> boundResources, List<Snapshot> snapshots) {

        /** Kopiert die Listen. */
        public Command {
            boundResources = List.copyOf(boundResources);
            snapshots = List.copyOf(snapshots);
        }
    }

    /**
     * Ein Render- oder Compute-Pass.
     *
     * @param index Nummer im Frame
     * @param name Name
     * @param attachments Attachments (leer bei reinen Compute-Pässen)
     * @param commands Befehle in Aufzeichnungsreihenfolge
     * @param endSnapshots Snapshots aller Attachments am Pass-Ende
     */
    public record Pass(int index, String name, List<AttachmentDesc> attachments, List<Command> commands,
                       List<Snapshot> endSnapshots) {

        /** Kopiert die Listen. */
        public Pass {
            attachments = List.copyOf(attachments);
            commands = List.copyOf(commands);
            endSnapshots = List.copyOf(endSnapshots);
        }
    }

    /**
     * Dekodiertes Attachment für die Anzeige.
     *
     * @param name Attachmentname
     * @param format Quellformat
     * @param width Breite
     * @param height Höhe
     * @param rgba8 Anzeigebild RGBA8 (Gamma-kodiert, Tiefe als Grauwert min..max)
     * @param min kleinster dekodierter Wert je Kanal (R, G, B, A)
     * @param max größter dekodierter Wert je Kanal
     * @param values dekodierte lineare Werte {@code width·height·4} (R, G, B, A)
     */
    public record DecodedImage(String name, AttachmentFormat format, int width, int height, byte[] rgba8,
                               float[] min, float[] max, float[] values) {

        /**
         * Liest einen dekodierten Pixelwert.
         *
         * @param x Spalte
         * @param y Zeile (0 = erste zurückgelesene Zeile)
         * @return vier Werte (R, G, B, A)
         */
        public float[] pixel(int x, int y) {
            int o = (y * width + x) * 4;
            return new float[] {values[o], values[o + 1], values[o + 2], values[o + 3]};
        }
    }

    private final String label;
    private final List<Pass> passes;
    private final long captureNanos;

    /**
     * Erzeugt ein Capture.
     *
     * @param label Name des Frames
     * @param passes Pässe in Reihenfolge
     * @param captureNanos Dauer der Aufzeichnung inklusive Rücklesen in Nanosekunden
     */
    public FrameCapture(String label, List<Pass> passes, long captureNanos) {
        this.label = Objects.requireNonNull(label, "label");
        this.passes = List.copyOf(passes);
        this.captureNanos = captureNanos;
    }

    /**
     * Liefert den Namen.
     *
     * @return Name
     */
    public String label() {
        return label;
    }

    /**
     * Liefert die Pässe.
     *
     * @return Pässe
     */
    public List<Pass> passes() {
        return passes;
    }

    /**
     * Liefert die Dauer der Aufzeichnung.
     *
     * @return Nanosekunden
     */
    public long captureNanos() {
        return captureNanos;
    }

    /**
     * Zählt alle Draws.
     *
     * @return Draws
     */
    public int drawCount() {
        return count(CommandKind.DRAW);
    }

    /**
     * Zählt alle Dispatches.
     *
     * @return Dispatches
     */
    public int dispatchCount() {
        return count(CommandKind.DISPATCH);
    }

    private int count(CommandKind kind) {
        int n = 0;
        for (Pass p : passes) {
            for (Command c : p.commands()) {
                if (c.kind() == kind) {
                    n++;
                }
            }
        }
        return n;
    }

    /**
     * Liefert alle Befehle in Frame-Reihenfolge.
     *
     * @return Befehle
     */
    public List<Command> commands() {
        List<Command> all = new ArrayList<>();
        for (Pass p : passes) {
            all.addAll(p.commands());
        }
        return all;
    }

    /**
     * Dekodiert einen Snapshot für die Anzeige.
     *
     * @param snapshot Snapshot
     * @return dekodiertes Bild
     */
    public static DecodedImage decode(Snapshot snapshot) {
        AttachmentDesc d = snapshot.desc();
        byte[] raw = snapshot.data();
        int pixels = d.width() * d.height();
        float[] values = new float[pixels * 4];
        float[] min = {Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY,
            Float.POSITIVE_INFINITY};
        float[] max = {Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY,
            Float.NEGATIVE_INFINITY};
        float[] px = new float[4];
        for (int p = 0; p < pixels; p++) {
            d.format().decode(raw, p, px);
            for (int c = 0; c < 4; c++) {
                values[p * 4 + c] = px[c];
                min[c] = Math.min(min[c], px[c]);
                max[c] = Math.max(max[c], px[c]);
            }
        }
        byte[] rgba8 = new byte[pixels * 4];
        AttachmentFormat f = d.format();
        float range = max[0] - min[0];
        for (int p = 0; p < pixels; p++) {
            for (int c = 0; c < 4; c++) {
                float v = values[p * 4 + c];
                float shown;
                if (f.isDepth()) {
                    shown = c == 3 ? 1f : range > 0 ? (v - min[0]) / range : 0f;
                } else if (f == AttachmentFormat.RGBA8_SRGB && c < 3) {
                    shown = AttachmentFormat.linearToSrgb(v);
                } else if (c < 3 && f.isFloat()) {
                    shown = AttachmentFormat.linearToSrgb(v);
                } else {
                    shown = v;
                }
                if (f.channels() == 1 && !f.isDepth() && c < 3) {
                    shown = f.isFloat() ? AttachmentFormat.linearToSrgb(values[p * 4]) : values[p * 4];
                }
                rgba8[p * 4 + c] = (byte) Math.round(Math.max(0f, Math.min(1f, shown)) * 255f);
            }
        }
        return new DecodedImage(d.name(), f, d.width(), d.height(), rgba8, min, max, values);
    }
}
