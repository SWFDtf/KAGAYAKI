package de.swfdtf.platform;

import de.swfdtf.platform.CloudSaveProvider.Choice;
import de.swfdtf.platform.CloudSaveProvider.ConflictRequest;
import de.swfdtf.platform.CloudSaveProvider.Outcome;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5496}: divergierende Stände lösen einen Auswahl-Dialog mit beiden Vorschaubildern aus,
 * bevor etwas überschrieben wird.
 */
class CloudSaveProviderTest {

    private static final String SLOT = "slot1";

    private static SaveVersion version(String data, String preview, Instant modified) {
        return new SaveVersion(data.getBytes(StandardCharsets.UTF_8), preview.getBytes(StandardCharsets.UTF_8),
                modified);
    }

    @Test
    void firstSyncUploadsLocalStand() {
        SimulatedCloudSaveBackend backend = new SimulatedCloudSaveBackend("Steam Cloud");
        CloudSaveProvider provider = new CloudSaveProvider(backend, request -> {
            throw new AssertionError("kein Dialog erwartet");
        });
        CloudSaveProvider.SyncResult result = provider.sync(SLOT,
                version("local-1", "preview-1", Instant.parse("2026-12-01T10:00:00Z"))).join();
        assertEquals(Outcome.UPLOADED, result.outcome());
        assertEquals(1, backend.writes());
    }

    @Test
    void onlyLocalChangeUploadsWithoutDialog() {
        SimulatedCloudSaveBackend backend = new SimulatedCloudSaveBackend("iCloud");
        CloudSaveProvider provider = new CloudSaveProvider(backend, request -> {
            throw new AssertionError("kein Dialog erwartet");
        });
        provider.sync(SLOT, version("v1", "p1", Instant.parse("2026-12-01T10:00:00Z"))).join();
        CloudSaveProvider.SyncResult result = provider.sync(SLOT,
                version("v2", "p2", Instant.parse("2026-12-01T11:00:00Z"))).join();
        assertEquals(Outcome.UPLOADED, result.outcome());
        assertArrayEquals("v2".getBytes(StandardCharsets.UTF_8), backend.read(SLOT).orElseThrow().data());
    }

    @Test
    void onlyCloudChangeDownloadsWithoutDialog() {
        SimulatedCloudSaveBackend backend = new SimulatedCloudSaveBackend("Google Drive");
        List<ConflictRequest> requests = new ArrayList<>();
        CloudSaveProvider provider = new CloudSaveProvider(backend, request -> {
            requests.add(request);
            return CompletableFuture.completedFuture(Choice.LOCAL);
        });
        provider.sync(SLOT, version("v1", "p1", Instant.parse("2026-12-01T10:00:00Z"))).join();
        backend.seed(SLOT, version("v-other-device", "p-other", Instant.parse("2026-12-01T12:00:00Z")));

        CloudSaveProvider.SyncResult result = provider.sync(SLOT,
                version("v1", "p1", Instant.parse("2026-12-01T10:00:00Z"))).join();
        assertEquals(Outcome.DOWNLOADED, result.outcome());
        assertArrayEquals("v-other-device".getBytes(StandardCharsets.UTF_8), result.effective().data());
        assertTrue(requests.isEmpty());
    }

    @Test
    void divergentStandsShowDialogWithBothPreviewsAndWriteOnlyAfterChoice() {
        SimulatedCloudSaveBackend backend = new SimulatedCloudSaveBackend("Steam Cloud");
        List<ConflictRequest> requests = new ArrayList<>();
        CompletableFuture<Choice> answer = new CompletableFuture<>();
        CloudSaveProvider provider = new CloudSaveProvider(backend, request -> {
            requests.add(request);
            return answer;
        });
        provider.sync(SLOT, version("base", "base-preview", Instant.parse("2026-12-01T10:00:00Z"))).join();
        int writesBefore = backend.writes();
        backend.seed(SLOT, version("cloud-edit", "cloud-preview", Instant.parse("2026-12-01T12:00:00Z")));

        CompletableFuture<CloudSaveProvider.SyncResult> pending = provider.sync(SLOT,
                version("local-edit", "local-preview", Instant.parse("2026-12-01T11:00:00Z")));
        assertFalse(pending.isDone());
        assertEquals(1, requests.size());
        ConflictRequest shown = requests.get(0);
        assertArrayEquals("local-preview".getBytes(StandardCharsets.UTF_8), shown.local().preview());
        assertArrayEquals("cloud-preview".getBytes(StandardCharsets.UTF_8), shown.cloud().preview());
        assertEquals(Choice.CLOUD, shown.preselected());
        assertEquals(writesBefore, backend.writes());

        answer.complete(Choice.CLOUD);
        CloudSaveProvider.SyncResult result = pending.join();
        assertEquals(Outcome.CONFLICT_RESOLVED_CLOUD, result.outcome());
        assertArrayEquals("cloud-edit".getBytes(StandardCharsets.UTF_8), result.effective().data());
        assertEquals(writesBefore, backend.writes());
    }

    @Test
    void localChoiceOverwritesCloudStand() {
        SimulatedCloudSaveBackend backend = new SimulatedCloudSaveBackend("Steam Cloud");
        CloudSaveProvider provider = new CloudSaveProvider(backend,
                request -> CompletableFuture.completedFuture(Choice.LOCAL));
        provider.sync(SLOT, version("base", "bp", Instant.parse("2026-12-01T10:00:00Z"))).join();
        backend.seed(SLOT, version("cloud-edit", "cp", Instant.parse("2026-12-01T09:00:00Z")));

        CloudSaveProvider.SyncResult result = provider.sync(SLOT,
                version("local-edit", "lp", Instant.parse("2026-12-01T11:00:00Z"))).join();
        assertEquals(Outcome.CONFLICT_RESOLVED_LOCAL, result.outcome());
        assertArrayEquals("local-edit".getBytes(StandardCharsets.UTF_8),
                backend.read(SLOT).orElseThrow().data());
    }
}
