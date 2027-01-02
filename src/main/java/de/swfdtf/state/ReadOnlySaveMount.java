package de.swfdtf.state;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/** Saves on write protected media: reading only, no lock, log or temp files ({@code #2336}). */
public final class ReadOnlySaveMount implements SaveRepository {

    private final SaveRepository files;

    /**
     * Mounts a directory without touching it.
     *
     * @param directory save directory
     */
    public ReadOnlySaveMount(Path directory) {
        this.files = new FileSaveRepository(directory);
    }

    @Override
    public void write(String slotId, byte[] bytes) throws IOException {
        throw new IOException("save directory is mounted read-only: " + slotId);
    }

    @Override
    public Optional<byte[]> read(String slotId) throws IOException {
        return files.read(slotId);
    }

    @Override
    public Optional<byte[]> readBackup(String slotId) throws IOException {
        return files.readBackup(slotId);
    }

    @Override
    public boolean exists(String slotId) throws IOException {
        return files.exists(slotId);
    }

    @Override
    public boolean delete(String slotId) throws IOException {
        throw new IOException("save directory is mounted read-only: " + slotId);
    }

    @Override
    public List<String> listSlotIds() throws IOException {
        return files.listSlotIds();
    }
}
