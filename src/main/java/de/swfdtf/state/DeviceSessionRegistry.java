package de.swfdtf.state;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Client devices taking part in cloud sync ({@code #2280}). Devices are told apart by a random UUID kept on the
 * device, never by host name. Not thread-safe.
 */
public final class DeviceSessionRegistry {

    /**
     * One device.
     *
     * @param deviceId      persistent UUID
     * @param hostName      name for diagnostics
     * @param os            operating system
     * @param engineVersion engine version
     * @param lastSync      last synchronization
     */
    public record Device(String deviceId, String hostName, String os, String engineVersion, Instant lastSync) {
    }

    private final Map<String, Device> devices = new LinkedHashMap<>();

    /** Creates an empty registry. */
    public DeviceSessionRegistry() {
    }

    /**
     * Reads this device's id, creating it on first use.
     *
     * @param file local file outside the synced folder
     * @return UUID string
     * @throws IOException on file errors
     */
    public static synchronized String localDeviceId(Path file) throws IOException {
        if (file.getParent() != null) {
            Files.createDirectories(file.getParent());
        }
        // The file lock keeps a second process from creating its own id at the same time.
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.CREATE, StandardOpenOption.READ,
                StandardOpenOption.WRITE); FileLock lock = channel.lock()) {
            ByteBuffer stored = ByteBuffer.allocate(64);
            while (stored.hasRemaining() && channel.read(stored) >= 0) {
                // read the whole id
            }
            String text = new String(stored.array(), 0, stored.position(), StandardCharsets.UTF_8).strip();
            if (text.length() == 36) {
                try {
                    return UUID.fromString(text).toString();
                } catch (IllegalArgumentException damaged) {
                    // Replaced below.
                }
            }
            String id = UUID.randomUUID().toString();
            channel.truncate(0);
            channel.write(ByteBuffer.wrap(id.getBytes(StandardCharsets.UTF_8)), 0);
            channel.force(true);
            return id;
        }
    }

    /**
     * Records a device; of two entries with one id the newer one stays.
     *
     * @param device entry
     */
    public void record(Device device) {
        devices.merge(device.deviceId(), device,
                (old, next) -> next.lastSync().isBefore(old.lastSync()) ? old : next);
    }

    /**
     * Known devices.
     *
     * @return copy keyed by device id
     */
    public Map<String, Device> devices() {
        return new LinkedHashMap<>(devices);
    }
}
