package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

/**
 * Ausrüstungs-Paperdoll ({@code #1876}). Ein aufgenommenes Item ({@link #carry(Item)}) wird beim Überfahren und
 * Ablegen gegen den Slot-Typ geprüft: unpassend zeigt sofort ein rotes Sperrsymbol und wird nicht angenommen,
 * passend zeigt die Stat-Differenzen mit Farbe und Pfeil.
 */
public final class EquipmentDollWidget extends UiNode {

    /** Slot-Typ. */
    public enum Slot {
        /** Kopf. */
        HEAD,
        /** Brust. */
        CHEST,
        /** Waffe. */
        WEAPON,
        /** Schild. */
        SHIELD,
        /** Beine. */
        LEGS,
        /** Füße. */
        FEET
    }

    /**
     * Ausrüstbares Item.
     *
     * @param id    Kennung
     * @param slot  passender Slot
     * @param stats Werte, z. B. {@code ATK -> 4}
     */
    public record Item(String id, Slot slot, Map<String, Integer> stats) {
    }

    /**
     * Differenz eines Werts.
     *
     * @param stat  Name
     * @param delta Änderung (nie {@code 0})
     */
    public record Delta(String stat, int delta) {
        /**
         * Text wie {@code "+4 ATK"}.
         *
         * @return Text
         */
        public String text() {
            return String.format(Locale.ROOT, "%+d %s", delta, stat);
        }

        /**
         * Farbe: grün bei Gewinn, rot bei Verlust.
         *
         * @return Hex-Farbe
         */
        public String colorHex() {
            return delta > 0 ? ThemePalette.SUCCESS : ThemePalette.ERROR;
        }
    }

    private static final float SLOT = 64.0f;
    private static final float[][] POSITIONS = {{80, 0}, {80, 76}, {0, 76}, {160, 76}, {80, 152}, {80, 228}};

    private final Map<Slot, Item> equipped = new EnumMap<>(Slot.class);
    private Item carried;
    private Slot hovered;

    /** Erzeugt das Widget ohne Inhalt. */
    public EquipmentDollWidget() {
    }

    /**
     * Nimmt ein Item auf den Zeiger ({@code null} = keines).
     *
     * @param item Item
     */
    public void carry(Item item) {
        this.carried = item;
    }

    /**
     * Ausgerüstetes Item.
     *
     * @param slot Slot
     * @return Item oder {@code null}
     */
    public Item equipped(Slot slot) {
        return equipped.get(slot);
    }

    /**
     * Legt ein Item an, wenn der Typ passt.
     *
     * @param slot Slot
     * @param item Item
     * @return {@code false}, wenn der Slot-Typ nicht passt
     */
    public boolean equip(Slot slot, Item item) {
        if (item == null || item.slot() != slot) {
            return false;
        }
        equipped.put(slot, item);
        return true;
    }

    /**
     * Liegt das getragene Item über einem unpassenden Slot?
     *
     * @return {@code true} = Sperrsymbol
     */
    public boolean isBlocked() {
        return carried != null && hovered != null && carried.slot() != hovered;
    }

    /**
     * Differenzen beim Anlegen des getragenen Items in den überfahrenen Slot.
     *
     * @return nach Namen sortiert; leer ohne passenden Slot
     */
    public List<Delta> comparison() {
        if (carried == null || hovered == null || carried.slot() != hovered) {
            return List.of();
        }
        Item old = equipped.get(hovered);
        Map<String, Integer> before = old == null ? Map.of() : old.stats();
        TreeSet<String> names = new TreeSet<>(before.keySet());
        names.addAll(carried.stats().keySet());
        List<Delta> out = new ArrayList<>();
        for (String name : names) {
            int delta = carried.stats().getOrDefault(name, 0) - before.getOrDefault(name, 0);
            if (delta != 0) {
                out.add(new Delta(name, delta));
            }
        }
        return out;
    }

    /**
     * Fläche eines Slots.
     *
     * @param slot Slot
     * @return Rechteck
     */
    public Rect2f slotBounds(Slot slot) {
        float[] p = POSITIONS[slot.ordinal()];
        return new Rect2f(getBounds().x() + p[0], getBounds().y() + p[1], SLOT, SLOT);
    }

    private Slot slotAt(float lx, float ly) {
        for (Slot slot : Slot.values()) {
            if (slotBounds(slot).contains(lx, ly)) {
                return slot;
            }
        }
        return null;
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        hovered = slotAt(lx, ly);
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        hovered = slotAt(lx, ly);
        if (button != 0 || hovered == null) {
            return false;
        }
        if (equip(hovered, carried)) {
            carried = null;
        }
        return true;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        float alpha = getAlpha();
        for (Slot slot : Slot.values()) {
            Rect2f r = slotBounds(slot);
            UiRenderSupport.drawRoundedRect(pipeline, r.x(), r.y(), r.width(), r.height(), 10.0f,
                    ThemePalette.PANEL_SURFACE, 2.0f,
                    slot == hovered ? ThemePalette.ACCENT_HOVER : ThemePalette.BORDER, alpha);
            Item item = equipped.get(slot);
            HudPaint.text(pipeline, fontManager, textureManager, elapsedSeconds,
                    item == null ? slot.name() : item.id(), new Rect2f(r.x() + 4, r.y() + 22, SLOT - 8, 20), 12,
                    item == null ? ThemePalette.TEXT_MUTED : ThemePalette.TEXT_PRIMARY, alpha);
        }
        if (isBlocked()) {
            Rect2f r = slotBounds(hovered);
            float cx = r.x() + SLOT / 2;
            float cy = r.y() + SLOT / 2;
            HudPaint.sector(pipeline, cx, cy, 18, 24, 0, 360, ThemePalette.ERROR, alpha, null);
            HudPaint.line(pipeline, cx - 14, cy - 14, cx + 14, cy + 14, 5, ThemePalette.ERROR, alpha);
        }
        float y = getBounds().y();
        for (Delta d : comparison()) {
            float x = getBounds().x() + 240;
            float tip = d.delta() > 0 ? y + 4 : y + 18;
            float base = d.delta() > 0 ? y + 12 : y + 10;
            HudPaint.line(pipeline, x + 6, y + 4, x + 6, y + 18, 2, d.colorHex(), alpha);
            HudPaint.line(pipeline, x + 6, tip, x + 1, base, 2, d.colorHex(), alpha);
            HudPaint.line(pipeline, x + 6, tip, x + 11, base, 2, d.colorHex(), alpha);
            HudPaint.text(pipeline, fontManager, textureManager, elapsedSeconds, d.text(),
                    new Rect2f(x + 18, y, 140, 22), 16, d.colorHex(), alpha);
            y += 26;
        }
    }
}
