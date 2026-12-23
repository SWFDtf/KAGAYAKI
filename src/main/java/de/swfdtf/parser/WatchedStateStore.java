package de.swfdtf.parser;

import de.swfdtf.state.StateStore;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.regex.Pattern;

/** State-Sicht für Java-Blöcke, die Schreibzugriffe und Löschungen beobachteter Keys meldet ({@code #1263}). */
record WatchedStateStore(StateStore delegate, Consumer<String> onWrite, List<Pattern> patterns)
        implements StateStore {

    private void touched(String key) {
        if (patterns.stream().anyMatch(p -> p.matcher(key).matches())) {
            onWrite.accept(key);
        }
    }

    @Override
    public void set(String key, Object value) {
        delegate.set(key, value);
        touched(key);
    }

    @Override
    public Object remove(String key) {
        Object old = delegate.remove(key);
        touched(key);
        return old;
    }

    @Override
    public void clear() {
        Set<String> keys = delegate.keys();
        delegate.clear();
        keys.forEach(this::touched);
    }

    @Override
    public void restoreMap(Map<String, Object> snapshot) {
        Map<String, Object> before = delegate.snapshotMap();
        delegate.restoreMap(snapshot);
        before.forEach((k, v) -> {
            if (!v.equals(snapshot.get(k))) {
                touched(k);
            }
        });
        snapshot.keySet().stream().filter(k -> !before.containsKey(k)).forEach(this::touched);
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
    public Set<String> keys() {
        return delegate.keys();
    }

    @Override
    public Map<String, Object> snapshotMap() {
        return delegate.snapshotMap();
    }

    @Override
    public void blockRollback() {
        delegate.blockRollback();
    }

    @Override
    public boolean isRollbackBlocked() {
        return delegate.isRollbackBlocked();
    }
}
