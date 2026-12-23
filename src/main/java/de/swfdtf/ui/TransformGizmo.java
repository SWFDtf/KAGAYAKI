package de.swfdtf.ui;

import de.swfdtf.core.PieceTable;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Transform2D;
import org.lwjgl.glfw.GLFW;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Transformations-Gizmo auf dem Live-Canvas ({@code #1294}): Verschieben, Drehen, Skalieren und Pivot per Maus;
 * beim Loslassen werden die exakten Werte in den ATL-Block des aktiven AST-Knotens geschrieben.
 */
public final class TransformGizmo extends UiNode {

    /** Griffarten. */
    public enum Handle {
        /** Verschieben (Fläche). */
        MOVE,
        /** Drehen (Griff über dem Pivot). */
        ROTATE,
        /** Skalieren (Eckgriff). */
        SCALE,
        /** Pivot-Punkt. */
        PIVOT
    }

    /** Abstand des Drehgriffs über dem Pivot. */
    public static final float ROTATE_ARM = 80.0f;
    private static final float GRAB = 10.0f;
    private static final Pattern INTERPOLATION = Pattern.compile(
            "^(linear|ease|easein|easeout|warp|pause|block|parallel|choice|repeat|on|contains)\\b.*");

    private Transform2D pose = new Transform2D();
    private float width;
    private float height;
    private SplitEditorDocument document;
    private int nodeLine;
    private Handle active;
    private Handle changed;
    private float startX;
    private float startY;
    private Transform2D startPose;

    /** Erzeugt ein Gizmo. */
    public TransformGizmo() {
        setFocusable(true);
    }

    /**
     * Wählt das Ziel.
     *
     * @param current    aktuelle Pose ({@code xpos}/{@code ypos} = Pivot-Position)
     * @param nodeWidth  Breite des Sprites
     * @param nodeHeight Höhe des Sprites
     * @param source     Skript
     * @param line       1-basierte Zeile des aktiven AST-Knotens ({@code transform} oder {@code show})
     */
    public void attach(Transform2D current, float nodeWidth, float nodeHeight, SplitEditorDocument source, int line) {
        pose = current.copy();
        width = nodeWidth;
        height = nodeHeight;
        document = source;
        nodeLine = line;
        active = null;
    }

    /**
     * Liefert die aktuelle Pose.
     *
     * @return Kopie
     */
    public Transform2D pose() {
        return pose.copy();
    }

    /**
     * Liefert die Lage eines Griffs relativ zum Gizmo-Ursprung.
     *
     * @param handle Griff
     * @return Punkt als Rechteck der Größe null
     */
    public Rect2f handleAt(Handle handle) {
        float x = getBounds().x() + pose.getXpos();
        float y = getBounds().y() + pose.getYpos();
        double angle = Math.toRadians(pose.getRotate());
        return switch (handle) {
            case PIVOT -> new Rect2f(x, y, 0, 0);
            case ROTATE -> new Rect2f(x + (float) Math.sin(angle) * ROTATE_ARM,
                    y - (float) Math.cos(angle) * ROTATE_ARM, 0, 0);
            case SCALE -> new Rect2f(x + width * pose.getZoom() / 2, y + height * pose.getZoom() / 2, 0, 0);
            case MOVE -> new Rect2f(x + width * pose.getZoom() / 4, y, 0, 0);
        };
    }

    private boolean near(Handle handle, float lx, float ly) {
        Rect2f at = handleAt(handle);
        return Math.hypot(lx - at.x(), ly - at.y()) <= GRAB;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || document == null) {
            return false;
        }
        active = null;
        for (Handle handle : new Handle[]{Handle.PIVOT, Handle.ROTATE, Handle.SCALE}) {
            if (active == null && near(handle, lx, ly)) {
                active = handle;
            }
        }
        Rect2f pivot = handleAt(Handle.PIVOT);
        if (active == null && Math.abs(lx - pivot.x()) <= width * pose.getZoom() / 2
                && Math.abs(ly - pivot.y()) <= height * pose.getZoom() / 2) {
            active = Handle.MOVE;
        }
        startX = lx;
        startY = ly;
        startPose = pose.copy();
        changed = null;
        return active != null;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        if (active == null) {
            return;
        }
        float px = getBounds().x() + startPose.getXpos();
        float py = getBounds().y() + startPose.getYpos();
        switch (active) {
            case MOVE -> {
                pose.setXpos(startPose.getXpos() + lx - startX);
                pose.setYpos(startPose.getYpos() + ly - startY);
            }
            case ROTATE -> {
                double delta = Math.toDegrees(Math.atan2(ly - py, lx - px) - Math.atan2(startY - py, startX - px));
                delta = delta > 180 ? delta - 360 : delta < -180 ? delta + 360 : delta;
                pose.setRotate(startPose.getRotate() + (float) delta);
            }
            case SCALE -> pose.setZoom(startPose.getZoom() * (float) (Math.hypot(lx - px, ly - py)
                    / Math.max(1.0, Math.hypot(startX - px, startY - py))));
            case PIVOT -> {
                pose.setXanchor(startPose.getXanchor() + (lx - startX) / (width * startPose.getZoom()));
                pose.setYanchor(startPose.getYanchor() + (ly - startY) / (height * startPose.getZoom()));
                pose.setXpos(startPose.getXpos() + lx - startX);
                pose.setYpos(startPose.getYpos() + ly - startY);
            }
        }
        changed = active;
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        if (active == null) {
            return false;
        }
        onMouseMoved(lx, ly, true);
        if (changed != null) {
            switch (changed) {
                case MOVE -> {
                    write(document, nodeLine, "xpos", pose.getXpos());
                    write(document, nodeLine, "ypos", pose.getYpos());
                }
                case ROTATE -> write(document, nodeLine, "rotate", pose.getRotate());
                case SCALE -> write(document, nodeLine, "zoom", pose.getZoom());
                case PIVOT -> {
                    write(document, nodeLine, "xanchor", pose.getXanchor());
                    write(document, nodeLine, "yanchor", pose.getYanchor());
                    write(document, nodeLine, "xpos", pose.getXpos());
                    write(document, nodeLine, "ypos", pose.getYpos());
                }
            }
        }
        active = null;
        return true;
    }

    private static int indent(String line) {
        return line.length() - line.stripLeading().length();
    }

    /**
     * Setzt eine ATL-Eigenschaft im Block eines Knotens; fehlt der Block oder die Eigenschaft, entsteht sie.
     *
     * @param document Skript
     * @param line     1-basierte Kopfzeile des Knotens
     * @param property ATL-Eigenschaft
     * @param value    Wert
     */
    static void write(SplitEditorDocument document, int line, String property, float value) {
        PieceTable table = document.table();
        int head = line - 1;
        String header = table.line(head);
        int base = indent(header);
        String child = null;
        Pattern assignment = Pattern.compile("\\b" + property + "\\s+-?[0-9.]+(E-?\\d+)?");
        for (int i = head + 1; header.stripTrailing().endsWith(":") && i < table.lineCount(); i++) {
            String text = table.line(i);
            if (text.isBlank()) {
                continue;
            }
            if (indent(text) <= base) {
                break;
            }
            child = child == null ? text.substring(0, indent(text)) : child;
            Matcher match = assignment.matcher(text);
            if (indent(text) == child.length() && !INTERPOLATION.matcher(text.strip()).matches() && match.find()) {
                document.replace(table.lineStart(i) + match.start(), match.end() - match.start(),
                        property + " " + value);
                return;
            }
        }
        String inner = child != null ? child : " ".repeat(base + 4);
        String colon = header.stripTrailing().endsWith(":") ? "" : ":";
        document.replace(table.lineStart(head) + header.length(), 0, colon + "\n" + inner + property + " " + value);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline) || document == null) {
            return;
        }
        for (Handle handle : Handle.values()) {
            Rect2f at = handleAt(handle);
            UiRenderSupport.drawRect(pipeline, at.x() - 6, at.y() - 6, 12, 12,
                    handle == active ? ThemePalette.ACTIVE_SELECTED : ThemePalette.ACCENT_HOVER, 1.0f);
        }
    }
}
