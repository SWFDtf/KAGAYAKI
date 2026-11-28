package de.swfdtf.ecs;

/**
 * Satz thread-lokaler {@link CommandBuffer} mit deterministischem Sync-Point-Flush ({@code #3427}).
 *
 * <p>Jeder Worker bindet sich per {@link #bindCurrentThread(int)} an seinen Puffer und schreibt danach über
 * {@link #current()} lock-frei hinein. {@link #flush(EcsWorld)} wird am Sync-Point aufgerufen, nachdem alle
 * Worker fertig sind (Happens-Before z. B. über {@code join}/{@code waitFor}), und spielt die Puffer strikt in
 * Worker-ID-Reihenfolge und innerhalb eines Puffers in Aufzeichnungsreihenfolge ab. Damit hängen die
 * vergebenen Entity-IDs und Archetypes nur von den aufgezeichneten Kommandos ab, nicht vom Thread-Timing.</p>
 */
public final class CommandBufferSet {

    private final CommandBuffer[] buffers;
    private final ThreadLocal<CommandBuffer> bound = new ThreadLocal<>();

    /**
     * Erzeugt einen Satz mit einem Puffer pro Worker.
     *
     * @param workerCount Anzahl Worker (mindestens 1)
     * @throws IllegalArgumentException wenn {@code workerCount < 1}
     */
    public CommandBufferSet(int workerCount) {
        if (workerCount < 1) {
            throw new IllegalArgumentException("workerCount must be >= 1");
        }
        buffers = new CommandBuffer[workerCount];
        for (int i = 0; i < workerCount; i++) {
            buffers[i] = new CommandBuffer(i);
        }
    }

    /**
     * Liefert die Anzahl der Puffer.
     *
     * @return Worker-Anzahl
     */
    public int workerCount() {
        return buffers.length;
    }

    /**
     * Liefert den Puffer eines Workers.
     *
     * @param workerId Worker-ID
     * @return Puffer
     */
    public CommandBuffer forWorker(int workerId) {
        return buffers[workerId];
    }

    /**
     * Bindet den aufrufenden Thread an den Puffer {@code workerId}.
     *
     * @param workerId Worker-ID
     * @return gebundener Puffer
     */
    public CommandBuffer bindCurrentThread(int workerId) {
        CommandBuffer buffer = buffers[workerId];
        bound.set(buffer);
        return buffer;
    }

    /**
     * Löst die Bindung des aufrufenden Threads.
     */
    public void unbindCurrentThread() {
        bound.remove();
    }

    /**
     * Liefert den an den aufrufenden Thread gebundenen Puffer.
     *
     * @return Puffer
     * @throws IllegalStateException wenn der Thread nicht gebunden ist
     */
    public CommandBuffer current() {
        CommandBuffer buffer = bound.get();
        if (buffer == null) {
            throw new IllegalStateException("current thread is not bound to a CommandBuffer");
        }
        return buffer;
    }

    /**
     * Liefert die Gesamtzahl aufgezeichneter Kommandos.
     *
     * @return Kommandoanzahl
     */
    public int pendingCommands() {
        int total = 0;
        for (CommandBuffer buffer : buffers) {
            total += buffer.commandCount();
        }
        return total;
    }

    /**
     * Deterministischer Sync-Point-Flush: spielt alle Puffer in Worker-ID-Reihenfolge ab und leert sie.
     *
     * @param world Zielwelt
     * @return echte Handles aller Spawns in Flush-Reihenfolge
     */
    public long[] flush(EcsWorld world) {
        int totalSpawns = 0;
        for (CommandBuffer buffer : buffers) {
            totalSpawns += buffer.pendingSpawns();
        }
        long[] spawned = new long[totalSpawns];
        int offset = 0;
        for (CommandBuffer buffer : buffers) {
            offset += buffer.playback(world, spawned, offset);
        }
        return spawned;
    }
}
