package de.swfdtf.graphics;

import java.util.Map;
import java.util.TreeMap;

/**
 * Simulierter GPU-Adressraum ({@code #4649}): vergibt 64-Bit-Adressen für {@link DeviceAddressBuffer} und löst
 * Zeigerzugriffe auf, wie es die GPU bei {@code buffer_reference}-Zugriffen täte. Erfordert das aktivierte Merkmal
 * {@link VulkanFeature#BUFFER_DEVICE_ADDRESS}. Es ist kein echtes Vulkan beteiligt.
 */
public final class DeviceAddressSpace {

    /** Erste vergebene Adresse; bewusst oberhalb von 32 Bit, damit Zeiger wirklich 64 Bit breit sein müssen. */
    public static final long BASE_ADDRESS = 0x0000_0001_0000_0000L;

    private static final long ALIGNMENT = 256L;

    private final TreeMap<Long, DeviceAddressBuffer> buffers = new TreeMap<>();
    private long next = BASE_ADDRESS;

    /**
     * Erzeugt den Adressraum für ein Gerät.
     *
     * @param device Gerät
     * @throws IllegalStateException wenn {@code bufferDeviceAddress} nicht aktiviert ist
     */
    public DeviceAddressSpace(VulkanDevice device) {
        if (!device.isEnabled(VulkanFeature.BUFFER_DEVICE_ADDRESS)) {
            throw new IllegalStateException("VK_KHR_buffer_device_address nicht aktiviert");
        }
    }

    /**
     * Legt einen Buffer mit eigener Adresse an.
     *
     * @param size Größe in Bytes (&gt; 0)
     * @return Buffer
     */
    public synchronized DeviceAddressBuffer allocate(int size) {
        if (size <= 0) {
            throw new IllegalArgumentException("size <= 0");
        }
        DeviceAddressBuffer b = new DeviceAddressBuffer(next, size);
        buffers.put(next, b);
        next += (size + ALIGNMENT - 1) / ALIGNMENT * ALIGNMENT + ALIGNMENT;
        return b;
    }

    /**
     * Gibt einen Buffer frei; seine Adresse wird danach ungültig.
     *
     * @param buffer Buffer
     */
    public synchronized void free(DeviceAddressBuffer buffer) {
        buffers.remove(buffer.address());
    }

    private DeviceAddressBuffer owner(long address, int bytes) {
        Map.Entry<Long, DeviceAddressBuffer> e = buffers.floorEntry(address);
        if (e == null || address + bytes > e.getKey() + e.getValue().size()) {
            throw new IllegalArgumentException("Ungültiger Zugriff auf Geräteadresse 0x" + Long.toHexString(address));
        }
        return e.getValue();
    }

    /**
     * Liest einen Float über eine Geräteadresse.
     *
     * @param address 64-Bit-Adresse
     * @return Wert
     * @throws IllegalArgumentException bei ungültiger Adresse
     */
    public synchronized float loadFloat(long address) {
        DeviceAddressBuffer b = owner(address, 4);
        return b.data().getFloat((int) (address - b.address()));
    }

    /**
     * Liest einen Int über eine Geräteadresse.
     *
     * @param address 64-Bit-Adresse
     * @return Wert
     * @throws IllegalArgumentException bei ungültiger Adresse
     */
    public synchronized int loadInt(long address) {
        DeviceAddressBuffer b = owner(address, 4);
        return b.data().getInt((int) (address - b.address()));
    }

    /**
     * Zahl lebender Buffer.
     *
     * @return Anzahl
     */
    public synchronized int liveBufferCount() {
        return buffers.size();
    }
}
