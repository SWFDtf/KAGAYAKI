package de.swfdtf.platform;

import de.swfdtf.platform.LowMemoryResponder.Category;
import de.swfdtf.platform.LowMemoryResponder.Level;
import org.junit.jupiter.api.Test;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link LowMemoryResponder} ({@code #5478}). Die Caches halten echte {@code byte[]}-Puffer; dass eine Räumung
 * den Speicher tatsächlich freigibt, belegt ein {@link WeakReference} nach der Garbage Collection.
 */
class LowMemoryResponderTest {

    private static final int BASELINE_BYTES = 32 * 1024 * 1024;

    @Test
    void androidTrimLevelsAreMappedExplicitlyNotByOrdering() {
        assertEquals(Level.MODERATE, LowMemoryResponder.fromAndroidTrimLevel(5));
        assertEquals(Level.LOW, LowMemoryResponder.fromAndroidTrimLevel(10));
        assertEquals(Level.CRITICAL, LowMemoryResponder.fromAndroidTrimLevel(15));
        assertEquals(Level.MODERATE, LowMemoryResponder.fromAndroidTrimLevel(20));
        assertEquals(Level.LOW, LowMemoryResponder.fromAndroidTrimLevel(40));
        assertEquals(Level.CRITICAL, LowMemoryResponder.fromAndroidTrimLevel(60));
        assertEquals(Level.CRITICAL, LowMemoryResponder.fromAndroidTrimLevel(80));
        assertEquals(Level.LOW, LowMemoryResponder.fromIosMemoryWarning());
        assertThrows(IllegalArgumentException.class, () -> LowMemoryResponder.fromAndroidTrimLevel(7));
    }

    @Test
    void stagesReclaimCategoriesInOrder() {
        assertEquals(1.0, LowMemoryResponder.fraction(Level.MODERATE, Category.SCRIPT));
        assertEquals(0.5, LowMemoryResponder.fraction(Level.MODERATE, Category.AUDIO));
        assertEquals(0.0, LowMemoryResponder.fraction(Level.MODERATE, Category.TEXTURE));
        assertEquals(0.5, LowMemoryResponder.fraction(Level.LOW, Category.TEXTURE));
        assertEquals(1.0, LowMemoryResponder.fraction(Level.LOW, Category.AUDIO));
        assertEquals(1.0, LowMemoryResponder.fraction(Level.CRITICAL, Category.TEXTURE));
    }

    @Test
    void simulatedMemoryWarningReducesEngineMemoryByAtLeastFortyPercentWithoutCrash() throws Exception {
        byte[] nonEvictable = new byte[BASELINE_BYTES];
        ByteArrayCache textures = new ByteArrayCache(Category.TEXTURE, 12, 4 * 1024 * 1024);
        ByteArrayCache audio = new ByteArrayCache(Category.AUDIO, 6, 2 * 1024 * 1024);
        ByteArrayCache scripts = new ByteArrayCache(Category.SCRIPT, 4, 1024 * 1024);
        LowMemoryResponder responder = new LowMemoryResponder();
        responder.register(textures);
        responder.register(audio);
        responder.register(scripts);

        long engineBefore = nonEvictable.length + textures.residentBytes() + audio.residentBytes()
                + scripts.residentBytes();
        LowMemoryResponder.Report report = responder.respond(LowMemoryResponder.fromIosMemoryWarning());
        long engineAfter = nonEvictable.length + report.residentAfter();

        assertEquals(0, report.failedCaches());
        double reduction = (engineBefore - engineAfter) / (double) engineBefore;
        assertTrue(reduction >= 0.40, "Reduktion nur " + reduction);

        long freedByCaches = report.residentBefore() - report.residentAfter();
        long clearedByGc = textures.clearedBytesAfterGc() + audio.clearedBytesAfterGc()
                + scripts.clearedBytesAfterGc();
        assertEquals(freedByCaches, clearedByGc, "Freigegebene Puffer sind nicht vollständig eingesammelt");

        textures.refill();
        audio.refill();
        scripts.refill();
        assertTrue(textures.allPayloadsIntact() && audio.allPayloadsIntact() && scripts.allPayloadsIntact(),
                "neu geladene Puffer sind beschädigt");
    }

    @Test
    void criticalLevelEmptiesEveryCache() {
        ByteArrayCache textures = new ByteArrayCache(Category.TEXTURE, 4, 1024);
        ByteArrayCache scripts = new ByteArrayCache(Category.SCRIPT, 4, 1024);
        LowMemoryResponder responder = new LowMemoryResponder();
        responder.register(textures);
        responder.register(scripts);

        LowMemoryResponder.Report report = responder.respond(Level.CRITICAL);

        assertEquals(0, report.residentAfter());
        assertEquals(0, textures.residentBytes());
        assertEquals(0, scripts.residentBytes());
    }

    @Test
    void failingCacheDoesNotStopOtherCaches() {
        ByteArrayCache scripts = new ByteArrayCache(Category.SCRIPT, 4, 1024);
        LowMemoryResponder responder = new LowMemoryResponder();
        responder.register(new LowMemoryResponder.ReclaimableCache() {
            @Override
            public Category category() {
                return Category.AUDIO;
            }

            @Override
            public long residentBytes() {
                return 0L;
            }

            @Override
            public long trim(double fraction) {
                throw new IllegalStateException("broken audio cache");
            }
        });
        responder.register(scripts);

        LowMemoryResponder.Report report = responder.respond(Level.MODERATE);

        assertEquals(1, report.failedCaches());
        assertEquals(0, scripts.residentBytes());
    }

    /** Cache aus echten {@code byte[]}-Puffern mit Freigabe über die Eviction-Reihenfolge. */
    private static final class ByteArrayCache implements LowMemoryResponder.ReclaimableCache {

        private final Category category;
        private final int count;
        private final int size;
        private final List<byte[]> entries = new ArrayList<>();
        private final List<WeakReference<byte[]>> allPayloads = new ArrayList<>();
        private int generation;

        ByteArrayCache(Category category, int count, int size) {
            this.category = category;
            this.count = count;
            this.size = size;
            refill();
        }

        @Override
        public Category category() {
            return category;
        }

        @Override
        public long residentBytes() {
            long total = 0L;
            for (byte[] entry : entries) {
                total += entry.length;
            }
            return total;
        }

        @Override
        public long trim(double fraction) {
            int remove = (int) Math.round(entries.size() * fraction);
            long freed = 0L;
            for (int i = 0; i < remove && !entries.isEmpty(); i++) {
                freed += entries.remove(0).length;
            }
            return freed;
        }

        /** Füllt die Liste bis {@code count} auf; neue Puffer tragen ein Muster für die Prüfung. */
        void refill() {
            while (entries.size() < count) {
                byte[] payload = new byte[size];
                payload[0] = (byte) (++generation);
                payload[size - 1] = payload[0];
                entries.add(payload);
                allPayloads.add(new WeakReference<>(payload));
            }
        }

        boolean allPayloadsIntact() {
            for (byte[] entry : entries) {
                if (entry.length != size || entry[0] != entry[size - 1]) {
                    return false;
                }
            }
            return true;
        }

        /**
         * Bytes der Puffer, die nach einer Räumung nur noch über ihre {@link WeakReference} erreichbar sind.
         * Die Garbage Collection wird wiederholt angestoßen, bis die Referenzen gelöscht sind.
         */
        long clearedBytesAfterGc() throws InterruptedException {
            long cleared = 0L;
            for (int attempt = 0; attempt < 20; attempt++) {
                System.gc();
                Thread.sleep(10L);
                cleared = 0L;
                for (WeakReference<byte[]> ref : allPayloads) {
                    if (ref.get() == null) {
                        cleared += size;
                    }
                }
                if (cleared >= (long) (allPayloads.size() - entries.size()) * size) {
                    break;
                }
            }
            return cleared;
        }
    }
}
