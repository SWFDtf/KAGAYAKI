package de.swfdtf.core;

import java.nio.file.NoSuchFileException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentSkipListMap;

/**
 * Thread-sichere, beschreibbare {@link VfsSource} im Speicher ({@code #5424}).
 *
 * <p>Dient als Speicher für Plattformen ohne persistenten Schreibzugriff (Web: IndexedDB-/OPFS-Ersatz) und als
 * Fallback, wenn {@code PlatformCapabilities} keinen Schreibzugriff meldet ({@code #5425}).</p>
 */
public final class InMemoryVfsSource implements VfsSource {

    private final String name;
    private final Map<String, byte[]> files = new ConcurrentSkipListMap<>();

    /**
     * Erzeugt eine leere Quelle.
     *
     * @param name Name für {@link #describe()}
     */
    public InMemoryVfsSource(String name) {
        this.name = name;
    }

    @Override
    public String describe() {
        return "memory:" + name;
    }

    @Override
    public boolean exists(String path) {
        return files.containsKey(path);
    }

    @Override
    public byte[] read(String path) throws NoSuchFileException {
        byte[] data = files.get(path);
        if (data == null) {
            throw new NoSuchFileException(describe() + "/" + path);
        }
        return data.clone();
    }

    @Override
    public List<String> list(String directory) {
        String prefix = directory.isEmpty() ? "" : directory + "/";
        List<String> out = new ArrayList<>();
        for (String key : files.keySet()) {
            if (key.startsWith(prefix)) {
                out.add(key);
            }
        }
        return out;
    }

    @Override
    public boolean writable() {
        return true;
    }

    @Override
    public void write(String path, byte[] data) {
        files.put(path, data.clone());
    }

    @Override
    public boolean delete(String path) {
        return files.remove(path) != null;
    }
}
