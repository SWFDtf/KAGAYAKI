package de.swfdtf.tools;

import de.swfdtf.audio.LipSyncAnalyzer;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

/**
 * Editierbare Visem-Spur der Visual Timeline, synchron zur Voice-Spur ({@code #1305}).
 *
 * <p>Alle Zeiten sind ganze Frames. Jede Änderung wird sofort an der aktuellen Scrub-Position erneut an
 * das Lip-Sync-Rendering gemeldet.</p>
 */
public final class VisemeTrackEditor {

    /** Mundform. */
    public enum Mouth {
        /** Geschlossen. */
        CLOSED,
        /** Halb offen. */
        HALF,
        /** Offen. */
        OPEN,
        /** Lächeln. */
        SMILE
    }

    /**
     * Ein Block auf der Spur.
     *
     * @param start  erster Frame
     * @param length Länge in Frames
     * @param mouth  Mundform
     */
    public record Block(int start, int length, Mouth mouth) {
        /** Prüft die Grenzen. */
        public Block {
            if (start < 0 || length <= 0 || mouth == null) {
                throw new IllegalArgumentException("Ungültiger Visem-Block");
            }
        }
    }

    private final int fps;
    private final Consumer<Mouth> renderer;
    private final List<Block> blocks = new ArrayList<>();
    private double playhead;

    /**
     * Erzeugt eine leere Spur.
     *
     * @param fps      Frames je Sekunde
     * @param renderer Lip-Sync-Rendering
     */
    public VisemeTrackEditor(int fps, Consumer<Mouth> renderer) {
        if (fps <= 0) {
            throw new IllegalArgumentException("fps must be > 0");
        }
        this.fps = fps;
        this.renderer = java.util.Objects.requireNonNull(renderer, "renderer");
    }

    /**
     * Ersetzt die Spur durch automatisch erkannte Mundformen.
     *
     * @param baked Analyseergebnis mit gleicher Bildrate
     */
    public void load(LipSyncAnalyzer.BakedLipSync baked) {
        if (baked.fps() != fps) {
            throw new IllegalArgumentException("fps weicht ab: " + baked.fps());
        }
        blocks.clear();
        List<LipSyncAnalyzer.MouthShape> frames = baked.frames();
        for (int i = 0, end = 0; i < frames.size(); i = end) {
            while (end < frames.size() && frames.get(end) == frames.get(i)) {
                end++;
            }
            Mouth mouth = switch (frames.get(i)) {
                case CLOSED -> Mouth.CLOSED;
                case HALF_OPEN -> Mouth.HALF;
                case OPEN -> Mouth.OPEN;
            };
            blocks.add(new Block(i, end - i, mouth));
        }
        scrub(playhead);
    }

    /**
     * Fügt einen manuellen Block ein; überlappte Teile anderer Blöcke werden abgeschnitten.
     *
     * @param block neuer Block
     */
    public void put(Block block) {
        List<Block> rest = new ArrayList<>();
        int end = block.start() + block.length();
        for (Block other : blocks) {
            int otherEnd = other.start() + other.length();
            if (other.start() < block.start()) {
                rest.add(new Block(other.start(), Math.min(otherEnd, block.start()) - other.start(), other.mouth()));
            }
            if (otherEnd > end) {
                int from = Math.max(other.start(), end);
                rest.add(new Block(from, otherEnd - from, other.mouth()));
            }
        }
        rest.add(block);
        rest.sort(Comparator.comparingInt(Block::start));
        blocks.clear();
        blocks.addAll(rest);
        scrub(playhead);
    }

    /**
     * Verschiebt einen Block.
     *
     * @param block vorhandener Block
     * @param start neuer erster Frame
     * @return verschobener Block
     */
    public Block move(Block block, int start) {
        if (!blocks.remove(block)) {
            throw new IllegalArgumentException("Block nicht auf der Spur: " + block);
        }
        Block moved = new Block(Math.max(0, start), block.length(), block.mouth());
        put(moved);
        return moved;
    }

    /**
     * Blöcke in Zeitreihenfolge.
     *
     * @return unveränderliche Kopie
     */
    public List<Block> blocks() {
        return List.copyOf(blocks);
    }

    /**
     * Mundform zu einer Voice-Position.
     *
     * @param seconds Position
     * @return Mundform, in Lücken {@link Mouth#CLOSED}
     */
    public Mouth sampleAt(double seconds) {
        int frame = (int) Math.floor(seconds * fps + 1e-9);
        return blocks.stream().filter(b -> frame >= b.start() && frame < b.start() + b.length())
                .map(Block::mouth).findFirst().orElse(Mouth.CLOSED);
    }

    /**
     * Setzt die Scrub-Position und rendert.
     *
     * @param seconds Position
     */
    public void scrub(double seconds) {
        playhead = seconds;
        renderer.accept(sampleAt(seconds));
    }
}
