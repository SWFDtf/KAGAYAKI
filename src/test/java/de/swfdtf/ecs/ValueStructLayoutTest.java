package de.swfdtf.ecs;

import de.swfdtf.math.Vec2f;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für das Value-Struct-Layout von Records ({@code #3432}).
 */
class ValueStructLayoutTest {

    /** Alle acht primitiven Typen in absichtlich ungünstiger Reihenfolge (erzwingt Padding). */
    record AllPrimitives(boolean flag, double d, byte b, long l, char c, float f, short s, int i) {
    }

    /** Vektor fester Länge plus Skalar. */
    record Tinted(byte layer, @StructArray(4) float[] rgba, @StructArray(3) double[] normal, short id) {

        @Override
        public boolean equals(Object o) {
            return o instanceof Tinted t && t.layer == layer && Arrays.equals(t.rgba, rgba)
                    && Arrays.equals(t.normal, normal) && t.id == id;
        }

        @Override
        public int hashCode() {
            return 31 * Arrays.hashCode(rgba) + Arrays.hashCode(normal) + layer + id;
        }

        @Override
        public String toString() {
            return "Tinted" + Arrays.toString(rgba) + Arrays.toString(normal) + layer + "/" + id;
        }
    }

    /** Verschachtelte Structs inkl. Engine-Vektoren ({@link Vec2f}, {@link Vec3}). */
    record Transform(byte dirty, Vec3 position, Vec2f uv, AllPrimitives payload, Tinted tint, char tail) {
    }

    @Test
    void layoutsFollowNaturalAlignmentWithPaddingAndTailPadding() {
        ValueStructLayout<AllPrimitives> all = ValueStructLayout.of(AllPrimitives.class);
        // flag@0, d@8, b@16, l@24, c@32, f@36, s@40, i@44 -> 48, Alignment 8
        assertEquals(0, all.offsetOf("flag"));
        assertEquals(8, all.offsetOf("d"));
        assertEquals(16, all.offsetOf("b"));
        assertEquals(24, all.offsetOf("l"));
        assertEquals(32, all.offsetOf("c"));
        assertEquals(36, all.offsetOf("f"));
        assertEquals(40, all.offsetOf("s"));
        assertEquals(44, all.offsetOf("i"));
        assertEquals(48, all.byteSize());
        assertEquals(8, all.byteAlignment());

        ValueStructLayout<Tinted> tinted = ValueStructLayout.of(Tinted.class);
        // layer@0, rgba@4 (16), normal@24 (24), id@48 -> 50 -> Tail-Padding 56
        assertEquals(4, tinted.offsetOf("rgba"));
        assertEquals(24, tinted.offsetOf("normal"));
        assertEquals(48, tinted.offsetOf("id"));
        assertEquals(56, tinted.byteSize());

        ValueStructLayout<Transform> transform = ValueStructLayout.of(Transform.class);
        // dirty@0, position@8 (24), uv@32 (8, Align 4), payload@40 (48), tint@88 (56), tail@144 -> 146 -> 152
        assertEquals(8, transform.offsetOf("position"));
        assertEquals(16, transform.offsetOf("position.y"));
        assertEquals(32, transform.offsetOf("uv"));
        assertEquals(36, transform.offsetOf("uv.y"));
        assertEquals(40, transform.offsetOf("payload"));
        assertEquals(84, transform.offsetOf("payload.i"));
        assertEquals(88 + 24, transform.offsetOf("tint.normal"));
        assertEquals(144, transform.offsetOf("tail"));
        assertEquals(152, transform.byteSize());
        assertEquals(8, transform.byteAlignment());
        assertAligned(transform);
    }

    /**
     * Akzeptanz {@code #3432}: Round-Trip über alle primitiven Typen, Vektoren und verschachtelte Structs; jedes Feld
     * jedes Array-Elements liegt off-heap auf seiner natürlichen Ausrichtung.
     */
    @Test
    void roundTripOverAllPrimitivesVectorsAndNestedStructsGuaranteesAlignment() {
        ValueStructLayout<Transform> layout = ValueStructLayout.of(Transform.class);
        int count = 64;
        ByteBuffer buffer = layout.allocate(count);
        assertTrue(buffer.isDirect());
        assertEquals(ByteOrder.nativeOrder(), buffer.order());
        assertEquals(count * layout.byteSize(), buffer.capacity());
        assertEquals(0, buffer.alignmentOffset(0, layout.byteAlignment()));

        Transform[] values = new Transform[count];
        for (int n = 0; n < count; n++) {
            values[n] = sample(n);
            layout.write(buffer, n * layout.byteSize(), values[n]);
        }
        for (int n = 0; n < count; n++) {
            int base = n * layout.byteSize();
            assertEquals(values[n], layout.read(buffer, base));
            // Boxing-freier Feldzugriff über Offsets, jeweils natürlich ausgerichtet.
            int iAt = base + layout.offsetOf("payload.i");
            int dAt = base + layout.offsetOf("payload.d");
            int yAt = base + layout.offsetOf("position.y");
            assertEquals(0, buffer.alignmentOffset(iAt, Integer.BYTES));
            assertEquals(0, buffer.alignmentOffset(dAt, Double.BYTES));
            assertEquals(0, buffer.alignmentOffset(yAt, Double.BYTES));
            assertEquals(values[n].payload().i(), buffer.getInt(iAt));
            assertEquals(values[n].payload().d(), buffer.getDouble(dAt));
            assertEquals(values[n].position().y(), buffer.getDouble(yAt));
        }

        // Extremwerte aller primitiven Typen.
        ValueStructLayout<AllPrimitives> all = ValueStructLayout.of(AllPrimitives.class);
        ByteBuffer one = all.allocate(2);
        AllPrimitives max = new AllPrimitives(true, Double.MAX_VALUE, Byte.MAX_VALUE, Long.MAX_VALUE,
                Character.MAX_VALUE, Float.MIN_VALUE, Short.MIN_VALUE, Integer.MIN_VALUE);
        AllPrimitives nan = new AllPrimitives(false, Double.NaN, Byte.MIN_VALUE, Long.MIN_VALUE, '\0',
                Float.NEGATIVE_INFINITY, Short.MAX_VALUE, Integer.MAX_VALUE);
        all.write(one, 0, max);
        all.write(one, all.byteSize(), nan);
        assertEquals(max, all.read(one, 0));
        assertEquals(nan, all.read(one, all.byteSize()));
    }

    @Test
    void rejectsMisalignedOffsetsWrongVectorLengthsAndUnsupportedTypes() {
        ValueStructLayout<Transform> layout = ValueStructLayout.of(Transform.class);
        ByteBuffer buffer = layout.allocate(2);
        assertThrows(IllegalArgumentException.class, () -> layout.write(buffer, 4, sample(1)));
        assertThrows(IllegalArgumentException.class, () -> layout.read(buffer, layout.byteSize() + 1));
        assertThrows(IllegalArgumentException.class, () -> layout.read(buffer, layout.byteSize() * 2));
        ValueStructLayout<Tinted> tinted = ValueStructLayout.of(Tinted.class);
        ByteBuffer small = tinted.allocate(1);
        assertThrows(IllegalArgumentException.class,
                () -> tinted.write(small, 0, new Tinted((byte) 1, new float[3], new double[3], (short) 1)));
        assertThrows(IllegalArgumentException.class, () -> ValueStructLayout.of(Unsupported.class));
        assertThrows(IllegalArgumentException.class, () -> ValueStructLayout.of(MissingLength.class));
    }

    record Unsupported(String name) {
    }

    record MissingLength(int[] values) {
    }

    private static Transform sample(int n) {
        AllPrimitives payload = new AllPrimitives(n % 2 == 0, n * 1.25e10, (byte) (n - 100), -7L * n * 1_000_000_007L,
                (char) ('A' + n), n * -0.5f, (short) (n * 300 - 9000), n * 123_456_789);
        Tinted tint = new Tinted((byte) n, new float[] {n, n * 0.5f, -n, 1.0f / (n + 1)},
                new double[] {Math.sin(n), Math.cos(n), n * 1e-3}, (short) -n);
        return new Transform((byte) (n & 1), new Vec3(n, -n * 2.0, n * 3.5), new Vec2f(n * 0.25f, -n), payload,
                tint, (char) (0x3000 + n));
    }

    private static void assertAligned(ValueStructLayout<?> layout) {
        for (ValueStructLayout.Field field : layout.fields()) {
            assertEquals(0, field.offset() % field.byteAlignment(), field.name() + " misaligned");
            if (field.struct() != null) {
                assertAligned(field.struct());
            }
        }
        assertEquals(0, layout.byteSize() % layout.byteAlignment());
    }
}
