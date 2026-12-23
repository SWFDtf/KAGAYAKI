package de.swfdtf.web.save;

import de.swfdtf.platform.IndexedDbBackend;
import de.swfdtf.platform.IndexedDbSaveStore;
import de.swfdtf.state.EphemeralBrowserWasmSaveBridge;
import de.swfdtf.web.storage.BrowserIndexedDbBackend;

import java.io.IOException;

/** {@link EphemeralBrowserWasmSaveBridge.ChunkStore} in IndexedDB, je Block eine Transaktion ({@code #2421}). */
public final class IndexedDbChunkStore implements EphemeralBrowserWasmSaveBridge.ChunkStore {

    private final BrowserIndexedDbBackend backend;

    /**
     * Öffnet die Datenbank.
     *
     * @param name Datenbankname
     * @throws IOException wenn IndexedDB nicht geöffnet werden kann
     */
    public IndexedDbChunkStore(String name) throws IOException {
        this.backend = new BrowserIndexedDbBackend(name);
    }

    @Override
    public void put(String key, byte[] data) throws IOException {
        try (IndexedDbBackend.Transaction tx = backend.begin()) {
            tx.put(IndexedDbSaveStore.SAVES, key, data);
            tx.commit();
        }
    }

    @Override
    public byte[] get(String key) throws IOException {
        try (IndexedDbBackend.Transaction tx = backend.begin()) {
            return tx.get(IndexedDbSaveStore.SAVES, key);
        }
    }

    @Override
    public void delete(String key) throws IOException {
        try (IndexedDbBackend.Transaction tx = backend.begin()) {
            tx.delete(IndexedDbSaveStore.SAVES, key);
            tx.commit();
        }
    }
}
