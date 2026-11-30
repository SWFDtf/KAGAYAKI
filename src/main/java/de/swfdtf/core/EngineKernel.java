package de.swfdtf.core;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Engine-Kern für Version 3.0 ({@code #6026}): ordnet Subsysteme in einem expliziten Lebenszyklus mit deklarierten
 * Abhängigkeiten, Konstruktor-Injektion und definierter Start- und Stoppreihenfolge.
 *
 * <p>Abhängigkeiten ergeben sich aus den Parametertypen des (einzigen öffentlichen bzw. einzigen deklarierten)
 * Konstruktors einer registrierten Implementierung, ergänzt um {@link #dependsOn(Class, Class[])}. Beim
 * {@link #start()} prüft der Kern fehlende Abhängigkeiten und Zyklen ({@link KernelCycleException}, bevor
 * irgendein Subsystem erzeugt wird), erzeugt die Subsysteme in topologischer Reihenfolge (Gleichstand nach
 * Registrierungsreihenfolge, also deterministisch) und startet sie in dieser Reihenfolge; {@link #stop()} stoppt in
 * umgekehrter Reihenfolge. Schlägt ein Start fehl, werden die bereits gestarteten Subsysteme wieder gestoppt.
 * Nicht thread-sicher; Aufbau und Lebenszyklus laufen auf dem Haupt-Thread.</p>
 */
public final class EngineKernel implements AutoCloseable {

    /** Lebenszyklus des Kerns. */
    public enum State {
        /** Subsysteme werden registriert. */
        CONFIGURING,
        /** Alle Subsysteme laufen. */
        RUNNING,
        /** Gestoppt (endgültig). */
        STOPPED
    }

    private final Map<Class<?>, Class<?>> registrations = new LinkedHashMap<>();
    private final Map<Class<?>, Set<Class<?>>> explicitDeps = new HashMap<>();
    private final Map<Class<?>, Object> instances = new LinkedHashMap<>();
    private final List<Class<?>> order = new ArrayList<>();
    private final List<Object> started = new ArrayList<>();
    private State state = State.CONFIGURING;

    /** Erzeugt einen leeren, konfigurierbaren Kern. */
    public EngineKernel() {
    }

    /**
     * Registriert ein Subsystem unter seiner eigenen Klasse.
     *
     * @param implementation Implementierung
     * @param <T> Implementierungstyp
     * @return dieser Kern
     */
    public <T> EngineKernel register(Class<T> implementation) {
        return register(implementation, implementation);
    }

    /**
     * Registriert eine Implementierung unter einem Schlüsseltyp (z. B. Schnittstelle).
     *
     * @param key Schlüsseltyp, über den andere Subsysteme injiziert bekommen
     * @param implementation konkrete Implementierung
     * @param <T> Schlüsseltyp
     * @return dieser Kern
     * @throws IllegalArgumentException bei doppelter Registrierung oder abstrakter Implementierung
     */
    public <T> EngineKernel register(Class<T> key, Class<? extends T> implementation) {
        requireConfiguring();
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(implementation, "implementation");
        if (implementation.isInterface() || Modifier.isAbstract(implementation.getModifiers())) {
            throw new IllegalArgumentException("Nicht instanziierbar: " + implementation.getName());
        }
        if (registrations.containsKey(key) || instances.containsKey(key)) {
            throw new IllegalArgumentException("Bereits registriert: " + key.getName());
        }
        registrations.put(key, implementation);
        return this;
    }

    /**
     * Stellt eine fertige, extern verwaltete Instanz zur Injektion bereit (ohne Lebenszyklus).
     *
     * @param key Schlüsseltyp
     * @param instance Instanz
     * @param <T> Schlüsseltyp
     * @return dieser Kern
     */
    public <T> EngineKernel provide(Class<T> key, T instance) {
        requireConfiguring();
        if (registrations.containsKey(key) || instances.containsKey(key)) {
            throw new IllegalArgumentException("Bereits registriert: " + key.getName());
        }
        instances.put(key, Objects.requireNonNull(instance, "instance"));
        return this;
    }

    /**
     * Deklariert zusätzliche Startabhängigkeiten, die nicht injiziert werden.
     *
     * @param key Schlüsseltyp des abhängigen Subsystems
     * @param dependencies Schlüsseltypen, die vorher starten müssen
     * @return dieser Kern
     */
    public EngineKernel dependsOn(Class<?> key, Class<?>... dependencies) {
        requireConfiguring();
        Set<Class<?>> deps = explicitDeps.computeIfAbsent(key, k -> new LinkedHashSet<>());
        Collections.addAll(deps, dependencies);
        return this;
    }

    /**
     * Prüft den Abhängigkeitsgraphen, erzeugt alle Subsysteme per Konstruktor-Injektion und startet sie in
     * topologischer Reihenfolge.
     *
     * @throws KernelCycleException bei zyklischen Abhängigkeiten (es wird nichts erzeugt)
     * @throws IllegalStateException bei fehlenden Abhängigkeiten, mehrdeutigen Konstruktoren oder Startfehlern
     */
    public void start() {
        requireConfiguring();
        Map<Class<?>, List<Class<?>>> graph = new LinkedHashMap<>();
        for (Map.Entry<Class<?>, Class<?>> entry : registrations.entrySet()) {
            List<Class<?>> deps = new ArrayList<>();
            for (Class<?> param : constructorOf(entry.getValue()).getParameterTypes()) {
                deps.add(param);
            }
            deps.addAll(explicitDeps.getOrDefault(entry.getKey(), Set.of()));
            for (Class<?> dep : deps) {
                if (!registrations.containsKey(dep) && !instances.containsKey(dep)) {
                    throw new IllegalStateException("Fehlende Abhängigkeit " + dep.getName() + " für "
                            + entry.getKey().getName());
                }
            }
            graph.put(entry.getKey(), deps);
        }
        for (Class<?> key : explicitDeps.keySet()) {
            if (!registrations.containsKey(key)) {
                throw new IllegalStateException("dependsOn für nicht registriertes Subsystem " + key.getName());
            }
        }
        detectCycle(graph);
        List<Class<?>> topo = topologicalOrder(graph);
        for (Class<?> key : topo) {
            instances.put(key, instantiate(registrations.get(key)));
        }
        order.addAll(topo);
        for (Class<?> key : topo) {
            Object instance = instances.get(key);
            if (instance instanceof KernelSubsystem subsystem) {
                try {
                    subsystem.start();
                } catch (Exception e) {
                    IllegalStateException failure = new IllegalStateException(
                            "Start von " + key.getName() + " fehlgeschlagen", e);
                    stopStarted(failure);
                    state = State.STOPPED;
                    throw failure;
                }
            }
            started.add(instance);
        }
        state = State.RUNNING;
    }

    /**
     * Stoppt alle Subsysteme in umgekehrter Startreihenfolge. Fehler einzelner Subsysteme halten die übrigen nicht
     * auf und werden gesammelt geworfen.
     *
     * @throws IllegalStateException wenn ein Subsystem beim Stoppen fehlschlug
     */
    public void stop() {
        if (state != State.RUNNING) {
            return;
        }
        state = State.STOPPED;
        IllegalStateException failure = new IllegalStateException("Fehler beim Stoppen der Subsysteme");
        stopStarted(failure);
        if (failure.getSuppressed().length > 0) {
            throw failure;
        }
    }

    @Override
    public void close() {
        stop();
    }

    private void stopStarted(IllegalStateException failure) {
        for (int i = started.size() - 1; i >= 0; i--) {
            if (started.get(i) instanceof KernelSubsystem subsystem) {
                try {
                    subsystem.stop();
                } catch (Exception e) {
                    failure.addSuppressed(e);
                }
            }
        }
        started.clear();
    }

    /**
     * Liefert eine Subsystem-Instanz (nach {@link #start()}) oder eine bereitgestellte Instanz.
     *
     * @param key Schlüsseltyp
     * @param <T> Schlüsseltyp
     * @return Instanz
     * @throws IllegalStateException wenn nicht vorhanden
     */
    public <T> T get(Class<T> key) {
        Object instance = instances.get(key);
        if (instance == null) {
            throw new IllegalStateException("Kein Subsystem für " + key.getName());
        }
        return key.cast(instance);
    }

    /**
     * Start-/Erzeugungsreihenfolge der registrierten Subsysteme (Stopp in umgekehrter Reihenfolge).
     *
     * @return Schlüsseltypen
     */
    public List<Class<?>> startOrder() {
        return List.copyOf(order);
    }

    /**
     * Aktueller Lebenszyklus-Zustand.
     *
     * @return Zustand
     */
    public State state() {
        return state;
    }

    private void requireConfiguring() {
        if (state != State.CONFIGURING) {
            throw new IllegalStateException("Kern ist nicht mehr konfigurierbar: " + state);
        }
    }

    private static Constructor<?> constructorOf(Class<?> type) {
        Constructor<?>[] ctors = type.getConstructors();
        if (ctors.length == 0) {
            ctors = type.getDeclaredConstructors();
        }
        if (ctors.length != 1) {
            throw new IllegalStateException(
                    "Konstruktor-Injektion braucht genau einen Konstruktor: " + type.getName());
        }
        return ctors[0];
    }

    private Object instantiate(Class<?> type) {
        Constructor<?> ctor = constructorOf(type);
        Class<?>[] params = ctor.getParameterTypes();
        Object[] args = new Object[params.length];
        for (int i = 0; i < params.length; i++) {
            args[i] = instances.get(params[i]);
        }
        try {
            ctor.setAccessible(true);
            return ctor.newInstance(args);
        } catch (InvocationTargetException e) {
            throw new IllegalStateException("Konstruktor von " + type.getName() + " fehlgeschlagen", e.getCause());
        } catch (ReflectiveOperationException | RuntimeException e) {
            throw new IllegalStateException("Subsystem nicht instanziierbar: " + type.getName(), e);
        }
    }

    private static void detectCycle(Map<Class<?>, List<Class<?>>> graph) {
        Map<Class<?>, Integer> color = new HashMap<>();
        Deque<Class<?>> path = new ArrayDeque<>();
        for (Class<?> node : graph.keySet()) {
            if (!color.containsKey(node)) {
                visit(node, graph, color, path);
            }
        }
    }

    private static void visit(Class<?> node, Map<Class<?>, List<Class<?>>> graph, Map<Class<?>, Integer> color,
                              Deque<Class<?>> path) {
        color.put(node, 1);
        path.addLast(node);
        for (Class<?> dep : graph.getOrDefault(node, List.of())) {
            if (!graph.containsKey(dep)) {
                continue;
            }
            Integer c = color.get(dep);
            if (c == null) {
                visit(dep, graph, color, path);
            } else if (c == 1) {
                List<Class<?>> cycle = new ArrayList<>();
                boolean inCycle = false;
                for (Class<?> p : path) {
                    inCycle |= p == dep;
                    if (inCycle) {
                        cycle.add(p);
                    }
                }
                cycle.add(dep);
                throw new KernelCycleException(cycle);
            }
        }
        path.removeLast();
        color.put(node, 2);
    }

    private static List<Class<?>> topologicalOrder(Map<Class<?>, List<Class<?>>> graph) {
        List<Class<?>> result = new ArrayList<>();
        Set<Class<?>> done = new LinkedHashSet<>();
        while (result.size() < graph.size()) {
            for (Map.Entry<Class<?>, List<Class<?>>> entry : graph.entrySet()) {
                if (done.contains(entry.getKey())) {
                    continue;
                }
                boolean ready = true;
                for (Class<?> dep : entry.getValue()) {
                    if (graph.containsKey(dep) && !done.contains(dep)) {
                        ready = false;
                        break;
                    }
                }
                if (ready) {
                    done.add(entry.getKey());
                    result.add(entry.getKey());
                    break;
                }
            }
        }
        return result;
    }
}
