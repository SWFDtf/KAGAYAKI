package de.swfdtf.math;

import org.joml.Matrix4fc;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Off-Heap-Instancing-Puffer ({@code #1451}): schreibt JOML-{@link Matrix4fc}-Transformationen (Column-Major,
 * 64 Byte) und kompakte Sprite-Instanzdaten (32 Byte) direkt in nativen Speicher, typischerweise einen per
 * {@code glMapBufferRange} gemappten GPU-Buffer oder einen {@code MemoryUtil.memAlloc}-Block, jeweils als
 * Direct-{@link ByteBuffer} übergeben.
 *
 * <p>Schreibpfad: absolute {@code putFloat}/{@code putInt}-Stores in nativer Byte-Reihenfolge (HotSpot-intrinsisch,
 * keine Zwischenpuffer, keine Boxen, keine Iteratoren); eine Bereichsprüfung pro Batch. Der Upload erzeugt damit
 * <b>0 Byte Java-Heap-Allokation</b>. Hinweis: {@code java.lang.foreign.MemorySegment} ist in Java 21 noch
 * Preview-API (wie bei {@code core.FrameLinearArena}), und {@code math} darf LWJGL nicht referenzieren
 * (Architektur-Fitness {@code v2-logic-without-presentation}); der Puffer bildet daher die Segment-Semantik
 * (Basis + Byte-Größe + geprüfte Offsets) über Direct-Buffer nach und kann ab Java 22 ohne API-Bruch auf
 * {@code MemorySegment.ofBuffer} umgestellt werden.</p>
 *
 * <p>Die Instanz ist nicht thread-sicher (ein Schreib-Thread pro gemapptem Bereich) und besitzt den Speicher nicht:
 * Freigabe bzw. {@code glUnmapBuffer} bleiben beim Aufrufer.</p>
 */
public final class NativeMatrixBuffer {

    /** Größe einer 4×4-{@code float}-Matrix in Byte. */
    public static final int MATRIX_BYTES = 64;

    /**
     * Größe eines Sprite-Instanzdatensatzes in Byte: {@code x, y, scaleX, scaleY, rotation, depth} als {@code float},
     * danach {@code rgba} (gepackt) und {@code layer} als {@code int}.
     */
    public static final int SPRITE_BYTES = 32;

    private static final boolean LITTLE_ENDIAN = ByteOrder.nativeOrder() == ByteOrder.LITTLE_ENDIAN;

    private ByteBuffer target;
    private int base;
    private int capacity;
    private int position;

    private NativeMatrixBuffer(ByteBuffer direct) {
        rebind(direct);
    }

    /**
     * Bindet den Puffer an einen Direct-{@link ByteBuffer} (z. B. von {@code glMapBufferRange} oder
     * {@code memAlloc}), ab dessen Position bis zum Limit. Setzt die Byte-Reihenfolge des Buffers auf
     * {@link ByteOrder#nativeOrder()}.
     *
     * @param direct Direct-Buffer
     * @return Puffer mit Schreibposition 0
     * @throws IllegalArgumentException wenn der Buffer nicht direkt ist
     */
    public static NativeMatrixBuffer wrap(ByteBuffer direct) {
        return new NativeMatrixBuffer(direct);
    }

    /**
     * Bindet den Puffer allokationsfrei an einen neuen Bereich, z. B. nach dem erneuten {@code glMapBufferRange} im
     * nächsten Frame (ohne Persistent Mapping liefert der Treiber pro Map ggf. einen anderen Bereich).
     *
     * @param direct Direct-Buffer (Position bis Limit beschreibbar; Byte-Reihenfolge wird nativ gesetzt)
     * @return dieser Puffer mit Schreibposition 0
     * @throws IllegalArgumentException wenn der Buffer nicht direkt ist
     */
    public NativeMatrixBuffer rebind(ByteBuffer direct) {
        if (!direct.isDirect()) {
            throw new IllegalArgumentException("ByteBuffer must be direct");
        }
        direct.order(ByteOrder.nativeOrder());
        this.target = direct;
        this.base = direct.position();
        this.capacity = direct.remaining();
        this.position = 0;
        return this;
    }

    /**
     * Kapazität in Byte.
     *
     * @return Kapazität
     */
    public long capacity() {
        return capacity;
    }

    /**
     * Aktuelle Schreibposition in Byte.
     *
     * @return Byte-Offset
     */
    public long position() {
        return position;
    }

    /**
     * Setzt die Schreibposition zurück auf 0.
     *
     * @return dieser Puffer
     */
    public NativeMatrixBuffer reset() {
        position = 0;
        return this;
    }

    /**
     * Schreibt eine Matrix in Column-Major-Reihenfolge ({@code glUniformMatrix4fv}/Instanz-Attribut-Layout).
     *
     * @param m Quellmatrix
     * @return dieser Puffer
     * @throws IndexOutOfBoundsException bei Überlauf
     */
    public NativeMatrixBuffer putMatrix(Matrix4fc m) {
        ensure(MATRIX_BYTES);
        write(target, base + position, m);
        position += MATRIX_BYTES;
        return this;
    }

    /**
     * Schreibt {@code count} Matrizen ab {@code offset} lückenlos hintereinander (eine Bereichsprüfung pro Batch).
     *
     * @param matrices Quellmatrizen
     * @param offset erster Index in {@code matrices}
     * @param count Anzahl
     * @return geschriebene Byte
     * @throws IndexOutOfBoundsException bei Überlauf oder ungültigem Quellbereich
     */
    public long putMatrices(Matrix4fc[] matrices, int offset, int count) {
        if (offset < 0 || count < 0 || offset > matrices.length - count) {
            throw new IndexOutOfBoundsException("source range " + offset + "+" + count + " of " + matrices.length);
        }
        long bytes = (long) count * MATRIX_BYTES;
        ensure(bytes);
        ByteBuffer t = target;
        int dst = base + position;
        for (int i = 0; i < count; i++) {
            write(t, dst, matrices[offset + i]);
            dst += MATRIX_BYTES;
        }
        position += (int) bytes;
        return bytes;
    }

    /**
     * Schreibt einen Sprite-Instanzdatensatz ({@link #SPRITE_BYTES} Byte).
     *
     * @param x Position X
     * @param y Position Y
     * @param scaleX Skalierung X
     * @param scaleY Skalierung Y
     * @param rotation Rotation in Radiant
     * @param depth Tiefe/Sortierschlüssel
     * @param rgba gepackte Farbe {@code 0xRRGGBBAA}
     * @param layer Textur-Array-Ebene
     * @return dieser Puffer
     * @throws IndexOutOfBoundsException bei Überlauf
     */
    public NativeMatrixBuffer putSprite(float x, float y, float scaleX, float scaleY, float rotation, float depth,
                                        int rgba, int layer) {
        ensure(SPRITE_BYTES);
        ByteBuffer t = target;
        int a = base + position;
        t.putFloat(a, x);
        t.putFloat(a + 4, y);
        t.putFloat(a + 8, scaleX);
        t.putFloat(a + 12, scaleY);
        t.putFloat(a + 16, rotation);
        t.putFloat(a + 20, depth);
        t.putInt(a + 24, rgba);
        t.putInt(a + 28, layer);
        position += SPRITE_BYTES;
        return this;
    }

    /**
     * Liest einen {@code float} an einem Byte-Offset zurück (Prüfpfad für Tests/Debugging).
     *
     * @param byteOffset Offset relativ zur Basisadresse
     * @return gelesener Wert
     * @throws IndexOutOfBoundsException außerhalb der Kapazität
     */
    public float getFloat(long byteOffset) {
        if (byteOffset < 0 || byteOffset > capacity - Float.BYTES) {
            throw new IndexOutOfBoundsException("offset " + byteOffset + " outside " + capacity);
        }
        return target.getFloat(base + (int) byteOffset);
    }

    private void ensure(long bytes) {
        if (bytes > capacity - position) {
            throw new IndexOutOfBoundsException("need " + bytes + " bytes at " + position + ", capacity " + capacity);
        }
    }

    private static void write(ByteBuffer t, int a, Matrix4fc m) {
        // Je zwei Floats als ein 64-Bit-Store (halbiert Bereichsprüfungen); Reihenfolge passend zur nativen Ordnung.
        t.putLong(a, pack(m.m00(), m.m01()));
        t.putLong(a + 8, pack(m.m02(), m.m03()));
        t.putLong(a + 16, pack(m.m10(), m.m11()));
        t.putLong(a + 24, pack(m.m12(), m.m13()));
        t.putLong(a + 32, pack(m.m20(), m.m21()));
        t.putLong(a + 40, pack(m.m22(), m.m23()));
        t.putLong(a + 48, pack(m.m30(), m.m31()));
        t.putLong(a + 56, pack(m.m32(), m.m33()));
    }

    /** Packt zwei Floats so, dass {@code first} an der niedrigeren Adresse liegt (native Byte-Reihenfolge). */
    private static long pack(float first, float second) {
        long lo = Float.floatToRawIntBits(first) & 0xFFFF_FFFFL;
        long hi = Float.floatToRawIntBits(second) & 0xFFFF_FFFFL;
        return LITTLE_ENDIAN ? (hi << 32) | lo : (lo << 32) | hi;
    }
}
