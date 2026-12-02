package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests der EOS-Besonderheiten ({@code #2837}): Mock-Handles, Cloud-Locks, Offline-Fallback. */
class EosStorefrontProviderTest extends StoreSdkBridgeContract {

    @Override
    StoreSdkBridge create() {
        return new EosStorefrontProvider(new MockEosNative());
    }

    @Test
    void contractHoldsThroughStorefrontServiceWithMappedIds() {
        MockEosNative sdk = new MockEosNative();
        StorefrontService store = StorefrontServices.select(List.of(new EosStorefrontProvider(sdk)),
                Map.of(StorefrontKind.EPIC, Map.of("FINAL_BOSS", "6a1f0c-final-boss")), null, "local");
        assertEquals(StorefrontKind.EPIC, store.kind());
        assertTrue(store.unlockAchievement("FINAL_BOSS"));
        assertFalse(store.unlockAchievement("FINAL_BOSS"));
        assertTrue(sdk.isUnlocked(MockEosNative.ACHIEVEMENTS, "6a1f0c-final-boss"));
    }

    @Test
    void invalidHandlesOrMissingSdkFallBackToOffline() {
        for (EosStorefrontProvider provider : List.of(
                new EosStorefrontProvider(new MockEosNative(true, 0, MockEosNative.STORAGE)),
                new EosStorefrontProvider(new MockEosNative(true, MockEosNative.ACHIEVEMENTS, 0)),
                new EosStorefrontProvider(new MockEosNative(false, MockEosNative.ACHIEVEMENTS, MockEosNative.STORAGE)),
                new EosStorefrontProvider(null))) {
            assertFalse(provider.initialize());
            assertThrows(StoreSdkException.class, () -> provider.achievement("ACH_A"));
            assertInstanceOf(OfflineStorefrontService.class,
                    StorefrontServices.select(List.of(provider), Map.of(), null, "local"));
        }
    }

    @Test
    void wrongHandleInNativeLayerSurfacesAsStoreSdkException() {
        MockEosNative sdk = new MockEosNative();
        assertThrows(StoreSdkException.class, () -> sdk.unlockAchievement(42, "ACH_A"));
        assertThrows(StoreSdkException.class, () -> sdk.readFile(42, "x"));
    }

    @Test
    void pumpTicksAndCloseReleasesPlatformOnce() {
        MockEosNative sdk = new MockEosNative();
        EosStorefrontProvider provider = new EosStorefrontProvider(sdk);
        assertTrue(provider.initialize());
        provider.pump();
        provider.pump();
        assertEquals(2, sdk.ticks);
        provider.close();
        provider.close();
        assertEquals(1, sdk.closed);
        assertThrows(StoreSdkException.class, provider::pump);
    }

    @Test
    void concurrentWritesToOneSlotAreSerializedByTheCloudLock() throws Exception {
        MockEosNative sdk = new MockEosNative();
        EosStorefrontProvider provider = new EosStorefrontProvider(sdk);
        assertTrue(provider.initialize());
        int writers = 8;
        ExecutorService pool = Executors.newFixedThreadPool(writers);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        for (int w = 0; w < writers; w++) {
            byte[] payload = new byte[4096];
            java.util.Arrays.fill(payload, (byte) (w + 1));
            futures.add(pool.submit(() -> {
                start.await();
                for (int i = 0; i < 20; i++) {
                    provider.cloudWrite("shared.sav", payload);
                    byte[] read = provider.cloudRead("shared.sav").orElseThrow();
                    for (byte b : read) {
                        if (b != read[0]) {
                            throw new AssertionError("gemischter Inhalt");
                        }
                    }
                }
                return null;
            }));
        }
        start.countDown();
        for (Future<?> f : futures) {
            f.get(60, TimeUnit.SECONDS);
        }
        pool.shutdownNow();
        assertEquals(1, sdk.maxConcurrentWrites);
        byte[] last = provider.cloudRead("shared.sav").orElseThrow();
        assertEquals(4096, last.length);
        provider.close();
    }
}
