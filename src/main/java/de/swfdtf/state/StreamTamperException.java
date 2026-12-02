package de.swfdtf.state;

import java.io.IOException;

/**
 * Manipulation eines {@link SegmentedAeadStream} erkannt (Truncation, Reordering, Bitfehler) ({@code #2242}).
 */
public final class StreamTamperException extends IOException {

    private static final long serialVersionUID = 1L;

    /** Index des Chunks, an dem die Prüfung scheiterte ({@code -1} = Header). */
    private final long chunkIndex;

    /**
     * Erzeugt die Ausnahme.
     *
     * @param message    Beschreibung
     * @param chunkIndex Chunk-Index oder {@code -1} für den Header
     */
    public StreamTamperException(String message, long chunkIndex) {
        super(message);
        this.chunkIndex = chunkIndex;
    }

    /**
     * Index des fehlerhaften Chunks.
     *
     * @return Chunk-Index oder {@code -1} für den Header
     */
    public long chunkIndex() {
        return chunkIndex;
    }
}
