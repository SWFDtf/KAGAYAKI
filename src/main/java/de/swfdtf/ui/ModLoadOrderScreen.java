package de.swfdtf.ui;

import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.liveops.InstalledMod;
import de.swfdtf.liveops.ModConflicts;
import de.swfdtf.liveops.ModLibrary;
import de.swfdtf.liveops.ModManifest;
import de.swfdtf.liveops.ModResolver;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Mod-Manager ({@code #1984}): Umschalter, Reihenfolge per Ziehen, Warnung bei fehlenden Abhängigkeiten und
 * Dateikonflikt-Marken. Erst „Anwenden“ schreibt in die {@link ModLibrary}. Zeilen heißen {@code mod-row-<id>}.
 */
public final class ModLoadOrderScreen extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "mod_load_order";

    private static final float ROW = 56.0f;

    private final ModLibrary library;
    private final ScreenManager screens;
    private final Map<String, InstalledMod> mods = new LinkedHashMap<>();
    private final List<String> order = new ArrayList<>();
    private final Set<String> enabled = new LinkedHashSet<>();
    private final Map<String, UiNode> rows = new LinkedHashMap<>();
    private TextButton apply;
    private Runnable onApplied;

    /**
     * Erzeugt den Screen.
     *
     * @param library installierte Mods
     * @param screens Screen-Stapel
     */
    public ModLoadOrderScreen(ModLibrary library, ScreenManager screens) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL, true);
        this.library = Objects.requireNonNull(library, "library");
        this.screens = Objects.requireNonNull(screens, "screens");
        addKeyBinding(GLFW.GLFW_KEY_ESCAPE, () -> screens.hideScreen(SCREEN_NAME));
        load();
        setVisible(false);
    }

    /**
     * Setzt einen Rückruf, der nach dem Anwenden von Änderungen aufgerufen wird ({@code #5844}).
     *
     * @param onApplied Rückruf oder {@code null}
     * @return {@code this}
     */
    public ModLoadOrderScreen setOnApplied(Runnable onApplied) {
        this.onApplied = onApplied;
        return this;
    }

    @Override
    public void onShow() {
        load();
    }

    /**
     * Reihenfolge der Arbeitskopie.
     *
     * @return Mod-IDs, niedrigste Ebene zuerst
     */
    public List<String> order() {
        return List.copyOf(order);
    }

    /**
     * Zeile eines Mods.
     *
     * @param id Mod-ID
     * @return Zeile oder {@code null}
     */
    public UiNode row(String id) {
        return rows.get(id);
    }

    /**
     * Anwenden-Knopf.
     *
     * @return Knopf
     */
    public TextButton applyButton() {
        return apply;
    }

    /**
     * Schaltet einen Mod in der Arbeitskopie um.
     *
     * @param id Mod-ID
     */
    public void toggle(String id) {
        if (!enabled.remove(id)) {
            enabled.add(id);
        }
        rebuild();
    }

    /**
     * Verschiebt einen Mod.
     *
     * @param id Mod-ID
     * @param to neue Position
     */
    public void move(String id, int to) {
        if (order.remove(id)) {
            order.add(Math.clamp(to, 0, order.size()), id);
            rebuild();
        }
    }

    private void load() {
        try {
            mods.clear();
            enabled.clear();
            for (InstalledMod mod : library.installed()) {
                mods.put(mod.manifest().id(), mod);
                if (mod.enabled()) {
                    enabled.add(mod.manifest().id());
                }
            }
            order.clear();
            library.order().stream().filter(mods::containsKey).distinct().forEach(order::add);
            mods.keySet().stream().filter(id -> !order.contains(id)).forEach(order::add);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        rebuild();
    }

    private boolean missingDependency(ModManifest manifest) {
        return manifest.dependencies().entrySet().stream().anyMatch(dep -> !enabled.contains(dep.getKey())
                || !dep.getValue().matches(mods.get(dep.getKey()).manifest().version()));
    }

    private void rebuild() {
        List<InstalledMod> active = order.stream().filter(enabled::contains).map(mods::get).toList();
        List<String> problems = ModResolver.resolve(active.stream().map(InstalledMod::manifest).toList()).problems();
        List<ModConflicts.Conflict> conflicts;
        try {
            conflicts = ModConflicts.detect(active);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        Fixed root = new Fixed();
        root.setBackgroundColorHex(ThemePalette.CANVAS_BG);
        root.addChildAt(UiMediaSupport.createTitleText("Mods", 34.0f), 260.0f, 60.0f, 400.0f, 46.0f);
        rows.clear();
        float y = 130.0f;
        for (String id : order) {
            ModManifest manifest = mods.get(id).manifest();
            boolean on = enabled.contains(id);
            Row row = new Row(id);
            row.setId("mod-row-" + id);
            row.setBackgroundColorHex(on && missingDependency(manifest) ? ThemePalette.ERROR
                    : ThemePalette.PANEL_SURFACE);
            TextButton toggle = UiMediaSupport.createActionButton(on ? "AN" : "AUS", 110.0f, 40.0f, () -> toggle(id));
            toggle.setId("mod-toggle-" + id);
            toggle.setSelected(on);
            row.addChildAt(toggle, 8.0f, 8.0f, 110.0f, 40.0f);
            row.addChildAt(UiMediaSupport.createTitleText(
                    manifest.name().replace("[", "[[").replace("{", "{{") + "  " + manifest.version(), 22.0f),
                    140.0f, 14.0f, 760.0f, 32.0f);
            long files = conflicts.stream().filter(c -> c.mods().contains(id)).count();
            if (files > 0) {
                TextWidget badge = UiMediaSupport.createTitleText("⚠ " + files + " Konflikt(e)", 18.0f);
                badge.setColorHex(ThemePalette.WARNING);
                badge.setId("mod-conflict-" + id);
                row.addChildAt(badge, 960.0f, 16.0f, 260.0f, 28.0f);
            }
            root.addChildAt(row, 260.0f, y, 1400.0f, ROW);
            rows.put(id, row);
            y += ROW + 8.0f;
        }
        apply = UiMediaSupport.createActionButton("Anwenden", 220.0f, 48.0f, this::commit);
        apply.setId("mod-apply");
        apply.setEnabled(problems.isEmpty());
        apply.setTooltipText(String.join(" ", problems));
        root.addChildAt(apply, 260.0f, 980.0f, 220.0f, 48.0f);
        root.addChildAt(UiMediaSupport.createActionButton("Zurück", 220.0f, 48.0f,
                () -> screens.hideScreen(SCREEN_NAME)), 500.0f, 980.0f, 220.0f, 48.0f);
        float line = y + 8.0f;
        for (String problem : problems) {
            TextWidget text = UiMediaSupport.createMutedText(problem.replace("[", "[[").replace("{", "{{"), 18.0f);
            root.addChildAt(text, 260.0f, line, 1400.0f, 28.0f);
            line += 30.0f;
        }
        setRoot(root);
    }

    private void commit() {
        try {
            for (String id : mods.keySet()) {
                library.setEnabled(id, enabled.contains(id));
            }
            library.setOrder(order);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        if (onApplied != null) {
            onApplied.run();
        }
        screens.hideScreen(SCREEN_NAME);
    }

    // Zeile, die sich an ihrem freien Teil ziehen lässt.
    private final class Row extends Fixed {
        private final String id;
        private boolean dragging;

        Row(String id) {
            this.id = id;
        }

        @Override
        protected boolean onMouseDown(float lx, float ly, int button) {
            dragging = button == 0;
            return dragging;
        }

        @Override
        protected boolean onMouseUp(float lx, float ly, int button) {
            if (!dragging) {
                return false;
            }
            dragging = false;
            float first = rows.get(order.get(0)).getBounds().y();
            int to = (int) Math.floor((ly - first) / (ROW + 8.0f));
            if (to != order.indexOf(id)) {
                move(id, to);
            }
            return true;
        }
    }
}
