package de.swfdtf.tools;

import de.swfdtf.platform.CloudSaveProvider;
import de.swfdtf.platform.SaveVersion;
import de.swfdtf.platform.SimulatedCloudSaveBackend;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link CloudSaveConflictDialog} zusammen mit {@link CloudSaveProvider} ({@code #5496}).
 */
class CloudSaveConflictDialogTest {

    private static SaveVersion save(String data, String preview, String timestamp) {
        return new SaveVersion(
                data.getBytes(StandardCharsets.UTF_8),
                preview.getBytes(StandardCharsets.UTF_8),
                Instant.parse(timestamp));
    }

    @Test
    void divergentSavesShowDialogWithBothPreviewsAndKeepCloudWhenChosen() {
        SimulatedCloudSaveBackend backend = new SimulatedCloudSaveBackend("Steam Cloud");
        CloudSaveConflictDialog dialog = new CloudSaveConflictDialog();
        CloudSaveProvider provider = new CloudSaveProvider(backend, dialog);

        provider.sync("slot1", save("base", "base-img", "2026-12-01T10:00:00Z")).join();
        int writesBefore = backend.writes();
        backend.seed("slot1", save("cloud", "cloud-png", "2026-12-01T12:00:00Z"));

        CompletableFuture<CloudSaveProvider.SyncResult> pending =
                provider.sync("slot1", save("local", "local-png", "2026-12-01T11:00:00Z"));

        assertFalse(pending.isDone());
        assertTrue(dialog.isVisible());
        assertArrayEquals("local-png".getBytes(StandardCharsets.UTF_8), dialog.getLocalPreviewBytes());
        assertArrayEquals("cloud-png".getBytes(StandardCharsets.UTF_8), dialog.getCloudPreviewBytes());
        assertTrue(dialog.getLocalSummaryText().contains("9 Bytes"));
        assertTrue(dialog.getCloudSummaryText().contains("9 Bytes"));
        assertTrue(dialog.getUseCloudButton().isSelected());
        assertFalse(dialog.getKeepLocalButton().isSelected());
        assertEquals(writesBefore, backend.writes());

        dialog.getUseCloudButton().click();

        CloudSaveProvider.SyncResult result = pending.join();
        assertFalse(dialog.isVisible());
        assertEquals(CloudSaveProvider.Outcome.CONFLICT_RESOLVED_CLOUD, result.outcome());
        assertArrayEquals("cloud".getBytes(StandardCharsets.UTF_8), result.effective().data());
        assertEquals(writesBefore, backend.writes());
    }

    @Test
    void choosingLocalOverwritesCloudAfterUserClick() {
        SimulatedCloudSaveBackend backend = new SimulatedCloudSaveBackend("iCloud");
        CloudSaveConflictDialog dialog = new CloudSaveConflictDialog();
        CloudSaveProvider provider = new CloudSaveProvider(backend, dialog);

        provider.sync("slot2", save("base", "bp", "2026-12-01T10:00:00Z")).join();
        backend.seed("slot2", save("cloud", "cp", "2026-12-01T10:30:00Z"));

        CompletableFuture<CloudSaveProvider.SyncResult> pending =
                provider.sync("slot2", save("local-newer", "lp", "2026-12-01T11:30:00Z"));

        assertTrue(dialog.getKeepLocalButton().isSelected());
        dialog.getKeepLocalButton().click();

        CloudSaveProvider.SyncResult result = pending.join();
        assertEquals(CloudSaveProvider.Outcome.CONFLICT_RESOLVED_LOCAL, result.outcome());
        assertArrayEquals("local-newer".getBytes(StandardCharsets.UTF_8),
                backend.read("slot2").orElseThrow().data());
    }
}
