package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Inkrementeller Defragmentierer für dynamische Sprite-Atlanten ({@code #1506}).
 *
 * <p>Eigenes Slot-Modell mit Freigabe: freigegebene Flächen bleiben als Löcher stehen. {@link #startDefrag()}
 * plant eine dichte Neupackung in eine Rückseite; {@link #step()} kopiert je Bild höchstens das Pixelbudget
 * (große Sprites in Streifen). Erst wenn alles kopiert ist, werden Rückseite und UVs gemeinsam umgeschaltet.</p>
 */
public final class AtlasDefragmenter {

    /**
     * Lage eines Sprites.
     *
     * @param x linke Kante
     * @param y obere Kante
     * @param width Breite
     * @param height Höhe
     */
    public record Slot(int x, int y, int width, int height) {
    }

    /** Kopierziel; die GL-Variante ist {@link GlCopier}. */
    public interface Copier {
        /**
         * Kopiert ein Rechteck von der Vorder- in die Rückseite.
         *
         * @param srcX Quelle x
         * @param srcY Quelle y
         * @param dstX Ziel x
         * @param dstY Ziel y
         * @param width Breite
         * @param height Höhe
         */
        void copy(int srcX, int srcY, int dstX, int dstY, int width, int height);

        /** Tauscht Vorder- und Rückseite. */
        void swap();
    }

    private static final class Shelf {
        private int x;
        private int y;
        private int height;

        private Slot place(int w, int h, int size) {
            if (x + w > size) {
                x = 0;
                y += height;
                height = 0;
            }
            if (w > size || y + h > size) {
                return null;
            }
            Slot s = new Slot(x, y, w, h);
            x += w;
            height = Math.max(height, h);
            return s;
        }
    }

    private static final class Copy {
        private final String key;
        private final Slot from;
        private final Slot to;
        private int rowsDone;

        private Copy(String key, Slot from, Slot to) {
            this.key = key;
            this.from = from;
            this.to = to;
        }
    }

    private final int size;
    private final int pixelBudget;
    private final Copier copier;
    private final Map<String, Slot> slots = new LinkedHashMap<>();
    private final ArrayDeque<Copy> pending = new ArrayDeque<>();
    private final Map<String, Slot> target = new LinkedHashMap<>();
    private Shelf shelf = new Shelf();
    private Shelf targetShelf;

    /**
     * Erzeugt einen Defragmentierer.
     *
     * @param size Atlaskantenlänge
     * @param pixelBudget höchstens kopierte Pixel je {@link #step()} (mindestens {@code size})
     * @param copier Kopierziel
     */
    public AtlasDefragmenter(int size, int pixelBudget, Copier copier) {
        if (size <= 0 || pixelBudget < size) {
            throw new IllegalArgumentException("Budget muss mindestens eine Zeile fassen");
        }
        this.size = size;
        this.pixelBudget = pixelBudget;
        this.copier = Objects.requireNonNull(copier, "copier");
    }

    /**
     * Belegt Platz für ein Sprite; die Pixel lädt der Aufrufer an die gelieferte Stelle der Vorderseite.
     * Läuft gerade eine Defragmentierung, wird das Sprite mit eingeplant.
     *
     * @param key Schlüssel
     * @param width Breite
     * @param height Höhe
     * @return Lage oder {@code null}, wenn kein Platz ist
     */
    public Slot allocate(String key, int width, int height) {
        if (slots.containsKey(key)) {
            throw new IllegalArgumentException("Bereits belegt: " + key);
        }
        Slot s = shelf.place(width, height, size);
        if (s == null) {
            return null;
        }
        slots.put(key, s);
        if (isRunning()) {
            Slot t = targetShelf.place(width, height, size);
            if (t == null) {
                cancel();
            } else {
                target.put(key, t);
                pending.add(new Copy(key, s, t));
            }
        }
        return s;
    }

    /**
     * Gibt ein Sprite frei.
     *
     * @param key Schlüssel
     */
    public void free(String key) {
        slots.remove(key);
        target.remove(key);
        pending.removeIf(c -> c.key.equals(key));
    }

    /**
     * Liefert die aktuell gültige Lage.
     *
     * @param key Schlüssel
     * @return Lage oder {@code null}
     */
    public Slot slot(String key) {
        return slots.get(key);
    }

    /**
     * Anteil toter Fläche an der belegten Regalfläche.
     *
     * @return Wert in {@code [0, 1]}
     */
    public double fragmentation() {
        long used = (long) shelf.y * size + (long) shelf.height * size;
        long live = 0;
        for (Slot s : slots.values()) {
            live += (long) s.width() * s.height();
        }
        return used == 0 ? 0.0 : 1.0 - live / (double) used;
    }

    /**
     * Noch nicht von Regalen belegte Zeilen.
     *
     * @return Zeilen
     */
    public int freeRows() {
        return size - shelf.y - shelf.height;
    }

    /**
     * Ob eine Defragmentierung läuft.
     *
     * @return {@code true} während des Kopierens
     */
    public boolean isRunning() {
        return targetShelf != null;
    }

    /** Plant die Neupackung (höchste Sprites zuerst). */
    public void startDefrag() {
        if (isRunning()) {
            return;
        }
        targetShelf = new Shelf();
        List<Map.Entry<String, Slot>> order = new ArrayList<>(slots.entrySet());
        order.sort(Comparator.comparingInt((Map.Entry<String, Slot> e) -> e.getValue().height()).reversed()
                .thenComparing(Comparator.comparingInt((Map.Entry<String, Slot> e) -> e.getValue().width())
                        .reversed()));
        for (Map.Entry<String, Slot> e : order) {
            Slot from = e.getValue();
            Slot to = targetShelf.place(from.width(), from.height(), size);
            if (to == null) {
                cancel();
                return;
            }
            target.put(e.getKey(), to);
            pending.add(new Copy(e.getKey(), from, to));
        }
    }

    /**
     * Kopiert höchstens das Pixelbudget.
     *
     * @return kopierte Pixel
     */
    public int step() {
        if (!isRunning()) {
            return 0;
        }
        int budget = pixelBudget;
        while (!pending.isEmpty()) {
            Copy c = pending.peek();
            int rows = Math.min(budget / c.from.width(), c.from.height() - c.rowsDone);
            if (rows == 0) {
                break;
            }
            copier.copy(c.from.x(), c.from.y() + c.rowsDone, c.to.x(), c.to.y() + c.rowsDone, c.from.width(), rows);
            c.rowsDone += rows;
            budget -= rows * c.from.width();
            if (c.rowsDone == c.from.height()) {
                pending.poll();
            }
        }
        if (pending.isEmpty()) {
            copier.swap();
            slots.clear();
            slots.putAll(target);
            shelf = targetShelf;
            cancel();
        }
        return pixelBudget - budget;
    }

    private void cancel() {
        targetShelf = null;
        target.clear();
        pending.clear();
    }

    /** GL-Kopierziel mit zwei Texturen ({@code glCopyTexSubImage2D}, GL 3.3; nie innerhalb derselben Textur). */
    public static final class GlCopier implements Copier, AutoCloseable {

        private final int[] textures = new int[2];
        private final int[] fbos = new int[2];
        private int front;

        /**
         * Legt beide Atlas-Texturen an.
         *
         * @param size Kantenlänge
         */
        public GlCopier(int size) {
            for (int i = 0; i < 2; i++) {
                textures[i] = PassGl.texture(GL11.GL_RGBA8, size, size, GL11.GL_LINEAR);
                fbos[i] = PassGl.framebuffer(textures[i]);
            }
        }

        /**
         * Textur, aus der gezeichnet wird und in die neue Sprites geladen werden.
         *
         * @return Textur-ID
         */
        public int frontTexture() {
            return textures[front];
        }

        /**
         * FBO der Vorderseite.
         *
         * @return FBO-ID
         */
        public int frontFramebuffer() {
            return fbos[front];
        }

        @Override
        public void copy(int srcX, int srcY, int dstX, int dstY, int width, int height) {
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, fbos[front]);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, textures[1 - front]);
            GL11.glCopyTexSubImage2D(GL11.GL_TEXTURE_2D, 0, dstX, dstY, srcX, srcY, width, height);
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, 0);
        }

        @Override
        public void swap() {
            front = 1 - front;
        }

        @Override
        public void close() {
            for (int i = 0; i < 2; i++) {
                GL30.glDeleteFramebuffers(fbos[i]);
                GL11.glDeleteTextures(textures[i]);
            }
        }
    }
}
