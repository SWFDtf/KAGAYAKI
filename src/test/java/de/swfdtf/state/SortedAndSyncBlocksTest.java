package de.swfdtf.state;

import com.sun.management.ThreadMXBean;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.security.GeneralSecurityException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SortedAndSyncBlocksTest {

    @Test
    void insertingAtTheStartReuploadsAtMostTwoChunks() {
        byte[] save = new byte[1 << 20];
        new Random(3).nextBytes(save);
        byte[] changed = new byte[save.length + 100];
        System.arraycopy(save, 0, changed, 100, save.length);
        MerkleSyncClient client = new MerkleSyncClient(new MerkleSyncClient.InMemoryCloud());
        client.upload("s", save);
        assertTrue(client.upload("s", changed).uploadedChunks() <= 2);
    }

    @Test
    void sortedTreeBehavesLikeATreeMapAndKeepsOldVersions() {
        Random random = new Random(1);
        PersistentRedBlackTree<Integer, Integer> tree = PersistentRedBlackTree.empty();
        TreeMap<Integer, Integer> model = new TreeMap<>();
        PersistentRedBlackTree<Integer, Integer> old = tree;
        for (int i = 0; i < 20_000; i++) {
            int key = random.nextInt(500);
            if (random.nextInt(3) == 0) {
                tree = tree.remove(key);
                model.remove(key);
            } else {
                tree = tree.put(key, i);
                model.put(key, i);
            }
            if (i == 5_000) {
                old = tree;
                assertTrue(old.size() > 0);
            }
            assertEquals(model.size(), tree.size());
            assertEquals(model.get(key), tree.get(key));
        }
        List<Integer> keys = new ArrayList<>();
        tree.forRange(100, 200, (k, v) -> keys.add(k));
        assertEquals(new ArrayList<>(model.subMap(100, 200).keySet()), keys);
    }

    @Test
    void rangeQueryAllocatesNothing() {
        PersistentRedBlackTree<String, Integer> quests = PersistentRedBlackTree.empty();
        for (int i = 0; i < 1000; i++) {
            quests = quests.put(String.format(java.util.Locale.ROOT, "quest_%03d", i), i);
        }
        ThreadMXBean threads = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        int[] sum = {0};
        BiConsumer<String, Integer> add = (k, v) -> sum[0] += v;
        for (int i = 0; i < 20_000; i++) {
            quests.forRange("quest_010", "quest_050", add);
        }
        long before = threads.getCurrentThreadAllocatedBytes();
        for (int i = 0; i < 10_000; i++) {
            quests.forRange("quest_010", "quest_050", add);
        }
        assertTrue(threads.getCurrentThreadAllocatedBytes() - before < 10_000);
        assertEquals(30_000 * 1180, sum[0]);
    }

    @Test
    void concurrentWritesToOneSlotKeepBothValues() {
        MultiValueRegister<String> a = new MultiValueRegister<>();
        MultiValueRegister<String> b = new MultiValueRegister<>();
        a.set("a", "sword");
        b.set("b", "shield");
        a.merge(b);
        b.merge(a);
        assertEquals(Set.of("sword", "shield"), new HashSet<>(b.values()));
        a.set("a", "both");
        b.merge(a);
        assertEquals(List.of("both"), b.values());
    }

    @Test
    void anyThreeSharesRestoreTheKeyAndOneShareRevealsNothing() {
        byte[] key = new byte[32];
        new Random(5).nextBytes(key);
        var shares = ShamirSecretSharing.split(key, 3, 5, new java.security.SecureRandom());
        for (int i = 0; i < 5; i++) {
            for (int j = i + 1; j < 5; j++) {
                for (int k = j + 1; k < 5; k++) {
                    assertArrayEquals(key,
                            ShamirSecretSharing.combine(List.of(shares.get(i), shares.get(j), shares.get(k))));
                }
            }
        }
        // k = 2: over all coefficients one share takes every value, whatever the secret is.
        for (int secret : new int[] {0, 200}) {
            Set<Byte> seen = new HashSet<>();
            for (int coefficient = 0; coefficient < 256; coefficient++) {
                int fixed = coefficient;
                Random counting = new Random() {
                    @Override
                    public void nextBytes(byte[] bytes) {
                        bytes[0] = (byte) fixed;
                    }
                };
                seen.add(ShamirSecretSharing.split(new byte[] {(byte) secret}, 2, 2, counting).get(1).data()[0]);
            }
            assertEquals(256, seen.size());
        }
    }

    @Test
    void sameSeedGivesTheSameIds() {
        DeterministicGuidGenerator first = new DeterministicGuidGenerator(7, "arena");
        DeterministicGuidGenerator second = new DeterministicGuidGenerator(7, "arena");
        var id = first.next();
        assertEquals(id, second.next());
        assertEquals(5, id.version());
        assertEquals(first.next(), second.next());
    }

    @Test
    void clockStaysSmallAfterFiveHundredDevices() {
        Map<String, Long> counters = new HashMap<>();
        Map<String, Instant> seen = new HashMap<>();
        Instant now = Instant.parse("2027-01-01T00:00:00Z");
        for (int i = 0; i < 500; i++) {
            String device = new java.util.UUID(1, i).toString();
            counters.put(device, 1L);
            seen.put(device, now.minus(Duration.ofHours(500 - i)));
        }
        counters.put("offline", 4L);
        VectorClock compacted = VectorClockCompactor.compact(VectorClock.of(counters),
                VectorClock.of(counters).merge(VectorClock.empty()), seen, now);
        int bytes = compacted.counters().keySet().stream().mapToInt(id -> 10 + id.length()).sum();
        assertTrue(bytes < VectorClockCompactor.MAX_BYTES, "bytes " + bytes);
        assertEquals(1L, compacted.get(new java.util.UUID(1, 499).toString()));
        VectorClock uncovered = VectorClockCompactor.compact(VectorClock.of(Map.of("offline", 4L)),
                VectorClock.empty(), Map.of(), now);
        assertEquals(4L, uncovered.get("offline"));
    }

    @Test
    void bothCiphersOpenAndNameThemselves() throws GeneralSecurityException {
        byte[] key = new byte[32];
        byte[] text = {1, 2, 3};
        for (AutoCipherSelector.CipherId cipher : AutoCipherSelector.CipherId.values()) {
            byte[] sealed = AutoCipherSelector.seal(cipher, key, text);
            assertEquals(cipher.ordinal(), sealed[0]);
            assertArrayEquals(text, AutoCipherSelector.open(key, sealed));
            sealed[sealed.length - 1] ^= 1;
            assertThrows(GeneralSecurityException.class, () -> AutoCipherSelector.open(key, sealed));
        }
        assertTrue(AutoCipherSelector.preferred() != null);
    }

    @Test
    void concurrentJournalInsertsConvergeToOneOrder() {
        RgaSequence<String> a = new RgaSequence<>("a");
        RgaSequence<String> b = new RgaSequence<>("b");
        var first = a.insertAfter(RgaSequence.head(), "first");
        b.apply(first);
        var fromA = a.insertAfter(first.id(), "from a");
        var fromB = b.insertAfter(first.id(), "from b");
        a.apply(fromB);
        b.apply(fromA);
        assertEquals(a.values(), b.values());
        assertEquals(3, a.values().size());
    }

    @Test
    void deliveryOrderDoesNotChangeExecutionOrder() throws InterruptedException {
        DeterministicCallbackPriorityQueue queue = new DeterministicCallbackPriorityQueue();
        List<Integer> ran = new ArrayList<>();
        List<Thread> threads = new ArrayList<>();
        List<Integer> expected = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            long number = queue.register();
            int value = i;
            expected.add(i);
            threads.add(new Thread(() -> queue.deliver(1, number, () -> ran.add(value))));
        }
        Collections.shuffle(threads, new Random(2));
        threads.forEach(Thread::start);
        for (Thread thread : threads) {
            thread.join();
        }
        queue.run(1);
        assertEquals(expected, ran);
    }
}
