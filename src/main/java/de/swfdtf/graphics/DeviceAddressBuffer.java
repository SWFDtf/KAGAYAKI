package de.swfdtf.graphics;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Buffer mit 64-Bit-Geräteadresse ({@code #4649}, {@code VK_KHR_buffer_device_address}): Shader lesen Vertex-,
 * Instanz- und Materialdaten über Zeiger (Vertex-Pulling) statt über Vertex-Input-Bindings. Die Adresse wird von
 * {@link DeviceAddressSpace} vergeben; ohne echtes Vulkan liegt der Inhalt in einem Java-{@link ByteBuffer}.
 */
public final class DeviceAddressBuffer {

    private final long address;
    private final ByteBuffer data;

    DeviceAddressBuffer(long address, int size) {
        this.address = address;
        this.data = ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN);
    }

    /**
     * Liefert die 64-Bit-Geräteadresse ({@code vkGetBufferDeviceAddress}).
     *
     * @return Adresse des ersten Bytes
     */
    public long address() {
        return address;
    }

    /**
     * Liefert die Größe in Bytes.
     *
     * @return Größe
     */
    public int size() {
        return data.capacity();
    }

    /**
     * Liefert den Inhalt (Little Endian, absolute Zugriffe verwenden).
     *
     * @return Puffer
     */
    public ByteBuffer data() {
        return data;
    }

    /**
     * Schreibt Floats ab einem Byte-Offset.
     *
     * @param byteOffset Offset
     * @param values Werte
     */
    public void putFloats(int byteOffset, float... values) {
        for (int i = 0; i < values.length; i++) {
            data.putFloat(byteOffset + i * 4, values[i]);
        }
    }

    /**
     * Schreibt Ints ab einem Byte-Offset.
     *
     * @param byteOffset Offset
     * @param values Werte
     */
    public void putInts(int byteOffset, int... values) {
        for (int i = 0; i < values.length; i++) {
            data.putInt(byteOffset + i * 4, values[i]);
        }
    }
}
