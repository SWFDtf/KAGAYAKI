package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Objects;

/**
 * Kontextuelles 8-Sektoren-Radialmenü, das per Rechtsklick-Geste am Zeiger geöffnet wird ({@code #1370}).
 *
 * <p>Ein Rechtsklick öffnet das Menü zentriert auf dem Zeiger. Bewegung des Zeigers wählt den Sektor, das
 * Loslassen der rechten Taste führt die Aktion des gewählten Blatteintrags aus und schließt das Menü. Einträge
 * mit Untermenü werden beim Loslassen nicht geöffnet, sondern nur geschlossen.</p>
 */
public final class ContextRadialMenu extends RadialMenuWidget {

    /** Anzahl der Sektoren des Kontextmenüs. */
    public static final int SECTOR_COUNT = 8;

    private static final float MENU_RADIUS = 120.0f;

    /**
     * Erzeugt das Menü über einer Arbeitsfläche, auf der Rechtsklicks ankommen sollen.
     *
     * @param items  genau acht Einträge
     * @param canvas Fläche, in der Rechtsklicks das Menü öffnen
     * @throws IllegalArgumentException wenn die Eintragszahl nicht {@link #SECTOR_COUNT} ist
     */
    public ContextRadialMenu(List<Item> items, Rect2f canvas) {
        super(checkedItems(items));
        Objects.requireNonNull(canvas, "canvas");
        layout(canvas);
    }

    private static List<Item> checkedItems(List<Item> items) {
        Objects.requireNonNull(items, "items");
        if (items.size() != SECTOR_COUNT) {
            throw new IllegalArgumentException("Kontextmenü braucht genau " + SECTOR_COUNT + " Sektoren");
        }
        return items;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
            return super.onMouseDown(lx, ly, button);
        }
        if (!isOpen()) {
            layout(new Rect2f(lx - MENU_RADIUS, ly - MENU_RADIUS, MENU_RADIUS * 2.0f, MENU_RADIUS * 2.0f));
            open();
        }
        return true;
    }

    @Override
    public boolean dispatchMouseUp(float lx, float ly, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT && isOpen()) {
            release();
            return true;
        }
        return super.dispatchMouseUp(lx, ly, button);
    }

    private void release() {
        int selected = getSelectedIndex();
        Item item = selected >= 0 ? getCurrentItems().get(selected) : null;
        close();
        if (item != null && item.children().isEmpty() && item.action() != null) {
            item.action().run();
        }
    }
}
