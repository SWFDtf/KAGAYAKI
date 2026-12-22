package de.swfdtf.core;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Statische Plugin-Registrierung für AOT-Ziele ({@code #5550}): ersetzt {@link java.util.ServiceLoader}-Lookups durch
 * eine feste Liste von Fabriken. Die Klasse nutzt weder Reflexion noch {@code META-INF/services}, daher braucht ein
 * natives Build keine Reflexionskonfiguration, um Plugins zu finden.
 *
 * <p>Die Liste wird vom Aufrufer beim Start übergeben; eine zur Build-Zeit generierte Fassung ist noch nicht
 * vorhanden. Doppelte oder leere Plugin-Kennungen werden abgewiesen, bevor ein Plugin registriert wird.</p>
 */
public final class StaticPluginRegistry {

    private final List<Supplier<? extends EnginePlugin>> factories;

    private StaticPluginRegistry(List<Supplier<? extends EnginePlugin>> factories) {
        this.factories = factories;
    }

    /**
     * Erzeugt eine Registrierung aus festen Plugin-Fabriken in der übergebenen Reihenfolge.
     *
     * @param factories Fabriken, je eine pro Plugin; {@code null}-Einträge sind verboten
     * @return unveränderliche Registrierung
     * @throws NullPointerException wenn die Liste oder ein Eintrag {@code null} ist
     */
    public static StaticPluginRegistry of(List<Supplier<? extends EnginePlugin>> factories) {
        Objects.requireNonNull(factories, "factories must not be null");
        factories.forEach(f -> Objects.requireNonNull(f, "factory must not be null"));
        return new StaticPluginRegistry(List.copyOf(factories));
    }

    /**
     * Erzeugt alle Plugins in Reihenfolge und prüft ihre Kennungen.
     *
     * @return neue Plugin-Instanzen
     * @throws IllegalStateException wenn eine Kennung leer oder doppelt vorkommt
     */
    public List<EnginePlugin> instantiate() {
        Set<String> ids = new HashSet<>();
        List<EnginePlugin> plugins = new ArrayList<>(factories.size());
        for (Supplier<? extends EnginePlugin> factory : factories) {
            EnginePlugin plugin = Objects.requireNonNull(factory.get(), "factory produced null plugin");
            String id = plugin.id();
            if (id == null || id.isBlank()) {
                throw new IllegalStateException("Plugin ohne Kennung: " + plugin.getClass().getName());
            }
            if (!ids.add(id)) {
                throw new IllegalStateException("Doppelte Plugin-Kennung: " + id);
            }
            plugins.add(plugin);
        }
        return List.copyOf(plugins);
    }

    /**
     * Registriert alle Plugins in der übergebenen Registry.
     *
     * @param registry Ziel-Registry
     * @return Anzahl registrierter Plugins
     */
    public int registerAll(PluginRegistry registry) {
        Objects.requireNonNull(registry, "registry must not be null");
        List<EnginePlugin> plugins = instantiate();
        plugins.forEach(registry::register);
        return plugins.size();
    }
}
