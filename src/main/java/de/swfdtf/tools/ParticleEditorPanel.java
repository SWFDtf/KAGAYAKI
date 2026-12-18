package de.swfdtf.tools;

import de.swfdtf.vfx.EmitterAsset;
import de.swfdtf.vfx.VfxModule;
import de.swfdtf.vfx.VfxModuleType;
import de.swfdtf.vfx.VfxParam;
import de.swfdtf.vfx.VfxStage;
import de.swfdtf.vfx.VfxWorld;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Modell des Partikel-Editors mit Modul-Stack ({@code #4844}): Module hinzufügen, umordnen, entfernen
 * und parametrieren.
 *
 * <p>Parameteränderungen wirken auf eine laufende Vorschau-Instanz in {@link VfxWorld}, ohne den Effekt
 * neu zu starten.
 * Für Parameter mit Live-Setter ({@code SPAWN_RATE.rate} über {@code setSpawnRate}, {@code INIT_COLOR.color} über
 * {@code setTint}) geschieht das direkt; alle anderen Parameter melden {@link Applied#restartRequired()}, weil der
 * Simulationsstand sonst nicht konsistent wäre. Die Reihenfolge der Stufen {@code SPAWN → INIT → UPDATE → RENDER}
 * wird bei jeder Änderung geprüft.</p>
 *
 * <p>Noch nicht eingebaut: die grafische Studio-Ansicht. Dieses Modell ist die Grundlage für ein Panel mit
 * Kurven-Editoren.</p>
 */
public final class ParticleEditorPanel {

    /** Schwelle, unterhalb derer eine Parameteränderung als sofort wirksam gilt (Millisekunden). */
    public static final double LIVE_BUDGET_MILLIS = 50.0;

    private final VfxWorld world;
    private final EmitterAsset header;
    private final List<VfxModule> modules;
    private final int handle;

    /**
     * Ergebnis einer Parameteränderung.
     *
     * @param liveApplied     {@code true}, wenn die Änderung auf die laufende Vorschau angewendet wurde
     * @param restartRequired {@code true}, wenn der Parameter nur über einen Neustart wirkt
     * @param nanos           Dauer der Anwendung in Nanosekunden
     */
    public record Applied(boolean liveApplied, boolean restartRequired, long nanos) {
    }

    /**
     * Erzeugt das Panel und startet eine Vorschau-Instanz des Effekts.
     *
     * @param world   CPU-Laufzeit für die Vorschau
     * @param initial Ausgangs-Emitter
     * @param seed    Zufallsstartwert der Vorschau
     * @throws NullPointerException bei fehlenden Argumenten
     * @throws IllegalArgumentException bei ungültiger Stufenreihenfolge
     */
    public ParticleEditorPanel(VfxWorld world, EmitterAsset initial, long seed) {
        this.world = Objects.requireNonNull(world, "world");
        this.header = Objects.requireNonNull(initial, "initial");
        this.modules = new ArrayList<>(initial.modules());
        requireOrdered(modules);
        this.handle = world.spawn(initial, 0f, 0f, 0f, seed);
    }

    /**
     * Liefert das Handle der Vorschau-Instanz.
     *
     * @return Instanz-Handle
     */
    public int previewHandle() {
        return handle;
    }

    /**
     * Liefert die aktuelle Modulliste in Stack-Reihenfolge.
     *
     * @return unveränderliche Kopie
     */
    public List<VfxModule> modules() {
        return List.copyOf(modules);
    }

    /**
     * Fügt ein Modul mit Standardparametern ein, nach allen Modulen gleicher oder früherer Stufe.
     *
     * @param type Modultyp
     * @return Index des eingefügten Moduls
     */
    public int addModule(VfxModuleType type) {
        Objects.requireNonNull(type, "type");
        int index = 0;
        while (index < modules.size() && modules.get(index).stage().ordinal() <= type.stage().ordinal()) {
            index++;
        }
        modules.add(index, VfxModule.of(type));
        return index;
    }

    /**
     * Entfernt ein Modul.
     *
     * @param index Index im Stack
     */
    public void removeModule(int index) {
        modules.remove(index);
    }

    /**
     * Verschiebt ein Modul. Die Stufenreihenfolge muss danach gültig bleiben.
     *
     * @param from Quellindex
     * @param to   Zielindex
     * @throws IllegalArgumentException wenn die Stufenreihenfolge verletzt würde
     */
    public void moveModule(int from, int to) {
        List<VfxModule> candidate = new ArrayList<>(modules);
        VfxModule moved = candidate.remove(from);
        candidate.add(to, moved);
        requireOrdered(candidate);
        modules.clear();
        modules.addAll(candidate);
    }

    /**
     * Setzt einen Parameter eines Moduls und wendet ihn auf die laufende Vorschau an, wenn ein Live-Setter existiert.
     *
     * @param index Modulindex
     * @param name  Parametername
     * @param value neuer Wert
     * @return Ergebnis mit Dauer der Anwendung
     * @throws IllegalArgumentException bei unbekanntem Parameter oder Typfehler
     */
    public Applied setParam(int index, String name, VfxParam value) {
        VfxModule current = modules.get(index);
        Map<String, VfxParam> overrides = new LinkedHashMap<>(current.params());
        overrides.put(name, value);
        VfxModule updated = VfxModule.of(current.type(), overrides);
        modules.set(index, updated);
        long start = System.nanoTime();
        boolean live = applyLive(updated, name, value);
        long nanos = System.nanoTime() - start;
        return new Applied(live, !live, nanos);
    }

    /**
     * Liefert den Emitter mit dem aktuellen Modul-Stack, etwa zum Speichern als {@code .kagvfx}.
     *
     * @return neuer Emitter-Wert mit gleichem Kopf
     */
    public EmitterAsset asset() {
        return new EmitterAsset(header.name(), header.simulation(), header.priority(), header.maxParticles(),
                header.duration(), header.looping(), List.copyOf(modules));
    }

    private boolean applyLive(VfxModule module, String name, VfxParam value) {
        if (module.type() == VfxModuleType.SPAWN_RATE && "rate".equals(name)
                && value instanceof VfxParam.FloatValue f) {
            world.setSpawnRate(handle, f.value());
            return true;
        }
        if (module.type() == VfxModuleType.INIT_COLOR && "color".equals(name)
                && value instanceof VfxParam.ColorValue c) {
            world.setTint(handle, c.r(), c.g(), c.b(), c.a());
            return true;
        }
        return false;
    }

    private static void requireOrdered(List<VfxModule> list) {
        VfxStage previous = null;
        for (VfxModule m : list) {
            if (previous != null && m.stage().ordinal() < previous.ordinal()) {
                throw new IllegalArgumentException("Stufenreihenfolge verletzt bei " + m.type());
            }
            previous = m.stage();
        }
    }
}
