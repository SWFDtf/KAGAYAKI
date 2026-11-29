package de.swfdtf.state;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * {@link StateStore}-Dekorator, der einzelne State-Pfade als {@link UiSignal} in einem {@link SignalGraph}
 * veröffentlicht ({@code #1824}, MVVM-Data-Binding). Schreibzugriffe über {@link #set(String, Object)} gehen an den
 * Delegate und aktualisieren – falls für den Pfad ein Signal existiert – genau dieses Signal; die Propagation
 * erreicht nur die davon abhängigen {@link ComputedSignal}s und Bindings. Pfad-Lookup und Propagation sind im
 * Steady-State allokationsfrei (vorausgesetzt, der Delegate alloziert beim Überschreiben eines vorhandenen
 * Schlüssels nicht, wie {@link SimpleStateStore}).
 */
public final class SignalStateStore implements StateStore {

    private final StateStore delegate;
    private final SignalGraph graph;
    private final Map<String, UiSignal> signals = new HashMap<>();

    /**
     * Erzeugt den Dekorator mit eigenem Graphen.
     *
     * @param delegate dekorierter Store
     */
    public SignalStateStore(StateStore delegate) {
        this(delegate, new SignalGraph());
    }

    /**
     * Erzeugt den Dekorator auf einem vorhandenen Graphen.
     *
     * @param delegate dekorierter Store
     * @param graph    Signal-Graph
     */
    public SignalStateStore(StateStore delegate, SignalGraph graph) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.graph = Objects.requireNonNull(graph, "graph");
    }

    /**
     * Liefert den Signal-Graphen.
     *
     * @return Graph
     */
    public SignalGraph graph() {
        return graph;
    }

    /**
     * Liefert den dekorierten Store.
     *
     * @return Delegate
     */
    public StateStore delegate() {
        return delegate;
    }

    /**
     * Liefert (und erzeugt beim ersten Zugriff) das Signal eines State-Pfades.
     *
     * @param path State-Pfad, z. B. {@code "player.hp"}
     * @return Signal mit dem aktuellen Wert
     */
    public UiSignal signal(String path) {
        Objects.requireNonNull(path, "path");
        UiSignal existing = signals.get(path);
        if (existing != null) {
            return existing;
        }
        UiSignal created = graph.signalOf(path, delegate.get(path));
        signals.put(path, created);
        return created;
    }

    /**
     * Liefert die Pfade, für die Signale existieren.
     *
     * @return beobachtete Pfade
     */
    public Set<String> observedPaths() {
        return Set.copyOf(signals.keySet());
    }

    @Override
    public void set(String key, Object value) {
        delegate.set(key, value);
        UiSignal s = signals.get(key);
        if (s != null) {
            s.setValue(value);
        }
    }

    @Override
    public Object get(String key) {
        return delegate.get(key);
    }

    @Override
    public Object getOrDefault(String key, Object defaultValue) {
        return delegate.getOrDefault(key, defaultValue);
    }

    @Override
    public String getString(String key, String defaultValue) {
        return delegate.getString(key, defaultValue);
    }

    @Override
    public int getInt(String key, int defaultValue) {
        return delegate.getInt(key, defaultValue);
    }

    @Override
    public double getDouble(String key, double defaultValue) {
        return delegate.getDouble(key, defaultValue);
    }

    @Override
    public boolean getBoolean(String key, boolean defaultValue) {
        return delegate.getBoolean(key, defaultValue);
    }

    @Override
    public boolean has(String key) {
        return delegate.has(key);
    }

    @Override
    public Object remove(String key) {
        Object old = delegate.remove(key);
        UiSignal s = signals.get(key);
        if (s != null) {
            s.setValue(null);
        }
        return old;
    }

    @Override
    public Set<String> keys() {
        return delegate.keys();
    }

    @Override
    public Map<String, Object> snapshotMap() {
        return delegate.snapshotMap();
    }

    @Override
    public void restoreMap(Map<String, Object> snapshot) {
        delegate.restoreMap(snapshot);
        refreshAll();
    }

    @Override
    public void blockRollback() {
        delegate.blockRollback();
    }

    @Override
    public boolean isRollbackBlocked() {
        return delegate.isRollbackBlocked();
    }

    @Override
    public void clear() {
        delegate.clear();
        refreshAll();
    }

    private void refreshAll() {
        graph.batch(() -> {
            for (Map.Entry<String, UiSignal> e : signals.entrySet()) {
                e.getValue().setValue(delegate.get(e.getKey()));
            }
        });
    }
}
