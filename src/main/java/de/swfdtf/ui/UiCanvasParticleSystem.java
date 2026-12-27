package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.Framebuffer;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SdfUiBoxShader;
import de.swfdtf.graphics.TextureManager;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.function.BooleanSupplier;

/**
 * UI-Partikel als gewöhnlicher Knoten ({@code #1947}): was davor im Baum steht, liegt darunter, was danach kommt,
 * darüber. Alle Partikel gehen in einem instanziierten Draw-Call ({@link SdfUiBoxShader}) ins Ziel.
 *
 * <p>Bei reduzierter Bewegung stehen die Partikel still (kein Altern) und neue Ausbrüche entfallen.</p>
 */
public class UiCanvasParticleSystem extends UiNode implements AutoCloseable {

    /** Art eines Ausbruchs. */
    public enum Effect {
        /** Aufsteigende goldene Funken (Level-Up). */
        LEVEL_UP(-260.0f, 120.0f, 1.2f, 6.0f, new float[][] {{1.0f, 0.85f, 0.3f}, {1.0f, 0.6f, 0.2f}}),
        /** Kurzes Glitzern an Ort und Stelle (Karten). */
        CARD_GLITTER(0.0f, 30.0f, 0.7f, 4.0f, new float[][] {{1.0f, 1.0f, 1.0f}, {0.7f, 0.9f, 1.0f}}),
        /** Fallendes Konfetti. */
        CONFETTI(320.0f, 260.0f, 2.5f, 10.0f,
                new float[][] {{1.0f, 0.3f, 0.3f}, {0.3f, 0.8f, 0.4f}, {0.3f, 0.6f, 1.0f}, {1.0f, 0.85f, 0.2f}});

        private final float gravity;
        private final float speed;
        private final float life;
        private final float size;
        private final float[][] colors;

        Effect(float gravity, float speed, float life, float size, float[][] colors) {
            this.gravity = gravity;
            this.speed = speed;
            this.life = life;
            this.size = size;
            this.colors = colors;
        }
    }

    private static final float[] NONE = {0.0f, 0.0f, 0.0f, 0.0f};

    /** Ein Partikel; Position relativ zum Knoten. */
    private static final class Particle {
        private Effect effect;
        private float x;
        private float y;
        private float vx;
        private float vy;
        private float age;
        private float life;
        private float[] color;
    }

    private final int capacity;
    private final BooleanSupplier reduceMotion;
    private final Random random;
    private final List<Particle> particles = new ArrayList<>();
    private SdfUiBoxShader shader;

    /**
     * Erzeugt das System.
     *
     * @param capacity     größte Zahl gleichzeitiger Partikel
     * @param reduceMotion live gelesen, z. B. {@code preferences::isReduceMotion}
     * @param seed         Startwert der Zufallsfolge
     */
    public UiCanvasParticleSystem(int capacity, BooleanSupplier reduceMotion, long seed) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity muss >= 1 sein");
        }
        this.capacity = capacity;
        this.reduceMotion = Objects.requireNonNull(reduceMotion, "reduceMotion");
        this.random = new Random(seed);
    }

    /**
     * Startet Partikel an einem Punkt relativ zum Knoten.
     *
     * @param effect Art
     * @param x      X in logischen Pixeln
     * @param y      Y in logischen Pixeln
     * @param count  Wunschzahl, begrenzt auf die freie Kapazität
     * @return tatsächlich erzeugte Zahl
     */
    public int burst(Effect effect, float x, float y, int count) {
        int spawn = reduceMotion.getAsBoolean() ? 0 : Math.max(0, Math.min(count, capacity - particles.size()));
        for (int i = 0; i < spawn; i++) {
            double angle = random.nextDouble() * 2.0 * Math.PI;
            float speed = effect.speed * (0.3f + 0.7f * random.nextFloat());
            Particle p = new Particle();
            p.effect = effect;
            p.x = x;
            p.y = y;
            p.vx = (float) Math.cos(angle) * speed;
            p.vy = (float) Math.sin(angle) * speed;
            p.life = effect.life * (0.5f + 0.5f * random.nextFloat());
            p.color = effect.colors[random.nextInt(effect.colors.length)];
            particles.add(p);
        }
        return spawn;
    }

    /**
     * Zahl der lebenden Partikel.
     *
     * @return Anzahl
     */
    public int activeCount() {
        return particles.size();
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        if (reduceMotion.getAsBoolean()) {
            return;
        }
        float step = (float) dt;
        for (Particle p : particles) {
            p.age += step;
            p.vy += p.effect.gravity * step;
            p.x += p.vx * step;
            p.y += p.vy * step;
        }
        particles.removeIf(p -> p.age >= p.life);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (particles.isEmpty() || pipeline == null || !pipeline.isInitialized()) {
            return;
        }
        if (shader == null) {
            shader = new SdfUiBoxShader();
        }
        Framebuffer target = pipeline.getOffscreenFramebuffer();
        float density = target.getWidth() / (float) pipeline.getLogicalWidth();
        List<SdfUiBoxShader.Box> boxes = new ArrayList<>(particles.size());
        for (Particle p : particles) {
            float[] color = {p.color[0], p.color[1], p.color[2], getAlpha() * (1.0f - p.age / p.life)};
            boolean confetti = p.effect == Effect.CONFETTI;
            float w = p.effect.size * density;
            // Konfetti dreht sich: die sichtbare Breite schwankt.
            float h = confetti ? w * (0.2f + 0.6f * (float) Math.abs(Math.sin(p.age * 9.0f + p.vx))) : w;
            boxes.add(new SdfUiBoxShader.Box((getBounds().x() + p.x) * density - w / 2.0f,
                    (getBounds().y() + p.y) * density - h / 2.0f, w, h, color, color, confetti ? 1.0f : w / 2.0f,
                    2.0f, NONE, 0.0f, 0.0f, NONE, 0.0f, 0.0f, 0.0f, NONE, 0.0f));
        }
        shader.render(boxes, target.getWidth(), target.getHeight());
    }

    @Override
    public void close() {
        if (shader != null) {
            shader.close();
            shader = null;
        }
    }
}
