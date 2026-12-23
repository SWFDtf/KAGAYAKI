package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.Objects;

/**
 * State-Cache ({@code #1505}): gibt {@code glUseProgram}-, {@code glBindFramebuffer}- und Blend-Aufrufe nur bei
 * tatsächlicher Änderung weiter. Wer am Tracker vorbei GL aufruft, muss {@link #invalidate()} aufrufen; beim
 * Löschen von Objekten {@link #programDeleted}/{@link #framebufferDeleted} melden (IDs werden wiederverwendet).
 */
public final class GlStateTracker {

    /** Die tatsächlich ausgeführten GL-Aufrufe. */
    public interface Calls {
        /**
         * {@code glUseProgram}.
         *
         * @param program Programm
         */
        void useProgram(int program);

        /**
         * {@code glBindFramebuffer(GL_FRAMEBUFFER, …)}.
         *
         * @param fbo FBO
         */
        void bindFramebuffer(int fbo);

        /**
         * {@code glEnable/glDisable(GL_BLEND)}.
         *
         * @param enabled an/aus
         */
        void blend(boolean enabled);

        /**
         * {@code glBlendFunc}.
         *
         * @param source Quellfaktor
         * @param destination Zielfaktor
         */
        void blendFunc(int source, int destination);
    }

    private static final int UNKNOWN = -1;

    private final Calls calls;
    private int program = UNKNOWN;
    private int framebuffer = UNKNOWN;
    private int blend = UNKNOWN;
    private int source = UNKNOWN;
    private int destination = UNKNOWN;
    private long requested;
    private long issued;

    /**
     * Erzeugt einen Tracker.
     *
     * @param calls Ziel der Aufrufe
     */
    public GlStateTracker(Calls calls) {
        this.calls = Objects.requireNonNull(calls, "calls");
    }

    /**
     * Liefert die echten GL-Aufrufe.
     *
     * @return GL-Backend
     */
    public static Calls openGl() {
        return new Calls() {
            @Override
            public void useProgram(int id) {
                GL20.glUseProgram(id);
            }

            @Override
            public void bindFramebuffer(int fbo) {
                GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            }

            @Override
            public void blend(boolean enabled) {
                if (enabled) {
                    GL11.glEnable(GL11.GL_BLEND);
                } else {
                    GL11.glDisable(GL11.GL_BLEND);
                }
            }

            @Override
            public void blendFunc(int source, int destination) {
                GL11.glBlendFunc(source, destination);
            }
        };
    }

    /**
     * Wählt ein Programm.
     *
     * @param id Programm
     */
    public void useProgram(int id) {
        requested++;
        if (program != id) {
            program = id;
            issued++;
            calls.useProgram(id);
        }
    }

    /**
     * Bindet ein Framebuffer-Objekt.
     *
     * @param fbo FBO
     */
    public void bindFramebuffer(int fbo) {
        requested++;
        if (framebuffer != fbo) {
            framebuffer = fbo;
            issued++;
            calls.bindFramebuffer(fbo);
        }
    }

    /**
     * Schaltet Blending.
     *
     * @param enabled an/aus
     */
    public void blend(boolean enabled) {
        requested++;
        int value = enabled ? 1 : 0;
        if (blend != value) {
            blend = value;
            issued++;
            calls.blend(enabled);
        }
    }

    /**
     * Setzt die Blend-Faktoren.
     *
     * @param src Quellfaktor
     * @param dst Zielfaktor
     */
    public void blendFunc(int src, int dst) {
        requested++;
        if (source != src || destination != dst) {
            source = src;
            destination = dst;
            issued++;
            calls.blendFunc(src, dst);
        }
    }

    /** Vergisst den gesamten Zustand. */
    public void invalidate() {
        program = UNKNOWN;
        framebuffer = UNKNOWN;
        blend = UNKNOWN;
        source = UNKNOWN;
        destination = UNKNOWN;
    }

    /**
     * Meldet ein gelöschtes Programm.
     *
     * @param id Programm
     */
    public void programDeleted(int id) {
        if (program == id) {
            program = UNKNOWN;
        }
    }

    /**
     * Meldet ein gelöschtes FBO.
     *
     * @param fbo FBO
     */
    public void framebufferDeleted(int fbo) {
        if (framebuffer == fbo) {
            framebuffer = UNKNOWN;
        }
    }

    /**
     * Angeforderte Aufrufe.
     *
     * @return Anzahl
     */
    public long requestedCalls() {
        return requested;
    }

    /**
     * Ausgeführte Aufrufe.
     *
     * @return Anzahl
     */
    public long issuedCalls() {
        return issued;
    }
}
