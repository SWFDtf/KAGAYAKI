package de.swfdtf.platform;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Akzeptanztest für {@code #2836}: Der Adapter schaltet bei fehlender {@code Galaxy64.dll} oder
 * {@code libGalaxy64.so} sauber auf den lokalen Offline-Provider zurück.
 */
class GalaxyStorefrontProviderTest extends StoreSdkBridgeContract {

    @TempDir
    Path work;

    @Override
    StoreSdkBridge create() throws Exception {
        assumeTrue(NativeMockLibrary.available(), "kein C-Compiler / FFM");
        Path lib = NativeMockLibrary.compile(work, "Galaxy64", GalaxyMockSource.C);
        return GalaxyStorefrontProvider.load(List.of(lib.toString()), "client-1", "secret-1");
    }

    @Test
    void missingDefaultLibrariesFallBackToOfflineProvider() throws Exception {
        // Standardkandidaten Galaxy64.dll / libGalaxy64.so existieren in der Testumgebung nicht.
        GalaxyStorefrontProvider galaxy = GalaxyStorefrontProvider.loadDefault("client-1", "secret-1");
        assertFalse(galaxy.initialize());
        Path offlineDir = work.resolve("offline");
        StorefrontService store = StorefrontServices.select(List.of(galaxy),
                Map.of(StorefrontKind.GOG, Map.of("WIN", "win")), offlineDir, "local-user");
        assertInstanceOf(OfflineStorefrontService.class, store);
        assertEquals(StorefrontKind.STANDALONE, store.kind());
        assertTrue(store.unlockAchievement("WIN"));
        store.writeCloudSave("slot1", "x".getBytes(StandardCharsets.UTF_8));
        assertTrue(Files.exists(offlineDir.resolve("achievements.txt")));
        assertArrayEquals("x".getBytes(StandardCharsets.UTF_8), store.readCloudSave("slot1").orElseThrow());
    }

    @Test
    void explicitlyMissingWindowsAndLinuxLibrariesFallBack() {
        GalaxyStorefrontProvider galaxy = GalaxyStorefrontProvider.load(
                List.of(work.resolve("Galaxy64.dll").toString(), work.resolve("libGalaxy64.so").toString()),
                "client-1", "secret-1");
        assertFalse(galaxy.initialize());
        assertInstanceOf(OfflineStorefrontService.class,
                StorefrontServices.select(List.of(galaxy), Map.of(), null, "local"));
    }

    @Test
    void wrongCredentialsOrFailedSignInFallBackToOffline() throws Exception {
        assumeTrue(NativeMockLibrary.available(), "kein C-Compiler / FFM");
        Path lib = NativeMockLibrary.compile(work, "Galaxy64", GalaxyMockSource.C);
        assertFalse(GalaxyStorefrontProvider.load(List.of(lib.toString()), "client-1", "falsch").initialize());
        Files.createDirectories(work.resolve("sub"));
        Path failing = NativeMockLibrary.compile(work.resolve("sub"), "Galaxy64", GalaxyMockSource.C, "-DFAIL_SIGNIN");
        GalaxyStorefrontProvider galaxy = GalaxyStorefrontProvider.load(List.of(failing.toString()), "client-1",
                "secret-1");
        assertFalse(galaxy.initialize());
        assertEquals(1, NativeMockLibrary.callInt(failing, "Mock_ShutdownCount"));
    }

    @Test
    void authenticatedAdapterUsesGalaxyForAchievementsAndCloud() throws Exception {
        assumeTrue(NativeMockLibrary.available(), "kein C-Compiler / FFM");
        Path lib = NativeMockLibrary.compile(work, "Galaxy64", GalaxyMockSource.C);
        GalaxyStorefrontProvider galaxy = GalaxyStorefrontProvider.load(List.of(lib.toString()), "client-1",
                "secret-1");
        StorefrontService store = StorefrontServices.select(List.of(galaxy),
                Map.of(StorefrontKind.GOG, Map.of("WIN", "gog_win")), null, "local");
        assertEquals(StorefrontKind.GOG, store.kind());
        assertEquals("1234567890123", store.userId());
        assertTrue(store.unlockAchievement("WIN"));
        assertTrue(galaxy.achievement("gog_win"));
        galaxy.pump();
        assertEquals(1, NativeMockLibrary.callInt(lib, "Mock_ProcessedCount"));
        galaxy.close();
        assertEquals(1, NativeMockLibrary.callInt(lib, "Mock_ShutdownCount"));
    }
}
