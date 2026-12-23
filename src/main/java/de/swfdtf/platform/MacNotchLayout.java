package de.swfdtf.platform;

import de.swfdtf.platform.ImmersiveCutoutLayout.Rect;

import java.util.Objects;

/**
 * Layout für macOS-Vollbild auf Geräten mit Kamera-Aussparung ({@code #5591}).
 *
 * <p>Die Aussparung liegt oben mittig. Im Modus {@link Mode#BELOW_NOTCH} beginnt die Inhaltsfläche unter der
 * Aussparung; im Modus {@link Mode#AROUND_NOTCH} nutzt sie die breitere Seite neben der Aussparung über die volle
 * Höhe. In beiden Fällen überlappt die Inhaltsfläche die Aussparung nicht. Nicht belegt: die Aussparungsmaße
 * kommen vom Aufrufer (macOS {@code safeAreaInsets} fehlt); ein echtes Notch-Modell steht hier nicht zur
 * Verfügung.</p>
 */
public final class MacNotchLayout {

    /** Anordnung der Inhaltsfläche um die Aussparung. */
    public enum Mode {
        /** Inhalt beginnt unterhalb der Aussparung. */
        BELOW_NOTCH,
        /** Inhalt nutzt die breitere Seite neben der Aussparung. */
        AROUND_NOTCH
    }

    private final int width;
    private final int height;
    private final Rect notch;

    /**
     * Erstellt das Layout für einen Bildschirm.
     *
     * @param width  Bildschirmbreite in Punkten
     * @param height Bildschirmhöhe in Punkten
     * @param notch  Rechteck der Aussparung
     */
    public MacNotchLayout(int width, int height, Rect notch) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Bildschirmmaße müssen positiv sein");
        }
        this.width = width;
        this.height = height;
        this.notch = Objects.requireNonNull(notch, "notch");
    }

    /**
     * Berechnet die Inhaltsfläche für den gewählten Modus.
     *
     * @param mode Anordnung um die Aussparung
     * @return Inhaltsrechteck innerhalb des Bildschirms, ohne Überlappung mit der Aussparung
     */
    public Rect textArea(Mode mode) {
        Objects.requireNonNull(mode, "mode");
        int notchBottom = notch.y() + notch.height();
        if (mode == Mode.BELOW_NOTCH) {
            return new Rect(0, notchBottom, width, Math.max(0, height - notchBottom));
        }
        int leftWidth = notch.x();
        int rightX = notch.x() + notch.width();
        int rightWidth = Math.max(0, width - rightX);
        if (leftWidth >= rightWidth) {
            return new Rect(0, 0, leftWidth, height);
        }
        return new Rect(rightX, 0, rightWidth, height);
    }
}
