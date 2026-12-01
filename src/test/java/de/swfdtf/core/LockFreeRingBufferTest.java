package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Korrektheits-, Bytecode- und Stresstests für {@link SpscRingBuffer} und {@link MpscRingBuffer} ({@code #3433}).
 */
class LockFreeRingBufferTest {

    private static final int ACC_SYNCHRONIZED = 0x0020;
    private static final int OP_TABLESWITCH = 0xAA;
    private static final int OP_LOOKUPSWITCH = 0xAB;
    private static final int OP_WIDE = 0xC4;
    private static final int OP_MONITORENTER = 0xC2;
    private static final int OP_MONITOREXIT = 0xC3;

    @Test
    void spscAndMpscHaveZeroSynchronizedMethodsOrMonitorOpcodesInBytecode() throws IOException {
        List<Class<?>> classesToInspect = collectHierarchy(SpscRingBuffer.class);
        classesToInspect.addAll(collectHierarchy(MpscRingBuffer.class));
        assertTrue(classesToInspect.size() >= 10, "Erwartet gepaddete Klassenhierarchie");

        for (Class<?> clazz : classesToInspect) {
            String resource = "/" + clazz.getName().replace('.', '/') + ".class";
            try (InputStream in = clazz.getResourceAsStream(resource)) {
                assertTrue(in != null, "Klassendatei nicht gefunden: " + resource);
                assertNoSynchronizationInClassFile(clazz.getName(), in.readAllBytes());
            }
        }
    }

    @Test
    void spscEdgeCasesAndDrainRespectFifoAndCapacity() {
        SpscRingBuffer<Integer> ring = new SpscRingBuffer<>(3);
        assertEquals(4, ring.capacity());
        assertTrue(ring.isEmpty());
        assertEquals(0, ring.size());
        assertNull(ring.poll());
        assertNull(ring.peek());
        assertThrows(NullPointerException.class, () -> ring.offer(null));
        assertThrows(IllegalArgumentException.class, () -> new SpscRingBuffer<>(0));

        assertTrue(ring.offer(10));
        assertTrue(ring.offer(20));
        assertTrue(ring.offer(30));
        assertTrue(ring.offer(40));
        assertFalse(ring.offer(50));
        assertEquals(4, ring.size());
        assertEquals(10, ring.peek());

        List<Integer> drained = new ArrayList<>();
        assertEquals(2, ring.drain(drained::add, 2));
        assertEquals(List.of(10, 20), drained);
        assertEquals(2, ring.size());
        assertEquals(30, ring.poll());
        assertEquals(40, ring.poll());
        assertNull(ring.poll());
        assertTrue(ring.isEmpty());

        SpscRingBuffer<String> minRing = new SpscRingBuffer<>(1);
        assertEquals(2, minRing.capacity());
        assertTrue(minRing.offer("a"));
        assertTrue(minRing.offer("b"));
        assertFalse(minRing.offer("c"));
        assertEquals("a", minRing.poll());
        assertTrue(minRing.offer("c"));
        assertEquals("b", minRing.poll());
        assertEquals("c", minRing.poll());
    }

    @Test
    @Timeout(value = 20, unit = TimeUnit.SECONDS)
    void spscTwoThreadStressTransfersTwoMillionItemsInStrictFifoOrder() throws InterruptedException {
        final int count = 2_000_000;
        SpscRingBuffer<Integer> ring = new SpscRingBuffer<>(1024);
        Integer[] boxed = new Integer[1024];
        for (int i = 0; i < boxed.length; i++) {
            boxed[i] = i;
        }
        CountDownLatch start = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();

        Thread producer = new Thread(() -> {
            try {
                start.await();
                for (int i = 0; i < count; i++) {
                    Integer value = boxed[i & 1023];
                    while (!ring.offer(value)) {
                        Thread.onSpinWait();
                    }
                }
            } catch (Throwable t) {
                error.compareAndSet(null, t);
            }
        }, "test-spsc-producer");

        Thread consumer = new Thread(() -> {
            try {
                start.await();
                for (int i = 0; i < count; i++) {
                    Integer value;
                    while ((value = ring.poll()) == null) {
                        Thread.onSpinWait();
                    }
                    if (value.intValue() != (i & 1023)) {
                        throw new AssertionError("FIFO verletzt bei " + i + ": " + value);
                    }
                }
            } catch (Throwable t) {
                error.compareAndSet(null, t);
            }
        }, "test-spsc-consumer");

        producer.start();
        consumer.start();
        start.countDown();
        producer.join();
        consumer.join();
        assertNull(error.get(), () -> "Fehler im SPSC-Lauf: " + error.get());
        assertTrue(ring.isEmpty());
    }

    @Test
    @Timeout(value = 25, unit = TimeUnit.SECONDS)
    void mpscFourProducersTransferOneMillionTaggedMessagesWithoutLossOrReordering() throws InterruptedException {
        final int producersCount = 4;
        final int perProducer = 250_000;
        final int total = producersCount * perProducer;
        MpscRingBuffer<Long> ring = new MpscRingBuffer<>(2048);
        CountDownLatch start = new CountDownLatch(1);
        AtomicReference<Throwable> error = new AtomicReference<>();

        List<Thread> producers = new ArrayList<>();
        for (int p = 0; p < producersCount; p++) {
            final int producerId = p;
            Thread t = new Thread(() -> {
                try {
                    start.await();
                    for (int seq = 0; seq < perProducer; seq++) {
                        long packed = ((long) producerId << 32) | (seq & 0xFFFF_FFFFL);
                        while (!ring.offer(packed)) {
                            Thread.onSpinWait();
                        }
                    }
                } catch (Throwable ex) {
                    error.compareAndSet(null, ex);
                }
            }, "test-mpsc-producer-" + p);
            producers.add(t);
            t.start();
        }

        int[] expectedSeq = new int[producersCount];
        Thread consumer = new Thread(() -> {
            try {
                start.await();
                int received = 0;
                while (received < total) {
                    Long packed = ring.poll();
                    if (packed == null) {
                        Thread.onSpinWait();
                        continue;
                    }
                    int pid = (int) (packed >>> 32);
                    int seq = (int) (long) packed;
                    if (expectedSeq[pid] != seq) {
                        throw new AssertionError(
                                "MPSC-Reihenfolge verletzt für Producer " + pid
                                        + ": erwartet " + expectedSeq[pid] + ", erhalten " + seq);
                    }
                    expectedSeq[pid]++;
                    received++;
                }
            } catch (Throwable ex) {
                error.compareAndSet(null, ex);
            }
        }, "test-mpsc-consumer");

        consumer.start();
        start.countDown();
        for (Thread t : producers) {
            t.join();
        }
        consumer.join();

        assertNull(error.get(), () -> "Fehler im MPSC-Lauf: " + error.get());
        for (int p = 0; p < producersCount; p++) {
            assertEquals(perProducer, expectedSeq[p]);
        }
        assertTrue(ring.isEmpty());
    }

    private static List<Class<?>> collectHierarchy(Class<?> leaf) {
        List<Class<?>> result = new ArrayList<>();
        for (Class<?> c = leaf; c != null && c != Object.class; c = c.getSuperclass()) {
            result.add(c);
        }
        return result;
    }

    private static void assertNoSynchronizationInClassFile(String className, byte[] bytes) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes));
        int magic = in.readInt();
        assertEquals(0xCAFEBABE, magic, "Ungültige Klassendatei: " + className);
        in.readUnsignedShort();
        in.readUnsignedShort();
        int cpCount = in.readUnsignedShort();
        String[] utf8Pool = new String[cpCount];
        for (int i = 1; i < cpCount; i++) {
            int tag = in.readUnsignedByte();
            switch (tag) {
                case 1 -> utf8Pool[i] = in.readUTF();
                case 3, 4, 9, 10, 11, 12, 17, 18 -> in.skipNBytes(4);
                case 5, 6 -> {
                    in.skipNBytes(8);
                    i++;
                }
                case 7, 8, 16, 19, 20 -> in.skipNBytes(2);
                case 15 -> in.skipNBytes(3);
                default -> throw new IOException("Unbekanntes ConstantPool-Tag " + tag + " in " + className);
            }
        }
        in.readUnsignedShort(); // access_flags
        in.readUnsignedShort(); // this_class
        in.readUnsignedShort(); // super_class
        int interfacesCount = in.readUnsignedShort();
        in.skipNBytes(interfacesCount * 2L);

        int fieldsCount = in.readUnsignedShort();
        for (int f = 0; f < fieldsCount; f++) {
            in.readUnsignedShort();
            in.readUnsignedShort();
            in.readUnsignedShort();
            skipAttributes(in);
        }

        int methodsCount = in.readUnsignedShort();
        for (int m = 0; m < methodsCount; m++) {
            int accessFlags = in.readUnsignedShort();
            String methodName = utf8Pool[in.readUnsignedShort()];
            in.readUnsignedShort();
            assertEquals(0, accessFlags & ACC_SYNCHRONIZED,
                    "Verbotenes synchronized-Methodenflag in " + className + "." + methodName);

            int attrCount = in.readUnsignedShort();
            for (int a = 0; a < attrCount; a++) {
                String attrName = utf8Pool[in.readUnsignedShort()];
                int attrLen = in.readInt();
                if ("Code".equals(attrName)) {
                    byte[] codeAttr = in.readNBytes(attrLen);
                    scanCodeAttributeForMonitors(className + "." + methodName, codeAttr);
                } else {
                    in.skipNBytes(attrLen);
                }
            }
        }
    }

    private static void skipAttributes(DataInputStream in) throws IOException {
        int attrCount = in.readUnsignedShort();
        for (int a = 0; a < attrCount; a++) {
            in.readUnsignedShort();
            int len = in.readInt();
            in.skipNBytes(len);
        }
    }

    private static void scanCodeAttributeForMonitors(String methodLabel, byte[] codeAttr) throws IOException {
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(codeAttr));
        in.readUnsignedShort(); // max_stack
        in.readUnsignedShort(); // max_locals
        int codeLength = in.readInt();
        byte[] bytecode = in.readNBytes(codeLength);
        int pc = 0;
        while (pc < bytecode.length) {
            int opcode = bytecode[pc] & 0xFF;
            if (opcode == OP_MONITORENTER || opcode == OP_MONITOREXIT) {
                throw new AssertionError("Verbotener Monitor-Opcode 0x"
                        + Integer.toHexString(opcode) + " in " + methodLabel + " bei pc=" + pc);
            }
            pc += instructionLength(bytecode, pc, opcode);
        }
    }

    private static int instructionLength(byte[] code, int pc, int opcode) throws EOFException {
        if (opcode == OP_TABLESWITCH) {
            int pad = (4 - ((pc + 1) & 3)) & 3;
            int base = pc + 1 + pad;
            int low = readInt(code, base + 4);
            int high = readInt(code, base + 8);
            int count = high - low + 1;
            return 1 + pad + 12 + count * 4;
        }
        if (opcode == OP_LOOKUPSWITCH) {
            int pad = (4 - ((pc + 1) & 3)) & 3;
            int base = pc + 1 + pad;
            int npairs = readInt(code, base + 4);
            return 1 + pad + 8 + npairs * 8;
        }
        if (opcode == OP_WIDE) {
            int next = code[pc + 1] & 0xFF;
            return next == 0x84 ? 6 : 4;
        }
        return switch (opcode) {
            case 0x10, 0x12, 0x15, 0x16, 0x17, 0x18, 0x19,
                    0x36, 0x37, 0x38, 0x39, 0x3A, 0xBC, 0xA9 -> 2;
            case 0x11, 0x13, 0x14, 0x84,
                    0x99, 0x9A, 0x9B, 0x9C, 0x9D, 0x9E, 0x9F,
                    0xA0, 0xA1, 0xA2, 0xA3, 0xA4, 0xA5, 0xA6, 0xA7, 0xA8,
                    0xB2, 0xB3, 0xB4, 0xB5, 0xB6, 0xB7, 0xB8,
                    0xBB, 0xBD, 0xC0, 0xC1, 0xC6, 0xC7 -> 3;
            case 0xC5 -> 4;
            case 0xB9, 0xBA, 0xC8, 0xC9 -> 5;
            default -> {
                if (pc >= code.length) {
                    throw new EOFException();
                }
                yield 1;
            }
        };
    }

    private static int readInt(byte[] b, int offset) {
        return ((b[offset] & 0xFF) << 24)
                | ((b[offset + 1] & 0xFF) << 16)
                | ((b[offset + 2] & 0xFF) << 8)
                | (b[offset + 3] & 0xFF);
    }
}
