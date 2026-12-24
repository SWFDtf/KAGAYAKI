package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import de.swfdtf.state.PersistentAccess;
import de.swfdtf.state.StateStore;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Spieler-belegbare Radial-Schnellwahl mit 4 bis 12 Sektoren ({@code #1952}).
 *
 * <p>Die Belegung liegt je Profil unter {@code radial.loadout.<profil>} im {@link StateStore} und wird in den
 * {@link PersistentAccess} gespiegelt; beim Neustart füllt der Konstruktor den neuen {@link StateStore}.</p>
 */
public final class RadialLoadoutCustomizer {

    private static final String SEPARATOR = "\u001f";
    private static final float SLOT = 96.0f;

    private final StateStore store;
    private final PersistentAccess persistent;
    private final String key;
    private final String[] sectors;

    /**
     * Lädt oder erzeugt die Belegung eines Profils.
     *
     * @param store      Sitzungszustand
     * @param persistent sitzungsübergreifender Speicher
     * @param profile    Profilname
     * @param count      Sektoren, 4 bis 12
     */
    public RadialLoadoutCustomizer(StateStore store, PersistentAccess persistent, String profile, int count) {
        if (count < 4 || count > 12) {
            throw new IllegalArgumentException("4 bis 12 Sektoren: " + count);
        }
        this.store = Objects.requireNonNull(store, "store");
        this.persistent = Objects.requireNonNull(persistent, "persistent");
        this.key = "radial.loadout." + Objects.requireNonNull(profile, "profile");
        this.sectors = new String[count];
        Arrays.fill(sectors, "");
        Object saved = persistent.has(key) ? persistent.get(key) : store.get(key);
        if (saved instanceof String text) {
            String[] parts = text.split(SEPARATOR, -1);
            System.arraycopy(parts, 0, sectors, 0, Math.min(parts.length, count));
            store.set(key, text);
        }
    }

    /**
     * Belegt einen Sektor (Slot-Picker).
     *
     * @param sector Sektor ab 0
     * @param entry  Gegenstand, Zauber oder Emote; leer räumt den Sektor
     */
    public void assign(int sector, String entry) {
        sectors[sector] = Objects.requireNonNull(entry, "entry");
        save();
    }

    /**
     * Tauscht zwei Sektoren.
     *
     * @param a erster Sektor
     * @param b zweiter Sektor
     */
    public void swap(int a, int b) {
        String first = sectors[a];
        sectors[a] = sectors[b];
        sectors[b] = first;
        save();
    }

    /**
     * Liefert die Belegung.
     *
     * @return Einträge je Sektor, leer wenn frei
     */
    public List<String> sectors() {
        return List.of(sectors);
    }

    /**
     * Menüeinträge für {@link RadialMenuWidget}.
     *
     * @param onSelect Aktion je Eintrag
     * @return ein Eintrag je Sektor
     */
    public List<RadialMenuWidget.Item> menuItems(Consumer<String> onSelect) {
        List<RadialMenuWidget.Item> items = new ArrayList<>();
        for (String entry : sectors) {
            items.add(new RadialMenuWidget.Item(entry.isEmpty() ? "-" : entry,
                    () -> {
                        if (!entry.isEmpty()) {
                            onSelect.accept(entry);
                        }
                    }, List.of()));
        }
        return items;
    }

    /**
     * Baut den Drag-and-Drop-Editor: Katalog links, Sektoren im Ring. Ablegen belegt den Sektor.
     *
     * @param catalog wählbare Einträge
     * @param centerX Ringmitte X
     * @param centerY Ringmitte Y
     * @param radius  Ringradius
     * @return Gruppe mit den Sektor-Items zuerst, danach den Katalog-Items
     */
    public DragGroup editor(List<String> catalog, float centerX, float centerY, float radius) {
        DragGroup group = new DragGroup();
        List<DragItem> targets = new ArrayList<>();
        for (int i = 0; i < sectors.length; i++) {
            double angle = 2.0 * Math.PI * i / sectors.length - Math.PI / 2.0;
            DragItem target = new DragItem("sector" + i, i).setDropTarget(true).setDraggable(false);
            target.setSnappable(false);
            target.setTooltipText(sectors[i]);
            target.layout(new Rect2f(centerX + (float) Math.cos(angle) * radius - SLOT / 2,
                    centerY + (float) Math.sin(angle) * radius - SLOT / 2, SLOT, SLOT));
            targets.add(target);
            group.addDragItem(target);
        }
        for (int i = 0; i < catalog.size(); i++) {
            String entry = catalog.get(i);
            DragItem source = new DragItem("entry" + i, entry).setSnappable(false);
            source.setTooltipText(entry);
            Rect2f home = new Rect2f(centerX - radius - 3 * SLOT, centerY - radius + i * (SLOT + 8), SLOT, SLOT);
            source.layout(home);
            source.setOnDrop((dragged, target) -> {
                int sector = targets.indexOf(target);
                if (sector >= 0) {
                    assign(sector, entry);
                    target.setTooltipText(entry);
                    dragged.layout(home);
                }
            });
            group.addDragItem(source);
        }
        return group;
    }

    private void save() {
        String text = String.join(SEPARATOR, sectors);
        store.set(key, text);
        persistent.set(key, text);
    }
}
