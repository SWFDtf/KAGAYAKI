package de.swfdtf.state;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.InvalidKeyException;
import java.security.KeyPair;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RetentionAndIntegrityBlocksTest {

    @Test
    void trueEndNeedsBothRoutesInItsHistory() {
        MerkleTimelineDag dag = new MerkleTimelineDag();
        ContentHash root = dag.commitState(Map.of(), List.of(), TimelineNode.ChoiceEdge.none("start")).id();
        ContentHash a = dag.commitState(Map.of("a", true), List.of(root), TimelineNode.ChoiceEdge.none("a")).id();
        ContentHash b = dag.commitState(Map.of("b", true), List.of(root), TimelineNode.ChoiceEdge.none("b")).id();
        ContentHash merged = TimelineMergeAnchor.merge(dag, a, b, "true end").id();
        assertTrue(TimelineMergeAnchor.allSet(dag, merged, "a", "b"));
        assertFalse(TimelineMergeAnchor.allSet(dag, a, "a", "b"));
    }

    @Test
    void tenThousandStepsStayReachableBelowSixteenMegabytes() {
        var window = new AdaptiveRollbackWindowManager(AdaptiveRollbackWindowManager.DEFAULT_BUDGET);
        byte[] state = new byte[8 * 1024];
        for (long step = 0; step < 10_000; step++) {
            window.record(step, state, step % 500 == 0);
        }
        assertTrue(window.bytes() < AdaptiveRollbackWindowManager.DEFAULT_BUDGET, "bytes " + window.bytes());
        assertEquals(9_950L, window.floor(9_950).getKey());
        assertEquals(9_500L, window.floor(9_509).getKey());
        assertEquals(1_000L, window.floor(1_400).getKey());
        assertEquals(0L, window.floor(3).getKey());
    }

    @Test
    void longAffinityCurveIsSmallAndExact() {
        Random random = new Random(1);
        long[] curve = new long[50_000];
        long value = 0;
        for (int i = 0; i < curve.length; i++) {
            value += random.nextInt(10) == 0 ? random.nextInt(11) - 5 : 0;
            curve[i] = value;
        }
        byte[] segment = ColumnarTimeSeriesSegment.encode(curve);
        assertTrue(segment.length < 30 * 1024, "bytes " + segment.length);
        assertArrayEquals(curve, ColumnarTimeSeriesSegment.decode(segment));
    }

    @Test
    void flippedBitIsFoundAndRestoredFromBackup(@TempDir Path dir) throws IOException {
        byte[] good = {1, 2, 3};
        Path file = Files.write(dir.resolve("chunk"), new byte[] {1, 2, 2});
        Files.write(dir.resolve("chunk.bak"), good);
        Path lost = dir.resolve("missing");
        var report = SaveBundleIntegrityScrubber.scrub(
                Map.of(file, ContentHash.of(good), lost, ContentHash.of(good)),
                SaveBundleIntegrityScrubber.backupFiles());
        assertEquals(List.of(file), report.restored());
        assertEquals(List.of(lost), report.lost());
        assertArrayEquals(good, Files.readAllBytes(file));
    }

    @Test
    void crashAfterTwoOfThreeFilesRestoresTheOldState(@TempDir Path dir) throws IOException {
        Map<String, byte[]> first = new LinkedHashMap<>();
        first.put("slot", new byte[] {1});
        first.put("timeline", new byte[] {1});
        AtomicMultiFileCommitBundle.commit(dir, first);
        Map<String, byte[]> second = new LinkedHashMap<>();
        second.put("slot", new byte[] {2});
        second.put("timeline", new byte[] {2});
        // The third write fails after two succeeded, leaving the state a crash would leave.
        second.put("persistent", null);
        assertThrows(NullPointerException.class, () -> AtomicMultiFileCommitBundle.commit(dir, second));
        assertArrayEquals(new byte[] {2}, Files.readAllBytes(dir.resolve("timeline")));
        assertTrue(AtomicMultiFileCommitBundle.recover(dir));
        assertArrayEquals(new byte[] {1}, Files.readAllBytes(dir.resolve("slot")));
        assertArrayEquals(new byte[] {1}, Files.readAllBytes(dir.resolve("timeline")));
        assertFalse(Files.exists(dir.resolve("persistent")));
        assertFalse(AtomicMultiFileCommitBundle.recover(dir));
    }

    @Test
    void onlyASignedWindowUnlocksTheScene() throws InvalidKeyException {
        KeyPair server = Ed25519.generateKeyPair();
        Instant opens = Instant.parse("2027-12-01T00:00:00Z");
        Instant closes = opens.plus(Duration.ofDays(31));
        var inside = SeasonalEventTimeLockFlag.sign(server.getPrivate(), "winter", opens, closes,
                opens.plus(Duration.ofDays(1)));
        var early = SeasonalEventTimeLockFlag.sign(server.getPrivate(), "winter", opens, closes,
                opens.minus(Duration.ofDays(1)));
        var forged = new SeasonalEventTimeLockFlag.Token("winter", opens, closes, opens, early.signature());
        assertTrue(SeasonalEventTimeLockFlag.unlocked(server.getPublic(), "winter", inside));
        assertFalse(SeasonalEventTimeLockFlag.unlocked(server.getPublic(), "winter", early));
        assertFalse(SeasonalEventTimeLockFlag.unlocked(server.getPublic(), "winter", forged));
        assertFalse(SeasonalEventTimeLockFlag.unlocked(server.getPublic(), "winter", null));
    }

    @Test
    void accessibilityImportLeavesVolumesAlone() {
        PreferencesState source = new PreferencesState();
        source.setUiTextScale(1.5f);
        source.setHighContrastDyslexiaFont(true);
        source.setAutoForwardDelaySeconds(4f);
        PreferencesState target = new PreferencesState();
        target.setUiVolume(0.2f);
        float music = target.getMusicVolume();
        AccessibilityProfileShare.importProfile(AccessibilityProfileShare.exportJson(source, null), target, null,
                (action, key) -> { });
        assertEquals(1.5f, target.getUiTextScale());
        assertTrue(target.isHighContrastDyslexiaFont());
        assertEquals(4f, target.getAutoForwardDelaySeconds());
        assertEquals(music, target.getMusicVolume());
        assertEquals(0.2f, target.getUiVolume());
    }

    @Test
    void ledgerMatchesToTheCent() {
        MultiCurrencyPrecisionLedger ledger = new MultiCurrencyPrecisionLedger();
        for (int i = 0; i < 1000; i++) {
            ledger.book("gold", new BigDecimal("0.10"), "tip");
        }
        ledger.book("gems", BigDecimal.ONE, "quest");
        assertEquals(new BigDecimal("100.00"), ledger.balance("gold"));
        assertEquals(ledger.balance("gold"), ledger.recompute("gold"));
        assertEquals(1001, ledger.entries().size());
    }

    @Test
    void retentionNeverDeletesPinnedOrNewestBranchSaves() {
        Instant now = Instant.parse("2027-01-01T00:00:00Z");
        List<ConfigurableRetentionPolicy.Slot> slots = new ArrayList<>();
        for (int i = 0; i < 25; i++) {
            slots.add(new ConfigurableRetentionPolicy.Slot("auto" + i, true, i == 0, i == 1 ? "side" : null,
                    now.minusSeconds(1000 - i), null));
        }
        slots.add(new ConfigurableRetentionPolicy.Slot("binned", false, false, null, now,
                now.minus(Duration.ofDays(8))));
        List<String> expired = new ConfigurableRetentionPolicy(20, Duration.ofDays(7)).expired(slots, now);
        assertEquals(List.of("binned", "auto4", "auto3", "auto2"), expired);
    }

    @Test
    void auditExportQuotesAndOrdersEveryEntry(@TempDir Path dir) throws IOException {
        AchievementProfileStore store = AchievementProfileStore.open(dir.resolve("profile"));
        store.unlock("b", Instant.parse("2027-01-02T00:00:00Z"));
        store.unlock("a", Instant.parse("2027-01-01T00:00:00Z"));
        List<AuditTrailExportCsv.Event> events = new ArrayList<>(AuditTrailExportCsv.achievements(store));
        events.add(new AuditTrailExportCsv.Event(null, "ending", "=x", "say \"hi\", bye"));
        assertEquals("time,type,id,detail\r\n,ending,'=x,\"say \"\"hi\"\", bye\"\r\n"
                + "2027-01-01T00:00:00Z,achievement,a,\r\n2027-01-02T00:00:00Z,achievement,b,\r\n",
                AuditTrailExportCsv.toCsv(events));
    }
}
