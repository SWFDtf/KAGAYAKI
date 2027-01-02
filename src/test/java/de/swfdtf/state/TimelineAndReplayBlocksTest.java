package de.swfdtf.state;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TimelineAndReplayBlocksTest {

    @Test
    void thousandAutoSavesStayFastToRead() {
        KeyframeIntervalPolicy chain = new KeyframeIntervalPolicy();
        Random random = new Random(3);
        byte[] state = new byte[64 * 1024];
        random.nextBytes(state);
        long slowest = 0;
        for (int save = 0; save < 1_000; save++) {
            state = state.clone();
            for (int i = 0; i < 16; i++) {
                state[random.nextInt(state.length)]++;
            }
            chain.append(state);
            assertTrue(chain.depth() <= KeyframeIntervalPolicy.MAX_DEPTH);
            // Bester von drei Läufen je Stand: die Pause eines Speicherbereinigers ist nicht die Lesezeit.
            long best = Long.MAX_VALUE;
            byte[] back = null;
            for (int run = 0; run < 3; run++) {
                long start = System.nanoTime();
                back = chain.read();
                best = Math.min(best, System.nanoTime() - start);
            }
            // Die ersten Runden wärmen den Übersetzer auf.
            if (save >= 100) {
                slowest = Math.max(slowest, best);
            }
            assertArrayEquals(state, back);
        }
        assertTrue(chain.keyframes() >= 1_000 / 33);
        assertTrue(slowest < 4_000_000, slowest + " ns");

        KeyframeIntervalPolicy rewritten = new KeyframeIntervalPolicy();
        rewritten.append(new byte[1_000]);
        byte[] other = new byte[1_000];
        random.nextBytes(other);
        rewritten.append(other);
        assertEquals(2, rewritten.keyframes());
    }

    @Test
    void identicalHostNamesStayTwoDevices(@TempDir Path dir) throws IOException {
        String one = DeviceSessionRegistry.localDeviceId(dir.resolve("a/device"));
        String two = DeviceSessionRegistry.localDeviceId(dir.resolve("b/device"));
        assertEquals(one, DeviceSessionRegistry.localDeviceId(dir.resolve("a/device")));
        DeviceSessionRegistry registry = new DeviceSessionRegistry();
        registry.record(new DeviceSessionRegistry.Device(one, "pc", "linux", "1", Instant.ofEpochSecond(5)));
        registry.record(new DeviceSessionRegistry.Device(two, "pc", "linux", "1", Instant.ofEpochSecond(5)));
        registry.record(new DeviceSessionRegistry.Device(one, "pc", "linux", "2", Instant.ofEpochSecond(1)));
        assertEquals(2, registry.devices().size());
        assertEquals("1", registry.devices().get(one).engineVersion());
    }

    @Test
    void olderSaveIsRefusedInStrictMode(@TempDir Path dir) throws IOException {
        AntiRollbackMonotonicCounter counter = new AntiRollbackMonotonicCounter(dir.resolve("counter"));
        long old = counter.next();
        counter.next();
        AntiRollbackMonotonicCounter reopened = new AntiRollbackMonotonicCounter(dir.resolve("counter"));
        AntiRollbackMonotonicCounter.Check strict = reopened.check(old, true);
        assertTrue(!strict.accepted() && strict.warning().isPresent());
        assertTrue(reopened.check(old, false).accepted());
        assertTrue(reopened.check(2, true).warning().isEmpty());
    }

    @Test
    void desyncReportCarriesTickKeyAndSixtyFourEvents() {
        DesyncStacktraceCapturer capturer = new DesyncStacktraceCapturer();
        for (int i = 0; i < 100; i++) {
            capturer.event(i, "label", "l" + i);
        }
        DesyncStacktraceCapturer.Report report = capturer.capture(99, "hero.hp");
        assertEquals(99, report.tick());
        assertEquals("hero.hp", report.divergingKey());
        assertEquals(64, report.events().size());
        assertEquals("l36", report.events().get(0).detail());
    }

    @Test
    void sixteenTimesSpeedReachesTheSameStateAndTimerOrder() {
        assertEquals(simulate(1.0), simulate(16.0));
        assertEquals(simulate(1.0), simulate(0.25));
    }

    private static List<String> simulate(double speed) {
        ReplaySpeedController replay = new ReplaySpeedController();
        replay.setSpeed(speed);
        DeterministicTimerScheduler timers = new DeterministicTimerScheduler();
        List<String> log = new ArrayList<>();
        timers.after(50, () -> log.add("b@" + timers.now()));
        timers.after(20, () -> {
            log.add("a@" + timers.now());
            timers.after(30, () -> log.add("c@" + timers.now()));
        });
        long[] hash = {17};
        while (replay.tick() < 500) {
            replay.frame(500, tick -> {
                hash[0] = hash[0] * 31 + tick;
                timers.tick();
                if (tick % 100 == 0) {
                    log.add("dialog@" + tick);
                }
            });
        }
        log.add(Long.toString(hash[0]));
        return log;
    }

    @Test
    void oldClientKeepsNewFields() {
        BinaryCodec.Writer newer = new BinaryCodec.Writer(64);
        newer.writeInt(1, 7);
        newer.writeString(2, "neu");
        newer.writeDouble(3, 2.5);
        newer.writeFloat(4, 1.5f);
        newer.writeLong(5, -9);
        newer.end();
        BinaryCodec.Writer old = new BinaryCodec.Writer(16);
        old.writeInt(1, 8);
        old.end();
        byte[] merged = UnknownFieldPreservationBag.collect(newer.toByteArray(), Set.of(1))
                .appendTo(old.toByteArray());
        BinaryCodec.Reader in = new BinaryCodec.Reader(merged, 0, merged.length);
        assertEquals(1, in.nextField());
        assertEquals(8, in.readInt());
        assertEquals(2, in.nextField());
        assertEquals("neu", in.readString());
        assertEquals(3, in.nextField());
        assertEquals(2.5, in.readDouble());
        assertEquals(4, in.nextField());
        assertEquals(1.5f, in.readFloat());
        assertEquals(5, in.nextField());
        assertEquals(-9, in.readLong());
        assertEquals(0, in.nextField());
    }

    @Test
    void damagedThumbnailDoesNotCostTheSave() throws IOException {
        byte[] file = SegmentDirectoryContainer.write(new java.util.LinkedHashMap<>(
                Map.of("STAT", "spielstand".getBytes())) {
            {
                put("THMB", new byte[] {1, 2, 3, 4});
            }
        });
        file["spielstand".length()] ^= 0x40;
        SegmentDirectoryContainer save = SegmentDirectoryContainer.open(file);
        assertArrayEquals("spielstand".getBytes(), save.require("STAT"));
        byte[] placeholder = save.thumbnail();
        assertEquals(1, javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(placeholder)).getWidth());
        file[0] ^= 1;
        assertThrows(IllegalStateException.class, () -> SegmentDirectoryContainer.open(file).require("STAT"));
        assertThrows(IllegalArgumentException.class, () -> SegmentDirectoryContainer.open(new byte[12]));
    }

    @Test
    void failedSyncFiresNoCallback() throws IOException {
        TransactionalBatchCommitObserver observer = new TransactionalBatchCommitObserver();
        AtomicInteger calls = new AtomicInteger();
        observer.addListener(calls::incrementAndGet);
        assertThrows(IOException.class, () -> observer.commit(() -> {
            throw new IOException("fsync");
        }));
        assertEquals(0, calls.get());
        observer.commit(() -> { });
        assertEquals(1, calls.get());
    }
}
