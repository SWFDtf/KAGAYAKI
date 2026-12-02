package de.swfdtf.platform;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Akzeptanztest für {@code #2835}: Eine Mock-{@code steam_api64}-Bibliothek (echte, per {@code cc} übersetzte native
 * Bibliothek, über FFM geladen) bestätigt den {@code SteamAPI_RunCallbacks()}-Aufruf und den Achievement-Sync.
 */
class SteamStorefrontProviderTest {

    @TempDir
    Path work;

    @BeforeAll
    static void requireCompiler() {
        assumeTrue(NativeMockLibrary.available(), "kein C-Compiler / FFM");
    }

    private Path mock(String... flags) throws IOException, InterruptedException {
        return NativeMockLibrary.compile(work, "steam_api_mock", SteamMockSource.C, flags);
    }

    @Test
    void pumpCallsSteamApiRunCallbacksThroughFfm() throws Exception {
        Path lib = mock();
        try (SteamStorefrontProvider steam = SteamStorefrontProvider.load(lib.toString())) {
            assertTrue(steam.initialize());
            assertEquals(0, NativeMockLibrary.callInt(lib, "Mock_RunCallbacksCount"));
            steam.pump();
            steam.pump();
            steam.pump();
            assertEquals(3, NativeMockLibrary.callInt(lib, "Mock_RunCallbacksCount"));
        }
    }

    @Test
    void achievementSyncSetsAndStoresNativelyAndReadsBack() throws Exception {
        Path lib = mock();
        try (SteamStorefrontProvider steam = SteamStorefrontProvider.load(lib.toString())) {
            assertTrue(steam.initialize());
            assertEquals("76561198000000042", steam.userId());
            assertFalse(steam.achievement("ACH_WIN"));
            steam.setAchievement("ACH_WIN");
            assertEquals(1, NativeMockLibrary.callInt(lib, "Mock_AchievementCount"));
            assertEquals(1, NativeMockLibrary.callInt(lib, "Mock_StoreStatsCount"));
            assertTrue(steam.achievement("ACH_WIN"));
            assertFalse(steam.achievement("ACH_OTHER"));
        }
    }

    @Test
    void storefrontServiceUnlockReachesNativeLibraryWithMappedId() throws Exception {
        Path lib = mock();
        SteamStorefrontProvider steam = SteamStorefrontProvider.load(lib.toString());
        StorefrontService store = StorefrontServices.select(List.of(steam),
                Map.of(StorefrontKind.STEAM, Map.of("FINAL_BOSS", "ACH_FINAL_BOSS")), null, "local");
        assertInstanceOf(SdkStorefrontService.class, store);
        assertEquals(StorefrontKind.STEAM, store.kind());
        assertTrue(store.unlockAchievement("FINAL_BOSS"));
        assertFalse(store.unlockAchievement("FINAL_BOSS"));
        assertEquals(1, NativeMockLibrary.callInt(lib, "Mock_AchievementCount"));
        assertTrue(steam.achievement("ACH_FINAL_BOSS"));
        steam.close();
    }

    @Test
    void cloudSavesAndQuotaGoThroughNativeRemoteStorage() throws Exception {
        Path lib = mock();
        try (SteamStorefrontProvider steam = SteamStorefrontProvider.load(lib.toString())) {
            assertTrue(steam.initialize());
            assertTrue(steam.cloudRead("slot1.sav").isEmpty());
            assertEquals(new SteamStorefrontProvider.CloudQuota(1_000_000, 1_000_000), steam.cloudQuota());
            byte[] data = "chapter=7;flags=abc".getBytes(StandardCharsets.UTF_8);
            steam.cloudWrite("slot1.sav", data);
            assertArrayEquals(data, steam.cloudRead("slot1.sav").orElseThrow());
            SteamStorefrontProvider.CloudQuota quota = steam.cloudQuota();
            assertEquals(data.length, quota.usedBytes());
            assertEquals(1_000_000 - data.length, quota.availableBytes());
            assertThrows(StoreSdkException.class, () -> steam.cloudWrite("big.sav", new byte[300]));
        }
    }

    @Test
    void statsRoundTrip() throws Exception {
        Path lib = mock();
        try (SteamStorefrontProvider steam = SteamStorefrontProvider.load(lib.toString())) {
            assertTrue(steam.initialize());
            steam.setIntStat("kills", 41);
            assertEquals(41, steam.intStat("kills"));
            assertEquals(1, NativeMockLibrary.callInt(lib, "Mock_StoreStatsCount"));
            assertThrows(StoreSdkException.class, () -> steam.intStat("unknown"));
        }
    }

    @Test
    void overlayCallbackIsDeliveredThroughNativeVtableOnRunCallbacks() throws Exception {
        Path lib = mock();
        try (SteamStorefrontProvider steam = SteamStorefrontProvider.load(lib.toString())) {
            assertTrue(steam.initialize());
            assertEquals(SteamStorefrontProvider.OVERLAY_CALLBACK_ID, NativeMockLibrary.callInt(lib,
                    "Mock_CallbackId"));
            assertEquals(1, NativeMockLibrary.callInt(lib, "Mock_RegisteredCallbacks"));
            assertFalse(steam.overlayActive());
            NativeMockLibrary.callVoid(lib, "Mock_FireOverlay", 1);
            steam.pump();
            assertTrue(steam.overlayActive());
            assertEquals(12, NativeMockLibrary.callInt(lib, "Mock_CallbackSize"));
            NativeMockLibrary.callVoid(lib, "Mock_FireOverlay", 0);
            steam.pump();
            assertFalse(steam.overlayActive());
        }
    }

    @Test
    void closeUnregistersCallbackAndIsIdempotent() throws Exception {
        Path lib = mock();
        SteamStorefrontProvider steam = SteamStorefrontProvider.load(lib.toString());
        assertTrue(steam.initialize());
        steam.close();
        steam.close();
        assertEquals(0, NativeMockLibrary.callInt(lib, "Mock_RegisteredCallbacks"));
        assertThrows(StoreSdkException.class, steam::pump);
    }

    @Test
    void failingSteamInitFallsBackToOfflineProvider() throws Exception {
        Path lib = mock("-DFAIL_INIT");
        SteamStorefrontProvider steam = SteamStorefrontProvider.load(lib.toString());
        assertFalse(steam.initialize());
        StorefrontService store = StorefrontServices.select(List.of(steam), Map.of(), null, "local");
        assertInstanceOf(OfflineStorefrontService.class, store);
    }

    @Test
    void missingLibraryFallsBackToOfflineProvider() {
        SteamStorefrontProvider steam = SteamStorefrontProvider.load(work.resolve("steam_api64_missing").toString());
        assertFalse(steam.initialize());
        assertThrows(StoreSdkException.class, steam::pump);
        assertInstanceOf(OfflineStorefrontService.class,
                StorefrontServices.select(List.of(steam), Map.of(), null, "local"));
    }

    @Test
    void libraryWithoutRequiredSymbolsIsRejectedCleanly() throws Exception {
        Path lib = NativeMockLibrary.compile(work, "empty_mock", "int unrelated(void) { return 1; }\n");
        assertFalse(SteamStorefrontProvider.load(lib.toString()).initialize());
    }
}
