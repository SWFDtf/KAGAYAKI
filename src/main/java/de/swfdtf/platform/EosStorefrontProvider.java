package de.swfdtf.platform;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Epic-Online-Services-Adapter ({@code #2837}) für plattformübergreifende Cloud-Saves, Achievements und
 * Player-Data-Storage über {@link EosNative}. Als {@link StoreSdkBridge} verhält er sich identisch zu den übrigen
 * Store-Adaptern (Vertrag: {@code StoreSdkBridgeContract}); ein ungültiges Interface-Handle oder ein fehlender
 * Native-Layer meldet {@link StoreSdkException} bzw. {@link #initialize()} {@code false} und löst den
 * Offline-Fallback aus.
 *
 * <p>Cloud-Locks: Schreib- und Lesezugriffe auf denselben Slot werden über einen Lock je Dateiname serialisiert,
 * sodass nebenläufige {@link #cloudWrite}-Aufrufe nie zu gemischten Inhalten führen. Thread-sicher.</p>
 */
public final class EosStorefrontProvider implements StoreSdkBridge, AutoCloseable {

    /** Kandidaten für den SDK-Bibliotheksnamen (Windows, macOS, Linux). */
    public static final List<String> LIBRARY_CANDIDATES = List.of("EOSSDK-Win64-Shipping",
            "libEOSSDK-Mac-Shipping.dylib", "libEOSSDK-Linux-Shipping.so");

    private final EosNative nativeSdk;
    private final ConcurrentHashMap<String, ReentrantLock> locks = new ConcurrentHashMap<>();
    private volatile boolean ready;
    private volatile long achievements;
    private volatile long storage;

    /**
     * Erzeugt den Adapter.
     *
     * @param nativeSdk Native-Layer oder {@code null}, wenn das SDK nicht ladbar ist (dann Offline-Fallback)
     */
    public EosStorefrontProvider(EosNative nativeSdk) {
        this.nativeSdk = nativeSdk;
    }

    @Override
    public StorefrontKind kind() {
        return StorefrontKind.EPIC;
    }

    @Override
    public synchronized boolean initialize() {
        if (ready) {
            return true;
        }
        if (nativeSdk == null || !nativeSdk.initialize()) {
            return false;
        }
        long a = nativeSdk.achievementsHandle();
        long s = nativeSdk.storageHandle();
        if (a == 0 || s == 0) {
            nativeSdk.close();
            return false;
        }
        achievements = a;
        storage = s;
        ready = true;
        return true;
    }

    /**
     * Treibt das SDK an ({@code EOS_Platform_Tick}); einmal pro Frame aufrufen.
     */
    public void pump() {
        requireReady();
        nativeSdk.tick();
    }

    @Override
    public String userId() {
        requireReady();
        return nativeSdk.productUserId();
    }

    @Override
    public void setAchievement(String storeAchievementId) {
        requireReady();
        nativeSdk.unlockAchievement(achievements, storeAchievementId);
    }

    @Override
    public boolean achievement(String storeAchievementId) {
        requireReady();
        return nativeSdk.isUnlocked(achievements, storeAchievementId);
    }

    @Override
    public void cloudWrite(String name, byte[] data) {
        requireReady();
        Objects.requireNonNull(data, "data");
        ReentrantLock lock = locks.computeIfAbsent(name, key -> new ReentrantLock());
        lock.lock();
        try {
            nativeSdk.writeFile(storage, name, data.clone());
        } finally {
            lock.unlock();
        }
    }

    @Override
    public Optional<byte[]> cloudRead(String name) {
        requireReady();
        ReentrantLock lock = locks.computeIfAbsent(name, key -> new ReentrantLock());
        lock.lock();
        try {
            return nativeSdk.readFile(storage, name).map(byte[]::clone);
        } finally {
            lock.unlock();
        }
    }

    @Override
    public boolean overlayActive() {
        return false;
    }

    @Override
    public List<StorefrontService.WorkshopItem> subscribedItems() {
        return List.of();
    }

    @Override
    public StorefrontService.WorkshopItem publishItem(String title, byte[] content) {
        throw new UnsupportedOperationException("EOS kennt keinen Workshop");
    }

    @Override
    public synchronized void close() {
        if (ready) {
            ready = false;
            nativeSdk.close();
        }
    }

    private void requireReady() {
        if (!ready) {
            throw new StoreSdkException("EOS-SDK nicht initialisiert");
        }
    }
}
