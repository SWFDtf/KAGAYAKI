package de.swfdtf.platform;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Testdouble des EOS-SDK mit Mock-Handles ({@code #2837}): prüft Handles wie die echten {@code EOS_H*}-Zeiger. */
final class MockEosNative implements EosNative {

    static final long ACHIEVEMENTS = 0xA11CE;
    static final long STORAGE = 0x57024E;

    private final Set<String> unlocked = new HashSet<>();
    private final Map<String, byte[]> files = new HashMap<>();
    private final boolean initResult;
    private final long achievementsHandle;
    private final long storageHandle;
    int ticks;
    int closed;
    int maxConcurrentWrites;
    private int writing;

    MockEosNative() {
        this(true, ACHIEVEMENTS, STORAGE);
    }

    MockEosNative(boolean initResult, long achievementsHandle, long storageHandle) {
        this.initResult = initResult;
        this.achievementsHandle = achievementsHandle;
        this.storageHandle = storageHandle;
    }

    @Override
    public boolean initialize() {
        return initResult;
    }

    @Override
    public synchronized void tick() {
        ticks++;
    }

    @Override
    public String productUserId() {
        return "eos-product-user-7";
    }

    @Override
    public long achievementsHandle() {
        return achievementsHandle;
    }

    @Override
    public long storageHandle() {
        return storageHandle;
    }

    @Override
    public synchronized void unlockAchievement(long handle, String id) {
        if (handle != ACHIEVEMENTS) {
            throw new StoreSdkException("Ungültiges EOS_HAchievements: " + handle);
        }
        unlocked.add(id);
    }

    @Override
    public synchronized boolean isUnlocked(long handle, String id) {
        if (handle != ACHIEVEMENTS) {
            throw new StoreSdkException("Ungültiges EOS_HAchievements: " + handle);
        }
        return unlocked.contains(id);
    }

    @Override
    public void writeFile(long handle, String name, byte[] data) {
        if (handle != STORAGE) {
            throw new StoreSdkException("Ungültiges EOS_HPlayerDataStorage: " + handle);
        }
        // Schreiben ist absichtlich nicht atomar: ohne Lock des Adapters würden Inhalte vermischt.
        byte[] target = new byte[data.length];
        synchronized (this) {
            writing++;
            maxConcurrentWrites = Math.max(maxConcurrentWrites, writing);
            files.put(name, target);
        }
        for (int i = 0; i < data.length; i++) {
            target[i] = data[i];
            if (i % 64 == 0) {
                Thread.yield();
            }
        }
        synchronized (this) {
            writing--;
        }
    }

    @Override
    public synchronized Optional<byte[]> readFile(long handle, String name) {
        if (handle != STORAGE) {
            throw new StoreSdkException("Ungültiges EOS_HPlayerDataStorage: " + handle);
        }
        byte[] data = files.get(name);
        return data == null ? Optional.empty() : Optional.of(data.clone());
    }

    @Override
    public synchronized void close() {
        closed++;
    }
}
