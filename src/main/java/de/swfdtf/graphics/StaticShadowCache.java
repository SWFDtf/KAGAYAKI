package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL30;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Shadow-Atlas mit persistenter Ebene für statische Werfer und kachelweiser Invalidierung ({@code #1667}). Die
 * statische Ebene wird nur für ungültige Kacheln neu gezeichnet; Kacheln mit bewegten Werfern werden aus ihr kopiert
 * und mit den dynamischen Werfern überzeichnet. Eine ruhende Szene erzeugt keinen Draw-Call. Benötigt einen GL-Kontext.
 */
public final class StaticShadowCache implements AutoCloseable {

    /**
     * Schattenwerfer mit seinem Rechteck im Atlas (Pixel).
     *
     * @param x      linke Kante
     * @param y      untere Kante
     * @param width  Breite
     * @param height Höhe
     * @param draw   zeichnet den Werfer in das gebundene Tiefenziel (Viewport = ganzer Atlas)
     */
    public record Caster(int x, int y, int width, int height, Runnable draw) {
        private boolean touches(int tx, int ty, int size) {
            return x < tx + size && x + width > tx && y < ty + size && y + height > ty;
        }
    }

    private final int tileSize;
    private final int tiles;
    private final int[] textures = new int[2];
    private final int[] fbos = new int[2];
    private final boolean[] staticDirty;
    private Map<Object, Caster> previous = new HashMap<>();
    private int staticDraws;
    private int dynamicDraws;

    /**
     * Legt die beiden Tiefenebenen an.
     *
     * @param tileSize Kachelkante in Pixeln
     * @param tiles    Kacheln je Atlaskante
     */
    public StaticShadowCache(int tileSize, int tiles) {
        this.tileSize = tileSize;
        this.tiles = tiles;
        this.staticDirty = new boolean[tiles * tiles];
        int size = tileSize * tiles;
        for (int i = 0; i < 2; i++) {
            textures[i] = VfxGlSupport.floatTexture(GL14.GL_DEPTH_COMPONENT32, size, size, GL11.GL_DEPTH_COMPONENT);
            fbos[i] = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbos[i]);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D,
                    textures[i], 0);
            GL11.glDrawBuffer(GL11.GL_NONE);
            GL11.glReadBuffer(GL11.GL_NONE);
        }
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        invalidateAll();
    }

    /** Markiert alle statischen Kacheln als ungültig (z. B. nach einer Lichtdrehung). */
    public void invalidateAll() {
        java.util.Arrays.fill(staticDirty, true);
    }

    /**
     * Markiert die Kacheln eines Rechtecks als ungültig (geänderte Architektur).
     *
     * @param x      linke Kante
     * @param y      untere Kante
     * @param width  Breite
     * @param height Höhe
     */
    public void invalidate(int x, int y, int width, int height) {
        Caster area = new Caster(x, y, width, height, null);
        for (int i = 0; i < staticDirty.length; i++) {
            staticDirty[i] |= area.touches(i % tiles * tileSize, i / tiles * tileSize, tileSize);
        }
    }

    /**
     * Bringt den Atlas auf den Stand des Frames.
     *
     * @param statics  statische Werfer
     * @param dynamics dynamische Werfer je stabilem Schlüssel; Bewegung = geändertes Rechteck oder {@code Runnable}
     */
    public void update(List<Caster> statics, Map<Object, Caster> dynamics) {
        staticDraws = 0;
        dynamicDraws = 0;
        List<Caster> changed = new ArrayList<>();
        dynamics.forEach((key, c) -> {
            Caster old = previous.get(key);
            if (!c.equals(old)) {
                changed.add(c);
                if (old != null) {
                    changed.add(old);
                }
            }
        });
        previous.forEach((key, c) -> {
            if (!dynamics.containsKey(key)) {
                changed.add(c);
            }
        });
        previous = new HashMap<>(dynamics);
        int size = tileSize * tiles;
        boolean scissor = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(true);
        GL11.glViewport(0, 0, size, size);
        for (int i = 0; i < staticDirty.length; i++) {
            int tx = i % tiles * tileSize;
            int ty = i / tiles * tileSize;
            boolean moved = changed.stream().anyMatch(c -> c.touches(tx, ty, tileSize));
            if (!staticDirty[i] && !moved) {
                continue;
            }
            GL11.glScissor(tx, ty, tileSize, tileSize);
            if (staticDirty[i]) {
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbos[0]);
                GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
                for (Caster c : statics) {
                    if (c.touches(tx, ty, tileSize)) {
                        c.draw().run();
                        staticDraws++;
                    }
                }
                staticDirty[i] = false;
            }
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, fbos[0]);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, fbos[1]);
            GL30.glBlitFramebuffer(tx, ty, tx + tileSize, ty + tileSize, tx, ty, tx + tileSize, ty + tileSize,
                    GL11.GL_DEPTH_BUFFER_BIT, GL11.GL_NEAREST);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbos[1]);
            for (Caster c : dynamics.values()) {
                if (c.touches(tx, ty, tileSize)) {
                    c.draw().run();
                    dynamicDraws++;
                }
            }
        }
        if (!scissor) {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        }
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
    }

    /**
     * Statische Draw-Calls des letzten {@link #update}.
     *
     * @return Anzahl
     */
    public int staticDraws() {
        return staticDraws;
    }

    /**
     * Dynamische Draw-Calls des letzten {@link #update}.
     *
     * @return Anzahl
     */
    public int dynamicDraws() {
        return dynamicDraws;
    }

    /**
     * Tiefentextur mit statischen und dynamischen Werfern.
     *
     * @return Textur-ID
     */
    public int depthTexture() {
        return textures[1];
    }

    @Override
    public void close() {
        GL30.glDeleteFramebuffers(fbos);
        GL11.glDeleteTextures(textures);
    }
}
