package de.swfdtf.tools;

import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.UiNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Viewer für einen {@link FrameCapture} ({@code #4645}): links die Liste aller Pässe, Draws und Dispatches
 * (virtualisiert, das Mausrad scrollt), rechts die Attachments des gewählten Eintrags. Ein Klick auf einen Eintrag
 * wählt ihn, ein Klick auf ein Attachment dekodiert dessen Snapshot ({@link FrameCapture#decode}) und zeigt Format,
 * Größe sowie Wertebereich; {@link #probe(int, int)} liest einzelne Pixel.
 *
 * <p>Bei einem Befehl mit eigenem Snapshot (Aufzeichnung mit {@code drawSnapshotInterval}) zeigt der Viewer
 * dessen Zustand, sonst den Zustand am Pass-Ende. Das dekodierte Bild liegt als {@link #selectedImage()} vor; eine
 * Texturdarstellung im Studio-Fenster ist noch nicht verdrahtet, ebenso fehlt die Einbindung in das
 * {@code StudioWindowController}-Layout.</p>
 */
public final class FrameCaptureInspector extends UiNode {

    /** Höhe einer Listenzeile. */
    public static final float ROW_HEIGHT = 26.0f;

    private record Entry(String text, int passIndex, int commandIndex) {
    }

    private final FrameCapture capture;
    private final List<Entry> entries = new ArrayList<>();
    private final List<TextButton> rowButtons = new ArrayList<>();
    private final List<TextButton> attachmentButtons = new ArrayList<>();
    private final TextWidget info = new TextWidget("");
    private int firstRow;
    private int selectedEntry = -1;
    private int selectedAttachment = -1;
    private List<FrameCapture.Snapshot> shown = List.of();
    private FrameCapture.DecodedImage image;

    /**
     * Erzeugt den Viewer.
     *
     * @param capture aufgezeichneter Frame
     */
    public FrameCaptureInspector(FrameCapture capture) {
        this.capture = Objects.requireNonNull(capture, "capture");
        for (FrameCapture.Pass pass : capture.passes()) {
            entries.add(new Entry("Pass " + pass.index() + ": " + pass.name(), pass.index(), -1));
            for (int c = 0; c < pass.commands().size(); c++) {
                FrameCapture.Command cmd = pass.commands().get(c);
                String kind = cmd.kind() == FrameCapture.CommandKind.DRAW ? "Draw" : "Dispatch";
                entries.add(new Entry("  #" + cmd.index() + " " + kind + " " + cmd.label() + " (" + cmd.count() + ")",
                        pass.index(), c));
            }
        }
        info.setFontSize(16.0f);
        addChild(info);
    }

    /**
     * Liefert den Frame.
     *
     * @return Capture
     */
    public FrameCapture capture() {
        return capture;
    }

    /**
     * Liefert die Zahl der Listeneinträge (Pässe plus Befehle).
     *
     * @return Einträge
     */
    public int entryCount() {
        return entries.size();
    }

    /**
     * Liefert die Texte der aktuell sichtbaren Zeilen.
     *
     * @return Texte
     */
    public List<String> visibleRows() {
        List<String> out = new ArrayList<>();
        for (TextButton b : rowButtons) {
            if (b.isVisible()) {
                out.add(b.getText());
            }
        }
        return out;
    }

    /**
     * Liefert den ersten sichtbaren Eintrag.
     *
     * @return Index
     */
    public int firstVisibleEntry() {
        return firstRow;
    }

    /**
     * Liefert die Knöpfe der Attachments des gewählten Eintrags.
     *
     * @return Knöpfe
     */
    public List<TextButton> attachmentButtons() {
        List<TextButton> out = new ArrayList<>();
        for (int i = 0; i < shown.size(); i++) {
            out.add(attachmentButtons.get(i));
        }
        return out;
    }

    /**
     * Liefert den Text der Infozeile.
     *
     * @return Text
     */
    public String infoText() {
        return info.getSourceText();
    }

    /**
     * Liefert das zuletzt per Klick dekodierte Attachment.
     *
     * @return Bild oder {@code null}
     */
    public FrameCapture.DecodedImage selectedImage() {
        return image;
    }

    /**
     * Liest einen Pixel des gewählten Attachments.
     *
     * @param x Spalte
     * @param y Zeile
     * @return RGBA linear
     * @throws IllegalStateException wenn kein Attachment gewählt ist
     */
    public float[] probe(int x, int y) {
        if (image == null) {
            throw new IllegalStateException("Kein Attachment gewählt");
        }
        return image.pixel(x, y);
    }

    /**
     * Wählt einen Eintrag (wie ein Klick auf die Zeile).
     *
     * @param entryIndex Index der Zeile in der Gesamtliste
     */
    public void selectEntry(int entryIndex) {
        selectedEntry = Math.clamp(entryIndex, 0, entries.size() - 1);
        selectedAttachment = -1;
        image = null;
        Entry e = entries.get(selectedEntry);
        FrameCapture.Pass pass = capture.passes().get(e.passIndex());
        shown = pass.endSnapshots();
        String source = "Pass-Ende";
        if (e.commandIndex() >= 0) {
            FrameCapture.Command cmd = pass.commands().get(e.commandIndex());
            if (!cmd.snapshots().isEmpty()) {
                shown = cmd.snapshots();
                source = "nach Befehl " + cmd.index();
            }
        }
        info.setText(entries.get(selectedEntry).text().strip() + " - " + shown.size() + " Attachments (" + source
                + ")");
        layout(getBounds());
    }

    /**
     * Wählt ein Attachment des gewählten Eintrags (wie ein Klick auf den Knopf) und dekodiert es.
     *
     * @param attachmentIndex Index
     * @return dekodiertes Bild
     */
    public FrameCapture.DecodedImage selectAttachment(int attachmentIndex) {
        if (selectedEntry < 0 || attachmentIndex < 0 || attachmentIndex >= shown.size()) {
            throw new IllegalStateException("Kein passender Eintrag gewählt");
        }
        selectedAttachment = attachmentIndex;
        image = FrameCapture.decode(shown.get(attachmentIndex));
        info.setText(String.format(Locale.ROOT, "%s %s %dx%d  min %s  max %s", image.name(), image.format(),
                image.width(), image.height(), java.util.Arrays.toString(image.min()),
                java.util.Arrays.toString(image.max())));
        layout(getBounds());
        return image;
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        super.layout(resolvedBounds);
        Rect2f area = getContentBounds();
        float listWidth = area.width() * 0.5f;
        int rows = Math.max(0, (int) (area.height() / ROW_HEIGHT));
        firstRow = Math.clamp(firstRow, 0, Math.max(0, entries.size() - rows));
        while (rowButtons.size() < rows) {
            TextButton button = new TextButton("", null);
            button.setFontSize(14.0f);
            rowButtons.add(button);
            addChild(button);
        }
        for (int i = 0; i < rowButtons.size(); i++) {
            TextButton button = rowButtons.get(i);
            int entry = firstRow + i;
            boolean visible = i < rows && entry < entries.size();
            button.setVisible(visible);
            button.setEnabled(visible);
            if (visible) {
                button.setText(entries.get(entry).text());
                button.setSelected(entry == selectedEntry);
                button.setOnClick(() -> selectEntry(entry));
                button.layout(new Rect2f(area.x(), area.y() + i * ROW_HEIGHT, listWidth, ROW_HEIGHT));
            }
        }
        info.layout(new Rect2f(area.x() + listWidth + 8.0f, area.y(), area.width() - listWidth - 8.0f, 2 * ROW_HEIGHT));
        while (attachmentButtons.size() < shown.size()) {
            TextButton button = new TextButton("", null);
            button.setFontSize(14.0f);
            attachmentButtons.add(button);
            addChild(button);
        }
        for (int i = 0; i < attachmentButtons.size(); i++) {
            TextButton button = attachmentButtons.get(i);
            boolean visible = i < shown.size();
            button.setVisible(visible);
            button.setEnabled(visible);
            if (visible) {
                FrameCapture.AttachmentDesc d = shown.get(i).desc();
                int index = i;
                button.setText(d.name() + " (" + d.format() + " " + d.width() + "x" + d.height() + ")");
                button.setSelected(i == selectedAttachment);
                button.setOnClick(() -> selectAttachment(index));
                button.layout(new Rect2f(area.x() + listWidth + 8.0f, area.y() + (3 + i) * ROW_HEIGHT,
                        area.width() - listWidth - 8.0f, ROW_HEIGHT));
            }
        }
    }

    @Override
    protected boolean onMouseScroll(float lx, float ly, double scrollY) {
        firstRow -= (int) Math.signum(scrollY) * 3;
        layout(getBounds());
        return true;
    }
}
