package de.swfdtf.platform;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #2826}: Spiel-Code ruft {@code StorefrontService.unlockAchievement(...)} identisch unter
 * Steam, GOG, Epic und Standalone auf; ohne laufenden Store-Client greift automatisch der DRM-freie Offline-Fallback.
 */
class StorefrontServiceTest {

    private static final Map<StorefrontKind, Map<String, String>> IDS = Map.of(
            StorefrontKind.STEAM, Map.of("FINAL_BOSS", "ACH_FINAL_BOSS", "TRUE_END", "ACH_TRUE_END"),
            StorefrontKind.GOG, Map.of("FINAL_BOSS", "final_boss", "TRUE_END", "true_end"),
            StorefrontKind.EPIC, Map.of("FINAL_BOSS", "6a1f0c-final-boss", "TRUE_END", "6a1f0d-true-end"));

    @TempDir
    Path work;

    /** Unveränderter Spiel-Code: kennt nur die plattformneutrale Schnittstelle. */
    private static boolean onFinalBossDefeated(StorefrontService store) {
        boolean fresh = store.unlockAchievement("FINAL_BOSS");
        store.writeCloudSave("slot1", "chapter=7".getBytes(StandardCharsets.UTF_8));
        return fresh;
    }

    private static SimulatedStoreSdkBridge bridge(StorefrontKind kind) {
        return new SimulatedStoreSdkBridge(kind, kind.name().toLowerCase(java.util.Locale.ROOT) + "-user-42",
                Set.copyOf(IDS.get(kind).values()));
    }

    @Test
    void gameCodeUnlocksAchievementIdenticallyUnderSteamGogEpicAndStandalone() {
        for (StorefrontKind kind : List.of(StorefrontKind.STEAM, StorefrontKind.GOG, StorefrontKind.EPIC)) {
            SimulatedStoreSdkBridge sdk = bridge(kind);
            StorefrontService store = StorefrontServices.select(List.of(sdk), IDS, work.resolve(kind.name()), "local");
            assertInstanceOf(SdkStorefrontService.class, store);
            assertEquals(kind, store.kind());
            assertEquals(kind.name().toLowerCase(java.util.Locale.ROOT) + "-user-42", store.userId());

            assertTrue(onFinalBossDefeated(store), kind + ": neu freigeschaltet");
            assertFalse(onFinalBossDefeated(store), kind + ": idempotent");
            assertTrue(store.isAchievementUnlocked("FINAL_BOSS"));
            assertEquals(Set.of(IDS.get(kind).get("FINAL_BOSS")), sdk.storeUnlocked(), kind + ": native Kennung");
            assertTrue(sdk.calls().contains("setAchievement(" + IDS.get(kind).get("FINAL_BOSS") + ")"));
            assertArrayEquals("chapter=7".getBytes(StandardCharsets.UTF_8), store.readCloudSave("slot1").orElseThrow());
            assertEquals(StorefrontService.OverlayStatus.INACTIVE, store.overlayStatus());
            sdk.setOverlayActive(true);
            assertEquals(StorefrontService.OverlayStatus.ACTIVE, store.overlayStatus());
            StorefrontService.WorkshopItem item = store.publishWorkshopItem("Neue Route", new byte[123]);
            assertEquals(List.of(item), store.workshopItems());
        }

        Path standaloneDir = work.resolve("standalone");
        StorefrontService standalone = StorefrontServices.select(List.of(), IDS, standaloneDir, "spieler");
        assertInstanceOf(OfflineStorefrontService.class, standalone);
        assertEquals(StorefrontKind.STANDALONE, standalone.kind());
        assertTrue(onFinalBossDefeated(standalone));
        assertFalse(onFinalBossDefeated(standalone));
        assertEquals(StorefrontService.OverlayStatus.UNAVAILABLE, standalone.overlayStatus());
        standalone.publishWorkshopItem("Lokaler Mod", new byte[7]);

        // DRM-frei persistent: ein neuer Start sieht Achievement, Save und lokalen Mod.
        OfflineStorefrontService reloaded = new OfflineStorefrontService(standaloneDir, "spieler");
        assertEquals(Set.of("FINAL_BOSS"), reloaded.unlockedAchievements());
        assertEquals("chapter=7", new String(reloaded.readCloudSave("slot1").orElseThrow(), StandardCharsets.UTF_8));
        assertEquals(1, reloaded.workshopItems().size());
        assertEquals(7, reloaded.workshopItems().get(0).sizeBytes());
    }

    @Test
    void missingStoreClientFallsBackToOfflineAndSyncsPendingUnlocksLater() {
        SimulatedStoreSdkBridge steam = bridge(StorefrontKind.STEAM);
        steam.setClientRunning(false);
        StorefrontService atStart = StorefrontServices.select(List.of(steam), IDS, null, "local");
        assertInstanceOf(OfflineStorefrontService.class, atStart, "kein Client beim Start → Offline");
        assertTrue(onFinalBossDefeated(atStart));

        SimulatedStoreSdkBridge gog = bridge(StorefrontKind.GOG);
        StorefrontService chosen = StorefrontServices.select(List.of(steam, gog), IDS, null, "local");
        assertEquals(StorefrontKind.GOG, chosen.kind(), "nächster Adapter in Prioritätsreihenfolge");

        steam.setClientRunning(true);
        SdkStorefrontService live = (SdkStorefrontService) StorefrontServices.select(List.of(steam), IDS,
                work.resolve("fallback"), "local");
        steam.setClientRunning(false);
        assertTrue(onFinalBossDefeated(live), "Spiel-Code läuft unverändert weiter");
        assertFalse(live.isOnline());
        assertEquals(StorefrontKind.STANDALONE, live.kind());
        assertTrue(live.isAchievementUnlocked("FINAL_BOSS"));
        assertEquals(StorefrontService.OverlayStatus.UNAVAILABLE, live.overlayStatus());
        assertEquals(2, live.pendingCount());
        assertTrue(steam.storeUnlocked().isEmpty());

        assertFalse(live.syncPending(), "Client noch weg");
        steam.setClientRunning(true);
        assertTrue(live.syncPending());
        assertEquals(Set.of("ACH_FINAL_BOSS"), steam.storeUnlocked());
        assertEquals(StorefrontKind.STEAM, live.kind());
        assertEquals("chapter=7", new String(live.readCloudSave("slot1").orElseThrow(), StandardCharsets.UTF_8));
        assertEquals(0, live.pendingCount());
        assertTrue(live.unlockAchievement("TRUE_END"));
        assertEquals(Set.of("FINAL_BOSS", "TRUE_END"), live.unlockedAchievements());
    }
}
