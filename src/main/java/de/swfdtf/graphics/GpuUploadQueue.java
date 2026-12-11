package de.swfdtf.graphics;

import de.swfdtf.core.NativeResourceLeakDetector;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL31;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.LongSupplier;

/**
 * Zeitbudgetierte GPU-Upload-Warteschlange ({@code #5645}).
 *
 * <p>Beliebige Threads reihen Uploads ein; nur {@link #processFrame()} führt GL-Aufrufe aus und muss daher auf dem
 * Render-Thread laufen. Große Uploads werden in Scheiben zu höchstens {@value #SLICE_BYTES} Bytes zerlegt. Ein Frame
 * führt mindestens einen Schritt aus (Fortschritt auch bei sehr kleinem Budget) und beginnt weitere nur, solange das
 * Budget nicht verbraucht ist; das Budget kann also um einen Schritt überschritten werden.</p>
 */
public final class GpuUploadQueue {

    /** Maximale Bytes je Upload-Scheibe. */
    public static final int SLICE_BYTES = 256 * 1024;

    private final ConcurrentLinkedQueue<Runnable> steps = new ConcurrentLinkedQueue<>();
    private final long budgetNanos;
    private final LongSupplier clock;

    /**
     * Erzeugt eine Warteschlange mit {@link System#nanoTime()} als Uhr.
     *
     * @param budgetNanos Zeitbudget je Frame in Nanosekunden
     */
    public GpuUploadQueue(long budgetNanos) {
        this(budgetNanos, System::nanoTime);
    }

    /**
     * Erzeugt eine Warteschlange mit eigener Uhr.
     *
     * @param budgetNanos Zeitbudget je Frame in Nanosekunden ({@code > 0})
     * @param clock monotone Uhr in Nanosekunden
     */
    public GpuUploadQueue(long budgetNanos, LongSupplier clock) {
        if (budgetNanos <= 0) {
            throw new IllegalArgumentException("budgetNanos muss positiv sein: " + budgetNanos);
        }
        this.budgetNanos = budgetNanos;
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * Reiht einen einzelnen Upload-Schritt ein.
     *
     * @param step auf dem Render-Thread auszuführende Arbeit
     */
    public void enqueue(Runnable step) {
        steps.add(Objects.requireNonNull(step, "step"));
    }

    /**
     * Führt Schritte aus, bis das Zeitbudget verbraucht oder die Warteschlange leer ist.
     *
     * @return Anzahl ausgeführter Schritte
     */
    public int processFrame() {
        long start = clock.getAsLong();
        int executed = 0;
        Runnable step = steps.poll();
        while (step != null) {
            step.run();
            executed++;
            step = clock.getAsLong() - start < budgetNanos ? steps.poll() : null;
        }
        return executed;
    }

    /**
     * Anzahl noch ausstehender Schritte.
     *
     * @return Warteschlangenlänge
     */
    public int pendingSteps() {
        return steps.size();
    }

    /**
     * Reiht einen RGBA8-Textur-Upload ein. Die Premultiplication läuft im aufrufenden Thread.
     *
     * @param name Diagnosename
     * @param width Breite in Pixeln
     * @param height Höhe in Pixeln
     * @param straightRgba nicht vormultipliziertes RGBA8
     * @return wird auf dem Render-Thread mit der fertigen Textur abgeschlossen
     * @throws IllegalArgumentException bei unpassender Puffergröße
     */
    public CompletableFuture<Texture> uploadTexture(String name, int width, int height, byte[] straightRgba) {
        Objects.requireNonNull(straightRgba, "straightRgba");
        if (width <= 0 || height <= 0 || straightRgba.length != width * height * 4) {
            throw new IllegalArgumentException("rgba muss width*height*4 Bytes haben");
        }
        ByteBuffer pixels = direct(Texture.premultiplyRgba(straightRgba));
        CompletableFuture<Texture> result = new CompletableFuture<>();
        int[] id = new int[1];
        List<Runnable> work = new ArrayList<>();
        work.add(guarded(result, () -> {
            int previous = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            id[0] = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, id[0]);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, width, height, 0, GL11.GL_RGBA,
                    GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, previous);
        }));
        int rowsPerSlice = Math.max(1, SLICE_BYTES / (width * 4));
        for (int row = 0; row < height; row += rowsPerSlice) {
            int y = row;
            int rows = Math.min(rowsPerSlice, height - row);
            work.add(guarded(result, () -> {
                int previous = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, id[0]);
                GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, y, width, rows, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE,
                        pixels.slice(y * width * 4, rows * width * 4));
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, previous);
                if (y + rows == height) {
                    NativeResourceLeakDetector.global().trackGlTexture(id[0], name);
                    result.complete(new Texture(id[0], width, height, name, true));
                }
            }));
        }
        steps.addAll(work);
        return result;
    }

    /**
     * Reiht einen Puffer-Upload ein ({@code GL_STATIC_DRAW}; die ID kann an jedes Ziel gebunden werden).
     *
     * @param data Pufferinhalt (wird kopiert, nicht leer)
     * @return wird auf dem Render-Thread mit der Puffer-ID abgeschlossen
     */
    public CompletableFuture<Integer> uploadBuffer(byte[] data) {
        Objects.requireNonNull(data, "data");
        if (data.length == 0) {
            throw new IllegalArgumentException("data darf nicht leer sein");
        }
        ByteBuffer bytes = direct(data);
        CompletableFuture<Integer> result = new CompletableFuture<>();
        int[] id = new int[1];
        List<Runnable> work = new ArrayList<>();
        work.add(guarded(result, () -> {
            id[0] = GL15.glGenBuffers();
            GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, id[0]);
            GL15.glBufferData(GL31.GL_COPY_WRITE_BUFFER, data.length, GL15.GL_STATIC_DRAW);
            GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, 0);
        }));
        int length = data.length;
        for (int offset = 0; offset < length; offset += SLICE_BYTES) {
            int from = offset;
            int size = Math.min(SLICE_BYTES, length - offset);
            work.add(guarded(result, () -> {
                GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, id[0]);
                GL15.glBufferSubData(GL31.GL_COPY_WRITE_BUFFER, from, bytes.slice(from, size));
                GL15.glBindBuffer(GL31.GL_COPY_WRITE_BUFFER, 0);
                if (from + size == length) {
                    result.complete(id[0]);
                }
            }));
        }
        steps.addAll(work);
        return result;
    }

    private static Runnable guarded(CompletableFuture<?> result, Runnable step) {
        return () -> {
            if (result.isDone()) {
                return;
            }
            try {
                step.run();
            } catch (RuntimeException e) {
                result.completeExceptionally(e);
            }
        };
    }

    private static ByteBuffer direct(byte[] data) {
        ByteBuffer buffer = ByteBuffer.allocateDirect(data.length).order(ByteOrder.nativeOrder());
        buffer.put(data).flip();
        return buffer;
    }
}
