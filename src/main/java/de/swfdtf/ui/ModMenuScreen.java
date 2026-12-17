package de.swfdtf.ui;

import de.swfdtf.liveops.InstalledMod;
import de.swfdtf.liveops.ModConflicts;
import de.swfdtf.liveops.ModLibrary;
import de.swfdtf.liveops.ModOverlay;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Objects;

/**
 * Mod-Menü: je Mod ein Umschaltknopf, darüber Warnungen zu Konflikten ({@code #5845}) und Auflösungsproblemen.
 * Jede Änderung wirkt sofort auf die {@link ModOverlay}.
 */
public final class ModMenuScreen extends Screen {

    private final ModLibrary library;
    private final ModOverlay overlay;

    /**
     * Baut das Menü aus dem Stand auf der Platte und wendet die aktiven Mods an.
     *
     * @param library installierte Mods
     * @param overlay Überlagerung
     * @throws IOException bei Lesefehlern
     */
    public ModMenuScreen(ModLibrary library, ModOverlay overlay) throws IOException {
        super("mod_menu");
        this.library = Objects.requireNonNull(library, "library");
        this.overlay = Objects.requireNonNull(overlay, "overlay");
        refresh();
    }

    /**
     * Liest die Mods neu ein und baut das Menü neu auf.
     *
     * @throws IOException bei Lesefehlern
     */
    public void refresh() throws IOException {
        List<InstalledMod> order = library.loadOrder();
        overlay.apply(order);
        VBox box = new VBox().setSpacing(8.0f);
        box.addChild(new TextWidget("Mods"));
        for (String problem : library.problems()) {
            box.addChild(new TextWidget(problem).setId("mod-problem"));
        }
        for (ModConflicts.Conflict conflict : ModConflicts.detect(order)) {
            box.addChild(new TextWidget(conflict.warning()).setId("mod-conflict"));
        }
        for (InstalledMod mod : library.installed()) {
            String id = mod.manifest().id();
            String label = mod.manifest().name() + " " + mod.manifest().version() + " – "
                    + (mod.enabled() ? "aktiv" : "inaktiv");
            box.addChild(new TextButton(label, () -> toggle(id, !mod.enabled())).setId("mod-" + id));
        }
        setRoot(box);
    }

    private void toggle(String id, boolean enabled) {
        try {
            library.setEnabled(id, enabled);
            refresh();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
