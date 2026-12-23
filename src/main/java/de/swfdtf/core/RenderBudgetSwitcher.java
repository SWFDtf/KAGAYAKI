package de.swfdtf.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Wendet ein {@link RenderBudgetProfile} auf alle Render-Pass-Ziele gebündelt an ({@code #1791}).
 *
 * <p>Ein Wechsel erzeugt zuerst alle geänderten Ziele neu und gibt danach nur die ersetzten Ziele frei. Schlägt die
 * Erzeugung fehl, wird das bisherige Profil mit seinen Zielen beibehalten und die bereits neu erzeugten Ziele werden
 * wieder freigegeben. Ziele, deren Größe sich nicht ändert, bleiben unverändert erhalten.
 */
public final class RenderBudgetSwitcher implements AutoCloseable {

    /**
     * Render-Pass-Ziel mit Basisauflösung.
     *
     * @param name       eindeutiger Pass-Name
     * @param baseWidth  Basisbreite in Pixeln
     * @param baseHeight Basishöhe in Pixeln
     */
    public record PassTarget(String name, int baseWidth, int baseHeight) {

        /**
         * Validiert Name und Basisgröße.
         *
         * @throws IllegalArgumentException bei leerem Namen oder Größe kleiner 1
         */
        public PassTarget {
            Objects.requireNonNull(name, "name");
            if (name.isBlank() || baseWidth < 1 || baseHeight < 1) {
                throw new IllegalArgumentException("Pass-Name leer oder Basisgröße ungültig: " + name);
            }
        }
    }

    /** Erzeugt und gibt GPU-Ziele frei; die Implementierung ist für Tests austauschbar. */
    public interface TargetAllocator {

        /**
         * Erzeugt ein Ziel.
         *
         * @param pass   Pass-Name
         * @param width  Breite in Pixeln
         * @param height Höhe in Pixeln
         * @return Handle des Ziels
         */
        Object create(String pass, int width, int height);

        /**
         * Gibt ein zuvor erzeugtes Ziel frei.
         *
         * @param handle Handle aus {@link #create(String, int, int)}
         */
        void release(Object handle);
    }

    private record Allocation(int width, int height, Object handle) {
    }

    private final List<PassTarget> passes;
    private final TargetAllocator allocator;
    private final Map<String, Allocation> live = new LinkedHashMap<>();
    private RenderBudgetProfile active;

    /**
     * Erzeugt alle Ziele für das Startprofil.
     *
     * @param passes    Render-Pass-Ziele
     * @param allocator Ressourcen-Allokator
     * @param initial   Startprofil
     */
    public RenderBudgetSwitcher(List<PassTarget> passes, TargetAllocator allocator, RenderBudgetProfile initial) {
        this.passes = List.copyOf(passes);
        this.allocator = Objects.requireNonNull(allocator, "allocator");
        Objects.requireNonNull(initial, "initial");
        for (PassTarget pass : this.passes) {
            int width = scaled(pass.baseWidth(), initial);
            int height = scaled(pass.baseHeight(), initial);
            live.put(pass.name(), new Allocation(width, height, allocator.create(pass.name(), width, height)));
        }
        this.active = initial;
    }

    /**
     * Wendet ein Profil an. Geänderte Ziele werden neu erzeugt, unveränderte bleiben bestehen.
     *
     * @param profile Zielprofil
     * @return Anzahl der neu erzeugten Ziele
     * @throws IllegalStateException wenn die Erzeugung eines Ziels fehlschlägt; das bisherige Profil bleibt aktiv
     */
    public int apply(RenderBudgetProfile profile) {
        Objects.requireNonNull(profile, "profile");
        Map<String, Allocation> next = new LinkedHashMap<>();
        List<Object> created = new ArrayList<>();
        int reallocated = 0;
        try {
            for (PassTarget pass : passes) {
                int width = scaled(pass.baseWidth(), profile);
                int height = scaled(pass.baseHeight(), profile);
                Allocation current = live.get(pass.name());
                if (current.width() == width && current.height() == height) {
                    next.put(pass.name(), current);
                    continue;
                }
                Object handle = allocator.create(pass.name(), width, height);
                created.add(handle);
                next.put(pass.name(), new Allocation(width, height, handle));
                reallocated++;
            }
        } catch (RuntimeException ex) {
            for (Object handle : created) {
                allocator.release(handle);
            }
            throw new IllegalStateException("Profil " + profile + " konnte nicht angewendet werden", ex);
        }
        for (PassTarget pass : passes) {
            Allocation old = live.get(pass.name());
            if (next.get(pass.name()) != old) {
                allocator.release(old.handle());
            }
        }
        live.clear();
        live.putAll(next);
        active = profile;
        return reallocated;
    }

    /**
     * Liefert das aktive Profil.
     *
     * @return aktives Profil
     */
    public RenderBudgetProfile active() {
        return active;
    }

    /**
     * Liefert die aktuelle Größe eines Pass-Ziels.
     *
     * @param pass Pass-Name
     * @return Breite und Höhe in Pixeln, oder {@code null} bei unbekanntem Pass
     */
    public int[] sizeOf(String pass) {
        Allocation allocation = live.get(pass);
        return allocation == null ? null : new int[] {allocation.width(), allocation.height()};
    }

    /**
     * Gibt alle aktiven Ziele frei.
     */
    @Override
    public void close() {
        for (Allocation allocation : live.values()) {
            allocator.release(allocation.handle());
        }
        live.clear();
    }

    private static int scaled(int base, RenderBudgetProfile profile) {
        return Math.max(1, (int) Math.round(base * profile.passResolutionScale()));
    }
}
