package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Pose-Bibliothek mit Drag-and-Drop auf die Zeitleiste und auf Charakter-Slots ({@code #1315}).
 *
 * <p>Ein Drop erzeugt eine {@code show}-Spur (Art {@link SceneTimeline.TrackKind#CHARACTER} ohne Eigenschaft,
 * Ziel = vollständiger {@code show}-Ausdruck) und je eine Keyframe-Spur für {@code xpos}, {@code ypos},
 * {@code zoom}, {@code rotate} und {@code alpha}. Auf der Zeitleiste gilt die Drop-Position (auf 0,05 s
 * gerastet), auf einem Slot der Abspielkopf. Der Tint steht im {@code show}-Ausdruck.</p>
 */
public final class PoseLibraryPanel extends DragGroup {

    private static final float ITEM = 32.0f;
    private static final float SIDEBAR = 120.0f;
    private static final double GRID = 0.05;

    private final SceneTimeline timeline;
    private final DopeSheetView sheet;
    private final DragItem dropZone = new DragItem("pose-timeline", null).setDropTarget(true).setDraggable(false);
    private final Map<DragItem, String> slots = new LinkedHashMap<>();
    private final List<DragItem> poses = new ArrayList<>();
    private float pixelsPerSecond = 100.0f;

    /**
     * Wiederverwendbare Charakter-Kombination.
     *
     * @param name       Name
     * @param character  Bild-Tag
     * @param expression Ausdruck
     * @param outfit     Outfit
     * @param xpos       X
     * @param ypos       Y
     * @param zoom       Zoom
     * @param rotate     Drehung in Grad
     * @param alpha      Deckkraft
     * @param tint       Shader-Tint als Hex-Farbe oder leer
     */
    public record Pose(String name, String character, String expression, String outfit, float xpos, float ypos,
                       float zoom, float rotate, float alpha, String tint) {

        /** Prüft die Texte. */
        public Pose {
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(character, "character");
            Objects.requireNonNull(expression, "expression");
            Objects.requireNonNull(outfit, "outfit");
            Objects.requireNonNull(tint, "tint");
        }

        /**
         * Liefert den {@code show}-Ausdruck für einen Charakter.
         *
         * @param tag Bild-Tag
         * @return Ausdruck
         */
        public String showExpression(String tag) {
            String base = String.join(" ", "show", tag, expression, outfit).strip().replaceAll(" +", " ");
            return tint.isEmpty() ? base : base + " tint \"" + tint + "\"";
        }
    }

    /**
     * Erzeugt die Bibliothek.
     *
     * @param timeline Zielzeitleiste
     * @param sheet    Dope-Sheet derselben Zeitleiste
     */
    public PoseLibraryPanel(SceneTimeline timeline, DopeSheetView sheet) {
        this.timeline = Objects.requireNonNull(timeline, "timeline");
        this.sheet = Objects.requireNonNull(sheet, "sheet");
        dropZone.setOnDrop((dragged, target) -> {
            float x = dragged.getBounds().centerX() - sheet.keyX(0.0);
            double time = Math.round(Math.max(0.0f, x) / pixelsPerSecond / GRID) * GRID;
            apply((Pose) dragged.getPayload(), ((Pose) dragged.getPayload()).character(), time);
        });
        dropZone.setAlpha(0.0f);
        dropZone.setVisible(false);
        addChild(sheet);
        addDragItem(dropZone);
    }

    @Override
    public boolean dispatchMouseDown(float lx, float ly, int button) {
        boolean handled = super.dispatchMouseDown(lx, ly, button);
        // Die unsichtbare Ablagefläche nur während eines Zugs aktivieren, sonst verdeckt sie das Dope-Sheet.
        dropZone.setVisible(getActiveDraggedItem() != null);
        return handled;
    }

    @Override
    public boolean dispatchMouseUp(float lx, float ly, int button) {
        boolean handled = super.dispatchMouseUp(lx, ly, button);
        dropZone.setVisible(getActiveDraggedItem() != null);
        return handled;
    }

    /**
     * Setzt den Zeitmaßstab für Dope-Sheet und Drop.
     *
     * @param value Pixel je Sekunde
     */
    public void setPixelsPerSecond(float value) {
        pixelsPerSecond = Math.max(1.0f, value);
        sheet.setPixelsPerSecond(pixelsPerSecond);
    }

    /**
     * Fügt eine Pose als ziehbaren Eintrag hinzu.
     *
     * @param pose Pose
     * @return Eintrag
     */
    public DragItem addPose(Pose pose) {
        DragItem item = new DragItem("pose-" + pose.name(), pose).setSnappable(false);
        poses.add(item);
        addDragItem(item);
        return item;
    }

    /**
     * Fügt einen Charakter-Slot hinzu.
     *
     * @param character Bild-Tag
     * @return Slot
     */
    public DragItem addCharacterSlot(String character) {
        DragItem slot = new DragItem("slot-" + character, character).setDropTarget(true).setDraggable(false);
        slot.setOnDrop((dragged, target) -> apply((Pose) dragged.getPayload(), character, sheet.playhead()));
        slots.put(slot, character);
        addDragItem(slot);
        return slot;
    }

    /**
     * Legt eine Pose ab.
     *
     * @param pose      Pose
     * @param character Bild-Tag
     * @param time      Sekunden
     */
    public void apply(Pose pose, String character, double time) {
        track(pose.showExpression(character), null).add(time, 0.0f);
        track(character, "xpos").add(time, pose.xpos());
        track(character, "ypos").add(time, pose.ypos());
        track(character, "zoom").add(time, pose.zoom());
        track(character, "rotate").add(time, pose.rotate());
        track(character, "alpha").add(time, pose.alpha());
        poses.forEach(this::resetPosition);
    }

    private SceneTimeline.Track track(String target, String property) {
        return timeline.tracks().stream()
                .filter(t -> t.target().equals(target) && Objects.equals(t.property(), property))
                .findFirst()
                .orElseGet(() -> timeline.addTrack(SceneTimeline.TrackKind.CHARACTER, target, property));
    }

    private void resetPosition(DragItem item) {
        Rect2f area = getContentBounds();
        float y = area.y() + poses.indexOf(item) * (ITEM + 4.0f);
        item.layout(new Rect2f(area.x(), y, ITEM, ITEM));
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        setBounds(resolvedBounds);
        Rect2f area = getContentBounds();
        Rect2f timelineArea = new Rect2f(area.x() + SIDEBAR, area.y(), area.width() - SIDEBAR,
                area.height() - ITEM - 4.0f);
        sheet.layout(timelineArea);
        dropZone.layout(timelineArea);
        poses.forEach(this::resetPosition);
        float x = timelineArea.x();
        for (DragItem slot : slots.keySet()) {
            slot.layout(new Rect2f(x, area.y() + area.height() - ITEM, ITEM * 2, ITEM));
            x += ITEM * 2 + 4.0f;
        }
    }
}
